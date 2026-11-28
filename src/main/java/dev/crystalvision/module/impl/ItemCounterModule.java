package dev.crystalvision.module.impl;

import dev.crystalvision.gui.Gfx;
import dev.crystalvision.gui.Theme;
import dev.crystalvision.module.Category;
import dev.crystalvision.module.Module;
import dev.crystalvision.setting.Setting;
import dev.crystalvision.util.Inv;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;

import java.util.List;

/** Icon + count for any items you choose. Items can be added and removed from the menu. */
public final class ItemCounterModule extends Module {
    private static final List<String> POOL = List.of(
            "end_crystal", "totem_of_undying", "obsidian", "respawn_anchor", "glowstone",
            "ender_pearl", "golden_apple", "enchanted_golden_apple", "experience_bottle",
            "shield", "cobweb", "firework_rocket", "arrow", "tnt", "water_bucket", "bow");
    private static final List<String> DEFAULTS = List.of(
            "end_crystal", "totem_of_undying", "obsidian", "respawn_anchor", "glowstone");

    private final Setting.Multi items = add(new Setting.Multi("Items", POOL, DEFAULTS,
            ItemCounterModule::item, ItemCounterModule::pretty));
    private final Setting.Mode layout = add(new Setting.Mode("Layout", "Vertical", "Horizontal"));
    private final Setting.Bool background = add(new Setting.Bool("Background", true));
    private final Setting.Bool showZero = add(new Setting.Bool("Show zero counts", true));
    private final Setting.Num low = add(new Setting.Num("Low warning at", 2, 0, 16, 1, ""));
    private final Setting.Col accent = add(new Setting.Col("Accent color", 0xFF22D3EE));

    public ItemCounterModule() {
        super("item_counter", "Item Counter", "Counts of your PvP items",
                Category.HUD, Items.BUNDLE);
        enabled = true;
        hud(9999, 100);
    }

    private static Item item(String key) {
        return Registries.ITEM.get(Identifier.of("minecraft", key));
    }

    private static String pretty(String key) {
        return item(key).getName().getString();
    }

    @Override
    public void renderHud(DrawContext g, int x, int y) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null) return;
        boolean vertical = layout.is("Vertical");
        int pad = 3, n = 0, maxText = Gfx.w("00"), sum = 0;
        for (String k : items.selected()) {
            int c = Inv.count(item(k));
            if (c == 0 && !showZero.get()) continue;
            n++;
            int tw = Gfx.w(Integer.toString(c));
            maxText = Math.max(maxText, tw);
            sum += 16 + 3 + tw;
        }
        if (n == 0) { size(60, 14); return; }

        int w, h;
        if (vertical) {
            w = pad * 2 + 16 + 4 + maxText + 2;
            h = pad * 2 + n * 18 - 2;
        } else {
            w = pad * 2 + sum + (n - 1) * 8 + 2;
            h = pad * 2 + 16;
        }
        if (background.get()) Gfx.panel(g, x, y, w, h, accent.rgb());

        int cx = x + pad + 2, cy = y + pad;
        for (String k : items.selected()) {
            Item it = item(k);
            int c = Inv.count(it);
            if (c == 0 && !showZero.get()) continue;
            g.drawItem(Gfx.stack(it), cx, cy);
            String t = Integer.toString(c);
            int col = c == 0 ? Theme.MUTED : (c <= low.getInt() ? 0xFFFF4D6D : 0xFFFFFFFF);
            Gfx.text(g, t, cx + 20, cy + 4, col, true);
            if (vertical) cy += 18; else cx += 16 + 3 + Gfx.w(t) + 8;
        }
        size(w, h);
    }
}
