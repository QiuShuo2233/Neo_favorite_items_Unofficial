package mycraft.yuyears.neofavoriteitems.legacy;

import io.netty.buffer.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.zip.CRC32;

/** Immutable snapshots. No menu, stack, capability or player references. */
final class AccessoryLocks {
    static final AccessoryLocks EMPTY=new AccessoryLocks(Collections.emptyMap(),0);
    private static final int LIMIT=256, MAGIC=0x4e464101;
    private final Map<String,BitSet> locks;
    private final int count;
    private AccessoryLocks(Map<String,BitSet> data,int n){locks=data;count=n;}
    boolean same(AccessoryLocks other){return this==other||locks.equals(other.locks);}
    boolean any(){return count!=0;}
    boolean has(int id){
        if(!any()||!AccessorySlots.extra(id))return false;
        BitSet set=locks.get(AccessorySlots.name(id));
        return set!=null&&set.get(AccessorySlots.index(id));
    }
    AccessoryLocks change(int id,boolean value){
        if(!AccessorySlots.extra(id)||has(id)==value)return this;
        if(value&&count>=LIMIT){Audit.log("扩展饰品锁位已达上限",true);return this;}
        String name=AccessorySlots.name(id);
        Map<String,BitSet> next=new TreeMap<>(locks);
        BitSet set=next.containsKey(name)?(BitSet)next.get(name).clone():new BitSet();
        set.set(AccessorySlots.index(id),value);
        if(set.isEmpty())next.remove(name);else next.put(name,set);
        return next.isEmpty()?EMPTY:new AccessoryLocks(next,count+(value?1:-1));
    }
    void encode(ByteBuf b){
        b.writeInt(MAGIC).writeShort(count);
        for(Map.Entry<String,BitSet> entry:locks.entrySet()){
            byte[] key=entry.getKey().getBytes(StandardCharsets.US_ASCII);
            BitSet set=entry.getValue();
            for(int i=set.nextSetBit(0);i>=0;i=set.nextSetBit(i+1))
                b.writeByte(key.length).writeBytes(key).writeShort(i);
        }
    }
    static AccessoryLocks decode(ByteBuf b){
        if(b.readInt()!=MAGIC)throw new IllegalArgumentException("accessory version");
        int n=b.readUnsignedShort();
        if(n>LIMIT)throw new IllegalArgumentException("accessory count");
        Map<String,BitSet> map=new TreeMap<>();
        for(int i=0;i<n;i++){
            int len=b.readUnsignedByte();
            if(len>64||len<3)throw new IllegalArgumentException("accessory key");
            byte[] raw=new byte[len];b.readBytes(raw);
            String name=new String(raw,StandardCharsets.US_ASCII);
            int slot=b.readUnsignedShort();
            if(!AccessorySlots.validName(name)||name.equals("baubles:wearable")&&slot<22)
                throw new IllegalArgumentException("accessory identity");
            BitSet set=map.computeIfAbsent(name,k->new BitSet());
            if(set.get(slot))throw new IllegalArgumentException("duplicate accessory");
            set.set(slot);
        }
        return n==0?EMPTY:new AccessoryLocks(map,n);
    }
    static Path path(Path base){return base==null?null:base.resolveSibling(base.getFileName()+".accessories");}
    void save(Path base){
        Path file=path(base);
        if(file==null||!any()&&!Files.exists(file)&&!Files.exists(Vault.bak(file)))return;
        ByteBuf b=Unpooled.buffer();
        try{
            encode(b);CRC32 crc=new CRC32();crc.update(b.array(),0,b.writerIndex());
            b.writeInt((int)crc.getValue());
            Vault.atomic(file,Arrays.copyOf(b.array(),b.writerIndex()));
        }finally{b.release();}
    }
    static AccessoryLocks read(Path base){
        Path file=path(base);
        if(file==null)return null;
        for(Path f:new Path[]{file,Vault.bak(file)}){
            if(!Files.isRegularFile(f))continue;
            try{
                if(Files.size(f)>18000)throw new IllegalArgumentException("accessory size");
                byte[] data=Files.readAllBytes(f);
                CRC32 crc=new CRC32();crc.update(data,0,data.length-4);
                ByteBuf b=Unpooled.wrappedBuffer(data);
                try{
                    if(b.getInt(data.length-4)!=(int)crc.getValue())throw new IllegalArgumentException("accessory checksum");
                    AccessoryLocks result=decode(b);
                    if(b.readableBytes()!=4)throw new IllegalArgumentException("accessory trailing data");
                    if(!file.equals(f)){
                        if(Files.exists(file))Files.move(file,file.resolveSibling(file.getFileName()+".invalid-"+UUID.randomUUID()));
                        Files.copy(f,file);
                    }
                    Vault.damaged.remove(file);return result;
                }finally{b.release();}
            }catch(Exception e){Vault.warn("Unreadable accessory record "+f,e);}
        }
        if(Files.exists(file)||Files.exists(Vault.bak(file)))Vault.damaged.add(file);
        return null;
    }
}
