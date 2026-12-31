package mycraft.yuyears.neofavoriteitems.legacy;

import mycraft.yuyears.neofavoriteitems.*;
import mycraft.yuyears.neofavoriteitems.domain.InteractionRules;
import net.minecraft.inventory.*;
import net.minecraft.item.ItemStack;
import java.util.*;

public final class Policy {
    public enum Action {
        LEFT("左键取放"), RIGHT("右键取放"), DOUBLE("双击收集"), DRAG("拖动"), SHIFT("快速转移"),
        SWAP("快捷换位"), OFF("副手交换"), DROP("单个丢弃"), THROW("整组丢弃"),
        STACK("手动同类叠加"), PICK("地面拾取同类",true), SORT("自动整理"), REFILL("自动补货"),
        EXTRACT("自动抽取"), PLACE("放置方块",true), FOOD("食用和饮用",true), USE("右键使用",true),
        ATTACK("攻击",true), BREAK("挖掘",true), CRAFT("配方填充取材"), RESERVED_20("",true),
        // Retain wire ordinals for existing per-slot rules after removing technology hooks.
        RESERVED_21("",true), RESERVED_22("",true), RESERVED_23("",true), RESERVED_24("",true),
        CONVERT("容器转换",true), MEMORY("耗尽后记忆"), BYPASS("临时绕过",true);
        public final String label; final boolean initial;
        Action(String s){this(s,false);}
        Action(String s,boolean b){label=s;initial=b;}
        public int bit(){return 1<<ordinal();}
    }
    static final int COUNT=96;
    public static final Policy client=new Policy();
    public int tier=0,match,bypass,delay=500;
    public boolean handy=true,trace;
    // Spare policy bits keep old v15 records readable. Zero gives the upgrade defaults.
    // Old STACK mixed ground pickup and mouse input and defaulted to true.
    // Mark the split in an unused bit without changing the 1.5.2 packet layout.
    private static final int SPLIT_INPUT=1<<28;
    private static final int STRICT=1<<30, MANUAL=1<<29;
    public boolean strict(){return (defaults&STRICT)!=0;}
    public void strict(boolean b){defaults=b?defaults|STRICT:defaults&~STRICT;}
    public boolean autoReport(){return (defaults&MANUAL)==0;}
    public void autoReport(boolean b){defaults=b?defaults&~MANUAL:defaults|MANUAL;}
    public int defaults;
    public final int[] yes=new int[COUNT],no=new int[COUNT];
    final String[] memory=new String[41];
    public Policy(){defaults=SPLIT_INPUT;for(Action a:Action.values())if(a.initial)defaults|=a.bit();}
    public long version;
    public void reset(int i){
        version++;
        if(i>=0){yes[i]=no[i]=0;memory[i]=null;}
        else{Policy p=new Policy();tier=p.tier;match=bypass=0;delay=500;defaults=p.defaults|(defaults&MANUAL);}
    }
    public void change(int i,Action a,int value){
        version++;
        int b=a.bit();
        if(i<0){defaults=value==1?defaults|b:defaults&~b;return;}
        yes[i]&=~b;no[i]&=~b;
        if(value==1)yes[i]|=b;if(value==2)no[i]|=b;
    }
    public int mode(int i,Action a){
        if(i<0||i>=COUNT)return allow(i,a)?1:0;
        return (yes[i]&a.bit())!=0?1:(no[i]&a.bit())!=0?2:0;
    }
    boolean remembers(int i,ItemStack stack){
        if(!allow(i,Action.MEMORY)||stack.isEmpty())return false;
        String key=identity(stack);
        if(key.equals(memory[i]))return false;
        memory[i]=key;version++;return true;
    }
    void write(io.netty.buffer.ByteBuf b){
        b.writeByte(tier).writeByte(match).writeByte(bypass).writeShort(delay).writeBoolean(handy).writeBoolean(trace).writeInt(defaults | Action.RESERVED_20.bit());
        for(int i=0;i<41;i++){
            b.writeInt(yes[i] & ~Action.RESERVED_20.bit()).writeInt(no[i] & ~Action.RESERVED_20.bit()).writeBoolean(memory[i]!=null);
            if(memory[i]!=null)b.writeBytes(memory[i].getBytes(java.nio.charset.StandardCharsets.US_ASCII));
        }
    }
    void read(io.netty.buffer.ByteBuf b){
        tier=b.readUnsignedByte();match=b.readUnsignedByte();bypass=b.readUnsignedByte();delay=b.readUnsignedShort();
        if(tier>2||match>2||bypass>2||!(delay==250||delay==500||delay==750||delay==1000||delay==1500||delay==2000))throw new IllegalArgumentException("policy");
        handy=b.readBoolean();trace=b.readBoolean();defaults=b.readInt() | Action.RESERVED_20.bit();
        // The former extreme tier used the retired technology guards. Keep every other bit.
        if(tier==2)tier=1;
        // Only the legacy global value is ambiguous. Keep explicit slot choices
        // and both global and per-slot pickup settings, including explicit denies.
        if((defaults&SPLIT_INPUT)==0)defaults=(defaults&~Action.STACK.bit())|SPLIT_INPUT;
        for(int i=0;i<41;i++){
            yes[i]=b.readInt() & ~Action.RESERVED_20.bit();no[i]=b.readInt() & ~Action.RESERVED_20.bit();memory[i]=null;
            if(b.readBoolean()){
                byte[] hash=new byte[64];b.readBytes(hash);memory[i]=new String(hash,java.nio.charset.StandardCharsets.US_ASCII);
                if(!memory[i].matches("[0-9a-f]{64}"))throw new IllegalArgumentException("memory");
            }
        }
    }
    boolean same(Policy o){
        return tier==o.tier&&match==o.match&&bypass==o.bypass&&delay==o.delay&&handy==o.handy&&trace==o.trace&&defaults==o.defaults&&Arrays.equals(yes,o.yes)&&Arrays.equals(no,o.no)&&Arrays.equals(memory,o.memory);
    }
    public void from(Policy other){
        io.netty.buffer.ByteBuf b=io.netty.buffer.Unpooled.buffer();
        try{other.write(b);read(b);version++;}finally{b.release();}
    }
    public boolean allow(int i,Action a){
        boolean scoped = i >= 0 && i < COUNT;
        return InteractionRules.allows(a.bit(), defaults, scoped ? yes[i] : 0, scoped ? no[i] : 0);
    }
    // This checks compatibility, not the input source. PICK, STACK and SHIFT
    // must not gate one another.
    boolean accepts(int i,ItemStack old,ItemStack in,NeoFavoriteItemsConfig c){
        if(in==null||in.isEmpty())return false;
        if(old.isEmpty()){
            if(i>=0&&i<41&&allow(i,Action.MEMORY)&&memory[i]!=null)return memory[i].equals(identity(in));
            return c.general.allowItemsIntoLockedEmptySlots;
        }
        return old.getCount()<old.getMaxStackSize()&&
            net.minecraftforge.items.ItemHandlerHelper.canItemStacksStack(old,in);
    }
    String identity(ItemStack s){
        String id=String.valueOf(net.minecraft.item.Item.REGISTRY.getNameForObject(s.getItem()));
        if(match<2)id+=":"+s.getMetadata();
        if(match==0){
            net.minecraft.nbt.NBTTagCompound tag=s.writeToNBT(new net.minecraft.nbt.NBTTagCompound());
            tag.removeTag("Count");id+=tag.toString();
        }
        return com.google.common.hash.Hashing.sha256().hashString(id,java.nio.charset.StandardCharsets.UTF_8).toString();
    }
    boolean block(NeoFavoriteItemsConfig c,int i,Slot slot,ClickType type,int button,ItemStack cursor,boolean remote){
        Action a;
        switch(type){
            case THROW:a=button==1?Action.THROW:Action.DROP;break;
            case SWAP:a=Action.SWAP;break;
            case PICKUP_ALL:a=Action.DOUBLE;break;
            case QUICK_MOVE:a=Action.SHIFT;break;
            case QUICK_CRAFT:a=Action.DRAG;break;
            case PICKUP:
                a=button==1?Action.RIGHT:Action.LEFT;
                if(slot!=null && (button==0||button==1) && cursor!=null && !cursor.isEmpty()){
                    ItemStack old=slot.getStack();
                    if(!old.isEmpty() && net.minecraftforge.items.ItemHandlerHelper.canItemStacksStack(old,cursor)){
                        // A same-item deposit is its own rule. Never fall through
                        // to the ordinary mouse permission after refusing a merge.
                        if(!allow(i,Action.STACK))return true;
                        if(i>=0 && i<41 && mode(i,Action.STACK)==0 && mode(i,a)==2)return true;
                        return !slot.isItemValid(cursor)||old.getCount()>=Math.min(old.getMaxStackSize(),slot.getItemStackLimit(cursor));
                    }
                    if(old.isEmpty()&&mode(i,a)!=2&&!(remote&&Rules.enforced(c.lockBehavior,a))&&accepts(i,old,cursor,c)&&slot.isItemValid(cursor)&&slot.getItemStackLimit(cursor)>0)return false;
                }
                break;
            default:return c.lockBehavior.preventClick;
        }
        return denies(i,a,Rules.enforced(c.lockBehavior,a),remote);
    }
    boolean denies(int i,Action a,boolean enabled,boolean remote){
        boolean scoped = i >= 0 && i < 41;
        return InteractionRules.decide(a.bit(), defaults, scoped ? yes[i] : 0, scoped ? no[i] : 0,
            enabled, remote).denied();
    }
}

