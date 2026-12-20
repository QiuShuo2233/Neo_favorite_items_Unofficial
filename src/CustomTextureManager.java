package mycraft.yuyears.neofavoriteitems.render;
import mycraft.yuyears.neofavoriteitems.Compat;

import java.awt.image.BufferedImage;
import mycraft.yuyears.neofavoriteitems.DebugLogger;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.util.ResourceLocation;
import net.minecraft.client.resources.IResourceManager;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.HashMap;

import java.util.List;
import java.util.Map;

/** Owns decoded user textures and their TextureManager registrations. */
public final class CustomTextureManager implements AutoCloseable {
    private final CustomAssetRegistry registry;
    private final Map<String, Loaded> loaded = new HashMap<>();
    private final Map<ResourceLocation, CustomAssetEntry> entriesByTexture = new HashMap<>();
    private IResourceManager resourceManager;
    private boolean initialized;

    public CustomTextureManager(CustomAssetRegistry registry) {
        this.registry = registry;
    }

    public synchronized RefreshResult refresh() {
        // The first resource reload can precede texture-manager initialization.
        if (Minecraft.func_71410_x().func_110434_K() == null) {
            return new RefreshResult(registry.refresh(), java.util.Arrays.asList(), java.util.Arrays.asList(), java.util.Arrays.asList());
        }
        IResourceManager current = Minecraft.func_71410_x().func_110442_L();
        if (current != resourceManager) {
            releaseAll();
            resourceManager = current;
        }
        List<CustomAssetEntry> entries = registry.refresh();
        Map<String, CustomAssetEntry> desired = new HashMap<>();
        entries.forEach(entry -> desired.put(entry.id(), entry));

        List<String> removed = new ArrayList<>();
        for (String id : Compat.copy(loaded.keySet())) {
            Loaded old = loaded.get(id);
            CustomAssetEntry next = desired.get(id);
            if (next == null || !sameFile(old.entry, next)) {
                release(id);
                removed.add(id);
            }
        }

        List<String> loadedIds = new ArrayList<>();
        List<String> rejected = new ArrayList<>();
        for (CustomAssetEntry entry : entries) {
            if (loaded.containsKey(entry.id())) continue;
            if (load(entry)) loadedIds.add(entry.id());
            else rejected.add(entry.id());
        }
        initialized = true;
        return new RefreshResult(Compat.copy(entries), Compat.copy(loadedIds), Compat.copy(removed), Compat.copy(rejected));
    }

    public synchronized ResourceLocation resolve(String materialId) {
        ensureLoaded();
        Loaded texture = loaded.get(materialId);
        return texture == null ? null : texture.location;
    }

    public synchronized TextureRegistry.TextureMetadata metadata(ResourceLocation texture) {
        CustomAssetEntry entry = entriesByTexture.get(texture);
        if (entry == null) return null;
        Loaded loadedTexture = loaded.get(entry.id());
        return loadedTexture == null ? null : loadedTexture.metadata;
    }

    public synchronized BufferedImage readSource(ResourceLocation texture) {
        CustomAssetEntry entry = entriesByTexture.get(texture);
        if (entry == null) return null;
        try {
            return readImage(entry);
        } catch (IOException | RuntimeException exception) {
            DebugLogger.warn("Custom texture reread failed: file={} error={}", entry.fileName(), exception.toString());
            return null;
        }
    }

    public synchronized boolean contains(String materialId) {
        ensureLoaded();
        return loaded.containsKey(materialId);
    }

    public synchronized int loadedCount() {
        return loaded.size();
    }

    @Override
    public synchronized void close() {
        releaseAll();
        initialized = false;
        resourceManager = null;
    }

    private void ensureLoaded() {
        if (!initialized || resourceManager != Minecraft.func_71410_x().func_110442_L()) refresh();
    }

    private boolean load(CustomAssetEntry entry) {
        BufferedImage image = null;
        try {
            image = readImage(entry);
            int width = image.getWidth();
            int height = image.getHeight();
            if (width > TextureRegistry.MAX_TEXTURE_DIMENSION || height > TextureRegistry.MAX_TEXTURE_DIMENSION
                || (long) width * height > TextureRegistry.MAX_TEXTURE_PIXELS) {
                throw new IOException("image exceeds 1024px/1048576px limits: " + width + "x" + height);
            }
            ResourceLocation location = locationFor(entry.id());
            Minecraft.func_71410_x().func_110434_K().func_110579_a(location, new DynamicTexture(image));
            image = null;
            Loaded loadedTexture = new Loaded(entry, location, new TextureRegistry.TextureMetadata(width, height));
            loaded.put(entry.id(), loadedTexture);
            entriesByTexture.put(location, entry);
            return true;
        } catch (IOException | RuntimeException exception) {
            if (image != null) image.flush();
            DebugLogger.warn("Custom texture rejected: file={} error={}", entry.fileName(), exception.toString());
            return false;
        }
    }

    private static BufferedImage readImage(CustomAssetEntry entry) throws IOException {
        try (InputStream stream = Files.newInputStream(entry.path())) {
            byte[] signature = new byte[8]; new java.io.DataInputStream(stream).readFully(signature);
            if (!supportedSignature(signature, entry.extension())) {
                throw new IOException("file signature does not match " + entry.extension());
            }
        }
        try (InputStream stream = Files.newInputStream(entry.path())) {
            return TextureRegistry.decode(stream);
        }
    }

    static boolean supportedSignature(byte[] signature, String extension) {
        if ("png".equalsIgnoreCase(extension)) {
            byte[] png = {(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A};
            return java.util.Arrays.equals(signature, png);
        }
        return signature.length >= 3
            && (signature[0] & 0xFF) == 0xFF
            && (signature[1] & 0xFF) == 0xD8
            && (signature[2] & 0xFF) == 0xFF;
    }

    private void release(String id) {
        Loaded removed = loaded.remove(id);
        if (removed == null) return;
        entriesByTexture.remove(removed.location);
        Minecraft.func_71410_x().func_110434_K().func_147645_c(removed.location);
    }

    private void releaseAll() {
        Compat.copy(loaded.keySet()).forEach(this::release);
    }

    private static boolean sameFile(CustomAssetEntry left, CustomAssetEntry right) {
        return left.size() == right.size() && left.modifiedMillis() == right.modifiedMillis();
    }

    private static ResourceLocation locationFor(String id) {
        try {
            byte[] hash = MessageDigest.getInstance("SHA-256").digest(id.getBytes(StandardCharsets.UTF_8));
            return new ResourceLocation(
                "neo_favorite_items",
                "dynamic/custom/" + com.google.common.io.BaseEncoding.base16().lowerCase().encode(hash)
            );
        } catch (NoSuchAlgorithmException impossible) {
            throw new IllegalStateException(impossible);
        }
    }

    public static final class RefreshResult {
        private final List<CustomAssetEntry> entries;
        private final List<String> loaded;
        private final List<String> removed;
        private final List<String> rejected;
        public RefreshResult(List<CustomAssetEntry> entries, List<String> loaded,
                                List<String> removed, List<String> rejected) {
            this.entries = entries;
            this.loaded = loaded;
            this.removed = removed;
            this.rejected = rejected;
        }
        public List<CustomAssetEntry> entries(){ return entries; }
        public List<String> loaded(){ return loaded; }
        public List<String> removed(){ return removed; }
        public List<String> rejected(){ return rejected; }
        @Override public int hashCode(){return java.util.Objects.hash(entries,loaded,removed,rejected);}
        @Override public boolean equals(Object o){if(!(o instanceof RefreshResult))return false; RefreshResult that=(RefreshResult)o;return java.util.Objects.equals(entries,that.entries) && java.util.Objects.equals(loaded,that.loaded) && java.util.Objects.equals(removed,that.removed) && java.util.Objects.equals(rejected,that.rejected);}
}

    private static final class Loaded {
        private final CustomAssetEntry entry;
        private final ResourceLocation location;
        private final TextureRegistry.TextureMetadata metadata;
        public Loaded(CustomAssetEntry entry, ResourceLocation location,
                          TextureRegistry.TextureMetadata metadata) {
            this.entry = entry;
            this.location = location;
            this.metadata = metadata;
        }
        public CustomAssetEntry entry(){ return entry; }
        public ResourceLocation location(){ return location; }
        public TextureRegistry.TextureMetadata metadata(){ return metadata; }
        @Override public int hashCode(){return java.util.Objects.hash(entry,location,metadata);}
        @Override public boolean equals(Object o){if(!(o instanceof Loaded))return false; Loaded that=(Loaded)o;return java.util.Objects.equals(entry,that.entry) && java.util.Objects.equals(location,that.location) && java.util.Objects.equals(metadata,that.metadata);}
}
}
