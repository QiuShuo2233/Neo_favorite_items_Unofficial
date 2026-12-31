package mycraft.yuyears.neofavoriteitems.legacy;

import java.util.*;
import net.minecraft.entity.player.*;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.Ingredient;
import net.minecraft.util.NonNullList;

public final class RecipeGuard {
    private static boolean locked(InventoryPlayer inv,int index){
        Policy policy=InventoryHooks.policy(inv,index);
        return policy!=null && !policy.allow(index,Policy.Action.CRAFT);
    }
    public static boolean terminalLocked(boolean excluded,int slot,InventoryPlayer inventory){
        return excluded || locked(inventory,slot);
    }
    // AE validates negative indices before it extracts anything from the network.
    public static int checkedTake(int slot,EntityPlayer player){
        return slot>=0 && locked(player.inventory,slot) ? -1 : slot;
    }
    private static boolean protectedMatch(EntityPlayer player,Object candidate){
        if(!(candidate instanceof Ingredient) || candidate==Ingredient.EMPTY)return false;
        InventoryPlayer inv=player.inventory;
        for(int i=0;i<inv.mainInventory.size();i++){
            ItemStack stack=inv.mainInventory.get(i);
            if(!stack.isEmpty() && locked(inv,i) && ((Ingredient)candidate).apply(stack))return true;
        }
        return false;
    }
    public static boolean terminalButton(EntityPlayer player,Map<?,?> inputs,Set<?> missing,Set<?> craftable){
        for(Object index:missing)
            if(!craftable.contains(index) && protectedMatch(player,inputs.get(index)))return false;
        return true;
    }
    public static Object terminalPlan(Object plan,List<ItemStack> grid,Map<?,?> jobs,EntityPlayer player,
                                      List<?> inputs,boolean pseudo){
        if(pseudo || !jobs.isEmpty() || inputs.size()!=grid.size())return plan;
        for(int i=0;i<grid.size();i++)
            if(grid.get(i).isEmpty() && protectedMatch(player,inputs.get(i)))return null;
        return plan;
    }
    public static Object ingredient(NonNullList<ItemStack> items,int i,InventoryPlayer inv){
        ItemStack stack=items.get(i);
        int index=items==inv.mainInventory ? i : items==inv.offHandInventory ? 40 : -1;
        return index>=0 && locked(inv,index) ? ItemStack.EMPTY : stack;
    }
    public static Object localIngredient(NonNullList<ItemStack> items,int i,EntityPlayer player){
        return ingredient(items,i,player.inventory);
    }
    public static java.util.function.IntPredicate permitted(java.util.function.IntPredicate original,EntityPlayer player){
        return original.and(i->!locked(player.inventory,i));
    }
    public static void markRecipeView(Object wrapper){
        if(wrapper instanceof InventoryOperation.PlayerView)
            ((InventoryOperation.PlayerView)wrapper).nfiRecipeView(true);
    }
    static boolean recipeView(Object wrapper){
        return wrapper instanceof InventoryOperation.PlayerView && ((InventoryOperation.PlayerView)wrapper).nfiRecipeView();
    }
    private static final ClassValue<Optional<java.lang.reflect.Method>> ACCESS=new ClassValue<Optional<java.lang.reflect.Method>>(){
        protected Optional<java.lang.reflect.Method> computeValue(Class<?> type){
            try{
                return Optional.of(type.getName().endsWith("$Input")?type.getMethod("candidates"):type.getMethod("matches",ItemStack.class));
            }catch(ReflectiveOperationException|SecurityException e){return Optional.empty();}
        }
    };
    public static boolean partial(boolean nativeResult,EntityPlayer player,List<?> inputs,List<?> gui,
                                  Set<?> missing,Set<?> craftable){
        if(!nativeResult || missing.isEmpty() || inputs.size()!=gui.size())return nativeResult;
        InventoryPlayer inv=player.inventory;
        try{
            for(int i=0;i<inv.mainInventory.size();i++){
                ItemStack stack=inv.mainInventory.get(i);
                if(stack.isEmpty()||!locked(inv,i))continue;
                for(int j=0;j<inputs.size();j++){
                    Object index=gui.get(j);
                    if(!missing.contains(index)||craftable.contains(index))continue;
                    Object input=inputs.get(j);
                    Object choices=ACCESS.get(input.getClass()).get().invoke(input);
                    for(Object key:(List<?>)choices)
                        if(Boolean.TRUE.equals(ACCESS.get(key.getClass()).get().invoke(key,stack)))return false;
                }
            }
        }catch(ReflectiveOperationException|RuntimeException|LinkageError ignored){
            // Unknown candidate format: the authoritative per-slot filter still applies.
        }
        return nativeResult;
    }
    public static Iterator<ItemStack> ingredients(NonNullList<ItemStack> items,InventoryPlayer inv){
        List<ItemStack> filtered=null;
        for(int i=0;i<items.size();i++){
            if(!items.get(i).isEmpty() && locked(inv,i)){
                if(filtered==null)filtered=new ArrayList<>(items);
                filtered.set(i,ItemStack.EMPTY);
            }
        }
        return (filtered==null?items:filtered).iterator();
    }
    private static boolean blocked(Slot slot){
        InventoryPlayer owner=PlayerSlots.backing(slot);
        return owner!=null && locked(owner,PlayerSlots.resolve(slot,owner));
    }
    // HEI builds both the available item map and the packet inventory list from this list.
    public static List<Slot> sources(List<Slot> slots){
        List<Slot> kept=null;
        for(int i=0;i<slots.size();i++){
            Slot s=slots.get(i);
            if(s!=null && blocked(s)){
                if(kept==null)kept=new ArrayList<>(slots.subList(0,i));
            }else if(kept!=null)kept.add(s);
        }
        return kept==null?slots:kept;
    }
    public static boolean canTake(Slot slot,EntityPlayer player){
        return !blocked(slot) && slot.canTakeStack(player);
    }
}
