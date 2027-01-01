package radialmenu.zd.client;

import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.KeyInput;
import net.minecraft.client.input.CharInput;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class SkinGalleryScreen extends Screen {
    private static final int CARD_GAP = 8;
    private static final int THUMB_SLOTS = 3;
    private static final int CONTENT_TOP = 46;
    private static final int FOOTER_H = 36;
    private static final int SCROLL_STEP = 30;

    private static final int COL_SECTOR = 0x60808080;
    private static final int ACCENT = 0xFF7FBFFF;

    private final Screen parent;
    private final List<ZdFlatButton> buttons = new ArrayList<>();
    private final List<int[]> btnRects = new ArrayList<>();
    private final List<String> tips = new ArrayList<>();

    private int cols = 2;
    private int cardW = 240;
    private int cardH = 92;
    private int gridX, gridY;
    private int scrollY = 0;
    private int maxScrollY = 0;

    private record Entry(String title, String desc, MenuSkin skin,
                         List<SkinPresets.Cell> cells) {}

    private final List<Entry> entries = new ArrayList<>();

    private boolean creating = false;
    private ZdTextField nameField;
    private ZdTextField descField;
    private int panelY, panelH, panelW;

    private String status = "";
    private long statusUntil = 0;

    private int hoverCard = -1;

    private void setStatus(String s) {
        status = s;
        statusUntil = System.currentTimeMillis() + 4000;
    }

    public SkinGalleryScreen(Screen parent) {
        super(Text.translatable("zd.gallery.title"));
        this.parent = parent;
        MenuSkin.markOpen();
    }

    private static String tr(String key, Object... args) {
        return Text.translatable(key, args).getString();
    }

    @Override
    public boolean shouldPause() { return false; }

    @Override
    public boolean shouldCloseOnEsc() { return !creating; }

    private void zdBtn(String label, int x, int y, int w, int h, Runnable action) {
        zdBtn(label, x, y, w, h, action, null);
    }

    private void zdBtn(String label, int x, int y, int w, int h, Runnable action, String tip) {
        buttons.add(new ZdFlatButton(label, x, y, w, h, action));
        btnRects.add(new int[]{x, y, w, h});
        tips.add(tip);
    }

    private void rebuild() {
        this.clearChildren();
        this.init();
    }
    
    private static int previewCount() {
        return Math.max(4, Math.min(8, SectorConfig.sectorCount));
    }

    private int contentBottom() {
        return this.height - FOOTER_H;
    }

    @Override
    protected void init() {
        buttons.clear();
        btnRects.clear();
        tips.clear();
        entries.clear();

        cols = this.width >= 900 ? 3 : (this.width >= 520 ? 2 : 1);
        int maxCardW = cols == 3 ? 210 : (cols == 2 ? 240 : this.width - 20);
        cardW = Math.max(120, maxCardW);

        for (MenuSkin s : MenuSkin.values()) {
            if (s == MenuSkin.CUSTOM) continue;
            entries.add(new Entry(
                    tr(s.displayNameKey()),
                    tr("zd.skin.desc." + s.name().toLowerCase(Locale.ROOT)),
                    s, null));
        }
        for (SkinPresets.Preset p : SkinPresets.all()) {
            entries.add(new Entry(p.name,
                    p.desc == null || p.desc.isEmpty() ? "—" : p.desc,
                    MenuSkin.CUSTOM, p.cells));
        }

        int total = entries.size();
        int rowsNeeded = Math.max(1, (total + cols - 1) / cols);
        int viewH = contentBottom() - CONTENT_TOP;
        int byFit = (viewH - (rowsNeeded - 1) * CARD_GAP) / rowsNeeded;
        cardH = Math.max(68, Math.min(92, byFit));

        int totalGridH = rowsNeeded * cardH + Math.max(0, rowsNeeded - 1) * CARD_GAP;
        maxScrollY = Math.max(0, totalGridH - viewH);
        if (scrollY > maxScrollY) scrollY = maxScrollY;
        if (scrollY < 0) scrollY = 0;

        int gridW = cols * cardW + (cols - 1) * CARD_GAP;
        gridX = Math.max(10, (this.width - gridW) / 2);
        gridY = CONTENT_TOP;

        zdBtn(tr("zd.gallery.create"), gridX, 22, 150, 20, () -> {
            creating = true;
            rebuild();
        }, "zd.gallery.create.tip");
        zdBtn(tr("zd.gallery.import"), gridX + 156, 22, 130, 20, () -> {
            int n = SkinPresets.importAll();
            setStatus(tr("zd.gallery.status_import", n));
            Sounds.select();
            rebuild();
        }, "zd.gallery.import.tip");

        zdBtn(tr("zd.back"), 12, this.height - 26, 102, 20, () -> {
            SectorConfig.save();
            if (parent != null) this.client.setScreen(parent); else this.close();
        });
        zdBtn(tr("zd.done"), this.width - 114, this.height - 26, 102, 20, () -> {
            SectorConfig.save();
            this.close();
        });

        for (int i = 0; i < entries.size(); i++) {
            Entry e = entries.get(i);
            int cy = cardY(i);
            int bx = cardX(i) + 8;
            int by = cy + cardH - 18;

            if (by + 14 < CONTENT_TOP || by > contentBottom()) continue;

            if (e.cells() != null) {
                int idx = i;
                zdBtn(tr("zd.gallery.choose"), bx, by, 64, 14, () -> applyEntry(idx),
                        "zd.gallery.choose.tip");
                zdBtn(tr("zd.gallery.edit_btn"), bx + 68, by, 60, 14, () -> editEntry(idx),
                        "zd.gallery.edit_btn.tip");
                zdBtn("⇲", bx + 132, by, 20, 14, () -> exportEntry(idx),
                        "zd.gallery.export.tip");
                zdBtn("✕", bx + 156, by, 20, 14, () -> deleteEntry(idx),
                        "zd.gallery.delete.tip");
            } else {
                int idx = i;
                zdBtn(tr("zd.gallery.choose"), bx, by, 64, 14, () -> applyEntry(idx),
                        "zd.gallery.choose.tip");
            }
        }

        if (creating) {
            panelW = Math.min(380, this.width - 20);
            panelH = 180;
            panelY = Math.max(40, this.height / 2 - 90);
            int px = this.width / 2 - panelW / 2;
            nameField = new ZdTextField(px + 20, panelY + 46, panelW - 40, 20, 24);
            descField = new ZdTextField(px + 20, panelY + 96, panelW - 40, 20, 64);

            int btnW = Math.min(150, (panelW - 48) / 2);
            int btnY = panelY + panelH - 30;
            zdBtn(tr("zd.gallery.save"), px + 20, btnY, btnW, 20, this::savePreset);
            zdBtn(tr("zd.gallery.cancel"), px + panelW - 20 - btnW, btnY, btnW, 20, () -> {
                creating = false;
                rebuild();
            });
        }
    }

    private int cardX(int i) {
        return gridX + (i % cols) * (cardW + CARD_GAP);
    }

    private int cardY(int i) {
        return gridY + (i / cols) * (cardH + CARD_GAP) - scrollY;
    }

    private boolean cardAt(int mx, int my, int i) {
        if (my < CONTENT_TOP || my >= contentBottom()) return false;
        int x = cardX(i);
        int y = cardY(i);
        return mx >= x && mx < x + cardW && my >= y && my < y + cardH;
    }

    private void applyEntry(int i) {
        Entry e = entries.get(i);
        if (e.cells() != null) {
            SkinPresets.apply(findByName(e.title()));
        } else {
            SectorConfig.skin = e.skin().name();
            SkinPresets.clearActiveCustom();
            MenuSkin.invalidateGeometryCache();
        }
        SectorConfig.save();
        Sounds.select();
        rebuild();
    }

    private void editEntry(int i) {
        SkinPresets.beginEditing(entries.get(i).title());
        Sounds.select();
        this.client.setScreen(new RadialLayoutEditorScreen(this));
    }

    private void exportEntry(int i) {
        SkinPresets.export(entries.get(i).title());
        setStatus(tr("zd.gallery.status_export", entries.get(i).title()));
        Sounds.select();
    }

    private void deleteEntry(int i) {
        String name = entries.get(i).title();
        SkinPresets.delete(name);
        setStatus(tr("zd.gallery.status_deleted", name));
        Sounds.select();
        rebuild();
    }

    private void savePreset() {
        String name = nameField.getText().trim();
        if (name.isEmpty()) name = tr("zd.preset.auto", 1);
        SkinPresets.Preset p = SkinPresets.save(name, descField.getText().trim());
        Sounds.select();
        creating = false;
        SkinPresets.apply(p);
        setStatus(tr("zd.gallery.status_created", p.name));
        SkinPresets.beginEditing(p.name);
        this.client.setScreen(new RadialLayoutEditorScreen(this));
    }

    private static SectorConfig.CustomCell cellFor(List<SkinPresets.Cell> cells, int i, int count) {
        if (cells != null && i < cells.size() && cells.get(i) != null) {
            SkinPresets.Cell pc = cells.get(i);
            SectorConfig.CustomCell tmp = new SectorConfig.CustomCell();
            tmp.dx = pc.dx;
            tmp.dy = pc.dy;
            tmp.w = pc.w;
            tmp.h = pc.h;
            tmp.color = pc.color;
            tmp.shape = pc.shape;
            tmp.shapeRef = pc.shapeRef;
            tmp.shapeMask = pc.shapeMask;
            return tmp;
        }
        return SectorConfig.copyCell(MenuSkin.defaultCell(i, count));
    }

    private void drawMini(DrawContext ctx, MenuSkin skin, List<SkinPresets.Cell> cells,
                          int cx, int cy, boolean hovered, int boxW, int boxH) {
        MenuSkin.inSubmenu = false;
        MenuSkin.compactOuter = false;

        if (skin == MenuSkin.CUSTOM) {
            int n = Math.min(THUMB_SLOTS, cells == null ? 0 : cells.size());
            List<SectorConfig.CustomCell> drawn = new ArrayList<>();
            for (int i = 0; i < n; i++) {
                drawn.add(cellFor(cells, i, Math.max(1, n)));
            }
            if (drawn.isEmpty()) {
                drawn.add(SectorConfig.copyCell(MenuSkin.defaultCell(0, 1)));
            }
            double minX = Double.MAX_VALUE, maxX = -Double.MAX_VALUE;
            double minY = Double.MAX_VALUE, maxY = -Double.MAX_VALUE;
            for (SectorConfig.CustomCell c : drawn) {
                minX = Math.min(minX, c.dx - c.w / 2.0);
                maxX = Math.max(maxX, c.dx + c.w / 2.0);
                minY = Math.min(minY, c.dy - c.h / 2.0);
                maxY = Math.max(maxY, c.dy + c.h / 2.0);
            }
            double bw = Math.max(1, maxX - minX);
            double bh = Math.max(1, maxY - minY);
            double s = Math.min((boxW - 10) / bw, (boxH - 10) / bh);
            s = Math.max(0.08, Math.min(0.5, s));
            double midX = (minX + maxX) / 2;
            double midY = (minY + maxY) / 2;
            for (int i = 0; i < drawn.size(); i++) {
                SectorConfig.CustomCell c = drawn.get(i);
                int w = Math.max(2, (int) Math.round(c.w * s));
                int h = Math.max(2, (int) Math.round(c.h * s));
                int px = cx + (int) Math.round((c.dx - midX) * s) - w / 2;
                int py = cy + (int) Math.round((c.dy - midY) * s) - h / 2;
                MenuSkin.CUSTOM.drawSector(ctx, i, drawn.size(), px, py, w, h, c.color);
            }
            if (hovered) ctx.fill(cx - 3, cy - 3, cx + 3, cy + 3, 0x60FFFFFF);
            return;
        }

        int count = THUMB_SLOTS;
        int radius = (int) Math.round(
                Math.min(skin.layoutRadius(count, boxW, boxH),
                        Math.min(boxW, boxH) / 2.0 - 8) * 0.72);
        radius = Math.max(8, radius);
        for (int i = 0; i < count; i++) {
            skin.drawAt(ctx, i, count, cx, cy, radius, COL_SECTOR);
        }
        if (hovered) {
            MenuSkin.drawSectorGlow(ctx, skin, 0, count, cx, cy, radius);
            skin.drawAt(ctx, 0, count, cx, cy, radius, MenuSkin.HOVER_MARK);
        }
    }

    private String trim(String s, int w) {
        String shown = s == null ? "" : s;
        while (textRenderer.getWidth(shown) > w && shown.length() > 1) {
            shown = shown.substring(0, shown.length() - 2) + "…";
        }
        return shown;
    }

    private static void border(DrawContext ctx, int x, int y, int w, int h, int color) {
        ctx.fill(x, y, x + w, y + 1, color);
        ctx.fill(x, y + h - 1, x + w, y + h, color);
        ctx.fill(x, y, x + 1, y + h, color);
        ctx.fill(x + w - 1, y, x + w, y + h, color);
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.render(ctx, mouseX, mouseY, delta);
        ctx.drawCenteredTextWithShadow(textRenderer, this.title, this.width / 2, 14, 0xFFFFFF);

        int count = previewCount();
        hoverCard = -1;
        if (!creating) {
            for (int i = 0; i < entries.size(); i++) {
                if (cardAt(mouseX, mouseY, i)) hoverCard = i;
            }
        }

        String curId = SectorConfig.skin == null ? "" : SectorConfig.skin;
        String editing = SkinPresets.editingName();
        int selectedIdx = -1;
        for (int i = 0; i < entries.size(); i++) {
            Entry e = entries.get(i);
            if (e.cells() != null) {
                if ("CUSTOM".equalsIgnoreCase(curId)
                        && SkinPresets.activeCustom().equals(e.title())) {
                    selectedIdx = i;
                }
            } else if (e.skin().name().equalsIgnoreCase(curId)) {
                selectedIdx = i;
            }
        }

        boolean clip = contentBottom() > CONTENT_TOP;
        if (clip) ctx.enableScissor(0, CONTENT_TOP, this.width, contentBottom());

        for (int i = 0; i < entries.size(); i++) {
            Entry e = entries.get(i);
            int x = cardX(i);
            int y = cardY(i);
            if (y + cardH < CONTENT_TOP || y > contentBottom()) continue;

            boolean hover = i == hoverCard;
            boolean selected = i == selectedIdx;
            boolean isEditing = e.cells() != null && e.title().equals(editing);

            ctx.fill(x, y, x + cardW, y + cardH,
                    selected ? 0x90182C48 : 0x90101418);
            border(ctx, x, y, cardW, cardH,
                    isEditing ? 0xFFFFB84D : selected ? ACCENT : hover ? 0xFF40A0FF : 0xFF404040);

            MenuSkin skin = e.skin();
            int miniW = cardW / 2;
            int areaH = cardH - 20;

            ctx.enableScissor(x + 1, y + 1, x + miniW + 2, y + cardH - 19);
            drawMini(ctx, skin, e.cells(), x + miniW / 2 + 2, y + areaH / 2 + 1,
                    hover, miniW, areaH);
            ctx.disableScissor();

            int tx = x + miniW + 10;
            int tw = cardW - (tx - x) - 8;

            ctx.drawText(textRenderer, Text.literal(trim(e.title(), tw)),
                    tx, y + 10, selected ? ACCENT : 0xFFFFFFFF, false);
            ctx.drawText(textRenderer, Text.literal(trim(e.desc(), tw)),
                    tx, y + 24, 0xFF909090, false);

            if (selected) {
                ctx.drawText(textRenderer, Text.literal(tr("zd.gallery.selected")),
                        tx, y + 38, 0xFF3BC46B, false);
            } else {
                ctx.drawText(textRenderer,
                        Text.literal(tr("zd.gallery.sectors", count)),
                        tx, y + 38, 0xFF707070, false);
            }

            if (isEditing) {
                ctx.drawText(textRenderer, Text.literal("✎"),
                        x + cardW - 14, y + 4, 0xFFFFB84D, false);
            }
        }

        if (clip) ctx.disableScissor();

        if (maxScrollY > 0 && !creating) {
            int trackX = this.width - 6;
            int trackTop = CONTENT_TOP;
            int trackBottom = contentBottom();
            if (trackBottom > trackTop) {
                ctx.fill(trackX, trackTop, trackX + 3, trackBottom, 0x40202028);
                int trackH = trackBottom - trackTop;
                int thumbH = Math.max(16, trackH * trackH / (trackH + maxScrollY));
                int thumbY = trackTop + (trackH - thumbH) * scrollY / Math.max(1, maxScrollY);
                ctx.fill(trackX, thumbY, trackX + 3, thumbY + thumbH, 0xFF7FBFFF);
            }
        }

        if (creating) {
            ctx.fill(0, 0, this.width, this.height, 0xA0101018);
            int px = this.width / 2 - panelW / 2;
            ctx.fill(px, panelY, px + panelW, panelY + panelH, 0xE0101418);
            border(ctx, px, panelY, panelW, panelH, ACCENT);
            ctx.drawCenteredTextWithShadow(textRenderer,
                    Text.translatable("zd.gallery.create"),
                    px + panelW / 2, panelY + 10, ACCENT);
            ctx.drawText(textRenderer, Text.translatable("zd.gallery.name"),
                    px + 20, panelY + 32, 0xFFA0A0A0, false);
            if (nameField != null) nameField.render(ctx, mouseX, mouseY);
            ctx.drawText(textRenderer, Text.translatable("zd.gallery.desc"),
                    px + 20, panelY + 82, 0xFFA0A0A0, false);
            if (descField != null) descField.render(ctx, mouseX, mouseY);

            for (ZdFlatButton b : buttons) {
                if (b.x >= px && b.x < px + panelW
                        && b.y >= panelY && b.y < panelY + panelH) {
                    b.render(ctx, textRenderer, mouseX, mouseY);
                }
            }
            return;
        }

        if (System.currentTimeMillis() < statusUntil) {
            ctx.drawCenteredTextWithShadow(textRenderer, Text.literal(status),
                    this.width / 2, this.height - 42, 0xFF3BC46B);
        }

        for (ZdFlatButton b : buttons) b.render(ctx, textRenderer, mouseX, mouseY);
        ZdTip.render(ctx, textRenderer, mouseX, mouseY,
                buttons, btnRects, tips, this.width, this.height);
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        int mx = (int) click.x();
        int my = (int) click.y();

        if (creating) {
            int px = this.width / 2 - panelW / 2;
            boolean inPanel = mx >= px && mx < px + panelW
                    && my >= panelY && my < panelY + panelH;
            if (inPanel) {
                for (ZdFlatButton b : buttons) {
                    if (b.contains(mx, my)) { b.click(); return true; }
                }
                if (nameField != null) nameField.setFocused(nameField.contains(mx, my));
                if (descField != null) descField.setFocused(descField.contains(mx, my));
            } else {
                if (nameField != null) nameField.setFocused(false);
                if (descField != null) descField.setFocused(false);
            }
            return true;
        }

        for (ZdFlatButton b : buttons) {
            if (b.contains(mx, my)) { b.click(); return true; }
        }

        for (int i = 0; i < entries.size(); i++) {
            if (cardAt(mx, my, i)) {
                // Клик по телу карточки (не по кнопкам — они уже обработаны выше)
                applyEntry(i);
                return true;
            }
        }
        return super.mouseClicked(click, doubled);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontal, double vertical) {
        if (maxScrollY > 0 && !creating) {
            int before = scrollY;
            scrollY = Math.max(0, Math.min(maxScrollY, scrollY - (int) (vertical * SCROLL_STEP)));
            if (scrollY != before) {
                rebuild();
                return true;
            }
        }
        return super.mouseScrolled(mouseX, mouseY, horizontal, vertical);
    }

    private static SkinPresets.Preset findByName(String name) {
        for (SkinPresets.Preset p : SkinPresets.all()) {
            if (p.name.equals(name)) return p;
        }
        return null;
    }

    @Override
    public boolean charTyped(CharInput input) {
        if (creating) {
            if (nameField != null && nameField.isFocused() && nameField.charTyped(input)) return true;
            if (descField != null && descField.isFocused() && descField.charTyped(input)) return true;
        }
        return super.charTyped(input);
    }

    @Override
    public boolean keyPressed(KeyInput input) {
        if (creating) {
            if (nameField != null && nameField.isFocused() && nameField.keyPressed(input)) return true;
            if (descField != null && descField.isFocused() && descField.keyPressed(input)) return true;
        }
        return super.keyPressed(input);
    }

    @Override
    public void removed() {
        super.removed();
        SectorConfig.save();
    }
}