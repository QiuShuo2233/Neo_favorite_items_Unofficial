package mycraft.yuyears.neofavoriteitems.legacy;

import net.minecraft.entity.player.*;
import net.minecraft.item.*;
import net.minecraft.util.EnumHand;
import net.minecraftforge.event.entity.player.*;
import net.minecraftforge.event.entity.living.LivingEntityUseItemEvent;
import net.minecraftforge.fml.common.eventhandler.*;
import static mycraft.yuyears.neofavoriteitems.legacy.Policy.Action.*;

public final class UseGuard {
    public static boolean extract(Object wrapper, int index) {
        InventoryPlayer inv = InventoryOperation.owner(wrapper);
        Policy policy = InventoryHooks.policy(inv, index);
        if(RecipeGuard.recipeView(wrapper))return policy!=null && !policy.allow(index,CRAFT);
        return policy != null && InventoryOperation.blockExtract(inv, index, policy);
    }
    public static boolean insert(Object wrapper, int index, ItemStack stack) {return insert(wrapper,index,stack,false);}
    public static boolean insert(Object wrapper, int index, ItemStack stack,boolean simulate) {
        InventoryPlayer inv = InventoryOperation.owner(wrapper);
        Policy policy = InventoryHooks.policy(inv, index);
        if(SlotProbe.allowsSimulation(inv,index,stack,simulate))return false;
        if(RecipeGuard.recipeView(wrapper))return policy!=null && !policy.allow(index,CRAFT);
        return policy != null && InventoryOperation.blockInsert(inv, index, stack, policy);
    }
    public static boolean write(Object wrapper, int index, ItemStack stack) {
        InventoryPlayer actual=InventoryOperation.owner(wrapper);
        int probe=SlotProbe.write(actual,index,stack);
        if(probe!=0)return probe>0;
        if(RecipeGuard.recipeView(wrapper)){
            Policy policy=InventoryHooks.policy(InventoryOperation.owner(wrapper),index);
            return policy!=null && !policy.allow(index,CRAFT);
        }
        return InventoryOperation.blockWrite(InventoryOperation.owner(wrapper), index, stack);
    }
    // -1 asks vanilla to search for a slot. A fixed target must never be silently redirected.
    public static boolean rejectExplicit(InventoryPlayer inv,int i,ItemStack s){
        return i>=0 && i<41 && !InventoryHooks.accepts(inv,i,s,true);
    }
    private static boolean denied(EntityPlayer p,EnumHand hand,Policy.Action a){
        InventoryPlayer v=p.inventory;int i=hand==EnumHand.OFF_HAND?40:v.currentItem;
        Policy policy=InventoryHooks.policy(v,i);
        return policy!=null&&!policy.allow(i,a);
    }
    @SubscribeEvent public void attack(AttackEntityEvent e){if(denied(e.getEntityPlayer(),EnumHand.MAIN_HAND,ATTACK))e.setCanceled(true);}
    @SubscribeEvent public void mine(PlayerInteractEvent.LeftClickBlock e){if(denied(e.getEntityPlayer(),e.getHand(),BREAK))e.setCanceled(true);}
    private static boolean denyUse(PlayerInteractEvent e){
        ItemStack s=e.getItemStack();
        EnumAction action=s.getItemUseAction();
        boolean drink=action==EnumAction.DRINK;
        Policy.Action rule=action==EnumAction.EAT||drink?FOOD:s.getItem() instanceof ItemBlock?PLACE:USE;
        return denied(e.getEntityPlayer(),e.getHand(),rule)||
            (drink||s.getItem() instanceof ItemBucket)&&denied(e.getEntityPlayer(),e.getHand(),CONVERT);
    }
    @SubscribeEvent public void block(PlayerInteractEvent.RightClickBlock e){
        if(denyUse(e))e.setUseItem(Event.Result.DENY);
    }
    public static int[] baubleTransfer(int[] candidates,EntityPlayer p,net.minecraft.inventory.Container c,int id){
        if(candidates==null||id<0||id>=c.inventorySlots.size())return new int[0];
        net.minecraftforge.items.IItemHandler h=PlayerSlots.baublesInventory(p);
        if(h==null)return candidates;
        ItemStack item=c.getSlot(id).getStack();int[] usable=new int[candidates.length];int n=0;
        for(int i:candidates)if(i>=0 && i<h.getSlots() && baubleCandidate(true,h,i,item,p))usable[n++]=i;
        return n==candidates.length?candidates:java.util.Arrays.copyOf(usable,n);
    }
    public static boolean baubleCandidate(boolean valid,net.minecraftforge.items.IItemHandler handler,int slot,
                                           ItemStack stack,net.minecraft.entity.EntityLivingBase wearer){
        return baubleCandidate(valid,handler,slot,stack,wearer,null);
    }
    public static boolean baubleCandidate(boolean valid,net.minecraftforge.items.IItemHandler handler,int slot,
                                           ItemStack stack,net.minecraft.entity.EntityLivingBase wearer,EnumHand hand){
        if(!valid||!(wearer instanceof EntityPlayer)||slot<0||slot>=AccessorySlots.WIDTH||slot>=handler.getSlots())return valid;
        EntityPlayer actor=(EntityPlayer)wearer;
        if(!PlayerSlots.baublesOwner(handler,actor))return valid;
        if(hand!=null && !EndpointPolicy.source(actor,hand))return false;
        int index=AccessorySlots.bauble(slot);
        Policy.Action action=InventoryOperation.type(actor.inventory)==net.minecraft.inventory.ClickType.QUICK_MOVE?SHIFT:RIGHT;
        return EndpointPolicy.equip(actor,index,handler.getStackInSlot(slot),stack,action);
    }
    public static boolean armorEligible(boolean empty,EntityPlayer player,net.minecraft.inventory.EntityEquipmentSlot slot,EnumHand hand){
        if(!empty||slot.getSlotType()!=net.minecraft.inventory.EntityEquipmentSlot.Type.ARMOR)return empty;
        int index=36+slot.getIndex();
        return EndpointPolicy.source(player,hand)&&EndpointPolicy.equip(player,index,ItemStack.EMPTY,player.getHeldItem(hand),RIGHT);
    }
    public static void armorCommitted(EntityPlayer p,net.minecraft.inventory.EntityEquipmentSlot slot,EnumHand hand){
        if(slot.getSlotType()!=net.minecraft.inventory.EntityEquipmentSlot.Type.ARMOR||
            !p.getHeldItem(hand).isEmpty()||p.getItemStackFromSlot(slot).isEmpty())return;
        int source=hand==EnumHand.OFF_HAND?40:p.inventory.currentItem;
        if(EndpointPolicy.at(p,source)==null)return;
        FavoriteMove.swapped(p.inventory,source,36+slot.getIndex());
    }
    @SubscribeEvent public void use(PlayerInteractEvent.RightClickItem e){
        if(denyUse(e))e.setCanceled(true);
    }
    @SubscribeEvent public void consume(LivingEntityUseItemEvent.Start e){
        if(!(e.getEntityLiving() instanceof EntityPlayer))return;
        EntityPlayer p=(EntityPlayer)e.getEntityLiving();
        EnumHand h=p.getHeldItemOffhand()==e.getItem()?EnumHand.OFF_HAND:EnumHand.MAIN_HAND;
        EnumAction a=e.getItem().getItemUseAction();
        if((a==EnumAction.DRINK||a==EnumAction.EAT)&&denied(p,h,FOOD)||a==EnumAction.DRINK&&denied(p,h,CONVERT))e.setCanceled(true);
    }
}
