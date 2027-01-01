package radialmenu.zd.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.text.Text;

public final class SidePanels {
    private static final int PANEL_BG = 0xC0101418;
    private static final int BAR_BACK = 0x50303030;
    private static final int COL_TEXT = 0xFFF0F0F0;
    private static final int HUNGER_COLOR = 0xFFC88A3C;

    private static final int PANEL_W = 118;
    private static final int BAR_H = 4;
    private static final int MARGIN = 8;

    private SidePanels() {
    }

    public static void render(DrawContext ctx, MinecraftClient mc, TextRenderer tr,
                              int screenW, int screenH) {
        if (!SectorConfig.panelsEnabled) return;
        if (mc == null || mc.player == null || mc.world == null) return;
        if (screenW <= 0 || screenH <= 0) return;

        MenuSkin skin = MenuSkin.current();
        boolean smooth = SectorConfig.smoothUI;
        boolean segmented = skin == MenuSkin.DONUT || skin == MenuSkin.PIXEL;
        int accent = skin.accentColor();

        int y0 = Math.max(4, screenH / 2 - 46);

        if (screenW < 260) {
            int x = Math.max(MARGIN, (screenW - PANEL_W) / 2);
            renderStatusPanelAt(ctx, mc, tr, x, y0, accent, smooth, segmented);
            return;
        }

        renderStatusPanelAt(ctx, mc, tr, MARGIN, y0, accent, smooth, segmented);
        renderTimePanel(ctx, mc, tr, screenW, y0, accent, smooth, segmented);
    }

    private static void renderStatusPanelAt(DrawContext ctx, MinecraftClient mc, TextRenderer tr,
                                            int x, int y0, int accent,
                                            boolean smooth, boolean segmented) {
        int h = 52;
        panelBg(ctx, x, y0, x + PANEL_W, y0 + h, smooth);

        int tx = x + 6;
        int ty = y0 + 5;
        int barW = PANEL_W - 12;

        ctx.drawTextWithShadow(tr, Text.translatable("zd.panel.health"), tx, ty, COL_TEXT);
        double hp = mc.player.getHealth() / Math.max(1.0, mc.player.getMaxHealth());
        bar(ctx, tx, ty + 11, barW, BAR_H, hp, accent, smooth, segmented);

        ctx.drawTextWithShadow(tr, Text.translatable("zd.panel.hunger"), tx, ty + 24, COL_TEXT);
        double food = mc.player.getHungerManager().getFoodLevel() / 20.0;
        bar(ctx, tx, ty + 35, barW, BAR_H, food, HUNGER_COLOR, smooth, segmented);
    }

    private static void renderTimePanel(DrawContext ctx, MinecraftClient mc, TextRenderer tr,
                                        int screenW, int y0, int accent,
                                        boolean smooth, boolean segmented) {
        int x = screenW - PANEL_W - MARGIN;
        if (x < MARGIN + PANEL_W + 4) return;
        int h = 30;
        panelBg(ctx, x, y0, x + PANEL_W, y0 + h, smooth);

        int tx = x + 6;
        int ty = y0 + 4;

        long t = mc.world.getTimeOfDay() % 24000L;
        int hours = (int) ((t / 1000L + 6) % 24);
        int minutes = (int) ((t % 1000L) * 60 / 1000);
        String time = String.format("%02d:%02d", hours, minutes);

        ctx.drawTextWithShadow(tr, Text.translatable("zd.panel.time"), tx, ty, COL_TEXT);
        ctx.drawTextWithShadow(tr, time, x + PANEL_W - 6 - tr.getWidth(time), ty, accent);
    }

    private static void panelBg(DrawContext ctx, int x0, int y0, int x1, int y1, boolean smooth) {
        if (smooth) {
            SmoothGfx.roundedRect(ctx, x0, y0, x1, y1, 6, PANEL_BG);
        } else {
            ctx.fill(x0, y0, x1, y1, PANEL_BG);
        }
    }

    private static void bar(DrawContext ctx, int x, int y, int w, int h, double frac,
                            int color, boolean smooth, boolean segmented) {
        frac = Math.max(0, Math.min(1, frac));
        if (segmented) {
            int cells = 10;
            int gap = 2;
            int cw = (w - gap * (cells - 1)) / cells;
            int filled = (int) Math.round(frac * cells);
            for (int i = 0; i < cells; i++) {
                int cx0 = x + i * (cw + gap);
                ctx.fill(cx0, y, cx0 + cw, y + h, i < filled ? color : BAR_BACK);
            }
        } else if (smooth) {
            SmoothGfx.roundedRect(ctx, x, y, x + w, y + h, 2, BAR_BACK);
            if (frac > 0.02) {
                SmoothGfx.roundedRect(ctx, x, y, x + (int) (w * frac), y + h, 2, color);
            }
        } else {
            ctx.fill(x, y, x + w, y + h, BAR_BACK);
            if (frac > 0) {
                ctx.fill(x, y, x + (int) (w * frac), y + h, color);
            }
        }
    }
}