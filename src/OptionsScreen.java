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
    String tr(String k,Object...args){return I18n.func_135052_a("nfi."+k,args);}
    String title(int i){
        if(i==0)return tr("style")+"  "+tr("style"+s.style);
        if(i==7)return I18n.func_135052_a("gui.done");
        boolean on=new boolean[]{false,s.guard,s.drop,s.empty,s.hud,s.sound,s.sync}[i];
        return tr("setting"+i)+"  "+tr(on?"on":"off");
    }
    public void func_73866_w_(){
        field_146292_n.clear();
        int w=Math.min(278,field_146294_l-12),x=(field_146294_l-w)/2,y=field_146295_m/2-51;
        for(int i=0;i<8;i++){
            GuiButton b=new GuiButton(i,x+i%2*(w/2+2),y+i/2*24,w/2-2,20,title(i));
            if(i==6)b.field_146124_l=mod.sorting.available() && field_146297_k.func_71401_C()!=null;
            field_146292_n.add(b);
        }
    }
    public void func_73863_a(int mx,int my,float dt){
        func_146276_q_();
        int x=field_146294_l/2,y=field_146295_m/2;
        func_73732_a(field_146289_q,tr("category")+"   /   1.12.2",x,y-87,0xFFFFCE72);
        func_73732_a(field_146289_q,tr("help",GameSettings.func_74298_c(mod.lock.func_151463_i()),GameSettings.func_74298_c(mod.bypass.func_151463_i())),x,y-68,0xFFFFFF);
        super.func_73863_a(mx,my,dt);
        try(Markers m=new Markers()){m.lock(x-70,y+54,s.style,false);m.preview(x-8,y+54,false);m.preview(x+52,y+54,true);}
        func_73732_a(field_146289_q,tr("note"),x,y+80,0xAFBFC9);
    }
    protected void func_146284_a(GuiButton b){
        switch(b.field_146127_k){
            case 0:s.style=(s.style+1)%5;break;
            case 1:s.guard=!s.guard;break;
            case 2:s.drop=!s.drop;break;
            case 3:s.empty=!s.empty;break;
            case 4:s.hud=!s.hud;break;
            case 5:s.sound=!s.sound;break;
            case 6:s.sync=!s.sync;break;
            case 7:field_146297_k.func_147108_a(parent);return;
        }
        b.field_146126_j=title(b.field_146127_k);s.save();
    }
    protected void func_73869_a(char c,int k){if(k==Keyboard.KEY_ESCAPE || k==mod.settings.func_151463_i())field_146297_k.func_147108_a(parent);}
    public boolean func_73868_f(){return false;}
}
