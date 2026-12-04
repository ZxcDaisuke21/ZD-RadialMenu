package radialmenu.zd.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.KeyInput;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.List;

public class ProfileScreen extends Screen {
    private static final int W = 250;

    private final Screen parent;
    private final List<ZdFlatButton> buttons = new ArrayList<>();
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
        buttons.add(new ZdFlatButton(label, x, y, w, h, action));
    }

    private void refresh() {
        names = SectorConfig.profileNames();
        this.clearChildren();
        this.init();
    }

    @Override
    protected void init() {
        buttons.clear();
        int x0 = this.width / 2 - W / 2;
        int y = 40;
        fieldY = y;
        nameField = new ZdTextField(x0 + 90, y, W - 90, 20, 24);
        zdBtn(tr("zd.profiles.save"), x0, y, 86, 20, this::saveCurrent);
        y += 30;

        for (int i = 0; i < names.size(); i++) {
            String nm = names.get(i);
            zdBtn(tr("zd.profiles.load"), x0 + W - 172, y, 84, 20, () -> loadProfile(nm));
            zdBtn(tr("zd.profiles.delete"), x0 + W - 84, y, 84, 20, () -> deleteProfile(nm));
            y += 24;
        }

        zdBtn(tr("zd.back"), x0, this.height - 26, 100, 20, () -> this.client.setScreen(parent));
    }

    private static String tr(String key, Object... args) {
        return Text.translatable(key, args).getString();
    }

    private void saveCurrent() {
        String name = nameField.getText();
        if (name.isEmpty()) {
            int n = 1;
            while (names.contains(tr("zd.profiles.auto", n))) n++;
            name = tr("zd.profiles.auto", n);
        }
        SectorConfig.saveProfile(name);
        status = tr("zd.profiles.saved", name);
        Sounds.select();
        refresh();
    }

    private void loadProfile(String name) {
        if (SectorConfig.loadProfile(name)) {
            Sounds.select();

            MinecraftClient.getInstance().setScreen(new RadialMenuEditorScreen(null));
        } else {
            status = tr("zd.profiles.error");
            refresh();
        }
    }

    private void deleteProfile(String name) {
        if (SectorConfig.deleteProfile(name)) {
            status = tr("zd.profiles.deleted", name);
        } else {
            status = tr("zd.profiles.error");
        }
        refresh();
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.render(ctx, mouseX, mouseY, delta);

        int x0 = this.width / 2 - W / 2;
        ctx.drawCenteredTextWithShadow(textRenderer, this.title, this.width / 2, 14, 0xFFFFFF);

        ctx.drawTextWithShadow(textRenderer, Text.translatable("zd.profiles.name"),
                x0, fieldY + 6, 0xFFA0A0A0);
        nameField.render(ctx, mouseX, mouseY);

        int y = fieldY + 30;
        if (names.isEmpty()) {
            ctx.drawCenteredTextWithShadow(textRenderer,
                    Text.translatable("zd.profiles.none"), this.width / 2, y + 8, 0xFF808080);
        } else {
            for (String nm : names) {
                ctx.drawTextWithShadow(textRenderer, Text.literal(nm), x0 + 4, y + 6, 0xFFFFFFFF);
                y += 24;
            }
        }

        if (!status.isEmpty()) {
            ctx.drawCenteredTextWithShadow(textRenderer, Text.literal(status),
                    this.width / 2, this.height - 44, 0xFF7FBFFF);
        }
        ctx.drawCenteredTextWithShadow(textRenderer,
                Text.translatable("zd.profiles.enter"), this.width / 2, this.height - 56, 0xFF808080);

        for (ZdFlatButton b : buttons) {
            b.render(ctx, textRenderer, mouseX, mouseY);
        }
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
    public boolean keyPressed(KeyInput input) {
        if (nameField.keyPressed(input)) return true;
        return super.keyPressed(input);
    }
}
