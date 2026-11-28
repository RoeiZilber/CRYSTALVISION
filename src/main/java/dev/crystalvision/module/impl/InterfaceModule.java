package dev.crystalvision.module.impl;

import dev.crystalvision.config.ConfigManager;
import dev.crystalvision.gui.HudEditorScreen;
import dev.crystalvision.gui.Theme;
import dev.crystalvision.module.Category;
import dev.crystalvision.module.Module;
import dev.crystalvision.setting.Setting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.item.Items;

/** Always-on pseudo module that holds the look & feel of the menu. */
public final class InterfaceModule extends Module {
    public final Setting.Col primary = add(new Setting.Col("Primary color", 0xFF8B5CF6));
    public final Setting.Col secondary = add(new Setting.Col("Secondary color", 0xFF22D3EE));
    public final Setting.Num scale = add(new Setting.Num("UI scale", 1.0, 0.7, 1.5, 0.05, "x"));
    public final Setting.Num speed = add(new Setting.Num("Animation speed", 1.0, 0.5, 2.0, 0.1, "x"));
    public final Setting.Num radius = add(new Setting.Num("Corner radius", 6, 0, 10, 1, "px"));
    public final Setting.Num opacity = add(new Setting.Num("Background opacity", 94, 50, 100, 1, "%"));

    @SuppressWarnings("unused")
    private final Setting.Action editHud = add(new Setting.Action("Edit HUD layout", false, () -> {
        MinecraftClient mc = MinecraftClient.getInstance();
        mc.setScreen(new HudEditorScreen(mc.currentScreen));
    }));

    @SuppressWarnings("unused")
    private final Setting.Action resetAll = add(new Setting.Action("Reset all settings", true, ConfigManager::resetAll));

    public InterfaceModule() {
        super("interface", "Interface", "Colors, scale and layout of the menu", Category.SETTINGS, Items.COMPARATOR);
        alwaysOn = true;
        enabled = true;
        Theme.iface = this;
    }
}
