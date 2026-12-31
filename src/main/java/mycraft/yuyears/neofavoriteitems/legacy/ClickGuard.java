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
        Minecraft m=Minecraft.getMinecraft();
        return active!=null&&m!=null&&m.player==inv.player&&active.favorites.locked(i)&&!Nfi.bypassHeld()?Policy.client:null;
    }
    // Mouse Tweaks chooses the endpoint before emitting a series of vanilla
    // clicks. Removing just one candidate avoids leaving a partial cursor edit.
    public static java.util.List<Slot> wheelCandidates(java.util.List<Slot> slots,Slot hovered,boolean intoCandidate){
        Minecraft m=Minecraft.getMinecraft();
        if(hovered==null || slots==null || !ready(m) || Nfi.bypassHeld() || !active.favorites.any())return slots;
        ItemStack source=hovered.getStack();
        int anchor=localIndex(hovered);
        if(active.favorites.locked(anchor) && (PlayerSlots.socket(anchor) || Policy.client.block(Nfi.rules(),anchor,hovered,ClickType.QUICK_MOVE,0,source,Nfi.online())))
            return java.util.Collections.emptyList();
        java.util.List<Slot> out=null;
        for(int j=0;j<slots.size();j++){
            Slot s=slots.get(j);int i=localIndex(s);
            boolean deny=active.favorites.locked(i) && (PlayerSlots.socket(i) ||
                Policy.client.block(Nfi.rules(),i,s,ClickType.QUICK_MOVE,0,source,Nfi.online()) ||
                intoCandidate && !Policy.client.accepts(i,s.getStack(),source,Nfi.rules()));
            if(!deny && !intoCandidate && active.favorites.locked(anchor) && s!=null)
                deny=!Policy.client.accepts(anchor,source,s.getStack(),Nfi.rules());
            if(deny && out==null)out=new java.util.ArrayList<Slot>(slots.subList(0,j));
            else if(!deny && out!=null)out.add(s);
        }
        return out==null?slots:out;
    }
    public static boolean capturingMouse() {
        return active != null && active.capturingMouse();
    }
    private static boolean warned;
    private static boolean ready(Minecraft m){
        return active!=null && m.isCallingFromMinecraftThread() && m.player!=null &&
            !Nfi.bypassHeld();
    }
    public static boolean creative(ItemStack stack,int id){
        Minecraft m=Minecraft.getMinecraft();
        if(active==null || m.player==null || !m.isCallingFromMinecraftThread())return false;
        if(id>=0 && (id==creativeSource || id==creativePartner))return true;
        active.sync();
        if(!ready(m))return false;
        Container c=m.player.inventoryContainer;
        if(id<0 || id>=c.inventorySlots.size())return false;
        int target=Nfi.index(c.inventorySlots.get(id));
          return active.favorites.locked(target) && (Nfi.rules().lockBehavior.preventClick ||
              target>=0 && target<9 && EndpointPolicy.denied(m.player,target,Policy.Action.SWAP));
    }
    public static boolean window(int window,int id,int button,ClickType type,EntityPlayer p){
        Minecraft m=Minecraft.getMinecraft();
        if(active!=null && m.isCallingFromMinecraftThread())active.sync();
        if(p!=m.player || !ready(m))return false;
        Container c=p.openContainer;
        if(c==null || c.windowId!=window)return false;
        GuiContainer g=m.currentScreen instanceof GuiContainer?(GuiContainer)m.currentScreen:null;
        return veto(g!=null && g.inventorySlots==c?g:null,c,null,id,button,type);
    }
    public static boolean gui(GuiContainer g,Slot slot,int id,int button,ClickType type){
        Minecraft m=Minecraft.getMinecraft();
        if(g!=m.currentScreen || !ready(m))return false;
        // Creative trash sends one sendSlotPacket per slot. Filter those individually.
        if(g instanceof net.minecraft.client.gui.inventory.GuiContainerCreative && slot!=null &&
           type==ClickType.QUICK_MOVE && Nfi.index(slot)<0)return false;
        // A catalog template has no real source inventory slot. Handle its
        // protected hotbar endpoint before ambiguous creative replacement packets.
        if(g instanceof net.minecraft.client.gui.inventory.GuiContainerCreative && slot!=null &&
            ((net.minecraft.client.gui.inventory.GuiContainerCreative)g).getSelectedTabIndex()!=net.minecraft.creativetab.CreativeTabs.INVENTORY.getIndex() &&
            type==ClickType.SWAP && button>=0 && button<9 && Nfi.index(slot)<0 &&
            id>=0 && id<45 && id<g.inventorySlots.inventorySlots.size() &&
            g.inventorySlots.getSlot(id)==slot && active.favorites.locked(button)){
            if(EndpointPolicy.denied(m.player,button,Policy.Action.SWAP)){active.deny(null);return true;}
            if(!m.player.capabilities.isCreativeMode||!m.player.inventory.getItemStack().isEmpty()||
                !slot.getHasStack()||!slot.canTakeStack(m.player))return true;
            ItemStack template=slot.getStack().copy();
            template.setCount(Math.min(64,template.getMaxStackSize()));
            active.sync();
            if(Batch.paired()){
                // Unknown/older paired peer: no prediction or metadata-free bypass.
                if(!CreativePick.Client.send(m,button,template,active.syncedRevision()))active.deny(null);
            }else{
                // Unmodified remote server: only this exact native creative packet,
                // with its actual target, is released from the local raw guard.
                m.player.inventory.setInventorySlotContents(button,template);
                m.player.connection.sendPacket(new net.minecraft.network.play.client.CPacketCreativeInventoryAction(36+button,template));
            }
            return true;
        }
        if(veto(g,g.inventorySlots,slot,id,button,type))return true;
        if(g instanceof net.minecraft.client.gui.inventory.GuiContainerCreative)
            return creativeAction(m,slot,button,type);
        return false;
    }

    private static int creativeSource=-1,creativePartner=-1;

    // A creative inventory edit sends separate replacement stacks with no click type.
    // Send one normal inventory operation for a real player slot instead. The server
    // can then check both locks, consume the actual item and track a followed mark.
    private static boolean creativeAction(Minecraft mc,Slot slot,int button,ClickType type){
        boolean swap=type==ClickType.SWAP && button>=0 && button<9;
        if(!swap && !(type==ClickType.THROW && (button==0 || button==1)))return false;
        int index=Nfi.index(slot);
        if(index<0 || index>=41)return false;
        if(!active.favorites.locked(index) && !(swap && active.favorites.locked(button)))return false;
        EntityPlayer player=mc.player;
        Container menu=player.inventoryContainer;
        if(menu.windowId!=0 || !player.capabilities.isCreativeMode)return false;
        int source=index<9?36+index:index<36?index:index==40?45:44-index;
        if(source>=menu.inventorySlots.size() || Nfi.index(menu.getSlot(source))!=index)return true;
        if(!player.inventory.getItemStack().isEmpty() || swap && index==button)return true;
        active.sync();
        short tx=menu.getNextTransactionID(player.inventory);
        ItemStack result=ItemStack.EMPTY;
        if(!Batch.paired()){
            // A vanilla remote server expects the usual client prediction. Consume
            // only the redundant CreativeCrafting echoes for this specific action.
            creativeSource=source;
            creativePartner=swap?36+button:-1;
            try{
                result=InventoryOperation.click(menu,source,button,type,player);
                menu.detectAndSendChanges();
            }finally{creativeSource=creativePartner=-1;}
        }
        mc.player.connection.sendPacket(new net.minecraft.network.play.client.CPacketClickWindow(
            menu.windowId,source,button,type,result,tx));
        return true;
    }
    private static boolean veto(GuiContainer g,Container c,Slot s,int id,int button,ClickType type){
        try{
            if(g!=null)active.ender.prepare(g,active.favorites);
            if(s==null && id>=0 && id<c.inventorySlots.size())s=c.inventorySlots.get(id);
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
        if(active==null||s==null||!active.sorting.available()
            || (!Batch.paired() && (g.inventorySlots.getClass() != ContainerChest.class ||
                !BogoClient.smart(active.favorites) || active.favorites.locked(localIndex(s))))
            ||g instanceof net.minecraft.client.gui.inventory.GuiContainerCreative||Batch.enabled(g))return false;
        try{
            Class<?> api=Class.forName("com.cleanroommc.bogosorter.BogoSortAPI");
            return Boolean.TRUE.equals(api.getMethod("isValidSortable",Container.class).invoke(null,g.inventorySlots));
        }catch(ReflectiveOperationException|RuntimeException|LinkageError ex){return false;}
    }
    public static boolean bogoPacket(Object packet){
        if(active==null||packet==null||Batch.paired()||Nfi.bypassHeld())return false;
        String type=packet.getClass().getSimpleName();
        if(!type.equals("CSort")&&!type.equals("CShortcut")&&!type.equals("CHotbarSwap"))return false;
        Favorites f=active.favorites;
        if(!f.any())return false;
        // Sorting the external side of a vanilla chest cannot touch the player inventory.
        if(type.equals("CSort")&&Minecraft.getMinecraft().player!=null){
            Container c=Minecraft.getMinecraft().player.openContainer;
            if(c.getClass()==ContainerChest.class)try{
                java.lang.reflect.Field h=packet.getClass().getDeclaredField("hover");h.setAccessible(true);
                int i=h.getInt(packet);
                if(i>=0&&i<c.inventorySlots.size()&&c.getSlot(i).inventory==((ContainerChest)c).getLowerChestInventory())return false;
            }catch(ReflectiveOperationException ignored){}
        }
        Audit.log("单端无法拆分 BogoSorter "+type,false);return true;
    }
    static boolean collect(int i,Slot s,ItemStack in){
        return active==null||Nfi.bypassHeld()||!active.favorites.locked(i)||
            !Policy.client.block(Nfi.rules(),i,s,ClickType.PICKUP_ALL,0,in,Nfi.online());
    }
    static boolean region(Nfi n,Container c,Slot s){
        if(s==null || !n.favorites.any())return false;
        boolean aePlayer=Batch.playerSlot(c,s);
        for(Slot candidate:c.inventorySlots){
            if(aePlayer && !Batch.inGroup(s,candidate))continue;
            if(n.favorites.locked(n.ender.resolve(candidate)))return true;
        }
        return false;
    }
    // A generic space gesture is not evidence that every slot will move.
    // Native AE and sorter handlers run first. For ordinary menus leave
    // the gesture to its owner; each generated click still checks its source.
    static boolean blockRegion(Nfi n,Container c,Slot s){
        if (s==null || !n.favorites.any()) return false;
        if (SlotGuard.installed() && (Batch.paired() || !Policy.client.strict())
                && !Batch.playerSlot(c,s) && !Batch.supergiant(c) && !Batch.hasServerHook(c)
                && n.favorites.bagBits==0 && !n.favorites.extra.any() && (n.favorites.bits >>> 41)==0) return false;
        return region(n,c,s);
    }
    static boolean blocks(Nfi n,Container c,Slot s,int button,ClickType type,boolean space){
        Favorites f=n.favorites;
        if(!f.any())return false;
        int src=n.ender.resolve(s);
        Minecraft mc=Minecraft.getMinecraft();
        
        if(space&&(type==ClickType.PICKUP||type==ClickType.QUICK_MOVE)&&(button==0||button==1)&&src<0&&Batch.inbound(c)
            &&mc.currentScreen instanceof GuiContainer&&Batch.enabled((GuiContainer)mc.currentScreen))return false;
        if(space&&Batch.playerSlot(c,s)&&type==ClickType.PICKUP&&(button==0||button==1&&Batch.supergiant(c))&&Batch.nativeRegion(c)
            &&mc.currentScreen instanceof GuiContainer&&Batch.enabled((GuiContainer)mc.currentScreen))return false;
        if (space && !Batch.sending && type == ClickType.PICKUP && blockRegion(n,c,s)) return true;
        return ContainerGuard.blocks(mc.player, c, s, button, type, Policy.client,
            Nfi.rules(), Nfi.online(), Batch.paired(), f.bagBits!=0 || f.extra.any() || (f.bits >>> 41)!=0,
            n.ender::resolve, f::locked);
    }
}
