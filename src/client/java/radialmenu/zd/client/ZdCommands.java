package radialmenu.zd.client;

import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.text.Text;


public final class ZdCommands {
    private static boolean unlocked = true;

    private ZdCommands() {
    }

    public static boolean editorUnlocked() {
        return unlocked;
    }

    public static void lock() {
        unlocked = false;
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.currentScreen != null && isEditorScreen(mc.currentScreen)) {
            mc.setScreen(null);
        }
    }

    public static void unlock() {
        unlocked = true;
    }

    private static boolean isEditorScreen(net.minecraft.client.gui.screen.Screen s) {
        return s instanceof RadialMenuEditorScreen
                || s instanceof GradientSettingsScreen
                || s instanceof SkinGalleryScreen
                || s instanceof RadialLayoutEditorScreen
                || s instanceof SlotEditorScreen
                || s instanceof ShapeEditorScreen
                || s instanceof ProfileScreen
                || s instanceof ColorPickerScreen
                || s instanceof IconPickerScreen
                || s instanceof KeyPickerScreen;
    }

    public static void register() {
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) ->
                dispatcher.register(
                        net.fabricmc.fabric.api.client.command.v2.ClientCommandManager
                                .literal("zd")
                                .then(net.fabricmc.fabric.api.client.command.v2.ClientCommandManager
                                        .literal("radialmod")
                                        .then(net.fabricmc.fabric.api.client.command.v2.ClientCommandManager
                                                .literal("on")
                                                .executes(ctx -> {
                                                    unlock();
                                                    feedback("zd.cmd.on");
                                                    return 1;
                                                }))
                                        .then(net.fabricmc.fabric.api.client.command.v2.ClientCommandManager
                                                .literal("off")
                                                .executes(ctx -> {
                                                    lock();
                                                    feedback("zd.cmd.off");
                                                    return 1;
                                                }))
                                        .executes(ctx -> {
                                                    feedback(unlocked ? "zd.cmd.state_on" : "zd.cmd.state_off");
                                                    return 1;
                                                }))));
    }

    private static void feedback(String key) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player != null) {
            mc.player.sendMessage(Text.translatable(key), false);
        }
    }
}
