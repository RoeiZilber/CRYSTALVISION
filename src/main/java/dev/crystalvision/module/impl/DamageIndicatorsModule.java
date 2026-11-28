package dev.crystalvision.module.impl;

import dev.crystalvision.gui.Gfx;
import dev.crystalvision.module.Category;
import dev.crystalvision.module.Module;
import dev.crystalvision.setting.Setting;
import dev.crystalvision.util.CombatTracker;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.item.Items;

import java.util.ArrayDeque;
import java.util.Iterator;
import java.util.Locale;
import java.util.Random;

/** Floating damage numbers near the crosshair: damage you deal (up) and damage you take (bottom). */
public final class DamageIndicatorsModule extends Module {
    private final Setting.Bool dealt = add(new Setting.Bool("Show damage dealt", true));
    private final Setting.Bool taken = add(new Setting.Bool("Show damage taken", true));
    private final Setting.Mode units = add(new Setting.Mode("Units", "Points", "Hearts"));
    private final Setting.Num life = add(new Setting.Num("Duration", 900, 400, 2000, 50, "ms"));
    private final Setting.Num scale = add(new Setting.Num("Scale", 1.0, 0.6, 2.0, 0.1, "x"));
    private final Setting.Col dealtColor = add(new Setting.Col("Dealt color", 0xFF22D3EE));
    private final Setting.Col takenColor = add(new Setting.Col("Taken color", 0xFFFF4D6D));

    private static final class Ind { String text; int color; long time; int dx; boolean out; }

    private final ArrayDeque<Ind> inds = new ArrayDeque<>();
    private final Random rng = new Random();
    private int hitSeen = CombatTracker.hitSeq, takenSeen = CombatTracker.takenSeq;

    public DamageIndicatorsModule() {
        super("damage_indicators", "Damage Indicators", "Floating damage numbers",
                Category.VISUAL, Items.IRON_SWORD);
        enabled = true;
    }

    @Override
    public void onEnable() {
        hitSeen = CombatTracker.hitSeq;
        takenSeen = CombatTracker.takenSeq;
    }

    @Override
    public void onTick(MinecraftClient mc) {
        if (CombatTracker.hitSeq != hitSeen) {
            hitSeen = CombatTracker.hitSeq;
            if (dealt.get()) push(CombatTracker.lastDealt, dealtColor.rgb(), false);
        }
        if (CombatTracker.takenSeq != takenSeen) {
            takenSeen = CombatTracker.takenSeq;
            if (taken.get()) push(CombatTracker.lastTaken, takenColor.rgb(), true);
        }
        long now = System.currentTimeMillis();
        Iterator<Ind> it = inds.iterator();
        while (it.hasNext()) if (now - it.next().time > life.getInt()) it.remove();
    }

    private void push(double dmg, int color, boolean incoming) {
        Ind i = new Ind();
        double v = units.is("Hearts") ? dmg / 2.0 : dmg;
        i.text = "-" + String.format(Locale.ROOT, "%.1f", v);
        i.color = color;
        i.time = System.currentTimeMillis();
        i.dx = incoming ? 0 : rng.nextInt(41) - 20;
        i.out = incoming;
        inds.addLast(i);
        while (inds.size() > 10) inds.pollFirst();
    }

    @Override
    public void onDisconnect() {
        inds.clear();
    }

    @Override
    public void renderOverlay(DrawContext g) {
        if (inds.isEmpty()) return;
        long now = System.currentTimeMillis();
        int cx = g.getScaledWindowWidth() / 2, cy = g.getScaledWindowHeight() / 2;
        int hh = g.getScaledWindowHeight();
        for (Ind i : inds) {
            float t = Math.min(1f, (now - i.time) / (float) life.getInt());
            float ease = 1f - (1f - t) * (1f - t);
            float alpha = 1f - t * t;
            float pop = 1f + 0.5f * Math.max(0f, 1f - t * 6f);
            float sc = scale.getF() * pop;
            float x = cx + i.dx;
            float y = i.out ? hh - 74 - 20 * ease : cy - 22 - 26 * ease;
            var m = g.getMatrices();
            m.pushMatrix();
            m.translate(x, y);
            m.scale(sc, sc);
            Gfx.text(g, i.text, -Gfx.w(i.text) / 2, -4, Gfx.a(i.color, alpha), true);
            m.popMatrix();
        }
    }
}
