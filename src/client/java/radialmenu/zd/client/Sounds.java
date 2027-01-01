package radialmenu.zd.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;

public final class Sounds {
    private Sounds() {
    }


    public static void hover() {
        if (!SectorConfig.soundsEnabled) return;
        if (!SectorConfig.hoverSoundOn) return;
        play(SoundEvents.UI_BUTTON_CLICK, 0.15f, 1.8f);
    }


    public static void select() {
        if (!SectorConfig.soundsEnabled) return;
        play(SoundEvents.UI_BUTTON_CLICK, 0.8f, 1.0f);
    }


    public static void openSubmenu() {
        if (!SectorConfig.soundsEnabled) return;
        play(SoundEvents.UI_BUTTON_CLICK, 0.8f, 0.9f);
    }


    public static void closeSubmenu() {
        if (!SectorConfig.soundsEnabled) return;
        play(SoundEvents.UI_BUTTON_CLICK, 0.8f, 0.7f);
    }


    private static void play(RegistryEntry.Reference<SoundEvent> entry, float volume, float pitch) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc == null) return;
        mc.getSoundManager().play(PositionedSoundInstance.ui(entry.value(), pitch, volume));
    }
}
