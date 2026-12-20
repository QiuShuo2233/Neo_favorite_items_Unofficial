package mycraft.yuyears.neofavoriteitems.legacy;
import net.minecraft.client.Minecraft;
import mycraft.yuyears.neofavoriteitems.*;
import mycraft.yuyears.neofavoriteitems.render.*;
import mycraft.yuyears.neofavoriteitems.render.pipeline.*;
import mycraft.yuyears.neofavoriteitems.domain.LogicalSlotIndex;
import mycraft.yuyears.neofavoriteitems.client.ui.NfiGraphics;
import net.minecraft.client.gui.Gui;
import net.minecraft.util.ResourceLocation;
import static net.minecraft.client.renderer.GlStateManager.*;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL14;

final class Markers implements AutoCloseable {
    private static final ResourceLocation[] ICONS={icon("heart"),icon("lock"),icon("star"),icon("mark"),icon("brackets"),icon("border")};
    private static ResourceLocation icon(String s){return new ResourceLocation(Nfi.ID,"textures/"+s+".png");}
    private final boolean light=GL11.glIsEnabled(GL11.GL_LIGHTING), depth=GL11.glIsEnabled(GL11.GL_DEPTH_TEST), blend=GL11.glIsEnabled(GL11.GL_BLEND),texture=GL11.glIsEnabled(GL11.GL_TEXTURE_2D);
    private final int src=GL11.glGetInteger(GL14.GL_BLEND_SRC_RGB),dst=GL11.glGetInteger(GL14.GL_BLEND_DST_RGB),sa=GL11.glGetInteger(GL14.GL_BLEND_SRC_ALPHA),da=GL11.glGetInteger(GL14.GL_BLEND_DST_ALPHA);
    private int last=-1;
    Markers(){this(0,0);}
    Markers(int left,int top){graphics=new NfiGraphics(left,top);
        func_179140_f();func_179097_i();func_179147_l();func_179098_w();
        func_179120_a(770,771,1,0);
    }

    static final OverlayProfileCompiler compiler=new OverlayProfileCompiler();
    static final OverlayDrawEngine engine=new OverlayDrawEngine();
    final NfiGraphics graphics;
    void draw(int x,int y,OverlayMode mode){
        ConfigManager cfg=ConfigManager.getInstance();
        engine.renderOne(graphics,SlotRenderTarget.standard(LogicalSlotIndex.of(0),true,x,y),compiler.resolve(cfg.getConfig().overlay,mode,cfg.getRevision()));
    }
    void preview(int x,int y,boolean locked){draw(x,y,locked?OverlayMode.UNLOCKABLE:OverlayMode.LOCKABLE);}
    void lock(int x,int y,int style,boolean skip){draw(x,y,skip?OverlayMode.BYPASS_LOCKED:OverlayMode.LOCKED);}
    public void close(){
        graphics.endClipping();func_179131_c(1,1,1,1);func_179120_a(src,dst,sa,da);
        if(!blend)func_179084_k();if(depth)func_179126_j();if(light)func_179145_e();if(!texture)func_179090_x();
    }
}
