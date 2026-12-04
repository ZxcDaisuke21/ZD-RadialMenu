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

    private static final int COL_HINT = 0xFFA0A0A0;
    private static final int COL_SECTOR = 0x60808080;

    private final Screen parent;
    private final List<ZdFlatButton> buttons = new ArrayList<>();

    private final boolean showWheel;
    private final boolean showContour;


    private int wheelTop, wheelBottom;
    private int chipStartY, chipEndY;
    private int contourTop, contourBottom;
    private int chipCStartY, chipCEndY;

    private int btnH = 20, gap = 4, capH = 14;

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
        buttons.add(new ZdFlatButton(label, x, y, w, h, action));
    }

    private void rebuild() {
        this.clearChildren();
        this.init();
    }

    private static String hexLabel(int argb) {
        return argb == 0 ? tr("zd.picker.default") : String.format("#%06X", argb & 0xFFFFFF);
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

    @Override
    protected void init() {
        buttons.clear();
        int x = PANEL_X;
        int w = PANEL_W;
        int y = 40;


        if (showWheel) {
            wheelTop = y - capH - 4;
            y += capH + 2;

            zdBtn(tr("zd.grad.start", hexLabel(SectorConfig.gradientStart)),
                    x, y, w - CHIP_W - 4, btnH, this::openStartPicker);
            chipStartY = y;
            y += btnH + gap;

            zdBtn(tr("zd.grad.end", hexLabel(SectorConfig.gradientEnd)),
                    x, y, w - CHIP_W - 4, btnH, this::openEndPicker);
            chipEndY = y;
            y += btnH + gap;

            zdBtn(tr("zd.grad.mode", tr("CIRCULAR".equals(SectorConfig.gradientMode)
                            ? "zd.grad.mode.circular" : "zd.grad.mode.radial")),
                    x, y, w, btnH, () -> {
                SectorConfig.gradientMode = "CIRCULAR".equals(SectorConfig.gradientMode)
                        ? "RADIAL" : "CIRCULAR";
                SectorConfig.save();
                rebuild();
            });
            y += btnH + gap;

            zdBtn(tr("zd.grad.reset"), x, y, w, btnH, () -> {
                SectorConfig.gradientStart = 0;
                SectorConfig.gradientEnd = 0;
                SectorConfig.gradientMode = "RADIAL";
                SectorConfig.save();
                rebuild();
            });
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
            });
            y += btnH + gap;

            zdBtn(tr("zd.grad.contour_start", hexLabel(SectorConfig.contourStart)),
                    x, y, w - CHIP_W - 4, btnH, this::openContourStartPicker);
            chipCStartY = y;
            y += btnH + gap;

            zdBtn(tr("zd.grad.contour_end", hexLabel(SectorConfig.contourEnd)),
                    x, y, w - CHIP_W - 4, btnH, this::openContourEndPicker);
            chipCEndY = y;
            y += btnH + gap;

            zdBtn(tr("zd.grad.contour_reset"), x, y, w, btnH, () -> {
                SectorConfig.contourEnabled = false;
                SectorConfig.contourStart = 0;
                SectorConfig.contourEnd = 0;
                SectorConfig.save();
                rebuild();
            });
            y += btnH + gap;

            contourBottom = y;
        }

        zdBtn(tr("zd.back"), x, this.height - 26, 102, btnH, () -> {
            SectorConfig.save();
            if (parent != null) this.client.setScreen(parent); else this.close();
        });
        zdBtn(tr("zd.done"), x + PANEL_W - 102, this.height - 26, 102, btnH, () -> {
            SectorConfig.save();
            if (parent != null) this.client.setScreen(parent); else this.close();
        });
    }

    private static void border(DrawContext ctx, int x, int y, int w, int h, int color) {
        ctx.fill(x, y, x + w, y + 1, color);
        ctx.fill(x, y + h - 1, x + w, y + h, color);
        ctx.fill(x, y, x + 1, y + h, color);
        ctx.fill(x + w - 1, y, x + w, y + h, color);
    }

    private void panel(DrawContext ctx, int x, int y, int w, int h, int accent, String title) {
        ctx.fill(x, y, x + w, y + h, 0x60201810);
        ctx.fill(x, y, x + 2, y + h, accent);
        ctx.drawCenteredTextWithShadow(textRenderer, Text.literal(title),
                x + w / 2 + 1, y + 2, accent);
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


        drawChip(ctx, chipStartY, SectorConfig.gradientStart);
        drawChip(ctx, chipEndY, SectorConfig.gradientEnd);
        drawChip(ctx, chipCStartY, SectorConfig.contourStart);
        drawChip(ctx, chipCEndY, SectorConfig.contourEnd);


        int py = 34;
        int ph = this.height - py - 36;
        int px = this.width - PREV_W - 12;

        ctx.fill(px, py, px + PREV_W, py + ph, 0x90101418);
        border(ctx, px, py, PREV_W, ph, 0xFF40A0FF);
        ctx.drawCenteredTextWithShadow(textRenderer,
                Text.translatable("zd.editor.preview"), px + PREV_W / 2, py + 6, 0xFF7FBFFF);

        if (showWheel && SectorConfig.gradientStart != 0 && SectorConfig.gradientEnd != 0) {

            ctx.fillGradient(px + 12, py + 22, px + PREV_W - 12, py + 32,
                    SectorConfig.gradientStart, SectorConfig.gradientEnd);
        }

        MenuSkin skin = MenuSkin.current();
        MenuSkin.inSubmenu = false;
        MenuSkin.compactOuter = false;

        int count = SectorConfig.sectorCount;
        int cx = px + PREV_W / 2;
        int cy = py + (ph + 20) / 2;
        int avail = Math.min(PREV_W, ph) / 2 - 20;
        int radius = skin == MenuSkin.CUSTOM ? 0
                : (int) Math.round(
                        Math.max(30, Math.min(skin.layoutRadius(count, PREV_W, ph), avail))
                                * MenuSkin.openScale());

        skin.drawBackground(ctx, count, cx, cy, radius);
        for (int i = 0; i < count; i++) {
            skin.drawAt(ctx, i, count, cx, cy, radius, COL_SECTOR);
        }

        int hoverIdx = skin.pickIndex(mouseX, mouseY, count, cx, cy, radius);
        if (hoverIdx >= 0) {
            MenuSkin.hoverSectorType =
                    hoverIdx < SectorConfig.sectors.length
                            ? SectorConfig.sectors[hoverIdx].type : "command";
            MenuSkin.hoverChanged(hoverIdx);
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

        ctx.drawCenteredTextWithShadow(textRenderer,
                Text.literal(tr(showWheel ? "zd.grad.hint_donut" : "zd.grad.hint_contour")),
                PANEL_X + PANEL_W / 2, this.height - 46, COL_HINT);

        for (ZdFlatButton b : buttons) {
            b.render(ctx, textRenderer, mouseX, mouseY);
        }
    }

    private void drawChip(DrawContext ctx, int y, int argb) {
        if (y <= 0) return;
        int x = PANEL_X + PANEL_W - CHIP_W;
        ctx.fill(x, y, x + CHIP_W, y + btnH,
                argb != 0 ? argb : 0x50404060);
        border(ctx, x, y, CHIP_W, btnH, 0xFF404040);
    }

    private boolean chipHit(int my, int chipY, int mx) {
        return chipY > 0 && my >= chipY && my < chipY + btnH
                && mx >= PANEL_X + PANEL_W - CHIP_W && mx < PANEL_X + PANEL_W;
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        int mx = (int) click.x();
        int my = (int) click.y();


        if (chipHit(my, chipStartY, mx)) {
            openStartPicker();
            return true;
        }
        if (chipHit(my, chipEndY, mx)) {
            openEndPicker();
            return true;
        }
        if (chipHit(my, chipCStartY, mx)) {
            openContourStartPicker();
            return true;
        }
        if (chipHit(my, chipCEndY, mx)) {
            openContourEndPicker();
            return true;
        }

        for (ZdFlatButton b : buttons) {
            if (b.contains(mx, my)) {
                b.click();
                return true;
            }
        }
        return super.mouseClicked(click, doubled);
    }

    @Override
    public void removed() {
        super.removed();
        SectorConfig.save();
    }
}
