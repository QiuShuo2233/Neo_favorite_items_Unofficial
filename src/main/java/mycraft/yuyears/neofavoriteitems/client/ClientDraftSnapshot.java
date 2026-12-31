package mycraft.yuyears.neofavoriteitems.client;

import mycraft.yuyears.neofavoriteitems.NeoFavoriteItemsConfig;
import java.util.List;
import mycraft.yuyears.neofavoriteitems.OverlayProfileConfig;

final class ClientDraftSnapshot {
    private final OverlayProfileConfig locked, bypass, lockable, unlockable;
    private final List<OverlayProfileConfig> lockedLayers, bypassLayers, lockableLayers, unlockableLayers;
    private final boolean visual, sound;
    private final String soundId, theme;
    private final float volume, pitch;

    private ClientDraftSnapshot(NeoFavoriteItemsConfig config) {
        locked = config.overlay.locked.copy();
        bypass = config.overlay.bypass.copy();
        lockable = config.overlay.lockable.copy();
        unlockable = config.overlay.unlockable.copy();
        lockedLayers = new java.util.ArrayList<>(config.overlay.lockedLayers).stream().map(OverlayProfileConfig::copy).collect(java.util.stream.Collectors.toList());
        bypassLayers = new java.util.ArrayList<>(config.overlay.bypassLayers).stream().map(OverlayProfileConfig::copy).collect(java.util.stream.Collectors.toList());
        lockableLayers = new java.util.ArrayList<>(config.overlay.lockableLayers).stream().map(OverlayProfileConfig::copy).collect(java.util.stream.Collectors.toList());
        unlockableLayers = new java.util.ArrayList<>(config.overlay.unlockableLayers).stream().map(OverlayProfileConfig::copy).collect(java.util.stream.Collectors.toList());
        visual = config.feedback.showVisualFeedback;
        sound = config.feedback.playSoundFeedback;
        soundId = config.feedback.feedbackSound;
        volume = config.feedback.feedbackVolume;
        pitch = config.feedback.feedbackPitch;
        theme = config.feedback.uiTheme;
    }

    static ClientDraftSnapshot capture(NeoFavoriteItemsConfig config) { return new ClientDraftSnapshot(config); }

    void restore(NeoFavoriteItemsConfig config) {
        config.overlay.locked.copyFrom(locked);
        config.overlay.bypass.copyFrom(bypass);
        config.overlay.lockable.copyFrom(lockable);
        config.overlay.unlockable.copyFrom(unlockable);
        config.overlay.lockedLayers = lockedLayers;
        config.overlay.bypassLayers = bypassLayers;
        config.overlay.lockableLayers = lockableLayers;
        config.overlay.unlockableLayers = unlockableLayers;
        config.feedback.showVisualFeedback = visual;
        config.feedback.playSoundFeedback = sound;
        config.feedback.feedbackSound = soundId;
        config.feedback.feedbackVolume = volume;
        config.feedback.feedbackPitch = pitch;
        config.feedback.uiTheme = theme;
    }
}
