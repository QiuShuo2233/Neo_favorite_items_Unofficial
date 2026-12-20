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
    UUID bagId;
    
    static void accept(NetHandlerPlayServer h,ServerLocks data){
        if(h.field_147369_b.field_71135_a!=h||!h.func_147362_b().func_150724_d())return;
        long requested=data.bits;
        ServerLocks prev=state(h);
        data.remote=!h.func_147362_b().func_150731_c();
        java.nio.file.Path file=Vault.server(h);
        if(prev==null){
            ServerLocks saved=Vault.read(file);
            if(saved!=null){
                data.policy=saved.policy;data.bits=saved.bits;data.flags=3;
                data.revision=System.currentTimeMillis();
                states.put(h,data);Entry.network.sendTo(data,h.field_147369_b);return;
            }
        }else if(data.revision!=prev.revision+1){
            Audit.log("同步版本冲突 · 重新下发",true);Entry.network.sendTo(prev,h.field_147369_b);return;
        }
        
        if(prev!=null){
            // Validate only changed entries; a player may always unlock their own slot.
            for(long changed=(data.bits&~prev.bits)&((1L<<41)-1);changed!=0;changed&=changed-1){
                int i=Long.numberOfTrailingZeros(changed);
                if((Rules.local().general.autoUnlockEmptySlots||!Rules.local().general.lockEmptySlots)
                    &&h.field_147369_b.field_71071_by.func_70301_a(i).func_190926_b())data.bits&=~(1L<<i);
            }
        }
        states.put(h,data);
        if(data.bits!=requested)Entry.network.sendTo(data,h.field_147369_b);
        if(prev==null||prev.bits!=data.bits||!prev.policy.same(data.policy))Vault.write(file,data.bits,data.policy);
    }
    public static final class Client implements IMessageHandler<ServerLocks,IMessage>{
        public IMessage onMessage(ServerLocks m,MessageContext ctx){Nfi.restore(m,ctx);return null;}
    }
    public ServerLocks(){}
    ServerLocks(long b,long h,int w,int slot,int options){bits=b;bag=h;window=w;page=slot;flags=options;}
    public void toBytes(ByteBuf b){b.writeLong(bits).writeLong(bag).writeInt(window).writeByte(page).writeByte(flags).writeLong(revision).writeBoolean(bagId!=null);
        if(bagId!=null)b.writeLong(bagId.getMostSignificantBits()).writeLong(bagId.getLeastSignificantBits());
        policy.write(b);}
    public void fromBytes(ByteBuf b){
        if(b.readableBytes()>4096)throw new IllegalArgumentException("size");
        bits=b.readLong()&Long.MAX_VALUE;bag=b.readLong()&((1L<<59)-1);
        window=b.readInt();page=b.readByte();flags=b.readUnsignedByte()&3;
        revision=b.readLong();if(b.readBoolean())bagId=new UUID(b.readLong(),b.readLong());
        policy.read(b);
        if(b.isReadable())throw new IllegalArgumentException("trailing");
    }
    public static final class Receive implements IMessageHandler<ServerLocks,IMessage>{
        public IMessage onMessage(ServerLocks data,MessageContext ctx){
            NetHandlerPlayServer h=ctx.getServerHandler();
            h.field_147369_b.func_184102_h().func_152344_a(()->{
                accept(h,data);
            });
            return null;
        }
    }
    static ServerLocks state(NetHandlerPlayServer h){return states.get(h);}
    boolean locked(int i){return (bits&PlayerSlots.bit(i))!=0;}
    boolean guard(){return flags!=0||!Rules.local().lockBehavior.allowBypassWithKey;}
    
    private static Slot get(Container c,int id){return id>=0 && id<c.field_75151_b.size()?c.field_75151_b.get(id):null;}
    long bagLocks(Container c){
        if(!policy.handy||bag==0 || window!=c.field_75152_c || page<0 || page>3 ||
            !c.getClass().getName().equals("fi.dy.masa.enderutilities.inventory.container.ContainerHandyBag"))return 0;
        try{
            Object inv=c.getClass().getField("inventoryItemModular").get(c);
            if(bagId==null||!bagId.equals(inv.getClass().getMethod("getContainerUUID").invoke(inv)))return 0;
            return (Integer)inv.getClass().getMethod("getSelectedModuleIndex").invoke(inv)==page?bag:bag&(15L<<55);
        }catch(ReflectiveOperationException|RuntimeException ex){return 0;}
    }
    static int index(EntityPlayer p,Container c,Slot s){
        if(s==null)return -1;
        int i=s.getSlotIndex();
        if(i<0)return -1;
        int resolved=PlayerSlots.resolve(s,p.field_71071_by);if(resolved>=0)return resolved;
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
        int src=index(p,c,s);
        if(type==ClickType.PICKUP_ALL&&Transfer.collectable(c))return false;
        if(protects(src,mask)&&src>=118)return true;
        if(protects(src,mask)&&policy.block(Rules.local(),src,s,type,button,p.field_71071_by.func_70445_o(),remote))return true;
        if(!guard())return false;
        if(type==ClickType.SWAP && button>=0 && button<9 && locked(button)&&policy.block(Rules.local(),button,null,type,button,null,remote))return true;
        if(type!=ClickType.PICKUP_ALL && type!=ClickType.QUICK_MOVE)return false;
        ItemStack stack=type==ClickType.PICKUP_ALL?p.field_71071_by.func_70445_o():
            s==null?ItemStack.field_190927_a:s.func_75211_c();
        for(Slot dst:c.field_75151_b){
            int target=index(p,c,dst);
            if(!protects(target,mask))continue;
            if(type==ClickType.QUICK_MOVE&&HandyView.mergeEnabled(c))continue;
            if(target>=118){if(HandyView.socketHit(dst,stack,type))return true;continue;}
            if(type==ClickType.PICKUP_ALL&&!policy.block(Rules.local(),target,dst,type,button,stack,remote))continue;
            if(type==ClickType.QUICK_MOVE&&Transfer.filtered(c,dst,policy))continue;
            if(type==ClickType.QUICK_MOVE&&policy.allow(target,Policy.Action.SHIFT)&&policy.accepts(target,dst.func_75211_c(),stack,Rules.local()))continue;
            if(Transfer.hits(c,src,target,dst,stack,type))return true;
        }
        return false;
    }
    private static boolean refresh(EntityPlayerMP p){
        p.func_71120_a(p.field_71070_bA);
        return true;
    }
    // Network handlers run once on Netty and are rescheduled on the game thread.
    public static boolean packet(NetHandlerPlayServer h,Object packet){
        ServerLocks f=state(h);
        if(f==null || !f.guard() || (f.bits|f.bag)==0)return false;
        EntityPlayerMP p=h.field_147369_b;
        if(!p.func_184102_h().func_152345_ab() || p.field_71135_a!=h)return false;
        if(packet instanceof CPacketPlaceRecipe){
            for(int i=0;i<36;i++)if(f.locked(i)&&!f.policy.allow(i,Policy.Action.CRAFT)&&!p.field_71071_by.func_70301_a(i).func_190926_b())return refresh(p);
        }else if(packet instanceof CPacketCreativeInventoryAction){
            int id=((CPacketCreativeInventoryAction)packet).func_149627_c();
            Slot s=get(p.field_71069_bz,id);
            if(Rules.local().lockBehavior.preventClick && f.guard() && f.locked(index(p,p.field_71069_bz,s))){
                h.func_147359_a(new SPacketSetSlot(0,id,s.func_75211_c()));
                return true;
            }
        }else if(packet instanceof CPacketClickWindow){
            CPacketClickWindow w=(CPacketClickWindow)packet;
            Container c=p.field_71070_bA;
            if(w.func_149548_c()==c.field_75152_c && f.blocked(p,c,get(c,w.func_149544_d()),w.func_149543_e(),w.func_186993_f())){
                Audit.log("拒绝 "+w.func_186993_f()+" #"+w.func_149544_d()+" "+c.getClass().getName(),false);h.func_147359_a(new SPacketConfirmTransaction(c.field_75152_c,w.func_149547_f(),false));
                return refresh(p);
            }
        }else if(packet instanceof CPacketPlayerDigging){
            CPacketPlayerDigging.Action a=((CPacketPlayerDigging)packet).func_180762_c();
            boolean held=f.locked(p.field_71071_by.field_70461_c);
            if((a==CPacketPlayerDigging.Action.DROP_ITEM || a==CPacketPlayerDigging.Action.DROP_ALL_ITEMS) && held && f.policy.denies(p.field_71071_by.field_70461_c,a==CPacketPlayerDigging.Action.DROP_ALL_ITEMS?Policy.Action.THROW:Policy.Action.DROP,Rules.local().lockBehavior.preventDrop,f.remote))return refresh(p);
            if(a==CPacketPlayerDigging.Action.SWAP_HELD_ITEMS && f.guard() && (held&&f.policy.denies(p.field_71071_by.field_70461_c,Policy.Action.OFF,Rules.local().lockBehavior.preventSwap,f.remote)||f.locked(40)&&f.policy.denies(40,Policy.Action.OFF,Rules.local().lockBehavior.preventSwap,f.remote)))return refresh(p);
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
        if(!valid||!(player instanceof EntityPlayerMP)||slot.field_75224_c!=player.field_71071_by)return valid;
        ServerLocks locks=state(((EntityPlayerMP)player).field_71135_a);
        return locks==null||!locks.guard()||!locks.locked(slot.getSlotIndex());
    }
    public static boolean ae(Container c,EntityPlayerMP p,Object action,int id){
        ServerLocks f=state(p.field_71135_a);
        if(f==null || !f.guard() || f.bits==0 || p.field_71070_bA!=c || !p.func_184102_h().func_152345_ab())return false;
        Slot s=get(c,id);
        if(s==null)return false;
        if(action instanceof Enum && ((Enum<?>)action).name().equals("MOVE_REGION")&&Transfer.aePlayer(s)){
            boolean protectedGroup=false;
            List<Slot> free=new ArrayList<>();
            for(Slot other:c.field_75151_b)if(other.getClass()==s.getClass()){
                int i=index(p,c,other);
                if(i<0||i>=36)return refresh(p);
                if(f.locked(i))protectedGroup=true;else free.add(other);
            }
            if(!protectedGroup)return false;
            // AE MOVE_REGION calls transferStackInSlot once for each slot of this exact class.
            for(Slot other:free){
                if(p.field_71070_bA!=c||state(p.field_71135_a)!=f||get(c,other.field_75222_d)!=other)break;
                if(other.func_75216_d())c.func_82846_b(p,other.field_75222_d);
            }
            return refresh(p);
        }
        return f.locked(index(p,c,s))&&refresh(p);
    }
    public static boolean handy(EntityPlayer player,int action,int arg){
        if(!(player instanceof EntityPlayerMP) || (action!=1 && action!=2))return false;
        EntityPlayerMP p=(EntityPlayerMP)player;
        ServerLocks f=state(p.field_71135_a);
        if(!Rules.local().lockBehavior.preventQuickMove||f==null||!f.policy.handy || !f.guard() || !p.func_184102_h().func_152345_ab())return false;
        // The filtered view needs a current bag binding. Reject a stale card page.
        if(f.bag!=0&&f.bagLocks(p.field_71070_bA)!=f.bag)return refresh(p);
        return false;
    }
}
