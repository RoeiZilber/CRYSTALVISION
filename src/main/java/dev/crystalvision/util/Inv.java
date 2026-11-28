package dev.crystalvision.util;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

import java.util.HashMap;
import java.util.Map;

/** Cached inventory counts, refreshed a few times per second (no per-frame scanning). */
public final class Inv {
    private static final Map<Item, Integer> COUNTS = new HashMap<>();

    private Inv() { }

    public static void refresh(PlayerEntity p) {
        COUNTS.clear();
        PlayerInventory inv = p.getInventory();
        int n = Math.min(inv.size(), 36);
        for (int i = 0; i < n; i++) {
            ItemStack s = inv.getStack(i);
            if (!s.isEmpty()) COUNTS.merge(s.getItem(), s.getCount(), Integer::sum);
        }
        ItemStack off = p.getOffHandStack();
        if (!off.isEmpty()) COUNTS.merge(off.getItem(), off.getCount(), Integer::sum);
    }

    public static int count(Item item) {
        return COUNTS.getOrDefault(item, 0);
    }

    public static void clear() {
        COUNTS.clear();
    }
}
