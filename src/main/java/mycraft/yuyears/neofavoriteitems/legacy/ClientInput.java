package mycraft.yuyears.neofavoriteitems.legacy;

import static mycraft.yuyears.neofavoriteitems.legacy.Nfi.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.client.settings.*;
import net.minecraft.inventory.Slot;
import net.minecraftforge.fml.common.eventhandler.Event;
import org.lwjgl.input.Mouse;

final class ClientInput {
    private final Nfi owner;
    ClientInput(Nfi owner){this.owner=owner;}
    private GuiContainer gesture;
    private int swallowed;
    boolean capturingMouse() {
        return gesture != null && gesture == Minecraft.getMinecraft().currentScreen;
    }
    private void swallow(Event e,int button,boolean down){
        if(down && button>=0 && button<=2)swallowed|=1<<button;
        owner.deny(e);
    }
    private final java.util.Set<Integer> visited=new java.util.HashSet<>();
    private boolean adding;
    private int pending=-1;
    void paint(Slot s) {
        int i=owner.ender.resolve(s);
        if(i<0 || !visited.add(i))return;
        if(adding && !(rules().general.lockEmptySlots&&!rules().general.autoUnlockEmptySlots) && !s.getHasStack())return;
        owner.set(i,adding);
    }
    void pointer(Event e,GuiContainer g,int x,int y,int button,boolean down,
                 boolean marking,boolean bypassing,boolean space,boolean shift){
        if(button>=0 && button<=2){
            int bit=1<<button;
            boolean suppressed=(swallowed&bit)!=0;
            swallowed&=~bit;
            if(!down && suppressed){if(button==0)gesture=null;e.setCanceled(true);return;}
        }
        if(gesture==g && button==0 && !down){gesture=null;e.setCanceled(true);return;}
        owner.ender.prepare(g,owner.favorites);
        owner.sync();
        if(rules().lockBehavior.preventQuickMove && !bypassing && (down || Mouse.getEventDWheel()!=0)
                && owner.ender.batch(x,y,owner.favorites,shift)){
            swallow(e,button,down);return;
        }
        Slot s=locate(g,x,y);
        int i=owner.ender.resolve(s);
        if(down&&button==1&&marking&&i>=0&&i<41&&owner.favorites.locked(i)){
            e.setCanceled(true);
            if(Minecraft.getMinecraft().player.inventory.getItemStack().isEmpty())pending=i;
            return;
        }
        if(gesture==g && button==-1 && Mouse.isButtonDown(0)){
            if(marking)paint(s);
            e.setCanceled(true);return;
        }
        if(button==0 && down && marking && i>=0){
            swallowed|=1;gesture=g;visited.clear();adding=!owner.favorites.locked(i);
            paint(s);e.setCanceled(true);return;
        }
        if(bypassing)return;
        if(space&&(button==0||button==1&&Batch.supergiant(g.inventorySlots))&&!marking&&Batch.playerSlot(g.inventorySlots,s)&&Batch.enabled(g)){
            if(Batch.nativeRegion(g.inventorySlots)){
                if(owner.favorites.any()&&Batch.supergiant(g.inventorySlots)){
                    if(down&&!Batch.sendSupergiantRegion(g,s))return;
                    if(down)swallowed|=1<<button;
                    e.setCanceled(true);
                }
                return;
            }
            if(ClickGuard.region(owner,g.inventorySlots,s)){
                if(down&&!Policy.client.strict())Batch.enqueue(owner,g,s);
                else if(down)Audit.log("严格模式阻止单端整区转移",false);
                e.setCanceled(true);if(down)swallowed|=1<<button;
                return;
            }
        }
        // External and virtual slots must reach the original GUI: it owns the
        // item key/serial, cursor semantics and the correct network action.
        if(space&&(button==0||button==1)&&!marking&&i<0&&Batch.enabled(g)&&Batch.inbound(g.inventorySlots))return;
        // BogoSorter handles the GUI event after NFI. Its paired shortcut
        // filters source and destination lists; a vanilla click is still
        // checked by ClickGuard if BogoSorter declines the gesture.
        if(space&&button==0&&!marking&&ClickGuard.bogoRegion(g,s))return;
        if(button==2&&!PlayerSlots.socket(i)&&owner.sorting.available()&&(Batch.paired()||BogoClient.smart(owner.favorites)&&!owner.favorites.locked(i))&&!(g instanceof net.minecraft.client.gui.inventory.GuiContainerCreative))return;
        boolean click=button>=0 && button<=2;
        boolean dragging=button==-1 && (Mouse.isButtonDown(0)||Mouse.isButtonDown(1));
        if(dragging && ((swallowed&1)!=0 && Mouse.isButtonDown(0) ||
                         (swallowed&2)!=0 && Mouse.isButtonDown(1))){e.setCanceled(true);return;}
        Minecraft game=Minecraft.getMinecraft();
        boolean wheel=Mouse.getEventDWheel()!=0;
        net.minecraft.inventory.ClickType kind=(shift||wheel)?net.minecraft.inventory.ClickType.QUICK_MOVE:dragging?net.minecraft.inventory.ClickType.QUICK_CRAFT:net.minecraft.inventory.ClickType.PICKUP;
        boolean protectedAction=owner.favorites.locked(i)&&(PlayerSlots.socket(i)||Policy.client.block(rules(),i,s,kind,button,game.player.inventory.getItemStack(),Entry.remote&&!game.isIntegratedServerRunning()));
        if((click||dragging||wheel)&&(protectedAction||space&&rules().lockBehavior.preventQuickMove&&ClickGuard.blockRegion(owner,g.inventorySlots,s))){
            if(click && !down)cancelDrag(g);
            Audit.log("玩家格 #"+i+" · "+kind+" · "+g.getClass().getName(),false);
            swallow(e,button,down);return;
        }
        if(down && button>=0 && blocksKey(button-100,i))swallow(e,button,true);
    }
    // A press in an unlocked slot can finish on a protected one.
    private static void cancelDrag(GuiContainer g){
        try{
            java.lang.reflect.Field drag=field(GuiContainer.class,"field_147007_t","dragSplitting");
            drag.setAccessible(true);
            drag.setBoolean(g,false);
            java.lang.reflect.Field slots=field(GuiContainer.class,"field_147008_s","dragSplittingSlots");
            slots.setAccessible(true);
            ((java.util.Set<?>)slots.get(g)).clear();
        }catch(ReflectiveOperationException|RuntimeException ignored){}
    }
    private boolean denies(int i,Policy.Action a,boolean base){
        return owner.favorites.locked(i)&&Policy.client.denies(i,a,base,online());
    }
    private boolean denyDrop(int i){
        return denies(i,net.minecraft.client.gui.GuiScreen.isCtrlKeyDown()?Policy.Action.THROW:Policy.Action.DROP,rules().lockBehavior.preventDrop);
    }
    private boolean denySwap(int i,int j,Policy.Action a){
        boolean base=rules().lockBehavior.preventSwap;
        return denies(i,a,base)||denies(j,a,base);
    }
    boolean blocksKey(int code,int i) {
        if(code==0)return false;
        GameSettings gs=Minecraft.getMinecraft().gameSettings;
        if(code==gs.keyBindDrop.getKeyCode() && denyDrop(i))return true;

        if(code==gs.keyBindSwapHands.getKeyCode() && denySwap(i,40,Policy.Action.OFF))return true;
        for(int j=0;j<9;j++)if(code==gs.keyBindsHotbar[j].getKeyCode() && denySwap(i,j,Policy.Action.SWAP))return true;
        return false;
    }
    // Consume only the action's pending presses, leaving other bindings on the same key intact.
    void guardWorld() {
        Minecraft mc=Minecraft.getMinecraft();
        if(mc.player==null || mc.currentScreen!=null || bypassHeld())return;
        int active=mc.player.inventory.currentItem;
        if(denyDrop(active))consume(mc.gameSettings.keyBindDrop);
        if(denySwap(active,40,Policy.Action.OFF))consume(mc.gameSettings.keyBindSwapHands);
    }
    void consume(KeyBinding key) {
        while(key.isPressed())owner.deny(null);
    }
    void reset(){gesture=null;swallowed=0;pending=-1;visited.clear();}
    void start(Minecraft mc){
        if(gesture!=null && (gesture!=mc.currentScreen || !Mouse.isButtonDown(0)))gesture=null;
    }
    void end(Minecraft mc){
        if(pending>=0){
            int chosen=pending;pending=-1;
            if(mc.player!=null&&mc.currentScreen instanceof GuiContainer){
                mc.player.closeScreen();
                mc.displayGuiScreen(new mycraft.yuyears.neofavoriteitems.client.NeoFavoriteItemsConfigScreen(chosen));
            }
        }
    }
}
