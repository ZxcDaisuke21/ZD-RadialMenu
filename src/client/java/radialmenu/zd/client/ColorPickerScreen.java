package radialmenu.zd.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.KeyInput;
import net.minecraft.client.input.CharInput;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.List;

public class ColorPickerScreen extends Screen {

    public interface Result {
        void accept(int argb);
    }

    private static final int PW = 150;
    private static final int STRIP_W = 14;
    private static final int SW_W = 46;
    private static final int PANEL_W = 8 + PW + 6 + STRIP_W + 8 + SW_W + 8;
    private static final int PANEL_H = 24 + PW + 10 + 18 + 8 + 20 + 10;

    private final Screen parent;
    private final String titleText;
    private final boolean allowDefault;
    private final Result onOk;

    private final List<ZdFlatButton> buttons = new ArrayList<>();

    private float hue, sat, val;
    private ZdTextField hex;
    private int px0, py0, sqX, sqY, stripX, stripY, swX, swY, hexY, rowY;
    private boolean draggingSquare, draggingStrip;
    private boolean tinyMode = false;

    public ColorPickerScreen(Screen parent, String title, int argb,
                             boolean allowDefault, Result onOk) {
        super(Text.literal(""));
        this.parent = parent;
        this.titleText = title;
        this.allowDefault = allowDefault;
        this.onOk = onOk;
        float[] hsv = rgbToHsv(argb == 0 ? 0xFFFFFFFF : argb);
        this.hue = hsv[0];
        this.sat = hsv[1];
        this.val = hsv[2];
    }

    @Override
    public boolean shouldPause() {
        return false;
    }

    private static String tr(String key, Object... args) {
        return Text.translatable(key, args).getString();
    }

    private int currentArgb() {
        return 0xFF000000 | (hsvToRgb(hue, sat, val) & 0xFFFFFF);
    }

    private void syncHex() {
        if (hex != null) hex.setText(String.format("%06X", currentArgb() & 0xFFFFFF));
    }

    @Override
    protected void init() {
        buttons.clear();
        tinyMode = this.width < PANEL_W + 8 || this.height < PANEL_H + 8;

        if (tinyMode) {
            zdBtn(tr("zd.done"),
                    this.width / 2 - 60, this.height / 2 - 10, 120, 20, this::cancel);
            return;
        }

        px0 = this.width / 2 - PANEL_W / 2;
        py0 = this.height / 2 - PANEL_H / 2;
        sqX = px0 + 8;
        sqY = py0 + 24;
        stripX = sqX + PW + 6;
        stripY = sqY;
        swX = stripX + STRIP_W + 8;
        swY = sqY;
        hexY = sqY + PW + 10;
        hex = new ZdTextField(sqX + 36, hexY, 96, 18, 8);
        syncHex();
        rowY = hexY + 26;

        if (allowDefault) {
            zdBtn(tr("zd.picker.ok"), px0 + 8, rowY, 70, 20, this::accept);
            zdBtn(tr("zd.picker.cancel"), px0 + 84, rowY, 70, 20, this::cancel);
            zdBtn(tr("zd.picker.reset"), px0 + 160, rowY, PANEL_W - 168, 20, this::resetDefault);
        } else {
            zdBtn(tr("zd.picker.ok"), px0 + 8, rowY, 106, 20, this::accept);
            zdBtn(tr("zd.picker.cancel"), px0 + 126, rowY, 106, 20, this::cancel);
        }
    }

    private void zdBtn(String label, int x, int y, int w, int h, Runnable action) {
        buttons.add(new ZdFlatButton(label, x, y, w, h, action));
    }

    private void accept() {
        int c = currentArgb();
        done();
        if (onOk != null) onOk.accept(c);
    }

    private void cancel() {
        done();
    }

    private void resetDefault() {
        done();
        if (onOk != null) onOk.accept(0);
    }

    private void done() {
        if (parent != null) MinecraftClient.getInstance().setScreen(parent);
        else this.close();
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.render(ctx, mouseX, mouseY, delta);

        if (tinyMode) {
            ctx.drawCenteredTextWithShadow(textRenderer, Text.literal(titleText),
                    this.width / 2, this.height / 2 - 30, 0xFFFFFFFF);
            for (ZdFlatButton b : buttons) b.render(ctx, textRenderer, mouseX, mouseY);
            return;
        }

        ctx.fill(px0, py0, px0 + PANEL_W, py0 + PANEL_H, 0xF0101418);
        border(ctx, px0, py0, PANEL_W, PANEL_H, 0xFF7FBFFF);
        ctx.drawCenteredTextWithShadow(textRenderer, Text.literal(titleText),
                this.width / 2, py0 + 7, 0xFFFFFFFF);

        int cols = 25;
        int cw = PW / cols;
        for (int i = 0; i < cols; i++) {
            float s = (i + 0.5f) / cols;
            int c = 0xFF000000 | hsvToRgb(hue, s, 1f);
            int xx = sqX + i * cw;
            ctx.fillGradient(xx, sqY, xx + cw + 1, sqY + PW, c, 0xFF000000);
        }

        int mx = sqX + (int) (sat * (PW - 1));
        int my = sqY + (int) ((1f - val) * (PW - 1));
        ctx.fill(mx - 5, my, mx + 6, my + 1, 0xFF000000);
        ctx.fill(mx - 5, my - 1, mx + 6, my, 0xFFFFFFFF);
        ctx.fill(mx, my - 5, mx + 1, my + 6, 0xFF000000);
        ctx.fill(mx + 1, my - 5, mx + 2, my + 6, 0xFFFFFFFF);

        int bands = 30;
        int bh = PW / bands;
        for (int i = 0; i < bands; i++) {
            int c0 = 0xFF000000 | hsvToRgb(i / (float) bands, 1f, 1f);
            int c1 = 0xFF000000 | hsvToRgb((i + 1) / (float) bands, 1f, 1f);
            int yy = stripY + i * bh;
            ctx.fillGradient(stripX, yy, stripX + STRIP_W, yy + bh + 1, c0, c1);
        }

        int hy = stripY + (int) (hue * (PW - 1));
        ctx.fill(stripX - 2, hy - 2, stripX + STRIP_W + 2, hy + 2, 0xFFFFFFFF);
        ctx.fill(stripX - 1, hy - 1, stripX + STRIP_W + 1, hy + 1,
                0xFF000000 | hsvToRgb(hue, 1f, 1f));

        ctx.fill(swX, swY, swX + SW_W, swY + SW_W, currentArgb());
        border(ctx, swX, swY, SW_W, SW_W, 0xFF606060);

        ctx.drawTextWithShadow(textRenderer, Text.literal("HEX"), sqX, hexY + 5, 0xFFA0A0A0);
        ctx.drawTextWithShadow(textRenderer, Text.literal("#"), sqX + 26, hexY + 5, 0xFFA0A0A0);
        if (hex != null) hex.render(ctx, mouseX, mouseY);

        for (ZdFlatButton b : buttons) {
            b.render(ctx, textRenderer, mouseX, mouseY);
        }
    }

    private static void border(DrawContext ctx, int x, int y, int w, int h, int color) {
        ctx.fill(x, y, x + w, y + 1, color);
        ctx.fill(x, y + h - 1, x + w, y + h, color);
        ctx.fill(x, y, x + 1, y + h, color);
        ctx.fill(x + w - 1, y, x + w, y + h, color);
    }

    private boolean inSquare(double mx, double my) {
        if (tinyMode) return false;
        return mx >= sqX && mx < sqX + PW && my >= sqY && my < sqY + PW;
    }

    private boolean inStrip(double mx, double my) {
        if (tinyMode) return false;
        return mx >= stripX && mx < stripX + STRIP_W && my >= stripY && my < stripY + PW;
    }

    private void updateSquare(double mx, double my) {
        sat = clamp01((mx - sqX) / (PW - 1));
        val = 1f - clamp01((my - sqY) / (PW - 1));
        syncHex();
    }

    private void updateStrip(double my) {
        hue = clamp01((my - stripY) / (PW - 1));
        syncHex();
    }

    private static float clamp01(double v) {
        return v < 0.0 ? 0.0f : (v > 1.0 ? 1.0f : (float) v);
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        double mx = click.x();
        double my = click.y();

        if (!tinyMode) {
            draggingSquare = inSquare(mx, my);
            draggingStrip = inStrip(mx, my);
            if (draggingSquare) { updateSquare(mx, my); return true; }
            if (draggingStrip) { updateStrip(my); return true; }
            if (hex != null && hex.contains(mx, my)) {
                hex.setFocused(true);
                return true;
            }
            if (hex != null) hex.setFocused(false);
        }

        for (ZdFlatButton b : buttons) {
            if (b.contains(mx, my)) { b.click(); return true; }
        }
        return super.mouseClicked(click, doubled);
    }

    @Override
    public boolean mouseDragged(Click click, double dx, double dy) {
        double mx = click.x();
        double my = click.y();
        if (draggingSquare && inSquare(mx, my)) { updateSquare(mx, my); return true; }
        if (draggingStrip && inStrip(mx, my)) { updateStrip(my); return true; }
        return super.mouseDragged(click, dx, dy);
    }

    @Override
    public boolean mouseReleased(Click click) {
        draggingSquare = false;
        draggingStrip = false;
        return super.mouseReleased(click);
    }

    @Override
    public boolean charTyped(CharInput input) {
        if (hex != null && hex.isFocused() && hex.charTyped(input)) {
            parseHex();
            return true;
        }
        return super.charTyped(input);
    }

    @Override
    public boolean keyPressed(KeyInput input) {
        if (hex != null && hex.isFocused() && hex.keyPressed(input)) {
            parseHex();
            return true;
        }
        return super.keyPressed(input);
    }

    private void parseHex() {
        String t = hex.getText().trim();
        if (t.startsWith("#")) t = t.substring(1);
        if (t.isEmpty()) return;
        try {
            long v = Long.parseLong(t, 16);
            int argb = t.length() >= 8 ? (int) v : (int) (0xFF000000L | v);
            float[] hsv = rgbToHsv(argb);
            hue = hsv[0];
            sat = hsv[1];
            val = hsv[2];
            syncHex();
        } catch (NumberFormatException ignored) {
        }
    }

    public static int hsvToRgb(float h, float s, float v) {
        h = h - (float) Math.floor(h);
        int i = (int) (h * 6f);
        float f = h * 6f - i;
        float p = v * (1f - s);
        float q = v * (1f - f * s);
        float t = v * (1f - (1f - f) * s);
        float r, g, b;
        switch (i % 6) {
            case 0: r = v; g = t; b = p; break;
            case 1: r = q; g = v; b = p; break;
            case 2: r = p; g = v; b = t; break;
            case 3: r = p; g = q; b = v; break;
            case 4: r = t; g = p; b = v; break;
            default: r = v; g = p; b = q; break;
        }
        return ((int) (r * 255f) << 16) | ((int) (g * 255f) << 8) | (int) (b * 255f);
    }

    public static float[] rgbToHsv(int argb) {
        int r = (argb >> 16) & 0xFF;
        int g = (argb >> 8) & 0xFF;
        int b = argb & 0xFF;
        float rf = r / 255f, gf = g / 255f, bf = b / 255f;
        float max = Math.max(rf, Math.max(gf, bf));
        float min = Math.min(rf, Math.min(gf, bf));
        float d = max - min;
        float h;
        if (d <= 0f) {
            h = 0f;
        } else if (max == rf) {
            h = ((gf - bf) / d) / 6f;
        } else if (max == gf) {
            h = (2f + (bf - rf) / d) / 6f;
        } else {
            h = (4f + (rf - gf) / d) / 6f;
        }
        if (h < 0) h += 1f;
        float s = max <= 0f ? 0f : d / max;
        return new float[]{h, s, max};
    }
}