package dev.crystalvision.module.impl;

import dev.crystalvision.gui.Gfx;
import dev.crystalvision.gui.Theme;
import dev.crystalvision.module.Category;
import dev.crystalvision.module.Module;
import dev.crystalvision.setting.Setting;
import dev.crystalvision.util.Inv;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.RespawnAnchorBlock;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.item.Items;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.world.World;

/**
 * Fast Anchor - an interaction assist. While you look at a Respawn Anchor it shows a smooth
 * charge indicator, your glowstone count and a warning when it would explode.
 * It only reads what the client already knows. It never charges or detonates anything;
 * every click stays under your control.
 */
public final class FastAnchorModule extends Module {
    private final Setting.Bool charge = add(new Setting.Bool("Charge indicator", true));
    private final Setting.Bool warn = add(new Setting.Bool("Explosion warning", true));
    private final Setting.Bool glow = add(new Setting.Bool("Glowstone count", true));
    private final Setting.Num offset = add(new Setting.Num("Vertical offset", 26, 8, 80, 1, "px"));
    private final Setting.Col accent = add(new Setting.Col("Accent color", 0xFF22D3EE));
    private final Setting.Col warnColor = add(new Setting.Col("Warning color", 0xFFFF4D6D));

    private int charges = -1, lastCharges;
    private boolean nether;
    private float show;
    private final float[] pip = new float[4];

    public FastAnchorModule() {
        super("fast_anchor", "Fast Anchor", "Smooth anchor charge indicator & warnings",
                Category.COMBAT, Items.RESPAWN_ANCHOR);
        enabled = true;
    }

    @Override
    public void onTick(MinecraftClient mc) {
        charges = -1;
        if (mc.world != null && mc.crosshairTarget instanceof BlockHitResult bhr
                && bhr.getType() == HitResult.Type.BLOCK) {
            BlockState st = mc.world.getBlockState(bhr.getBlockPos());
            if (st.isOf(Blocks.RESPAWN_ANCHOR)) charges = st.get(RespawnAnchorBlock.CHARGES);
        }
        if (charges >= 0) lastCharges = charges;
        nether = mc.world != null && mc.world.getRegistryKey() == World.NETHER;
    }

    @Override
    public void onDisconnect() {
        charges = -1;
        show = 0;
    }

    @Override
    public void renderOverlay(DrawContext g) {
        show = Gfx.approach(show, charges >= 0 && charge.get() ? 1f : 0f, 14f, Gfx.dt);
        if (show < 0.02f) return;

        String status = lastCharges >= 4 ? "Fully charged" : lastCharges <= 0 ? "Uncharged" : "Charge " + lastCharges + "/4";
        String warnTxt = "Explodes outside the Nether";
        String gs = "Glowstone x" + Inv.count(Items.GLOWSTONE);
        boolean showWarn = warn.get() && !nether;

        int w = 4 * 16 + 20;
        w = Math.max(w, Gfx.w(status) + 20);
        if (showWarn) w = Math.max(w, Gfx.w(warnTxt) + 20);
        if (glow.get()) w = Math.max(w, Gfx.w(gs) + 20);
        int h = 8 + 11 + 12 + (showWarn ? 11 : 0) + (glow.get() ? 11 : 0) + 4;

        int cx = g.getScaledWindowWidth() / 2, cy = g.getScaledWindowHeight() / 2 + offset.getInt();
        int x = cx - w / 2, y = cy;
        int acc = accent.rgb();
        Gfx.rrect(g, x, y, w, h, 5, Gfx.a(0xFF0B0B14, 0.78f * show));
        Gfx.rrect(g, x + 6, y, w - 12, 2, 1, Gfx.a(acc, show));

        int ty = y + 7;
        Gfx.textC(g, status, cx, ty, Gfx.a(lastCharges >= 4 ? acc : Theme.TEXT, show), true);
        ty += 12;

        int px = cx - (4 * 14 + 3 * 3) / 2;
        for (int i = 0; i < 4; i++) {
            pip[i] = Gfx.approach(pip[i], i < lastCharges ? 1f : 0f, 16f, Gfx.dt);
            Gfx.rrect(g, px + i * 17, ty, 14, 6, 2, Gfx.a(Gfx.mix(Theme.TRACK, acc, pip[i]), show));
        }
        ty += 11;
        if (showWarn) {
            Gfx.textC(g, warnTxt, cx, ty, Gfx.a(warnColor.rgb(), show), true);
            ty += 11;
        }
        if (glow.get()) Gfx.textC(g, gs, cx, ty, Gfx.a(Theme.MUTED, show), true);
    }
}
