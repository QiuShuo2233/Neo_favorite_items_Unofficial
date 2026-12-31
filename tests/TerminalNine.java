package mycraft.yuyears.neofavoriteitems.legacy;

import net.minecraft.entity.player.*;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import ae2.api.config.Actionable;
import ae2.api.stacks.AEItemKey;
import ae2.core.definitions.AEItems;
import ae2.container.me.items.ContainerCraftingTerm;
import ae2.core.network.serverbound.FillCraftingGridFromRecipePacket;
import java.util.List;

// Disposable worlds only. Both AE2S versions exercise the actual serverbound packet.
final class TerminalNine {
    static void verify(boolean ok,String desc){
        if(!ok)throw new AssertionError(desc);
        System.out.println("CHECK OK "+desc);
    }
    static ae2.parts.reporting.CraftingTerminalPart build(EntityPlayerMP player){
        var world=player.field_70170_p;
        var pos=player.func_180425_c().func_177982_a(2,0,0);
        var cablePos=pos.func_177982_a(0,0,1);
        var drivePos=pos.func_177982_a(0,0,2);
        world.func_180501_a(pos,ae2.core.definitions.AEBlocks.CREATIVE_ENERGY_CELL.block().func_176223_P(),3);
        world.func_180501_a(drivePos,ae2.core.definitions.AEBlocks.DRIVE.block().func_176223_P(),3);
        var drive=(ae2.tile.storage.TileDrive)world.func_175625_s(drivePos);
        drive.getInternalInventory().setItemDirect(0,AEItems.ITEM_CELL_1K.stack());
        world.func_180501_a(cablePos,ae2.core.definitions.AEBlocks.CABLE_BUS.block().func_176223_P(),3);
        var cable=(ae2.tile.networking.TileCableBus)world.func_175625_s(cablePos);
        cable.addPart(ae2.core.definitions.AEParts.GLASS_CABLE.item(ae2.api.util.AEColor.TRANSPARENT),null,player);
        var terminal=cable.addPart(ae2.core.definitions.AEParts.CRAFTING_TERMINAL.asItem(),net.minecraft.util.EnumFacing.EAST,player);
        verify(terminal!=null,"real ME crafting terminal built");
        access=cablePos.func_177982_a(0,1,0);
        var point=ae2.core.definitions.AEBlocks.WIRELESS_ACCESS_POINT.block();
        world.func_180501_a(access,point.getOrientationStrategy().setFacing(point.func_176223_P(),net.minecraft.util.EnumFacing.UP),3);
        return terminal;
    }

    static net.minecraft.util.math.BlockPos access;
    static void radio(EntityPlayerMP p,boolean craft){
        p.func_71053_j();
        var inv=p.field_71071_by;
        for(int i=0;i<36;i++)inv.func_70299_a(i,ItemStack.field_190927_a);
        var point=(ae2.tile.networking.TileWirelessAccessPoint)p.field_70170_p.func_175625_s(access);
        verify(point.isActive()&&point.isPowered(),"powered access point range="+point.getRange());
        var def=craft?AEItems.WIRELESS_CRAFTING_TERMINAL:AEItems.WIRELESS_TERMINAL;
        var stack=def.stack();
        var item=(ae2.items.tools.powered.WirelessTerminalItem)stack.func_77973_b();
        item.injectAEPower(stack,10000,Actionable.MODULATE);
        ae2.items.tools.powered.WirelessTerminalItem.LINKABLE_HANDLER.link(stack,p.field_70170_p,access);
        inv.func_70299_a(8,stack);
        inv.func_70299_a(1,stone(2));inv.func_70299_a(10,stone(3));
        p.func_71120_a(p.field_71069_bz);
        verify(item.openFromInventory(p,ae2.core.gui.locator.GuiHostLocators.forInventorySlot(8)),"wireless open craft="+craft);
    }
    static void move(net.minecraft.client.Minecraft mc,int index){
        var c=mc.field_71439_g.field_71070_bA;
        var slot=c.field_75151_b.stream().filter(s->Nfi.index(s)==index).findFirst().orElseThrow();
        mc.field_71442_b.func_187098_a(c.field_75152_c,slot.field_75222_d,0,net.minecraft.inventory.ClickType.QUICK_MOVE,mc.field_71439_g);
    }
    static void radioCheck(EntityPlayerMP p){
        var c=(ae2.container.me.common.ContainerMEStorage)p.field_71070_bA;
        var inv=p.field_71071_by;
        var store=c.getHost().getInventory();
        var key=AEItemKey.of(stone(1));
        long count=store.getAvailableStacks().get(key);
        verify(inv.func_70301_a(1).func_190916_E()==2&&inv.func_70301_a(10).func_190926_b()&&count==3,
            "wireless shift locked="+inv.func_70301_a(1)+" free="+inv.func_70301_a(10)+" ME="+count);
        store.extract(key,count,Actionable.MODULATE,ae2.api.networking.security.IActionSource.ofPlayer(p));
    }
    static final int STEPS=10;
    static ItemStack stone(int count){return new ItemStack(Blocks.field_150348_b,count);}
    static ContainerCraftingTerm menu(EntityPlayer p){return (ContainerCraftingTerm)p.field_71070_bA;}
    static int free(int s){return switch(s){case 1,7->2;case 2,4,10->1;case 6->6;default->0;};}
    static int network(int s){return switch(s){case 3,8->2;case 4->1;default->0;};}
    static boolean allowed(int s){return s==5||s==9;}
    static void rules(Nfi n,int s){
        n.set(1,true);
        var policy=new Policy();
        if(s==9)policy.tier=1;
        if(s==7)policy.change(-1,Policy.Action.CRAFT,1);
        Nfi.commitRules(policy,-1);
        policy.change(1,Policy.Action.CRAFT,allowed(s)?1:s==7?2:0);
        Nfi.commitRules(policy,1);
    }
    static void fixture(EntityPlayerMP player,int s){
        var c=menu(player);
        var inv=player.field_71071_by;
        var grid=c.getCraftingMatrix();
        for(int i=0;i<9;i++)grid.setItemDirect(i,ItemStack.field_190927_a);
        for(int i=0;i<36;i++)if(i!=8||!(c instanceof ae2.container.me.items.ContainerWirelessCraftingTerm))inv.func_70299_a(i,s==8?new ItemStack(Blocks.field_150346_d,64):ItemStack.field_190927_a);
        inv.func_70299_a(1,s==10?new ItemStack(Blocks.field_150346_d,2):stone(2));
        if(free(s)>0)inv.func_70299_a(10,stone(free(s)));
        var store=c.getHost().getInventory();
        var source=ae2.api.networking.security.IActionSource.ofPlayer(player);
        var key=AEItemKey.of(stone(1));
        long before=store.getAvailableStacks().get(key);
        if(before!=0)throw new AssertionError("unexpected ME residue "+before);
        if(network(s)>0 && store.insert(key,network(s),Actionable.MODULATE,source)!=network(s))throw new AssertionError("no ME room");
        if(s==8)grid.setItemDirect(6,new ItemStack(Blocks.field_150346_d,3));
        c.func_75142_b();
    }
    static void transfer(EntityPlayer player,int s){
        var id=new ResourceLocation("minecraft:stone_pressure_plate");
        var recipe=net.minecraft.item.crafting.CraftingManager.func_193373_a(id);
        ae2.integration.modules.itemlists.CraftingHelper.performTransfer(menu(player),id,recipe,s==2);
    }
    // Real packet planner and menu. Only the available auto-crafting pattern is simulated.
    static void craftable(EntityPlayerMP player){
        try{
            var c=menu(player);
            var wanted=net.minecraft.item.crafting.Ingredient.func_193369_a(stone(1));
            var inputs=net.minecraft.util.NonNullList.func_191197_a(9,net.minecraft.item.crafting.Ingredient.field_193370_a);
            inputs.set(0,wanted);inputs.set(1,wanted);
            var packet=new FillCraftingGridFromRecipePacket(c.field_75152_c,
                new ResourceLocation("minecraft:stone_pressure_plate"),List.of(List.of(stone(1)),List.of(stone(1)),List.of(),
                    List.of(),List.of(),List.of(),List.of(),List.of(),List.of()),
                true,List.of(),List.of());
            Class<?> service=ae2.api.networking.crafting.ICraftingService.class;
            var patterns=java.lang.reflect.Proxy.newProxyInstance(service.getClassLoader(),new Class<?>[]{service},
                (proxy,method,args)->{
                    if(method.getName().equals("getFuzzyCraftable"))return args[0];
                    throw new AssertionError(method);
                });
            var plan=java.util.Arrays.stream(packet.getClass().getDeclaredMethods())
                .filter(method->method.getName().equals("planTransfer")).findFirst().get();
            plan.setAccessible(true);
            Object result=plan.invoke(packet,c,player,c.getCraftingMatrix(),new ae2.api.stacks.KeyCounter(),null,inputs,false,patterns);
            if(result==null)throw new AssertionError("expected auto-craft plan");
            var jobs=result.getClass().getDeclaredMethod("toAutoCraft");
            var takes=result.getClass().getDeclaredMethod("playerTakes");
            jobs.setAccessible(true);takes.setAccessible(true);
            var requests=(java.util.Map<?,?>)jobs.invoke(result);
            Object request=requests.get(AEItemKey.of(stone(1)));
            var amount=request.getClass().getDeclaredMethod("amount");amount.setAccessible(true);
            verify(((List<?>)takes.invoke(result)).isEmpty()&&((Number)amount.invoke(request)).longValue()==2
                && player.field_71071_by.func_70301_a(1).func_190916_E()==2,"terminal auto-craft plan 2 without player takes");
        }catch(ReflectiveOperationException e){throw new AssertionError(e);}
    }
    static void commitCheck(EntityPlayerMP player,boolean allowed){
        try{
            var packet=new FillCraftingGridFromRecipePacket();
            var take=Class.forName(packet.getClass().getName()+"$PlayerTake").getDeclaredConstructor(int.class,int.class);
            take.setAccessible(true);
            var check=packet.getClass().getDeclaredMethod("canApplyPlayerTakes",EntityPlayerMP.class,List.class);
            check.setAccessible(true);
            boolean ok=(Boolean)check.invoke(packet,player,List.of(take.newInstance(1,1)));
            verify(ok==allowed,"commit accepts locked source="+ok);
            if(!allowed)craftable(player);
        }catch(ReflectiveOperationException e){throw new AssertionError(e);}
    }
    static void check(EntityPlayerMP player,int s){
        var inv=player.field_71071_by;
        var c=menu(player);
        var grid=c.getCraftingMatrix();
        int sum=0;
        for(int i=0;i<9;i++){
            var stack=grid.getStackInSlot(i);
            if(!stack.func_190926_b()&&!AEItemKey.of(stone(1)).matches(stack))throw new AssertionError("foreign stack");
            sum+=stack.func_190916_E();
        }
        int locked=inv.func_70301_a(1).func_190916_E(),other=0;
        for(int i=0;i<36;i++)if(i!=1 && AEItemKey.of(stone(1)).matches(inv.func_70301_a(i)))other+=inv.func_70301_a(i).func_190916_E();
        var store=c.getHost().getInventory().getAvailableStacks();
        long me=store.get(AEItemKey.of(stone(1)));
        var policy=InventoryHooks.policy(inv,1);
        int expected=s==10?1:s==0||s==2?0:2;
        verify(locked==(allowed(s)?0:2) && sum==expected && me==0 && locked+other+sum+me==2+free(s)+network(s)
            && (allowed(s)||policy!=null&&!policy.allow(1,Policy.Action.CRAFT)),
            "terminal step="+s+" locked="+locked+" free="+other+" grid="+sum+" ME="+me);
        if(s==8)verify(store.get(AEItemKey.of(new ItemStack(Blocks.field_150346_d)))==3,"full bag grid refund to ME");
    }
}
