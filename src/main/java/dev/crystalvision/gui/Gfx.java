package dev.crystalvision.gui;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

import java.util.HashMap;
import java.util.Map;

/** Small immediate-mode drawing toolkit (rounded rects, gradients, animation helpers). */
public final class Gfx {
    /** Seconds since the previous frame (updated once per frame by ModuleManager.renderHud). */
    public static float dt = 0.016f;
    private static long lastNs;
    private static final Map<Item, ItemStack> STACKS = new HashMap<>();

    private Gfx() { }

    public static void frame() {
        long n = System.nanoTime();
        dt = lastNs == 0 ? 0.016f : Math.min(0.1f, (n - lastNs) / 1_000_000_000f);
        lastNs = n;
    }

    public static ItemStack stack(Item item) {
        ItemStack s = STACKS.get(item);
        if (s == null) {
            s = new ItemStack(item);
            STACKS.put(item, s);
        }
        return s;
    }

    /** Frame-rate independent exponential smoothing. */
    public static float approach(float cur, float target, float rate, float dt) {
        float v = cur + (target - cur) * (1f - (float) Math.exp(-rate * dt));
        return Math.abs(target - v) < 0.002f ? target : v;
    }

    public static int a(int c, float m) {
        m = Math.max(0f, Math.min(1f, m));
        int al = Math.round(((c >>> 24) & 255) * m);
        return (al << 24) | (c & 0xFFFFFF);
    }

    public static int mix(int c1, int c2, float t) {
        t = Math.max(0f, Math.min(1f, t));
        int al = (int) (((c1 >>> 24) & 255) + ((((c2 >>> 24) & 255) - ((c1 >>> 24) & 255)) * t));
        int r = (int) (((c1 >> 16) & 255) + ((((c2 >> 16) & 255) - ((c1 >> 16) & 255)) * t));
        int g = (int) (((c1 >> 8) & 255) + ((((c2 >> 8) & 255) - ((c1 >> 8) & 255)) * t));
        int b = (int) ((c1 & 255) + (((c2 & 255) - (c1 & 255)) * t));
        return (al << 24) | (r << 16) | (g << 8) | b;
    }

    public static TextRenderer tr() { return MinecraftClient.getInstance().textRenderer; }

    public static int w(String s) { return tr().getWidth(s); }

    public static void text(DrawContext g, String s, int x, int y, int color, boolean shadow) {
        if (((color >>> 24) & 255) < 8) return;
        g.drawText(tr(), s, x, y, color, shadow);
    }

    public static void textC(DrawContext g, String s, int cx, int y, int color, boolean shadow) {
        text(g, s, cx - w(s) / 2, y, color, shadow);
    }

    /** Filled rounded rectangle (scan-line corners, cheap and crisp). */
    public static void rrect(DrawContext g, int x, int y, int w, int h, int r, int color) {
        if (((color >>> 24) & 255) == 0 || w <= 0 || h <= 0) return;
        r = Math.min(r, Math.min(w, h) / 2);
        if (r <= 0) {
            g.fill(x, y, x + w, y + h, color);
            return;
        }
        g.fill(x, y + r, x + w, y + h - r, color);
        for (int i = 0; i < r; i++) {
            double dy = r - i - 0.5;
            int inset = (int) Math.round(r - Math.sqrt(r * r - dy * dy));
            g.fill(x + inset, y + i, x + w - inset, y + i + 1, color);
            g.fill(x + inset, y + h - 1 - i, x + w - inset, y + h - i, color);
        }
    }

    public static void outline(DrawContext g, int x, int y, int w, int h, int color) {
        g.fill(x, y, x + w, y + 1, color);
        g.fill(x, y + h - 1, x + w, y + h, color);
        g.fill(x, y, x + 1, y + h, color);
        g.fill(x + w - 1, y, x + w, y + h, color);
    }

    /** Standard HUD component background: translucent dark rounded panel with an accent strip. */
    public static void panel(DrawContext g, int x, int y, int w, int h, int accent) {
        rrect(g, x, y, w, h, 4, 0xB80B0B14);
        rrect(g, x, y + 3, 2, h - 6, 1, accent);
    }

    public static void gradientText(DrawContext g, String s, int x, int y, int c1, int c2, float alpha, boolean shadow) {
        int cx = x;
        int n = Math.max(1, s.length() - 1);
        for (int i = 0; i < s.length(); i++) {
            String ch = String.valueOf(s.charAt(i));
            text(g, ch, cx, y, a(mix(c1, c2, (float) i / n), alpha), shadow);
            cx += w(ch);
        }
    }

    /** Soft coloured vignette around the screen edges. */
    public static void edgeGlow(DrawContext g, int color, float alpha, int thickness) {
        if (alpha <= 0.01f) return;
        int w = g.getScaledWindowWidth(), h = g.getScaledWindowHeight();
        for (int i = 0; i < thickness; i += 2) {
            float f = 1f - (float) i / thickness;
            int c = a(color, alpha * f * f);
            g.fill(0, i, w, i + 2, c);
            g.fill(0, h - i - 2, w, h - i, c);
            g.fill(i, 0, i + 2, h, c);
            g.fill(w - i - 2, 0, w - i, h, c);
        }
    }

    /** 0..1 -> red / yellow / green. */
    public static int pctColor(float p) {
        p = Math.max(0f, Math.min(1f, p));
        return p < 0.5f ? mix(0xFFFF4D4D, 0xFFFFD24D, p * 2f) : mix(0xFFFFD24D, 0xFF4DFF88, (p - 0.5f) * 2f);
    }
}
