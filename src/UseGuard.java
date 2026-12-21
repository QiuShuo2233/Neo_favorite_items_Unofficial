package mycraft.yuyears.neofavoriteitems.legacy;

import net.minecraft.entity.player.*;
import net.minecraft.item.*;
import net.minecraft.util.EnumHand;
import net.minecraftforge.common.capabilities.ICapabilityProvider;
import net.minecraftforge.energy.CapabilityEnergy;
import net.minecraftforge.event.entity.player.*;
import net.minecraftforge.event.entity.living.LivingEntityUseItemEvent;
import net.minecraftforge.fml.common.eventhandler.*;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import java.util.*;
import java.lang.ref.WeakReference;
import static mycraft.yuyears.neofavoriteitems.legacy.Policy.Action.*;

public final class UseGuard {
    private static final class Binding {
        final WeakReference<InventoryPlayer> owner;
        final WeakReference<ItemStack> stack;
        final int index;
        Binding(InventoryPlayer v,int i,ItemStack s){owner=new WeakReference<>(v);stack=new WeakReference<>(s);index=i;}
    }
    // Only remember references while the corresponding stack is still in the same slot.
    private static final Map<Object,Binding> bindings=Collections.synchronizedMap(new WeakHashMap<Object,Binding>());
    private static boolean bound(Object o,Policy.Action a){
        Binding b=bindings.get(o);if(b==null)return false;
        InventoryPlayer inv=b.owner.get();ItemStack s=b.stack.get();
        if(inv==null||s==null||inv.func_70301_a(b.index)!=s)return false;
        Policy p=InventoryHooks.policy(inv,b.index);
        if(p==null||p.tier==0||p.allow(b.index,a))return false;
        if(a==POWER&&p.tier<2&&(inv.field_70461_c==b.index||b.index==40))return false;
        return true;
    }
    public static boolean power(Object o){return bound(o,POWER);}
    public static boolean charge(Object o){return bound(o,CHARGE);}
    public static boolean fluid(Object o){return bound(o,FLUID);}
    public static boolean data(Object o){return bound(o,DATA);}
    public static boolean wear(Object o){return bound(o,DURABILITY);}
    public static boolean extract(Object wrapper, int index) {
        InventoryPlayer inv = InventoryOperation.owner(wrapper);
        Policy policy = InventoryHooks.policy(inv, index);
        return policy != null && InventoryOperation.blockExtract(inv, index, policy);
    }
    public static boolean insert(Object wrapper, int index, ItemStack stack) {
        InventoryPlayer inv = InventoryOperation.owner(wrapper);
        Policy policy = InventoryHooks.policy(inv, index);
        return policy != null && InventoryOperation.blockInsert(inv, index, stack, policy);
    }
    public static boolean write(Object wrapper, int index, ItemStack stack) {
        return InventoryOperation.blockWrite(InventoryOperation.owner(wrapper), index, stack);
    }
    // -1 asks vanilla to search for a slot. A fixed target must never be silently redirected.
    public static boolean rejectExplicit(InventoryPlayer inv,int i,ItemStack s){
        return i>=0 && i<41 && !InventoryHooks.accepts(inv,i,s,true);
    }
    @SubscribeEvent public void tick(TickEvent.PlayerTickEvent e){
        if(e.phase!=TickEvent.Phase.START||!(e.player instanceof EntityPlayerMP))return;
        EntityPlayerMP player=(EntityPlayerMP)e.player;
        ServerLocks state=ServerLocks.state(player.field_71135_a);
        if(state==null||state.policy.tier==0||state.bits==0)return;
        if(!player.func_70089_S())return;
        InventoryPlayer inv=player.field_71071_by;
        for(long mask=state.bits&((1L<<41)-1);mask!=0;mask&=mask-1){
            int i=Long.numberOfTrailingZeros(mask);ItemStack s=inv.func_70301_a(i);
            if(s.func_190926_b())continue;
            Binding b=bindings.get(s);
            if(b!=null&&b.index==i&&b.owner.get()==inv&&player.field_70173_aa%40!=0)continue;
            b=new Binding(inv,i,s);bindings.put(s,b);
            try{
                Object energy=((ICapabilityProvider)(Object)s).getCapability(CapabilityEnergy.ENERGY,null);
                if(energy instanceof net.minecraftforge.energy.EnergyStorage)bindings.put(energy,b);
            }catch(RuntimeException|LinkageError ex){if(state.policy.trace)System.err.println("[NFI] capability not available: "+ex.getClass().getSimpleName());}
        }
    }
    private static boolean denied(EntityPlayer p,EnumHand hand,Policy.Action a){
        InventoryPlayer v=p.field_71071_by;int i=hand==EnumHand.OFF_HAND?40:v.field_70461_c;
        Policy policy=InventoryHooks.policy(v,i);
        return policy!=null&&!policy.allow(i,a);
    }
    @SubscribeEvent public void attack(AttackEntityEvent e){if(denied(e.getEntityPlayer(),EnumHand.MAIN_HAND,ATTACK))e.setCanceled(true);}
    @SubscribeEvent public void mine(PlayerInteractEvent.LeftClickBlock e){if(denied(e.getEntityPlayer(),e.getHand(),BREAK))e.setCanceled(true);}
    private static boolean denyUse(PlayerInteractEvent e){
        ItemStack s=e.getItemStack();
        EnumAction action=s.func_77975_n();
        boolean drink=action==EnumAction.DRINK;
        Policy.Action rule=action==EnumAction.EAT||drink?FOOD:s.func_77973_b() instanceof ItemBlock?PLACE:USE;
        return denied(e.getEntityPlayer(),e.getHand(),rule)||
            (drink||s.func_77973_b() instanceof ItemBucket)&&denied(e.getEntityPlayer(),e.getHand(),CONVERT);
    }
    @SubscribeEvent public void block(PlayerInteractEvent.RightClickBlock e){
        if(denyUse(e))e.setUseItem(Event.Result.DENY);
    }
    @SubscribeEvent public void use(PlayerInteractEvent.RightClickItem e){
        if(denyUse(e))e.setCanceled(true);
    }
    @SubscribeEvent public void consume(LivingEntityUseItemEvent.Start e){
        if(!(e.getEntityLiving() instanceof EntityPlayer))return;
        EntityPlayer p=(EntityPlayer)e.getEntityLiving();
        EnumHand h=p.func_184592_cb()==e.getItem()?EnumHand.OFF_HAND:EnumHand.MAIN_HAND;
        EnumAction a=e.getItem().func_77975_n();
        if((a==EnumAction.DRINK||a==EnumAction.EAT)&&denied(p,h,FOOD)||a==EnumAction.DRINK&&denied(p,h,CONVERT))e.setCanceled(true);
    }
}
