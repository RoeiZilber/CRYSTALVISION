package dev.crystalvision.module.impl;

import dev.crystalvision.gui.Gfx;
import dev.crystalvision.gui.Theme;
import dev.crystalvision.module.Category;
import dev.crystalvision.module.Module;
import dev.crystalvision.setting.Setting;
import dev.crystalvision.util.Inv;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;

import java.util.List;

/** FPS / Ping / Coordinates / Armor / Totems / Crystals. Every element can be added or removed. */
public final class CombatHudModule extends Module {
    private static final List<String> ALL = List.of("FPS", "Ping", "Coords", "Armor", "Totems", "Crystals");
    private static final EquipmentSlot[] ARMOR = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

    private final Setting.Multi elements = add(new Setting.Multi("Elements", ALL, ALL, null, k -> k));
    private final Setting.Mode layout = add(new Setting.Mode("Layout", "Vertical", "Horizontal"));
    private final Setting.Bool background = add(new Setting.Bool("Background", true));
    private final Setting.Col labelColor = add(new Setting.Col("Label color", 0xFF22D3EE));
    private final Setting.Col valueColor = add(new Setting.Col("Value color", 0xFFFFFFFF));

    private final String[] lab = new String[6], val = new String[6];
    private final int[] col = new int[6];

    public CombatHudModule() {
        super("combat_hud", "Combat HUD", "FPS, ping, coords, armor, totems, crystals",
                Category.HUD, Items.CLOCK);
        enabled = true;
        hud(4, 4);
    }

    @Override
    public void renderHud(DrawContext g, int x, int y) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null) return;
        int n = 0;
        int vc = valueColor.rgb();
        for (String k : elements.selected()) {
            if (n >= lab.length) break;
            lab[n] = k;
            col[n] = vc;
            switch (k) {
                case "FPS" -> {
                    int fps = mc.getCurrentFps();
                    val[n] = Integer.toString(fps);
                    col[n] = Gfx.pctColor(fps / 144f);
                }
                case "Ping" -> {
                    PlayerListEntry e = mc.getNetworkHandler() == null ? null
                            : mc.getNetworkHandler().getPlayerListEntry(mc.player.getUuid());
                    int ping = e == null ? 0 : e.getLatency();
                    val[n] = ping + " ms";
                    col[n] = Gfx.pctColor(1f - ping / 250f);
                }
                case "Coords" -> val[n] = mc.player.getBlockX() + " " + mc.player.getBlockY() + " " + mc.player.getBlockZ();
                case "Armor" -> {
                    float sum = 0;
                    int cnt = 0;
                    for (EquipmentSlot s : ARMOR) {
                        ItemStack st = mc.player.getEquippedStack(s);
                        if (!st.isEmpty() && st.isDamageable()) {
                            sum += (st.getMaxDamage() - st.getDamage()) / (float) st.getMaxDamage();
                            cnt++;
                        }
                    }
                    if (cnt == 0) { val[n] = "none"; col[n] = Theme.MUTED; }
                    else { val[n] = Math.round(sum / cnt * 100f) + "%"; col[n] = Gfx.pctColor(sum / cnt); }
                }
                case "Totems" -> {
                    int c = Inv.count(Items.TOTEM_OF_UNDYING);
                    val[n] = Integer.toString(c);
                    if (c == 0) col[n] = 0xFFFF4D6D;
                }
                case "Crystals" -> val[n] = Integer.toString(Inv.count(Items.END_CRYSTAL));
                default -> val[n] = "";
            }
            n++;
        }
        if (n == 0) { size(80, 14); return; }

        int pad = 5, acc = labelColor.rgb();
        boolean vertical = layout.is("Vertical");
        int w, h;
        if (vertical) {
            int max = 0;
            for (int i = 0; i < n; i++) max = Math.max(max, Gfx.w(lab[i]) + 5 + Gfx.w(val[i]));
            w = max + pad * 2 + 2;
            h = n * 11 + pad * 2 - 2;
        } else {
            int sum = 0;
            for (int i = 0; i < n; i++) sum += Gfx.w(lab[i]) + 4 + Gfx.w(val[i]);
            w = sum + (n - 1) * 10 + pad * 2 + 2;
            h = 9 + pad * 2;
        }
        if (background.get()) Gfx.panel(g, x, y, w, h, acc);

        int tx = x + pad + 2, ty = y + pad;
        for (int i = 0; i < n; i++) {
            Gfx.text(g, lab[i], tx, ty, acc, true);
            int vx = tx + Gfx.w(lab[i]) + (vertical ? 5 : 4);
            Gfx.text(g, val[i], vx, ty, col[i], true);
            if (vertical) ty += 11;
            else tx = vx + Gfx.w(val[i]) + 10;
        }
        size(w, h);
    }
}
