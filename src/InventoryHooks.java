package mycraft.yuyears.neofavoriteitems.legacy;

import net.minecraft.entity.player.*;
import net.minecraft.inventory.*;
import net.minecraft.item.ItemStack;
import java.util.*;
import static mycraft.yuyears.neofavoriteitems.legacy.Policy.Action.*;

/** Filter choices before vanilla takes ownership. Never manufacture a replacement stack. */
public final class InventoryHooks {
    static Policy policy(InventoryPlayer inv,int i){
        if(inv==null||i<0||i>=41)return null;
        EntityPlayer p=inv.field_70458_d;
        if(p instanceof EntityPlayerMP){
            ServerLocks f=ServerLocks.state(((EntityPlayerMP)p).field_71135_a);
            return f!=null&&f.guard()&&f.locked(i)?f.policy:null;
        }
        return p!=null&&p.field_70170_p!=null&&p.field_70170_p.field_72995_K?ClickGuard.local(inv,i):null;
    }
    // Returning EMPTY here only skips this candidate. No inventory mutation,
    // no event cancellation and no change to the remaining ground stack.
    public static ItemStack topOffCandidate(InventoryPlayer inv,int i){
        ItemStack s=inv.func_70301_a(i);
        if(s.func_190926_b())return s;
        Policy p=policy(inv,i);
        return p!=null&&!p.allow(i,PICK)?ItemStack.field_190927_a:s;
    }
    static boolean accepts(InventoryPlayer inv,int i,ItemStack in,boolean pickup){
        Policy p=policy(inv,i);
        if(p==null)return true;
        return (!pickup||p.allow(i,PICK))&&p.accepts(i,inv.func_70301_a(i),in,
            p==Policy.client?mycraft.yuyears.neofavoriteitems.ServerConfigAccess.rules():Rules.local());
    }
    public static int choose(int original,InventoryPlayer inv,ItemStack in,boolean empty){
        if(original<0||in==null||in.func_190926_b()||accepts(inv,original,in,true))return original;
        return destination(inv,in,empty);
    }
    private static boolean partial(ItemStack old,ItemStack in,int limit){
        return !old.func_190926_b()&&old.func_77985_e()&&old.func_190916_E()<Math.min(old.func_77976_d(),limit)
            &&net.minecraftforge.items.ItemHandlerHelper.canItemStacksStack(old,in);
    }
    private static int destination(InventoryPlayer inv,ItemStack in,boolean empty){
        for(int k=empty?0:-2;k<36;k++){
            int i=k==-2?inv.field_70461_c:k==-1?40:k;
            if(i<0||i>40)continue;
            ItemStack old=inv.func_70301_a(i);
            if((empty?old.func_190926_b():partial(old,in,inv.func_70297_j_()))&&accepts(inv,i,in,true))return i;
        }
        return -1;
    }
    // Keep Forge's pickup event, ownership checks, sounds, statistics and entity
    // removal. Only route the inventory call when a matching protected stack
    // would be a candidate for automatic merging.
    public static boolean pickup(InventoryPlayer inv,ItemStack in){
        if(in==null||in.func_190926_b())return false;
        if(!(inv.field_70458_d instanceof EntityPlayerMP)||!in.func_77985_e())
            return inv.func_70441_a(in);
        ServerLocks f=ServerLocks.state(((EntityPlayerMP)inv.field_70458_d).field_71135_a);
        if(f!=null && f.guard()){
            for(long bits=f.bits & (((1L<<36)-1) | (1L<<40));bits!=0;bits&=bits-1){
                int i=Long.numberOfTrailingZeros(bits);
                if(!f.policy.allow(i,PICK)&&partial(inv.func_70301_a(i),in,inv.func_70297_j_()))
                    return pickupFiltered(inv,in);
            }
        }
        return inv.func_70441_a(in);
    }
    private static boolean pickupFiltered(InventoryPlayer inv,ItemStack in){
        // An explicit insertion in creative can discard overflow. Offer only as
        // much as fits, preserving the incoming object and any remainder.
        for(int pass=0;pass<37 && !in.func_190926_b();pass++){
            int i=destination(inv,in,false);
            if(i<0)i=destination(inv,in,true);
            if(i<0)break;
            ItemStack old=inv.func_70301_a(i);
            int room=Math.min(inv.func_70297_j_(),old.func_190926_b()?in.func_77976_d():old.func_77976_d())-old.func_190916_E();
            if(room<=0)break;
            int before=in.func_190916_E(),reserve=Math.max(0,before-room);
            if(reserve>0)in.func_190920_e(before-reserve);
            try{inv.func_191971_c(i,in);}
            finally{if(reserve>0)in.func_190920_e(in.func_190916_E()+reserve);}
            if(in.func_190916_E()>=before)break;
        }
        return in.func_190926_b();
    }
    public static boolean collect(Container c,ItemStack in,Slot s,EntityPlayer player){
        if(!c.func_94530_a(in,s))return false;
        int i=ServerLocks.index(player,c,s);
        if(i<0)return true;
        if(player instanceof EntityPlayerMP){
            ServerLocks f=ServerLocks.state(((EntityPlayerMP)player).field_71135_a);
            return f==null||!f.guard()||!f.protects(i,f.bagLocks(c))||
                !f.policy.block(Rules.local(),i,s,ClickType.PICKUP_ALL,0,in,f.remote);
        }
        return !player.field_70170_p.field_72995_K||ClickGuard.collect(i,s,in);
    }
    public static boolean validDestination(Slot slot,ItemStack in,boolean valid){
        return valid&&!skip(slot,in);
    }
    public static boolean skip(Slot slot,ItemStack in){
        InventoryPlayer inv=PlayerSlots.backing(slot);
        if(inv==null)return false;
        int i=PlayerSlots.resolve(slot,inv);
        Policy p=policy(inv,i);
        return p!=null&&(!p.allow(i,SHIFT)||!accepts(inv,i,in,false));
    }
    static boolean protectedSlot(EntityPlayer p,Container c,Slot s){
        if(p instanceof EntityPlayerMP){
            ServerLocks f=ServerLocks.state(((EntityPlayerMP)p).field_71135_a);
            return f!=null&&f.guard()&&f.protects(ServerLocks.index(p,c,s),f.bagLocks(c));
        }
        return p!=null&&p.field_70170_p.field_72995_K&&ClickGuard.protectedSlot(s);
    }
    public static boolean blocked(EntityPlayer p,Container c,Object view){
        Slot s=bogoSlot(view);
        return s==null||protectedSlot(p,c,s);
    }
    public static List<?> shortcut(List<?> slots,EntityPlayer p,Container c){
        List<Object> free=new ArrayList<>();
        for(Object s:slots)if(!blocked(p,c,s))free.add(s);
        return free.size()==slots.size()?slots:free;
    }
    public static List<?> sortable(List<?> list,EntityPlayer player,Container container){
        if(list==null)return null;
        ArrayList<Object> out=new ArrayList<>();
        for(Object view:list){
            Slot slot=bogoSlot(view);
            if(slot!=null){
                int i=player instanceof EntityPlayerMP?ServerLocks.index(player,container,slot):ClickGuard.localIndex(slot);
                if(i>=0&&protectedSlot(player,container,slot)){
                    Policy p=player instanceof EntityPlayerMP?
                        ServerLocks.state(((EntityPlayerMP)player).field_71135_a).policy:Policy.client;
                    if(!p.allow(i,SORT)||i>=118)continue;
                }
            }
            out.add(view);
        }
        return out.size()==list.size()?list:out;
    }
    private static Slot bogoSlot(Object view){
        if(view==null)return null;
        if(view instanceof Slot)return (Slot)view;
        try{
            // Resolve through the public interface: some delegates have a
            // non-public concrete class.
            Class<?> api=Class.forName("com.cleanroommc.bogosorter.api.ISlot",false,view.getClass().getClassLoader());
            return (Slot)api.getMethod("bogo$getRealSlot").invoke(view);
        }catch(ReflectiveOperationException|RuntimeException|LinkageError ex){return null;}
    }
    public static boolean refill(InventoryPlayer inv,int target,List<Integer> candidates){
        Policy p=policy(inv,target);
        if(p!=null&&!p.allow(target,REFILL))return true;
        for(int k=candidates.size()-1;k>=0;k--){
            int i=candidates.get(k);p=policy(inv,i);
            if(p!=null&&!p.allow(i,REFILL))candidates.remove(k);
        }
        return candidates.isEmpty();
    }
}

