package mycraft.yuyears.neofavoriteitems.legacy;

import net.minecraftforge.fml.common.*;
import net.minecraftforge.fml.common.event.*;
import net.minecraftforge.fml.common.eventhandler.*;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiMainMenu;
import net.minecraft.world.*;
import net.minecraft.inventory.*;
import net.minecraft.entity.player.*;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import ae2.api.config.Actionable;
import ae2.api.stacks.AEItemKey;
import ae2.core.definitions.AEItems;
import java.util.concurrent.TimeUnit;
import ae2.api.networking.crafting.*;
import ae2.api.networking.security.IActionSource;
import ae2.core.definitions.AEBlocks;
import ae2.api.crafting.PatternDetailsHelper;
@Mod(modid="wireless_test17",version="1",dependencies="required-after:neo_favorite_items;required-after:ae2")
public class WirelessSeventeen {
    int phase,t;
    ae2.parts.reporting.CraftingTerminalPart terminal;
    Nfi n;
    Minecraft m;
    @Mod.EventHandler public void init(FMLPostInitializationEvent e){
        n=ClickGuard.active;
        MinecraftForge.EVENT_BUS.register(this);
    }
    void verify(boolean ok,String desc){
        if(!ok)throw new AssertionError(desc);
        System.out.println("CHECK OK "+desc);
    }
    void server(Runnable r)throws Exception{
        m.func_71401_C().func_152344_a(r).get(15,TimeUnit.SECONDS);
    }
    EntityPlayerMP player(){return m.func_71401_C().func_184103_al().func_181057_v().get(0);}
    ae2.tile.crafting.TileMolecularAssembler assembler;
    java.util.concurrent.Future<ICraftingPlan> job;
    AEItemKey target,material;
    ItemStack stack(int count){return new ItemStack(Blocks.field_150348_b,count);}
    void build(){
        var p=player();var w=p.field_70170_p;
        var b=p.func_180425_c().func_177982_a(3,1,0);
        w.func_180501_a(b,AEBlocks.CREATIVE_ENERGY_CELL.block().func_176223_P(),3);
        TerminalNine.access=b.func_177982_a(0,1,0);
        var point=AEBlocks.WIRELESS_ACCESS_POINT.block();
        w.func_180501_a(TerminalNine.access,point.getOrientationStrategy().setFacing(point.func_176223_P(),net.minecraft.util.EnumFacing.UP),3);
        var drive=b.func_177982_a(0,0,1);
        w.func_180501_a(drive,AEBlocks.DRIVE.block().func_176223_P(),3);
        ((ae2.tile.storage.TileDrive)w.func_175625_s(drive)).getInternalInventory().setItemDirect(0,AEItems.ITEM_CELL_1K.stack());
        w.func_180501_a(b.func_177982_a(0,0,-1),AEBlocks.CRAFTING_STORAGE_1K.block().func_176223_P(),3);
        var location=b.func_177982_a(1,0,0);
        w.func_180501_a(location,AEBlocks.PATTERN_PROVIDER.block().func_176223_P(),3);
        w.func_180501_a(b.func_177982_a(2,0,0),AEBlocks.MOLECULAR_ASSEMBLER.block().func_176223_P(),3);
        assembler=(ae2.tile.crafting.TileMolecularAssembler)w.func_175625_s(b.func_177982_a(2,0,0));
        var recipe=net.minecraft.item.crafting.CraftingManager.func_193373_a(new net.minecraft.util.ResourceLocation("minecraft:stone_pressure_plate"));
        var inputs=new ItemStack[9];java.util.Arrays.fill(inputs,ItemStack.field_190927_a);
        inputs[0]=stack(1);inputs[1]=stack(1);
        var out=recipe.func_77571_b().func_77946_l();
        material=AEItemKey.of(stack(1));target=AEItemKey.of(out);
        var pattern=PatternDetailsHelper.encodeCraftingPattern(recipe,inputs,out,false,false);
        verify(assembler.getPatternInventory().addItems(pattern).func_190926_b(),"assembler accepts crafting pattern");
        p.field_71071_by.func_70299_a(1,stack(2));
        p.func_71120_a(p.field_71069_bz);
    }
    void begin(){
        System.out.println("AUTO available="+assembler.getAvailablePatterns());
        var grid=assembler.getGrid();var craft=grid.getCraftingService();
        var src=IActionSource.ofPlayer(player());
        verify(!craft.getCpus().isEmpty(),"real crafting CPU");
        verify(!craft.getCraftingFor(target).isEmpty(),"real encoded pattern");
        verify(ServerLocks.state(player().field_71135_a).locked(1),"server lock");
        verify(grid.getStorageService().getInventory().insert(material,2,Actionable.MODULATE,src)==2,"two network inputs");
        var store=grid.getStorageService().getInventory();
        for(String id:new String[]{"iron_ingot","redstone"}){
            var item=net.minecraft.item.Item.func_111206_d("minecraft:"+id);
            store.insert(AEItemKey.of(new ItemStack(item)),id.equals("iron_ingot")?6:1,Actionable.MODULATE,src);
        }
        TerminalNine.radio(player(),true);
        player().field_71071_by.func_70299_a(10,ItemStack.field_190927_a);
        player().field_71071_by.func_70299_a(1,target.toStack(2));
        player().func_71120_a(player().field_71070_bA);
    }
    @SuppressWarnings({"unchecked","rawtypes"})
    void plus(){
        var who=m.field_71439_g;var menu=who.field_71070_bA;
        verify(menu instanceof ae2.container.me.items.ContainerWirelessCraftingTerm,"wireless menu");
        var registry=mezz.jei.Internal.getRuntime().getRecipeRegistry();
        mezz.jei.api.recipe.IRecipeCategory cat=registry.getRecipeCategory("minecraft.crafting");
        var recipe=net.minecraft.item.crafting.CraftingManager.func_193373_a(new net.minecraft.util.ResourceLocation("minecraft:detector_rail"));
        var wrapper=registry.getRecipeWrapper(recipe,"minecraft.crafting");
        var layout=mezz.jei.gui.recipes.RecipeLayout.create(0,cat,wrapper,null,0,0);
        var btn=layout.getRecipeTransferButton();
        System.setProperty("test.nfi.ctrl","true");
        try{
            btn.init(menu,who);
            verify(btn.field_146124_l,"HEI detector rail plus enabled");
            mezz.jei.transfer.RecipeTransferUtil.transferRecipe(menu,layout,who,false);
        }finally{System.clearProperty("test.nfi.ctrl");}
    }
    @SubscribeEvent public void tick(TickEvent.ClientTickEvent e){
        if(e.phase!=TickEvent.Phase.END)return;
        m=Minecraft.func_71410_x();
        try{
            if(phase==0&&m.field_71462_r instanceof GuiMainMenu&&++t>20){
                phase=1;t=0;
                m.func_71371_a("Auto13-"+System.currentTimeMillis(),"Auto13",new WorldSettings(12,GameType.CREATIVE,false,false,WorldType.field_77138_c));
            }else if(phase==1&&m.field_71439_g!=null&&m.field_71441_e!=null){
                ++t;
                if(t==50){m.func_147108_a(null);server(this::build);}
                if(t==70)n.set(1,true);
                if(t==135)server(this::begin);
                if(t==155)n.set(1,true);
                if(t==195)plus();
                if(t==245){
                    var c=m.field_71439_g.field_71070_bA;
                    verify(c instanceof ae2.container.implementations.ContainerCraftConfirm,"confirm menu "+c.getClass());
                    var confirm=(ae2.container.implementations.ContainerCraftConfirm)c;
                    verify(confirm.getPlan()!=null,"CPU plan from HEI");
                    confirm.startJob();
                }
                if(t==410){
                    server(()->{
                        var items=assembler.getGrid().getStorageService().getInventory().getAvailableStacks();
                        var menu=TerminalNine.menu(player());
                        var center=menu.getCraftingMatrix().getStackInSlot(4);
                        verify(items.get(material)==0 && items.get(target)==0 && target.matches(center) && center.func_190916_E()==1,
                            "CPU returned plate to wireless grid center="+center+" ME stone="+items.get(material));
                        var held=player().field_71071_by.func_70301_a(1);
                        verify(held.func_190916_E()==2&&target.matches(held),"locked stack intact");
                    });
                    verify(n.favorites.locked(1)&&target.matches(m.field_71439_g.field_71071_by.func_70301_a(1))&&m.field_71439_g.field_71071_by.func_70301_a(1).func_190916_E()==2,"client lock intact");
                    System.out.println("CHECK DONE");phase=2;m.func_71400_g();
                }
            }
        }catch(Throwable x){System.out.println("CHECK FAIL");x.printStackTrace();phase=2;m.func_71400_g();}
    }
}
