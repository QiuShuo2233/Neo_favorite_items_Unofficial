package mycraft.yuyears.neofavoriteitems.client;

import mycraft.yuyears.neofavoriteitems.ConfigManager;
import mycraft.yuyears.neofavoriteitems.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.ISound;
import net.minecraft.client.audio.PositionedSoundRecord;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundEvent;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.util.text.TextFormatting;
import net.minecraftforge.fml.common.registry.ForgeRegistries;

public final class ClientInteractionFeedback {
    private static long lastDenial;

    private ClientInteractionFeedback() {}

    public static void toggled(boolean locked) {
        net.minecraft.client.entity.EntityPlayerSP player = Minecraft.func_71410_x().field_71439_g;
        if (player == null || !ConfigManager.getInstance().getConfig().feedback.showVisualFeedback) return;
        
        TextComponentTranslation message = new TextComponentTranslation(locked
            ? "text.neo_favorite_items.slot_marked" : "text.neo_favorite_items.slot_unmarked");
        message.func_150256_b().func_150238_a(locked ? TextFormatting.GOLD : TextFormatting.GRAY);
        player.func_146105_b(message, true);
    }

    public static void playDeniedSound() {
        NeoFavoriteItemsConfig.Feedback feedback = ConfigManager.getInstance().getConfig().feedback;
        long now = Minecraft.func_71386_F();
        if (!feedback.playSoundFeedback || now - lastDenial < 80) return;
        lastDenial = now;
        ResourceLocation id=soundId(feedback.feedbackSound);play(id==null?new ResourceLocation("minecraft:ui.button.click"):id, feedback.feedbackPitch, feedback.feedbackVolume);
    }

    static ResourceLocation soundId(String name) {
        if (name == null || name.trim().isEmpty()) return null;
        try {
            ResourceLocation id = new ResourceLocation(name.trim());
            return ForgeRegistries.SOUND_EVENTS.containsKey(id) ? id : null;
        } catch (IllegalArgumentException ignored) {
            return null;
        }
    }

    static ISound play(ResourceLocation id, float pitch, float volume) {
        if (id == null) return null;
        SoundEvent event = ForgeRegistries.SOUND_EVENTS.getValue(id);
        if (event == null) return null;
        ISound sound = PositionedSoundRecord.func_194007_a(event, Compat.clamp(pitch, 0f, 2f), Compat.clamp(volume, 0f, 1f));
        Minecraft.func_71410_x().func_147118_V().func_147682_a(sound);
        return sound;
    }
}
