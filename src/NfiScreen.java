package mycraft.yuyears.neofavoriteitems.client.ui;
import mycraft.yuyears.neofavoriteitems.Compat;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.renderer.GlStateManager;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;

/** Converts the 1.12 GuiScreen input hooks into ordered events for NFI widgets. */
public abstract class NfiScreen extends GuiScreen {
    protected final String title;
    protected int width,height;
    protected net.minecraft.client.Minecraft mc;
    protected net.minecraft.client.gui.FontRenderer fontRenderer;
    private final List<NfiWidget> widgets = new ArrayList<>();
    private final NfiGraphics graphics = new NfiGraphics(0, 0);
    private NfiWidget focused;
    private double lastX, lastY;
    private boolean wasRepeating;

    protected NfiScreen(String title) {
        this.title = title;
        wasRepeating = Keyboard.areRepeatEventsEnabled();
    }

    @Override
    public void func_73866_w_() {
        width=field_146294_l; height=field_146295_m; mc=field_146297_k; fontRenderer=field_146289_q; Keyboard.enableRepeatEvents(true);
        clearWidgets();
        init();
    }

    protected abstract void init();
    public abstract void onClose();

    @Override
    public void func_146281_b() {
        Keyboard.enableRepeatEvents(wasRepeating);
        clearWidgets();
    }

    @Override
    public boolean func_73868_f() { return false; }

    protected void clearWidgets() {
        setFocused(null);
        widgets.clear();
    }

    protected <W extends NfiWidget> W addRenderableWidget(W widget) {
        if (!widgets.contains(widget)) widgets.add(widget);
        return widget;
    }

    protected void setFocused(NfiWidget widget) {
        if (focused == widget) return;
        if (focused != null) focused.setFocused(false);
        focused = widget;
        if (widget != null) widget.setFocused(true);
    }

    @Override
    public final void func_73863_a(int mouseX, int mouseY, float delta) {
        GlStateManager.func_179140_f();
        GlStateManager.func_179097_i();
        GlStateManager.func_179131_c(1, 1, 1, 1);
        graphics.tooltip(null);
        try {
            render(graphics, mouseX, mouseY, delta);
            String tooltip = graphics.tooltip();
            if (tooltip != null && !tooltip.isEmpty()) {
                func_146283_a(fontRenderer.func_78271_c(tooltip, Math.min(240, width - 20)), mouseX, mouseY);
            }
        } finally {
            graphics.endClipping();
            GlStateManager.func_179131_c(1, 1, 1, 1);
            GlStateManager.func_179126_j();
        }
    }

    public void render(NfiGraphics graphics, int mouseX, int mouseY, float delta) {
        for (NfiWidget widget : widgets) widget.render(graphics, mouseX, mouseY, delta);
    }

    @Override
    protected final void func_73864_a(int x, int y, int button) {
        lastX = x;
        lastY = y;
        mouseClicked((double) x, y, button);
    }

    public boolean mouseClicked(double x, double y, int button) {
        for (int i = widgets.size() - 1; i >= 0; --i) {
            NfiWidget widget = widgets.get(i);
            if (widget.mouseClicked(x, y, button)) {
                if (mc.field_71462_r == this) setFocused(widget);
                return true;
            }
        }
        return false;
    }

    @Override
    protected final void func_146286_b(int x, int y, int button) {
        mouseReleased((double) x, y, button);
    }

    public boolean mouseReleased(double x, double y, int button) {
        return focused != null && focused.mouseReleased(x, y, button);
    }

    @Override
    protected final void func_146273_a(int x, int y, int button, long elapsed) {
        mouseDragged(x, y, button, x - lastX, y - lastY);
        lastX = x;
        lastY = y;
    }

    public boolean mouseDragged(double x, double y, int button, double dx, double dy) {
        return focused != null && focused.isActive() && focused.mouseDragged(x, y, button, dx, dy);
    }

    @Override
    public void func_146274_d()  {
        super.func_146274_d();
        int wheel = Mouse.getEventDWheel();
        if (wheel != 0) {
            double x = Mouse.getEventX() * width / (double) mc.field_71443_c;
            double y = height - Mouse.getEventY() * height / (double) mc.field_71440_d - 1;
            mouseScrolled(x, y, 0, Math.signum(wheel));
        }
    }

    public boolean mouseScrolled(double x, double y, double horizontal, double vertical) { return false; }

    @Override
    protected final void func_73869_a(char character, int key) {
        keyPressed(key, character);
    }

    public boolean keyPressed(int key, char character) {
        if (key == Keyboard.KEY_ESCAPE) {
            onClose();
            return true;
        }
        if (key == Keyboard.KEY_TAB && !widgets.isEmpty()) {
            int current = widgets.indexOf(focused);
            int step = func_146272_n() ? -1 : 1;
            for (int n = 0; n < widgets.size(); n++) {
                current = Math.floorMod(current + step, widgets.size());
                if (widgets.get(current).isActive()) {
                    setFocused(widgets.get(current));
                    break;
                }
            }
            return true;
        }
        return focused != null && focused.isActive() && focused.keyTyped(character, key);
    }
}
