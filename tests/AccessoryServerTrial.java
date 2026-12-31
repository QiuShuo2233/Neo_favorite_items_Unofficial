package mycraft.yuyears.neofavoriteitems.legacy;

import net.minecraft.entity.player.*;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.items.ItemStackHandler;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.event.FMLPostInitializationEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import java.util.*;

@Mod(modid="nfi_accessory_fixture",version="1",acceptableRemoteVersions="*")
public class AccessoryServerTrial {
    final Map<EntityPlayer,ItemStackHandler[]> inventories=new WeakHashMap<>();
    final Set<EntityPlayer> observed=Collections.newSetFromMap(new WeakHashMap<EntityPlayer,Boolean>());
    ItemStackHandler[] get(EntityPlayer p){
        return inventories.computeIfAbsent(p,key->new ItemStackHandler[]{new ItemStackHandler(60),new ItemStackHandler(60)});
    }
    @Mod.EventHandler public void init(FMLPostInitializationEvent event){
        AccessorySlots.register("test:beta",p->get(p)[1]);
        AccessorySlots.register("test:alpha",p->get(p)[0]);
        MinecraftForge.EVENT_BUS.register(this);
    }
    @SubscribeEvent public void tick(TickEvent.PlayerTickEvent e){
        EntityPlayer p=e.player;
        if(e.phase!=TickEvent.Phase.END || !(p instanceof EntityPlayerMP) || observed.contains(p))return;
        ItemStackHandler[] inv=get(p);
        if(AccessorySlots.isLocked(p,inv[0],38)&&!AccessorySlots.isLocked(p,inv[1],38)&&
           !AccessorySlots.isLocked(p,inv[0],39)&&AccessorySlots.isLocked(p,inv[1],39)&&
           !AccessorySlots.canQuickMove(p,inv[0],38,null,false)&&AccessorySlots.canQuickMove(p,inv[1],38,null,false)){
            observed.add(p);
            System.out.println("EXTRA SERVER PASS opposite registration order, correct endpoints");
        }
    }
}
