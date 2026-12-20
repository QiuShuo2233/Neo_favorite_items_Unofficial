package mycraft.yuyears.neofavoriteitems.render;
import mycraft.yuyears.neofavoriteitems.Compat;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

import java.awt.image.BufferedImage;

import mycraft.yuyears.neofavoriteitems.DebugLogger;
import net.minecraft.client.Minecraft;
import net.minecraft.util.ResourceLocation;
import net.minecraft.client.resources.IResourceManager;

/** Caches resource dimensions once per client resource-manager generation. */
public final class TextureRegistry {
    public static final int MAX_TEXTURE_DIMENSION = 1_024;
    public static final int MAX_TEXTURE_PIXELS = 1_024 * 1_024;
    private static final TextureMetadata DEFAULT = new TextureMetadata(16, 16);

    private final Map<ResourceLocation, TextureMetadata> metadataByTexture = new HashMap<>();
    private IResourceManager resourceManager;

    public TextureMetadata get(ResourceLocation texture) {
        CustomTextureManager customManager = mycraft.yuyears.neofavoriteitems.PlatformFavoriteSupport.getCustomTextureManager();
        TextureMetadata custom = customManager == null ? null : customManager.metadata(texture);
        if (custom != null) return custom;
        IResourceManager currentResourceManager = Minecraft.func_71410_x().func_110442_L();
        if (resourceManager != currentResourceManager) {
            resourceManager = currentResourceManager;
            metadataByTexture.clear();
        }
        return metadataByTexture.computeIfAbsent(texture, this::readMetadata);
    }

    public void clear() {
        metadataByTexture.clear();
        resourceManager = null;
    }

    private TextureMetadata readMetadata(ResourceLocation texture) {
        try (net.minecraft.client.resources.IResource resource = Minecraft.func_71410_x().func_110442_L().func_110536_a(texture);
             java.io.InputStream stream = resource.func_110527_b()) {
            BufferedImage image = decode(stream);
            return new TextureMetadata(image.getWidth(), image.getHeight());
        } catch (IOException | RuntimeException e) {
            DebugLogger.debug("Overlay texture metadata lookup failed: texture={} error={}", texture, e.toString());
            return DEFAULT;
        }
    }

    // Read geometry before allocating a raster. The byte limit alone does not bound a compressed PNG.
    static BufferedImage decode(java.io.InputStream stream) throws IOException {
        try (javax.imageio.stream.MemoryCacheImageInputStream input = new javax.imageio.stream.MemoryCacheImageInputStream(stream)) {
            java.util.Iterator<javax.imageio.ImageReader> readers = javax.imageio.ImageIO.getImageReaders(input);
            if (!readers.hasNext()) throw new IOException("Unsupported image format");
            javax.imageio.ImageReader reader = readers.next();
            try {
                reader.setInput(input, true, true);
                int width = reader.getWidth(0);
                int height = reader.getHeight(0);
                if (width <= 0 || height <= 0 || width > MAX_TEXTURE_DIMENSION || height > MAX_TEXTURE_DIMENSION
                    || (long) width * height > MAX_TEXTURE_PIXELS) {
                    throw new IOException("Invalid overlay dimensions " + width + "x" + height);
                }
                return reader.read(0);
            } finally {
                reader.dispose();
            }
        }
    }

    public static final class TextureMetadata {
        private final int width;
        private final int height;
        public TextureMetadata(int width, int height) {
            if (width <= 0 || height <= 0) {
                throw new IllegalArgumentException("Texture dimensions must be positive");
            }
        
            this.width = width;
            this.height = height;
        }
        public int width(){ return width; }
        public int height(){ return height; }
        @Override public int hashCode(){return java.util.Objects.hash(width,height);}
        @Override public boolean equals(Object o){if(!(o instanceof TextureMetadata))return false; TextureMetadata that=(TextureMetadata)o;return java.util.Objects.equals(width,that.width) && java.util.Objects.equals(height,that.height);}

        
    }
}
