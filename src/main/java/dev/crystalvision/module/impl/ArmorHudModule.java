package dev.crystalvision.module.impl;

import dev.crystalvision.gui.Gfx;
import dev.crystalvision.gui.Theme;
import dev.crystalvision.module.Category;
import dev.crystalvision.module.Module;
import dev.crystalvision.setting.Setting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;

/** Equipped armor with durability bars and a percentage / value readout. */
public final class ArmorHudModule extends Module {
    private static final EquipmentSlot[] SLOTS = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

    private final Setting.Mode display = add(new Setting.Mode("Display", "Percent", "Durability", "Bar only"));
    private final Setting.Mode layout = add(new Setting.Mode("Layout", "Vertical", "Horizontal"));
    private final Setting.Bool background = add(new Setting.Bool("Background", true));
    private final Setting.Bool empty = add(new Setting.Bool("Show empty slots", true));
    private final Setting.Col accent = add(new Setting.Col("Accent color", 0xFF8B5CF6));

    public ArmorHudModule() {
        super("armor_hud", "Armor HUD", "Armor pieces with durability",
                Category.HUD, Items.NETHERITE_CHESTPLATE);
        enabled = true;
        hud(9999, 4);
    }

    private String label(ItemStack st) {
        if (display.is("Bar only") || !st.isDamageable()) return "";
        int left = st.getMaxDamage() - st.getDamage();
        return display.is("Percent") ? Math.round(left * 100f / st.getMaxDamage()) + "%" : Integer.toString(left);
    }

    @Override
    public void renderHud(DrawContext g, int x, int y) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null) return;
        boolean vertical = layout.is("Vertical");
        int pad = 3, cell = vertical ? 20 : 30;
        int shown = 0, maxText = 0;
        for (EquipmentSlot s : SLOTS) {
            ItemStack st = mc.player.getEquippedStack(s);
            if (!st.isEmpty() || empty.get()) {
                shown++;
                maxText = Math.max(maxText, Gfx.w(label(st)));
            }
        }
        if (shown == 0) { size(40, 14); return; }

        int w, h;
        if (vertical) {
            w = pad * 2 + 20 + (maxText > 0 ? maxText + 4 : 0) + 2;
            h = pad * 2 + shown * cell - 2;
        } else {
            w = pad * 2 + shown * Math.max(cell, maxText + 4);
            h = pad * 2 + 16 + 2 + 9;
        }
        if (background.get()) Gfx.panel(g, x, y, w, h, accent.rgb());

        int hCell = Math.max(cell, maxText + 4);
        int cx = x + pad + 2, cy = y + pad;
        var tr = Gfx.tr();
        for (EquipmentSlot s : SLOTS) {
            ItemStack st = mc.player.getEquippedStack(s);
            boolean has = !st.isEmpty();
            if (!has && !empty.get()) continue;
            if (has) {
                g.drawItem(st, cx, cy);
                g.drawStackOverlay(tr, st, cx, cy);
            } else {
                Gfx.rrect(g, cx, cy, 16, 16, 3, 0x33FFFFFF);
            }
            String t = label(st);
            if (!t.isEmpty()) {
                float p = has && st.isDamageable() ? (st.getMaxDamage() - st.getDamage()) / (float) st.getMaxDamage() : 0f;
                int c = has ? Gfx.pctColor(p) : Theme.MUTED;
                if (vertical) Gfx.text(g, t, cx + 20, cy + 4, c, true);
                else Gfx.text(g, t, cx + 8 - Gfx.w(t) / 2, cy + 19, c, true);
            }
            if (vertical) cy += cell; else cx += hCell;
        }
        size(w, h);
    }
}
