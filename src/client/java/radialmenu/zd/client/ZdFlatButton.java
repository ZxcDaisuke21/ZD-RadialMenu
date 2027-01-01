package radialmenu.zd.client;

import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.text.Text;

public class ZdFlatButton {
    public final String label;
    public final int x, y, w, h;
    private final Runnable action;
    private final boolean recordHistory;

    public ZdFlatButton(String label, int x, int y, int w, int h, Runnable action) {
        this(label, x, y, w, h, action, true);
    }

    public ZdFlatButton(String label, int x, int y, int w, int h, Runnable action, boolean recordHistory) {
        this.label = label;
        this.x = x;
        this.y = y;
        this.w = w;
        this.h = h;
        this.action = action;
        this.recordHistory = recordHistory;
    }

    public boolean contains(double mx, double my) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    public void click() {
        if (action != null) {
            if (recordHistory) SectorConfig.recordHistory();
            action.run();
        }
    }

    public void render(DrawContext context, TextRenderer tr, int mouseX, int mouseY) {
        boolean hover = contains(mouseX, mouseY);
        int fill = hover ? 0xC0222222 : 0x98141414;
        int border = hover ? 0xFFFFFFFF : 0xFFB8B8B8;
        context.fill(x, y, x + w, y + h, fill);
        context.fill(x, y, x + w, y + 1, border);
        context.fill(x, y + h - 1, x + w, y + h, border);
        context.fill(x, y, x + 1, y + h, border);
        context.fill(x + w - 1, y, x + w, y + h, border);
        String fitted = tr.trimToWidth(label, Math.max(0, w - 12));
        context.drawCenteredTextWithShadow(tr, Text.literal(fitted), x + w / 2,
                y + (h - 8) / 2, 0xFFFFFFFF);
    }
}
