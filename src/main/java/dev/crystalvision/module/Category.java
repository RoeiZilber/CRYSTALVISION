package dev.crystalvision.module;

import net.minecraft.item.Item;
import net.minecraft.item.Items;

public enum Category {
    COMBAT("Combat", Items.END_CRYSTAL),
    VISUAL("Visual", Items.ENDER_EYE),
    HUD("HUD", Items.COMPASS),
    SETTINGS("Settings", Items.COMPARATOR);

    public final String label;
    public final Item icon;

    Category(String label, Item icon) {
        this.label = label;
        this.icon = icon;
    }
}
