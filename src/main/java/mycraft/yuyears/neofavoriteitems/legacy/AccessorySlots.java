package mycraft.yuyears.neofavoriteitems.legacy;

import java.util.*;
import java.util.function.Function;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumHand;
import net.minecraftforge.items.IItemHandler;

/**
 * Register once during common initialization on both sides. Return the wearer's
 * actual inventory, not a copy, the open menu or a captured player. The stable
 * name and the backing index, never registration order, form the saved key.
 */
public final class AccessorySlots {
    private AccessorySlots(){}
    static final int START=128, WIDTH=65536;
    private static final String BAUBLES="baubles:wearable";
    private static final class Source {
        final String name;
        final Function<EntityPlayer,?> getter;
        Source(String n,Function<EntityPlayer,?> g){name=n;getter=g;}
    }
    private static volatile Source[] sources={new Source(BAUBLES,PlayerSlots::baublesInventory)};
    public static synchronized void register(String name,Function<EntityPlayer,?> getter){
        Objects.requireNonNull(getter);
        if(!validName(name)||sources.length>=256)throw new IllegalArgumentException("Invalid accessory source");
        for(Source source:sources)if(source.name.equals(name))throw new IllegalArgumentException("Duplicate accessory source "+name);
        Source[] next=Arrays.copyOf(sources,sources.length+1);
        next[next.length-1]=new Source(name,getter);
        sources=next;
    }
    static boolean validName(String n){return n!=null&&n.length()<=64&&n.matches("[a-z0-9_.-]+:[a-z0-9_./-]+");}
    public static boolean isLocked(EntityPlayer player,Object inventory,int slot){
        int id=resolve(player,inventory,slot);
        return id>=0 && EndpointPolicy.at(player,id)!=null;
    }
    static boolean custom(){return sources.length>1;}
    static boolean extra(int i){return i>=START&&(i-START)/WIDTH<sources.length;}
    static boolean accessory(int i){return i>=96&&i<118||extra(i);}
    static String name(int id){return sources[(id-START)/WIDTH].name;}
    static int index(int id){return (id-START)%WIDTH;}
    static int bauble(int slot){return slot<0||slot>=WIDTH?-1:slot<22?96+slot:START+slot;}
    static int resolve(EntityPlayer p,Object owner,int slot){
        if(p==null||owner==null||owner==p.inventory||slot<0||slot>=WIDTH)return -1;
        Source[] providers=sources;
        for(int i=owner instanceof IItemHandler?0:1;i<providers.length;i++){
            try{
                if(providers[i].getter.apply(p)!=owner)continue;
                int size=owner instanceof IItemHandler?((IItemHandler)owner).getSlots():
                    owner instanceof IInventory?((IInventory)owner).getSizeInventory():0;
                if(slot>=size)return -1;
                return i==0?bauble(slot):START+i*WIDTH+slot;
            }catch(RuntimeException|LinkageError failure){continue;}
        }
        return -1;
    }
    /** Call after native validity, before consuming the held item. Skip only this candidate. */
    public static boolean canEquip(EntityPlayer player,EnumHand hand,Object inventory,int slot,ItemStack incoming){
        int id=resolve(player,inventory,slot);
        if(id<0||hand==null||incoming==null||incoming.isEmpty())return false;
        return EndpointPolicy.source(player,hand)&&EndpointPolicy.equip(player,id,stack(inventory,slot),incoming,Policy.Action.RIGHT);
    }
    /** Private quick-move implementations must check both the real source and each target. */
    public static boolean canQuickMove(EntityPlayer player,Object inventory,int slot,ItemStack incoming,boolean destination){
        if(player==null)return false;
        int id=inventory==player.inventory&&slot>=0&&slot<41?slot:resolve(player,inventory,slot);
        if(id<0)return false;
        Policy pol=EndpointPolicy.at(player,id);
        if(EndpointPolicy.denied(player,id,pol,Policy.Action.SHIFT))return false;
        return !destination||pol==null||pol.accepts(id,stack(inventory,slot),incoming,EndpointPolicy.rules(player));
    }
    private static ItemStack stack(Object owner,int slot){
        return owner instanceof IItemHandler?((IItemHandler)owner).getStackInSlot(slot):((IInventory)owner).getStackInSlot(slot);
    }
}
