package mycraft.yuyears.neofavoriteitems.legacy;

import io.netty.buffer.ByteBuf;
import java.util.*;
import net.minecraft.network.*;
import net.minecraft.entity.player.*;
import net.minecraft.inventory.*;
import net.minecraft.item.ItemStack;
import net.minecraft.network.play.client.*;
import net.minecraft.network.play.server.*;
import net.minecraftforge.fml.common.network.simpleimpl.*;
import net.minecraftforge.items.SlotItemHandler;

// Session data is assigned to the sending connection only, never a client-provided player ID.
public final class ServerLocks implements IMessage {
    private static final Map<NetHandlerPlayServer,ServerLocks> states=Collections.synchronizedMap(new WeakHashMap<>());
    long bits,bag; Policy policy=new Policy(); boolean remote;
    int window,page,flags;
    long revision;
    AccessoryLocks extra=AccessoryLocks.EMPTY;
    boolean extended;
    UUID bagId;
    
    static void accept(NetHandlerPlayServer h,ServerLocks data){
        if(h.player.connection!=h||!h.getNetworkManager().isChannelOpen())return;
        long requested=data.bits;
        ServerLocks prev=state(h);
        data.remote=!h.getNetworkManager().isLocalChannel();
        java.nio.file.Path file=Vault.server(h);
        boolean restoreExtra=false;
        if(prev!=null && prev.extended && !data.extended){
            data.extended=true;data.extra=prev.extra;
        }
        if(data.extended && (prev==null||!prev.extended)){
            AccessoryLocks savedExtra=AccessoryLocks.read(file);
            if(savedExtra!=null){data.extra=savedExtra;restoreExtra=true;}
        }
        if(prev==null){
            if(!Vault.persistent)Vault.clientOnly(h);
            ServerLocks saved=Vault.read(file);
            if(saved!=null){
                data.policy=saved.policy;data.bits=saved.bits;data.flags=3;
                data.revision=System.currentTimeMillis();
                states.put(h,data);
                if(data.extended&&!restoreExtra)data.extra.save(file);
                Entry.network.sendTo(data,h.player);return;
            }
        }else if(data.revision!=prev.revision+1){
            Audit.log("同步版本冲突 · 重新下发",true);Entry.network.sendTo(prev,h.player);return;
        }
        
        if(prev!=null){
            // Validate only changed entries; a player may always unlock their own slot.
            for(long changed=(data.bits&~prev.bits)&((1L<<41)-1);changed!=0;changed&=changed-1){
                int i=Long.numberOfTrailingZeros(changed);
                if((Rules.local().general.autoUnlockEmptySlots||!Rules.local().general.lockEmptySlots)
                    &&h.player.inventory.getStackInSlot(i).isEmpty())data.bits&=~(1L<<i);
            }
        }
        states.put(h,data);
        if(restoreExtra||data.bits!=requested)Entry.network.sendTo(data,h.player);
        if(data.extended&&!restoreExtra&&(prev==null||!prev.extended||!prev.extra.same(data.extra)))data.extra.save(file);
        if(prev==null||prev.bits!=data.bits||!prev.policy.same(data.policy))Vault.write(file,data.bits,data.policy);
    }
    public static final class Client implements IMessageHandler<ServerLocks,IMessage>{
        public IMessage onMessage(ServerLocks m,MessageContext ctx){Nfi.restore(m,ctx);return null;}
    }
    public ServerLocks(){}
    ServerLocks(long b,long h,int w,int slot,int options){bits=b;bag=h;window=w;page=slot;flags=options;}
    public void toBytes(ByteBuf b){b.writeLong(bits).writeLong(bag).writeInt(window).writeByte(page).writeByte(flags).writeLong(revision).writeBoolean(bagId!=null);
        if(bagId!=null)b.writeLong(bagId.getMostSignificantBits()).writeLong(bagId.getLeastSignificantBits());
        policy.write(b);if(extended)extra.encode(b);}
    public void fromBytes(ByteBuf b){
        if(b.readableBytes()>22000)throw new IllegalArgumentException("size");
        bits=b.readLong()&Long.MAX_VALUE;bag=b.readLong()&((1L<<59)-1);
        window=b.readInt();page=b.readByte();flags=b.readUnsignedByte()&3;
        revision=b.readLong();if(b.readBoolean())bagId=new UUID(b.readLong(),b.readLong());
        policy.read(b);
        if(b.isReadable()){extra=AccessoryLocks.decode(b);extended=true;}
        if(b.isReadable())throw new IllegalArgumentException("trailing");
    }
    public static final class Receive implements IMessageHandler<ServerLocks,IMessage>{
        public IMessage onMessage(ServerLocks data,MessageContext ctx){
            NetHandlerPlayServer h=ctx.getServerHandler();
            h.player.getServer().addScheduledTask(()->{
                accept(h,data);
            });
            return null;
        }
    }
    static ServerLocks state(NetHandlerPlayServer h){return states.get(h);}
    boolean locked(int i){return (bits&PlayerSlots.bit(i))!=0||extra.has(i);}
    boolean guard(){return flags!=0||!Rules.local().lockBehavior.allowBypassWithKey;}
    
    private static Slot get(Container c,int id){return id>=0 && id<c.inventorySlots.size()?c.inventorySlots.get(id):null;}
    long bagLocks(Container c){
        if(!policy.handy||bag==0 || window!=c.windowId || page<0 || page>3 ||
            !c.getClass().getName().equals("fi.dy.masa.enderutilities.inventory.container.ContainerHandyBag"))return 0;
        try{
            Object inv=c.getClass().getField("inventoryItemModular").get(c);
            if(bagId==null||!bagId.equals(inv.getClass().getMethod("getContainerUUID").invoke(inv)))return 0;
            if((Integer)inv.getClass().getMethod("getSelectedModuleIndex").invoke(inv)!=page)
                return bag&(15L<<55);
            ItemStack card=(ItemStack)inv.getClass().getMethod("getContainerItemStack").invoke(inv);
            return card.isEmpty()?bag&(15L<<55):bag;
        }catch(ReflectiveOperationException|RuntimeException ex){return 0;}
    }
    static int index(EntityPlayer p,Container c,Slot s){
        if(s==null)return -1;
        int i=s.getSlotIndex();
        if(i<0)return -1;
        int resolved=PlayerSlots.resolve(s,p.inventory);if(resolved>=0)return resolved;
        if(s instanceof SlotItemHandler && c.getClass().getName().startsWith("fi.dy.masa.enderutilities.")){
            try{
                Object h=((SlotItemHandler)s).getItemHandler();
                if(h==null || c.getClass().getField("player").get(c)!=p)return -1;
                if(c.getClass().getName().endsWith(".ContainerHandyBag")&&i<4){
                    Object inv=c.getClass().getField("inventoryItemModular").get(c);
                    if(h==inv.getClass().getMethod("getModuleInventory").invoke(inv))return 118+i;
                }
                if(h==c.getClass().getField("inventory").get(c) &&
                   c.getClass().getName().endsWith(".ContainerHandyBag") && i<55)return 41+i;
                for(Class<?> k=c.getClass();k!=null;k=k.getSuperclass())if(k.getName().endsWith(".ContainerEnderUtilities")){
                    java.lang.reflect.Field f=k.getDeclaredField("playerInv");f.setAccessible(true);
                    if(f.get(c)==h && i<41)return i;
                }
            }catch(ReflectiveOperationException|RuntimeException ignored){}
        }
        return -1;
    }
    boolean protects(int i,long mask){return locked(i) || (i>=118&&i<122&&(mask&(1L<<(i-118+55)))!=0) || (i>=41 && i<96 && (mask&(1L<<(i-41)))!=0);}
    private boolean blocked(EntityPlayerMP p,Container c,Slot s,int button,ClickType type){
        if(!guard())return false;
        long mask=bagLocks(c);
        return ContainerGuard.blocks(p, c, s, button, type, policy, Rules.local(), remote,
            true, mask!=0 || extra.any() || (bits >>> 41)!=0, slot -> index(p, c, slot), index -> protects(index, mask));
    }
    // Window zero updates can be ignored on creative tabs. -2 addresses the
    // actual player inventory, even after the user has already closed the GUI.
    static void syncCreative(EntityPlayerMP p,int source,int button,ClickType type){
        if(source<0 || source>=41 || p.connection==null)return;
        p.connection.sendPacket(new SPacketSetSlot(-2,source,p.inventory.getStackInSlot(source)));
        if(type==ClickType.SWAP && button>=0 && button<9 && source!=button)
            p.connection.sendPacket(new SPacketSetSlot(-2,button,p.inventory.getStackInSlot(button)));
    }
    private static boolean refresh(EntityPlayerMP p){
        p.sendContainerToPlayer(p.openContainer);
        return true;
    }
    // Network handlers run once on Netty and are rescheduled on the game thread.
    public static boolean packet(NetHandlerPlayServer h,Object packet){
        ServerLocks f=state(h);
        if(f==null || !f.guard() || (f.bits|f.bag)==0&&!f.extra.any())return false;
        EntityPlayerMP p=h.player;
        if(!p.getServer().isCallingFromMinecraftThread() || p.connection!=h)return false;
        if(packet instanceof CPacketCreativeInventoryAction){
            if(CreativePick.approved(packet))return false;
            int id=((CPacketCreativeInventoryAction)packet).getSlotId();
            Slot s=get(p.inventoryContainer,id);
            int target=index(p,p.inventoryContainer,s);
            // A metadata-free hotbar replacement cannot establish SWAP intent.
            if(f.locked(target) && (Rules.local().lockBehavior.preventClick ||
                target>=0 && target<9 && EndpointPolicy.denied(p,target,f.policy,Policy.Action.SWAP))){
                h.sendPacket(new SPacketSetSlot(0,id,s.getStack()));
                int real=index(p,p.inventoryContainer,s);
                if(real>=0&&real<41)h.sendPacket(new SPacketSetSlot(-2,real,p.inventory.getStackInSlot(real)));
                return true;
            }
        }else if(packet instanceof CPacketClickWindow){
            CPacketClickWindow w=(CPacketClickWindow)packet;
            Container c=p.openContainer;
            if(w.getWindowId()==c.windowId && f.blocked(p,c,get(c,w.getSlotId()),w.getUsedButton(),w.getClickType())){
                Audit.log("拒绝 "+w.getClickType()+" #"+w.getSlotId()+" "+c.getClass().getName(),false);h.sendPacket(new SPacketConfirmTransaction(c.windowId,w.getActionNumber(),false));
                if(p.capabilities.isCreativeMode && c==p.inventoryContainer &&
                    (w.getClickType()==ClickType.SWAP || w.getClickType()==ClickType.THROW))
                    syncCreative(p,index(p,c,get(c,w.getSlotId())),w.getUsedButton(),w.getClickType());
                return refresh(p);
            }
        }else if(packet instanceof CPacketPlayerDigging){
            CPacketPlayerDigging.Action a=((CPacketPlayerDigging)packet).getAction();
            boolean held=f.locked(p.inventory.currentItem);
            if((a==CPacketPlayerDigging.Action.DROP_ITEM || a==CPacketPlayerDigging.Action.DROP_ALL_ITEMS) && held && f.policy.denies(p.inventory.currentItem,a==CPacketPlayerDigging.Action.DROP_ALL_ITEMS?Policy.Action.THROW:Policy.Action.DROP,Rules.local().lockBehavior.preventDrop,f.remote))return refresh(p);
            if(a==CPacketPlayerDigging.Action.SWAP_HELD_ITEMS && f.guard() && (held&&f.policy.denies(p.inventory.currentItem,Policy.Action.OFF,Rules.local().lockBehavior.preventSwap,f.remote)||f.locked(40)&&f.policy.denies(40,Policy.Action.OFF,Rules.local().lockBehavior.preventSwap,f.remote)))return refresh(p);
        }
        return false;
    }
    public static boolean bogoHotbarSwap(NetHandlerPlayServer handler,int hotbar,int other){
        ServerLocks f=state(handler);
        if(f==null||!f.guard())return false;
        boolean prevent=Rules.local().lockBehavior.preventSwap;
        return f.locked(hotbar)&&f.policy.denies(hotbar,Policy.Action.SWAP,prevent,f.remote)||
            f.locked(other)&&f.policy.denies(other,Policy.Action.SWAP,prevent,f.remote);
    }
    public static boolean aeSource(Slot slot,EntityPlayer player,boolean valid){
        if(!valid||!(player instanceof EntityPlayerMP)||slot.inventory!=player.inventory)return valid;
        ServerLocks locks=state(((EntityPlayerMP)player).connection);
        return locks==null||!locks.guard()||!locks.locked(slot.getSlotIndex());
    }
    public static boolean ae(Container c,EntityPlayerMP p,Object action,int id){
        ServerLocks f=state(p.connection);
        if(f==null || !f.guard() || f.bits==0 || p.openContainer!=c || !p.getServer().isCallingFromMinecraftThread())return false;
        Slot s=get(c,id);
        if(s==null)return false;
        if(action instanceof Enum && ((Enum<?>)action).name().equals("MOVE_REGION")&&Transfer.aePlayer(s)){
            boolean protectedGroup=false;
            List<Slot> free=new ArrayList<>();
            for(Slot other:c.inventorySlots)if(other.getClass()==s.getClass()){
                int i=index(p,c,other);
                if(i<0||i>=36)return refresh(p);
                if(f.locked(i))protectedGroup=true;else free.add(other);
            }
            if(!protectedGroup)return false;
            // AE MOVE_REGION calls transferStackInSlot once for each slot of this exact class.
            for(Slot other:free){
                if(p.openContainer!=c||state(p.connection)!=f||get(c,other.slotNumber)!=other)break;
                if(other.getHasStack())c.transferStackInSlot(p,other.slotNumber);
            }
            return refresh(p);
        }
        return f.locked(index(p,c,s))&&refresh(p);
    }
    public static boolean handy(EntityPlayer player,int action,int arg){
        if(!(player instanceof EntityPlayerMP) || (action!=1 && action!=2))return false;
        EntityPlayerMP p=(EntityPlayerMP)player;
        ServerLocks f=state(p.connection);
        if(!Rules.local().lockBehavior.preventQuickMove||f==null||!f.policy.handy || !f.guard() || !p.getServer().isCallingFromMinecraftThread())return false;
        // The filtered view needs a current bag binding. Reject a stale card page.
        if(f.bag!=0&&f.bagLocks(p.openContainer)!=f.bag)return refresh(p);
        return false;
    }
}
