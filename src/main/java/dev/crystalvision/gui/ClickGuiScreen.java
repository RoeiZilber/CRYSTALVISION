package dev.crystalvision.gui;

import dev.crystalvision.CrystalVisionClient;
import dev.crystalvision.config.ConfigManager;
import dev.crystalvision.module.Category;
import dev.crystalvision.module.Module;
import dev.crystalvision.module.ModuleManager;
import dev.crystalvision.setting.Setting;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.client.util.InputUtil;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * The CrystalVision ClickGUI. Immediate-mode: every frame lays out and draws the whole
 * interface; clicks are polled from GLFW (see {@link Pointer}). Text input for the
 * search bar uses the vanilla TextFieldWidget.
 */
public class ClickGuiScreen extends Screen {
    private static final int W = 620, H = 424, SIDE = 150, CARD_H = 38;
    private static final int CX0 = SIDE + 10, CY0 = 50, CW = W - SIDE - 20, CH = H - 50 - 12;
    private static Category lastCat = Category.COMBAT;

    private TextFieldWidget search;
    private Category category = lastCat;
    private final Pointer ptr = new Pointer();
    private final float[] catAnim = new float[Category.values().length];
    private final Map<Setting, Boolean> poolOpen = new HashMap<>();
    private final List<Module> list = new ArrayList<>();
    private int[] settingsH = new int[16];

    private long lastNs, armedAt;
    private Setting armed, drag;
    private int dragPart;
    private float open, catFade = 1f, scroll, scrollTarget, maxScroll, ca, dt, spd = 1f;
    private int mx, my, clipT, clipB;
    private boolean prevKey;

    public ClickGuiScreen() {
        super(Text.literal("CrystalVision"));
    }

    @Override
    protected void init() {
        search = new TextFieldWidget(Gfx.tr(), 0, 0, 200, 12, Text.literal("Search"));
        search.setDrawsBackground(false);
        search.setMaxLength(32);
        search.setEditableColor(Theme.TEXT);
        search.setChangedListener(s -> { scroll = 0; scrollTarget = 0; });
        addSelectableChild(search);
        setInitialFocus(search);
        search.setFocused(true);
        ptr.sync();
        prevKey = keyDown();
    }

    @Override
    public boolean shouldPause() {
        return false;
    }

    @Override
    public void removed() {
        ConfigManager.save();
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        scrollTarget = Math.max(0f, Math.min(maxScroll, scrollTarget - (float) verticalAmount * 36f));
        return true;
    }

    private boolean keyDown() {
        InputUtil.Key k = KeyBindingHelper.getBoundKeyOf(CrystalVisionClient.openKey);
        if (k.getCategory() != InputUtil.Type.KEYSYM) return false;
        return GLFW.glfwGetKey(MinecraftClient.getInstance().getWindow().getHandle(), k.getCode()) == GLFW.GLFW_PRESS;
    }

    // ===================================================================== render
    @Override
    public void render(DrawContext g, int mouseX, int mouseY, float delta) {
        long now = System.nanoTime();
        dt = lastNs == 0 ? 0.016f : Math.min(0.1f, (now - lastNs) / 1_000_000_000f);
        lastNs = now;
        spd = Theme.speed();

        ptr.update();
        boolean kd = keyDown();
        if (kd && !prevKey) { close(); return; }
        prevKey = kd;
        if (!ptr.l) drag = null;

        open = Gfx.approach(open, 1f, 16f * spd, dt);
        catFade = Gfx.approach(catFade, 1f, 14f * spd, dt);
        scroll = Gfx.approach(scroll, scrollTarget, 18f * spd, dt);
        ca = open * catFade;

        g.fill(0, 0, width, height, Gfx.a(0xFF04040A, 0.60f * open));

        float s = Math.min(Theme.scale(), Math.min(width / (W + 16f), height / (H + 16f)));
        int px = Math.round((width / s - W) / 2f);
        int py = Math.round((height / s - H) / 2f + (1f - open) * 16f);
        mx = Math.round(mouseX / s) - px;
        my = Math.round(mouseY / s) - py;

        var m = g.getMatrices();
        m.pushMatrix();
        m.scale(s, s);
        m.translate((float) px, (float) py);

        drawPanel(g);
        drawSidebar(g);
        drawSearch(g, mouseX, mouseY, delta);
        drawContent(g);

        m.popMatrix();
    }

    private void drawPanel(DrawContext g) {
        int r = Theme.radius() + 4;
        for (int i = 4; i >= 1; i--) {
            Gfx.rrect(g, -i * 2, -i * 2 + 4, W + i * 4, H + i * 4, r + i * 2, Gfx.a(0xFF000000, 0.07f * open));
        }
        Gfx.rrect(g, 0, 0, W, H, r, Gfx.a(Theme.BG, open * Theme.opacity()));
        // gradient accent line on top
        for (int x = r; x < W - r; x += 4) {
            g.fill(x, 0, Math.min(x + 4, W - r), 2, Gfx.a(Gfx.mix(Theme.primary(), Theme.secondary(), (float) x / W), 0.95f * open));
        }
    }

    private void drawSidebar(DrawContext g) {
        int r = Theme.radius() + 4;
        int sideCol = Gfx.a(Theme.SIDE, open * Theme.opacity());
        Gfx.rrect(g, 0, 2, SIDE, H - 2, r, sideCol);
        g.fill(SIDE - r, 2, SIDE, H - r, sideCol);
        Gfx.gradientText(g, "CrystalVision", 16, 16, Theme.primary(), Theme.secondary(), open, true);
        Gfx.text(g, "Crystal PvP suite", 16, 29, Gfx.a(Theme.MUTED, open), false);

        Category[] cats = Category.values();
        for (int i = 0; i < cats.length; i++) {
            Category c = cats[i];
            int bx = 10, by = 56 + i * 34, bw = SIDE - 20, bh = 28;
            boolean hov = mx >= bx && mx < bx + bw && my >= by && my < by + bh;
            boolean sel = c == category && search.getText().isBlank();
            catAnim[i] = Gfx.approach(catAnim[i], sel ? 1f : hov ? 0.4f : 0f, 14f * spd, dt);
            if (catAnim[i] > 0.01f) Gfx.rrect(g, bx, by, bw, bh, 7, Gfx.a(Theme.primary(), 0.25f * catAnim[i] * open));
            if (sel) Gfx.rrect(g, bx, by + 6, 3, bh - 12, 1, Gfx.a(Theme.secondary(), open));
            g.drawItem(Gfx.stack(c.icon), bx + 10, by + 6);
            Gfx.text(g, c.label, bx + 34, by + 10, Gfx.a(Gfx.mix(Theme.MUTED, Theme.TEXT, Math.min(1f, catAnim[i] * 1.5f)), open), false);
            int on = 0, tot = 0;
            for (Module mod : ModuleManager.all()) if (mod.category == c && !mod.alwaysOn) { tot++; if (mod.enabled) on++; }
            if (tot > 0) {
                String cnt = on + "/" + tot;
                Gfx.text(g, cnt, bx + bw - Gfx.w(cnt) - 8, by + 10, Gfx.a(Theme.MUTED, open * 0.8f), false);
            }
            if (hov && ptr.lClick && c != category) {
                ptr.lClick = false;
                category = c;
                lastCat = c;
                search.setText("");
                catFade = 0f;
                scroll = 0;
                scrollTarget = 0;
            }
        }

        String key = CrystalVisionClient.openKey.getBoundKeyLocalizedText().getString();
        Gfx.text(g, "Left-click: toggle", 16, H - 52, Gfx.a(Theme.MUTED, open * 0.8f), false);
        Gfx.text(g, "Right-click: settings", 16, H - 41, Gfx.a(Theme.MUTED, open * 0.8f), false);
        Gfx.text(g, "[" + key + "] close", 16, H - 26, Gfx.a(Theme.secondary(), open * 0.9f), false);
    }

    private void drawSearch(DrawContext g, int mouseX, int mouseY, float delta) {
        int fx = SIDE + 14, fy = 12, fw = W - SIDE - 28, fh = 24;
        Gfx.rrect(g, fx, fy, fw, fh, 8, Gfx.a(Theme.FIELD, open));
        if (!search.getText().isEmpty()) {
            Gfx.rrect(g, fx + 8, fy + fh - 2, fw - 16, 1, 0, Gfx.a(Theme.primary(), 0.8f * open));
        }
        g.drawItem(Gfx.stack(Items.SPYGLASS), fx + 6, fy + 4);
        search.setX(fx + 28);
        search.setY(fy + 8);
        search.setWidth(fw - 38);
        if (search.getText().isEmpty()) {
            Gfx.text(g, "Search modules...", fx + 28, fy + 8, Gfx.a(Theme.MUTED, open * 0.8f), false);
        }
        search.render(g, mx, my, delta);
    }

    // ================================================================== content
    private boolean inContent() {
        return mx >= CX0 && mx < CX0 + CW && my >= CY0 && my < CY0 + CH;
    }

    private boolean hv(int rx, int ry, int rw, int rh) {
        return mx >= rx && mx < rx + rw && my >= Math.max(ry, clipT) && my < Math.min(ry + rh, clipB);
    }

    private void drawContent(DrawContext g) {
        String q = search.getText().trim().toLowerCase(Locale.ROOT);
        list.clear();
        for (Module mod : ModuleManager.all()) {
            if (q.isEmpty()) {
                if (mod.category == category) list.add(mod);
            } else if (mod.name.toLowerCase(Locale.ROOT).contains(q)
                    || mod.description.toLowerCase(Locale.ROOT).contains(q)
                    || mod.category.label.toLowerCase(Locale.ROOT).contains(q)) {
                list.add(mod);
            }
        }
        if (list.isEmpty()) {
            Gfx.textC(g, "No modules found", CX0 + CW / 2, CY0 + 40, Gfx.a(Theme.MUTED, ca), false);
            maxScroll = 0;
            return;
        }
        if (settingsH.length < list.size()) settingsH = new int[list.size() + 8];

        int cardW = CW - 10;
        int total = 0;
        for (int i = 0; i < list.size(); i++) {
            Module mod = list.get(i);
            mod.expandAnim = Gfx.approach(mod.expandAnim, mod.expanded ? 1f : 0f, 12f * spd, dt);
            mod.toggleAnim = Gfx.approach(mod.toggleAnim, mod.enabled ? 1f : 0f, 12f * spd, dt);
            settingsH[i] = settingsPass(null, mod, 0, 0, cardW);
            total += CARD_H + Math.round(mod.expandAnim * settingsH[i]) + 6;
        }
        maxScroll = Math.max(0, total - CH);
        scrollTarget = Math.max(0f, Math.min(maxScroll, scrollTarget));
        scroll = Math.max(0f, Math.min(maxScroll, scroll));

        g.enableScissor(CX0, CY0, CX0 + CW, CY0 + CH);
        int y = CY0 - Math.round(scroll);
        for (int i = 0; i < list.size(); i++) {
            Module mod = list.get(i);
            int h = CARD_H + Math.round(mod.expandAnim * settingsH[i]);
            if (y + h >= CY0 && y <= CY0 + CH) drawCard(g, mod, CX0, y, cardW, settingsH[i], h);
            y += h + 6;
        }
        g.disableScissor();

        if (maxScroll > 0) {
            int th = Math.max(24, CH * CH / (CH + (int) maxScroll));
            int ty = CY0 + Math.round((CH - th) * (scroll / maxScroll));
            Gfx.rrect(g, CX0 + CW - 4, CY0, 3, CH, 1, Gfx.a(Theme.TRACK, 0.5f * ca));
            Gfx.rrect(g, CX0 + CW - 4, ty, 3, th, 1, Gfx.a(Theme.primary(), 0.9f * ca));
        }
    }

    private void drawCard(DrawContext g, Module mod, int x, int y, int w, int sh, int h) {
        clipT = CY0;
        clipB = CY0 + CH;
        boolean hov = inContent() && hv(x, y, w, CARD_H);
        mod.hoverAnim = Gfx.approach(mod.hoverAnim, hov ? 1f : 0f, 14f * spd, dt);

        int r = Math.max(2, Theme.radius());
        Gfx.rrect(g, x, y, w, h, r, Gfx.a(Gfx.mix(Theme.CARD, Theme.CARD_HOVER, mod.hoverAnim), ca));
        if (mod.toggleAnim > 0.02f) {
            Gfx.rrect(g, x, y + 8, 3, CARD_H - 16, 1, Gfx.a(Theme.primary(), ca * mod.toggleAnim));
        }
        g.drawItem(Gfx.stack(mod.icon), x + 14, y + (CARD_H - 16) / 2);
        Gfx.text(g, mod.name, x + 40, y + 8, Gfx.a(Gfx.mix(0xFFB9B9CF, 0xFFFFFFFF, mod.toggleAnim), ca), false);
        Gfx.text(g, mod.description, x + 40, y + 21, Gfx.a(Theme.MUTED, ca), false);

        int chevX = x + w - 16, chevY = y + CARD_H / 2;
        if (!mod.alwaysOn) {
            int sx = x + w - 62, sy = y + (CARD_H - 16) / 2;
            Gfx.rrect(g, sx, sy, 34, 16, 8, Gfx.a(Gfx.mix(Theme.TRACK, Theme.primary(), mod.toggleAnim), ca));
            Gfx.rrect(g, sx + 2 + Math.round(18 * mod.toggleAnim), sy + 2, 12, 12, 6, Gfx.a(0xFFFFFFFF, ca));
        }
        chevron(g, chevX, chevY, mod.expanded, Gfx.a(hov ? Theme.TEXT : Theme.MUTED, ca));

        if (hov) {
            boolean onChevron = mx >= x + w - 30;
            if (ptr.lClick) {
                ptr.lClick = false;
                if (mod.alwaysOn || onChevron) mod.expanded = !mod.expanded;
                else mod.toggle();
            } else if (ptr.rClick) {
                ptr.rClick = false;
                mod.expanded = !mod.expanded;
            }
        }

        if (mod.expandAnim > 0.01f) {
            int top = y + CARD_H;
            g.fill(x + 12, top, x + w - 12, top + 1, Gfx.a(Theme.TRACK, ca * mod.expandAnim));
            g.enableScissor(x, top, x + w, y + h);
            clipT = Math.max(CY0, top);
            clipB = Math.min(CY0 + CH, y + h);
            settingsPass(g, mod, x, top, w);
            g.disableScissor();
        }
    }

    private void chevron(DrawContext g, int cx, int cy, boolean up, int color) {
        for (int k = 0; k < 4; k++) {
            int half = 3 - k;
            int row = up ? cy + 1 - k : cy - 2 + k;
            g.fill(cx - half, row, cx + half + 1, row + 1, color);
        }
    }

    // ================================================================= settings
    /** Lays out (g == null) or draws and handles input for all settings of a module. */
    private int settingsPass(DrawContext g, Module mod, int x, int y, int w) {
        int ix = x + 14, iw = w - 28, cy = y + 6;
        for (Setting s : mod.settings) {
            if (!s.visible.get()) continue;
            if (s instanceof Setting.Bool b) cy += boolRow(g, b, ix, cy, iw);
            else if (s instanceof Setting.Num n) cy += numRow(g, n, ix, cy, iw);
            else if (s instanceof Setting.Col c) cy += colRow(g, c, ix, cy, iw);
            else if (s instanceof Setting.Mode md) cy += modeRow(g, md, ix, cy, iw);
            else if (s instanceof Setting.Multi mu) cy += multiRow(g, mu, ix, cy, iw);
            else if (s instanceof Setting.Action a) cy += actionRow(g, a, ix, cy, iw);
        }
        return cy - y + 6;
    }

    private int boolRow(DrawContext g, Setting.Bool b, int ix, int cy, int iw) {
        if (g != null) {
            boolean hov = hv(ix - 6, cy, iw + 12, 22);
            b.hover = Gfx.approach(b.hover, hov ? 1f : 0f, 14f * spd, dt);
            b.anim = Gfx.approach(b.anim, b.get() ? 1f : 0f, 14f * spd, dt);
            if (b.hover > 0.01f) Gfx.rrect(g, ix - 6, cy + 1, iw + 12, 20, 5, Gfx.a(0xFFFFFFFF, 0.05f * b.hover * ca));
            Gfx.text(g, b.name, ix, cy + 7, Gfx.a(Theme.TEXT, ca), false);
            int sx = ix + iw - 26, sy = cy + 4;
            Gfx.rrect(g, sx, sy, 24, 13, 6, Gfx.a(Gfx.mix(Theme.TRACK, Theme.primary(), b.anim), ca));
            Gfx.rrect(g, sx + 2 + Math.round(11 * b.anim), sy + 2, 9, 9, 4, Gfx.a(0xFFFFFFFF, ca));
            if (hov && ptr.lClick) { b.toggle(); ptr.lClick = false; }
        }
        return 22;
    }

    private int numRow(DrawContext g, Setting.Num n, int ix, int cy, int iw) {
        if (g != null) {
            Gfx.text(g, n.name, ix, cy + 3, Gfx.a(Theme.TEXT, ca), false);
            String v = n.display();
            Gfx.text(g, v, ix + iw - Gfx.w(v), cy + 3, Gfx.a(Theme.secondary(), ca), false);
            if (hv(ix - 4, cy + 12, iw + 8, 18) && ptr.lClick) { drag = n; dragPart = 0; ptr.lClick = false; }
            if (drag == n) {
                float t = Math.max(0f, Math.min(1f, (mx - ix) / (float) iw));
                n.set(n.min + t * (n.max - n.min));
            }
            float f = n.fraction();
            int fillW = Math.max(4, Math.round(f * iw));
            Gfx.rrect(g, ix, cy + 19, iw, 4, 2, Gfx.a(Theme.TRACK, ca));
            Gfx.rrect(g, ix, cy + 19, fillW, 4, 2, Gfx.a(Gfx.mix(Theme.primary(), Theme.secondary(), f), ca));
            Gfx.rrect(g, ix + Math.round(f * iw) - 4, cy + 16, 9, 10, 4, Gfx.a(0xFFFFFFFF, ca));
        }
        return 32;
    }

    private int colRow(DrawContext g, Setting.Col c, int ix, int cy, int iw) {
        if (g != null) {
            Gfx.text(g, c.name, ix, cy + 3, Gfx.a(Theme.TEXT, ca), false);
            int rgb = c.rgb();
            Gfx.rrect(g, ix + iw - 32, cy + 1, 32, 12, 5, Gfx.a(rgb, ca));
            final int n = 40;
            for (int part = 0; part < 3; part++) {
                int sy = cy + 19 + part * 13;
                if (hv(ix - 2, sy - 2, iw + 4, 12) && ptr.lClick) { drag = c; dragPart = part; ptr.lClick = false; }
                for (int i = 0; i < n; i++) {
                    float t = i / (float) (n - 1);
                    int col = switch (part) {
                        case 0 -> Setting.Col.hsb(t, 1f, 1f);
                        case 1 -> Setting.Col.hsb(c.h, t, Math.max(c.b, 0.55f));
                        default -> Setting.Col.hsb(c.h, c.s, t);
                    };
                    int x0 = ix + i * iw / n, x1 = ix + (i + 1) * iw / n;
                    g.fill(x0, sy, Math.max(x1, x0 + 1), sy + 8, Gfx.a(col, ca));
                }
                float val = part == 0 ? c.h : part == 1 ? c.s : c.b;
                int kx = ix + Math.round(val * (iw - 1));
                g.fill(kx - 1, sy - 2, kx + 2, sy + 10, Gfx.a(0xFF000000, ca));
                g.fill(kx, sy - 1, kx + 1, sy + 9, Gfx.a(0xFFFFFFFF, ca));
            }
            if (drag == c) {
                float t = Math.max(0f, Math.min(1f, (mx - ix) / (float) iw));
                switch (dragPart) {
                    case 0 -> c.set(t, c.s, c.b);
                    case 1 -> c.set(c.h, t, c.b);
                    default -> c.set(c.h, c.s, t);
                }
            }
        }
        return 62;
    }

    private int modeRow(DrawContext g, Setting.Mode md, int ix, int cy, int iw) {
        if (g != null) {
            Gfx.text(g, md.name, ix, cy + 8, Gfx.a(Theme.TEXT, ca), false);
            String v = md.get();
            int pw = Gfx.w(v) + 18, pxx = ix + iw - pw;
            boolean hov = hv(pxx, cy + 3, pw, 18);
            md.hover = Gfx.approach(md.hover, hov ? 1f : 0f, 14f * spd, dt);
            Gfx.rrect(g, pxx, cy + 3, pw, 18, 7, Gfx.a(Gfx.mix(Theme.TRACK, Theme.primary(), 0.25f + 0.45f * md.hover), ca));
            Gfx.text(g, v, pxx + 9, cy + 8, Gfx.a(Theme.TEXT, ca), false);
            if (hov && ptr.lClick) { md.next(); ptr.lClick = false; }
            else if (hov && ptr.rClick) { md.prev(); ptr.rClick = false; }
        }
        return 24;
    }

    private int actionRow(DrawContext g, Setting.Action a, int ix, int cy, int iw) {
        if (g != null) {
            boolean hov = hv(ix, cy + 2, iw, 22);
            a.hover = Gfx.approach(a.hover, hov ? 1f : 0f, 14f * spd, dt);
            boolean isArmed = armed == a && System.currentTimeMillis() - armedAt < 3000;
            int base = isArmed ? 0xFFB3263E : Gfx.mix(Theme.TRACK, Theme.primary(), 0.2f + 0.5f * a.hover);
            Gfx.rrect(g, ix, cy + 2, iw, 22, 7, Gfx.a(base, ca));
            Gfx.textC(g, isArmed ? "Click again to confirm" : a.name, ix + iw / 2, cy + 9, Gfx.a(Theme.TEXT, ca), false);
            if (hov && ptr.lClick) {
                ptr.lClick = false;
                if (!a.confirm) a.run.run();
                else if (isArmed) { armed = null; a.run.run(); }
                else { armed = a; armedAt = System.currentTimeMillis(); }
            }
        }
        return 28;
    }

    /** Editable chip list: click a chip to remove it, "+ Add" opens the pool of available entries. */
    private int multiRow(DrawContext g, Setting.Multi mu, int ix, int cy, int iw) {
        boolean draw = g != null;
        if (draw) {
            Gfx.text(g, mu.name, ix, cy + 3, Gfx.a(Theme.TEXT, ca), false);
            String cnt = mu.selected().size() + "/" + mu.all.size() + "  click to remove";
            Gfx.text(g, cnt, ix + iw - Gfx.w(cnt), cy + 3, Gfx.a(Theme.MUTED, ca), false);
        }
        int y = cy + 17, x = ix;
        String toRemove = null, toAdd = null;

        for (String k : mu.selected()) {
            int cw = chipW(mu, k);
            if (x + cw > ix + iw) { x = ix; y += 24; }
            if (draw && chip(g, x, y, cw, mu.labelOf(k), mu.iconOf(k), Gfx.a(Theme.primary(), 0.30f), 0x77FF4D6D)) toRemove = k;
            x += cw + 4;
        }
        boolean isOpen = poolOpen.getOrDefault(mu, false);
        String tl = isOpen ? "Done" : "+ Add";
        int tw = Gfx.w(tl) + 14;
        if (x + tw > ix + iw) { x = ix; y += 24; }
        if (draw && chip(g, x, y, tw, tl, null, Gfx.a(Theme.secondary(), 0.25f), Gfx.a(Theme.secondary(), 0.55f))) {
            poolOpen.put(mu, !isOpen);
        }

        if (isOpen) {
            y += 26;
            if (draw) Gfx.text(g, "Available - click to add", ix, y, Gfx.a(Theme.MUTED, ca), false);
            y += 13;
            x = ix;
            boolean any = false;
            for (String k : mu.all) {
                if (mu.has(k)) continue;
                any = true;
                int cw = chipW(mu, k);
                if (x + cw > ix + iw) { x = ix; y += 24; }
                if (draw && chip(g, x, y, cw, mu.labelOf(k), mu.iconOf(k), 0x552A2A3D, 0x7728C76F)) toAdd = k;
                x += cw + 4;
            }
            if (!any) {
                if (draw) Gfx.text(g, "Everything is already added", ix, y + 5, Gfx.a(Theme.MUTED, ca), false);
            }
        }
        if (toRemove != null) mu.remove(toRemove);
        if (toAdd != null) mu.add(toAdd);
        return y + 24 - cy;
    }

    private int chipW(Setting.Multi mu, String k) {
        return Gfx.w(mu.labelOf(k)) + 12 + (mu.iconOf(k) != null ? 18 : 0);
    }

    private boolean chip(DrawContext g, int x, int y, int w, String label, Item icon, int base, int hoverCol) {
        boolean hov = hv(x, y, w, 20);
        Gfx.rrect(g, x, y, w, 20, 6, Gfx.a(hov ? hoverCol : base, ca));
        int tx = x + 6;
        if (icon != null) {
            g.drawItem(Gfx.stack(icon), x + 3, y + 2);
            tx = x + 24;
        }
        Gfx.text(g, label, tx, y + 6, Gfx.a(Theme.TEXT, ca), false);
        if (hov && ptr.lClick) {
            ptr.lClick = false;
            return true;
        }
        return false;
    }
}
