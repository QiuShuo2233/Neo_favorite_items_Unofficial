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
        EntityPlayer p=inv.player;
        if(p instanceof EntityPlayerMP){
            ServerLocks f=ServerLocks.state(((EntityPlayerMP)p).connection);
            return f!=null&&f.guard()&&f.locked(i)?f.policy:null;
        }
        return p!=null&&p.world!=null&&p.world.isRemote?ClickGuard.local(inv,i):null;
    }
    // Returning EMPTY here only skips this candidate. No inventory mutation,
    // no event cancellation and no change to the remaining ground stack.
    public static ItemStack topOffCandidate(InventoryPlayer inv,int i){
        ItemStack s=inv.getStackInSlot(i);
        if(s.isEmpty())return s;
        Policy p=policy(inv,i);
        return p!=null&&!p.allow(i,PICK)?ItemStack.EMPTY:s;
    }
    static boolean accepts(InventoryPlayer inv,int i,ItemStack in,boolean pickup){
        Policy p=policy(inv,i);
        if(p==null)return true;
        // InventoryPlayer.addItemStackToInventory is shared by ground pickup
        // and modded quick moves. Keep candidate search and fixed writes in sync.
        if (pickup) {
            Policy.Action action = InventoryOperation.type(inv)==ClickType.QUICK_MOVE ? SHIFT : PICK;
            if (action==SHIFT ? EndpointPolicy.denied(inv.player,i,p,action) : !p.allow(i,action)) return false;
        }
        return p.accepts(i,inv.getStackInSlot(i),in,
            p==Policy.client?mycraft.yuyears.neofavoriteitems.ServerConfigAccess.rules():Rules.local());
    }
    public static int choose(int original,InventoryPlayer inv,ItemStack in,boolean empty){
        if(original<0||in==null||in.isEmpty()||accepts(inv,original,in,true))return original;
        return destination(inv,in,empty);
    }
    private static boolean partial(ItemStack old,ItemStack in,int limit){
        return !old.isEmpty()&&old.isStackable()&&old.getCount()<Math.min(old.getMaxStackSize(),limit)
            &&net.minecraftforge.items.ItemHandlerHelper.canItemStacksStack(old,in);
    }
    private static int destination(InventoryPlayer inv,ItemStack in,boolean empty){
        for(int k=empty?0:-2;k<36;k++){
            int i=k==-2?inv.currentItem:k==-1?40:k;
            if(i<0||i>40)continue;
            ItemStack old=inv.getStackInSlot(i);
            if((empty?old.isEmpty():partial(old,in,inv.getInventoryStackLimit()))&&accepts(inv,i,in,true))return i;
        }
        return -1;
    }
    // Keep Forge's pickup event, ownership checks, sounds, statistics and entity
    // removal. Only route the inventory call when a matching protected stack
    // would be a candidate for automatic merging.
    public static boolean pickup(InventoryPlayer inv,ItemStack in){
        if(in==null||in.isEmpty())return false;
        if(!(inv.player instanceof EntityPlayerMP)||!in.isStackable())
            return inv.addItemStackToInventory(in);
        ServerLocks f=ServerLocks.state(((EntityPlayerMP)inv.player).connection);
        if(f!=null && f.guard()){
            for(long bits=f.bits & (((1L<<36)-1) | (1L<<40));bits!=0;bits&=bits-1){
                int i=Long.numberOfTrailingZeros(bits);
                if(!f.policy.allow(i,PICK)&&partial(inv.getStackInSlot(i),in,inv.getInventoryStackLimit()))
                    return pickupFiltered(inv,in);
            }
        }
        return inv.addItemStackToInventory(in);
    }
    private static boolean pickupFiltered(InventoryPlayer inv,ItemStack in){
        // An explicit insertion in creative can discard overflow. Offer only as
        // much as fits, preserving the incoming object and any remainder.
        for(int pass=0;pass<37 && !in.isEmpty();pass++){
            int i=destination(inv,in,false);
            if(i<0)i=destination(inv,in,true);
            if(i<0)break;
            ItemStack old=inv.getStackInSlot(i);
            int room=Math.min(inv.getInventoryStackLimit(),old.isEmpty()?in.getMaxStackSize():old.getMaxStackSize())-old.getCount();
            if(room<=0)break;
            int before=in.getCount(),reserve=Math.max(0,before-room);
            if(reserve>0)in.setCount(before-reserve);
            try{inv.add(i,in);}
            finally{if(reserve>0)in.setCount(in.getCount()+reserve);}
            if(in.getCount()>=before)break;
        }
        return in.isEmpty();
    }
    public static boolean collect(Container c,ItemStack in,Slot s,EntityPlayer player){
        if(!c.canMergeSlot(in,s))return false;
        int i=ServerLocks.index(player,c,s);
        if(i<0)return true;
        if(PlayerSlots.socket(i) && protectedSlot(player,c,s))return false;
        if(player instanceof EntityPlayerMP){
            ServerLocks f=ServerLocks.state(((EntityPlayerMP)player).connection);
            return f==null||!f.guard()||!f.protects(i,f.bagLocks(c))||
                !f.policy.block(Rules.local(),i,s,ClickType.PICKUP_ALL,0,in,f.remote);
        }
        return !player.world.isRemote||ClickGuard.collect(i,s,in);
    }
    /** Bytecode-recognized independent consumer gates. Only a proven actual
     * candidate and active owning player's operation are affected. */
    public static boolean actualCandidate(Object view,ItemStack stack,boolean valid){
        if(!valid||!(view instanceof Slot))return valid;
        EntityPlayer p=InventoryOperation.clickPlayer();
        return p==null||InventoryOperation.type(p.inventory)!=ClickType.QUICK_MOVE||!skip((Slot)view,stack);
    }
    public static boolean actualSource(Object view,EntityPlayer player,boolean valid){
        if(!valid||!(view instanceof Slot)||player!=InventoryOperation.clickPlayer())return valid;
        ClickType type=InventoryOperation.type(player.inventory);
        if(type!=ClickType.QUICK_MOVE&&type!=ClickType.PICKUP_ALL)return valid;
        Slot slot=(Slot)view; Container c=player.openContainer;
        if(c==null||!protectedSlot(player,c,slot))return valid;
        int i=player instanceof EntityPlayerMP?ServerLocks.index(player,c,slot):ClickGuard.localIndex(slot);
        if(PlayerSlots.socket(i))return false;
        Policy pol=i>=41&&i<96 ? (player instanceof EntityPlayerMP ? ServerLocks.state(((EntityPlayerMP)player).connection).policy : Policy.client) : EndpointPolicy.at(player,i);
        return !EndpointPolicy.denied(player,i,pol,type==ClickType.QUICK_MOVE?SHIFT:DOUBLE);
    }
    public static boolean validDestination(Slot slot,ItemStack in,boolean valid){
        return valid&&!skip(slot,in);
    }
    public static boolean skip(Slot slot,ItemStack in){
        EntityPlayer actor=InventoryOperation.clickPlayer();
        if(actor!=null && actor.openContainer!=null && InventoryOperation.type(actor.inventory)==ClickType.QUICK_MOVE){
            Container c=actor.openContainer;
            int target=actor instanceof EntityPlayerMP ? ServerLocks.index(actor,c,slot) : ClickGuard.localIndex(slot);
            if(target>=41 && protectedSlot(actor,c,slot)){
                if(PlayerSlots.socket(target))return true;
                boolean server=actor instanceof EntityPlayerMP;
                Policy ext=server?ServerLocks.state(((EntityPlayerMP)actor).connection).policy:Policy.client;
                mycraft.yuyears.neofavoriteitems.NeoFavoriteItemsConfig r=server?Rules.local():Nfi.rules();
                boolean remote=server?ServerLocks.state(((EntityPlayerMP)actor).connection).remote:Nfi.online();
                return ext.block(r,target,slot,ClickType.QUICK_MOVE,0,in,remote)||!ext.accepts(target,slot.getStack(),in,r);
            }
        }
        InventoryPlayer inv=PlayerSlots.backing(slot);
        if(inv==null)return false;
        int i=PlayerSlots.resolve(slot,inv);
        Policy p=policy(inv,i);
        if(p==null)return false;
        if(actor!=null && actor.inventory!=inv)return !accepts(inv,i,in,true);
        boolean server=inv.player instanceof EntityPlayerMP;
        boolean remote=server?ServerLocks.state(((EntityPlayerMP)inv.player).connection).remote:Nfi.online();
        return p.block(server?Rules.local():Nfi.rules(),i,slot,ClickType.QUICK_MOVE,0,in,remote)||!accepts(inv,i,in,false);
    }
    static boolean protectedSlot(EntityPlayer p,Container c,Slot s){
        if(p instanceof EntityPlayerMP){
            ServerLocks f=ServerLocks.state(((EntityPlayerMP)p).connection);
            return f!=null&&f.guard()&&f.protects(ServerLocks.index(p,c,s),f.bagLocks(c));
        }
        return p!=null&&p.world.isRemote&&ClickGuard.protectedSlot(s);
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
                        ServerLocks.state(((EntityPlayerMP)player).connection).policy:Policy.client;
                    if(!p.allow(i,SORT)||PlayerSlots.socket(i))continue;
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

