package mycraft.yuyears.neofavoriteitems.legacy;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.file.Path;
import java.util.List;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.SlotItemHandler;

/**
 * Optional Ender Utilities adapter. Bind to the two actual handlers, never the
 * container's display order. Card sockets, output and crafting have other owners.
 */
final class EnderSlots {
    static final int BASE=41;
    private static final String EU="fi.dy.masa.enderutilities.";
    private static final String ROOT=EU+"inventory.container.base.ContainerEnderUtilities";
    private static final String HANDY=EU+"inventory.container.ContainerHandyBag";
    private Container current;
    private IItemHandler player,storage,sockets;
    private Method selected,card;
    private UUID bagId;
    private Method uuidReader;
    private boolean collision,hasCard,boundHandy;
    private boolean duplicate(UUID id)throws ReflectiveOperationException{
        if(uuidReader==null)uuidReader=Class.forName(EU+"util.nbt.NBTUtils").getMethod("getUUIDFromItemStack",ItemStack.class,String.class,boolean.class);
        net.minecraft.entity.player.InventoryPlayer inv=Minecraft.getMinecraft().player.inventory;
        int matches=0;
        for(int i=0;i<41;i++){
            ItemStack stack=inv.getStackInSlot(i);
            if(stack.isEmpty()||!stack.getItem().getClass().getName().equals(EU+"item.ItemHandyBag"))continue;
            if(id.equals(uuidReader.invoke(null,stack,"UUID",false))&&++matches>1)return true;
        }
        return false;
    }
    private int page=-1;
    private boolean warned;
    private List<GuiButton> buttons;
    private Path scope;

    void reset(Favorites f){
        current=null; player=null;storage=null;sockets=null;buttons=null;page=-1;scope=null;
        selected=card=null;bagId=null;collision=hasCard=false;f.useBag(null);
    }
    private void warn(Throwable t){
        if(!warned) Nfi.LOG.warn("Ender Utilities slot mapping unavailable for this container. Normal inventories remain active.",t);
        warned=true;
    }
    private void bind(Container c) throws ReflectiveOperationException {
        Class<?> root=c.getClass();
        while(root!=null && !ROOT.equals(root.getName()))root=root.getSuperclass();
        if(root==null || root.getField("player").get(c)!=Minecraft.getMinecraft().player)return;
        Field wrapper=root.getDeclaredField("playerInv");
        wrapper.setAccessible(true);
        player=(IItemHandler)wrapper.get(c);
        if(!Policy.client.handy||!HANDY.equals(c.getClass().getName()))return;
        Object inv=root.getField("inventory").get(c);
        if(!(inv instanceof IItemHandler) || inv!=c.getClass().getField("inventoryItemModular").get(c))return;
        Class<?> k=inv.getClass();
        bagId=(UUID)k.getMethod("getContainerUUID").invoke(inv);
        if(bagId==null)return;
        selected=k.getMethod("getSelectedModuleIndex");
        card=k.getMethod("getContainerItemStack");
        sockets=(IItemHandler)k.getMethod("getModuleInventory").invoke(inv);storage=(IItemHandler)inv;
    }
    void init(GuiContainer gui,List<GuiButton> list,Favorites f){
        prepare(gui,f);
        if(current==gui.inventorySlots)buttons=list;
    }
    // One refresh per draw or input event. A card can change without a new screen.
    void prepare(GuiContainer gui,Favorites f){
        Container c=gui.inventorySlots;
        if(c!=current || boundHandy!=Policy.client.handy){
            // An options overlay can change the policy without replacing the menu.
            List<GuiButton> existing=c==current?buttons:null;
            reset(f);current=c;boundHandy=Policy.client.handy;buttons=existing;
            if(c!=null)try{bind(c);}
            catch(ReflectiveOperationException|RuntimeException|LinkageError ex){warn(ex);}
        }
        if(!Policy.client.handy){storage=null;page=-1;f.useBag(null);return;}
        if(storage==null)return;
        try{
            UUID actual=(UUID)storage.getClass().getMethod("getContainerUUID").invoke(storage);
            if(actual!=null&&duplicate(actual)){
                if(!collision)Audit.log("手提包 UUID 重复，暂停包内锁定",true);
                collision=true;page=-1;f.useBag(null);return;
            }
            collision=false;
            if(actual==null){page=-1;f.useBag(null);return;}
            if(!actual.equals(bagId)){bagId=actual;page=-1;f.useBag(null);}
            int p=(Integer)selected.invoke(storage);
            boolean present=!((ItemStack)card.invoke(storage)).isEmpty();if(p<0 || p>=4)p=-1;
            // Card presence can change while both the bag and selected index stay fixed.
            if(p!=page || f.scope()!=scope || present!=hasCard){
                page=p;scope=f.scope();hasCard=present;
                f.useBag(!present || page<0 || scope==null?null:scope.resolveSibling(
                    scope.getFileName().toString().replace(".txt","")+"-handy-"+bagId+"-"+page+".txt"));
                f.useSockets(page<0||scope==null?null:scope.resolveSibling(
                    scope.getFileName().toString().replace(".txt","")+"-handy-"+bagId+"-cards.txt"));
            }
        }catch(ReflectiveOperationException|RuntimeException|LinkageError ex){
            storage=null;page=-1;f.useBag(null);warn(ex);
        }
    }
    UUID id(){return page>=0?bagId:null;}
    int page(){return page;}
    int resolve(Slot s){
        int vanilla=Nfi.index(s);
        if(vanilla>=0 || player==null || !(s instanceof SlotItemHandler) || !s.isEnabled())return vanilla;
        IItemHandler handler=((SlotItemHandler)s).getItemHandler();
        int i=s.getSlotIndex();
        if(handler==player && Favorites.mask(i)!=0)return i;
        if(page>=0&&handler==sockets&&i>=0&&i<4)return 118+i;
        if(hasCard&&page>=0 && handler==storage && i>=0 && i<55 && i<storage.getSlots())return BASE+i;
        return -1;
    }
    // Only the paired adapter can filter EU button packets on the server.
    boolean batch(int x,int y,Favorites f,boolean shift){
        if(buttons==null || storage==null || Batch.paired()&&HandyView.installed())return false;
        for(GuiButton b:buttons){
            int id=b.id;
            if(id<4 || id>13 || !b.getClass().getName().startsWith(EU+"gui.client.button."))continue;
            if(!b.mousePressed(Minecraft.getMinecraft(),x,y))continue;
            long main=f.bits & (((1L<<36)-1)^511L);
            if(id==13)return main!=0;
            if(id>=10){
                int start=id==10?0:id==11?27:41;
                long mask=id==10?(1L<<27)-1:(1L<<14)-1;
                return ((f.bagBits>>>start)&mask)!=0;
            }
            return main!=0 || (f.bagBits&Favorites.PAGE)!=0 || ((id>5 || shift) && (f.bits&511L)!=0);
        }
        return false;
    }
}
