package mycraft.yuyears.neofavoriteitems.legacy;
import mycraft.yuyears.neofavoriteitems.*;
import mycraft.yuyears.neofavoriteitems.render.*;
import mycraft.yuyears.neofavoriteitems.render.pipeline.*;
import mycraft.yuyears.neofavoriteitems.domain.LogicalSlotIndex;
import mycraft.yuyears.neofavoriteitems.client.ui.NfiGraphics;
import static net.minecraft.client.renderer.GlStateManager.*;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL14;

final class Markers implements AutoCloseable {
    private final boolean light=GL11.glIsEnabled(GL11.GL_LIGHTING), depth=GL11.glIsEnabled(GL11.GL_DEPTH_TEST), blend=GL11.glIsEnabled(GL11.GL_BLEND),texture=GL11.glIsEnabled(GL11.GL_TEXTURE_2D);
    private final int src=GL11.glGetInteger(GL14.GL_BLEND_SRC_RGB),dst=GL11.glGetInteger(GL14.GL_BLEND_DST_RGB),sa=GL11.glGetInteger(GL14.GL_BLEND_SRC_ALPHA),da=GL11.glGetInteger(GL14.GL_BLEND_DST_ALPHA);
    Markers(){this(0,0);}
    Markers(int left,int top){graphics=new NfiGraphics(left,top);
        disableLighting();disableDepth();enableBlend();enableTexture2D();
        tryBlendFuncSeparate(770,771,1,0);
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
        graphics.endClipping();color(1,1,1,1);tryBlendFuncSeparate(src,dst,sa,da);
        if(!blend)disableBlend();if(depth)enableDepth();if(light)enableLighting();if(!texture)disableTexture2D();
    }
}
