package radialmenu.zd.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.KeyInput;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

public class RadialMenuScreen extends Screen {
    private static final int COL_SECTOR = 0x60808080;
    private static final int COL_HOVER = 0x80FFFFFF;
    private static final int COL_TEXT = 0xFFFFFFFF;
    private static final int COL_HINT = 0xFFFFFF55;
    private static final int COL_ACTION = 0xFFA0A0A0;
    private static final int COL_ERROR = 0xFFFF5555;

    private static final int BTN_W = 110;
    private static final int BTN_H = 20;
    private static final int BTN_MARGIN = 8;

    private final List<SectorConfig.Sector[]> levels = new ArrayList<>();
    private final List<SectorConfig.Sector> owners = new ArrayList<>();

    private int lastHover = -1;
    private boolean closing = false;

    public RadialMenuScreen() {
        super(Text.translatable("zd.menu.title"));
        levels.add(SectorConfig.sectors);
        owners.add(null);
        MenuSkin.markOpen();
    }

    public static void open() {
        MinecraftClient.getInstance().setScreen(new RadialMenuScreen());
    }

    public static void openAt(int owner) {
        MinecraftClient.getInstance().setScreen(new RadialMenuEditorScreen(null, owner));
    }

    private static String tr(String key, Object... args) {
        return Text.translatable(key, args).getString();
    }

    @Override
    public boolean shouldPause() {
        return false;
    }

    @Override
    public void close() {
        if (!closing) {
            closing = true;
            MenuSkin.markClose();
        }
    }

    private void reallyClose() {
        MenuSkin.clearClose();
        super.close();
    }

    private void goBack() {
        if (levels.size() > 1) {
            Sounds.closeSubmenu();
            levels.remove(levels.size() - 1);
            owners.remove(owners.size() - 1);
            lastHover = -1;
        } else {
            close();
        }
    }

    private SectorConfig.Sector[] current() {
        return levels.get(levels.size() - 1);
    }

    private SectorConfig.Sector currentOwner() {
        return owners.get(owners.size() - 1);
    }

    private int layoutRadius() {
        return (int) Math.round(
                MenuSkin.current().layoutRadius(current().length, width, height)
                        * SectorConfig.menuScale());
    }

    private int settingsX() {
        return width - BTN_W - BTN_MARGIN;
    }

    private int settingsY() {
        return height - BTN_H - BTN_MARGIN;
    }

    private boolean mouseOnSettings(int mx, int my) {
        return mx >= settingsX() && mx < settingsX() + BTN_W
                && my >= settingsY() && my < settingsY() + BTN_H;
    }

    private boolean submenuSeparate() {
        return levels.size() > 1 && SectorConfig.submenuMode.equals("SEPARATE");
    }

    private void drawSectorLabel(DrawContext ctx, String label, int cx, int y,
                                 SectorConfig.Sector s) {
        int maxWidth = Math.max(28, Math.min(112, layoutRadius() / 2));
        String fitted = textRenderer.trimToWidth(label, maxWidth);
        int w = textRenderer.getWidth(fitted);
        ctx.drawText(textRenderer, Text.literal(fitted),
                cx - w / 2, y, SectorConfig.nameColorOf(s), false);
    }

    private String fitInfoText(String value) {
        return textRenderer.trimToWidth(value, Math.max(80, Math.min(240, width - 40)));
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);

        MenuSkin skin = MenuSkin.current();
        boolean separate = submenuSeparate();
        MenuSkin.inSubmenu = levels.size() > 1 && !separate;
        MenuSkin.compactOuter = levels.size() > 1 && SectorConfig.submenuMode.equals("COMPACT");

        float cs = MenuSkin.closeScale();
        boolean isClosing = !Float.isNaN(cs);
        if (isClosing) {
            if (cs <= 0f) {
                MenuSkin.clearClose();
                reallyClose();
                return;
            }
        } else {
            cs = 1f;
        }

        int cx = width / 2;
        int cy = height / 2;
        SectorConfig.Sector[] cur = current();
        int radius = (int) Math.round(layoutRadius()
                * MenuSkin.openScale() * (isClosing ? cs : 1f));
        if (radius < 8) radius = 8;

        // === ЗАЖИМ РАДИУСА ПО ЭКРАНУ ===
        int maxR = Math.min(width, height) / 2 - 16;
        if (maxR < 8) maxR = 8;
        if (radius > maxR) radius = maxR;
        // === /ЗАЖИМ ===

        int selected = isClosing ? -1
                : skin.pickIndex(mouseX, mouseY, cur.length, cx, cy, radius);

        if (selected != lastHover) {
            MenuSkin.hoverChanged(selected);
            if (selected >= 0) Sounds.hover();
            lastHover = selected;
        }

        MenuSkin.hoverSectorType = selected >= 0 ? cur[selected].type : "command";

        int parentSel = -1;
        if (skin.hasOuterRing() && levels.size() > 1 && !separate) {
            SectorConfig.Sector[] parent = levels.get(levels.size() - 2);
            parentSel = skin.pickOuterIndex(mouseX, mouseY, parent.length, cx, cy, radius);
            for (int i = 0; i < parent.length; i++) {
                skin.drawOuter(context, i, parent.length, cx, cy, radius,
                        i == parentSel, SectorConfig.iconStack(parent[i]));
            }
        }

        skin.drawBackground(context, cur.length, cx, cy, radius);

        if (selected >= 0) {
            MenuSkin.drawSectorGlow(context, skin, selected, cur.length, cx, cy, radius);
        }

        for (int i = 0; i < cur.length; i++) {
            skin.drawAt(context, i, cur.length, cx, cy, radius,
                    (i == selected) ? COL_HOVER : COL_SECTOR);

            SectorConfig.Sector s = cur[i];

            int[] p = skin.sectorTopLeft(i, cur.length, cx, cy, radius);
            ItemStack icon = SectorConfig.iconStack(s);
            int midX = p[0] + p[2] / 2;
            int midY = p[1] + p[3] / 2;

            if (!icon.isEmpty()) {
                context.drawItem(icon, p[0] + (p[2] - 16) / 2, p[1] + (p[3] - 16) / 2);
                if (!s.name.isEmpty()) {
                    drawSectorLabel(context, s.name, midX, p[1] + p[3] + 2, s);
                }
            } else if (s.icon != null && !s.icon.trim().isEmpty()) {
                context.drawCenteredTextWithShadow(textRenderer, Text.literal("?"), midX, midY - 4, COL_ERROR);
                if (!s.name.isEmpty()) {
                    drawSectorLabel(context, s.name, midX, p[1] + p[3] + 2, s);
                }
            } else if (!s.name.isEmpty()) {
                drawSectorLabel(context, s.name, midX, midY - 4, s);
            } else if (SectorConfig.emptyNumbers) {
                drawSectorLabel(context, String.valueOf(i + 1), midX, midY - 4, s);
            }
        }

        int prevIdx = MenuSkin.hoverPrevious();
        if (prevIdx >= 0 && prevIdx != selected) {
            skin.drawAt(context, prevIdx, cur.length, cx, cy, radius, MenuSkin.HOVER_MARK);
        }

        int[] info = skin.infoPos(cur.length, cx, cy, radius);

        if (selected >= 0) {
            SectorConfig.Sector hs = cur[selected];
            String nm = hs.name.isEmpty()
                    ? tr("zd.slot.fallback", selected + 1) : hs.name;

            String fittedName = fitInfoText(nm);
            int w = textRenderer.getWidth(fittedName);
            context.drawText(textRenderer, Text.literal(fittedName),
                    info[0] - w / 2, info[1] - 10, SectorConfig.nameColorOf(hs), false);

            String action = switch (hs.type) {
                case "key" -> tr("zd.menu.key_action",
                        Text.translatable(hs.keyBinding).getString());
                case "submenu" -> tr("zd.menu.submenu_action");
                case "profile" -> tr("zd.menu.profile_action",
                        hs.command == null || hs.command.isEmpty()
                                ? tr("zd.profiles.none") : hs.command);
                default -> ZdText.shorten(hs.command.trim());
            };
            if (!action.isEmpty()) {
                context.drawCenteredTextWithShadow(textRenderer, Text.literal(fitInfoText(action)),
                        info[0], info[1] + 4, COL_ACTION);
            }
        } else if (parentSel >= 0) {
            SectorConfig.Sector[] parent = levels.get(levels.size() - 2);
            SectorConfig.Sector ps = parent[parentSel];
            String nm = ps.name.isEmpty()
                    ? tr("zd.slot.fallback", parentSel + 1) : ps.name;
            String full = fitInfoText(tr("zd.menu.parent_back", nm));
            int w = textRenderer.getWidth(full);
            context.drawText(textRenderer, Text.literal(full),
                    info[0] - w / 2, info[1] - 5, SectorConfig.nameColorOf(ps), false);
        } else if (levels.size() > 1 && !isClosing) {
            String hint = (skin != MenuSkin.CLASSIC || separate)
                    ? tr("zd.menu.hint_outside") : tr("zd.menu.hint_center");
            context.drawCenteredTextWithShadow(textRenderer,
                    Text.literal(hint), cx, this.height - 18, COL_HINT);
        }

        boolean hover = mouseOnSettings(mouseX, mouseY);
        context.fill(settingsX(), settingsY(), settingsX() + BTN_W, settingsY() + BTN_H,
                hover ? COL_HOVER : COL_SECTOR);
        context.drawCenteredTextWithShadow(textRenderer, Text.translatable("zd.menu.settings"),
                settingsX() + BTN_W / 2, settingsY() + (BTN_H - 8) / 2, COL_TEXT);

        SidePanels.render(context, client, textRenderer, width, height);

        if (isClosing) {
            int a = (int) (210 * (1f - cs) / 0.12f);
            if (a > 0) context.fill(0, 0, width, height, (Math.min(210, a) << 24));
        }
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        if (closing) return true;
        int mx = (int) click.x();
        int my = (int) click.y();

        MenuSkin skin = MenuSkin.current();
        boolean separate = submenuSeparate();
        MenuSkin.inSubmenu = levels.size() > 1 && !separate;
        MenuSkin.compactOuter = levels.size() > 1 && SectorConfig.submenuMode.equals("COMPACT");

        if (mouseOnSettings(mx, my)) {
            Sounds.select();
            RadialMenuEditorScreen.openAt(-1);
            return true;
        }

        SectorConfig.Sector[] cur = current();
        int cx = width / 2;
        int cy = height / 2;
        int radius = layoutRadius();

        // === ЗАЖИМ РАДИУСА ПО ЭКРАНУ ===
        int maxR = Math.min(width, height) / 2 - 16;
        if (maxR < 8) maxR = 8;
        if (radius > maxR) radius = maxR;
        // === /ЗАЖИМ ===

        if (skin.hasOuterRing() && levels.size() > 1 && !separate) {
            SectorConfig.Sector[] parent = levels.get(levels.size() - 2);
            if (skin.pickOuterIndex(mx, my, parent.length, cx, cy, radius) >= 0) {
                goBack();
                return true;
            }
        }

        int selected = skin.pickIndex(mx, my, cur.length, cx, cy, radius);

        if (selected < 0) {
            if (levels.size() > 1) {
                goBack();
            } else {
                close();
            }
            return true;
        }

        SectorConfig.Sector s = cur[selected];

        if (click.button() == GLFW.GLFW_MOUSE_BUTTON_RIGHT) {
            Sounds.select();
            MinecraftClient.getInstance().setScreen(
                    new SlotEditorScreen(null, cur, selected, currentOwner()));
            return true;
        }

        if (click.button() == GLFW.GLFW_MOUSE_BUTTON_LEFT) {
            switch (s.type) {
                case "submenu": {
                    SectorConfig.Sector[] children = SectorConfig.validChildren(s);
                    if (children.length > 0 && levels.size() < SectorConfig.maxSubmenuDepth) {
                        Sounds.openSubmenu();
                        RadialMenuScreen sub = new RadialMenuScreen();
                        sub.levels.clear();
                        sub.levels.addAll(this.levels);
                        sub.levels.add(children);
                        sub.owners.clear();
                        sub.owners.addAll(this.owners);
                        sub.owners.add(s);
                        client.setScreen(sub);
                    } else if (children.length > 0) {
                        Sounds.select();
                    }
                    return true;
                }

                case "key":
                    Sounds.select();
                    ZdRadialMenuClient.pulseKey(KeyBinding.byId(s.keyBinding));
                    close();
                    return true;

                case "profile":
                    Sounds.select();
                    if (s.command != null && !s.command.isEmpty()) {
                        SectorConfig.loadProfile(s.command);
                    }
                    close();
                    return true;

                default:
                    Sounds.select();
                    String command = s.command.trim();
                    MinecraftClient mc = MinecraftClient.getInstance();
                    if (!command.isEmpty() && mc.player != null && mc.player.networkHandler != null) {
                        if (command.startsWith("/")) {
                            mc.player.networkHandler.sendChatCommand(command.substring(1));
                        } else {
                            mc.player.networkHandler.sendChatMessage(command);
                        }
                    }
                    close();
                    return true;
            }
        }
        return true;
    }

    @Override
    public boolean keyReleased(KeyInput input) {
        if (ZdRadialMenuClient.openBinding().matchesKey(input)) {
            close();
            return true;
        }
        return super.keyReleased(input);
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return true;
    }
}
