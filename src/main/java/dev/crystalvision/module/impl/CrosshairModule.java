package dev.crystalvision.module.impl;

import dev.crystalvision.gui.Gfx;
import dev.crystalvision.module.Category;
import dev.crystalvision.module.Module;
import dev.crystalvision.module.ModuleManager;
import dev.crystalvision.setting.Setting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.item.Items;
import net.minecraft.util.math.Vec3d;

/** Fully custom crosshair (replaces the vanilla one while enabled). */
public final class CrosshairModule extends Module {
    private final Setting.Mode style = add(new Setting.Mode("Style", "Cross", "Dot", "Circle", "Square", "Cross + Dot"));
    private final Setting.Num size = add(new Setting.Num("Size", 5, 1, 20, 1, "px"));
    private final Setting.Num gap = add(new Setting.Num("Gap", 3, 0, 12, 1, "px"));
    private final Setting.Num thick = add(new Setting.Num("Thickness", 1, 1, 5, 1, "px"));
    private final Setting.Col color = add(new Setting.Col("Color", 0xFFFFFFFF));
    private final Setting.Bool outline = add(new Setting.Bool("Outline", true));
    private final Setting.Bool dynamic = add(new Setting.Bool("Dynamic gap (movement)", false));

    private float dyn;

    public CrosshairModule() {
        super("crosshair", "Custom Crosshair", "Styles, colors, outline and gap",
                Category.VISUAL, Items.SPYGLASS);
        enabled = false;
    }

    /** @return true when this module drew (or intentionally hid) the crosshair. */
    public static boolean renderIfEnabled(DrawContext g) {
        CrosshairModule m = ModuleManager.get(CrosshairModule.class);
        if (m == null || !m.enabled) return false;
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null || !mc.options.getPerspective().isFirstPerson()) return true;
        m.draw(g);
        return true;
    }

    private void draw(DrawContext g) {
        MinecraftClient mc = MinecraftClient.getInstance();
        float target = 0f;
        if (dynamic.get() && mc.player != null) {
            Vec3d v = mc.player.getVelocity();
            target = (float) Math.min(6.0, Math.hypot(v.x, v.z) * 14.0);
        }
        dyn = Gfx.approach(dyn, target, 12f, Gfx.dt);

        int cx = g.getScaledWindowWidth() / 2, cy = g.getScaledWindowHeight() / 2;
        if (outline.get()) shapes(g, cx, cy, true);
        shapes(g, cx, cy, false);
    }

    private void shapes(DrawContext g, int cx, int cy, boolean pass) {
        int sz = size.getInt(), gp = gap.getInt() + Math.round(dyn), t = thick.getInt();
        int c = color.rgb();
        int ho = t / 2;
        String st = style.get();

        if (st.equals("Cross") || st.equals("Cross + Dot")) {
            r(g, cx - gp - sz, cy - ho, cx - gp, cy - ho + t, c, pass);
            r(g, cx + gp, cy - ho, cx + gp + sz, cy - ho + t, c, pass);
            r(g, cx - ho, cy - gp - sz, cx - ho + t, cy - gp, c, pass);
            r(g, cx - ho, cy + gp, cx - ho + t, cy + gp + sz, c, pass);
        }
        if (st.equals("Dot") || st.equals("Cross + Dot")) {
            int d = Math.max(t, 2);
            r(g, cx - d / 2, cy - d / 2, cx - d / 2 + d, cy - d / 2 + d, c, pass);
        }
        if (st.equals("Circle")) {
            int rad = gp + sz;
            int n = Math.max(24, rad * 6);
            for (int i = 0; i < n; i++) {
                double ang = (Math.PI * 2.0 * i) / n;
                int x = cx + (int) Math.round(Math.cos(ang) * rad), y = cy + (int) Math.round(Math.sin(ang) * rad);
                r(g, x - ho, y - ho, x - ho + t, y - ho + t, c, pass);
            }
        }
        if (st.equals("Square")) {
            int rad = gp + sz;
            r(g, cx - rad, cy - rad, cx + rad + t, cy - rad + t, c, pass);
            r(g, cx - rad, cy + rad, cx + rad + t, cy + rad + t, c, pass);
            r(g, cx - rad, cy - rad, cx - rad + t, cy + rad + t, c, pass);
            r(g, cx + rad, cy - rad, cx + rad + t, cy + rad + t, c, pass);
        }
    }

    private static void r(DrawContext g, int x1, int y1, int x2, int y2, int c, boolean outlinePass) {
        if (outlinePass) g.fill(x1 - 1, y1 - 1, x2 + 1, y2 + 1, 0xCC000000);
        else g.fill(x1, y1, x2, y2, c);
    }
}
