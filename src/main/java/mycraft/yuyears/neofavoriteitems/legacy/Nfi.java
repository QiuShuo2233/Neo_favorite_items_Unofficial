package mycraft.yuyears.neofavoriteitems.legacy;

import net.minecraft.client.*;
import net.minecraft.client.gui.*;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.client.settings.*;
import net.minecraft.inventory.Slot;
import net.minecraftforge.client.event.*;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.client.registry.ClientRegistry;
import net.minecraftforge.fml.common.*;
import net.minecraftforge.fml.common.event.*;
import net.minecraftforge.fml.common.eventhandler.*;
import net.minecraftforge.fml.common.gameevent.*;
import org.lwjgl.input.*;
import org.apache.logging.log4j.*;
import mycraft.yuyears.neofavoriteitems.*;
import mycraft.yuyears.neofavoriteitems.render.*;
import java.io.File;

public final class Nfi {
    public static final String ID="neo_favorite_items";
    static final Logger LOG=LogManager.getLogger("NFI");
    final Sorting sorting=new Sorting();
    Favorites favorites;
    Settings options;
    static KeyBinding lock,bypass; KeyBinding settings;
    public static String lockName(){
        int code=lock==null?0:lock.getKeyCode();
        switch(code){
            case 0:return "未绑定";
            case Keyboard.KEY_LMENU:return "左 Alt";
            case Keyboard.KEY_RMENU:return "右 Alt";
            case Keyboard.KEY_LCONTROL:return "左 Ctrl";
            case Keyboard.KEY_RCONTROL:return "右 Ctrl";
            case Keyboard.KEY_LSHIFT:return "左 Shift";
            case Keyboard.KEY_RSHIFT:return "右 Shift";
            case Keyboard.KEY_SEMICOLON:return "分号键";
            default:return GameSettings.getKeyDisplayString(code);
        }
    }
    public static boolean lockHeld(){return held(lock);} private static long pressed;
    public static boolean bypassHeld(){
        Policy p=Policy.client;
        if(!rules().lockBehavior.allowBypassWithKey||p.bypass==2||!held(bypass)){pressed=0;return false;}
        if(pressed==0)pressed=System.nanoTime();
        return p.bypass==0||System.nanoTime()-pressed>=p.delay*1000000L;
    }
    // Commit only the scope being edited. A live sync or a second editor can
    // otherwise replace slot overrides with the stale copy in a global draft.
    public static void commitRules(Policy draft,int slot){
        commitRules(draft,slot,slot<0);
    }
    // Apply both scopes once. Preserve other slots changed while the editor was open.
    public static void commitRules(Policy draft,int slot,boolean global){
        Policy live=Policy.client;
        Policy merged=new Policy();
        merged.from(global?draft:live);
        if(global){
            System.arraycopy(live.yes,0,merged.yes,0,41);
            System.arraycopy(live.no,0,merged.no,0,41);
            System.arraycopy(live.memory,0,merged.memory,0,41);
        }
        if(slot>=0){
            merged.yes[slot]=draft.yes[slot];
            merged.no[slot]=draft.no[slot];
            merged.memory[slot]=draft.memory[slot];
        }
        merged.trace=draft.trace;merged.handy=draft.handy;
        merged.autoReport(draft.autoReport());
        commit(merged);
    }
    public static void commit(Policy draft){
        Nfi n=ClickGuard.active;
        if(draft.match!=Policy.client.match)java.util.Arrays.fill(draft.memory,null);
        else for(int i=0;i<41;i++)if(draft.memory[i]!=null)draft.memory[i]=Policy.client.memory[i];
        Policy.client.from(draft);
        if(n.favorites.scope()==null)Vault.write(Vault.root.resolve("client/defaults.bin"),0,Policy.client);
        n.refreshMirrors();n.lifecycle.remember(false);n.favorites.save();n.sync();
    }
    private final ClientLifecycle lifecycle=new ClientLifecycle(this);
    void refreshMirrors(){lifecycle.refreshMirrors();}
    private final ClientInput input=new ClientInput(this);
    boolean capturingMouse(){return input.capturingMouse();}
    void applyMovedBits(long bits) {
        long changed = (favorites.bits ^ bits) & ((1L << 41) - 1);
        favorites.bits = bits;
        for (; changed != 0; changed &= changed - 1)
            sorting.change(favorites, Long.numberOfTrailingZeros(changed), options.sync && Minecraft.getMinecraft().isIntegratedServerRunning());
    }
    final EnderSlots ender=new EnderSlots();
    private long lastDeny;

    static void migrate(File old,boolean migrate,boolean visuals,boolean feedback){
        Settings prev=new Settings(old);
        NeoFavoriteItemsConfig c=Rules.local();
        if(migrate){
            c.general.lockEmptySlots=prev.empty;
            c.lockBehavior.preventDrop=prev.drop;
            c.lockBehavior.preventClick=c.lockBehavior.preventSwap=c.lockBehavior.preventShiftClick=c.lockBehavior.preventDrag=c.lockBehavior.preventQuickMove=prev.guard;
            ConfigManager.getInstance().saveServerConfig();
        }
        if(feedback)c.feedback.playSoundFeedback=prev.sound;
        if(visuals){
            OverlayProfileConfig p=c.overlay.locked;
            p.materialMode=OverlayMaterialMode.MATERIAL;
            p.materialId="preset:"+new String[]{"heart","lock","star","mark","border"}[prev.style];
            p.scale=prev.style==4?1f:0.5f;
            c.overlay.lockedLayers=java.util.Collections.singletonList(p.copy());
        }
        if(visuals||feedback)ConfigManager.getInstance().saveClientConfig();
    }
    private static boolean remotePersist=true;
    private static int remoteDeath;
    static boolean online(){Minecraft m=Minecraft.getMinecraft();return m.player!=null&&!m.isIntegratedServerRunning()&&Entry.remote;}
    public static int death(){return online()?remoteDeath:Vault.death;}
    public static boolean persist(){return online()?remotePersist:Vault.persistent;}
    public static String status(){return online()?(persist()?"联机 · 双端保存":"联机 · 客户端保存"):Minecraft.getMinecraft().isIntegratedServerRunning()?"单人 · 内置服":"本地保护";}
    public static void serverDraft(boolean p,int d){
        if(online()){remotePersist=p;remoteDeath=d;}
        else{Vault.storage(p,Minecraft.getMinecraft().getIntegratedServer());Vault.death=d;Vault.saveSettings();}
    }
    public static boolean mandatory(Policy.Action a){
        return online() && Rules.enforced(rules().lockBehavior,a);
    }
    static void receive(Rules m,net.minecraftforge.fml.common.network.simpleimpl.MessageContext ctx){
        Minecraft mc=Minecraft.getMinecraft();
        mc.addScheduledTask(()->{
            if(mc.getConnection()!=ctx.netHandler||m.snapshot==null)return;
            CreativePick.Client.accept(ctx.netHandler,m);
            if(m.accessories && ClickGuard.active!=null)ClickGuard.active.lockSync.enable(ctx.netHandler);
            if(mc.isIntegratedServerRunning())return;
            if(m.supergiant)Batch.supergiantConnection=ctx.netHandler;
            if(m.destinations)Batch.destinationConnection=ctx.netHandler;
            remotePersist=m.persist;remoteDeath=m.death;ServerConfigAccess.updateRules(m.snapshot);
            ServerConfigAccess.receive(true,m.edit,m.snapshot);
        });
    }
    public static boolean hud(){return ClickGuard.active.options.hud;}
    public static boolean bogo(){return ClickGuard.active.options.sync;}
    public static void preferences(boolean hud,boolean bogo){
        Nfi n=ClickGuard.active;
        Settings s=n.options;
        if(s.hud==hud && s.sync==bogo)return;
        boolean changed=s.sync!=bogo;
        s.hud=hud;s.sync=bogo;s.save();
        if(changed){
            long before=n.favorites.mirrored;
            n.refreshMirrors();
            if(before!=n.favorites.mirrored)n.favorites.save();
        }
    }
    static NeoFavoriteItemsConfig rules(){return ServerConfigAccess.rules();}
    public void init(FMLInitializationEvent e) {
        Minecraft mc=Minecraft.getMinecraft();
        File dir=new File(mc.gameDir,"config");
        PlatformFavoriteSupport.initializeClient(mc.gameDir.toPath());
        ConfigManager cfg=ConfigManager.getInstance();
        ServerConfigAccess.configureClient(()->mc.player!=null&&(mc.isIntegratedServerRunning()||Entry.remote),
            ()->{if(mc.isIntegratedServerRunning())ServerConfigAccess.receive(true,true,ServerRulesSnapshot.from(cfg.getConfig()));
                 else Entry.network.sendToServer(new Rules());},
            rules->{if(mc.isIntegratedServerRunning()){rules.applyTo(cfg.getConfig());cfg.saveServerConfig();ServerConfigAccess.receive(true,true,rules);}
                    else {Rules msg=new Rules(rules,true);msg.persist=remotePersist;msg.death=remoteDeath;Entry.network.sendToServer(msg);}});
        favorites=new Favorites(dir);Vault.loadDefaults();
        options=new Settings(new File(dir,"NFI/client.properties"));
        boolean bogo=sorting.available();
        lock=key("lock",Keyboard.KEY_LMENU);
        bypass=key("bypass",Keyboard.KEY_TAB);
        settings=key("settings",Keyboard.KEY_F8);
        ClickGuard.active=this;
        MinecraftForge.EVENT_BUS.register(this);
        LOG.info("1.12.2 client ready (Forge events + click guard), BogoSorter present={}",bogo);
    }
    private KeyBinding key(String name,int code) {
        KeyBinding k=new KeyBinding("nfi.key."+name,code,"nfi.category");
        ClientRegistry.registerKeyBinding(k); return k;
    }
    // Forge adds this method to the vanilla KeyBinding at runtime. A raw
    // key read must still respect the configured modifier inside containers.
    private static final java.lang.reflect.Method KEY_MODIFIER=modifierGetter();
    private static java.lang.reflect.Method modifierGetter(){
        try{return KeyBinding.class.getMethod("getKeyModifier");}
        catch(NoSuchMethodException absent){return null;}
    }
    static boolean held(KeyBinding key) {
        int code=key.getKeyCode();
        boolean down=code<0 ? code>=-100 && code+100<Mouse.getButtonCount() && Mouse.isButtonDown(code+100)
                            : code>0 && code<256 && Keyboard.isKeyDown(code);
        if(!down || KEY_MODIFIER==null)return down;
        try{
            net.minecraftforge.client.settings.KeyModifier modifier=
                (net.minecraftforge.client.settings.KeyModifier)KEY_MODIFIER.invoke(key);
            return modifier==net.minecraftforge.client.settings.KeyModifier.NONE || modifier.isActive();
        }catch(ReflectiveOperationException | RuntimeException ex){return false;}
    }
    static java.lang.reflect.Field field(Class<?> owner, String srg, String mcp) throws NoSuchFieldException {
        try { return owner.getDeclaredField(srg); }
        catch (NoSuchFieldException missing) { return owner.getDeclaredField(mcp); }
    }
    // Exact AE2S display/recipe classes only. Never cache a menu, slot,
    // handler or its owner. Unknown subclasses still use full resolution.
    private static final ClassValue<Boolean> TERMINAL_EXTERNAL=new ClassValue<Boolean>(){
        protected Boolean computeValue(Class<?> type){
            switch(type.getName()){
                case "ae2.client.gui.me.common.RepoSlot":
                case "ae2.container.slot.CraftingMatrixSlot":
                case "ae2.container.slot.CraftingTermSlot":
                case "ae2.container.slot.RestrictedInputSlot":return true;
                default:return false;
            }
        }
    };
    private static java.lang.reflect.Field creativeSlot;
    static int index(Slot slot) {
        if(slot==null)return -1;
        Minecraft mc=Minecraft.getMinecraft();
        if(mc.player==null)return -1;
        if(slot.getClass()==Slot.class){
            if(!slot.isEnabled())return -1;
            if(slot.inventory!=mc.player.inventory)return AccessorySlots.custom()?PlayerSlots.resolve(slot,mc.player.inventory):-1;
            int index=slot.getSlotIndex();
            return index>=0 && index<41 ? index : -1;
        }
        if(slot.inventory!=mc.player.inventory && TERMINAL_EXTERNAL.get(slot.getClass()))return -1;
        if(!slot.isEnabled())return -1;
        if(slot.getClass().getName().equals("net.minecraft.client.gui.inventory.GuiContainerCreative$CreativeSlot")){
            // The creative tab wraps the real slot with a container-wide index.
            try{
                if(creativeSlot==null){
                    java.lang.reflect.Field f=field(slot.getClass(),"field_148332_b","slot");
                    f.setAccessible(true);
                    creativeSlot=f;
                }
                slot=(Slot)creativeSlot.get(slot);
            }catch(ReflectiveOperationException|RuntimeException ex){return -1;}
        }
        return PlayerSlots.resolve(slot,mc.player.inventory);
    }
    // Local coordinates use Forge's actual origin, including custom layouts and recipe book shifts.
    static Slot locate(GuiContainer gui,int x,int y) {
        int dx=x-gui.getGuiLeft(),dy=y-gui.getGuiTop();
        if(gui.inventorySlots==null)return null;
        for(Slot s:gui.inventorySlots.inventorySlots) {
            if(s==null)continue;
            int sx=dx-s.xPos,sy=dy-s.yPos;
            if(sx>=-1 && sx<17 && sy>=-1 && sy<17 && s.isEnabled())return s;
        }
        return null;
    }
    private Slot under(GuiContainer g,int x,int y) {
        Minecraft mc=Minecraft.getMinecraft();
        return locate(g,x*g.width/Math.max(1,mc.displayWidth),
                g.height-y*g.height/Math.max(1,mc.displayHeight)-1);
    }
    private void sound(float pitch) {
        mycraft.yuyears.neofavoriteitems.client.ClientInteractionFeedback.playToggleSound(pitch);
    }
    void deny(Event e) {
        if(e!=null)e.setCanceled(true);
        long t=System.nanoTime();
        if(t-lastDeny>180000000L){lastDeny=t;mycraft.yuyears.neofavoriteitems.client.ClientInteractionFeedback.playDeniedSound();}
    }
    private final ClientLockSync lockSync=new ClientLockSync();
    static void restore(ServerLocks state,net.minecraftforge.fml.common.network.simpleimpl.MessageContext ctx){
        Minecraft mc=Minecraft.getMinecraft();mc.addScheduledTask(()->{
            Nfi n=ClickGuard.active;
            if(mc.getConnection()!=ctx.netHandler||n==null||mc.player==null||n.lockSync.stale(state.revision))return;
            n.favorites.update(mc);n.applyMovedBits(state.bits);
            if(state.extended && n.lockSync.extensions){
                n.favorites.extra=state.extra;
                if(n.favorites.scope()!=null)state.extra.save(Vault.local(n.favorites.scope()));
            }
            Policy.client.from(state.policy);n.refreshMirrors();n.favorites.save();n.lockSync.restored(state.revision);n.sync();
        });
    }
    void sync(){lockSync.sync(this);}
    long syncedRevision(){return lockSync.revision();}
    void set(int i,boolean value) {
        if(AccessorySlots.extra(i)){
            if(Batch.paired()&&!lockSync.extensions){Audit.log("对端尚未协商扩展饰品保护",false);deny(null);return;}
            AccessoryLocks next=favorites.extra.change(i,value);
            if(next==favorites.extra)return;
            favorites.extra=next;
            if(favorites.scope()!=null)next.save(Vault.local(favorites.scope()));
            sync();
            mycraft.yuyears.neofavoriteitems.client.ClientInteractionFeedback.toggled(value);sound(value?1.35f:0.95f);
            return;
        }
        if(Favorites.bagMask(i)!=0){
            if(favorites.locked(i)!=value){
                favorites.toggleBag(i);sync();
                mycraft.yuyears.neofavoriteitems.client.ClientInteractionFeedback.toggled(value);sound(value?1.35f:0.95f);
            }
            return;
        }
        long mask=Favorites.mask(i);
        if(mask==0 || favorites.locked(i)==value)return;
        favorites.bits^=mask;
        if(i<41&&!value){Policy.client.reset(i);}
        else if(i<41)Policy.client.remembers(i,Minecraft.getMinecraft().player.inventory.getStackInSlot(i));
        if(i<41)sorting.change(favorites,i,options.sync && Minecraft.getMinecraft().getIntegratedServer()!=null);
        favorites.save();sync();
        mycraft.yuyears.neofavoriteitems.client.ClientInteractionFeedback.toggled(value);sound(value?1.35f:0.95f);
    }
    @SubscribeEvent public void open(GuiOpenEvent e){input.reset();ender.reset(favorites);}
    @SubscribeEvent public void initScreen(GuiScreenEvent.InitGuiEvent.Post e){
        if(e.getGui() instanceof GuiContainer)
            ender.init((GuiContainer)e.getGui(),e.getButtonList(),favorites);
    }
    @SubscribeEvent(priority=EventPriority.HIGHEST)
    public void mouse(GuiScreenEvent.MouseInputEvent.Pre e) {
        if(!(e.getGui() instanceof GuiContainer))return;
        GuiContainer g=(GuiContainer)e.getGui();
        int button=Mouse.getEventButton();
        if(button>=0 && options.sync)sync();
        boolean down=Mouse.getEventButtonState();
        Minecraft mc=Minecraft.getMinecraft();
        int x=Mouse.getEventX()*g.width/Math.max(1,mc.displayWidth);
        int y=g.height-Mouse.getEventY()*g.height/Math.max(1,mc.displayHeight)-1;
        pointer(e,g,x,y,button,down,held(lock),bypassHeld(),Keyboard.isKeyDown(Keyboard.KEY_SPACE),
            Keyboard.isKeyDown(Keyboard.KEY_LSHIFT)||Keyboard.isKeyDown(Keyboard.KEY_RSHIFT));
    }
    void pointer(Event e,GuiContainer g,int x,int y,int button,boolean down,
                 boolean marking,boolean bypassing,boolean space,boolean shift){
        input.pointer(e,g,x,y,button,down,marking,bypassing,space,shift);
    }
    boolean blocksKey(int code,int i){return input.blocksKey(code,i);}
    @SubscribeEvent(priority=EventPriority.HIGHEST)
    public void keyboard(GuiScreenEvent.KeyboardInputEvent.Pre e) {
        if(!(e.getGui() instanceof GuiContainer))return;
        if(!Keyboard.getEventKeyState()){if(Keyboard.getEventKey()==bypass.getKeyCode())sync();return;}
        int code=Keyboard.getEventKey();
        if(code<=0)return;
        sync();
        if(bypassHeld())return;
        GuiContainer g=(GuiContainer)e.getGui();
        ender.prepare(g,favorites);
        Slot s=g.getSlotUnderMouse();
        if(s==null)s=under(g,Mouse.getX(),Mouse.getY());
        if(s!=null && blocksKey(code,ender.resolve(s)))deny(e);
    }
    void guardWorld(){input.guardWorld();}
    @SubscribeEvent(priority=EventPriority.HIGHEST) public void keys(InputEvent.KeyInputEvent e){sync();guardWorld();}
    @SubscribeEvent(priority=EventPriority.HIGHEST) public void buttons(InputEvent.MouseInputEvent e){guardWorld();}
    @SubscribeEvent public void tick(TickEvent.ClientTickEvent e) {
        Minecraft mc=Minecraft.getMinecraft();
        if(e.phase==TickEvent.Phase.START){
            if(mc.player==null || mc.world==null)pressed=0;
            lifecycle.tick(mc);
            sync();guardWorld();
            input.start(mc);
        }else{
            input.end(mc);
            while(settings.isPressed())if(mc.player!=null && mc.currentScreen==null)
                mc.displayGuiScreen(new mycraft.yuyears.neofavoriteitems.client.NeoFavoriteItemsConfigScreen(null));
        }
    }
    @SubscribeEvent(priority=EventPriority.LOW)
    public void draw(GuiContainerEvent.DrawForeground e) {
        GuiContainer g=e.getGuiContainer();
        if(g.inventorySlots==null || Minecraft.getMinecraft().player==null)return;
        boolean preview=held(lock);
        ender.prepare(g,favorites);
        if(!preview && !favorites.any())return;
        boolean skip=bypassHeld();
        boolean empty=preview && rules().general.lockEmptySlots && !rules().general.autoUnlockEmptySlots;
        try(Markers m=new Markers(g.getGuiLeft(),g.getGuiTop())){
            for(Slot s:g.inventorySlots.inventorySlots){
                int i=ender.resolve(s);
                if(i<0)continue;
                boolean on=favorites.locked(i);
                if(preview && (on || empty || s.getHasStack()))
                    m.preview(s.xPos,s.yPos,on);
                else if(on)m.lock(s.xPos,s.yPos,options.style,skip);
            }
        }
    }
    @SubscribeEvent(priority=EventPriority.LOW)
    public void hud(RenderGameOverlayEvent.Post e){
        if(!options.hud || favorites.bits==0 || e.getType()!=RenderGameOverlayEvent.ElementType.HOTBAR)return;
        Minecraft mc=Minecraft.getMinecraft();
        if(mc.player==null || mc.player.isSpectator() || mc.gameSettings.hideGUI)return;
        ScaledResolution res=e.getResolution();
        boolean skip=bypassHeld();
        try(Markers m=new Markers()){
            for(int i=0;i<9;i++)if(favorites.locked(i))
                m.lock(HotbarSlotLayout.x(res.getScaledWidth(),i),HotbarSlotLayout.y(res.getScaledHeight()),options.style,skip);
        }
    }
}
