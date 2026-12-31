package mycraft.yuyears.neofavoriteitems.legacy;

import io.netty.buffer.*;
import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.zip.CRC32;
import java.io.*;
import net.minecraft.network.NetHandlerPlayServer;
import net.minecraftforge.common.DimensionManager;

/** Only identifiers, policy and fingerprints are saved. No ItemStack data can be restored here. */
public final class Vault {
    static Path root;
    public static volatile boolean persistent=true;
    public static volatile int death;
    static final Set<Path> damaged=Collections.synchronizedSet(new HashSet<Path>());
    static void init(File config){
        root=config.toPath().resolve("NFI");
        Path p=root.resolve("server/protection.properties");
        if(!Files.exists(p)){saveSettings();return;}
        try(InputStream in=Files.newInputStream(p)){
            Properties v=new Properties();v.load(in);
            persistent=Boolean.parseBoolean(v.getProperty("persistent","true"));
            death=Math.max(0,Math.min(2,Integer.parseInt(v.getProperty("death","0"))));
        }catch(Exception e){warn("Invalid server settings",e);}
    }
    public static void saveSettings(){
        atomic(root.resolve("server/protection.properties"),("persistent="+persistent+"\ndeath="+death+"\n").getBytes(StandardCharsets.UTF_8));
    }
    static void warn(String message,Exception e){Audit.log(message,true,e);}
    static void atomic(Path file,byte[] data){
        if(file==null||damaged.contains(file))return;
        try{
            Path dir=file.getParent();Files.createDirectories(dir);
            Path tmp=Files.createTempFile(dir,"nfi-",".tmp");
            try{
                Files.write(tmp,data);
                if(Files.isRegularFile(file))Files.copy(file,bak(file),StandardCopyOption.REPLACE_EXISTING);
                try{Files.move(tmp,file,StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING);}
                catch(AtomicMoveNotSupportedException e){Files.move(tmp,file,StandardCopyOption.REPLACE_EXISTING);}
            }finally{Files.deleteIfExists(tmp);}
        }catch(IOException e){warn("Failed saving "+file,e);}
    }
    static Path bak(Path p){return p.resolveSibling(p.getFileName()+".bak");}
    static void loadDefaults(){
        ServerLocks d=read(root.resolve("client/defaults.bin"));
        Policy.client.from(d==null?new Policy():d.policy);
    }
    static Path local(Path file){return file.resolveSibling(file.getFileName()+".v15");}
    // Retire only participants' previous server snapshots. Offline players who
    // never used client-only storage keep their original server records.
    static void clientOnly(NetHandlerPlayServer h){
        Path p=record(h);
        if(p==null)return;
        try{
            for(Path source:new Path[]{bak(p),p,bak(AccessoryLocks.path(p)),AccessoryLocks.path(p)}){
                if(Files.isRegularFile(source))
                    Files.move(source,source.resolveSibling(source.getFileName()+".previous-"+UUID.randomUUID()));
            }
        }catch(IOException e){warn("Failed archiving previous NFI record",e);}
    }
    static void storage(boolean enabled,net.minecraft.server.MinecraftServer server){
        if(persistent==enabled)return;
        persistent=enabled;
        if(server==null)return;
        server.addScheduledTask(()->{
            for(net.minecraft.entity.player.EntityPlayerMP player:server.getPlayerList().getPlayers()){
                NetHandlerPlayServer h=player.connection;
                ServerLocks live=ServerLocks.state(h);
                if(live==null)continue;
                if(enabled){write(record(h),live.bits,live.policy);if(live.extended)live.extra.save(record(h));}
                else clientOnly(h);
            }
        });
    }
    static Path server(NetHandlerPlayServer h){return persistent?record(h):null;}
    private static Path record(NetHandlerPlayServer h){
        File dir=DimensionManager.getCurrentSaveRootDirectory();
        return dir==null?null:dir.toPath().resolve("data/nfi/"+h.player.getUniqueID()+".bin");
    }
    static void write(Path file,long bits,Policy policy){
        if(file==null)return;
        ByteBuf b=Unpooled.buffer();
        try{
            b.writeInt(0x4e464915).writeLong(bits);policy.write(b);
            CRC32 sum=new CRC32();sum.update(b.array(),0,b.writerIndex());b.writeInt((int)sum.getValue());
            atomic(file,Arrays.copyOf(b.array(),b.writerIndex()));
        }finally{b.release();}
    }
    static ServerLocks read(Path file){
        if(file==null)return null;
        for(Path p:new Path[]{file,bak(file)}){
            if(!Files.isRegularFile(p))continue;
            try{
                if(Files.size(p)<16||Files.size(p)>8192)throw new IOException("record size");
                byte[] data=Files.readAllBytes(p);
                ByteBuf b=Unpooled.wrappedBuffer(data);
                CRC32 sum=new CRC32();sum.update(data,0,data.length-4);
                if((int)sum.getValue()!=b.getInt(data.length-4)||b.readInt()!=0x4e464915)throw new IOException("checksum");
                ServerLocks state=new ServerLocks();state.bits=b.readLong()&Long.MAX_VALUE;
                state.policy.read(b);if(b.readableBytes()!=4)throw new IOException("format");
                if(!p.equals(file)){
                    Audit.log("已从备份恢复锁定记录",true);
                    if(Files.exists(file))Files.move(file,file.resolveSibling(file.getFileName()+".invalid-"+System.nanoTime()));
                    Files.copy(p,file);
                }
                damaged.remove(file);
                return state;
            }catch(Exception e){warn("Unreadable NFI record "+p,e);}
        }
        if(Files.exists(file)||Files.exists(bak(file)))damaged.add(file);
        return null;
    }
}
