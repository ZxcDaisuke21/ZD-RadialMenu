package radialmenu.zd.client;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.input.CharInput;
import net.minecraft.client.input.KeyInput;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

/** Lightweight text field used by the mod's custom editor screens. */
public class ZdTextField {
    private final int x, y, w, h;
    private final int maxLen;
    private String text = "";
    private boolean focused;
    private Runnable onEnter;
    private int scrollPixels;

    public ZdTextField(int x, int y, int w, int h, int maxLen) {
        this.x = x;
        this.y = y;
        this.w = Math.max(8, w);
        this.h = Math.max(8, h);
        this.maxLen = Math.max(1, maxLen);
    }

    public void setText(String s) {
        String value = s == null ? "" : s;
        int count = value.codePointCount(0, value.length());
        if (count > maxLen) value = value.substring(0, value.offsetByCodePoints(0, maxLen));
        text = value;
        scrollPixels = 0;
    }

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

        var font = RadialMenuEditorScreen.font();
        String shown = text;
        boolean blink = focused && (System.currentTimeMillis() / 500) % 2 == 0;
        int available = w - 12;
        int fullWidth = font.getWidth(shown);
        if (fullWidth - scrollPixels > available) scrollPixels = fullWidth - available;
        if (fullWidth - scrollPixels < 0) scrollPixels = 0;
        String visible = shown;
        if (scrollPixels > 0) {
            int start = 0;
            while (start < shown.length() && font.getWidth(shown.substring(0, start)) < scrollPixels) {
                start += Character.charCount(shown.codePointAt(start));
            }
            visible = shown.substring(Math.min(start, shown.length()));
        }
        if (blink) visible += "_";
        ctx.enableScissor(x + 4, y + 1, x + w - 4, y + h - 1);
        ctx.drawTextWithShadow(font, Text.literal(visible), x + 5, y + (h - 8) / 2, 0xFFFFFFFF);
        ctx.disableScissor();
    }

    public boolean keyPressed(KeyInput input) {
        if (!focused) return false;
        int key = input.key();
        if (key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER) {
            if (onEnter != null) onEnter.run();
            return true;
        }
        if (key == GLFW.GLFW_KEY_BACKSPACE && !text.isEmpty()) {
            int end = text.length();
            text = text.substring(0, text.offsetByCodePoints(end, -1));
            return true;
        }
        if (key == GLFW.GLFW_KEY_DELETE && !text.isEmpty()) {
            text = "";
            scrollPixels = 0;
            return true;
        }
        return false;
    }

    /** Accept actual Unicode input from the game's character-input pipeline. */
    public boolean charTyped(CharInput input) {
        if (!focused) return false;
        int codePoint = input.codepoint();
        if (!Character.isValidCodePoint(codePoint) || Character.isISOControl(codePoint)) return false;
        if (text.codePointCount(0, text.length()) >= maxLen) return false;
        text += new String(Character.toChars(codePoint));
        return true;
    }
}
