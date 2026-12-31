package mycraft.yuyears.neofavoriteitems.legacy;
import java.util.*;
import java.lang.reflect.Method;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.inventory.*;
import net.minecraft.item.ItemStack;

/** Only split known AE player groups. Never issue a raw region packet to a server without NFI. */
final class Batch {
    static boolean sending;
    static boolean paired(){return Minecraft.getMinecraft().isIntegratedServerRunning()||Entry.remote;}
    static boolean hasServerHook(Container c){
        try{return c.getClass().getField("nfi151$region")!=null;}
        catch(Exception e){return false;}
    }
    // Server support is connection-specific. A matching 1.5.2 version alone
    // cannot distinguish servers released before the Supergiant adapter.
    static Object supergiantConnection,destinationConnection;
    static boolean inbound(Container c){
        Minecraft mc=Minecraft.getMinecraft();
        return paired()&&(mc.isIntegratedServerRunning()||destinationConnection!=null&&destinationConnection==mc.getConnection())
            &&supergiant(c)&&Transfer.aeDestinations(c);
    }
    static boolean supergiant(Container c){
        for(Class<?> k=c.getClass();k!=null;k=k.getSuperclass())
            if(k.getName().equals("ae2.container.AEBaseContainer"))return true;
        return false;
    }
    static boolean nativeRegion(Container c){
        if(!paired()||!hasServerHook(c))return false;
        Minecraft mc=Minecraft.getMinecraft();
        return !supergiant(c)||mc.isIntegratedServerRunning()||
            (supergiantConnection!=null&&supergiantConnection==mc.getConnection());
    }
    static boolean playerSlot(Container c,Slot s){
        if(Transfer.aePlayer(s))return true;
        if(s==null||!supergiant(c))return false;
        Minecraft mc=Minecraft.getMinecraft();
        return mc.player!=null&&s.inventory==mc.player.inventory
            &&s.getSlotIndex()>=0&&s.getSlotIndex()<36;
    }
    static boolean inGroup(Slot anchor,Slot candidate){
        if(Transfer.aePlayer(anchor))return candidate.getClass()==anchor.getClass();
        int i=candidate.getSlotIndex();
        return candidate.inventory==anchor.inventory&&i>=0&&i<36
            &&(i<9)==(anchor.getSlotIndex()<9);
    }
    static boolean enabled(GuiContainer g){
        if(supergiant(g.inventorySlots)){
            for(Class<?> k=g.getClass();k!=null;k=k.getSuperclass())
                if(k.getName().equals("ae2.client.gui.AEBaseGui"))return true;
            return false;
        }
        for(Class<?> k=g.getClass();k!=null;k=k.getSuperclass())if(k.getName().equals("appeng.client.gui.AEBaseGui")){
            try{Method m=k.getDeclaredMethod("enableSpaceClicking");m.setAccessible(true);return Boolean.TRUE.equals(m.invoke(g));}
            catch(Exception ex){return false;}
        }
        return false;
    }
    // Handle the actual press once before BogoSorter or another input
    // subscriber consumes it. Use AE's own window-aware action sender.
    static boolean sendSupergiantRegion(GuiContainer g,Slot slot){
        if(!supergiant(g.inventorySlots))return false;
        try{
            Class<?> gui=Class.forName("ae2.client.gui.AEBaseGui");
            Class<?> action=Class.forName("ae2.helpers.InventoryAction");
            Method send=gui.getDeclaredMethod("sendInventoryAction",action,int.class);
            send.setAccessible(true);
            send.invoke(g,action.getField("MOVE_REGION").get(null),slot.slotNumber);
            return true;
        }catch(ReflectiveOperationException|RuntimeException|LinkageError ex){
            Audit.log("AE2S 整区快捷键适配异常",true,ex);
            return false;
        }
    }
    private static final class Move {
        final Slot slot;final ItemStack before;
        Move(Slot s){slot=s;before=s.getStack().copy();}
    }
    private static GuiContainer gui;
    private static int window,wait;
    private static Move pending;
    private static final Deque<Move> moves=new ArrayDeque<>();
    private static void reset(){moves.clear();pending=null;gui=null;}
    static void enqueue(Nfi n,GuiContainer g,Slot anchor){
        if(gui!=null||!Minecraft.getMinecraft().player.inventory.getItemStack().isEmpty())return;
        for(Slot s:g.inventorySlots.inventorySlots)if(inGroup(anchor,s)){
            int i=n.ender.resolve(s);
            if(i<0||i>=36){reset();return;}
            if(!n.favorites.locked(i)&&s.getHasStack()&&s.canTakeStack(Minecraft.getMinecraft().player))moves.addLast(new Move(s));
        }
        if(!moves.isEmpty()){gui=g;window=g.inventorySlots.windowId;}
    }
    static void tick(Nfi n,Minecraft m){
        if(gui==null)return;
        if(m.currentScreen!=gui||m.player==null||m.player.openContainer!=gui.inventorySlots||
            gui.inventorySlots.windowId!=window||Policy.client.strict()||nativeRegion(gui.inventorySlots)||
            !m.player.inventory.getItemStack().isEmpty()){reset();return;}
        if(pending!=null){
            ItemStack now=pending.slot.getStack();
            if(ItemStack.areItemStacksEqual(now,pending.before)){if(++wait>=40)reset();return;}
            if(!now.isEmpty()){reset();return;}
            pending=null;
        }
        while(!moves.isEmpty()){
            Move move=moves.removeFirst();Slot s=move.slot;
            int i=n.ender.resolve(s);
            if(i<0||n.favorites.locked(i)||!s.canTakeStack(m.player))continue;
            if(gui.inventorySlots.getSlot(s.slotNumber)!=s||!ItemStack.areItemStacksEqual(move.before,s.getStack())){reset();return;}
            pending=move;wait=0;sending=true;
            try{m.playerController.windowClick(window,s.slotNumber,0,ClickType.QUICK_MOVE,m.player);}
            finally{sending=false;}
            return;
        }
        reset();
    }
}
