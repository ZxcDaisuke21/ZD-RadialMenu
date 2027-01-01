package radialmenu.zd.client;

import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.List;

public final class ZdTip {
    private static final int BG = 0xF0101418;
    private static final int BORDER = 0xFF505868;
    private static final int TEXT = 0xFFE8E8E8;
    private static final int MAX_W = 220;
    private static final int PAD = 5;
    private static final int GAP = 4;

    private ZdTip() {
    }

    public static void render(DrawContext ctx, TextRenderer tr, int mouseX, int mouseY,
                              List<ZdFlatButton> buttons, List<int[]> rects, List<String> tips,
                              int screenW, int screenH) {
        if (buttons == null || rects == null || tips == null) return;
        int n = Math.min(tips.size(), Math.min(rects.size(), buttons.size()));
        for (int i = 0; i < n; i++) {
            String tip = tips.get(i);
            if (tip == null) continue;
            int[] r = rects.get(i);
            if (mouseX >= r[0] && mouseX < r[0] + r[2] && mouseY >= r[1] && mouseY < r[1] + r[3]) {
                draw(ctx, tr, tip, r[0], r[1], r[2], r[3], screenW, screenH);
                return;
            }
        }
    }

    public static void draw(DrawContext ctx, TextRenderer tr, String key,
                            int bx, int by, int bw, int bh, int screenW, int screenH) {
        String raw = Text.translatable(key).getString();
        if (raw == null || raw.isEmpty() || raw.equals(key)) return;
        List<String> lines = wrap(tr, raw, MAX_W);
        int w = 0;
        for (String l : lines) w = Math.max(w, tr.getWidth(l));
        w += PAD * 2;
        int h = lines.size() * 10 + PAD * 2 - 2;
        int x = bx + bw / 2 - w / 2;
        x = Math.max(3, Math.min(screenW - w - 3, x));
        boolean above = by + bh / 2 > screenH / 2;
        int y = above ? by - h - GAP : by + bh + GAP;
        y = Math.max(2, Math.min(screenH - h - 2, y));

        ctx.fill(x, y, x + w, y + h, BG);
        ctx.fill(x, y, x + w, y + 1, BORDER);
        ctx.fill(x, y + h - 1, x + w, y + h, BORDER);
        ctx.fill(x, y, x + 1, y + h, BORDER);
        ctx.fill(x + w - 1, y, x + w, y + h, BORDER);

        for (int i = 0; i < lines.size(); i++) {
            ctx.drawText(tr, Text.literal(lines.get(i)), x + PAD, y + PAD + i * 10, TEXT, true);
        }
    }

    private static List<String> wrap(TextRenderer tr, String s, int maxW) {
        List<String> out = new ArrayList<>();
        for (String para : s.split("\n")) {
            String cur = "";
            for (String word : para.split(" ")) {
                String next = cur.isEmpty() ? word : cur + " " + word;
                if (tr.getWidth(next) > maxW && !cur.isEmpty()) {
                    out.add(cur);
                    cur = word;
                } else {
                    cur = next;
                }
            }
            out.add(cur);
        }
        return out;
    }
}
