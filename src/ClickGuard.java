package mycraft.yuyears.neofavoriteitems.legacy;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.*;
import net.minecraft.item.ItemStack;
import org.lwjgl.input.Keyboard;

public final class ClickGuard {
    static Nfi active;
    static Policy local(net.minecraft.entity.player.InventoryPlayer inv,int i){
        Minecraft m=Minecraft.func_71410_x();
        return active!=null&&m!=null&&m.field_71439_g==inv.field_70458_d&&active.favorites.locked(i)&&!Nfi.bypassHeld()?Policy.client:null;
    }
    public static boolean capturingMouse() {
        return active != null && active.capturingMouse();
    }
    private static boolean warned;
    private static boolean ready(Minecraft m){
        return active!=null && m.func_152345_ab() && m.field_71439_g!=null &&
            !Nfi.bypassHeld();
    }
    public static boolean creative(ItemStack stack,int id){
        Minecraft m=Minecraft.func_71410_x();
        if(active==null || m.field_71439_g==null || !m.func_152345_ab())return false;
        active.sync();
        if(!ready(m)||!Nfi.rules().lockBehavior.preventClick)return false;
        Container c=m.field_71439_g.field_71069_bz;
        if(id<0 || id>=c.field_75151_b.size())return false;
        return active.favorites.locked(Nfi.index(c.field_75151_b.get(id)));
    }
    public static boolean window(int window,int id,int button,ClickType type,EntityPlayer p){
        Minecraft m=Minecraft.func_71410_x();
        if(active!=null && m.func_152345_ab())active.sync();
        if(p!=m.field_71439_g || !ready(m))return false;
        Container c=p.field_71070_bA;
        if(c==null || c.field_75152_c!=window)return false;
        GuiContainer g=m.field_71462_r instanceof GuiContainer?(GuiContainer)m.field_71462_r:null;
        return veto(g!=null && g.field_147002_h==c?g:null,c,null,id,button,type);
    }
    public static boolean gui(GuiContainer g,Slot slot,int id,int button,ClickType type){
        Minecraft m=Minecraft.func_71410_x();
        if(g!=m.field_71462_r || !ready(m))return false;
        // Creative trash sends one sendSlotPacket per slot. Filter those individually.
        if(g instanceof net.minecraft.client.gui.inventory.GuiContainerCreative && slot!=null &&
           type==ClickType.QUICK_MOVE && Nfi.index(slot)<0)return false;
        return veto(g,g.field_147002_h,slot,id,button,type);
    }
    private static boolean veto(GuiContainer g,Container c,Slot s,int id,int button,ClickType type){
        try{
            if(g!=null)active.ender.prepare(g,active.favorites);
            if(s==null && id>=0 && id<c.field_75151_b.size())s=c.field_75151_b.get(id);
            if(!blocks(active,c,s,button,type,g!=null && Keyboard.isKeyDown(Keyboard.KEY_SPACE)))return false;
            Audit.log(type+" #"+id+" · "+c.getClass().getName(),false);active.deny(null);
            return true;
        }catch(RuntimeException|LinkageError ex){
            Audit.log("适配异常 "+c.getClass().getName(),true,ex);if(!warned){warned=true;Nfi.LOG.warn("Unsupported container click",ex);}
            return true;
        }
    }
    static int localIndex(Slot s){
        return active==null?-1:active.ender.resolve(s);
    }
    static boolean protectedSlot(Slot s){
        return active!=null&&!Nfi.bypassHeld()&&active.favorites.locked(localIndex(s));
    }
    static boolean bogoRegion(GuiContainer g,Slot s){
        if(active==null||s==null||!active.sorting.available()||!Batch.paired()
            ||g instanceof net.minecraft.client.gui.inventory.GuiContainerCreative||Batch.enabled(g))return false;
        try{
            Class<?> api=Class.forName("com.cleanroommc.bogosorter.BogoSortAPI");
            return Boolean.TRUE.equals(api.getMethod("isValidSortable",Container.class).invoke(null,g.field_147002_h));
        }catch(ReflectiveOperationException|RuntimeException|LinkageError ex){return false;}
    }
    public static boolean bogoPacket(Object packet){
        if(active==null||packet==null||Batch.paired()||Nfi.bypassHeld())return false;
        String type=packet.getClass().getSimpleName();
        if(!type.equals("CSort")&&!type.equals("CShortcut")&&!type.equals("CHotbarSwap"))return false;
        Favorites f=active.favorites;
        if((f.bits|f.bagBits)==0)return false;
        // Sorting the external side of a vanilla chest cannot touch the player inventory.
        if(type.equals("CSort")&&Minecraft.func_71410_x().field_71439_g!=null){
            Container c=Minecraft.func_71410_x().field_71439_g.field_71070_bA;
            if(c.getClass()==ContainerChest.class)try{
                java.lang.reflect.Field h=packet.getClass().getDeclaredField("hover");h.setAccessible(true);
                int i=h.getInt(packet);
                if(i>=0&&i<c.field_75151_b.size()&&c.func_75139_a(i).field_75224_c==((ContainerChest)c).func_85151_d())return false;
            }catch(ReflectiveOperationException ignored){}
        }
        Audit.log("单端无法拆分 BogoSorter "+type,false);return true;
    }
    static boolean collect(int i,Slot s,ItemStack in){
        return active==null||Nfi.bypassHeld()||!active.favorites.locked(i)||
            !Policy.client.block(Nfi.rules(),i,s,ClickType.PICKUP_ALL,0,in,Nfi.online());
    }
    static boolean region(Nfi n,Container c,Slot s){
        if(s==null || (n.favorites.bits|n.favorites.bagBits)==0)return false;
        boolean aePlayer=Batch.playerSlot(c,s);
        for(Slot candidate:c.field_75151_b){
            if(aePlayer && !Batch.inGroup(s,candidate))continue;
            if(n.favorites.locked(n.ender.resolve(candidate)))return true;
        }
        return false;
    }
    static boolean blocks(Nfi n,Container c,Slot s,int button,ClickType type,boolean space){
        Favorites f=n.favorites;
        if((f.bits|f.bagBits)==0)return false;
        int src=n.ender.resolve(s);
        Minecraft mc=Minecraft.func_71410_x();
        
        if(type==ClickType.PICKUP_ALL&&Batch.paired()&&Transfer.collectable(c))return false;
        if(space&&(type==ClickType.PICKUP||type==ClickType.QUICK_MOVE)&&(button==0||button==1)&&src<0&&Batch.inbound(c)
            &&mc.field_71462_r instanceof GuiContainer&&Batch.enabled((GuiContainer)mc.field_71462_r))return false;
        if(space&&Batch.playerSlot(c,s)&&type==ClickType.PICKUP&&(button==0||button==1&&Batch.supergiant(c))&&Batch.nativeRegion(c)
            &&mc.field_71462_r instanceof GuiContainer&&Batch.enabled((GuiContainer)mc.field_71462_r))return false;
        if(src>=118&&f.locked(src))return true;
        if(f.locked(src)&&Policy.client.block(Nfi.rules(),src,s,type,button,mc.field_71439_g.field_71071_by.func_70445_o(),!mc.func_71387_A()&&Entry.remote))return true;
        if(type==ClickType.SWAP&&button>=0&&button<9&&f.locked(button)&&Policy.client.block(Nfi.rules(),button,null,type,button,null,Entry.remote&&!mc.func_71387_A()))return true;
        if(space && !Batch.sending && type!=ClickType.QUICK_MOVE && region(n,c,s))return true;
        if(type!=ClickType.PICKUP_ALL && type!=ClickType.QUICK_MOVE)return false;
        ItemStack stack=type==ClickType.PICKUP_ALL?
            Minecraft.func_71410_x().field_71439_g.field_71071_by.func_70445_o():
            s==null?ItemStack.field_190927_a:s.func_75211_c();
        // An indivisible transfer can fill an empty lock or merge into a partial stack.
        // Only consider the opposite inventory for a shift transfer.
        for(Slot dst:c.field_75151_b){
            int target=n.ender.resolve(dst);
            if(!f.locked(target))continue;
            if(type==ClickType.QUICK_MOVE&&Batch.paired()&&HandyView.mergeEnabled(c))continue;
            if(target>=118){if(HandyView.socketHit(dst,stack,type))return true;continue;}
            if(type==ClickType.PICKUP_ALL&&!Policy.client.block(Nfi.rules(),target,dst,type,button,stack,Nfi.online()))continue;
            if(type==ClickType.QUICK_MOVE&&Batch.paired()&&Transfer.filtered(c,dst,Batch.inbound(c)))continue;
            if(type==ClickType.QUICK_MOVE&&Policy.client.allow(target,Policy.Action.SHIFT)&&Policy.client.accepts(target,dst.func_75211_c(),stack,Nfi.rules()))continue;
            if(Transfer.hits(c,src,target,dst,stack,type))return true;
        }
        return false;
    }
}
