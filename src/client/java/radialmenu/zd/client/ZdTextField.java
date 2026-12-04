package radialmenu.zd.client;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.input.KeyInput;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

public class ZdTextField {
    private final int x, y, w, h;
    private final int maxLen;
    private String text = "";
    private boolean focused;
    private Runnable onEnter;

    public ZdTextField(int x, int y, int w, int h, int maxLen) {
        this.x = x;
        this.y = y;
        this.w = w;
        this.h = h;
        this.maxLen = maxLen;
    }

    public void setText(String s) { text = s == null ? "" : s; }
    public String getText() { return text.trim(); }
    public boolean isFocused() { return focused; }
    public void setFocused(boolean f) { focused = f; }
    public void onEnter(Runnable r) { onEnter = r; }

    public boolean contains(double mx, double my) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    public void render(DrawContext ctx, int mouseX, int mouseY) {
        ctx.fill(x, y, x + w, y + h, 0xFF101418);
        int border = focused ? 0xFF7FBFFF : 0xFF606060;
        ctx.fill(x, y, x + w, y + 1, border);
        ctx.fill(x, y + h - 1, x + w, y + h, border);
        ctx.fill(x, y, x + 1, y + h, border);
        ctx.fill(x + w - 1, y, x + w, y + h, border);

        boolean blink = focused && (System.currentTimeMillis() / 500) % 2 == 0;
        String shown = text + (blink ? "_" : "");
        ctx.drawTextWithShadow(RadialMenuEditorScreen.font(), Text.literal(shown),
                x + 5, y + (h - 8) / 2, 0xFFFFFFFF);
    }


    public boolean keyPressed(KeyInput input) {
        if (!focused) return false;
        int key = keyOf(input);
        if (key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER) {
            if (onEnter != null) onEnter.run();
            return true;
        }
        if (key == GLFW.GLFW_KEY_BACKSPACE && !text.isEmpty()) {
            text = text.substring(0, text.length() - 1);
            return true;
        }
        char ch = charFromKey(key);
        if (ch != 0 && text.length() < maxLen) {
            text += ch;
            return true;
        }
        return false;
    }


    private static int keyOf(KeyInput input) {
        return input.key();
    }


    private static char charFromKey(int key) {
        if (key >= GLFW.GLFW_KEY_A && key <= GLFW.GLFW_KEY_Z) return (char) ('a' + (key - GLFW.GLFW_KEY_A));
        if (key >= GLFW.GLFW_KEY_0 && key <= GLFW.GLFW_KEY_9) return (char) ('0' + (key - GLFW.GLFW_KEY_0));
        switch (key) {
            case GLFW.GLFW_KEY_SPACE: return ' ';
            case GLFW.GLFW_KEY_MINUS: return '-';
            case GLFW.GLFW_KEY_PERIOD: return '.';
            case GLFW.GLFW_KEY_COMMA: return ',';
            default: return 0;
        }
    }
}
