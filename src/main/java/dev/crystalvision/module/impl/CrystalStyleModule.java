package dev.crystalvision.module.impl;

import dev.crystalvision.module.Category;
import dev.crystalvision.module.Module;
import dev.crystalvision.module.ModuleManager;
import dev.crystalvision.setting.Setting;
import net.minecraft.item.Items;

/**
 * Crystal Style - purely cosmetic: changes the spin / bob animation speed of end crystals
 * (set to 0 for a calm, static crystal that is easier to read). No gameplay effect.
 */
public final class CrystalStyleModule extends Module {
    private final Setting.Num speed = add(new Setting.Num("Animation speed", 1.0, 0.0, 3.0, 0.1, "x"));

    public CrystalStyleModule() {
        super("crystal_style", "Crystal Style", "Spin & bob speed of end crystals",
                Category.VISUAL, Items.END_CRYSTAL);
        enabled = false;
    }

    /** Used by the renderer mixin. */
    public static float animationSpeed() {
        CrystalStyleModule m = ModuleManager.get(CrystalStyleModule.class);
        return (m == null || !m.enabled) ? 1f : m.speed.getF();
    }
}
