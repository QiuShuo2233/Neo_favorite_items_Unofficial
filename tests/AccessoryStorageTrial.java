package mycraft.yuyears.neofavoriteitems.legacy;

import io.netty.buffer.*;
import java.nio.file.*;
import java.util.*;

/** Run from EndpointTrials in a fresh isolated game. api.jar is compile-only. */
public class AccessoryStorageTrial {
    static int checks;
    static void verify(boolean ok,String name){
        if(!ok)throw new AssertionError(name);
        System.out.println("ACCESSORY PASS "+name);checks++;
    }
    static byte[] encode(ServerLocks state){
        ByteBuf b=Unpooled.buffer();
        try{state.toBytes(b);return Arrays.copyOf(b.array(),b.writerIndex());}finally{b.release();}
    }
    static ServerLocks decode(byte[] bytes){
        ByteBuf b=Unpooled.wrappedBuffer(bytes);
        try{ServerLocks state=new ServerLocks();state.fromBytes(b);return state;}finally{b.release();}
    }
    public static void main(String[] args)throws Exception{
        Path dir=Files.createDirectory(Paths.get("accessory-fixture"));
        Path base=dir.resolve("legacy.bin");
        int i=AccessorySlots.bauble(22),last=AccessorySlots.bauble(65535);
        verify(i>121 && last>i && AccessorySlots.bauble(65536)==-1,"separate ranges");
        verify(AccessorySlots.bauble(21)==117&&PlayerSlots.bit(117)==1L<<62,"legacy bit 62");
        AccessorySlots.register("test:gear",p->null);
        boolean duplicate=false;
        try{AccessorySlots.register("test:gear",p->null);}catch(IllegalArgumentException ok){duplicate=true;}
        verify(duplicate,"duplicate namespace rejected");
        int foreign=AccessorySlots.START+AccessorySlots.WIDTH+22;
        ServerLocks a=new ServerLocks();a.bits=1L<<62;
        byte[] original=encode(a);
        verify(!decode(original).extended,"legacy wire");
        Vault.write(base,a.bits,a.policy);
        byte[] before=Files.readAllBytes(base);
        a.extra=a.extra.change(i,true).change(last,true);
        verify(Arrays.equals(original,encode(a)),"no unnegotiated suffix");
        a.extended=true;byte[] encoded=encode(a);
        ServerLocks b=decode(encoded);
        verify(b.extended&&b.locked(i)&&b.locked(last)&&!b.locked(foreign)&&b.locked(117),"extended wire");
        verify(Arrays.equals(original,Arrays.copyOf(encoded,original.length)),"old payload prefix");
        for(int n:new int[]{original.length+1,encoded.length-1,encoded.length+1}){
            boolean failed=false;
            try{decode(Arrays.copyOf(encoded,n));}catch(RuntimeException valid){failed=true;}
            verify(failed,"invalid length "+n);
        }
        a.extra.save(base);
        verify(a.extra.same(AccessoryLocks.read(base)),"read sidecar");
        AccessoryLocks second=a.extra.change(foreign,true);
        second.save(base);
        verify(!a.extra.has(foreign)&&AccessoryLocks.read(base).has(foreign),"independent snapshot");
        Files.write(AccessoryLocks.path(base),new byte[12]);
        verify(a.extra.same(AccessoryLocks.read(base)),"bad CRC backup recovery");
        AccessoryLocks.EMPTY.save(base);
        verify(!AccessoryLocks.read(base).any(),"persist explicit unlock");
        verify(Arrays.equals(before,Files.readAllBytes(base))&&Vault.read(base).bits==a.bits,"base record untouched");
        AccessoryLocks bulk=AccessoryLocks.EMPTY;
        for(int j=22;j<278;j++)bulk=bulk.change(AccessorySlots.bauble(j),true);
        a.extra=bulk;
        verify(decode(encode(a)).extra.same(bulk)&&bulk.change(AccessorySlots.bauble(278),true)==bulk,"bounded 256-lock snapshot");
        System.out.println("ACCESSORY DONE "+checks);
    }
}
