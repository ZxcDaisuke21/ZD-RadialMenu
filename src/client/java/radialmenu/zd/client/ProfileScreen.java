package radialmenu.zd.client;

import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.KeyInput;
import net.minecraft.client.input.CharInput;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.List;

public class ProfileScreen extends Screen {
    private static final int W = 440;

    private final Screen parent;
    private int panelX;
    private int panelW;
    private final List<ZdFlatButton> buttons = new ArrayList<>();
    private final List<int[]> btnRects = new ArrayList<>();
    private final List<String> tips = new ArrayList<>();
    private ZdTextField nameField;
    private int fieldY;
    private List<String> names = new ArrayList<>();
    private String status = "";

    public ProfileScreen(Screen parent) {
        super(Text.translatable("zd.profiles.title"));
        this.parent = parent;
        names = SectorConfig.profileNames();
    }

    @Override
    public boolean shouldPause() {
        return false;
    }

    private void zdBtn(String label, int x, int y, int w, int h, Runnable action) {
        zdBtn(label, x, y, w, h, action, null);
    }

    private void zdBtn(String label, int x, int y, int w, int h, Runnable action, String tip) {
        buttons.add(new ZdFlatButton(label, x, y, w, h, action));
        btnRects.add(new int[]{x, y, w, h});
        tips.add(tip);
    }

    private void refresh() {
        names = SectorConfig.profileNames();
        this.clearChildren();
        this.init();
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
        panelW = Math.max(180, Math.min(W, this.width - 24));
        panelX = Math.max(8, (this.width - panelW) / 2);
        int x0 = panelX;
        int y = 34;
        fieldY = y;
        nameField = new ZdTextField(x0 + 90, y, Math.max(80, panelW - 90), 20, 24);
        zdBtn(tr("zd.profiles.save"), x0, y, 86, 20, this::saveCurrent,
                "zd.profiles.save.tip");
        y += 28;

        int rowH = 44;
        int avail = this.height - 86 - y;
        int maxRows = Math.max(1, avail / rowH);
        if (names.size() > maxRows) {
            names = names.subList(0, maxRows);
        }

        for (String nm : names) {
            String cur = nm;
            int actionGap = 2;
            int actionW = (panelW - actionGap * 4) / 5;
            int actionY = y + 20;
            zdBtn(tr("zd.profiles.load"), x0, actionY, actionW, 20, () -> loadProfile(cur),
                    "zd.profiles.load.tip");
            zdBtn(tr("zd.profiles.copy"), x0 + actionW + actionGap, actionY, actionW, 20, () -> copyProfile(cur),
                    "zd.profiles.copy.tip");
            zdBtn(tr("zd.profiles.rename"), x0 + (actionW + actionGap) * 2, actionY, actionW, 20, () -> renameProfile(cur),
                    "zd.profiles.rename.tip");
            zdBtn(tr("zd.profiles.export"), x0 + (actionW + actionGap) * 3, actionY, actionW, 20, () -> exportProfile(cur),
                    "zd.profiles.export.tip");
            zdBtn(tr("zd.profiles.delete"), x0 + (actionW + actionGap) * 4, actionY, actionW, 20, () -> deleteProfile(cur),
                    "zd.profiles.delete.tip");
            y += rowH;
        }

        zdBtn(tr("zd.profiles.import"), x0, this.height - 50, 150, 20, this::importAll,
                "zd.profiles.import.tip");
        int footerW = Math.max(72, (panelW - 8) / 2);
        zdBtn(tr("zd.back"), x0, this.height - 26, footerW, 20, () -> this.client.setScreen(parent));
        zdBtn(tr("zd.done"), x0 + panelW - footerW, this.height - 26, footerW, 20, () -> this.client.setScreen(parent));
    }

    private static String tr(String key, Object... args) {
        return Text.translatable(key, args).getString();
    }

    private void status(boolean ok, String okKey, String arg) {
        status = ok ? tr(okKey, arg) : tr("zd.profiles.error");
    }

    private void saveCurrent() {
        String name = nameField.getText();
        if (name.isEmpty()) {
            int n = 1;
            while (names.contains(tr("zd.profiles.auto", n))) n++;
            name = tr("zd.profiles.auto", n);
        }
        SectorConfig.saveProfile(name);
        status(true, "zd.profiles.saved", name);
        Sounds.select();
        refresh();
    }

    private void loadProfile(String name) {
        if (SectorConfig.loadProfile(name)) {
            Sounds.select();
            status(true, "zd.profiles.loaded", name);
        } else {
            status(false, "", "");
        }
        refresh();
    }

    private void deleteProfile(String name) {
        status(SectorConfig.deleteProfile(name), "zd.profiles.deleted", name);
        refresh();
    }

    private void copyProfile(String name) {
        String target = nameField.getText();
        if (target.isEmpty()) target = tr("zd.profiles.auto", 1);
        int n = 1;
        String base = target;
        while (SectorConfig.profileNames().contains(target)) {
            target = base + " (" + (++n) + ")";
        }
        status(SectorConfig.copyProfile(name, target), "zd.profiles.copied", target);
        Sounds.select();
        refresh();
    }

    private void renameProfile(String name) {
        String target = nameField.getText();
        if (target.isEmpty()) {
            status(false, "", "");
        } else {
            status(SectorConfig.renameProfile(name, target), "zd.profiles.renamed", target);
            Sounds.select();
        }
        refresh();
    }

    private void exportProfile(String name) {
        status(SectorConfig.exportProfile(name), "zd.profiles.exported", name);
        refresh();
    }

    private void importAll() {
        int n = SectorConfig.importProfiles();
        status = n > 0 ? tr("zd.profiles.imported", n) : tr("zd.profiles.error");
        refresh();
    }

    private int rowY(int i) {
        return fieldY + 28 + i * 44;
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.render(ctx, mouseX, mouseY, delta);

        int x0 = panelX;
        ctx.drawCenteredTextWithShadow(textRenderer, this.title, this.width / 2, 12, 0xFFFFFF);

        ctx.drawTextWithShadow(textRenderer, Text.translatable("zd.profiles.name"),
                x0, fieldY - 12, 0xFFA0A0A0);
        nameField.render(ctx, mouseX, mouseY);

        for (int i = 0; i < names.size(); i++) {
            String nm = names.get(i);
            String shown = nm;
            while (textRenderer.getWidth(shown) > panelW - 8 && shown.length() > 1) {
                shown = shown.substring(0, shown.length() - 1) + "…";
            }
            ctx.drawTextWithShadow(textRenderer, Text.literal(shown),
                    x0, rowY(i) + 2, 0xFFFFFFFF);
        }

        if (!status.isEmpty()) {
            ctx.drawCenteredTextWithShadow(textRenderer, Text.literal(status),
                    this.width / 2, this.height - 74, 0xFF7FBFFF);
        }
        ctx.drawCenteredTextWithShadow(textRenderer,
                Text.translatable("zd.profiles.enter"), this.width / 2, this.height - 60, 0xFF808080);

        for (ZdFlatButton b : buttons) {
            b.render(ctx, textRenderer, mouseX, mouseY);
        }
        ZdTip.render(ctx, textRenderer, mouseX, mouseY,
                buttons, btnRects, tips, this.width, this.height);
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        int mx = (int) click.x();
        int my = (int) click.y();
        nameField.setFocused(nameField.contains(mx, my));
        for (ZdFlatButton b : buttons) {
            if (b.contains(mx, my)) {
                b.click();
                return true;
            }
        }
        return super.mouseClicked(click, doubled);
    }

    @Override
    public boolean charTyped(CharInput input) {
        if (nameField != null && nameField.isFocused() && nameField.charTyped(input)) {
            
            return true;
        }
        return super.charTyped(input);
    }

    @Override
    public boolean keyPressed(KeyInput input) {
        if (nameField.keyPressed(input)) return true;
        return super.keyPressed(input);
    }
}
