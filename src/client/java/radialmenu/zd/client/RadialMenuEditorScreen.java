package radialmenu.zd.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.List;

public class RadialMenuEditorScreen extends Screen {
    private final Screen parent;
    private SectorConfig.Sector[] level;
    private final SectorConfig.Sector owner;

    private static final int LEFT_W = 210;
    private static final int LEFT_X = 12;
    private static final int PREV_W = 280;

    private static final int BTN_H = 20;
    private static final int BTN_GAP = 4;
    private static final int CAP_H = 14;
    private static final int COL_GAP = 14;
    private static final int GRAD_GAP = 8;

    private static final int COL_SECTOR = 0x60808080;
    private static final int COL_HINT = 0xFFA0A0A0;

    private static final int SWATCH_W = 26;

    private final List<ZdFlatButton> buttons = new ArrayList<>();


    private int slotsX, slotsW;
    private int slotsCapY, slotsBotY;
    private int ifaceCapY, ifaceBotY;
    private int lookCapY, lookBotY;


    private boolean pendingReset;
    private long confirmUntil;

    public RadialMenuEditorScreen(Screen parent) {
        this(parent, SectorConfig.sectors, null);
    }

    public RadialMenuEditorScreen(Screen parent, int ownerIndex) {
        this(parent);
    }

    private RadialMenuEditorScreen(Screen parent, SectorConfig.Sector[] level, SectorConfig.Sector owner) {
        super(Text.translatable("zd.editor.title"));
        this.parent = parent;
        this.level = level;
        this.owner = owner;

        MenuSkin.markOpen();
    }


    public static net.minecraft.client.font.TextRenderer font() {
        return MinecraftClient.getInstance().textRenderer;
    }

    public static void openAt(int index) {
        MinecraftClient.getInstance().setScreen(new RadialMenuEditorScreen(null));
    }

    public static void openSubmenu(SectorConfig.Sector owner) {
        if (owner.children == null || owner.children.length == 0) {
            owner.children = new SectorConfig.Sector[]{new SectorConfig.Sector()};
        }
        MinecraftClient.getInstance().setScreen(
                new RadialMenuEditorScreen(null, owner.children, owner));
    }

    private static String tr(String key, Object... args) {
        return Text.translatable(key, args).getString();
    }

    @Override
    public boolean shouldPause() {
        return false;
    }

    private void zdBtn(String label, int x, int y, int w, int h, Runnable action) {
        buttons.add(new ZdFlatButton(label, x, y, w, h, action));
    }

        @Override
    protected void init() {
        buttons.clear();
        int btnH = BTN_H;
        int gap = BTN_GAP;
        int capH = CAP_H;

        boolean donut = MenuSkin.current() == MenuSkin.DONUT;

        boolean gradBtn = MenuSkin.current() != MenuSkin.GTA;


        int ifaceBtns = 4;
        int lookCount = 5 + (donut ? 1 : 0) + (gradBtn ? 1 : 0);
        int slotCount = level.length;


        int ifaceH = capH + ifaceBtns * (btnH + gap) + 10;
        int lookH = capH + lookCount * (btnH + gap) + 6 + (gradBtn ? GRAD_GAP * 2 : 0);
        int slotsH = capH + slotCount * (btnH + gap) + 10 + btnH + 4 + btnH + gap;

        int startY = Math.max(36, (this.height - (ifaceH + COL_GAP + lookH)) / 2);
        int slotsY = Math.max(36, (this.height - slotsH) / 2);


        int lx = LEFT_X;
        int lw = LEFT_W;
        int y = startY;


        ifaceCapY = y;
        y += capH;

        zdBtn(tr("zd.editor.sounds", on(SectorConfig.soundsEnabled)), lx, y, lw, btnH, () -> {
            SectorConfig.soundsEnabled = !SectorConfig.soundsEnabled;
            SectorConfig.save();
            Sounds.select();
            rebuild();
        });
        y += btnH + gap;

        zdBtn(tr("zd.editor.hover_sound",
                        tr(SectorConfig.hoverSoundOn ? "zd.on" : "zd.off")),
                lx, y, lw, btnH, () -> {
            SectorConfig.hoverSoundOn = !SectorConfig.hoverSoundOn;
            SectorConfig.save();
            Sounds.hover();
            rebuild();
        });
        y += btnH + gap;

        zdBtn(tr("zd.editor.numbers", on(SectorConfig.emptyNumbers)), lx, y, lw, btnH, () -> {
            SectorConfig.emptyNumbers = !SectorConfig.emptyNumbers;
            SectorConfig.save();
            rebuild();
        });
        y += btnH + gap;

        zdBtn(tr("zd.editor.panels", on(SectorConfig.panelsEnabled)), lx, y, lw, btnH, () -> {
            SectorConfig.panelsEnabled = !SectorConfig.panelsEnabled;
            SectorConfig.save();
            rebuild();
        });
        y += btnH + gap;

        y += 10;
        ifaceBotY = y;


        y += COL_GAP;
        lookCapY = y;
        y += capH;

        zdBtn(tr("zd.editor.profiles"), lx, y, lw, btnH,
                () -> this.client.setScreen(new ProfileScreen(this)));
        y += btnH + gap;

        zdBtn(tr("zd.editor.smooth", tr(SectorConfig.smoothUI ? "zd.render.smooth" : "zd.render.normal")),
                lx, y, lw, btnH, () -> {
            SectorConfig.smoothUI = !SectorConfig.smoothUI;
            SectorConfig.save();
            MenuSkin.markOpen();
            rebuild();
        });
        y += btnH + gap;

        zdBtn(tr("zd.editor.animations", on(SectorConfig.animationsEnabled)), lx, y, lw, btnH, () -> {
            SectorConfig.animationsEnabled = !SectorConfig.animationsEnabled;
            SectorConfig.save();
            MenuSkin.markOpen();
            rebuild();
        });
        y += btnH + gap;


        if (gradBtn) {
            y += GRAD_GAP;
            zdBtn(tr("zd.editor.gradient_btn"), lx, y, lw, btnH,
                    () -> this.client.setScreen(new GradientSettingsScreen(this)));
            y += btnH + gap + GRAD_GAP;
        }

        zdBtn(tr("zd.editor.skin", skinLabel()), lx, y, lw, btnH, () -> {
            SectorConfig.skin = nextSkin().name();

            if (MenuSkin.current() != MenuSkin.DONUT) {
                SectorConfig.submenuMode = "OVERLAY";
            }
            SectorConfig.save();
            rebuild();
        });
        y += btnH + gap;


        if (donut) {
            zdBtn(tr("zd.editor.submenu_mode", modeLabel()), lx, y, lw, btnH, () -> {
                SectorConfig.submenuMode = nextMode();
                SectorConfig.save();
                rebuild();
            });
            y += btnH + gap;
        }

        zdBtn(tr("zd.editor.custom_layout"), lx, y, lw, btnH,
                () -> this.client.setScreen(new RadialLayoutEditorScreen(this)));
        y += btnH + gap;

        y += 6;
        lookBotY = y;



        int prevX = this.width - PREV_W - 12;
        slotsW = lw;
        slotsX = (lx + lw + prevX) / 2 - slotsW / 2;
        int rx = slotsX;
        int sy = slotsY;

        slotsCapY = sy;
        sy += capH;

        for (int i = 0; i < slotCount; i++) {
            int idx = i;

            zdBtn(slotLabel(idx), rx, sy, slotsW - SWATCH_W - 4, btnH, () ->
                    this.client.setScreen(new SlotEditorScreen(this, level, idx, owner)));

            zdBtn("", rx + slotsW - SWATCH_W, sy, SWATCH_W, btnH, () ->
                    openNameColorPicker(idx));
            sy += btnH + gap;
        }
        sy += 10;


        if (owner == null) {
            zdBtn("−", rx, sy, 60, btnH, () -> {
                SectorConfig.setSectorCount(SectorConfig.sectorCount - 1);
                SectorConfig.save();
                level = SectorConfig.sectors;
                rebuild();
            });
            zdBtn(tr("zd.editor.count", SectorConfig.sectorCount), rx + 65, sy, slotsW - 130, btnH, () -> { });
            zdBtn("+", rx + slotsW - 60, sy, 60, btnH, () -> {
                SectorConfig.setSectorCount(SectorConfig.sectorCount + 1);
                SectorConfig.save();
                level = SectorConfig.sectors;
                rebuild();
            });
        } else {
            zdBtn("−", rx, sy, 60, btnH, () -> {
                owner.children = resize(owner.children, owner.children.length - 1);
                level = owner.children;
                rebuild();
            });
            zdBtn(tr("zd.editor.count", owner.children.length), rx + 65, sy, slotsW - 130, btnH, () -> { });
            zdBtn("+", rx + slotsW - 60, sy, 60, btnH, () -> {
                owner.children = resize(owner.children, owner.children.length + 1);
                level = owner.children;
                rebuild();
            });
        }
        sy += btnH + 4;


        boolean armed = pendingReset && System.currentTimeMillis() < confirmUntil;
        zdBtn(tr(armed ? "zd.editor.reset_confirm" : "zd.editor.reset_all"),
                rx, sy, slotsW, btnH, () -> {
            if (pendingReset && System.currentTimeMillis() < confirmUntil) {
                SectorConfig.resetAllSectors();
                pendingReset = false;
                Sounds.select();
            } else {
                pendingReset = true;
                confirmUntil = System.currentTimeMillis() + 5000;
            }
            rebuild();
        });
        sy += btnH + gap;

        slotsBotY = sy;



        if (owner != null) {
            zdBtn(tr("zd.back"), LEFT_X, this.height - 26, 100, btnH, () -> {
                SectorConfig.save();
                if (parent != null) this.client.setScreen(parent); else this.close();
            });
            zdBtn(tr("zd.done"), LEFT_X + LEFT_W - 100, this.height - 26, 100, btnH, () -> {
                SectorConfig.save();
                if (parent != null) this.client.setScreen(parent); else this.close();
            });
        } else {
            zdBtn(tr("zd.done"), LEFT_X, this.height - 26, 100, btnH, () -> {
                SectorConfig.save();
                this.close();
            });
        }
    }

    private static SectorConfig.Sector[] resize(SectorConfig.Sector[] src, int n) {
        n = Math.max(1, Math.min(10, n));
        SectorConfig.Sector[] arr = new SectorConfig.Sector[n];
        for (int i = 0; i < n; i++) {
            arr[i] = i < src.length ? src[i] : new SectorConfig.Sector();
        }
        return arr;
    }

    private static String on(boolean v) {
        return tr(v ? "zd.on" : "zd.off");
    }


    private void openNameColorPicker(int idx) {
        SectorConfig.Sector s = level[idx];
        int cur = SectorConfig.nameColorOf(s);
        this.client.setScreen(new ColorPickerScreen(this,
                tr("zd.editor.color_name", idx + 1), cur, true,
                argb -> {
                    s.nameColor = argb;
                    SectorConfig.save();
                }));
    }


    private static String skinLabel() {
        return Text.translatable(MenuSkin.current().displayNameKey()).getString();
    }

    private static MenuSkin nextSkin() {
        MenuSkin[] all = MenuSkin.values();
        MenuSkin cur = MenuSkin.current();
        for (int i = 0; i < all.length; i++) {
            if (all[i] == cur) return all[(i + 1) % all.length];
        }
        return MenuSkin.CLASSIC;
    }


    private static String modeLabel() {
        switch (SectorConfig.submenuMode) {
            case "SEPARATE": return tr("zd.mode.separate");
            default: return tr("zd.mode.overlay");
        }
    }

    private static String nextMode() {
        switch (SectorConfig.submenuMode) {
            case "OVERLAY": return "SEPARATE";
            default: return "OVERLAY";
        }
    }

    private String slotLabel(int i) {
        SectorConfig.Sector c = level[i];
        String name = (c == null || c.name == null || c.name.isEmpty())
                ? tr("zd.editor.empty") : c.name;
        return tr("zd.editor.slot", i + 1, name);
    }

    private void rebuild() {
        this.clearChildren();
        this.init();
    }

    private static void border(DrawContext ctx, int x, int y, int w, int h, int color) {
        ctx.fill(x, y, x + w, y + 1, color);
        ctx.fill(x, y + h - 1, x + w, y + h, color);
        ctx.fill(x, y, x + 1, y + h, color);
        ctx.fill(x + w - 1, y, x + w, y + h, color);
    }


    private void groupPanel(DrawContext ctx, int x, int y, int w, int h, int bg, int accent, String title) {
        ctx.fill(x, y, x + w, y + h, bg);
        ctx.fill(x, y, x + 2, y + h, accent);
        ctx.drawCenteredTextWithShadow(textRenderer, Text.literal(title),
                x + w / 2 + 1, y + 2, accent);
    }


    private static int readableOn(int argb) {
        int r = (argb >> 16) & 0xFF;
        int g = (argb >> 8) & 0xFF;
        int b = argb & 0xFF;
        int lum = (r * 299 + g * 587 + b * 114) / 1000;
        return lum > 140 ? 0xFF101418 : 0xFFFFFFFF;
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.render(ctx, mouseX, mouseY, delta);

        ctx.drawCenteredTextWithShadow(textRenderer, this.title, this.width / 2, 14, 0xFFFFFF);

        if (owner != null && owner.name != null && !owner.name.isEmpty()) {
            ctx.drawCenteredTextWithShadow(textRenderer,
                    Text.translatable("zd.editor.submenu_of", owner.name),
                    LEFT_X + LEFT_W / 2, 26, COL_HINT);
        }


        groupPanel(ctx, LEFT_X - 6, ifaceCapY - 3, LEFT_W + 12, ifaceBotY - ifaceCapY + 6,
                0x60142018, 0xFF3BC46B, tr("zd.editor.group.iface"));
        groupPanel(ctx, LEFT_X - 6, lookCapY - 3, LEFT_W + 12, lookBotY - lookCapY + 6,
                0x60201810, 0xFFFFB84D, tr("zd.editor.group.look"));
        groupPanel(ctx, slotsX - 6, slotsCapY - 3, slotsW + 12, slotsBotY - slotsCapY + 6,
                0x60141820, 0xFF7FBFFF, tr("zd.editor.group.slots"));


        int py = 30;
        int ph = this.height - py - 36;
        int px = this.width - PREV_W - 12;

        ctx.fill(px, py, px + PREV_W, py + ph, 0x90101418);
        border(ctx, px, py, PREV_W, ph, 0xFF40A0FF);
        ctx.drawCenteredTextWithShadow(textRenderer,
                Text.translatable("zd.editor.preview"), px + PREV_W / 2, py + 6, 0xFF7FBFFF);

        MenuSkin skin = MenuSkin.current();
        MenuSkin.inSubmenu = owner != null;
        MenuSkin.compactOuter = false;

        int count = level.length;
        int cx = px + PREV_W / 2;
        int cy = py + ph / 2;
        int avail = Math.min(PREV_W, ph) / 2 - 20;
        int radius = skin == MenuSkin.CUSTOM ? 0
                : (int) Math.round(Math.max(30, Math.min(skin.layoutRadius(count, PREV_W, ph), avail))
                        * MenuSkin.openScale());

        skin.drawBackground(ctx, count, cx, cy, radius);

        for (int i = 0; i < count; i++) {
            skin.drawAt(ctx, i, count, cx, cy, radius, COL_SECTOR);
        }

        int hoverIdx = skin.pickIndex(mouseX, mouseY, count, cx, cy, radius);
        if (hoverIdx >= 0) {


            MenuSkin.hoverSectorType = level[hoverIdx].type;
            MenuSkin.hoverChanged(hoverIdx);
            skin.drawAt(ctx, hoverIdx, count, cx, cy, radius, MenuSkin.HOVER_MARK);
        } else {
            MenuSkin.hoverChanged(-1);
        }

        for (int i = 0; i < count; i++) {
            int[] p = skin.sectorTopLeft(i, count, cx, cy, radius);
            SectorConfig.Sector c = level[i];
            ItemStack icon = SectorConfig.iconStack(c);
            int midX = p[0] + p[2] / 2;
            int midY = p[1] + p[3] / 2;

            if (!icon.isEmpty()) {
                ctx.drawItem(icon, p[0] + (p[2] - 16) / 2, p[1] + (p[3] - 16) / 2);
            } else {
                String label;
                if (c.name != null && !c.name.isEmpty()) {
                    label = c.name;
                } else if (SectorConfig.emptyNumbers) {
                    label = String.valueOf(i + 1);
                } else {
                    label = "";
                }
                if (!label.isEmpty()) {
                    int col = SectorConfig.nameColorOf(c);
                    int wTxt = textRenderer.getWidth(label);

                    ctx.drawText(textRenderer, Text.literal(label),
                            midX - wTxt / 2, midY - 4, col, false);
                }
            }
        }


        if (pendingReset && System.currentTimeMillis() >= confirmUntil) {
            pendingReset = false;
            rebuild();
        }


        for (ZdFlatButton b : buttons) {
            b.render(ctx, textRenderer, mouseX, mouseY);
        }


        int swRowY = slotsCapY + CAP_H;
        int swX = slotsX + slotsW - SWATCH_W;
        for (int i = 0; i < level.length; i++) {
            int col = SectorConfig.nameColorOf(level[i]);
            ctx.fill(swX, swRowY, swX + SWATCH_W, swRowY + BTN_H, col);
            border(ctx, swX, swRowY, SWATCH_W, BTN_H, 0xFF404040);

            String a = "A";
            int wA = textRenderer.getWidth(a);
            ctx.drawText(textRenderer, Text.literal(a),
                    swX + (SWATCH_W - wA) / 2,
                    swRowY + (BTN_H - 8) / 2, readableOn(col), false);
            swRowY += BTN_H + BTN_GAP;
        }
    }

    @Override
    public boolean mouseClicked(net.minecraft.client.gui.Click click, boolean doubled) {
        int mx = (int) click.x();
        int my = (int) click.y();


        if (pendingReset && System.currentTimeMillis() >= confirmUntil) {
            pendingReset = false;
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
