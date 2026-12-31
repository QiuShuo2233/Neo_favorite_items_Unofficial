package mycraft.yuyears.neofavoriteitems.legacy;
import net.minecraft.client.gui.*;
import net.minecraft.client.resources.I18n;
import net.minecraft.client.settings.GameSettings;
import org.lwjgl.input.Keyboard;

final class OptionsScreen extends GuiScreen {
    final GuiScreen parent;
    final Nfi mod;
    final Settings s;
    OptionsScreen(Nfi mod,GuiScreen parent){this.mod=mod;this.parent=parent;s=mod.options;}
    String tr(String k,Object...args){return I18n.format("nfi."+k,args);}
    String title(int i){
        if(i==0)return tr("style")+"  "+tr("style"+s.style);
        if(i==7)return I18n.format("gui.done");
        boolean on=new boolean[]{false,s.guard,s.drop,s.empty,s.hud,s.sound,s.sync}[i];
        return tr("setting"+i)+"  "+tr(on?"on":"off");
    }
    public void initGui(){
        buttonList.clear();
        int w=Math.min(278,width-12),x=(width-w)/2,y=height/2-51;
        for(int i=0;i<8;i++){
            GuiButton b=new GuiButton(i,x+i%2*(w/2+2),y+i/2*24,w/2-2,20,title(i));
            if(i==6)b.enabled=mod.sorting.available() && mc.getIntegratedServer()!=null;
            buttonList.add(b);
        }
    }
    public void drawScreen(int mx,int my,float dt){
        drawDefaultBackground();
        int x=width/2,y=height/2;
        drawCenteredString(fontRenderer,tr("category")+"   /   1.12.2",x,y-87,0xFFFFCE72);
        drawCenteredString(fontRenderer,tr("help",GameSettings.getKeyDisplayString(mod.lock.getKeyCode()),GameSettings.getKeyDisplayString(mod.bypass.getKeyCode())),x,y-68,0xFFFFFF);
        super.drawScreen(mx,my,dt);
        try(Markers m=new Markers()){m.lock(x-70,y+54,s.style,false);m.preview(x-8,y+54,false);m.preview(x+52,y+54,true);}
        drawCenteredString(fontRenderer,tr("note"),x,y+80,0xAFBFC9);
    }
    protected void actionPerformed(GuiButton b){
        switch(b.id){
            case 0:s.style=(s.style+1)%5;break;
            case 1:s.guard=!s.guard;break;
            case 2:s.drop=!s.drop;break;
            case 3:s.empty=!s.empty;break;
            case 4:s.hud=!s.hud;break;
            case 5:s.sound=!s.sound;break;
            case 6:s.sync=!s.sync;break;
            case 7:mc.displayGuiScreen(parent);return;
        }
        b.displayString=title(b.id);s.save();
    }
    protected void keyTyped(char c,int k){if(k==Keyboard.KEY_ESCAPE || k==mod.settings.getKeyCode())mc.displayGuiScreen(parent);}
    public boolean doesGuiPauseGame(){return false;}
}
