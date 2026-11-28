package dev.crystalvision.util;

import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;

/**
 * Passive observer of combat events (damage you deal / take). Purely informational:
 * it only reads state the client already knows and never sends anything.
 */
public final class CombatTracker {
    public static int hitSeq, takenSeq;
    public static double lastDealt, lastTaken;
    public static long hitTime, takenTime;

    private static LivingEntity target;
    private static float targetHealth;
    private static int pending;
    private static float selfHealth = -1f;

    private CombatTracker() { }

    public static void onAttack(Entity e) {
        if (e instanceof LivingEntity le) {
            target = le;
            targetHealth = le.getHealth() + le.getAbsorptionAmount();
            pending = 10;
        }
    }

    public static void tick(MinecraftClient mc) {
        if (mc.player == null) return;
        float cur = mc.player.getHealth() + mc.player.getAbsorptionAmount();
        if (selfHealth >= 0 && cur < selfHealth - 0.01f) {
            lastTaken = selfHealth - cur;
            takenSeq++;
            takenTime = System.currentTimeMillis();
        }
        selfHealth = cur;

        if (pending > 0 && target != null) {
            pending--;
            if (target.isRemoved()) {
                target = null;
                pending = 0;
                return;
            }
            float t = target.getHealth() + target.getAbsorptionAmount();
            if (t < targetHealth - 0.01f) {
                lastDealt = targetHealth - t;
                hitSeq++;
                hitTime = System.currentTimeMillis();
                target = null;
                pending = 0;
            }
        } else if (pending <= 0) {
            target = null;
        }
    }

    public static void reset() {
        target = null;
        pending = 0;
        selfHealth = -1f;
    }
}
