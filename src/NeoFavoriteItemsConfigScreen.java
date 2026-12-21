package mycraft.yuyears.neofavoriteitems.client;
import mycraft.yuyears.neofavoriteitems.Compat;
import mycraft.yuyears.neofavoriteitems.legacy.Nfi;
import mycraft.yuyears.neofavoriteitems.legacy.Policy;
import mycraft.yuyears.neofavoriteitems.legacy.Audit;
import mycraft.yuyears.neofavoriteitems.legacy.Vault;

import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.resources.I18n;
import org.lwjgl.input.Keyboard;
import mycraft.yuyears.neofavoriteitems.render.OverlayRenderPhase;
import mycraft.yuyears.neofavoriteitems.client.ui.NfiScreen;
import mycraft.yuyears.neofavoriteitems.client.ui.NfiGraphics;
import mycraft.yuyears.neofavoriteitems.client.ui.NfiWidget;

import java.util.List;
import java.util.HashMap;
import java.util.Map;
import mycraft.yuyears.neofavoriteitems.ConfigManager;
import mycraft.yuyears.neofavoriteitems.DebugLogger;
import mycraft.yuyears.neofavoriteitems.NeoFavoriteItemsConfig;
import mycraft.yuyears.neofavoriteitems.PlatformFavoriteSupport;
import mycraft.yuyears.neofavoriteitems.OverlayProfileConfig;
import mycraft.yuyears.neofavoriteitems.ServerConfigAccess;
import mycraft.yuyears.neofavoriteitems.ServerRulesSnapshot;
import mycraft.yuyears.neofavoriteitems.client.ui.NfiUiTheme;
import mycraft.yuyears.neofavoriteitems.client.ui.NfiUiRenderer;
import mycraft.yuyears.neofavoriteitems.client.ui.NfiCanvases;
import mycraft.yuyears.neofavoriteitems.client.ui.binding.NfiValueBinding;
import mycraft.yuyears.neofavoriteitems.client.ui.control.NfiColorPicker;
import mycraft.yuyears.neofavoriteitems.client.ui.control.NfiCycleButton;
import mycraft.yuyears.neofavoriteitems.client.ui.control.NfiSlider;
import mycraft.yuyears.neofavoriteitems.client.ui.control.NfiTabs;
import mycraft.yuyears.neofavoriteitems.client.ui.control.NfiDropdown;
import mycraft.yuyears.neofavoriteitems.client.ui.control.NfiSearchDropdown;
import mycraft.yuyears.neofavoriteitems.client.ui.control.NfiNumberField;
import mycraft.yuyears.neofavoriteitems.client.ui.control.NfiButton;
import mycraft.yuyears.neofavoriteitems.client.ui.control.NfiToggle;
import mycraft.yuyears.neofavoriteitems.client.ui.control.NfiEditBox;
import mycraft.yuyears.neofavoriteitems.client.ui.layout.NfiConfigPanel;
import mycraft.yuyears.neofavoriteitems.client.ui.layout.NfiConfigSection;
import mycraft.yuyears.neofavoriteitems.client.ui.layout.NfiConfigRow;
import mycraft.yuyears.neofavoriteitems.client.ui.layout.NfiWidgetGroup;
import mycraft.yuyears.neofavoriteitems.domain.LogicalSlotIndex;
import mycraft.yuyears.neofavoriteitems.render.OverlayMode;
import mycraft.yuyears.neofavoriteitems.render.OverlayProfile;
import mycraft.yuyears.neofavoriteitems.render.OverlayLayer;
import mycraft.yuyears.neofavoriteitems.render.OverlayColorMode;
import mycraft.yuyears.neofavoriteitems.render.OverlayPlacement;
import mycraft.yuyears.neofavoriteitems.render.OverlayMaterialMode;
import mycraft.yuyears.neofavoriteitems.render.OverlayTextureCatalog;
import mycraft.yuyears.neofavoriteitems.render.OverlayLayerList;
import mycraft.yuyears.neofavoriteitems.render.SlotRenderTarget;
import mycraft.yuyears.neofavoriteitems.render.pipeline.OverlayDrawEngine;
import net.minecraft.client.Minecraft;
import net.minecraft.init.Items;
import net.minecraft.util.ResourceLocation;


/** Shared client configuration screen kept independent of loader event APIs. */
public final class NeoFavoriteItemsConfigScreen extends NfiScreen {
    private static final long SOUND_PREVIEW_COOLDOWN_MS = 200L;
    private static final List<PreviewMode> PREVIEW_MODES = java.util.Arrays.asList(PreviewMode.values());
    private static final List<OverlayMaterialMode> MATERIAL_MODES = java.util.Arrays.asList(OverlayMaterialMode.values());
    private static final List<NfiUiTheme> THEMES = java.util.Arrays.asList(NfiUiTheme.values());
    private static final List<OverlayColorMode> COLOR_MODES = java.util.Arrays.asList(
        OverlayColorMode.TINT, OverlayColorMode.NATIVE, OverlayColorMode.MULTIPLY,
        OverlayColorMode.GRAYSCALE, OverlayColorMode.REPLACE
    );
    private static final List<OverlayProfileConfig.OpacityBehavior> OPACITY_BEHAVIORS = java.util.Arrays.asList(OverlayProfileConfig.OpacityBehavior.values());
    private static final List<OverlayPlacement.Anchor> ANCHORS = java.util.Arrays.asList(OverlayPlacement.Anchor.values());
    private static final List<ConfigPage> CONFIG_PAGES = java.util.Arrays.asList(ConfigPage.values());
    private static final List<NeoFavoriteItemsConfig.SlotMoveBehavior> MOVE_BEHAVIORS =
        java.util.Arrays.asList(NeoFavoriteItemsConfig.SlotMoveBehavior.values());

    private final OverlayDrawEngine drawEngine = new OverlayDrawEngine();
    private final GuiScreen previousScreen;
    private OverlayProfileConfig lockedProfile;
    private OverlayProfileConfig bypassProfile;
    private OverlayProfileConfig lockableProfile;
    private OverlayProfileConfig unlockableProfile;
    private NfiUiTheme theme = NfiUiTheme.DEFAULT;
    private PreviewMode previewMode = PreviewMode.NORMAL;
    private PreviewMode profileTab = PreviewMode.NORMAL;
    private int layerIndex;
    private long lastLayerActionNanos;
    private ConfigPage configPage = ConfigPage.RENDERING;
    private String assetSummary = "";
    private NfiTabs<PreviewMode> profileTabs;
    private NfiTabs<ConfigPage> configTabs;
    private NfiCycleButton<NfiUiTheme> themeControl;
    private NfiCycleButton<PreviewMode> previewModeControl;
    private NfiButton keepDraftButton;
    private NfiToggle showVisualFeedbackControl, playSoundFeedbackControl;
    private NfiSearchDropdown<String> feedbackSoundControl;
    private NfiSlider feedbackVolumeControl, feedbackPitchControl;
    private boolean showVisualFeedbackDraft, playSoundFeedbackDraft;
    private String feedbackSoundDraft;
    private float feedbackVolumeDraft, feedbackPitchDraft;
    private long lastSoundPreviewAt = -SOUND_PREVIEW_COOLDOWN_MS;
    private net.minecraft.client.audio.ISound lastSoundPreview;
    private ServerRulesDraft serverRulesDraft;
    private final java.util.List<NfiWidget> soundDependentControls = new java.util.ArrayList<>();
    private final java.util.List<NfiWidget> serverRuleControls = new java.util.ArrayList<>();
    private long observedServerAccessRevision = -1L;
    private long lastDraftMutationNanos;
    private boolean autoSavedDraft;
    private boolean editedClient;
    private boolean editedServer;
    private ClientDraftSnapshot openedSnapshot;
    private boolean dropdownCapturedMouse;
    private NfiConfigPanel configPanel;
    private int contentLeft;
    private int contentWidth;
    private int configTop;
    private int configHeight;
    private int previewX;
    private int previewY;
    private final Map<String, Boolean> sectionExpansion = new HashMap<>();
    private final Map<PreviewMode, List<OverlayProfileConfig>> layerDrafts = new java.util.EnumMap<>(PreviewMode.class);
    /** Runtime controls grouped by owning Layer; prevents one Layer build from overwriting another's sync state. */
    private final Map<OverlayProfileConfig, LayerControlSet> layerControls = new java.util.IdentityHashMap<>();
    private boolean rebuildRequested;

    private static final class LayerControlSet {
        private final NfiButton refresh;
        private final NfiCycleButton<OverlayMaterialMode> style;
        private final NfiDropdown<String> material;
        private final NfiCycleButton<OverlayColorMode> colorMode;
        private final NfiCycleButton<OverlayProfileConfig.OpacityBehavior> opacityBehavior;
        private final NfiCycleButton<OverlayPlacement.Anchor> anchor;
        private final NfiSlider opacity;
        private final NfiColorPicker colorPicker;
        private final NfiNumberField<Float> offsetX;
        private final NfiNumberField<Float> offsetY;
        private final NfiNumberField<Float> width;
        private final NfiNumberField<Float> height;
        private final NfiNumberField<Float> scale;
        private final NfiNumberField<Float> rotation;
        private final NfiNumberField<Float> zIndex;
        private final NfiToggle overflow;
        private final NfiToggle clip;
        public LayerControlSet(
        NfiButton refresh,
        NfiCycleButton<OverlayMaterialMode> style,
        NfiDropdown<String> material,
        NfiCycleButton<OverlayColorMode> colorMode,
        NfiCycleButton<OverlayProfileConfig.OpacityBehavior> opacityBehavior,
        NfiCycleButton<OverlayPlacement.Anchor> anchor,
        NfiSlider opacity,
        NfiColorPicker colorPicker,
        NfiNumberField<Float> offsetX, NfiNumberField<Float> offsetY,
        NfiNumberField<Float> width, NfiNumberField<Float> height,
        NfiNumberField<Float> scale, NfiNumberField<Float> rotation,
        NfiNumberField<Float> zIndex, NfiToggle overflow, NfiToggle clip) {
            this.refresh = refresh;
            this.style = style;
            this.material = material;
            this.colorMode = colorMode;
            this.opacityBehavior = opacityBehavior;
            this.anchor = anchor;
            this.opacity = opacity;
            this.colorPicker = colorPicker;
            this.offsetX = offsetX;
            this.offsetY = offsetY;
            this.width = width;
            this.height = height;
            this.scale = scale;
            this.rotation = rotation;
            this.zIndex = zIndex;
            this.overflow = overflow;
            this.clip = clip;
        }
        public NfiButton refresh(){ return refresh; }
        public NfiCycleButton<OverlayMaterialMode> style(){ return style; }
        public NfiDropdown<String> material(){ return material; }
        public NfiCycleButton<OverlayColorMode> colorMode(){ return colorMode; }
        public NfiCycleButton<OverlayProfileConfig.OpacityBehavior> opacityBehavior(){ return opacityBehavior; }
        public NfiCycleButton<OverlayPlacement.Anchor> anchor(){ return anchor; }
        public NfiSlider opacity(){ return opacity; }
        public NfiColorPicker colorPicker(){ return colorPicker; }
        public NfiNumberField<Float> offsetX(){ return offsetX; }
        public NfiNumberField<Float> offsetY(){ return offsetY; }
        public NfiNumberField<Float> width(){ return width; }
        public NfiNumberField<Float> height(){ return height; }
        public NfiNumberField<Float> scale(){ return scale; }
        public NfiNumberField<Float> rotation(){ return rotation; }
        public NfiNumberField<Float> zIndex(){ return zIndex; }
        public NfiToggle overflow(){ return overflow; }
        public NfiToggle clip(){ return clip; }
        @Override public int hashCode(){return java.util.Objects.hash(refresh,style,material,colorMode,opacityBehavior,anchor,opacity,colorPicker,offsetX,offsetY,width,height,scale,rotation,zIndex,overflow,clip);}
        @Override public boolean equals(Object o){if(!(o instanceof LayerControlSet))return false; LayerControlSet that=(LayerControlSet)o;return java.util.Objects.equals(refresh,that.refresh) && java.util.Objects.equals(style,that.style) && java.util.Objects.equals(material,that.material) && java.util.Objects.equals(colorMode,that.colorMode) && java.util.Objects.equals(opacityBehavior,that.opacityBehavior) && java.util.Objects.equals(anchor,that.anchor) && java.util.Objects.equals(opacity,that.opacity) && java.util.Objects.equals(colorPicker,that.colorPicker) && java.util.Objects.equals(offsetX,that.offsetX) && java.util.Objects.equals(offsetY,that.offsetY) && java.util.Objects.equals(width,that.width) && java.util.Objects.equals(height,that.height) && java.util.Objects.equals(scale,that.scale) && java.util.Objects.equals(rotation,that.rotation) && java.util.Objects.equals(zIndex,that.zIndex) && java.util.Objects.equals(overflow,that.overflow) && java.util.Objects.equals(clip,that.clip);}
}

    public NeoFavoriteItemsConfigScreen(GuiScreen previousScreen) {
        super(I18n.func_135052_a("screen.neo_favorite_items.title"));
        this.previousScreen = previousScreen; ServerConfigAccess.request();
        loadDraft();
    }

    @Override
    public void func_73876_c() {
        // Poll split config files while screen is open; dirty drafts are never overwritten.
        ConfigManager.getInstance().reloadIfChanged();
        if (ConfigManager.getInstance().isDraftDirty()
            && !ConfigManager.getInstance().isExternalChangeDetected()
            && lastDraftMutationNanos != 0L
            && System.nanoTime() - lastDraftMutationNanos >= 400_000_000L) {
            applyClientDraftToConfig();
            ConfigManager.getInstance().saveClientConfig();
            ConfigManager.getInstance().setDraftDirty(false);
            autoSavedDraft = true;
            lastDraftMutationNanos = 0L;
        }
        if (feedbackSoundControl != null) feedbackSoundControl.tick();
        super.func_73876_c();
    }

    public static void open(Minecraft minecraft) {
        if (!(minecraft.field_71462_r instanceof NeoFavoriteItemsConfigScreen)) {
            minecraft.func_147108_a(new NeoFavoriteItemsConfigScreen(minecraft.field_71462_r));
        }
    }

    @Override
    protected void init() {
        int offset = configPanel!=null && laidOut==configPage ? configPanel.scrollOffset() : 0;
        laidOut=configPage;
        clearPageControlReferences();
        contentWidth = Math.min(420, Math.max(300, width - 16));
        contentLeft = Math.max(8, (width - contentWidth) / 2);
        int innerLeft = contentLeft + 10;
        int innerWidth = contentWidth - 20;
        configTabs = new NfiTabs<>(innerLeft, 32, innerWidth, 20, pageBinding(), CONFIG_PAGES, this::pageLabel);
        configTabs.setPrimaryStyle(true);
        configTabs.setEnabled(ConfigPage.SERVER_RULES, (ServerConfigAccess.snapshot()!=null));
        configTabs.widgets().forEach(this::addRenderableWidget);

        if (configPage == ConfigPage.RENDERING) {
            int profileTabsInset = Math.min(16, innerWidth / 16);
            profileTabs = new NfiTabs<>(innerLeft + profileTabsInset, 57,
                innerWidth - profileTabsInset * 2, 18, profileBinding(), PREVIEW_MODES, this::profileLabel);
            profileTabs.setSegmentedStyle(true);
            profileTabs.widgets().forEach(this::addRenderableWidget);
            previewX = contentLeft + contentWidth - 108;
            previewY = 92;
            int previewControlsWidth = Math.max(120, previewX - innerLeft - 8);
            int previewControlWidth = (previewControlsWidth - 4) / 2;
            previewModeControl = new NfiCycleButton<>(innerLeft, 128, previewControlWidth, 20,
                previewModeBinding(), PREVIEW_MODES,
                value -> I18n.func_135052_a("screen.neo_favorite_items.preview_mode", profileLabel(value)));
            themeControl = new NfiCycleButton<>(innerLeft + previewControlWidth + 4, 128,
                previewControlsWidth - previewControlWidth - 4, 20, themeBinding(), THEMES,
                value -> I18n.func_135052_a("screen.neo_favorite_items.theme", value.name()));
            previewModeControl.widget().setTooltip("切换正在编辑和预览的标记状态。每种状态单独保存图层。");
            themeControl.widget().setTooltip("切换配置界面的配色。");
            addRenderableWidget(previewModeControl.widget());
            addRenderableWidget(themeControl.widget());
            configTop = 156;
        } else {
            profileTabs = null;
            configTop = showSlotHelp()?86:68;
        }
        configHeight = Math.max(24, height - configTop - 42);
        int labelWidth = Compat.clamp(innerWidth / 3, 96, 128);
        configPanel = new NfiConfigPanel(innerLeft, configTop, innerWidth, labelWidth, sectionExpansion);
        configPanel.setViewportHeight(configHeight);

        if (configPage == ConfigPage.RENDERING) {
            buildLayerControls();
        } else if (configPage == ConfigPage.CLIENT_LOGIC) {
            buildClientLogicControls();
        } else if(configPage==ConfigPage.PROTECTION){protections();
        } else if(configPage==ConfigPage.DIAGNOSTICS){diagnostics();
        } else {
            buildServerRuleControls();
        }
        configPanel.finalizeLayout();
        if(offset>0)configPanel.restoreScroll(offset);
        syncMaterialPopupBounds();
        configPanel.sectionHeaders().forEach(this::addRenderableWidget);

        int buttonLeft = contentLeft + (contentWidth - 284) / 2;
        addRenderableWidget(new NfiButton(buttonLeft, height - 31, 68, 20,
            I18n.func_135052_a("screen.neo_favorite_items.reset"), ignored -> resetActivePage())).setTooltip("重置当前页的设置。点击应用后保存。");
        addRenderableWidget(new NfiButton(buttonLeft + 72, height - 31, 68, 20,
            I18n.func_135052_a("screen.neo_favorite_items.reload"), ignored -> reloadDraft())).setTooltip("重新读取已保存的设置，放弃未保存的改动。");
        addRenderableWidget(new NfiButton(buttonLeft + 144, height - 31, 68, 20,
            I18n.func_135052_a("screen.neo_favorite_items.apply"), ignored -> applyDraft())).setTooltip("保存改动并留在当前页面。之后取消只撤销本次应用后的改动。");
        addRenderableWidget(new NfiButton(buttonLeft + 216, height - 31, 68, 20,
            I18n.func_135052_a("screen.neo_favorite_items.cancel"), ignored -> onClose())).setTooltip("退出配置，放弃上次应用后的改动。");
        keepDraftButton = new NfiButton(contentLeft + contentWidth - 90, height - 50, 80, 16,
            I18n.func_135052_a("screen.neo_favorite_items.keep_draft"), ignored -> keepDraft());
        keepDraftButton.visible = false;
        addRenderableWidget(keepDraftButton);
        if (configPage == ConfigPage.RENDERING) refreshAssets();
        syncControls();
    }

    private void buildRenderingControls(OverlayProfileConfig targetProfile) {

        configPanel.beginSection(I18n.func_135052_a("screen.neo_favorite_items.group.material"));

        int assetsWidth = Math.max(1, (configPanel.controlWidth() * 2) / 3);
        int folderWidth = Math.max(1, assetsWidth / 2);
        NfiButton assetsButton = new NfiButton(0, 0, assetsWidth, 20,
            I18n.func_135052_a("screen.neo_favorite_items.refresh_assets"), ignored -> refreshAssets());
        NfiButton assetsFolderButton = new NfiButton(assetsWidth, 0, folderWidth, 20, "", ignored -> {
            assetsButton.setFocused(false);
            PlatformFavoriteSupport.openCustomAssetsDirectory();
        });
        assetsButton.setTooltip("重新扫描自定义材质目录，更新可用素材。");
        assetsFolderButton.setIcon(new ResourceLocation("neo_favorite_items", "textures/folder.png"));
        assetsFolderButton.setTooltip(I18n.func_135052_a("screen.neo_favorite_items.open_assets_folder"));
        NfiWidgetGroup assetsGroup = new NfiWidgetGroup(0, 0);
        assetsGroup.addRelative(assetsButton, 0, 0);
        assetsGroup.addRelative(assetsFolderButton, assetsWidth, 0);
        NfiConfigRow assetsRow = new NfiConfigRow(I18n.func_135052_a("screen.neo_favorite_items.custom_assets_label"), assetsGroup,
            java.util.Arrays.asList(assetsButton, assetsFolderButton));
        assetsRow.setWidgetGap(0);
        configPanel.add(assetsRow);
        addRenderableWidget(assetsButton);
        addRenderableWidget(assetsFolderButton);

        NfiCycleButton<OverlayMaterialMode> styleControl = new NfiCycleButton<>(0, 0, 1, 20, materialModeBinding(targetProfile), MATERIAL_MODES,
            value -> I18n.func_135052_a("screen.neo_favorite_items.material_mode." + value.name().toLowerCase(java.util.Locale.ROOT)));
        addHelpRow("material_mode_label", styleControl.widget());

        NfiDropdown<String> materialControl = new NfiDropdown<>(0, 0, configPanel.controlWidth(), 4, materialBinding(targetProfile), materialValues(), this::materialLabel);
        materialControl.setOptionRenderer((graphics, id, x, y, width, height, selected) -> {
            ResourceLocation texture = OverlayTextureCatalog.textureFor(targetProfile.style, id);
            if (texture != null) graphics.blit(texture, x + 3, y + 3, 0, 0, 14, 14, 14, 14);
        });
        materialControl.button().setTooltip("选择当前图层使用的标记图案。");
        addRenderableWidget(materialControl.button());
        configPanel.add(new NfiConfigRow(I18n.func_135052_a("screen.neo_favorite_items.material_label"),
            materialControl.group(), java.util.Arrays.asList(materialControl.button())));
        configPanel.endSection();

        configPanel.beginSection(I18n.func_135052_a("screen.neo_favorite_items.group.color"));

        NfiCycleButton<OverlayColorMode> colorModeControl = new NfiCycleButton<>(0, 0, 1, 20, colorModeBinding(targetProfile), COLOR_MODES,
            value -> I18n.func_135052_a("screen.neo_favorite_items.color_mode." + value.name().toLowerCase(java.util.Locale.ROOT)));
        colorModeControl.setTooltipFactory(value -> I18n.func_135052_a(
            "screen.neo_favorite_items.color_mode.tooltip." + value.name().toLowerCase(java.util.Locale.ROOT)));
        addHelpRow("color_mode_label", colorModeControl.widget());

        NfiColorPicker colorPicker = new NfiColorPicker(fontRenderer, 0, 0, 1, colorBinding(targetProfile));
        colorPicker.setWidth(configPanel.controlWidth());
        configPanel.add(new NfiConfigRow(I18n.func_135052_a("screen.neo_favorite_items.color_label"),
            colorPicker.group(), java.util.Arrays.asList(colorPicker.button())));
        colorPicker.button().setTooltip("打开调色板，调整此图层的标记颜色。");
        addRenderableWidget(colorPicker.button());

        NfiCycleButton<OverlayProfileConfig.OpacityBehavior> opacityBehaviorControl = null;
        if (profileTab == PreviewMode.CTRL) {
            opacityBehaviorControl = new NfiCycleButton<>(0, 0, 1, 20, opacityBehaviorBinding(targetProfile), OPACITY_BEHAVIORS,
                value -> I18n.func_135052_a("screen.neo_favorite_items.opacity_behavior." + value.name().toLowerCase(java.util.Locale.ROOT)));
            addHelpRow("opacity_behavior_label", opacityBehaviorControl.widget());
        }

        NfiSlider opacitySlider = new NfiSlider(0, 0, 1, 20, 0.0D, 1.0D, opacityBinding(targetProfile),
            value -> I18n.func_135052_a("screen.neo_favorite_items.opacity", Math.round(value * 100.0D)));
        addHelpRow("opacity_label", opacitySlider);

        configPanel.endSection();

        configPanel.beginSection(I18n.func_135052_a("screen.neo_favorite_items.group.geometry"));

        NfiCycleButton<OverlayPlacement.Anchor> anchorControl = new NfiCycleButton<>(0, 0, 1, 20, anchorBinding(targetProfile), ANCHORS,
            value -> I18n.func_135052_a("screen.neo_favorite_items.anchor." + value.name().toLowerCase(java.util.Locale.ROOT)));
        addHelpRow("anchor_label", anchorControl.widget());

        NfiNumberField<Float> offsetXControl = numberField(offsetXBinding(targetProfile));
        NfiNumberField<Float> offsetYControl = numberField(offsetYBinding(targetProfile));
        NfiNumberField<Float> widthControl = numberField(widthBinding(targetProfile));
        NfiNumberField<Float> heightControl = numberField(heightBinding(targetProfile));
        NfiNumberField<Float> scaleControl = numberField(scaleBinding(targetProfile));
        NfiNumberField<Float> rotationControl = numberField(rotationBinding(targetProfile));
        NfiNumberField<Float> zIndexControl = numberField(zIndexBinding(targetProfile));
        NfiToggle overflowControl = new NfiToggle(0, 0, 1, 20, overflowBinding(targetProfile), value -> I18n.func_135052_a(value ? "options.on" : "options.off"));
        NfiToggle clipControl = new NfiToggle(0, 0, 1, 20, clipBinding(targetProfile), value -> I18n.func_135052_a(value ? "options.on" : "options.off"));
        int pairWidth = Math.max(1, (configPanel.controlWidth() - 8) / 2);
        offsetXControl.widget().setWidth(pairWidth);
        offsetYControl.widget().setWidth(pairWidth);
        widthControl.widget().setWidth(pairWidth);
        heightControl.widget().setWidth(pairWidth);
        NfiWidgetGroup offsetGroup = new NfiWidgetGroup(0, 0);
        offsetGroup.addRelative(offsetXControl.widget(), 0, 0);
        offsetGroup.addRelative(offsetYControl.widget(), pairWidth + 8, 0);
        addHelpRow("offset", offsetGroup,
            java.util.Arrays.asList(offsetXControl.widget(), offsetYControl.widget()));
        NfiWidgetGroup sizeGroup = new NfiWidgetGroup(0, 0);
        sizeGroup.addRelative(widthControl.widget(), 0, 0);
        sizeGroup.addRelative(heightControl.widget(), pairWidth + 8, 0);
        addHelpRow("render_size", sizeGroup,
            java.util.Arrays.asList(widthControl.widget(), heightControl.widget()));
        addHelpRow("scale", scaleControl.widget());
        addHelpRow("rotation", rotationControl.widget());
        addHelpRow("z_index", zIndexControl.widget());
        configPanel.endSection();

        configPanel.beginSection(I18n.func_135052_a("screen.neo_favorite_items.group.bounds"));
        addHelpRow("overflow", overflowControl.widget());
        addHelpRow("clip", clipControl.widget());
        configPanel.endSection();

        layerControls.put(targetProfile, new LayerControlSet(assetsButton, styleControl, materialControl, colorModeControl,
            opacityBehaviorControl, anchorControl, opacitySlider, colorPicker, offsetXControl, offsetYControl,
            widthControl, heightControl, scaleControl, rotationControl, zIndexControl, overflowControl, clipControl));

    }

    private boolean hudDraft=Nfi.hud(),bogoDraft=Nfi.bogo();
    private final Policy protection=new Policy();
    private int override=-1;
    private boolean policyEdited;
    private long appliedUntil;
    private ConfigPage laidOut;
    private boolean showSlotHelp(){return configPage==ConfigPage.PROTECTION && override<0;}
    private int deathMode;
    private boolean persist;
    public NeoFavoriteItemsConfigScreen(int index){
        this((GuiScreen)null);override=index;configPage=ConfigPage.PROTECTION;
    }
    private NfiButton choice(String label,java.util.function.Supplier<Integer> getter,
        java.util.function.Consumer<Integer> setter,String... names){
        java.util.List<Integer> keys=new java.util.ArrayList<>();
        for(int i=0;i<names.length;i++)keys.add(i);
        NfiButton b=new NfiCycleButton<Integer>(0,0,1,20,NfiValueBinding.unchecked(getter,setter,()->0,()->{}),
            keys,i->names[i]).widget();
        b.setTooltip(ConfigHelp.setting(label));
        addRow(configPanel,label,b);
        return b;
    }
    private void protections(){
        if(override<0){
            choice("防护强度",()->protection.tier,i->{protection.tier=i;policyEdited=true;},"兼容","增强","极限");
            choice("仅客户端批量操作",()->protection.strict()?1:0,i->{protection.strict(i==1);policyEdited=true;},"智能逐格转移","严格双端保护").setTooltip("服务器未安装同版 NFI 时，仅拆分可确认安全的批量操作。严格模式拦截涉及锁定格的整区请求。");
            choice("临时绕过策略",()->protection.bypass,i->{protection.bypass=i;policyEdited=true;},"普通绕过","防误触长按","强制死锁");
            choice("长按时间",()->java.util.Arrays.asList(250,500,750,1000,1500,2000).indexOf(protection.delay),
                i->{protection.delay=new int[]{250,500,750,1000,1500,2000}[i];policyEdited=true;},"250 ms","500 ms","750 ms","1 秒","1.5 秒","2 秒");
            choice("物品记忆精度",()->protection.match,i->{protection.match=i;policyEdited=true;},"严格 · ID + 元数据 + NBT","普通 · ID + 元数据","宽松 · ID");
        }else{
            NfiButton reset=new NfiButton(0,0,1,20,"恢复全局设置",b->{protection.reset(override);policyEdited=true;rebuildRenderingPage();});
            reset.setTooltip("清除此格的独立设置，全部恢复为继承。点击应用后保存。");
            addRow(configPanel,"玩家槽位 #"+override,reset);
        }
        action(Policy.Action.STACK);action(Policy.Action.MEMORY);
        configPanel.beginSection("点击、拖动与换位");
        for(Policy.Action a:new Policy.Action[]{Policy.Action.LEFT,Policy.Action.RIGHT,Policy.Action.DOUBLE,Policy.Action.DRAG,Policy.Action.SHIFT,Policy.Action.SWAP,Policy.Action.OFF,Policy.Action.DROP,Policy.Action.THROW})action(a);
        configPanel.endSection();
        configPanel.beginSection("拾取、整理与自动化");
        for(Policy.Action a:new Policy.Action[]{Policy.Action.PICK,Policy.Action.SORT,Policy.Action.REFILL,Policy.Action.EXTRACT,Policy.Action.CRAFT})action(a);
        configPanel.endSection();
        configPanel.beginSection("主动使用与物品变化");
        for(Policy.Action a:new Policy.Action[]{Policy.Action.PLACE,Policy.Action.FOOD,Policy.Action.USE,Policy.Action.ATTACK,Policy.Action.BREAK,Policy.Action.DURABILITY,Policy.Action.CONVERT})action(a);
        configPanel.endSection();
        configPanel.beginSection("科技物品 · 标准 Forge 接口");
        for(Policy.Action a:new Policy.Action[]{Policy.Action.POWER,Policy.Action.CHARGE,Policy.Action.FLUID,Policy.Action.DATA})action(a);
        configPanel.endSection();
    }
    private void action(Policy.Action a){
        String[] names=override<0?new String[]{"禁止","允许"}:new String[]{protection.allow(-1,a)?"继承 · 允许":"继承 · 禁止","允许","禁止"};
        NfiButton b=choice(a.label,()->protection.mode(override,a),i->{protection.change(override,a,i);policyEdited=true;},names);
        if(Nfi.mandatory(a)){b.active=false;b.setMessage("服务器限制 · 禁止");}
        String help=ConfigHelp.action(a);
        if(a==Policy.Action.PICK && mc.field_71439_g!=null && !mc.func_71387_A() && ServerConfigAccess.snapshot()==null)
            help+="\n§e当前仅本地保护。服务器需安装同版 NFI 才能控制拾取。§r";
        b.setTooltip(help+(b.active?(override>=0?"\n单槽优先于个人全局。选「继承」才跟随全局。":""):"\n服务器已禁止此操作。"));
    }
    private void diagnostics(){
        addRow(configPanel,"手提包内部锁定",toggle(()->protection.handy,v->protection.handy=v,()->policyEdited=true).widget());
        addRow(configPanel,"异常自动报告",toggle(()->protection.autoReport(),v->protection.autoReport(v),()->policyEdited=true).widget());
        addRow(configPanel,"详细拦截日志",toggle(()->protection.trace,v->protection.trace=v,()->policyEdited=true).widget());
        NfiButton report=new NfiButton(0,0,1,20,"导出报告 · 已存 "+Audit.count()+" / 32",b->b.setMessage(Audit.export()?"已导出 · 已存 "+Audit.count()+" / 32":"导出失败，请检查日志"));
        report.setTooltip("config/NFI/diagnostics · 仅保留最新 32 份报告");
        addRow(configPanel,"最近事件 "+Audit.recent().size()+" / 32",report);
        NfiButton status=new NfiButton(0,0,1,20,Nfi.status(),b->{});status.active=false;
        addRow(configPanel,"同步状态",status);
        NfiButton hint=new NfiButton(0,0,1,20,Nfi.lockName()+" + 右键已锁玩家格",b->{});hint.active=false;
        addRow(configPanel,"单槽设置",hint);
        configPanel.beginSection("最近拦截与异常");
        for(String line:Audit.recent()){
            NfiButton row=new NfiButton(0,0,1,20,line.substring(10,Math.min(43,line.length())),b->{});
            row.setTooltip(line);addRow(configPanel,line.substring(0,8),row);
        }
        configPanel.endSection();
    }


    private void buildClientLogicControls() {
        showVisualFeedbackControl = toggle(() -> showVisualFeedbackDraft, value -> showVisualFeedbackDraft = value,
            this::markDirty);
        playSoundFeedbackControl = toggle(() -> playSoundFeedbackDraft, value -> playSoundFeedbackDraft = value, () -> {
            markDirty();
            updateLogicDependencies();
        });
        addHelpRow("logic.visual_feedback", showVisualFeedbackControl.widget());
        addHelpRow("logic.sound_feedback", playSoundFeedbackControl.widget());

        addHelpRow("nfi14.hud",toggle(()->hudDraft,v->hudDraft=v,this::markDirty).widget());
        addHelpRow("nfi14.bogo",toggle(()->bogoDraft,v->bogoDraft=v,this::markDirty).widget());
        int soundWidth = configPanel.controlWidth();
        feedbackSoundControl = new NfiSearchDropdown<>(fontRenderer, 0, 0, soundWidth,
            NfiValueBinding.unchecked(() -> feedbackSoundDraft, value -> feedbackSoundDraft = value,
                () -> new NeoFavoriteItemsConfig().feedback.feedbackSound, this::markDirty),
            value -> value == null ? "" : value, java.util.function.Function.identity(),
            this::soundIdPage, NfiSearchDropdown.Options.searchableLazyQuery(),
            I18n.func_135052_a("screen.neo_favorite_items.no_more"));
        feedbackSoundControl.setOptionAction(NfiCanvases.PLAY, this::previewSound);
        feedbackSoundControl.setOptionTooltipFactory(this::soundSubtitle);
        addHelpRow("logic.sound_id",
            feedbackSoundControl.group(), feedbackSoundControl.widgets());

        feedbackVolumeControl = new NfiSlider(0, 0, 1, 20, 0.0D, 1.0D,
            NfiValueBinding.unchecked(() -> (double) feedbackVolumeDraft, value -> feedbackVolumeDraft = value.floatValue(),
                () -> 0.5D, this::markDirty),
            value -> I18n.func_135052_a("screen.neo_favorite_items.logic.volume_value", Math.round(value * 100.0D)));
        feedbackPitchControl = new NfiSlider(0, 0, 1, 20, 0.0D, 2.0D,
            NfiValueBinding.unchecked(() -> (double) feedbackPitchDraft, value -> feedbackPitchDraft = value.floatValue(),
                () -> 1.0D, this::markDirty),
            value -> I18n.func_135052_a("screen.neo_favorite_items.logic.pitch_value", String.format(java.util.Locale.ROOT, "%.2f", value)));
        addHelpRow("logic.volume", feedbackVolumeControl);
        addHelpRow("logic.pitch", feedbackPitchControl);
        soundDependentControls.clear();
        soundDependentControls.addAll(feedbackSoundControl.widgets());
        soundDependentControls.add(feedbackVolumeControl);
        soundDependentControls.add(feedbackPitchControl);
        updateLogicDependencies();
    }

    private void buildServerRuleControls() {
        if (serverRulesDraft == null || !(ServerConfigAccess.snapshot()!=null)) return;
        serverRuleControls.clear();
        NfiToggle autoUnlock = serverToggle(() -> serverRulesDraft.autoUnlockEmptySlots,
            value -> serverRulesDraft.autoUnlockEmptySlots = value, this::updateServerDependencies);
        NfiToggle lockEmpty = serverToggle(() -> serverRulesDraft.lockEmptySlots,
            value -> serverRulesDraft.lockEmptySlots = value, this::updateServerDependencies);
        NfiToggle allowIntoEmpty = serverToggle(() -> serverRulesDraft.allowItemsIntoLockedEmptySlots,
            value -> serverRulesDraft.allowItemsIntoLockedEmptySlots = value, () -> {});
        addServerRow("auto_unlock_empty", autoUnlock.widget());
        addServerRow("lock_empty", lockEmpty.widget());
        addServerRow("allow_into_locked_empty", allowIntoEmpty.widget());
        addServerToggle("prevent_click", () -> serverRulesDraft.preventClick, value -> serverRulesDraft.preventClick = value);
        addServerToggle("prevent_drop", () -> serverRulesDraft.preventDrop, value -> serverRulesDraft.preventDrop = value);
        addServerToggle("prevent_quick_move", () -> serverRulesDraft.preventQuickMove, value -> serverRulesDraft.preventQuickMove = value);
        addServerToggle("prevent_shift_click", () -> serverRulesDraft.preventShiftClick, value -> serverRulesDraft.preventShiftClick = value);
        addServerToggle("prevent_drag", () -> serverRulesDraft.preventDrag, value -> serverRulesDraft.preventDrag = value);
        addServerToggle("prevent_swap", () -> serverRulesDraft.preventSwap, value -> serverRulesDraft.preventSwap = value);
        addServerToggle("allow_bypass", () -> serverRulesDraft.allowBypassWithKey, value -> serverRulesDraft.allowBypassWithKey = value);
        choice("收藏状态移动方式", () -> MOVE_BEHAVIORS.indexOf(serverRulesDraft.moveBehavior),
            i -> { serverRulesDraft.moveBehavior = MOVE_BEHAVIORS.get(i); editedServer = true; },
            "跟随物品", "固定在槽位").active = ServerConfigAccess.canEdit();
        choice("数据保存",()->persist?0:1,i->{persist=i==0;editedServer=true;},"双端持久化","仅客户端保存").active=ServerConfigAccess.canEdit();
        choice("死亡保护",()->deathMode,i->{deathMode=i;editedServer=true;},"遵循游戏规则","保留锁定状态","保留锁定物品").active=ServerConfigAccess.canEdit();
        serverRuleControls.add(lockEmpty.widget());
        serverRuleControls.add(allowIntoEmpty.widget());
        updateServerDependencies();
    }

    private void addHelpRow(String key, NfiWidget widget) {
        if (widget.tooltip()==null) widget.setTooltip(ConfigHelp.setting(key));
        addRow(configPanel,I18n.func_135052_a(key.startsWith("nfi14.")?key:"screen.neo_favorite_items."+key),widget);
    }
    private void addHelpRow(String key,NfiWidgetGroup group,List<NfiWidget> widgets){
        for(NfiWidget w:widgets)if(w.tooltip()==null)w.setTooltip(ConfigHelp.setting(key));
        addRow(configPanel,I18n.func_135052_a("screen.neo_favorite_items."+key),group,widgets);
    }
    private void addRow(NfiConfigPanel panel, String label, NfiWidget widget) {
        if(widget.tooltip()==null)widget.setTooltip(ConfigHelp.setting(label));
        addRenderableWidget(widget);
        panel.add(new NfiConfigRow(label, widget));
    }

    private void addRow(NfiConfigPanel panel, String label, NfiWidgetGroup group, List<NfiWidget> widgets) {
        widgets.forEach(this::addRenderableWidget);
        panel.add(new NfiConfigRow(label, group, widgets));
    }

    private void clearPageControlReferences() {
        layerControls.clear();
        profileTabs = null;
        themeControl = null;
        previewModeControl = null;
        feedbackSoundControl = null;
        soundDependentControls.clear();
        serverRuleControls.clear();
    }

    private NfiValueBinding<ConfigPage> pageBinding() {
        return NfiValueBinding.unchecked(() -> configPage, value -> {
            if (value != ConfigPage.SERVER_RULES || (ServerConfigAccess.snapshot()!=null)) configPage = value;
        },
            () -> ConfigPage.RENDERING, () -> {
                rebuildRenderingPage();
            });
    }

    private String pageLabel(ConfigPage page) {
        if(page==ConfigPage.PROTECTION&&override>=0)return "单槽 #"+override;
        return I18n.func_135052_a("screen.neo_favorite_items.page." + page.name().toLowerCase(java.util.Locale.ROOT));
    }

    private NfiToggle toggle(java.util.function.Supplier<Boolean> getter,
                             java.util.function.Consumer<Boolean> setter, Runnable changed) {
        return new NfiToggle(0, 0, 1, 20,
            NfiValueBinding.unchecked(getter, setter, () -> false, changed),
            value -> I18n.func_135052_a(value ? "options.on" : "options.off"));
    }

    private NfiToggle serverToggle(java.util.function.Supplier<Boolean> getter,
                                   java.util.function.Consumer<Boolean> setter, Runnable after) {
        return toggle(getter, setter, () -> {
            markDirty();
            after.run();
        });
    }

    private void addServerToggle(String key, java.util.function.Supplier<Boolean> getter,
                                 java.util.function.Consumer<Boolean> setter) {
        addServerRow(key, serverToggle(getter, setter, () -> {}).widget());
    }

    private void addServerRow(String key, NfiWidget widget) {
        widget.setTooltip(ConfigHelp.setting(key));
        widget.active=ServerConfigAccess.canEdit();
        addRow(configPanel, I18n.func_135052_a("screen.neo_favorite_items.server." + key), widget);
    }

    private void updateLogicDependencies() {
        soundDependentControls.forEach(widget -> widget.active = playSoundFeedbackDraft);
    }

    private void updateServerDependencies() {
        if (serverRuleControls.size() < 2 || serverRulesDraft == null) return;
        boolean emptyLocksAllowed = ServerConfigAccess.canEdit() && !serverRulesDraft.autoUnlockEmptySlots;
        serverRuleControls.get(0).active = emptyLocksAllowed;
        serverRuleControls.get(1).active = emptyLocksAllowed && serverRulesDraft.lockEmptySlots;
    }

    private NfiValueBinding<PreviewMode> profileBinding() {
        return NfiValueBinding.unchecked(
            () -> profileTab,
            value -> { profileTab = value; layerIndex = 0; },
            () -> PreviewMode.NORMAL,
            this::rebuildRenderingPage
        );
    }

    private NfiValueBinding<OverlayMaterialMode> materialModeBinding(OverlayProfileConfig profile) {
        return NfiValueBinding.unchecked(
            () -> profile.materialMode,
            value -> {
                profile.materialMode = value;
                if (value == OverlayMaterialMode.MATERIAL && (OverlayTextureCatalog.NO_MATERIAL.equals(profile.materialId)
                    || OverlayTextureCatalog.presetStyle(profile.materialId) == NeoFavoriteItemsConfig.OverlayStyle.COLOR_OVERLAY)) {
                    profile.materialId = OverlayTextureCatalog.presetId(NeoFavoriteItemsConfig.OverlayStyle.MARK);
                    profile.style = NeoFavoriteItemsConfig.OverlayStyle.MARK;
                }
            },
            () -> OverlayMaterialMode.MATERIAL,
            () -> {
                markDirty();
                syncMaterialControlAvailability();
            }
        );
    }

    private NfiValueBinding<String> materialBinding(OverlayProfileConfig profile) {
        return NfiValueBinding.unchecked(() -> profile.materialId, value -> {
            profile.materialId = value;
            NeoFavoriteItemsConfig.OverlayStyle preset = OverlayTextureCatalog.presetStyle(value);
            if (preset != null) profile.style = preset;
        }, () -> profile.materialId, this::markDirty);
    }

    private List<String> materialValues() {
        List<String> values = new java.util.ArrayList<>(OverlayTextureCatalog.presetIds());
        mycraft.yuyears.neofavoriteitems.render.CustomAssetRegistry registry = PlatformFavoriteSupport.getCustomAssetRegistry();
        if (registry != null) registry.entries().forEach(entry -> values.add(entry.id()));
        return values;
    }

    private String materialLabel(String id) {
        NeoFavoriteItemsConfig.OverlayStyle style = OverlayTextureCatalog.presetStyle(id);
        if (OverlayTextureCatalog.NO_MATERIAL.equals(id)) return I18n.func_135052_a("screen.neo_favorite_items.material_mode.no_material");
        if (style != null) return "*" + style.name() + "*";
        if (id != null && id.startsWith("preset:")) {
            return "*" + id.substring("preset:".length()).toUpperCase(java.util.Locale.ROOT) + "*";
        }
        return id == null ? "" : id.replace("custom:", "");
    }

    private NfiValueBinding<OverlayProfileConfig.OpacityBehavior> opacityBehaviorBinding(OverlayProfileConfig profile) {
        return NfiValueBinding.unchecked(() -> profile.opacityBehavior, v -> profile.opacityBehavior = v,
            () -> OverlayProfileConfig.OpacityBehavior.FIXED, this::markDirty);
    }

    private NfiValueBinding<OverlayPlacement.Anchor> anchorBinding(OverlayProfileConfig profile) {
        return NfiValueBinding.unchecked(() -> profile.anchor, v -> profile.anchor = v,
            () -> OverlayPlacement.Anchor.SLOT_TOP_LEFT, this::markDirty);
    }

    private NfiNumberField<Float> numberField(NfiValueBinding<Float> binding) {
        return new NfiNumberField<Float>(fontRenderer, 0, 0, 1, 20, "", binding, Float::parseFloat, value -> value.toString());
    }

    private NfiValueBinding<Float> floatBinding(java.util.function.Supplier<Float> getter,
                                                java.util.function.Consumer<Float> setter,
                                                float fallback, float min) {
        return new NfiValueBinding<>(getter, setter, () -> fallback, value -> value != null && Float.isFinite(value) && value >= min
            ? mycraft.yuyears.neofavoriteitems.client.ui.binding.NfiValidationResult.ok()
            : mycraft.yuyears.neofavoriteitems.client.ui.binding.NfiValidationResult.error(I18n.func_135052_a("screen.neo_favorite_items.invalid_number")), this::markDirty);
    }

    private NfiValueBinding<Float> offsetXBinding(OverlayProfileConfig p) { return floatBinding(() -> p.offsetX, v -> p.offsetX = v, 0.0f, -1024.0f); }
    private NfiValueBinding<Float> offsetYBinding(OverlayProfileConfig p) { return floatBinding(() -> p.offsetY, v -> p.offsetY = v, 0.0f, -1024.0f); }
    private NfiValueBinding<Float> widthBinding(OverlayProfileConfig p) { return floatBinding(() -> p.width, v -> p.width = v, 16.0f, 0.01f); }
    private NfiValueBinding<Float> heightBinding(OverlayProfileConfig p) { return floatBinding(() -> p.height, v -> p.height = v, 16.0f, 0.01f); }
    private NfiValueBinding<Float> scaleBinding(OverlayProfileConfig p) { return floatBinding(() -> p.scale, v -> p.scale = v, 1.0f, 0.01f); }
    private NfiValueBinding<Float> rotationBinding(OverlayProfileConfig p) { return floatBinding(() -> p.rotationDegrees, v -> p.rotationDegrees = v, 0.0f, -360.0f); }
    private NfiValueBinding<Float> zIndexBinding(OverlayProfileConfig p) { return floatBinding(() -> (float) p.zIndex, v -> p.zIndex = normalizeZ(v), 2.0f, 0.0f); }
    private int normalizeZ(float value) {
        int normalized = (int) Compat.clamp(value, 0.0f, 1000.0f);
        return normalized == 1 ? 2 : normalized;
    }
    private NfiValueBinding<Boolean> overflowBinding(OverlayProfileConfig p) { return NfiValueBinding.unchecked(() -> p.allowOverflow, v -> p.allowOverflow = v, () -> false, this::markDirty); }
    private NfiValueBinding<Boolean> clipBinding(OverlayProfileConfig p) { return NfiValueBinding.unchecked(() -> p.clipToSlot, v -> p.clipToSlot = v, () -> false, this::markDirty); }

    private void resetActivePage() {
        if (configPage == ConfigPage.RENDERING) {
            OverlayProfileConfig defaultProfile = ((profileTab == PreviewMode.NORMAL) ? (OverlayProfileConfig.defaultLocked()) :
            (profileTab == PreviewMode.CTRL) ? (OverlayProfileConfig.defaultBypass()) :
            (profileTab == PreviewMode.ALT) ? (OverlayProfileConfig.defaultLockable()) :
            OverlayProfileConfig.defaultUnlockable());
            activeProfile().copyFrom(defaultProfile);
            syncDraftLegacyProfiles();
            syncControls();
        } else if (configPage == ConfigPage.CLIENT_LOGIC) {
            NeoFavoriteItemsConfig.Feedback defaults = new NeoFavoriteItemsConfig().feedback;
            showVisualFeedbackDraft = defaults.showVisualFeedback;
            playSoundFeedbackDraft = defaults.playSoundFeedback;
            hudDraft=true;bogoDraft=false;feedbackSoundDraft = defaults.feedbackSound;
            feedbackVolumeDraft = defaults.feedbackVolume;
            feedbackPitchDraft = defaults.feedbackPitch;
            rebuildRenderingPage();
        } else if(configPage==ConfigPage.PROTECTION){
            protection.reset(override);policyEdited=true;rebuildRenderingPage();return;
        } else if(configPage==ConfigPage.DIAGNOSTICS){
            protection.handy=true;protection.trace=false;protection.autoReport(true);policyEdited=true;rebuildRenderingPage();return;
        } else if ((ServerConfigAccess.snapshot()!=null)) {
            deathMode=Nfi.death();persist=Nfi.persist();
            serverRulesDraft = ServerRulesDraft.from(ServerConfigAccess.snapshot());
            rebuildRenderingPage();
        }
        markDirty();
    }

    private NfiValueBinding<NfiUiTheme> themeBinding() {
        return NfiValueBinding.unchecked(() -> theme, value -> theme = value, () -> NfiUiTheme.DEFAULT, this::markDirty);
    }

    private NfiValueBinding<OverlayColorMode> colorModeBinding(OverlayProfileConfig p) {
        return NfiValueBinding.unchecked(
            () -> p.colorMode,
            value -> p.colorMode = value,
            () -> OverlayColorMode.MULTIPLY,
            this::markDirty
        );
    }

    private NfiValueBinding<PreviewMode> previewModeBinding() {
        return NfiValueBinding.unchecked(
            () -> previewMode,
            value -> previewMode = value,
            () -> PreviewMode.NORMAL,
            () -> {}
        );
    }

    private NfiValueBinding<Double> opacityBinding(OverlayProfileConfig p) {
        return NfiValueBinding.unchecked(
            () -> (double) p.opacity,
            value -> p.opacity = (float) Compat.clamp(value, 0.0D, 1.0D),
            () -> 0.7D,
            this::markDirty
        );
    }

    private NfiValueBinding<Integer> colorBinding(OverlayProfileConfig p) {
        return NfiValueBinding.unchecked(
            () -> p.color,
            value -> p.color = value,
            () -> new NeoFavoriteItemsConfig().overlay.locked.color,
            this::markDirty
        );
    }

    private void markDirty() {
        if (configPage == ConfigPage.SERVER_RULES) {
            editedServer = true;
            return;
        }
        editedClient = true;
        applyClientDraftToConfig();
        ConfigManager.getInstance().markRuntimeConfigChanged();
        ConfigManager.getInstance().setDraftDirty(true);
        lastDraftMutationNanos = System.nanoTime();
    }

    private void buildLayerControls() {
        List<OverlayProfileConfig> layers = activeLayers();
        // Stable outer container keeps Layer nodes and add action in one tree branch.
        NfiConfigSection layerList = configPanel.beginSection(
            I18n.func_135052_a("screen.neo_favorite_items.layer_label"),
            "layer-list." + profileTab.name().toLowerCase(java.util.Locale.ROOT));
        layerList.setExpandedSilently(true);
        // Each layer is a child section; selected layer owns the editable groups.
        for (int i = 0; i < layers.size(); i++) {
            final int target = i;
            String key = "layer." + profileTab.name().toLowerCase(java.util.Locale.ROOT) + "." + i;
            NfiConfigSection layerSection = configPanel.beginSection(
                I18n.func_135052_a("screen.neo_favorite_items.layer.name", i + 1), key);
            if (i > 0) {
                NfiButton remove = new NfiButton(0, 0, 20, 20, ("x"), ignored -> removeLayer(target));
                remove.setTooltip("移除此图层，其他图层保留。");
                remove.setPlain(true);
                layerSection.setTrailingWidget(remove);
            }
            layerSection.setToggleListener(() -> {
                if (layerIndex != target) {
                    closeTransientPopups();
                    layerIndex = target;
                    // All layers already own real controls. Switching target must
                    // not rebuild the tree: rebuilding resets widget visibility
                    // while another layer may be expanded off-screen.
                    syncControls();
                }
            });
            // Build real controls for every layer. Each binding captures this
            // layer's config object, so scrolling or switching layers cannot
            // invalidate another layer's expanded subtree.
            buildRenderingControls(layers.get(i));
            configPanel.endSection();
        }
        if (layers.size() < OverlayLayerList.MAX_LAYERS) {
            NfiButton add = new NfiButton(0, 0, configPanel.controlWidth(), 20,
                I18n.func_135052_a("screen.neo_favorite_items.add_layer"), ignored -> addLayer());
            add.setTooltip("为当前标记状态添加一层图案。");
            addRenderableWidget(add);
            configPanel.addLeftWidget(add);
        }
        configPanel.endSection();
    }

    private List<OverlayProfileConfig> activeLayers() {
        return layerDrafts.computeIfAbsent(profileTab, ignored -> new java.util.ArrayList<>(((profileTab == PreviewMode.NORMAL) ? (OverlayLayerList.normalize(ConfigManager.getInstance().getConfig().overlay.lockedLayers, OverlayProfileConfig::defaultLocked)) :
            (profileTab == PreviewMode.CTRL) ? (OverlayLayerList.normalize(ConfigManager.getInstance().getConfig().overlay.bypassLayers, OverlayProfileConfig::defaultBypass)) :
            (profileTab == PreviewMode.ALT) ? (OverlayLayerList.normalize(ConfigManager.getInstance().getConfig().overlay.lockableLayers, OverlayProfileConfig::defaultLockable)) :
            OverlayLayerList.normalize(ConfigManager.getInstance().getConfig().overlay.unlockableLayers, OverlayProfileConfig::defaultUnlockable))));
    }

    private void selectLayer(int index) {
        layerIndex = Compat.clamp(index, 0, activeLayers().size() - 1);
        rebuildRenderingPage();
    }

    private void addLayer() {
        if (!layerActionReady()) return;
        List<OverlayProfileConfig> layers = activeLayers();
        if (layers.size() >= OverlayLayerList.MAX_LAYERS) return;
        layers.add(defaultLayerFor(profileTab));
        markDirty();
        lastLayerActionNanos = System.nanoTime();
        rebuildRenderingPage();
    }

    private void removeLayer(int index) {
        if (!layerActionReady()) return;
        List<OverlayProfileConfig> layers = activeLayers();
        if (index <= 0 || index >= layers.size()) return;
        layers.remove(index);
        closeTransientPopups();
        String prefix = "layer." + profileTab.name().toLowerCase(java.util.Locale.ROOT) + "." + index;
        sectionExpansion.keySet().removeIf(key -> key.equals(prefix) || key.startsWith(prefix + "."));
        layerIndex = Math.min(layerIndex, layers.size() - 1);
        markDirty();
        lastLayerActionNanos = System.nanoTime();
        rebuildRenderingPage();
    }

    private boolean layerActionReady() {
        return System.nanoTime() - lastLayerActionNanos >= 200_000_000L;
    }

    private void closeTransientPopups() {
        layerControls.values().stream().map(LayerControlSet::material)
            .filter(java.util.Objects::nonNull).forEach(NfiDropdown::close);
        if (feedbackSoundControl != null) feedbackSoundControl.close();
        layerControls.values().forEach(controls -> controls.colorPicker().close());
        setFocused(null);
        dropdownCapturedMouse = false;
    }

    private static OverlayProfileConfig defaultLayerFor(PreviewMode mode) {
        return ((mode == PreviewMode.NORMAL) ? (OverlayProfileConfig.defaultLocked()) :
            (mode == PreviewMode.CTRL) ? (OverlayProfileConfig.defaultBypass()) :
            (mode == PreviewMode.ALT) ? (OverlayProfileConfig.defaultLockable()) :
            OverlayProfileConfig.defaultUnlockable());
    }

    private void rebuildRenderingPage() {
        rebuildRequested = true;
    }

    private void rebuildWidgetsNow() {
        rebuildRequested = false;
        if (configPanel != null) configPanel.hideAllSectionWidgets();
        clearWidgets();
        init();
    }

    private void loadDraft() {
        protection.from(Policy.client);policyEdited=false;deathMode=Nfi.death();persist=Nfi.persist();
        hudDraft=Nfi.hud();bogoDraft=Nfi.bogo();
        // Every screen opening starts collapsed; expansion state is session-local.
        sectionExpansion.clear();
        NeoFavoriteItemsConfig config = ConfigManager.getInstance().getConfig();
        try {
            theme = NfiUiTheme.valueOf(config.feedback.uiTheme);
        } catch (IllegalArgumentException ignored) {
            theme = NfiUiTheme.DEFAULT;
        }
        NeoFavoriteItemsConfig.Overlay overlay = config.overlay;
        lockedProfile = overlay.locked.copy();
        bypassProfile = overlay.bypass.copy();
        lockableProfile = overlay.lockable.copy();
        unlockableProfile = overlay.unlockable.copy();
        layerDrafts.clear();
        layerDrafts.put(PreviewMode.NORMAL, new java.util.ArrayList<>(overlay.layers(OverlayMode.LOCKED)));
        layerDrafts.put(PreviewMode.CTRL, new java.util.ArrayList<>(overlay.layers(OverlayMode.BYPASS_LOCKED)));
        layerDrafts.put(PreviewMode.ALT, new java.util.ArrayList<>(overlay.layers(OverlayMode.LOCKABLE)));
        layerDrafts.put(PreviewMode.UNLOCKABLE, new java.util.ArrayList<>(overlay.layers(OverlayMode.UNLOCKABLE)));
        showVisualFeedbackDraft = config.feedback.showVisualFeedback;
        playSoundFeedbackDraft = config.feedback.playSoundFeedback;
        feedbackSoundDraft = config.feedback.feedbackSound;
        feedbackVolumeDraft = config.feedback.feedbackVolume;
        feedbackPitchDraft = config.feedback.feedbackPitch;
        if (ServerConfigAccess.snapshot() != null) {
            serverRulesDraft = ServerRulesDraft.from(ServerConfigAccess.snapshot());
        }
        ConfigManager.getInstance().setDraftDirty(false);
        if (openedSnapshot == null) openedSnapshot = ClientDraftSnapshot.capture(config);
    }

    private void reloadDraft() {
        ConfigManager.getInstance().reload();
        ServerConfigAccess.request();
        openedSnapshot = null;
        autoSavedDraft = editedClient = editedServer = false;
        loadDraft();
        rebuildRenderingPage();
    }

    private void applyDraft() {
        if(policyEdited)Nfi.commitRules(protection,override);
        Nfi.preferences(hudDraft,bogoDraft);
        applyClientDraftToConfig();
        ConfigManager.getInstance().saveClientConfig();
        if (editedServer && serverRulesDraft != null && ServerConfigAccess.canEdit()) {
            Nfi.serverDraft(persist,deathMode);
            ServerConfigAccess.submit(serverRulesDraft.toSnapshot());
        }
        autoSavedDraft = editedClient = editedServer = false;
        ConfigManager.getInstance().setDraftDirty(false);
        policyEdited=false;
        protection.from(Policy.client);
        openedSnapshot=ClientDraftSnapshot.capture(ConfigManager.getInstance().getConfig());
        lastDraftMutationNanos=0L;
        appliedUntil=Minecraft.func_71386_F()+1600L;
    }

    private void keepDraft() {
        ConfigManager.getInstance().keepDraftAfterExternalChange();
        lastDraftMutationNanos = System.nanoTime() - 400_000_000L;
    }

    private void applyClientDraftToConfig() {
        NeoFavoriteItemsConfig config = ConfigManager.getInstance().getConfig();
        NeoFavoriteItemsConfig.Overlay overlay = config.overlay;
        syncDraftLegacyProfiles();
        overlay.locked.copyFrom(lockedProfile);
        overlay.bypass.copyFrom(bypassProfile);
        overlay.lockable.copyFrom(lockableProfile);
        overlay.unlockable.copyFrom(unlockableProfile);
        overlay.lockedLayers = Compat.copy(layerDrafts.getOrDefault(PreviewMode.NORMAL, java.util.Arrays.asList(lockedProfile.copy())));
        overlay.bypassLayers = Compat.copy(layerDrafts.getOrDefault(PreviewMode.CTRL, java.util.Arrays.asList(bypassProfile.copy())));
        overlay.lockableLayers = Compat.copy(layerDrafts.getOrDefault(PreviewMode.ALT, java.util.Arrays.asList(lockableProfile.copy())));
        overlay.unlockableLayers = Compat.copy(layerDrafts.getOrDefault(PreviewMode.UNLOCKABLE, java.util.Arrays.asList(unlockableProfile.copy())));
        config.feedback.showVisualFeedback = showVisualFeedbackDraft;
        config.feedback.playSoundFeedback = playSoundFeedbackDraft;
        config.feedback.feedbackSound = feedbackSoundDraft;
        config.feedback.feedbackVolume = Compat.clamp(feedbackVolumeDraft, 0.0f, 1.0f);
        config.feedback.feedbackPitch = Compat.clamp(feedbackPitchDraft, 0.0f, 2.0f);
        config.feedback.uiTheme = theme.name();
    }

    private void syncDraftLegacyProfiles() {
        if (layerDrafts.get(PreviewMode.NORMAL) != null && !layerDrafts.get(PreviewMode.NORMAL).isEmpty()) lockedProfile.copyFrom(layerDrafts.get(PreviewMode.NORMAL).get(0));
        if (layerDrafts.get(PreviewMode.CTRL) != null && !layerDrafts.get(PreviewMode.CTRL).isEmpty()) bypassProfile.copyFrom(layerDrafts.get(PreviewMode.CTRL).get(0));
        if (layerDrafts.get(PreviewMode.ALT) != null && !layerDrafts.get(PreviewMode.ALT).isEmpty()) lockableProfile.copyFrom(layerDrafts.get(PreviewMode.ALT).get(0));
        if (layerDrafts.get(PreviewMode.UNLOCKABLE) != null && !layerDrafts.get(PreviewMode.UNLOCKABLE).isEmpty()) unlockableProfile.copyFrom(layerDrafts.get(PreviewMode.UNLOCKABLE).get(0));
    }

    @Override
    public void onClose() {
        stopSoundPreview();
        if (editedClient && openedSnapshot != null) {
            ConfigManager manager = ConfigManager.getInstance();
            if (manager.isExternalChangeDetected()) {
                manager.reload();
            } else {
                openedSnapshot.restore(manager.getConfig());
                if (autoSavedDraft) manager.saveClientConfig();
                else manager.markRuntimeConfigChanged();
            }
        }
        ConfigManager.getInstance().setDraftDirty(false);
        mc.func_147108_a(previousScreen);
    }

    private static final class ClientDraftSnapshot {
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

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        NfiColorPicker colorPicker = openPicker();
        if (colorPicker != null) {
            boolean handled = colorPicker.mouseClicked(mouseX, mouseY, button);
            setFocused(colorPicker.activePopupWidget());
            if (!handled) setFocused(null);
            return handled;
        }
        if (feedbackSoundControl != null && feedbackSoundControl.isOpen()) {
            dropdownCapturedMouse = true;
            handleFeedbackSoundClick(mouseX, mouseY, button);
            return true;
        }
        NfiDropdown<String> openMaterial = layerControls.values().stream()
            .map(LayerControlSet::material).filter(java.util.Objects::nonNull)
            .filter(NfiDropdown::isOpen).findFirst().orElse(null);
        if (openMaterial != null) {
            dropdownCapturedMouse = true;
            openMaterial.mouseClicked(mouseX, mouseY, button);
            setFocused(openMaterial.button());
            return true;
        }
        for (LayerControlSet controls : layerControls.values()) {
            NfiDropdown<String> material = controls.material();
            if (material != null && material.button().visible && material.button().active
                && material.button().isMouseOver(mouseX, mouseY)) {
                // Handle trigger explicitly; relying on Screen widget dispatch can
                // miss composite dropdowns after nested reflow.
                material.mouseClicked(mouseX, mouseY, button);
                if (!material.isOpen()) material.open();
                material.layoutPopup(height);
                dropdownCapturedMouse = material.isOpen();
                if (feedbackSoundControl != null) feedbackSoundControl.close();
                setFocused(material.button());
                return true;
            }
        }
        if (feedbackSoundControl != null && feedbackSoundControl.trigger().visible && feedbackSoundControl.trigger().active
            && feedbackSoundControl.mouseClicked(mouseX, mouseY, button)) {
            dropdownCapturedMouse = feedbackSoundControl.isOpen();
            layerControls.values().forEach(controls -> controls.material().close());
            focusFeedbackSoundControl();
            return true;
        }
        if (configPanel != null && configPanel.mouseClicked(mouseX, mouseY, button)) {
            setFocused(null);
            return true;
        }
        boolean handled = super.mouseClicked(mouseX, mouseY, button);
        if (!handled) setFocused(null);
        return handled;
    }

    private void handleFeedbackSoundClick(double mouseX, double mouseY, int button) {
        feedbackSoundControl.mouseClicked(mouseX, mouseY, button);
        focusFeedbackSoundControl();
    }

    private void focusFeedbackSoundControl() {
        setFocused(feedbackSoundControl.searchBox().isFocused()
            ? feedbackSoundControl.searchBox()
            : feedbackSoundControl.trigger());
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        NfiColorPicker colorPicker = openPicker();
        if (colorPicker != null) return colorPicker.mouseReleased(mouseX, mouseY, button);
        if (dropdownCapturedMouse) {
            dropdownCapturedMouse = false;
            return true;
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        NfiColorPicker colorPicker = openPicker();
        if (colorPicker != null) return colorPicker.mouseDragged(mouseX, mouseY, button, dragX, dragY);
        if (dropdownCapturedMouse) return true;
        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    @Override
    public boolean keyPressed(int keyCode, char character) {
        NfiColorPicker colorPicker = openPicker();
        if (keyCode == Keyboard.KEY_ESCAPE && colorPicker != null) {
            colorPicker.close();
            return true;
        }
        if (layerControls.values().stream().map(LayerControlSet::material)
            .filter(java.util.Objects::nonNull).anyMatch(control -> control.keyPressed(keyCode))) return true;
        if (feedbackSoundControl != null && feedbackSoundControl.keyPressed(keyCode)) return true;
        return super.keyPressed(keyCode, character);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalDelta, double verticalDelta) {
        if (feedbackSoundControl != null && feedbackSoundControl.isOpen()) {
            feedbackSoundControl.mouseScrolled(mouseX, mouseY, verticalDelta);
            return true;
        }
        if (layerControls.values().stream().map(LayerControlSet::material)
            .filter(java.util.Objects::nonNull).anyMatch(control -> {
                if (!control.isOpen()) return false;
                control.mouseScrolled(mouseX, mouseY, verticalDelta);
                return true;
            })) {
            return true;
        }
        if (layerControls.values().stream().map(LayerControlSet::material)
            .filter(java.util.Objects::nonNull).anyMatch(control -> control.mouseScrolled(mouseX, mouseY, verticalDelta))) return true;
        if (feedbackSoundControl != null && feedbackSoundControl.mouseScrolled(mouseX, mouseY, verticalDelta)) return true;
        if (configPanel != null && configPanel.mouseScrolled(mouseX, mouseY, verticalDelta)) {
            layerControls.values().stream().map(LayerControlSet::material)
                .filter(java.util.Objects::nonNull).forEach(control -> { control.close(); control.layoutPopup(height); });
            layerControls.values().forEach(controls -> controls.colorPicker().close());
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, horizontalDelta, verticalDelta);
    }

    private void refreshAssets() {
        mycraft.yuyears.neofavoriteitems.render.CustomAssetRegistry registry = PlatformFavoriteSupport.getCustomAssetRegistry();
        if (registry == null) {
            assetSummary = I18n.func_135052_a("screen.neo_favorite_items.assets_unavailable");
            return;
        }
        mycraft.yuyears.neofavoriteitems.render.CustomTextureManager.RefreshResult textureRefresh = PlatformFavoriteSupport.refreshCustomTextures();
        drawEngine.clearTextureCache();
        java.util.List<mycraft.yuyears.neofavoriteitems.render.CustomAssetEntry> entries = textureRefresh == null ? registry.refresh() : textureRefresh.entries();
        assetSummary = entries.isEmpty()
            ? I18n.func_135052_a("screen.neo_favorite_items.assets_none")
            : I18n.func_135052_a("screen.neo_favorite_items.assets_count", entries.size());
        String message = I18n.func_135052_a("screen.neo_favorite_items.refresh_assets_count", entries.size());
        layerControls.values().forEach(controls -> controls.refresh().setMessage(message));
        layerControls.values().stream().map(LayerControlSet::material)
            .filter(java.util.Objects::nonNull).forEach(control -> { control.setValues(materialValues()); control.layoutPopup(height); });
        syncMaterialControlAvailability();
    }

    private void syncMaterialPopupBounds() {
        layerControls.values().stream().map(LayerControlSet::material)
            .filter(java.util.Objects::nonNull).forEach(NfiDropdown::syncPopupToButton);
    }

    private void syncControls() {
        if (configTabs != null) configTabs.syncFromBinding();
        if (profileTabs == null) return;
        profileTabs.syncFromBinding();
        LayerControlSet controls = layerControls.get(activeProfile());
        if (controls == null) return;
        controls.style().syncFromBinding();
        if (controls.material() != null) controls.material().syncFromBinding();
        syncMaterialControlAvailability();
        controls.colorMode().syncFromBinding();
        if (controls.opacityBehavior() != null) controls.opacityBehavior().syncFromBinding();
        if (controls.anchor() != null) controls.anchor().syncFromBinding();
        themeControl.syncFromBinding();
        previewModeControl.syncFromBinding();
        controls.opacity().syncFromBinding();
        controls.colorPicker().syncFromBinding();
        controls.offsetX().syncFromBinding(); controls.offsetY().syncFromBinding(); controls.width().syncFromBinding();
        controls.height().syncFromBinding(); controls.scale().syncFromBinding(); controls.rotation().syncFromBinding();
        controls.zIndex().syncFromBinding(); controls.overflow().syncFromBinding(); controls.clip().syncFromBinding();
    }

    private void syncMaterialControlAvailability() {
        layerControls.forEach((profile, controls) -> {
            boolean enabled = profile.materialMode == OverlayMaterialMode.MATERIAL;
            controls.material().button().active = enabled;
            if (!enabled) controls.material().close();
        });
    }

    private NfiColorPicker openPicker() {
        for (LayerControlSet layer : layerControls.values()) {
            if (layer.colorPicker().isOpen()) return layer.colorPicker();
        }
        return null;
    }

    private String profileLabel(PreviewMode mode) {
        return ((mode == PreviewMode.NORMAL) ? (I18n.func_135052_a("screen.neo_favorite_items.tab.normal")) :
            (mode == PreviewMode.CTRL) ? (I18n.func_135052_a("screen.neo_favorite_items.tab.ctrl")) :
            (mode == PreviewMode.ALT) ? (I18n.func_135052_a("screen.neo_favorite_items.tab.alt_lock")) :
            I18n.func_135052_a("screen.neo_favorite_items.tab.alt_unlock"));
    }

    private OverlayProfileConfig activeProfile() {
        List<OverlayProfileConfig> layers = activeLayers();
        return layers.get(Compat.clamp(layerIndex, 0, layers.size() - 1));
    }

    @Override
    public void render(NfiGraphics graphics, int mouseX, int mouseY, float delta) {
        NfiColorPicker colorPicker = openPicker();
        NfiUiRenderer.setTheme(theme);
        boolean stateRequiresRebuild = rebuildRequested;
        if (observedServerAccessRevision != ServerConfigAccess.revision()) {
            observedServerAccessRevision = ServerConfigAccess.revision();
            if (!editedServer && ServerConfigAccess.snapshot() != null) {
                deathMode=Nfi.death();persist=Nfi.persist();
                serverRulesDraft = ServerRulesDraft.from(ServerConfigAccess.snapshot());
            }
            if (configPage == ConfigPage.SERVER_RULES && !(ServerConfigAccess.snapshot()!=null)) {
                configPage = ConfigPage.RENDERING;
            }
            stateRequiresRebuild = true;
        }
        NeoFavoriteItemsConfig config = ConfigManager.getInstance().getConfig();
        if (!ConfigManager.getInstance().isDraftDirty() && draftDiffersFrom(config)) {
            openedSnapshot = null;
            editedClient = autoSavedDraft = false;
            loadDraft();
            stateRequiresRebuild = true;
        }
        if (stateRequiresRebuild) rebuildWidgetsNow();
        syncMaterialPopupBounds();
        graphics.fill(0, 0, width, height, 0x30101010);
        NfiUiRenderer.panel(graphics, contentLeft, 8, contentWidth, height - 16, theme.background);
        NfiUiRenderer.centeredText(graphics, fontRenderer, title, width / 2, 17, theme.text);
        // The pastel themes use pale accents on pale panels. Keep instructions readable.
        int hintColor=theme==NfiUiTheme.DARK?theme.accent:theme.text;
        if (policyEdited || editedClient || editedServer) appliedUntil=0;
        if (Minecraft.func_71386_F()<appliedUntil)
            NfiUiRenderer.text(graphics,fontRenderer,"已应用",contentLeft+contentWidth-49,17,hintColor);
        if(showSlotHelp()){
            String key=Nfi.lockName();
            String hint="单槽设置  鼠标不拿物品，按住 "+key+" 右键已锁定的玩家槽位";
            if("未绑定".equals(key))hint="单槽设置  请先在控制中绑定收藏键，再按住它右键已锁玩家格";
            if(fontRenderer.func_78256_a(hint)>contentWidth-24)hint="单槽设置  "+key+" + 右键已锁玩家格（空光标）";
            NfiUiRenderer.text(graphics,fontRenderer,hint,contentLeft+12,66,hintColor);
        }
        if (configPage == ConfigPage.RENDERING) {
            NfiUiRenderer.divider(graphics, contentLeft + 10, 81, contentWidth - 20);
            NfiUiRenderer.text(graphics, fontRenderer, I18n.func_135052_a("screen.neo_favorite_items.preview"), contentLeft + 12, 96, theme.accent);
            NfiUiRenderer.text(graphics, fontRenderer, I18n.func_135052_a("screen.neo_favorite_items.assets", assetSummary), contentLeft + 12, 112, theme.text);
            renderPreview(graphics, previewX, previewY);
        } else {
            NfiUiRenderer.divider(graphics, contentLeft + 10, 57, contentWidth - 20);
        }
        if (ConfigManager.getInstance().isExternalChangeDetected()) {
            NfiUiRenderer.text(graphics, fontRenderer,
                I18n.func_135052_a("screen.neo_favorite_items.external_change"),
                contentLeft + 12, height - 44, 0xFFFFC857);
        }
        if (keepDraftButton != null) {
            keepDraftButton.visible = ConfigManager.getInstance().isExternalChangeDetected();
        }
        NfiUiRenderer.divider(graphics, contentLeft + 10, configTop - 5, contentWidth - 20);
        configPanel.renderLabels(graphics, fontRenderer, theme.text);
        NfiUiRenderer.divider(graphics, contentLeft + 10, configTop + configHeight + 3, contentWidth - 20);
        boolean dropdownOpen = colorPicker != null || layerControls.values().stream().map(LayerControlSet::material)
            .filter(java.util.Objects::nonNull).anyMatch(NfiDropdown::isOpen)
            || feedbackSoundControl != null && feedbackSoundControl.isOpen();
        if(!dropdownOpen)configPanel.hoverLabel(graphics,mouseX,mouseY);
        super.render(graphics, dropdownOpen ? Integer.MIN_VALUE : mouseX,
            dropdownOpen ? Integer.MIN_VALUE : mouseY, delta);
        layerControls.values().stream().map(LayerControlSet::material)
            .filter(java.util.Objects::nonNull).filter(NfiDropdown::isOpen)
            .forEach(control -> control.renderPopup(graphics, mouseX, mouseY, delta));
        if (feedbackSoundControl != null) feedbackSoundControl.renderPopup(graphics, mouseX, mouseY, delta, height);
        colorPicker = openPicker();
        if (colorPicker != null) {
            colorPicker.layoutPopup(width, height);
            colorPicker.renderPopup(graphics, mouseX, mouseY, delta, theme.text);
        }
    }

    private NfiSearchDropdown.Page<String> soundIdPage(String query, int offset, int limit) {
        String needle = query == null ? "" : query.trim().toLowerCase(java.util.Locale.ROOT);
        return new NfiSearchDropdown.Page<>(net.minecraftforge.fml.common.registry.ForgeRegistries.SOUND_EVENTS.getKeys().stream()
            .map(ResourceLocation::toString)
            .filter(id -> needle.isEmpty() || id.toLowerCase(java.util.Locale.ROOT).contains(needle))
            .sorted()
            .skip(offset)
            .limit(limit)
            .collect(java.util.stream.Collectors.toList()));
    }

    private String soundSubtitle(String soundId) {
        ResourceLocation id = ClientInteractionFeedback.soundId(soundId);
        if (id == null) return null;
        net.minecraft.client.audio.SoundEventAccessor event = mc.func_147118_V().func_184398_a(id);
        return event == null || event.func_188712_c() == null ? null : event.func_188712_c().func_150254_d();
    }

    private void previewSound(String soundId) {
        long now = Minecraft.func_71386_F();
        if (!soundPreviewReady(lastSoundPreviewAt, now)) return;
        ResourceLocation id = ClientInteractionFeedback.soundId(soundId);
        if (id == null) return;
        stopSoundPreview();
        lastSoundPreview = ClientInteractionFeedback.play(id, feedbackPitchDraft, feedbackVolumeDraft);
        if (lastSoundPreview != null) lastSoundPreviewAt = now;
    }

    @Override
    public void func_146281_b() {
        stopSoundPreview();
        drawEngine.clearTextureCache();
        ConfigManager.getInstance().setDraftDirty(false);
        super.func_146281_b();
    }

    private void stopSoundPreview() {
        if (lastSoundPreview == null) return;
        mc.func_147118_V().func_147683_b(lastSoundPreview);
        lastSoundPreview = null;
    }

    static boolean soundPreviewReady(long previousAt, long now) {
        return now - previousAt >= SOUND_PREVIEW_COOLDOWN_MS;
    }

    private boolean draftDiffersFrom(NeoFavoriteItemsConfig config) {
        NeoFavoriteItemsConfig.Overlay overlay = config.overlay;
        return !activeLayersEqual(overlay)
            || showVisualFeedbackDraft != config.feedback.showVisualFeedback
            || playSoundFeedbackDraft != config.feedback.playSoundFeedback
            || !java.util.Objects.equals(feedbackSoundDraft, config.feedback.feedbackSound)
            || Float.compare(feedbackVolumeDraft, config.feedback.feedbackVolume) != 0
            || Float.compare(feedbackPitchDraft, config.feedback.feedbackPitch) != 0
            || !java.util.Objects.equals(theme.name(), config.feedback.uiTheme);
    }

    private boolean activeLayersEqual(NeoFavoriteItemsConfig.Overlay overlay) {
        return layersEqual(layerDrafts.get(PreviewMode.NORMAL), overlay.lockedLayers)
            && layersEqual(layerDrafts.get(PreviewMode.CTRL), overlay.bypassLayers)
            && layersEqual(layerDrafts.get(PreviewMode.ALT), overlay.lockableLayers)
            && layersEqual(layerDrafts.get(PreviewMode.UNLOCKABLE), overlay.unlockableLayers);
    }

    private static boolean layersEqual(List<OverlayProfileConfig> left, List<OverlayProfileConfig> right) {
        if (left == null || right == null || left.size() != right.size()) return false;
        for (int i = 0; i < left.size(); i++) if (!left.get(i).sameValues(right.get(i))) return false;
        return true;
    }

    private void renderPreview(NfiGraphics graphics, int x, int y) {
        PreviewMode activeMode = mycraft.yuyears.neofavoriteitems.legacy.Nfi.bypassHeld()
            ? PreviewMode.CTRL
            : mycraft.yuyears.neofavoriteitems.legacy.Nfi.lockHeld() ? PreviewMode.ALT : previewMode;
        OverlayMode mode = ((activeMode == PreviewMode.CTRL) ? (OverlayMode.BYPASS_LOCKED) :
            (activeMode == PreviewMode.ALT) ? (OverlayMode.LOCKABLE) :
            (activeMode == PreviewMode.UNLOCKABLE) ? (OverlayMode.UNLOCKABLE) :
            OverlayMode.LOCKED);
        NfiUiRenderer.panel(graphics, x - 6, y - 6, 102, 66);
        graphics.fill(x - 5, y - 5, x + 95, y + 59, theme.well);
        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 5; column++) {
                int slotX = x + column * 18;
                int slotY = y + row * 18;
                graphics.fill(slotX, slotY, slotX + 18, slotY + 18, 0xFF8B8B8B);
                graphics.fill(slotX + 1, slotY + 1, slotX + 17, slotY + 17, 0xFF373737);
                if (row == 1 && column == 2) {
                    SlotRenderTarget target = SlotRenderTarget.standard(LogicalSlotIndex.of(0), true, slotX + 1, slotY + 1);
                    OverlayProfile profile = draftRenderProfile(mode, activeMode);
                    drawEngine.renderOne(graphics, target, profile, OverlayRenderPhase.BELOW_ITEM);
                    graphics.renderItem(new net.minecraft.item.ItemStack(Items.field_151045_i), slotX + 1, slotY + 1);
                    drawEngine.renderOne(graphics, target, profile, OverlayRenderPhase.ABOVE_ITEM);
                }
            }
        }
    }

    private OverlayProfile draftRenderProfile(OverlayMode mode, PreviewMode preview) {
        List<OverlayLayer> compiled = new java.util.ArrayList<>();
        for (OverlayProfileConfig config : activeLayersFor(preview)) {
            compiled.addAll(OverlayProfile.fromConfig(mode, config, lockedProfile.opacity).layers());
        }
        compiled.sort(java.util.Comparator.comparingInt(OverlayLayer::zIndex));
        return new OverlayProfile(mode, compiled);
    }

    private List<OverlayProfileConfig> activeLayersFor(PreviewMode mode) {
        return layerDrafts.getOrDefault(mode, java.util.Arrays.asList());
    }

    private enum ConfigPage { RENDERING, CLIENT_LOGIC, PROTECTION, SERVER_RULES, DIAGNOSTICS }
    private enum PreviewMode { NORMAL, CTRL, ALT, UNLOCKABLE }

    private static final class ServerRulesDraft {
        boolean autoUnlockEmptySlots;
        boolean lockEmptySlots;
        boolean allowItemsIntoLockedEmptySlots;
        boolean preventClick;
        boolean preventDrop;
        boolean preventQuickMove;
        boolean preventShiftClick;
        boolean preventDrag;
        boolean preventSwap;
        boolean allowBypassWithKey;
        NeoFavoriteItemsConfig.SlotMoveBehavior moveBehavior;
        boolean preserveLockedSlotContents;
        boolean debugEnabled;

        static ServerRulesDraft from(ServerRulesSnapshot source) {
            ServerRulesDraft draft = new ServerRulesDraft();
            draft.autoUnlockEmptySlots = source.autoUnlockEmptySlots();
            draft.lockEmptySlots = source.lockEmptySlots();
            draft.allowItemsIntoLockedEmptySlots = source.allowItemsIntoLockedEmptySlots();
            draft.preventClick = source.preventClick();
            draft.preventDrop = source.preventDrop();
            draft.preventQuickMove = source.preventQuickMove();
            draft.preventShiftClick = source.preventShiftClick();
            draft.preventDrag = source.preventDrag();
            draft.preventSwap = source.preventSwap();
            draft.allowBypassWithKey = source.allowBypassWithKey();
            draft.moveBehavior = source.moveBehavior();
            draft.preserveLockedSlotContents = source.preserveLockedSlotContents();
            draft.debugEnabled = source.debugEnabled();
            return draft;
        }

        ServerRulesSnapshot toSnapshot() {
            return new ServerRulesSnapshot(
                autoUnlockEmptySlots, lockEmptySlots, allowItemsIntoLockedEmptySlots,
                preventClick, preventDrop, preventQuickMove, preventShiftClick,
                preventDrag, preventSwap, allowBypassWithKey, moveBehavior,
                preserveLockedSlotContents, debugEnabled
            );
        }
    }
}
