package mycraft.yuyears.neofavoriteitems.legacy;

import mycraft.yuyears.neofavoriteitems.*;
import net.minecraft.inventory.*;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraftforge.fml.common.network.simpleimpl.*;
import io.netty.buffer.ByteBuf;

public class Rules implements IMessage {
    ServerRulesSnapshot snapshot;
    boolean edit;
    boolean supergiant,destinations,accessories,creativeQuery=true; long creativeToken;
    // The query's unused persistence byte is ignored by earlier servers.
    // Old clients only receive the original source-only capability (1).
    // A query has no snapshot, so old servers ignore its edit byte.
    // Only opt-in queries receive an extra capability byte in the reply.
    private static final int QUERY=2;
    int death=Vault.death;
    boolean persist=Vault.persistent;
    public Rules(){}
    Rules(ServerRulesSnapshot s,boolean e){snapshot=s;edit=e;}
    public void toBytes(ByteBuf b){
        b.writeByte(snapshot==null?QUERY:(edit?1:0)).writeByte(snapshot==null?(creativeQuery?6:2):(persist?1:0)).writeByte(death);
        if(snapshot!=null){
            snapshot.write(b);
            if(supergiant||creativeToken!=0)b.writeByte((supergiant?(destinations?3:1):0)|(creativeToken!=0?4:0)|(accessories?8:0));
            if(creativeToken!=0)b.writeLong(creativeToken);
        }
    }
    public void fromBytes(ByteBuf b){
        int size=b.readableBytes();
        if(size!=3&&size!=16&&size!=17&&size!=25)throw new IllegalArgumentException();
        int header=b.readUnsignedByte();
        edit=header==1;
        int option=b.readUnsignedByte();persist=option!=0;
        death=b.readUnsignedByte();
        if(death>2)throw new IllegalArgumentException();
        if(size>3)snapshot=ServerRulesSnapshot.read(b);
        int caps=size>=17?b.readUnsignedByte():0;
        supergiant=size==3?header==QUERY:(caps&1)!=0;
        destinations=size==3?supergiant&&(option==2||option==6):(caps&3)==3;
        accessories=size==25&&(caps&8)!=0;
        creativeQuery=size==3&&header==QUERY&&option==6;
        if(size==25){if((caps&4)==0)throw new IllegalArgumentException("creative capability");creativeToken=b.readLong();}
        else if((caps&4)!=0)throw new IllegalArgumentException("creative capability length");
    }
    static NeoFavoriteItemsConfig local(){return ConfigManager.getInstance().getConfig();}
    static boolean enforced(NeoFavoriteItemsConfig.LockBehavior r,Policy.Action a){
        switch(a){
            case SWAP:case OFF:return r.preventSwap;
            case DROP:case THROW:return r.preventDrop;
            case DOUBLE:case LEFT:case RIGHT:return r.preventClick;
            case SHIFT:return r.preventQuickMove||r.preventShiftClick;
            case DRAG:return r.preventDrag;
            default:return false;
        }
    }
    static void reply(EntityPlayerMP p,Rules query){
        Rules response=new Rules(ServerRulesSnapshot.from(local()),p.canUseCommand(2,"gamemode"));
        response.supergiant=query!=null&&query.supergiant&&supergiantInstalled();
        response.destinations=response.supergiant&&query.destinations;
        if(query!=null&&query.creativeQuery){response.creativeToken=CreativePick.issue(p.connection);response.accessories=true;}
        Entry.network.sendTo(response,p);
    }
    private static boolean supergiantInstalled(){
        if(!net.minecraftforge.fml.common.Loader.isModLoaded("ae2"))return false;
        try{
            Class.forName("ae2.container.AEBaseContainer",false,Rules.class.getClassLoader()).getDeclaredField("nfi152$destinations");
            return true;
        }catch(ReflectiveOperationException|LinkageError ex){return false;}
    }
    public static class Receive implements IMessageHandler<Rules,IMessage>{
        public IMessage onMessage(Rules m,MessageContext ctx){
            EntityPlayerMP p=ctx.getServerHandler().player;
            p.getServer().addScheduledTask(()->{
                if(p.connection!=ctx.getServerHandler()||!p.connection.getNetworkManager().isChannelOpen())return;
                if(m.snapshot!=null && p.canUseCommand(2,"gamemode")){
                    Vault.storage(m.persist,p.getServer());Vault.death=m.death;Vault.saveSettings();m.snapshot.applyTo(local());
                    ConfigManager.getInstance().saveServerConfig();
                    for(EntityPlayerMP other:p.getServer().getPlayerList().getPlayers())
                        if(ServerLocks.state(other.connection)!=null)reply(other,null);
                }else reply(p,m.snapshot==null?m:null);
            });
            return null;
        }
    }
    public static class Client implements IMessageHandler<Rules,IMessage>{
        public IMessage onMessage(Rules m,MessageContext ctx){
            Nfi.receive(m,ctx);
            return null;
        }
    }
}
