package dev.crystalvision.module.impl;

import dev.crystalvision.module.Category;
import dev.crystalvision.module.Module;
import dev.crystalvision.setting.Setting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.Entity;
import net.minecraft.entity.decoration.EndCrystalEntity;
import net.minecraft.item.Items;
import net.minecraft.sound.SoundEvents;
import net.minecraft.world.World;

/**
 * Fast Crystal - client-side prediction only.
 * <p>
 * When YOU left-click an end crystal, the crystal is hidden locally right away instead of waiting
 * for the server round-trip, so the next placement/aim feels instant. Everything is still validated
 * by the server: the module never places, hits, aims or sends anything by itself, and it does not
 * change any packet. If the server rejects the hit the crystal may stay hidden until the chunk
 * is re-sent - that is the (known) trade-off of any prediction.
 */
public final class FastCrystalModule extends Module {
    private final Setting.Bool instantHide = add(new Setting.Bool("Instant crystal hide", true));
    private final Setting.Bool feedback = add(new Setting.Bool("Click feedback sound", false));

    public FastCrystalModule() {
        super("fast_crystal", "Fast Crystal", "Instant client-side crystal feedback",
                Category.COMBAT, Items.END_CRYSTAL);
        enabled = false;
    }

    /** Called from the attack callback for the local player's own attacks only. */
    public void onPlayerAttack(World world, Entity target) {
        if (!(target instanceof EndCrystalEntity) || !(world instanceof ClientWorld cw)) return;
        if (instantHide.get()) {
            cw.removeEntity(target.getId(), Entity.RemovalReason.DISCARDED);
        }
        if (feedback.get()) {
            MinecraftClient mc = MinecraftClient.getInstance();
            if (mc.player != null) mc.player.playSound(SoundEvents.UI_BUTTON_CLICK.value(), 0.25f, 1.6f);
        }
    }
}
