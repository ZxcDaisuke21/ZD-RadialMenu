package radialmenu.zd.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.Click;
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

    private static final int LEFT_X = 12;
    private static final int BTN_H = 20;
    private static final int BTN_GAP = 4;
    private static final int CAP_H = 14;
    private static final int COL_GAP_W = 8;
    private static final int SECTION_GAP = 8;
    private static final int SWATCH_W = 26;
    private static final int FOOTER_H = 26;
    private static final int VIEW_TOP = 30;

    private static final int COL_SECTOR = 0x60808080;
    private static final int COL_HINT = 0xFFA0A0A0;

    private static final int GROUP_COUNT = 3;
    private static final String[] GROUP_KEYS = {
            "zd.editor.group.iface", "zd.editor.group.look", "zd.editor.group.navigation"
    };
    private static final int[] GROUP_BG = { 0x60142018, 0x60201810, 0x60141820 };
    private static final int[] GROUP_ACCENT = { 0xFF3BC46B, 0xFFFFB84D, 0xFF7FBFFF };
    private static final int[] ANIM_SPEED = {50, 75, 100, 150, 200};
    private static final int[] SIZE_STEPS = {50, 75, 100, 125, 150, 200};

    private final List<ZdFlatButton> buttons = new ArrayList<>();
    private final List<int[]> btnRects = new ArrayList<>();
    private final List<String> tips = new ArrayList<>();

    private int slotsX, slotsW;
    private int slotsCapY, slotsBotY;
    private final int[] groupCapY = new int[GROUP_COUNT];
    private final int[] groupBotY = new int[GROUP_COUNT];
    private int leftColW = 210;
    private int prevW = 280;
    private boolean showPreview = true;

    private int scrollY = 0;
    private int maxScrollY = 0;
    private int viewBottom = 0;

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

    public static void openLevel(Screen parent, SectorConfig.Sector[] level, SectorConfig.Sector owner) {
        if (parent instanceof RadialMenuEditorScreen editor) editor.level = level;
        MinecraftClient.getInstance().setScreen(new RadialMenuEditorScreen(parent, level, owner));
    }

    private static String tr(String key, Object... args) {
        return Text.translatable(key, args).getString();
    }

    @Override
    public boolean shouldPause() { return false; }

    private void zdBtn(String label, int x, int y, int w, int h, Runnable action) {
        zdBtn(label, x, y, w, h, action, null);
    }

    private void zdBtn(String label, int x, int y, int w, int h, Runnable action, String tip) {
        buttons.add(new ZdFlatButton(label, x, y, w, h, action));
        btnRects.add(new int[]{x, y, w, h});
        tips.add(tip);
    }

    private void addButtonInView(String label, int x, int y, int w, int h,
                                 Runnable action, String tip) {
        if (y < VIEW_TOP || y + h > viewBottom) return;
        zdBtn(label, x, y, w, h, action, tip);
    }

    private static int cycle(int cur, int[] vals) {
        for (int i = 0; i < vals.length; i++) {
            if (vals[i] == cur) return vals[(i + 1) % vals.length];
        }
        return vals[0];
    }

    private record Btn(String label, Runnable run, boolean spaceAfter) {
        Btn(String label, Runnable run) { this(label, run, false); }
    }

    @Override
    protected void init() {
        buttons.clear();
        btnRects.clear();
        tips.clear();

        boolean donut = MenuSkin.current() == MenuSkin.DONUT;

        if (this.width >= 1000) {
            leftColW = 210; slotsW = 200; prevW = 280; showPreview = true;
        } else if (this.width >= 840) {
            leftColW = 172; slotsW = 180; prevW = 224; showPreview = true;
        } else if (this.width >= 700) {
            leftColW = 160; slotsW = 170; prevW = 0; showPreview = false;
        } else {
            leftColW = Math.max(64, Math.min(150, (this.width - 178) / 2));
            slotsW = Math.max(130, this.width - (LEFT_X + 2 * leftColW + COL_GAP_W + 16) - 12);
            prevW = 0; showPreview = false;
        }

        viewBottom = this.height - FOOTER_H - 4;

        List<List<Btn>> builder = new ArrayList<>();
        for (int g = 0; g < GROUP_COUNT; g++) builder.add(new ArrayList<>());

        List<Btn> iface = builder.get(0);
        iface.add(new Btn(tr("zd.editor.sounds", on(SectorConfig.soundsEnabled)), () -> {
            SectorConfig.soundsEnabled = !SectorConfig.soundsEnabled;
            SectorConfig.save(); Sounds.select(); rebuild();
        }));
        iface.add(new Btn(tr("zd.editor.numbers", on(SectorConfig.emptyNumbers)), () -> {
            SectorConfig.emptyNumbers = !SectorConfig.emptyNumbers;
            SectorConfig.save(); rebuild();
        }));
        iface.add(new Btn(tr("zd.editor.panels", on(SectorConfig.panelsEnabled)), () -> {
            SectorConfig.panelsEnabled = !SectorConfig.panelsEnabled;
            SectorConfig.save(); rebuild();
        }, true));

        List<Btn> look = builder.get(1);
        look.add(new Btn(tr("zd.editor.gallery", skinLabel()), () ->
                this.client.setScreen(new SkinGalleryScreen(this))));
        look.add(new Btn(tr("zd.editor.smooth",
                tr(SectorConfig.smoothUI ? "zd.render.smooth" : "zd.render.normal")), () -> {
            SectorConfig.smoothUI = !SectorConfig.smoothUI;
            SectorConfig.save(); MenuSkin.markOpen(); rebuild();
        }, true));
        look.add(new Btn(tr("zd.editor.gradient_btn"), () ->
                this.client.setScreen(new GradientSettingsScreen(this))));
        look.add(new Btn(tr("zd.editor.animations", on(SectorConfig.animationsEnabled)), () -> {
            SectorConfig.animationsEnabled = !SectorConfig.animationsEnabled;
            SectorConfig.save(); MenuSkin.markOpen(); rebuild();
        }));
        look.add(new Btn(tr("zd.editor.anim_speed", SectorConfig.animationSpeed + "%"), () -> {
            SectorConfig.animationSpeed = cycle(SectorConfig.animationSpeed, ANIM_SPEED);
            SectorConfig.save(); MenuSkin.markOpen(); rebuild();
        }, true));
        look.add(new Btn(tr("zd.editor.menu_size", SectorConfig.menuSize + "%"), () -> {
            SectorConfig.menuSize = cycle(SectorConfig.menuSize, SIZE_STEPS);
            SectorConfig.save(); rebuild();
        }));
        if (donut) {
            look.add(new Btn(tr("zd.editor.center_size", SectorConfig.centerSize + "%"), () -> {
                SectorConfig.centerSize = cycle(SectorConfig.centerSize, SIZE_STEPS);
                SectorConfig.save(); MenuSkin.invalidateGeometryCache(); rebuild();
            }, true));
            look.add(new Btn(tr("zd.editor.submenu_mode", modeLabel()), () -> {
                SectorConfig.submenuMode = nextMode();
                SectorConfig.save(); rebuild();
            }));
        }

        List<Btn> nav = builder.get(2);
        nav.add(new Btn(tr("zd.editor.profiles"), () ->
                this.client.setScreen(new ProfileScreen(this))));
        nav.add(new Btn(tr("zd.editor.max_depth", SectorConfig.maxSubmenuDepth), () -> {
            SectorConfig.maxSubmenuDepth = SectorConfig.maxSubmenuDepth >= 6
                    ? 1 : SectorConfig.maxSubmenuDepth + 1;
            SectorConfig.save(); rebuild();
        }, true));

        int totalRows = 0, totalBreaks = 0;
        for (List<Btn> g : builder) {
            totalRows += (g.size() + 1) / 2;
            for (Btn b : g) if (b.spaceAfter()) totalBreaks++;
        }
        int leftContentH = GROUP_COUNT * CAP_H + totalRows * (BTN_H + BTN_GAP)
                + GROUP_COUNT * 6 + (GROUP_COUNT - 1) * 8 + totalBreaks * SECTION_GAP;

        int slotsCount = level.length;
        int slotsContentH = CAP_H + slotsCount * (BTN_H + BTN_GAP)
                + 10 + BTN_H + 4 + BTN_H + BTN_GAP;

        int totalH = Math.max(leftContentH, slotsContentH);
        int availableH = viewBottom - VIEW_TOP;
        maxScrollY = Math.max(0, totalH - availableH);
        if (scrollY > maxScrollY) scrollY = maxScrollY;
        if (scrollY < 0) scrollY = 0;

        int baseY;
        if (maxScrollY > 0) {
            baseY = VIEW_TOP - scrollY;
        } else {
            baseY = VIEW_TOP + (availableH - totalH) / 2;
            if (baseY < VIEW_TOP) baseY = VIEW_TOP;
        }

        int lx = LEFT_X;
        int colGapW = COL_GAP_W;
        int y = baseY;

        for (int g = 0; g < GROUP_COUNT; g++) {
            groupCapY[g] = y;
            y += CAP_H;
            List<Btn> items = builder.get(g);
            for (int i = 0; i < items.size(); i += 2) {
                Btn a = items.get(i);
                boolean rowBreak = a.spaceAfter();
                addButtonInView(a.label(), lx, y, leftColW, BTN_H, a.run(), null);
                if (i + 1 < items.size()) {
                    Btn b = items.get(i + 1);
                    rowBreak = rowBreak || b.spaceAfter();
                    addButtonInView(b.label(), lx + leftColW + colGapW, y, leftColW, BTN_H, b.run(), null);
                }
                y += BTN_H + BTN_GAP;
                if (rowBreak) y += SECTION_GAP;
            }
            y += 6;
            groupBotY[g] = y;
            y += 8;
        }

        int sx = lx + 2 * leftColW + colGapW + 16;
        slotsX = sx;
        int sy = baseY;
        slotsCapY = sy;
        sy += CAP_H;

        for (int i = 0; i < slotsCount; i++) {
            int idx = i;
            addButtonInView(slotLabel(idx), slotsX, sy, slotsW - SWATCH_W - 4, BTN_H,
                    () -> this.client.setScreen(new SlotEditorScreen(this, level, idx, owner)),
                    "zd.sloteditor.open.tip");
            addButtonInView("", slotsX + slotsW - SWATCH_W, sy, SWATCH_W, BTN_H,
                    () -> openNameColorPicker(idx), "zd.editor.color_name.tip");
            sy += BTN_H + BTN_GAP;
        }
        sy += 10;

        if (owner == null) {
            addButtonInView("−", slotsX, sy, 60, BTN_H, () -> {
                SectorConfig.setSectorCount(SectorConfig.sectorCount - 1);
                SectorConfig.save(); level = SectorConfig.sectors; rebuild();
            }, null);
            addButtonInView(tr("zd.editor.count", SectorConfig.sectorCount),
                    slotsX + 65, sy, slotsW - 130, BTN_H, () -> { }, null);
            addButtonInView("+", slotsX + slotsW - 60, sy, 60, BTN_H, () -> {
                SectorConfig.setSectorCount(SectorConfig.sectorCount + 1);
                SectorConfig.save(); level = SectorConfig.sectors; rebuild();
            }, null);
        } else {
            addButtonInView("−", slotsX, sy, 60, BTN_H, () -> {
                owner.children = resize(owner.children, owner.children.length - 1);
                level = owner.children; rebuild();
            }, null);
            addButtonInView(tr("zd.editor.count", owner.children.length),
                    slotsX + 65, sy, slotsW - 130, BTN_H, () -> { }, null);
            addButtonInView("+", slotsX + slotsW - 60, sy, 60, BTN_H, () -> {
                owner.children = resize(owner.children, owner.children.length + 1);
                level = owner.children; rebuild();
            }, null);
        }
        sy += BTN_H + 4;

        boolean armed = pendingReset && System.currentTimeMillis() < confirmUntil;
        addButtonInView(tr(armed ? "zd.editor.reset_confirm" : "zd.editor.reset_all"),
                slotsX, sy, slotsW, BTN_H, () -> {
            if (pendingReset && System.currentTimeMillis() < confirmUntil) {
                SectorConfig.resetAllSectors();
                pendingReset = false; Sounds.select();
            } else {
                pendingReset = true;
                confirmUntil = System.currentTimeMillis() + 5000;
            }
            rebuild();
        }, "zd.editor.reset_all.tip");
        sy += BTN_H + BTN_GAP;
        slotsBotY = sy;

        int footerY = this.height - FOOTER_H;
        int historyX = Math.max(LEFT_X, this.width - 126);
        buttons.add(new ZdFlatButton(tr("zd.editor.undo"), historyX, footerY, 56, 20,
                () -> { if (SectorConfig.undo()) this.client.setScreen(new RadialMenuEditorScreen(null)); }, false));
        btnRects.add(new int[]{historyX, footerY, 56, 20});
        tips.add("zd.editor.undo.tip");
        buttons.add(new ZdFlatButton(tr("zd.editor.redo"), historyX + 60, footerY, 56, 20,
                () -> { if (SectorConfig.redo()) this.client.setScreen(new RadialMenuEditorScreen(null)); }, false));
        btnRects.add(new int[]{historyX + 60, footerY, 56, 20});
        tips.add("zd.editor.redo.tip");
        if (owner != null) {
            zdBtn(tr("zd.back"), LEFT_X, footerY, 100, BTN_H, () -> {
                SectorConfig.save();
                if (parent != null) this.client.setScreen(parent); else this.close();
            });
            zdBtn(tr("zd.done"), LEFT_X + 2 * leftColW + COL_GAP_W - 100, footerY, 100, BTN_H, () -> {
                SectorConfig.save();
                if (parent != null) this.client.setScreen(parent); else this.close();
            });
        } else {
            zdBtn(tr("zd.done"), LEFT_X, footerY, 100, BTN_H, () -> {
                SectorConfig.save(); this.close();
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

    private static String on(boolean v) { return tr(v ? "zd.on" : "zd.off"); }

    private void openNameColorPicker(int idx) {
        SectorConfig.Sector s = level[idx];
        int cur = SectorConfig.nameColorOf(s);
        this.client.setScreen(new ColorPickerScreen(this,
                tr("zd.editor.color_name", idx + 1), cur, true, argb -> {
            s.nameColor = argb;
            SectorConfig.save();
        }));
    }

    private static String skinLabel() {
        return Text.translatable(MenuSkin.current().displayNameKey()).getString();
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

    private void rebuild() { this.clearChildren(); this.init(); }

    private static void border(DrawContext ctx, int x, int y, int w, int h, int color) {
        ctx.fill(x, y, x + w, y + 1, color);
        ctx.fill(x, y + h - 1, x + w, y + h, color);
        ctx.fill(x, y, x + 1, y + h, color);
        ctx.fill(x + w - 1, y, x + w, y + h, color);
    }

    private void groupPanel(DrawContext ctx, int x, int y, int w, int h, int bg, int accent, String title) {
        if (h <= 0) return;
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
                    LEFT_X + leftColW, 26, COL_HINT);
        }

        boolean scissorOk = viewBottom > VIEW_TOP;
        if (scissorOk) ctx.enableScissor(0, VIEW_TOP, this.width, viewBottom);

        int panelW = 2 * leftColW + COL_GAP_W + 12;
        for (int g = 0; g < GROUP_COUNT; g++) {
            int y0 = groupCapY[g] - 3;
            int y1 = groupBotY[g] + 3;
            groupPanel(ctx, LEFT_X - 6, y0, panelW, y1 - y0,
                    GROUP_BG[g], GROUP_ACCENT[g], tr(GROUP_KEYS[g]));
        }
        groupPanel(ctx, slotsX - 6, slotsCapY - 3, slotsW + 12,
                slotsBotY - slotsCapY + 3, 0x60141820, 0xFF7FBFFF,
                tr("zd.editor.group.slots"));

        int swRowY = slotsCapY + CAP_H;
        int swX = slotsX + slotsW - SWATCH_W;
        for (int i = 0; i < level.length; i++) {
            if (swRowY + BTN_H > VIEW_TOP && swRowY < viewBottom) {
                int col = SectorConfig.nameColorOf(level[i]);
                ctx.fill(swX, swRowY, swX + SWATCH_W, swRowY + BTN_H, col);
                border(ctx, swX, swRowY, SWATCH_W, BTN_H, 0xFF404040);
                String a = "A";
                int wA = textRenderer.getWidth(a);
                ctx.drawText(textRenderer, Text.literal(a),
                        swX + (SWATCH_W - wA) / 2,
                        swRowY + (BTN_H - 8) / 2, readableOn(col), false);
            }
            swRowY += BTN_H + BTN_GAP;
        }

        if (scissorOk) ctx.disableScissor();

        if (showPreview && prevW > 0) {
            int py = VIEW_TOP;
            int ph = this.height - py - FOOTER_H - 4;
            int px = this.width - prevW - 12;
            ctx.fill(px, py, px + prevW, py + ph, 0x90101418);
            border(ctx, px, py, prevW, ph, 0xFF40A0FF);
            ctx.drawCenteredTextWithShadow(textRenderer,
                    Text.translatable("zd.editor.preview"), px + prevW / 2, py + 6, 0xFF7FBFFF);

            MenuSkin skin = MenuSkin.current();
            MenuSkin.inSubmenu = owner != null;
            MenuSkin.compactOuter = false;

            int count = level.length;
            int cx = px + prevW / 2;
            int cy = py + ph / 2;
            int avail = Math.min(prevW, ph) / 2 - 20;
            int radius = skin == MenuSkin.CUSTOM ? 0
                    : (int) Math.round(Math.max(30, Math.min(
                            skin.layoutRadius(count, prevW, ph), avail)) * MenuSkin.openScale());

            skin.drawBackground(ctx, count, cx, cy, radius);
            for (int i = 0; i < count; i++) {
                skin.drawAt(ctx, i, count, cx, cy, radius, COL_SECTOR);
            }

            int hoverIdx = skin.pickIndex(mouseX, mouseY, count, cx, cy, radius);
            if (hoverIdx >= 0) {
                MenuSkin.hoverSectorType = level[hoverIdx].type;
                MenuSkin.hoverChanged(hoverIdx);
                MenuSkin.drawSectorGlow(ctx, skin, hoverIdx, count, cx, cy, radius);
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
                    String label = (c.name != null && !c.name.isEmpty()) ? c.name
                            : (SectorConfig.emptyNumbers ? String.valueOf(i + 1) : "");
                    if (!label.isEmpty()) {
                        int col = SectorConfig.nameColorOf(c);
                        int wTxt = textRenderer.getWidth(label);
                        ctx.drawText(textRenderer, Text.literal(label),
                                midX - wTxt / 2, midY - 4, col, false);
                    }
                }
            }
        }

        if (pendingReset && System.currentTimeMillis() >= confirmUntil) {
            pendingReset = false; rebuild();
        }

        if (maxScrollY > 0) {
            int trackX = this.width - 6;
            int trackTop = VIEW_TOP;
            int trackBottom = viewBottom;
            if (trackBottom > trackTop) {
                ctx.fill(trackX, trackTop, trackX + 3, trackBottom, 0x40202028);
                int trackH = trackBottom - trackTop;
                int thumbH = Math.max(16, trackH * trackH / (trackH + maxScrollY));
                int thumbY = trackTop + (trackH - thumbH) * scrollY / Math.max(1, maxScrollY);
                ctx.fill(trackX, thumbY, trackX + 3, thumbY + thumbH, 0xFF7FBFFF);
            }
        }

        for (ZdFlatButton b : buttons) b.render(ctx, textRenderer, mouseX, mouseY);
        ZdTip.render(ctx, textRenderer, mouseX, mouseY,
                buttons, btnRects, tips, this.width, this.height);
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        int mx = (int) click.x();
        int my = (int) click.y();
        if (pendingReset && System.currentTimeMillis() >= confirmUntil) pendingReset = false;
        for (ZdFlatButton b : buttons) {
            if (b.contains(mx, my)) { b.click(); return true; }
        }
        return super.mouseClicked(click, doubled);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontal, double vertical) {
        if (maxScrollY > 0) {
            int before = scrollY;
            scrollY = Math.max(0, Math.min(maxScrollY, scrollY - (int) (vertical * 24)));
            if (scrollY != before) { rebuild(); return true; }
        }
        return super.mouseScrolled(mouseX, mouseY, horizontal, vertical);
    }

    @Override
    public void removed() {
        super.removed();
        SectorConfig.save();
    }
}