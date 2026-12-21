package mycraft.yuyears.neofavoriteitems.legacy;

import net.minecraft.client.*;
import net.minecraft.client.gui.*;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.client.settings.*;
import net.minecraft.client.resources.I18n;
import net.minecraft.inventory.Slot;
import net.minecraft.init.SoundEvents;
import net.minecraft.client.audio.PositionedSoundRecord;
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
        int code=lock==null?0:lock.func_151463_i();
        switch(code){
            case 0:return "未绑定";
            case Keyboard.KEY_LMENU:return "左 Alt";
            case Keyboard.KEY_RMENU:return "右 Alt";
            case Keyboard.KEY_LCONTROL:return "左 Ctrl";
            case Keyboard.KEY_RCONTROL:return "右 Ctrl";
            case Keyboard.KEY_LSHIFT:return "左 Shift";
            case Keyboard.KEY_RSHIFT:return "右 Shift";
            case Keyboard.KEY_SEMICOLON:return "分号键";
            default:return GameSettings.func_74298_c(code);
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
        Policy live=Policy.client;
        Policy merged=new Policy();
        merged.from(slot>=0?live:draft);
        if(slot>=0){
            merged.yes[slot]=draft.yes[slot];
            merged.no[slot]=draft.no[slot];
            merged.memory[slot]=draft.memory[slot];
            merged.trace=draft.trace;merged.handy=draft.handy;
            merged.autoReport(draft.autoReport());
        }else{
            System.arraycopy(live.yes,0,merged.yes,0,41);
            System.arraycopy(live.no,0,merged.no,0,41);
            System.arraycopy(live.memory,0,merged.memory,0,41);
        }
        commit(merged);
    }
    public static void commit(Policy draft){
        Nfi n=ClickGuard.active;
        if(draft.match!=Policy.client.match)java.util.Arrays.fill(draft.memory,null);
        else for(int i=0;i<41;i++)if(draft.memory[i]!=null)draft.memory[i]=Policy.client.memory[i];
        Policy.client.from(draft);
        if(n.favorites.scope()==null)Vault.write(Vault.root.resolve("client/defaults.bin"),0,Policy.client);
        n.remember();n.favorites.save();n.sync();
    }
    private void remember(){
        Minecraft mc=Minecraft.func_71410_x();if(mc.field_71439_g==null)return;
        boolean dirty=false;
        for(long b=favorites.bits&((1L<<41)-1);b!=0;b&=b-1){
            int i=Long.numberOfTrailingZeros(b);
            if(!Policy.client.allow(i,Policy.Action.MEMORY)){if(Policy.client.memory[i]!=null){Policy.client.memory[i]=null;Policy.client.version++;dirty=true;}continue;}
            dirty|=Policy.client.remembers(i,mc.field_71439_g.field_71071_by.func_70301_a(i));
        }
        if(dirty)favorites.save();
    }
    private GuiContainer gesture;
    private int swallowed;
    boolean capturingMouse() {
        return gesture != null && gesture == Minecraft.func_71410_x().field_71462_r;
    }
    void applyMovedBits(long bits) {
        long changed = (favorites.bits ^ bits) & ((1L << 41) - 1);
        favorites.bits = bits;
        for (; changed != 0; changed &= changed - 1)
            sorting.change(favorites, Long.numberOfTrailingZeros(changed), options.sync && Minecraft.func_71410_x().func_71387_A());
    }
    private void swallow(Event e,int button,boolean down){
        if(down && button>=0 && button<=2)swallowed|=1<<button;
        deny(e);
    }
    private final java.util.BitSet visited=new java.util.BitSet(96);
    final EnderSlots ender=new EnderSlots();
    private boolean adding;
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
    private long keptAfterDeath;
    private int pending=-1;
    private static boolean remotePersist=true;
    private static int remoteDeath;
    static boolean online(){Minecraft m=Minecraft.func_71410_x();return m.field_71439_g!=null&&!m.func_71387_A()&&Entry.remote;}
    public static int death(){return online()?remoteDeath:Vault.death;}
    public static boolean persist(){return online()?remotePersist:Vault.persistent;}
    public static String status(){return online()?(persist()?"联机 · 双端保存":"联机 · 客户端保存"):Minecraft.func_71410_x().func_71387_A()?"单人 · 内置服":"本地保护";}
    public static void serverDraft(boolean p,int d){
        if(online()){remotePersist=p;remoteDeath=d;}
        else{Vault.persistent=p;Vault.death=d;Vault.saveSettings();}
    }
    public static boolean mandatory(Policy.Action a){
        if(!online())return false;
        NeoFavoriteItemsConfig.LockBehavior r=rules().lockBehavior;
        switch(a){
            case SWAP:case OFF:return r.preventSwap;
            case DROP:case THROW:return r.preventDrop;
            case DOUBLE:case LEFT:case RIGHT:return r.preventClick;
            case SHIFT:return r.preventQuickMove||r.preventShiftClick;
            case DRAG:return r.preventDrag;
            default:return false;
        }
    }
    static void receive(Rules m,net.minecraftforge.fml.common.network.simpleimpl.MessageContext ctx){
        Minecraft mc=Minecraft.func_71410_x();
        mc.func_152344_a(()->{
            if(mc.func_147114_u()!=ctx.netHandler||m.snapshot==null||mc.func_71387_A())return;
            if(m.supergiant)Batch.supergiantConnection=ctx.netHandler;
            if(m.destinations)Batch.destinationConnection=ctx.netHandler;
            remotePersist=m.persist;remoteDeath=m.death;ServerConfigAccess.updateRules(m.snapshot);
            ServerConfigAccess.receive(true,m.edit,m.snapshot);
        });
    }
    public static boolean hud(){return ClickGuard.active.options.hud;}
    public static boolean bogo(){return ClickGuard.active.options.sync;}
    public static void preferences(boolean hud,boolean bogo){
        Settings s=ClickGuard.active.options;s.hud=hud;s.sync=bogo;s.save();
    }
    static NeoFavoriteItemsConfig rules(){return ServerConfigAccess.rules();}
    public void init(FMLInitializationEvent e) {
        Minecraft mc=Minecraft.func_71410_x();
        File dir=new File(mc.field_71412_D,"config");
        PlatformFavoriteSupport.initializeClient(mc.field_71412_D.toPath());
        ConfigManager cfg=ConfigManager.getInstance();
        ServerConfigAccess.configureClient(()->mc.field_71439_g!=null&&(mc.func_71387_A()||Entry.remote),
            ()->{if(mc.func_71387_A())ServerConfigAccess.receive(true,true,ServerRulesSnapshot.from(cfg.getConfig()));
                 else Entry.network.sendToServer(new Rules());},
            rules->{if(mc.func_71387_A()){rules.applyTo(cfg.getConfig());cfg.saveServerConfig();ServerConfigAccess.receive(true,true,rules);}
                    else {Rules msg=new Rules(rules,true);msg.persist=remotePersist;msg.death=remoteDeath;Entry.network.sendToServer(msg);}});
        favorites=new Favorites(dir);Vault.loadDefaults();
        options=new Settings(new File(dir,"NFI/client.properties"));
        boolean bogo=sorting.available();
        lock=key("lock",bogo?Keyboard.KEY_SEMICOLON:Keyboard.KEY_LMENU);
        bypass=key("bypass",bogo?Keyboard.KEY_RCONTROL:Keyboard.KEY_LCONTROL);
        settings=key("settings",Keyboard.KEY_F8);
        ClickGuard.active=this;
        MinecraftForge.EVENT_BUS.register(this);
        LOG.info("1.12.2 client ready (Forge events + click guard), BogoSorter present={}",bogo);
    }
    private KeyBinding key(String name,int code) {
        KeyBinding k=new KeyBinding("nfi.key."+name,code,"nfi.category");
        ClientRegistry.registerKeyBinding(k); return k;
    }
    static boolean held(KeyBinding key) {
        int code=key.func_151463_i();
        if(code<0)return code>=-100 && code+100<Mouse.getButtonCount() && Mouse.isButtonDown(code+100);
        return code>0 && code<256 && Keyboard.isKeyDown(code);
    }
    static int index(Slot slot) {
        if(slot==null)return -1;
        Minecraft mc=Minecraft.func_71410_x();
        if(mc.field_71439_g==null || !slot.func_111238_b())return -1;
        if(slot.getClass().getName().equals("net.minecraft.client.gui.inventory.GuiContainerCreative$CreativeSlot")){
            // The creative tab wraps the real slot with a container-wide index.
            try{
                java.lang.reflect.Field f=slot.getClass().getDeclaredField("field_148332_b");
                f.setAccessible(true);
                slot=(Slot)f.get(slot);
            }catch(ReflectiveOperationException|RuntimeException ex){return -1;}
        }
        int i=slot.getSlotIndex();
        return PlayerSlots.resolve(slot,mc.field_71439_g.field_71071_by);
    }
    // Local coordinates use Forge's actual origin, including custom layouts and recipe book shifts.
    static Slot locate(GuiContainer gui,int x,int y) {
        int dx=x-gui.getGuiLeft(),dy=y-gui.getGuiTop();
        if(gui.field_147002_h==null)return null;
        for(Slot s:gui.field_147002_h.field_75151_b) {
            if(s==null)continue;
            int sx=dx-s.field_75223_e,sy=dy-s.field_75221_f;
            if(sx>=-1 && sx<17 && sy>=-1 && sy<17 && s.func_111238_b())return s;
        }
        return null;
    }
    private Slot under(GuiContainer g,int x,int y) {
        Minecraft mc=Minecraft.func_71410_x();
        return locate(g,x*g.field_146294_l/Math.max(1,mc.field_71443_c),
                g.field_146295_m-y*g.field_146295_m/Math.max(1,mc.field_71440_d)-1);
    }
    private void sound(float pitch) {
        if(Rules.local().feedback.playSoundFeedback)Minecraft.func_71410_x().func_147118_V().func_147682_a(
            PositionedSoundRecord.func_184371_a(SoundEvents.field_187909_gi,pitch));
    }
    void deny(Event e) {
        if(e!=null)e.setCanceled(true);
        long t=System.nanoTime();
        if(t-lastDeny>180000000L){lastDeny=t;mycraft.yuyears.neofavoriteitems.client.ClientInteractionFeedback.playDeniedSound();}
    }
    private Object lastConnection;
    private ServerLocks sent;
    private long revision,lastVersion;
    static void restore(ServerLocks state,net.minecraftforge.fml.common.network.simpleimpl.MessageContext ctx){
        Minecraft mc=Minecraft.func_71410_x();mc.func_152344_a(()->{
            Nfi n=ClickGuard.active;
            if(mc.func_147114_u()!=ctx.netHandler||n==null||mc.field_71439_g==null||state.revision<n.revision)return;
            n.favorites.update(mc);n.applyMovedBits(state.bits);
            Policy.client.from(state.policy);n.favorites.save();n.revision=state.revision;n.sent=null;n.sync();
        });
    }
    void sync(){
        Minecraft m=Minecraft.func_71410_x();
        if(m.field_71439_g==null || m.func_147114_u()==null){if(lastConnection!=null)ServerConfigAccess.reset();Batch.supergiantConnection=Batch.destinationConnection=null;lastConnection=null;sent=null;return;}
        if(!m.func_71387_A() && !Entry.remote)return;
        if(lastConnection!=m.func_147114_u()){
            favorites.update(m);revision=0;
            if(!m.func_71387_A())ServerConfigAccess.request();
        }
        int flags=bypassHeld()?0:3;
        int window=favorites.bagBits==0?-1:m.field_71439_g.field_71070_bA.field_75152_c;
        int page=ender.page();
        if(lastConnection==m.func_147114_u() && sent!=null && sent.bits==favorites.bits &&
           sent.bag==favorites.bagBits && sent.window==window && sent.page==page && sent.flags==flags&&lastVersion==Policy.client.version&&java.util.Objects.equals(sent.bagId,ender.id()))return;
        lastConnection=m.func_147114_u();
        sent=new ServerLocks(favorites.bits,favorites.bagBits,window,page,flags);
        sent.revision=++revision;sent.bagId=ender.id();sent.policy.from(Policy.client);lastVersion=Policy.client.version;
        Entry.network.sendToServer(sent);
    }
    void set(int i,boolean value) {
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
        if(i<41&&!value){Policy.client.reset(i);Policy.client.version++;}
        else if(i<41)Policy.client.remembers(i,Minecraft.func_71410_x().field_71439_g.field_71071_by.func_70301_a(i));
        if(i<41)sorting.change(favorites,i,options.sync && Minecraft.func_71410_x().func_71401_C()!=null);
        favorites.save();sync();
        mycraft.yuyears.neofavoriteitems.client.ClientInteractionFeedback.toggled(value);sound(value?1.35f:0.95f);
    }
    void paint(Slot s) {
        int i=ender.resolve(s);
        if(i<0 || visited.get(i))return;
        visited.set(i);
        if(adding && !(rules().general.lockEmptySlots&&!rules().general.autoUnlockEmptySlots) && !s.func_75216_d())return;
        set(i,adding);
    }
    @SubscribeEvent public void open(GuiOpenEvent e){gesture=null;swallowed=0;ender.reset(favorites);}
    @SubscribeEvent public void initScreen(GuiScreenEvent.InitGuiEvent.Post e){
        if(e.getGui() instanceof GuiContainer)
            ender.init((GuiContainer)e.getGui(),e.getButtonList(),favorites);
    }
    @SubscribeEvent(priority=EventPriority.HIGHEST)
    public void mouse(GuiScreenEvent.MouseInputEvent.Pre e) {
        if(!(e.getGui() instanceof GuiContainer))return;
        GuiContainer g=(GuiContainer)e.getGui();
        int button=Mouse.getEventButton();
        boolean down=Mouse.getEventButtonState();
        Minecraft mc=Minecraft.func_71410_x();
        int x=Mouse.getEventX()*g.field_146294_l/Math.max(1,mc.field_71443_c);
        int y=g.field_146295_m-Mouse.getEventY()*g.field_146295_m/Math.max(1,mc.field_71440_d)-1;
        sync();
        pointer(e,g,x,y,button,down,held(lock),bypassHeld(),Keyboard.isKeyDown(Keyboard.KEY_SPACE),
            Keyboard.isKeyDown(Keyboard.KEY_LSHIFT)||Keyboard.isKeyDown(Keyboard.KEY_RSHIFT));
    }
    void pointer(Event e,GuiContainer g,int x,int y,int button,boolean down,
                 boolean marking,boolean bypassing,boolean space,boolean shift){
        if(button>=0 && button<=2){
            int bit=1<<button;
            boolean suppressed=(swallowed&bit)!=0;
            swallowed&=~bit;
            if(!down && suppressed){if(button==0)gesture=null;e.setCanceled(true);return;}
        }
        if(gesture==g && button==0 && !down){gesture=null;e.setCanceled(true);return;}
        ender.prepare(g,favorites);
        sync();
        if(rules().lockBehavior.preventQuickMove && !bypassing && (down || Mouse.getEventDWheel()!=0)
                && ender.batch(x,y,favorites,shift)){
            swallow(e,button,down);return;
        }
        Slot s=locate(g,x,y);
        int i=ender.resolve(s);
        if(down&&button==1&&marking&&i>=0&&i<41&&favorites.locked(i)){
            e.setCanceled(true);
            if(Minecraft.func_71410_x().field_71439_g.field_71071_by.func_70445_o().func_190926_b())pending=i;
            return;
        }
        if(gesture==g && button==-1 && Mouse.isButtonDown(0)){
            if(marking)paint(s);
            e.setCanceled(true);return;
        }
        if(button==0 && down && marking && i>=0){
            swallowed|=1;gesture=g;visited.clear();adding=!favorites.locked(i);
            paint(s);e.setCanceled(true);return;
        }
        if(bypassing)return;
        if(space&&(button==0||button==1&&Batch.supergiant(g.field_147002_h))&&!marking&&Batch.playerSlot(g.field_147002_h,s)&&Batch.enabled(g)){
            if(Batch.nativeRegion(g.field_147002_h)){
                if((favorites.bits|favorites.bagBits)!=0&&Batch.supergiant(g.field_147002_h)){
                    if(down&&!Batch.sendSupergiantRegion(g,s))return;
                    if(down)swallowed|=1<<button;
                    e.setCanceled(true);
                }
                return;
            }
            if(ClickGuard.region(this,g.field_147002_h,s)){
                if(down&&!Policy.client.strict())Batch.enqueue(this,g,s);
                else if(down)Audit.log("严格模式阻止单端整区转移",false);
                e.setCanceled(true);if(down)swallowed|=1<<button;
                return;
            }
        }
        // External and virtual slots must reach the original GUI: it owns the
        // item key/serial, cursor semantics and the correct network action.
        if(space&&(button==0||button==1)&&!marking&&i<0&&Batch.enabled(g)&&Batch.inbound(g.field_147002_h))return;
        // BogoSorter handles the GUI event after NFI. Its paired shortcut
        // filters source and destination lists; a vanilla click is still
        // checked by ClickGuard if BogoSorter declines the gesture.
        if(space&&button==0&&!marking&&ClickGuard.bogoRegion(g,s))return;
        if(button==2&&i<118&&sorting.available()&&Batch.paired()&&!(g instanceof net.minecraft.client.gui.inventory.GuiContainerCreative))return;
        boolean click=button>=0 && button<=2;
        boolean dragging=button==-1 && (Mouse.isButtonDown(0)||Mouse.isButtonDown(1));
        if(dragging && ((swallowed&1)!=0 && Mouse.isButtonDown(0) ||
                         (swallowed&2)!=0 && Mouse.isButtonDown(1))){e.setCanceled(true);return;}
        Minecraft game=Minecraft.func_71410_x();
        net.minecraft.inventory.ClickType kind=shift?net.minecraft.inventory.ClickType.QUICK_MOVE:dragging?net.minecraft.inventory.ClickType.QUICK_CRAFT:net.minecraft.inventory.ClickType.PICKUP;
        boolean protectedAction=favorites.locked(i)&&(i>=118||Policy.client.block(rules(),i,s,kind,button,game.field_71439_g.field_71071_by.func_70445_o(),Entry.remote&&!game.func_71387_A()));
        if((click||dragging||Mouse.getEventDWheel()!=0)&&(protectedAction||space&&rules().lockBehavior.preventQuickMove&&ClickGuard.region(this,g.field_147002_h,s))){
            if(click && !down)cancelDrag(g);
            Audit.log("玩家格 #"+i+" · "+kind+" · "+g.getClass().getName(),false);
            swallow(e,button,down);return;
        }
        if(down && button>=0 && blocksKey(button-100,i))swallow(e,button,true);
    }
    // A press in an unlocked slot can finish on a protected one.
    private static void cancelDrag(GuiContainer g){
        try{
            java.lang.reflect.Field drag=GuiContainer.class.getDeclaredField("field_147007_t");
            drag.setAccessible(true);
            drag.setBoolean(g,false);
            java.lang.reflect.Field slots=GuiContainer.class.getDeclaredField("field_147008_s");
            slots.setAccessible(true);
            ((java.util.Set<?>)slots.get(g)).clear();
        }catch(ReflectiveOperationException|RuntimeException ignored){}
    }
    private boolean denies(int i,Policy.Action a,boolean base){
        return favorites.locked(i)&&Policy.client.denies(i,a,base,online());
    }
    private boolean denyDrop(int i){
        return denies(i,net.minecraft.client.gui.GuiScreen.func_146271_m()?Policy.Action.THROW:Policy.Action.DROP,rules().lockBehavior.preventDrop);
    }
    private boolean denySwap(int i,int j,Policy.Action a){
        boolean base=rules().lockBehavior.preventSwap;
        return denies(i,a,base)||denies(j,a,base);
    }
    boolean blocksKey(int code,int i) {
        if(code==0)return false;
        GameSettings gs=Minecraft.func_71410_x().field_71474_y;
        boolean here=favorites.locked(i);
        if(code==gs.field_74316_C.func_151463_i() && denyDrop(i))return true;

        if(code==gs.field_186718_X.func_151463_i() && denySwap(i,40,Policy.Action.OFF))return true;
        for(int j=0;j<9;j++)if(code==gs.field_151456_ac[j].func_151463_i() && denySwap(i,j,Policy.Action.SWAP))return true;
        return false;
    }
    @SubscribeEvent(priority=EventPriority.HIGHEST)
    public void keyboard(GuiScreenEvent.KeyboardInputEvent.Pre e) {
        if(!(e.getGui() instanceof GuiContainer) || !Keyboard.getEventKeyState())return;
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
    // Consume only the action's pending presses, leaving other bindings on the same key intact.
    void guardWorld() {
        Minecraft mc=Minecraft.func_71410_x();
        if(mc.field_71439_g==null || mc.field_71462_r!=null || bypassHeld())return;
        int active=mc.field_71439_g.field_71071_by.field_70461_c;
        if(denyDrop(active))consume(mc.field_71474_y.field_74316_C);
        if(denySwap(active,40,Policy.Action.OFF))consume(mc.field_71474_y.field_186718_X);
    }
    void consume(KeyBinding key) {
        while(key.func_151468_f())deny(null);
    }
    @SubscribeEvent(priority=EventPriority.HIGHEST) public void keys(InputEvent.KeyInputEvent e){sync();guardWorld();}
    @SubscribeEvent(priority=EventPriority.HIGHEST) public void buttons(InputEvent.MouseInputEvent e){guardWorld();}
    @SubscribeEvent public void tick(TickEvent.ClientTickEvent e) {
        Minecraft mc=Minecraft.func_71410_x();
        if(e.phase==TickEvent.Phase.START){
            favorites.update(mc);Batch.tick(this,mc);
            if(mc.field_71439_g==null)keptAfterDeath=0;
            else if(mc.field_71439_g.func_110143_aJ()<=0)keptAfterDeath=favorites.bits;
            else if(keptAfterDeath!=0&&mc.field_71439_g.field_70173_aa>40){
                keptAfterDeath&=favorites.bits;
                for(int i=0;i<41;i++)if(!mc.field_71439_g.field_71071_by.func_70301_a(i).func_190926_b())keptAfterDeath&=~(1L<<i);
            }
            if(mc.field_71439_g!=null&&mc.field_71439_g.field_70173_aa%10==0)remember();
            if(mc.field_71439_g!=null && mc.field_71439_g.field_70173_aa>40 && mc.field_71439_g.func_110143_aJ()>0 && rules().general.autoUnlockEmptySlots)
                for(int i=0;i<41;i++)if(favorites.locked(i)&&mc.field_71439_g.field_71071_by.func_70301_a(i).func_190926_b()&&(death()==0||(keptAfterDeath&(1L<<i))==0))set(i,false);
            sync();guardWorld();
            if(gesture!=null && (gesture!=mc.field_71462_r || !Mouse.isButtonDown(0)))gesture=null;
        }else{
            if(pending>=0){
                int chosen=pending;pending=-1;
                if(mc.field_71439_g!=null&&mc.field_71462_r instanceof GuiContainer){
                    mc.field_71439_g.func_71053_j();
                    mc.func_147108_a(new mycraft.yuyears.neofavoriteitems.client.NeoFavoriteItemsConfigScreen(chosen));
                }
            }
            while(settings.func_151468_f())if(mc.field_71439_g!=null && mc.field_71462_r==null)
                mc.func_147108_a(new mycraft.yuyears.neofavoriteitems.client.NeoFavoriteItemsConfigScreen(null));
        }
    }
    @SubscribeEvent(priority=EventPriority.LOW)
    public void draw(GuiContainerEvent.DrawForeground e) {
        GuiContainer g=e.getGuiContainer();
        if(g.field_147002_h==null || Minecraft.func_71410_x().field_71439_g==null)return;
        boolean preview=held(lock),skip=bypassHeld();
        ender.prepare(g,favorites);
        if(!preview && favorites.bits==0 && favorites.bagBits==0)return;
        try(Markers m=new Markers(g.getGuiLeft(),g.getGuiTop())){
            for(Slot s:g.field_147002_h.field_75151_b){
                int i=ender.resolve(s);
                if(i<0)continue;
                boolean on=favorites.locked(i);
                if(preview && (on || (rules().general.lockEmptySlots&&!rules().general.autoUnlockEmptySlots) || s.func_75216_d()))
                    m.preview(s.field_75223_e,s.field_75221_f,on);
                else if(on)m.lock(s.field_75223_e,s.field_75221_f,options.style,skip);
            }
        }
    }
    @SubscribeEvent(priority=EventPriority.LOW)
    public void hud(RenderGameOverlayEvent.Post e){
        if(!options.hud || favorites.bits==0 || e.getType()!=RenderGameOverlayEvent.ElementType.HOTBAR)return;
        Minecraft mc=Minecraft.func_71410_x();
        if(mc.field_71439_g==null || mc.field_71439_g.func_175149_v() || mc.field_71474_y.field_74319_N)return;
        ScaledResolution res=e.getResolution();
        try(Markers m=new Markers()){
            for(int i=0;i<9;i++)if(favorites.locked(i))
                m.lock(HotbarSlotLayout.x(res.func_78326_a(),i),HotbarSlotLayout.y(res.func_78328_b()),options.style,bypassHeld());
        }
    }
}
