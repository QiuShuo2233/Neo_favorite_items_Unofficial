package mycraft.yuyears.neofavoriteitems.legacy;
import net.minecraftforge.fml.common.*;
import net.minecraftforge.fml.common.event.*;
import net.minecraftforge.fml.common.eventhandler.*;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.*;
import net.minecraft.client.gui.inventory.*;
import net.minecraft.client.settings.*;
import net.minecraft.util.ScreenShotHelper;
import net.minecraft.world.*;
import net.minecraft.inventory.*;
import net.minecraft.entity.player.InventoryPlayer;
import java.util.*;
import mycraft.yuyears.neofavoriteitems.client.ui.*;
import mycraft.yuyears.neofavoriteitems.client.ui.layout.*;
import mycraft.yuyears.neofavoriteitems.client.NeoFavoriteItemsConfigScreen;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
@Mod(modid="nfi_test",version="1",dependencies="required-after:neo_favorite_items")
public class Check {
    int phase,t;
    Nfi n;
    @Mod.EventHandler public void init(FMLPostInitializationEvent e){
        n=ClickGuard.active;
        MinecraftForge.EVENT_BUS.register(this);
    }
    void verify(boolean ok,String desc){if(!ok)throw new AssertionError(desc);System.out.println("CHECK OK "+desc);}
    void shot(Minecraft m,String file){ScreenShotHelper.func_148259_a(m.field_71412_D,file+".png",m.field_71443_c,m.field_71440_d,m.func_147110_a());}
    static java.lang.reflect.Field field(Class<?> c,String name)throws Exception{
        java.lang.reflect.Field f=c.getDeclaredField(name); f.setAccessible(true);return f;
    }
    boolean click(GuiContainer g,int button,boolean down,int slot)throws Exception{
        Minecraft m=Minecraft.func_71410_x();
        Class<?> mouse=org.lwjgl.input.Mouse.class;
        field(mouse,"event_x").setInt(null,(g.getGuiLeft()+16+slot*18)*m.field_71443_c/g.field_146294_l);
        field(mouse,"event_y").setInt(null,(g.field_146295_m-1-g.getGuiTop()-150)*m.field_71440_d/g.field_146295_m);
        field(mouse,"eventButton").setInt(null,button);
        field(mouse,"eventState").setBoolean(null,down);
        return MinecraftForge.EVENT_BUS.post(new net.minecraftforge.client.event.GuiScreenEvent.MouseInputEvent.Pre(g));
    }
    void help(Minecraft m,String page)throws Exception{
        Object ui=m.field_71462_r;
        Object panel=field(ui.getClass(),"configPanel").get(ui);
        if(field(ui.getClass(),"laidOut").get(ui)!=field(ui.getClass(),"configPage").get(ui)){
            ((NeoFavoriteItemsConfigScreen)ui).func_73863_a(0,0,0);
            panel=field(ui.getClass(),"configPanel").get(ui);
        }
        List<?> rows=(List<?>)field(NfiConfigPanel.class,"rows").get(panel);
        int count=0;
        for(Object r:rows){
            for(Object o:(List<?>)field(NfiConfigRow.class,"rowWidgets").get(r)){
                NfiWidget w=(NfiWidget)o;
                if(w.tooltip()==null||w.tooltip().isEmpty())throw new AssertionError("no help "+page+" "+field(NfiConfigRow.class,"label").get(r));
                count++;
            }
        }
        verify(count>0,page+" tooltips "+count);
    }
    @SubscribeEvent public void renderHover(net.minecraftforge.client.event.GuiScreenEvent.DrawScreenEvent.Pre e){
        if(phase==2 && (t==173||t==174) && e.getGui() instanceof NeoFavoriteItemsConfigScreen){
            e.setCanceled(true);
            e.getGui().func_73863_a(154,198,0);
        }
    }
    void useChecks(EntityPlayerMP p,Policy policy){
        UseGuard use=new UseGuard();
        policy.tier=1;
        InventoryPlayer inv=p.field_71071_by;
        for(String id:new String[]{"apple","stone","bow","water_bucket","potion"}){
            ItemStack item=new ItemStack(net.minecraft.item.Item.func_111206_d("minecraft:"+id));
            inv.func_70299_a(0,item);
            Policy.Action a=id.equals("apple")?Policy.Action.FOOD:id.equals("stone")?Policy.Action.PLACE:id.equals("bow")?Policy.Action.USE:Policy.Action.CONVERT;
            for(int value:new int[]{2,1}){
                policy.change(0,Policy.Action.USE,id.equals("apple")||id.equals("stone")?2:1);
                policy.change(0,a,value);
                net.minecraftforge.event.entity.player.PlayerInteractEvent.RightClickBlock b=new net.minecraftforge.event.entity.player.PlayerInteractEvent.RightClickBlock(p,net.minecraft.util.EnumHand.MAIN_HAND,new net.minecraft.util.math.BlockPos(1,1,1),net.minecraft.util.EnumFacing.UP,new net.minecraft.util.math.Vec3d(0,0,0));
                net.minecraftforge.event.entity.player.PlayerInteractEvent.RightClickItem i=new net.minecraftforge.event.entity.player.PlayerInteractEvent.RightClickItem(p,net.minecraft.util.EnumHand.MAIN_HAND);
                use.block(b);use.use(i);
                verify((b.getUseItem()==Event.Result.DENY)==(value==2)&&i.isCanceled()==(value==2),"use "+id+" "+value);
            }
        }
        ItemStack tool=new ItemStack(net.minecraft.item.Item.func_111206_d("minecraft:iron_pickaxe"));
        inv.func_70299_a(0,tool);use.tick(new TickEvent.PlayerTickEvent(TickEvent.Phase.START,p));
        for(int value:new int[]{2,1}){
            policy.change(0,Policy.Action.DATA,value);policy.change(0,Policy.Action.DURABILITY,value);
            tool.func_77982_d(new net.minecraft.nbt.NBTTagCompound());
            tool.func_96631_a(1,new Random(1),p);
            verify(tool.func_77942_o()==(value==1)&&tool.func_77952_i()==(value==1?1:0),"NBT and wear "+value);
        }
    }
    void pickup(Minecraft m)throws Exception{
        m.func_71401_C().func_152344_a(()->{
            EntityPlayerMP p=m.func_71401_C().func_184103_al().func_181057_v().get(0);
            ServerLocks f=ServerLocks.state(p.field_71135_a);
            verify(f!=null&&f.locked(0)&&f.guard()&&!f.policy.allow(0,Policy.Action.PICK)&&f.policy.allow(0,Policy.Action.STACK),"screen to server pickup policy");
            InventoryPlayer inv=p.field_71071_by;
            Policy saved=f.policy;
            try{
                f.policy=new Policy();f.policy.from(saved);
                for(int tier=0;tier<3;tier++){
                    f.policy.tier=tier;
                    for(int i=0;i<41;i++)inv.func_70299_a(i,ItemStack.field_190927_a);
                    inv.field_70461_c=0;
                    f.policy.change(40,Policy.Action.PICK,2);
                    inv.func_70299_a(40,new ItemStack(Blocks.field_150348_b,23));
                    inv.func_70299_a(0,new ItemStack(Blocks.field_150348_b,32));
                    EntityItem d=drop(p);
                    verify(d.field_70128_L&&inv.func_70301_a(0).func_190916_E()==32&&inv.func_70301_a(1).func_190916_E()==8,"EntityItem 32 locked + 8 free tier "+tier);
                    verify(inv.func_70301_a(40).func_190916_E()==23,"offhand skipped "+tier);
                    ItemStack extra=new ItemStack(Blocks.field_150348_b,8);
                    verify(inv.func_70432_d(extra)==1&&!inv.func_191971_c(0,extra)&&extra.func_190916_E()==8,"fixed add rejected "+tier);
                    net.minecraftforge.items.wrapper.InvWrapper w=new net.minecraftforge.items.wrapper.InvWrapper(inv);
                    verify(w.insertItem(0,extra,true)==extra&&w.insertItem(0,extra,false)==extra&&inv.func_70301_a(0).func_190916_E()==32,"Forge simulated and actual "+tier);
                    for(int i=1;i<36;i++)inv.func_70299_a(i,new ItemStack(Blocks.field_150346_d,64));
                    d=drop(p);
                    verify(!d.field_70128_L&&d.func_92059_d().func_190916_E()==8&&inv.func_70301_a(0).func_190916_E()==32,"full inventory retained drop "+tier);
                    inv.func_70299_a(7,new ItemStack(Blocks.field_150348_b,62));
                    d=drop(p);
                    verify(!d.field_70128_L&&d.func_92059_d().func_190916_E()==6&&inv.func_70301_a(7).func_190916_E()==64&&inv.func_70301_a(0).func_190916_E()==32,"partial 2 accepted remainder 6 "+tier);
                    inv.func_70299_a(8,ItemStack.field_190927_a);
                    inv.func_70299_a(7,new ItemStack(Blocks.field_150348_b,62));
                    d=drop(p);
                    verify(d.field_70128_L&&inv.func_70301_a(7).func_190916_E()==64&&inv.func_70301_a(8).func_190916_E()==6,"partial 2 then 6 "+tier);
                    inv.func_70299_a(8,new ItemStack(Blocks.field_150346_d,64));
                    f.policy.change(0,Policy.Action.STACK,2);
                    f.policy.change(-1,Policy.Action.PICK,0);
                    f.policy.change(0,Policy.Action.PICK,1);
                    d=drop(p);
                    verify(d.field_70128_L&&inv.func_70301_a(0).func_190916_E()==40,"allow pickup 40 "+tier);
                    f.policy.change(0,Policy.Action.PICK,0);
                    f.policy.change(-1,Policy.Action.PICK,0);
                    d=drop(p);
                    verify(!d.field_70128_L&&inv.func_70301_a(0).func_190916_E()==40,"global deny inherited "+tier);
                    f.policy.change(0,Policy.Action.STACK,1);
                    f.policy.change(0,Policy.Action.PICK,2);
                    f.policy.change(-1,Policy.Action.PICK,1);
                }
                f.policy=new Policy();
                for(int i=0;i<41;i++)inv.func_70299_a(i,ItemStack.field_190927_a);
                inv.func_70299_a(0,new ItemStack(Blocks.field_150348_b,31));
                verify(drop(p).field_70128_L&&inv.func_70301_a(0).func_190916_E()==39,"fresh policy default pickup 31 to 39");
                f.policy.change(-1,Policy.Action.PICK,0);
                verify(drop(p).field_70128_L&&inv.func_70301_a(0).func_190916_E()==39&&inv.func_70301_a(1).func_190916_E()==8,"both off: pickup redirected");
                useChecks(p,f.policy);
            }finally{f.policy=saved;}
        }).get(12,java.util.concurrent.TimeUnit.SECONDS);
    }
    EntityItem drop(EntityPlayerMP p){
        EntityItem d=new EntityItem(p.field_70170_p,p.field_70165_t,p.field_70163_u,p.field_70161_v,new ItemStack(Blocks.field_150348_b,8));
        d.func_70100_b_(p);
        return d;
    }
    void inputs(GuiContainer g)throws Exception{
        java.nio.ByteBuffer keys=(java.nio.ByteBuffer)field(org.lwjgl.input.Keyboard.class,"keyDownBuffer").get(null);
        java.nio.ByteBuffer mouse=(java.nio.ByteBuffer)field(org.lwjgl.input.Mouse.class,"buttons").get(null);
        int key=n.lock.func_151463_i(),by=n.bypass.func_151463_i();
        keys.put(key,(byte)1);mouse.put(0,(byte)1);
        verify(click(g,0,true,1) && n.favorites.locked(1),"actual mouse press");
        verify(click(g,-1,false,2) && n.favorites.locked(2),"drag paints");
        verify(click(g,-1,false,1) && n.favorites.locked(1),"drag does not toggle twice");
        mouse.put(0,(byte)0);click(g,0,false,2);keys.put(key,(byte)0);
        Minecraft m=Minecraft.func_71410_x();
        InventoryPlayer inv=m.field_71439_g.field_71071_by;
        ItemStack cursor=new ItemStack(Blocks.field_150348_b,8);
        inv.func_70437_b(cursor);
        inv.func_70299_a(1,new ItemStack(Blocks.field_150348_b,31));
        for(int button=0;button<=1;button++){
            verify(click(g,button,true,1)&&click(g,button,false,1),"same item blocked mouse "+button);
            m.field_71442_b.func_187098_a(g.field_147002_h.field_75152_c,37,button,ClickType.PICKUP,m.field_71439_g);
            verify(inv.func_70445_o()==cursor&&cursor.func_190916_E()==8&&inv.func_70301_a(1).func_190916_E()==31,"same item held 8 locked 31 "+button);
        }
        inv.func_70299_a(1,new ItemStack(Blocks.field_150346_d,4));
        for(int b=0;b<=1;b++){
            for(int shift=0;shift<2;shift++){
                keys.put(42,(byte)shift);
                verify(click(g,b,true,1)&&click(g,b,false,1),"held stack press + release "+b+" shift "+shift);
                verify(click(g,b,false,1),"release only "+b);
                keys.put(42,(byte)0);
            }
            verify(click(g,b,true,1)&&click(g,b,false,3),"blocked press cannot escape");
        }
        keys.put(57,(byte)1);
        verify(click(g,0,true,3)&&click(g,0,false,3),"space bulk from unlocked slot");
        keys.put(57,(byte)0);
        verify(!click(g,0,true,3)&&!click(g,0,false,3),"normal unlocked");
        for(Slot slot:g.field_147002_h.field_75151_b)if(n.ender.resolve(slot)==1){
            for(ClickType type:new ClickType[]{ClickType.PICKUP,ClickType.QUICK_MOVE,ClickType.SWAP,ClickType.THROW}){
                m.field_71442_b.func_187098_a(g.field_147002_h.field_75152_c,slot.field_75222_d,0,type,m.field_71439_g);
                verify(inv.func_70445_o()==cursor && cursor.func_190916_E()==8 && inv.func_70301_a(1).func_190916_E()==4,"controller "+type);
            }
        }
        inv.func_70437_b(ItemStack.field_190927_a);
        verify(click(g,0,true,1),"locked click cancelled");
        keys.put(by,(byte)1);
        verify(!click(g,0,true,1),"bypass");
        keys.put(by,(byte)0);
        click(g,0,false,1);
        keys.put(key,(byte)1);click(g,0,true,1);click(g,0,false,1);keys.put(key,(byte)0);
        verify(!n.favorites.locked(1),"unlock");
        for(int i=0;i<36;i++)inv.func_70299_a(i,ItemStack.field_190927_a);
        inv.func_70299_a(0,new ItemStack(Blocks.field_150348_b,32));
        Policy policy=Policy.client;
        int old=policy.defaults;
        verify(!policy.allow(-1,Policy.Action.STACK)&&policy.allow(-1,Policy.Action.PICK),"manual denied and pickup allowed by default");
        policy.defaults&=~Policy.Action.PICK.bit();
        inv.func_70441_a(new ItemStack(Blocks.field_150348_b,8));
        verify(inv.func_70301_a(0).func_190916_E()==32&&inv.func_70301_a(1).func_190916_E()==8,"skip locked partial");
        policy.defaults=old;
        inv.func_70441_a(new ItemStack(Blocks.field_150348_b,8));
        verify(inv.func_70301_a(0).func_190916_E()==40,"same item allowed");
        boolean empty=Nfi.rules().general.allowItemsIntoLockedEmptySlots;
        Nfi.rules().general.allowItemsIntoLockedEmptySlots=true;
        inv.func_70437_b(new ItemStack(Blocks.field_150348_b,3));
        verify(!ClickGuard.blocks(n,g.field_147002_h,g.field_147002_h.func_75139_a(9),0,ClickType.PICKUP_ALL,false),"double supported");
        g.field_147002_h.func_184996_a(9,0,ClickType.PICKUP_ALL,m.field_71439_g);
        verify(inv.func_70445_o().func_190916_E()==11&&inv.func_70301_a(0).func_190916_E()==40&&inv.func_70301_a(1).func_190926_b(),"double collected only free source");
        inv.func_70437_b(ItemStack.field_190927_a);
        inv.func_70299_a(1,new ItemStack(Blocks.field_150348_b,8));
        Nfi.rules().general.allowItemsIntoLockedEmptySlots=false;
        inv.func_70299_a(0,ItemStack.field_190927_a);
        inv.func_70441_a(new ItemStack(Blocks.field_150346_d,5));
        verify(inv.func_70301_a(0).func_190926_b()&&inv.func_70301_a(2).func_190926_b()&&inv.func_70301_a(3).func_190916_E()==5,"skip empty lock");
        verify(Transfer.hasMerge(),"merge hook installed");
        InventoryBasic box=new InventoryBasic("guard",true,27);
        ContainerChest chest=new ContainerChest(inv,box,m.field_71439_g);
        box.func_70299_a(0,new ItemStack(Blocks.field_150346_d,11));
        for(int i=0;i<36;i++)inv.func_70299_a(i,ItemStack.field_190927_a);
        policy.tier=0;
        verify(!ClickGuard.blocks(n,chest,chest.func_75139_a(0),0,ClickType.QUICK_MOVE,false),"compatible safe split allowed");
        policy.tier=1;
        verify(!ClickGuard.blocks(n,chest,chest.func_75139_a(0),0,ClickType.QUICK_MOVE,false),"safe split allowed");
        chest.func_82846_b(m.field_71439_g,0);
        int total=box.func_70301_a(0).func_190916_E();
        for(int i=0;i<36;i++){
            if(n.favorites.locked(i)&&!inv.func_70301_a(i).func_190926_b())throw new AssertionError("shift hit "+i);
            total+=inv.func_70301_a(i).func_190916_E();
        }
        verify(total==11&&box.func_70301_a(0).func_190926_b(),"shift excluded locks and conserved items");
        net.minecraftforge.items.wrapper.InvWrapper wrap=new net.minecraftforge.items.wrapper.InvWrapper(inv);
        inv.func_70299_a(0,new ItemStack(Blocks.field_150346_d,5));
        verify(wrap.extractItem(0,2,false).func_190926_b()&&inv.func_70301_a(0).func_190916_E()==5,"forge extraction excluded");
        ItemStack wrong=new ItemStack(Blocks.field_150348_b,6);
        verify(wrap.insertItem(2,wrong,false)==wrong&&inv.func_70301_a(2).func_190926_b(),"forge insertion excluded");
        java.util.List<Integer> from=new java.util.ArrayList<>(java.util.Arrays.asList(0,1,2,3));
        verify(!InventoryHooks.refill(inv,4,from)&&from.equals(java.util.Arrays.asList(1,3)),"refill source filter");
        verify(InventoryHooks.refill(inv,0,from),"refill target filter");
        policy.bypass=2;keys.put(by,(byte)1);verify(!Nfi.bypassHeld(),"forced lock");
        policy.bypass=1;verify(!Nfi.bypassHeld(),"delay");
        keys.put(by,(byte)0);policy.bypass=0;
        for(int j=0;j<36;j++)inv.func_70299_a(j,new ItemStack(Blocks.field_150346_d,64));
        inv.func_70299_a(0,ItemStack.field_190927_a);
        ItemStack excess=new ItemStack(Blocks.field_150348_b,20);
        verify(!inv.func_70441_a(excess)&&excess.func_190916_E()==20,"full inventory retained remainder");
        for(int j=0;j<36;j++)inv.func_70299_a(j,ItemStack.field_190927_a);
        Nfi.rules().general.allowItemsIntoLockedEmptySlots=empty;
    }
    @SubscribeEvent public void tick(TickEvent.ClientTickEvent e){
        if(e.phase!=TickEvent.Phase.END)return;
        Minecraft m=Minecraft.func_71410_x();
        try{
            if(phase==0 && m.field_71462_r instanceof GuiMainMenu && ++t>25){
                phase=1;t=0;
                m.func_71371_a("NfiTest-"+System.currentTimeMillis(),"NfiTest",new WorldSettings(12,GameType.SURVIVAL,false,false,WorldType.field_77138_c));
            }else if(phase==1 && m.field_71439_g!=null && m.field_71441_e!=null && ++t>60){
                phase=2;t=0;
                if(n.sorting.available()){ n.options.sync=true; n.set(8,true);verify((n.favorites.mirrored&256)!=0,"BogoSorter mirror");n.set(8,false);verify(n.favorites.mirrored==0,"BogoSorter unlock");n.options.sync=false;} n.favorites.bits=0; n.options.sound=true;
                n.set(0,true);n.set(40,true);n.set(9,true);n.set(35,true);n.set(39,true);
                Favorites saved=new Favorites(new java.io.File(m.field_71412_D,"config"));saved.update(m);
                verify(saved.bits==n.favorites.bits && saved.bits!=0,"persistence");
                verify(n.blocksKey(m.field_71474_y.field_74316_C.func_151463_i(),9),"drop in GUI");
                verify(n.blocksKey(m.field_71474_y.field_151456_ac[0].func_151463_i(),10),"number swap");
                verify(!n.blocksKey(m.field_71474_y.field_74316_C.func_151463_i(),10),"unlocked slot");
                if(m.field_71462_r!=null)m.func_147108_a(null);
                KeyBinding q=m.field_71474_y.field_74316_C;
                KeyBinding.func_74507_a(q.func_151463_i());n.guardWorld();
                verify(!q.func_151468_f(),"drop press consumed");
                m.func_147108_a(new GuiInventory(m.field_71439_g));
            }else if(phase==2){
                ++t;
                if(t==10&&n.sorting.available()){
                    InventoryPlayer inv=m.field_71439_g.field_71071_by;
                    for(int i=9;i<36;i++)inv.func_70299_a(i,ItemStack.field_190927_a);
                    inv.func_70299_a(9,new ItemStack(Blocks.field_150348_b,7));
                    inv.func_70299_a(14,new ItemStack(Blocks.field_150348_b,13));
                    inv.func_70299_a(22,new ItemStack(Blocks.field_150348_b,15));
                    Class<?> sh=Class.forName("com.cleanroommc.bogosorter.common.sort.SortHandler");
                    Object obj=sh.getConstructor(net.minecraft.entity.player.EntityPlayer.class,Container.class,Class.forName("it.unimi.dsi.fastutil.ints.Int2ObjectMap")).newInstance(m.field_71439_g,m.field_71439_g.field_71069_bz,Class.forName("it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap").newInstance());
                    sh.getMethod("sort",int.class,boolean.class).invoke(obj,14,false);
                    int sum=0,stacks=0;
                    for(int i=9;i<36;i++){int num=inv.func_70301_a(i).func_190916_E();sum+=num;if(num>0)stacks++;}
                    verify(inv.func_70301_a(9).func_190916_E()==7&&inv.func_70301_a(35).func_190926_b()&&stacks==2&&sum==35,"BogoSorter real sort locked7 free28 conserved "+sum+" stacks "+stacks);
                    InventoryBasic target=new InventoryBasic("test",true,27);
                    ContainerChest chest=new ContainerChest(inv,target,m.field_71439_g);
                    Class<?> api=Class.forName("com.cleanroommc.bogosorter.BogoSortAPI");
                    Object anchor=api.getMethod("getSlot",Container.class,int.class).invoke(null,chest,27);
                    Class.forName("com.cleanroommc.bogosorter.ShortcutHandler").getMethod("moveAllItems",net.minecraft.entity.player.EntityPlayer.class,Container.class,Class.forName("com.cleanroommc.bogosorter.api.ISlot"),boolean.class).invoke(null,m.field_71439_g,chest,anchor,false);
                    sh=Class.forName("com.cleanroommc.bogosorter.ShortcutHandler");
                    sh.getMethod("moveSingleItem",net.minecraft.entity.player.EntityPlayer.class,Container.class,Class.forName("com.cleanroommc.bogosorter.api.ISlot"),boolean.class).invoke(null,m.field_71439_g,chest,anchor,false);
                    int moved=0;for(int j=0;j<27;j++)moved+=target.func_70301_a(j).func_190916_E();
                    verify(moved==28&&inv.func_70301_a(9).func_190916_E()==7,"BogoSorter moveAll locked anchor moved="+moved);
                }
                if(t==10 && !n.sorting.available())inputs((GuiContainer)m.field_71462_r); if(t==20 || t==50){
                    GuiContainer g=(GuiContainer)m.field_71462_r;Set<Integer> seen=new HashSet<>();
                    for(Slot s:g.field_147002_h.field_75151_b){
                        int i=Nfi.index(s);
                        if(i>=0){
                            seen.add(i);
                            if(Nfi.locate(g,g.getGuiLeft()+s.field_75223_e+8,g.getGuiTop()+s.field_75221_f+8)!=s)throw new AssertionError("Position "+i);
                        }
                    }
                    verify(seen.size()==(t==20?41:36),"player slots "+seen.size()+" at "+g.getGuiLeft()+","+g.getGuiTop());
                    shot(m,"inv"+t);
                }
                if(t==32)m.func_147108_a(new GuiChest(m.field_71439_g.field_71071_by,new InventoryBasic("Test",true,27)));
                if(t==62)m.func_147108_a(new mycraft.yuyears.neofavoriteitems.client.NeoFavoriteItemsConfigScreen(null));
                if(t==82){shot(m,"config");help(m,"render");}
                if(t>=83 && t<=121 && m.field_71462_r instanceof mycraft.yuyears.neofavoriteitems.client.NeoFavoriteItemsConfigScreen){
                    mycraft.yuyears.neofavoriteitems.client.NeoFavoriteItemsConfigScreen ui=(mycraft.yuyears.neofavoriteitems.client.NeoFavoriteItemsConfigScreen)m.field_71462_r;
                    if(t==83)ui.mouseClicked(240.0,42,0);
                    if(t==86){shot(m,"logic");help(m,"client");}
                    if(t==87)ui.mouseClicked(400.0,42,0);
                    if(t==90){shot(m,"rules");help(m,"server");}
                    if(t==91)ui.mouseClicked(170.0,42,0);
                    if(t==94)ui.mouseClicked(150.0,189,0);
                    if(t==98)shot(m,"layers");
                    if(t==100)ui.mouseClicked(330.0,138,0);
                    if(t==114)ui.mouseClicked(421.0,337,0);
                }
                if(t==116)verify(m.field_71462_r==null,"cancel closed");
                if(t==117){
                    verify(Rules.local().feedback.uiTheme.equals("DEFAULT"),"theme reverted");
                    m.func_147108_a(new mycraft.yuyears.neofavoriteitems.client.NeoFavoriteItemsConfigScreen(null));
                }
                if(t>=120&&t<=127){
                    mycraft.yuyears.neofavoriteitems.client.NeoFavoriteItemsConfigScreen ui=(mycraft.yuyears.neofavoriteitems.client.NeoFavoriteItemsConfigScreen)m.field_71462_r;
                    if(t==120)ui.mouseClicked(330.0,138,0);
                    if(t==123)ui.mouseClicked(210.0,216,0);
                    if(t==127)ui.mouseClicked(350.0,338,0);
                }
                if(t==130){
                    verify(m.field_71462_r instanceof NeoFavoriteItemsConfigScreen,"apply stays");
                    NeoFavoriteItemsConfigScreen ui=(NeoFavoriteItemsConfigScreen)m.field_71462_r;
                    shot(m,"applied");
                    ui.mouseClicked(330.0,138,1);
                    verify(!field(ui.getClass(),"theme").get(ui).toString().equals("DARK"),"reverse theme");
                    ui.mouseClicked(425.0,338,0);
                    verify(m.field_71462_r==null&&Rules.local().feedback.uiTheme.equals("DARK"),"cancel after apply");
                    mycraft.yuyears.neofavoriteitems.ConfigManager.getInstance().reload();
                    verify(Rules.local().feedback.uiTheme.equals("DARK"),"theme persisted");
                    verify(Rules.local().overlay.lockedLayers.size()==2,"second layer persisted");
                    m.func_147108_a(new mycraft.yuyears.neofavoriteitems.client.NeoFavoriteItemsConfigScreen(null));
                }
                if(t==134)shot(m,"reopen");
                if(t==136){m.field_71474_y.field_74335_Z=3; m.func_147108_a(new mycraft.yuyears.neofavoriteitems.client.NeoFavoriteItemsConfigScreen(null));}
                if(t==141)shot(m,"small");
                if(t==144){m.field_71474_y.field_74335_Z=2;m.func_147108_a(new mycraft.yuyears.neofavoriteitems.client.NeoFavoriteItemsConfigScreen(null));}
                if(t>=146&&t<166){
                    mycraft.yuyears.neofavoriteitems.client.NeoFavoriteItemsConfigScreen ui=(mycraft.yuyears.neofavoriteitems.client.NeoFavoriteItemsConfigScreen)m.field_71462_r;
                    if(t==146)ui.mouseClicked(320.0,42,0);
                    if(t==148){
                        shot(m,"policy");help(m,"policy");
                        Policy draft=(Policy)field(ui.getClass(),"protection").get(ui);
                        ui.mouseClicked(355.0,96,1);verify(draft.tier==0,"right previous");
                        ui.mouseClicked(355.0,96,1);verify(draft.tier==2,"right wraps");
                        ui.mouseClicked(355.0,96,0);ui.mouseClicked(355.0,96,0);verify(draft.tier==1,"left wraps");
                    }
                    if(t==149){
                        Policy draft=(Policy)field(ui.getClass(),"protection").get(ui);
                        verify(!draft.allow(-1,Policy.Action.STACK)&&draft.allow(-1,Policy.Action.PICK),"UI defaults manual off pickup on");
                        ui.mouseClicked(355.0,213,0);
                        verify(draft.allow(-1,Policy.Action.STACK),"manual switch enabled");
                        ui.mouseClicked(355.0,213,1);
                    }
                    if(t==151)ui.mouseClicked(475.0,42,0);
                    if(t==153){shot(m,"diag");help(m,"diagnostics");
                        m.func_71401_C().func_152344_a(()->{
                            EntityPlayerMP p=m.func_71401_C().func_184103_al().func_181057_v().get(0);
                            p.field_71071_by.func_70299_a(0,new ItemStack(Blocks.field_150348_b,32));
                        }).get();
                    }
                    if(t==154)ui.mouseClicked(350.0,128,0);
                    if(t==155)ui.mouseClicked(350.0,338,0);
                    if(t==155)t=166;
                }
                if(t==167){
                    verify(!Policy.client.allow(0,Policy.Action.STACK),"policy applied");
                    m.func_147108_a(new mycraft.yuyears.neofavoriteitems.client.NeoFavoriteItemsConfigScreen(0));
                }
                if(t==170){shot(m,"single");help(m,"single");n.set(0,true);}
                if(t==172)((NeoFavoriteItemsConfigScreen)m.field_71462_r).mouseClicked(160.0,175,0);
                if(t==173){
                    NeoFavoriteItemsConfigScreen ui=(NeoFavoriteItemsConfigScreen)m.field_71462_r;
                    ui.mouseClicked(350.0,198,1);
                    verify(((Policy)field(ui.getClass(),"protection").get(ui)).mode(0,Policy.Action.PICK)==2,"right inheritance to deny");
                    NfiGraphics g=(NfiGraphics)field(NfiScreen.class,"graphics").get(ui);
                    ui.func_73863_a(150,198,0);verify(g.tooltip()!=null&&g.tooltip().contains("捡起"),"label tooltip");
                    ui.func_73863_a(350,198,0);verify(g.tooltip()!=null&&g.tooltip().contains("右键上一项"),"button tooltip");
                }
                if(t==174){
                    shot(m,"pickup");
                }
                if(t==171||t==175){
                    mycraft.yuyears.neofavoriteitems.client.NeoFavoriteItemsConfigScreen ui=(mycraft.yuyears.neofavoriteitems.client.NeoFavoriteItemsConfigScreen)m.field_71462_r;
                    if(t==171)ui.mouseClicked(350.0,104,0);else ui.mouseClicked(350.0,338,0);
                }
                if(t==176){
                    NeoFavoriteItemsConfigScreen ui=(NeoFavoriteItemsConfigScreen)m.field_71462_r;
                    NfiConfigPanel panel=(NfiConfigPanel)field(ui.getClass(),"configPanel").get(ui);
                    ui.mouseScrolled(320.0,162.0,0,-1);
                    int offset=panel.scrollOffset();
                    ui.mouseClicked(350.0,338,0);
                    verify(m.field_71462_r==ui&&offset>0&&panel.scrollOffset()==offset,"second apply scroll retained");
                }
                if(t==178)verify(m.field_71462_r instanceof NeoFavoriteItemsConfigScreen&& !Policy.client.allow(0,Policy.Action.PICK),"single apply stays");
                if(t==185){
                    pickup(m);
                    for(Policy.Action a:Policy.Action.values()){
                        Policy x=new Policy();x.change(-1,a,0);x.change(1,a,1);x.change(2,a,2);
                        Policy y=new Policy();y.from(x);verify(!y.allow(0,a)&&y.allow(1,a)&&!y.allow(2,a)&&y.mode(2,a)==2,"policy wire "+a);
                    }
                    verify(Policy.client.allow(0,Policy.Action.STACK)&&!Policy.client.allow(1,Policy.Action.STACK),"independent override");
                    Policy stale=new Policy();stale.from(Policy.client);
                    Policy updated=new Policy();updated.from(Policy.client);
                    updated.change(0,Policy.Action.RIGHT,1);
                    Nfi.commitRules(updated,0);
                    stale.change(-1,Policy.Action.RIGHT,0);
                    Nfi.commitRules(stale,-1);
                    verify(Policy.client.allow(0,Policy.Action.RIGHT)&&!Policy.client.allow(1,Policy.Action.RIGHT),"global draft preserves newer slot");
                    Policy newer=new Policy();newer.from(Policy.client);
                    newer.change(-1,Policy.Action.PICK,0);
                    Nfi.commitRules(newer,-1);
                    stale.change(0,Policy.Action.PICK,1);
                    Nfi.commitRules(stale,0);
                    verify(Policy.client.allow(0,Policy.Action.PICK)&&!Policy.client.allow(1,Policy.Action.PICK),"slot draft preserves newer global");
                    Policy roundtrip=Vault.read(Vault.local(n.favorites.scope())).policy;
                    verify(roundtrip.allow(0,Policy.Action.PICK)&&!roundtrip.allow(1,Policy.Action.PICK),"slot priority after disk read");
                    Policy draft=new Policy();draft.from(Policy.client);draft.reset(0);draft.reset(-1);Nfi.commit(draft);
                    Policy test=new Policy();test.change(1,Policy.Action.MEMORY,1);
                    ItemStack stone=new ItemStack(Blocks.field_150348_b,32);
                    test.remembers(1,stone);
                    verify(test.accepts(1,ItemStack.field_190927_a,new ItemStack(Blocks.field_150348_b,1),Nfi.rules()),"same memory ignores count");
                    stone.func_151001_c("different");
                    verify(!test.accepts(1,ItemStack.field_190927_a,stone,Nfi.rules()),"strict memory checks NBT");
                    test.match=1;test.remembers(1,stone);
                    verify(test.accepts(1,ItemStack.field_190927_a,new ItemStack(Blocks.field_150348_b,2),Nfi.rules()),"normal memory ignores NBT");
                    test.match=2;test.remembers(1,stone);
                    verify(test.accepts(1,ItemStack.field_190927_a,new ItemStack(Blocks.field_150348_b,1,3),Nfi.rules()),"loose memory ignores meta");
                    java.nio.file.Path path=Vault.root.resolve("testonly.bin");
                    Vault.write(path,3,test);Vault.write(path,0,test);
                    verify(Vault.read(path).bits==0,"explicit empty persisted");
                    java.nio.file.Files.write(path,new byte[]{1,2});
                    verify(Vault.read(path).bits==3,"checksum recovery");
                    ServerLocks old15=Vault.read(Vault.root.resolve("legacy151.bin"));
                    verify(old15!=null&&old15.bits==0x18800000205L&&!old15.policy.strict()&&old15.policy.autoReport(),"1.5.0 record and upgrade defaults");
                    verify(!old15.policy.allow(-1,Policy.Action.STACK)&&old15.policy.allow(-1,Policy.Action.PICK),"legacy upgraded defaults");
                    Policy legacy=new Policy();legacy.defaults&=~(1<<28);
                    legacy.change(-1,Policy.Action.STACK,1);legacy.change(-1,Policy.Action.PICK,0);
                    legacy.change(0,Policy.Action.PICK,2);legacy.change(4,Policy.Action.STACK,1);
                    Vault.write(path,17,legacy);
                    Policy migrated=Vault.read(path).policy;
                    verify(!migrated.allow(0,Policy.Action.STACK)&&!migrated.allow(-1,Policy.Action.PICK)&&migrated.mode(0,Policy.Action.PICK)==2&&migrated.allow(4,Policy.Action.STACK),"old global deny pickup, preserve explicit slot");
                    migrated.change(-1,Policy.Action.STACK,1);Vault.write(path,17,migrated);
                    verify(Vault.read(path).policy.allow(-1,Policy.Action.STACK),"new manual permission survives reload");
                    Policy flags=new Policy();flags.strict(true);flags.autoReport(false);
                    Vault.write(Vault.root.resolve("flags.bin"),0,flags);
                    Policy reload=Vault.read(Vault.root.resolve("flags.bin")).policy;
                    verify(reload.strict()&&!reload.autoReport(),"both switches persisted");
                    Policy.client.autoReport(true);
                    for(int k=0;k<33;k++)Audit.log("test-report-"+k,true);
                    verify(Audit.recent().size()==32&&Audit.recent().get(31).endsWith("test-report-1"),"event FIFO");
                    verify(Audit.count()==32,"report FIFO");
                    java.nio.file.Path dir=Vault.root.resolve("diagnostics");
                    String[] names=dir.toFile().list();Arrays.sort(names);
                    Audit.log("test-report-32",true);
                    verify(Audit.recent().get(0).contains("×2")&&Arrays.asList(names).containsAll(Arrays.asList(dir.toFile().list())),"duplicate coalesced");
                    Policy.client.autoReport(false);Audit.log("manual-only",true);
                    verify(Arrays.asList(names).containsAll(Arrays.asList(dir.toFile().list())),"disabled auto");
                    verify(Audit.export()&&Audit.count()==32&&!java.nio.file.Files.exists(dir.resolve(names[0])),"manual rotates oldest");
                    System.out.println("CHECK DONE");phase=3;m.func_71400_g();}
                if(t>200){throw new AssertionError("timeout");}
                // System.out.println("CHECK DONE");phase=3;m.func_71400_g();}
            }
        }catch(Throwable x){System.out.println("CHECK FAIL");x.printStackTrace();phase=4;m.func_71400_g();}
    }
}


