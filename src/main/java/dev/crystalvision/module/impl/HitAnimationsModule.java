package dev.crystalvision.module.impl;

import dev.crystalvision.gui.Gfx;
import dev.crystalvision.module.Category;
import dev.crystalvision.module.Module;
import dev.crystalvision.setting.Setting;
import dev.crystalvision.util.CombatTracker;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.item.Items;

/** Hit marker around the crosshair when you land a hit + soft red edge flash when you take damage. */
public final class HitAnimationsModule extends Module {
    private final Setting.Bool marker = add(new Setting.Bool("Hit marker", true));
    private final Setting.Num markerSize = add(new Setting.Num("Marker size", 7, 3, 16, 1, "px"));
    private final Setting.Num markerMs = add(new Setting.Num("Marker duration", 300, 120, 800, 20, "ms"));
    private final Setting.Col markerColor = add(new Setting.Col("Marker color", 0xFFFFFFFF));
    private final Setting.Bool damageFlash = add(new Setting.Bool("Damage flash", true));
    private final Setting.Col flashColor = add(new Setting.Col("Flash color", 0xFFFF2D55));
    private final Setting.Num intensity = add(new Setting.Num("Flash intensity", 50, 10, 100, 5, "%"));
    private final Setting.Num flashMs = add(new Setting.Num("Flash duration", 450, 150, 1200, 50, "ms"));

    public HitAnimationsModule() {
        super("hit_animations", "Hit Animations", "Hit marker & damage flash",
                Category.VISUAL, Items.GOLDEN_SWORD);
        enabled = true;
    }

    @Override
    public void renderOverlay(DrawContext g) {
        long now = System.currentTimeMillis();

        if (marker.get() && CombatTracker.hitTime > 0) {
            float t = (now - CombatTracker.hitTime) / markerMs.getF();
            if (t >= 0f && t < 1f) {
                int cx = g.getScaledWindowWidth() / 2, cy = g.getScaledWindowHeight() / 2;
                int gap = 3 + Math.round(3 * t), len = markerSize.getInt();
                int col = Gfx.a(markerColor.rgb(), 1f - t);
                for (int sx = -1; sx <= 1; sx += 2) {
                    for (int sy = -1; sy <= 1; sy += 2) {
                        for (int k = gap; k < gap + len; k++) {
                            int px = cx + sx * k, py = cy + sy * k;
                            g.fill(px, py, px + 2, py + 2, col);
                        }
                    }
                }
            }
        }

        if (damageFlash.get() && CombatTracker.takenTime > 0) {
            float t = (now - CombatTracker.takenTime) / flashMs.getF();
            if (t >= 0f && t < 1f) {
                Gfx.edgeGlow(g, flashColor.rgb(), (intensity.getF() / 100f) * (1f - t), 44);
            }
        }
    }
}
