package dev.crystalvision.module.impl;

import dev.crystalvision.gui.Gfx;
import dev.crystalvision.gui.Theme;
import dev.crystalvision.module.Category;
import dev.crystalvision.module.Module;
import dev.crystalvision.module.ModuleManager;
import dev.crystalvision.setting.Setting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Items;

import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;

/** Totem pop visuals: screen flash + big totem icon for your own pop, and a pop counter for enemies. */
public final class TotemEffectsModule extends Module {
    private final Setting.Bool flash = add(new Setting.Bool("Screen flash", true));
    private final Setting.Col flashColor = add(new Setting.Col("Flash color", 0xFFFFC83D));
    private final Setting.Num flashMs = add(new Setting.Num("Flash duration", 600, 200, 1500, 50, "ms"));
    private final Setting.Bool icon = add(new Setting.Bool("Totem icon burst", true));
    private final Setting.Bool counter = add(new Setting.Bool("Pop counter", true));
    private final Setting.Num popupMs = add(new Setting.Num("Popup duration", 4000, 1000, 10000, 500, "ms"));
    private final Setting.Col textColor = add(new Setting.Col("Counter color", 0xFFFFC83D));

    private static final class Pop { String name; int count; long last; }
    private static final class Line { String text; long time; }

    private final Map<UUID, Pop> pops = new HashMap<>();
    private final ArrayDeque<Line> lines = new ArrayDeque<>();
    private long selfPop;
    private int selfCount, tick;

    public TotemEffectsModule() {
        super("totem_effects", "Totem Effects", "Pop flash, totem burst & pop counter",
                Category.VISUAL, Items.TOTEM_OF_UNDYING);
        enabled = true;
        hud(4, 190);
    }

    /** Called by the network mixin on status 35 (totem used). */
    public static void onPop(Entity e) {
        TotemEffectsModule m = ModuleManager.get(TotemEffectsModule.class);
        if (m != null && m.enabled) m.handlePop(e);
    }

    private void handlePop(Entity e) {
        MinecraftClient mc = MinecraftClient.getInstance();
        long now = System.currentTimeMillis();
        if (e == mc.player) {
            selfPop = now;
            selfCount++;
            addLine("You popped (" + selfCount + ")", now);
        } else if (e instanceof PlayerEntity p) {
            if (pops.size() > 64) pops.clear();
            Pop info = pops.computeIfAbsent(p.getUuid(), k -> new Pop());
            info.name = p.getName().getString();
            info.count++;
            info.last = now;
            addLine(info.name + " popped (" + info.count + ")", now);
        }
    }

    private void addLine(String text, long now) {
        Line l = new Line();
        l.text = text;
        l.time = now;
        lines.addLast(l);
        while (lines.size() > 5) lines.pollFirst();
    }

    @Override
    public void onTick(MinecraftClient mc) {
        long now = System.currentTimeMillis();
        while (!lines.isEmpty() && now - lines.peekFirst().time > popupMs.getInt()) lines.pollFirst();
        if (++tick % 40 == 0) {
            Iterator<Pop> it = pops.values().iterator();
            while (it.hasNext()) if (now - it.next().last > 120_000L) it.remove();
        }
    }

    @Override
    public void onDisconnect() {
        pops.clear();
        lines.clear();
        selfCount = 0;
        selfPop = 0;
    }

    @Override
    public void renderOverlay(DrawContext g) {
        if (selfPop == 0) return;
        long age = System.currentTimeMillis() - selfPop;
        float dur = flashMs.getF();
        if (age >= dur) return;
        float t = age / dur;
        if (flash.get()) Gfx.edgeGlow(g, flashColor.rgb(), 0.55f * (1f - t), 56);
        if (icon.get() && age < 450) {
            float p = age / 450f;
            float sc = 3f + 5f * p;
            var m = g.getMatrices();
            m.pushMatrix();
            m.translate(g.getScaledWindowWidth() / 2f, g.getScaledWindowHeight() / 2f);
            m.scale(sc, sc);
            m.translate(-8f, -8f);
            g.drawItem(Gfx.stack(Items.TOTEM_OF_UNDYING), 0, 0);
            m.popMatrix();
        }
    }

    @Override
    public void renderHud(DrawContext g, int x, int y) {
        if (!counter.get() || lines.isEmpty()) {
            size(110, 14);
            return;
        }
        long now = System.currentTimeMillis();
        int w = 0;
        for (Line l : lines) w = Math.max(w, Gfx.w(l.text));
        int h = lines.size() * 11 + 6;
        Gfx.panel(g, x, y, w + 12, h, textColor.rgb());
        int ly = y + 4;
        for (Line l : lines) {
            float a = Math.min(1f, (popupMs.getInt() - (now - l.time)) / 400f);
            Gfx.text(g, l.text, x + 7, ly, Gfx.a(Theme.TEXT, a), true);
            ly += 11;
        }
        size(w + 12, h);
    }
}
