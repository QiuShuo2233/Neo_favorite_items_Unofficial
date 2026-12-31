package mycraft.yuyears.neofavoriteitems.legacy;

import io.netty.buffer.ByteBuf;
import net.minecraftforge.fml.common.network.ByteBufUtils;
import net.minecraftforge.fml.common.network.simpleimpl.*;
import net.minecraft.entity.player.*;
import net.minecraft.inventory.*;
import net.minecraft.item.ItemStack;
import net.minecraft.network.NetHandlerPlayServer;
import net.minecraft.network.play.client.CPacketCreativeInventoryAction;
import net.minecraft.network.play.server.SPacketSetSlot;
import java.util.*;
import java.util.concurrent.TimeUnit;

/** A catalog item is a creative template, never the source of a normal pair swap.
 * A grant is connection-specific, expiring, and consumes one sequence number.
 * Only its exact validated native packet may bypass the ambiguous raw-write guard. */
public final class CreativePick implements IMessage {
    private static final long LEASE=TimeUnit.MINUTES.toNanos(10);
    private static final java.security.SecureRandom RANDOM=new java.security.SecureRandom();
    private static final Map<NetHandlerPlayServer,Grant> GRANTS=Collections.synchronizedMap(new WeakHashMap<>());
    private static final class Grant {
        final long nonce,issued=System.nanoTime();
        long used;
        Grant(long n){nonce=n;}
    }
    private static final ThreadLocal<CPacketCreativeInventoryAction> APPROVED=new ThreadLocal<>();
    private int index;
    private long nonce,sequence,revision;
    private ItemStack previous,stack;
    public CreativePick(){}
    CreativePick(int i,long n,long q,long r,ItemStack old,ItemStack s){
        index=i;nonce=n;sequence=q;revision=r;previous=old.copy();stack=s.copy();
    }
    static long issue(NetHandlerPlayServer h){
        long n;do{n=RANDOM.nextLong();}while(n==0);
        GRANTS.put(h,new Grant(n));return n;
    }
    static boolean approved(Object packet){return APPROVED.get()==packet;}
    public void toBytes(ByteBuf b){
        b.writeByte(index).writeLong(nonce).writeLong(sequence).writeLong(revision);
        ByteBufUtils.writeItemStack(b,previous);ByteBufUtils.writeItemStack(b,stack);
    }
    public void fromBytes(ByteBuf b){
        if(b.readableBytes()>131100)throw new IllegalArgumentException("creative request size");
        index=b.readUnsignedByte();nonce=b.readLong();sequence=b.readLong();revision=b.readLong();
        previous=ByteBufUtils.readItemStack(b);stack=ByteBufUtils.readItemStack(b);
        if(b.isReadable())throw new IllegalArgumentException("creative request trailing");
    }
    public static final class Receive implements IMessageHandler<CreativePick,IMessage>{
        public IMessage onMessage(CreativePick request,MessageContext ctx){
            NetHandlerPlayServer h=ctx.getServerHandler();
            h.player.getServer().addScheduledTask(()->request.apply(h));
            return null;
        }
    }
    private static void sync(EntityPlayerMP p,int key){
        if(p.connection!=null && key>=0&&key<9){
            ItemStack actual=p.inventory.getStackInSlot(key);
            p.connection.sendPacket(new SPacketSetSlot(0,36+key,actual));
            p.connection.sendPacket(new SPacketSetSlot(-2,key,actual));
        }
    }
    private void apply(NetHandlerPlayServer h){
        EntityPlayerMP p=h.player;
        if(p==null||p.connection!=h||!h.getNetworkManager().isChannelOpen()||!p.getServer().isCallingFromMinecraftThread())return;
        Grant g=GRANTS.get(h);
        if(g==null||g.nonce!=nonce||sequence!=g.used+1||sequence<=0||System.nanoTime()-g.issued>=LEASE){sync(p,index);return;}
        // Consume the sequence even on a denied proposal. No delayed retry may mutate.
        g.used=sequence;
        ServerLocks state=ServerLocks.state(h);
        if(index<0||index>=9||state==null||state.revision!=revision||!p.capabilities.isCreativeMode||
            p.openContainer!=p.inventoryContainer||p.inventoryContainer.windowId!=0||
            p.inventoryContainer.inventorySlots.size()<=36+index||
            PlayerSlots.resolve(p.inventoryContainer.getSlot(36+index),p.inventory)!=index||
            !p.inventory.getItemStack().isEmpty()||previous==null||stack==null||stack.isEmpty()||
            stack.getCount()<=0||stack.getCount()!=Math.min(64,stack.getMaxStackSize())||
            !ItemStack.areItemStacksEqual(previous,p.inventory.getStackInSlot(index))||
            EndpointPolicy.denied(p,index,Policy.Action.SWAP)){
            sync(p,index);return;
        }
        // The two-argument constructor is client-only on the standalone Forge
        // distribution. Recreate only this validated native packet via the
        // server's real wire decoder, which is also available on integrated.
        CPacketCreativeInventoryAction packet=new CPacketCreativeInventoryAction();
        net.minecraft.network.PacketBuffer wire=new net.minecraft.network.PacketBuffer(io.netty.buffer.Unpooled.buffer());
        try{
            wire.writeShort(36+index);wire.writeItemStack(stack);packet.readPacketData(wire);
        }catch(java.io.IOException|RuntimeException invalid){sync(p,index);return;}
        finally{wire.release();}
        APPROVED.set(packet);
        try{h.processCreativeInventoryAction(packet);}
        finally{APPROVED.remove();sync(p,index);}
    }
    /** Client-only state, reset whenever a connection changes. No player/world reference on the server. */
    static final class Client {
        private static Object connection;
        private static long token,sequence,received;
        private static boolean pending,oldPeer;
        static void clear(){connection=null;token=sequence=received=0;pending=oldPeer=false;}
        static void attach(Object c){if(connection!=c){clear();connection=c;pending=true;}}
        static void accept(Object c,Rules rules){
            if(connection!=c)return;
            if(rules.creativeToken!=0){token=rules.creativeToken;sequence=0;received=System.nanoTime();pending=false;oldPeer=false;}
            else if(pending){
                pending=false;oldPeer=true;
                // The R18 server decodes the opt-in query but cannot advertise the
                // new packet. Restore its original AE destination negotiation.
                Rules legacy=new Rules();legacy.creativeQuery=false;Entry.network.sendToServer(legacy);
            }
        }
        static void renew(Object c){
            if(connection==c && token!=0 && !pending && !oldPeer &&
               System.nanoTime()-received>=LEASE-TimeUnit.SECONDS.toNanos(15)){
                pending=true;Entry.network.sendToServer(new Rules());
            }
        }
        static boolean send(net.minecraft.client.Minecraft mc,int i,ItemStack s,long revision){
            if(connection!=mc.getConnection()||pending||token==0||System.nanoTime()-received>=LEASE-TimeUnit.SECONDS.toNanos(5)){
                if(!pending&&!oldPeer){pending=true;Entry.network.sendToServer(new Rules());}
                return false;
            }
            Entry.network.sendToServer(new CreativePick(i,token,++sequence,revision,mc.player.inventory.getStackInSlot(i),s));
            return true;
        }
    }
}