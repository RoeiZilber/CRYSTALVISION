package dev.crystalvision.module;

import dev.crystalvision.gui.Gfx;
import dev.crystalvision.module.impl.*;
import dev.crystalvision.util.CombatTracker;
import dev.crystalvision.util.Inv;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class ModuleManager {
    private static final List<Module> MODULES = new ArrayList<>();
    private static int tickCounter;

    private ModuleManager() { }

    public static void init() {
        // Combat
        reg(new FastCrystalModule());
        reg(new FastAnchorModule());
        // Visual
        reg(new CrosshairModule());
        reg(new TotemEffectsModule());
        reg(new CrystalStyleModule());
        reg(new DamageIndicatorsModule());
        reg(new HitAnimationsModule());
        // HUD
        reg(new CombatHudModule());
        reg(new ArmorHudModule());
        reg(new ItemCounterModule());
        // Settings
        reg(new InterfaceModule());
    }

    private static void reg(Module m) {
        m.defEnabled = m.enabled;
        m.defX = m.hudX;
        m.defY = m.hudY;
        MODULES.add(m);
    }

    public static List<Module> all() { return Collections.unmodifiableList(MODULES); }

    public static List<Module> huds() {
        List<Module> l = new ArrayList<>();
        for (Module m : MODULES) if (m.hasHud) l.add(m);
        return l;
    }

    @SuppressWarnings("unchecked")
    public static <T extends Module> T get(Class<T> c) {
        for (Module m : MODULES) if (c.isInstance(m)) return (T) m;
        return null;
    }

    public static void tick(MinecraftClient mc) {
        if (mc.player == null || mc.world == null) return;
        if (tickCounter++ % 4 == 0) Inv.refresh(mc.player);
        CombatTracker.tick(mc);
        for (Module m : MODULES) if (m.enabled) m.onTick(mc);
    }

    public static void renderHud(DrawContext g) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null || mc.options.hudHidden) return;
        Gfx.frame();
        int sw = g.getScaledWindowWidth(), sh = g.getScaledWindowHeight();
        for (Module m : MODULES) {
            if (!m.enabled) continue;
            if (m.hasHud) {
                int x = Math.max(0, Math.min(m.hudX, sw - m.hudW));
                int y = Math.max(0, Math.min(m.hudY, sh - m.hudH));
                m.renderHud(g, x, y);
            }
            m.renderOverlay(g);
        }
    }

    public static void onDisconnect() {
        CombatTracker.reset();
        Inv.clear();
        for (Module m : MODULES) m.onDisconnect();
    }

    public static void resetAll() {
        for (Module m : MODULES) {
            m.resetSettingsInternal();
        }
    }
}
