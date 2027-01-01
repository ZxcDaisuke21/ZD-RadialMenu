package radialmenu.zd.client;

import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.List;

public class GradientSettingsScreen extends Screen {
    private static final int PANEL_W = 210;
    private static final int PANEL_X = 12;
    private static final int PREV_W = 280;
    private static final int CHIP_W = 26;
    private static final int SECTION_GAP = 26;
    private static final int VIEW_TOP = 34;
    private static final int VIEW_BOTTOM_PAD = 36;

    private static final int COL_HINT = 0xFFA0A0A0;
    private static final int COL_SECTOR = 0x60808080;

    private final Screen parent;
    private final List<ZdFlatButton> buttons = new ArrayList<>();
    private final List<int[]> btnRects = new ArrayList<>();
    private final List<String> tips = new ArrayList<>();

    private final boolean showWheel;
    private final boolean showContour;

    private int scroll = 0;
    private int maxScroll = 0;
    private int contentBottom = 0;

    private int wheelTop, wheelBottom;
    private int chipStartY, chipEndY;
    private int contourTop, contourBottom;
    private int chipCStartY, chipCEndY;
    private int glowTop, glowBottom;
    private int chipGlowY;

    private final int btnH = 20, gap = 4, capH = 14;

    public GradientSettingsScreen(Screen parent) {
        super(Text.translatable("zd.grad.title"));
        this.parent = parent;
        this.showWheel = MenuSkin.current() == MenuSkin.DONUT;
        this.showContour = MenuSkin.current() != MenuSkin.GTA;
        MenuSkin.markOpen();
    }

    private static String tr(String key, Object... args) {
        return Text.translatable(key, args).getString();
    }

    private static String on(boolean v) {
        return tr(v ? "zd.on" : "zd.off");
    }

    @Override
    public boolean shouldPause() {
        return false;
    }

    private void zdBtn(String label, int x, int y, int w, int h, Runnable action) {
        zdBtn(label, x, y, w, h, action, null);
    }

    private void zdBtn(String label, int x, int y, int w, int h, Runnable action, String tip) {
        int sy = y - scroll;
        if (sy < VIEW_TOP || sy + h > this.height - VIEW_BOTTOM_PAD) return;
        buttons.add(new ZdFlatButton(label, x, sy, w, h, action));
        btnRects.add(new int[]{x, sy, w, h});
        tips.add(tip);
    }

    private void rebuild() {
        this.clearChildren();
        this.init();
    }

    private static String hexLabel(int argb) {
        return argb == 0 ? tr("zd.picker.default") : String.format("#%06X", argb & 0xFFFFFF);
    }

    private static String qualityKey() {
        switch (SectorConfig.gradientQuality) {
            case 0: return "zd.gradq.low";
            case 2: return "zd.gradq.high";
            default: return "zd.gradq.standard";
        }
    }

    private static int cycleValue(int cur, int[] vals) {
        for (int i = 0; i < vals.length; i++) {
            if (vals[i] == cur) return vals[(i + 1) % vals.length];
        }
        return vals[0];
    }

    private void openStartPicker() {
        int cur = SectorConfig.gradientStart != 0 ? SectorConfig.gradientStart : 0xFF1A1A2E;
        this.client.setScreen(new ColorPickerScreen(this,
                tr("zd.grad.start_title"), cur, false, argb -> {
            SectorConfig.gradientStart = argb;
            SectorConfig.save();
            rebuild();
        }));
    }

    private void openEndPicker() {
        int cur = SectorConfig.gradientEnd != 0 ? SectorConfig.gradientEnd : 0xFF4A5AC8;
        this.client.setScreen(new ColorPickerScreen(this,
                tr("zd.grad.end_title"), cur, false, argb -> {
            SectorConfig.gradientEnd = argb;
            SectorConfig.save();
            rebuild();
        }));
    }

    private void openContourStartPicker() {
        int cur = SectorConfig.contourStart != 0 ? SectorConfig.contourStart : 0xFF7FBFFF;
        this.client.setScreen(new ColorPickerScreen(this,
                tr("zd.grad.contour_start_title"), cur, false, argb -> {
            SectorConfig.contourStart = argb;
            SectorConfig.save();
            rebuild();
        }));
    }

    private void openContourEndPicker() {
        int cur = SectorConfig.contourEnd != 0 ? SectorConfig.contourEnd : 0xFF3BC46B;
        this.client.setScreen(new ColorPickerScreen(this,
                tr("zd.grad.contour_end_title"), cur, false, argb -> {
            SectorConfig.contourEnd = argb;
            SectorConfig.save();
            rebuild();
        }));
    }

    private void openGlowPicker() {
        int cur = 0xFF000000 | (SectorConfig.glowColor & 0xFFFFFF);
        this.client.setScreen(new ColorPickerScreen(this,
                tr("zd.editor.glow_color_title"), cur, false, argb -> {
            SectorConfig.glowColor = argb & 0xFFFFFF;
            SectorConfig.save();
            rebuild();
        }));
    }

    @Override
    protected void init() {
        if (!ZdCommands.editorUnlocked()) {
            this.close();
            return;
        }
        buttons.clear();
        btnRects.clear();
        tips.clear();
        int x = PANEL_X;
        int w = PANEL_W;
        int y = 40;

        if (showWheel) {
            wheelTop = y - capH - 4;
            y += capH + 2;

            zdBtn(tr("zd.grad.start", hexLabel(SectorConfig.gradientStart)),
                    x, y, w - CHIP_W - 4, btnH, this::openStartPicker, "zd.grad.start.tip");
            chipStartY = y;
            y += btnH + gap;

            zdBtn(tr("zd.grad.end", hexLabel(SectorConfig.gradientEnd)),
                    x, y, w - CHIP_W - 4, btnH, this::openEndPicker, "zd.grad.end.tip");
            chipEndY = y;
            y += btnH + gap;

            zdBtn(tr("zd.grad.mode", tr("CIRCULAR".equals(SectorConfig.gradientMode)
                            ? "zd.grad.mode.circular" : "zd.grad.mode.radial")),
                    x, y, w, btnH, () -> {
                SectorConfig.gradientMode = "CIRCULAR".equals(SectorConfig.gradientMode)
                        ? "RADIAL" : "CIRCULAR";
                SectorConfig.save();
                rebuild();
            }, "zd.grad.mode.tip");
            y += btnH + gap;

            zdBtn(tr("zd.editor.grad_quality", tr(qualityKey())), x, y, w, btnH, () -> {
                SectorConfig.gradientQuality = (SectorConfig.gradientQuality + 1) % 3;
                SectorConfig.save();
                MenuSkin.invalidateGeometryCache();
                rebuild();
            }, "zd.editor.grad_quality.tip");
            y += btnH + gap;

            zdBtn(tr("zd.grad.reset"), x, y, w, btnH, () -> {
                SectorConfig.gradientStart = 0;
                SectorConfig.gradientEnd = 0;
                SectorConfig.gradientMode = "RADIAL";
                SectorConfig.save();
                rebuild();
            }, "zd.grad.reset.tip");
            y += btnH + gap;

            wheelBottom = y;
            y += SECTION_GAP;
        }

        if (showContour) {
            contourTop = y - capH - 4;
            y += capH + 2;

            zdBtn(tr("zd.grad.contour_on", on(SectorConfig.contourEnabled)),
                    x, y, w, btnH, () -> {
                SectorConfig.contourEnabled = !SectorConfig.contourEnabled;
                SectorConfig.save();
                rebuild();
            }, "zd.grad.contour_on.tip");
            y += btnH + gap;

            zdBtn(tr("zd.grad.contour_start", hexLabel(SectorConfig.contourStart)),
                    x, y, w - CHIP_W - 4, btnH, this::openContourStartPicker,
                    "zd.grad.contour_start.tip");
            chipCStartY = y;
            y += btnH + gap;

            zdBtn(tr("zd.grad.contour_end", hexLabel(SectorConfig.contourEnd)),
                    x, y, w - CHIP_W - 4, btnH, this::openContourEndPicker,
                    "zd.grad.contour_end.tip");
            chipCEndY = y;
            y += btnH + gap;

            zdBtn(tr("zd.grad.contour_reset"), x, y, w, btnH, () -> {
                SectorConfig.contourEnabled = false;
                SectorConfig.contourStart = 0;
                SectorConfig.contourEnd = 0;
                SectorConfig.save();
                rebuild();
            }, "zd.grad.contour_reset.tip");
            y += btnH + gap;

            contourBottom = y;
            y += SECTION_GAP;
        }

        glowTop = y - capH - 4;
        y += capH + 2;

        zdBtn(tr("zd.editor.glow", on(SectorConfig.glowEnabled)),
                x, y, w, btnH, () -> {
            SectorConfig.glowEnabled = !SectorConfig.glowEnabled;
            SectorConfig.save();
            rebuild();
        }, "zd.editor.glow.tip");
        y += btnH + gap;

        zdBtn(tr("zd.editor.glow_color", hexLabel(0xFF000000 | (SectorConfig.glowColor & 0xFFFFFF))),
                x, y, w - CHIP_W - 4, btnH, this::openGlowPicker, "zd.editor.glow_color.tip");
        chipGlowY = y;
        y += btnH + gap;

        zdBtn(tr("zd.editor.glow_intensity", SectorConfig.glowIntensity + "%"),
                x, y, w, btnH, () -> {
            SectorConfig.glowIntensity = cycleValue(SectorConfig.glowIntensity,
                    new int[]{0, 25, 50, 75, 100});
            SectorConfig.save();
            rebuild();
        }, "zd.editor.glow_intensity.tip");
        y += btnH + gap;

        zdBtn(tr("zd.editor.glow_radius", String.valueOf(SectorConfig.glowRadius)),
                x, y, w, btnH, () -> {
            SectorConfig.glowRadius = cycleValue(SectorConfig.glowRadius,
                    new int[]{2, 4, 6, 8, 12, 16, 24});
            SectorConfig.save();
            rebuild();
        }, "zd.editor.glow_radius.tip");
        y += btnH + gap;

        zdBtn(tr("zd.grad.glow_reset"), x, y, w, btnH, () -> {
            SectorConfig.glowEnabled = true;
            SectorConfig.glowColor = 0xFFFFFF;
            SectorConfig.glowIntensity = 60;
            SectorConfig.glowRadius = 6;
            SectorConfig.save();
            rebuild();
        }, "zd.grad.glow_reset.tip");
        y += btnH + gap;

        glowBottom = y;
        y += SECTION_GAP;

        zdBtn(tr("zd.grad.rgb", on(SectorConfig.rgbCycleEnabled)),
                x, y, w, btnH, () -> {
            SectorConfig.rgbCycleEnabled = !SectorConfig.rgbCycleEnabled;
            SectorConfig.save();
            MenuSkin.invalidateGeometryCache();
            rebuild();
        }, "zd.grad.rgb.tip");
        y += btnH + gap;

        zdBtn(tr("zd.grad.rgb_speed", SectorConfig.rgbSpeed + "%"),
                x, y, w, btnH, () -> {
            SectorConfig.rgbSpeed = cycleValue(SectorConfig.rgbSpeed,
                    new int[]{10, 25, 50, 100, 150, 200});
            SectorConfig.save();
            rebuild();
        }, "zd.grad.rgb_speed.tip");
        y += btnH + gap;

        contentBottom = y;

        int viewBottom = this.height - VIEW_BOTTOM_PAD;
        maxScroll = Math.max(0, contentBottom - viewBottom);
        if (scroll > maxScroll) scroll = maxScroll;
        if (scroll < 0) scroll = 0;

        zdBtn(tr("zd.back"), x, this.height - 26, 102, btnH, () -> {
            SectorConfig.save();
            if (parent != null) this.client.setScreen(parent); else this.close();
        });
        zdBtn(tr("zd.done"), x + PANEL_W - 102, this.height - 26, 102, btnH, () -> {
            SectorConfig.save();
            if (parent != null) this.client.setScreen(parent); else this.close();
        });
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontal, double vertical) {
        if (mouseX < PANEL_X + PANEL_W + 8) {
            int before = scroll;
            scroll = Math.max(0, Math.min(maxScroll, scroll - (int) (vertical * 24)));
            if (scroll != before) {
                rebuild();
                return true;
            }
        }
        return super.mouseScrolled(mouseX, mouseY, horizontal, vertical);
    }

    private static void border(DrawContext ctx, int x, int y, int w, int h, int color) {
        ctx.fill(x, y, x + w, y + 1, color);
        ctx.fill(x, y + h - 1, x + w, y + h, color);
        ctx.fill(x, y, x + 1, y + h, color);
        ctx.fill(x + w - 1, y, x + w, y + h, color);
    }

    private void panel(DrawContext ctx, int x, int y, int w, int h, int accent, String title) {
        int sy = y - scroll;
        if (sy > this.height || sy + h < VIEW_TOP) return;
        ctx.fill(x, sy, x + w, sy + h, 0x60201810);
        ctx.fill(x, sy, x + 2, sy + h, accent);
        ctx.drawCenteredTextWithShadow(textRenderer, Text.literal(title),
                x + w / 2 + 1, sy + 2, accent);
    }

    private boolean previewVisible() {
        return this.width >= PANEL_X + PANEL_W + PREV_W + 30;
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.render(ctx, mouseX, mouseY, delta);
        ctx.drawCenteredTextWithShadow(textRenderer, this.title, this.width / 2, 14, 0xFFFFFF);

        if (showWheel) {
            panel(ctx, PANEL_X - 6, wheelTop, PANEL_W + 12, wheelBottom - wheelTop + 6,
                    0xFFFFB84D, tr("zd.grad.wheel_title"));
        }
        if (showContour) {
            panel(ctx, PANEL_X - 6, contourTop, PANEL_W + 12, contourBottom - contourTop + 6,
                    0xFF7FBFFF, tr("zd.grad.contour_title"));
        }
        panel(ctx, PANEL_X - 6, glowTop, PANEL_W + 12, glowBottom - glowTop + 6,
                0xFFC46BFF, tr("zd.grad.glow_title"));

        int rgbPanelTop = glowBottom + 4;
        int rgbPanelBottom = rgbPanelTop + 54;
        panel(ctx, PANEL_X - 6, rgbPanelTop, PANEL_W + 12, rgbPanelBottom - rgbPanelTop,
                0xFFFF4DA0, tr("zd.grad.rgb_title"));

        drawChip(ctx, chipStartY, SectorConfig.gradientStart);
        drawChip(ctx, chipEndY, SectorConfig.gradientEnd);
        drawChip(ctx, chipCStartY, SectorConfig.contourStart);
        drawChip(ctx, chipCEndY, SectorConfig.contourEnd);
        drawChip(ctx, chipGlowY, 0xFF000000 | (SectorConfig.glowColor & 0xFFFFFF));

        boolean pv = previewVisible();
        int py = VIEW_TOP;
        int ph = this.height - py - VIEW_BOTTOM_PAD;
        int px = this.width - PREV_W - 12;

        if (pv) {
            ctx.fill(px, py, px + PREV_W, py + ph, 0x90101418);
            border(ctx, px, py, PREV_W, ph, 0xFF40A0FF);
            ctx.drawCenteredTextWithShadow(textRenderer,
                    Text.translatable("zd.editor.preview"), px + PREV_W / 2, py + 6, 0xFF7FBFFF);

            if (showWheel && SectorConfig.gradientStart != 0 && SectorConfig.gradientEnd != 0) {
                int g1 = ZdRgb.live(SectorConfig.gradientStart);
                int g2 = ZdRgb.live(SectorConfig.gradientEnd);
                ctx.fillGradient(px + 12, py + 22, px + PREV_W - 12, py + 32, g1, g2);
            }

            MenuSkin skin = MenuSkin.current();
            MenuSkin.inSubmenu = false;
            MenuSkin.compactOuter = false;

            int count = SectorConfig.sectorCount;
            int cx = px + PREV_W / 2;
            int cy = py + (ph + 20) / 2;
            int avail = Math.min(PREV_W, ph) / 2 - 20;
            int radius = skin == MenuSkin.CUSTOM ? 0
                    : (int) Math.round(Math.max(30, Math.min(
                            skin.layoutRadius(count, PREV_W, ph), avail)) * MenuSkin.openScale());

            skin.drawBackground(ctx, count, cx, cy, radius);
            for (int i = 0; i < count; i++) {
                skin.drawAt(ctx, i, count, cx, cy, radius, COL_SECTOR);
            }

            int hoverIdx = skin.pickIndex(mouseX, mouseY, count, cx, cy, radius);
            if (hoverIdx >= 0) {
                MenuSkin.hoverSectorType = hoverIdx < SectorConfig.sectors.length
                        ? SectorConfig.sectors[hoverIdx].type : "command";
                MenuSkin.hoverChanged(hoverIdx);
                MenuSkin.drawSectorGlow(ctx, skin, hoverIdx, count, cx, cy, radius);
                skin.drawAt(ctx, hoverIdx, count, cx, cy, radius, MenuSkin.HOVER_MARK);
            } else {
                MenuSkin.hoverChanged(-1);
            }

            for (int i = 0; i < count; i++) {
                int[] p = skin.sectorTopLeft(i, count, cx, cy, radius);
                SectorConfig.Sector c = i < SectorConfig.sectors.length
                        ? SectorConfig.sectors[i] : null;
                ItemStack icon = SectorConfig.iconStack(c);
                if (!icon.isEmpty()) {
                    ctx.drawItem(icon, p[0] + (p[2] - 16) / 2, p[1] + (p[3] - 16) / 2);
                } else {
                    String label = (c != null && c.name != null && !c.name.isEmpty())
                            ? c.name : String.valueOf(i + 1);
                    int col = SectorConfig.nameColorOf(c);
                    int wTxt = textRenderer.getWidth(label);
                    ctx.drawText(textRenderer, Text.literal(label),
                            p[0] + (p[2] - wTxt) / 2, p[1] + (p[3] - 8) / 2, col, false);
                }
            }
        }

        if (maxScroll > 0) {
            int trackX = pv ? (px - 8) : (PANEL_X + PANEL_W + 2);
            int trackTop = VIEW_TOP;
            int trackBottom = this.height - VIEW_BOTTOM_PAD;
            if (trackBottom > trackTop) {
                ctx.fill(trackX, trackTop, trackX + 3, trackBottom, 0x40202028);
                int trackH = trackBottom - trackTop;
                int thumbH = Math.max(16, trackH * trackH / (trackH + maxScroll));
                int thumbY = trackTop + (trackH - thumbH) * scroll / Math.max(1, maxScroll);
                ctx.fill(trackX, thumbY, trackX + 3, thumbY + thumbH, 0xFF7FBFFF);
            }
        }

        ctx.drawCenteredTextWithShadow(textRenderer,
                Text.literal(tr(showWheel ? "zd.grad.hint_donut" : "zd.grad.hint_contour")),
                PANEL_X + PANEL_W / 2, this.height - 46, COL_HINT);

        for (ZdFlatButton b : buttons) {
            b.render(ctx, textRenderer, mouseX, mouseY);
        }
        ZdTip.render(ctx, textRenderer, mouseX, mouseY,
                buttons, btnRects, tips, this.width, this.height);
    }

    private void drawChip(DrawContext ctx, int y, int argb) {
        if (y <= 0) return;
        int sy = y - scroll;
        if (sy > this.height || sy + btnH < VIEW_TOP) return;
        int x = PANEL_X + PANEL_W - CHIP_W;
        ctx.fill(x, sy, x + CHIP_W, sy + btnH,
                argb != 0 ? ZdRgb.live(argb) : 0x50404060);
        border(ctx, x, sy, CHIP_W, btnH, 0xFF404040);
    }

    private boolean chipHit(int my, int chipY, int mx) {
        if (chipY <= 0) return false;
        int sy = chipY - scroll;
        if (sy < VIEW_TOP || sy > this.height - VIEW_BOTTOM_PAD) return false;
        return my >= sy && my < sy + btnH
                && mx >= PANEL_X + PANEL_W - CHIP_W && mx < PANEL_X + PANEL_W;
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        int mx = (int) click.x();
        int my = (int) click.y();

        if (chipHit(my, chipStartY, mx)) { openStartPicker(); return true; }
        if (chipHit(my, chipEndY, mx)) { openEndPicker(); return true; }
        if (chipHit(my, chipCStartY, mx)) { openContourStartPicker(); return true; }
        if (chipHit(my, chipCEndY, mx)) { openContourEndPicker(); return true; }
        if (chipHit(my, chipGlowY, mx)) { openGlowPicker(); return true; }

        for (ZdFlatButton b : buttons) {
            if (b.contains(mx, my)) { b.click(); return true; }
        }
        return super.mouseClicked(click, doubled);
    }

    @Override
    public void removed() {
        super.removed();
        SectorConfig.save();
    }
}