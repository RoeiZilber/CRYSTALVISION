package dev.crystalvision.gui;

import dev.crystalvision.config.ConfigManager;
import dev.crystalvision.module.Module;
import dev.crystalvision.module.ModuleManager;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

import java.util.List;

/**
 * HUD layout editor: drag any enabled component, snap to edges/center,
 * and add or remove components with the chips at the bottom.
 */
public class HudEditorScreen extends Screen {
    private final Screen parent;
    private final Pointer ptr = new Pointer();
    private Module dragging;
    private int offX, offY;
    private boolean guideX, guideY;

    public HudEditorScreen(Screen parent) {
        super(Text.literal("HUD Editor"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        ptr.sync();
    }

    @Override
    public boolean shouldPause() {
        return false;
    }

    @Override
    public void close() {
        if (client != null) client.setScreen(parent);
    }

    @Override
    public void removed() {
        ConfigManager.save();
    }

    @Override
    public void render(DrawContext g, int mouseX, int mouseY, float delta) {
        ptr.update();
        g.fill(0, 0, width, height, 0x88060610);

        Gfx.textC(g, "HUD Editor", width / 2, 12, Theme.TEXT, true);
        Gfx.textC(g, "Drag components to move them  -  click the chips below to add or remove  -  ESC to go back",
                width / 2, 25, Theme.MUTED, false);

        int prim = Theme.primary(), sec = Theme.secondary();
        if (guideX && dragging != null) g.fill(width / 2, 0, width / 2 + 1, height, Gfx.a(sec, 0.7f));
        if (guideY && dragging != null) g.fill(0, height / 2, width, height / 2 + 1, Gfx.a(sec, 0.7f));

        List<Module> huds = ModuleManager.huds();

        // pick a component on click (topmost = last in list)
        if (ptr.lClick) {
            for (int i = huds.size() - 1; i >= 0; i--) {
                Module m = huds.get(i);
                if (!m.enabled) continue;
                int x = clampX(m), y = clampY(m);
                if (mouseX >= x && mouseX < x + m.hudW && mouseY >= y && mouseY < y + m.hudH) {
                    dragging = m;
                    offX = mouseX - x;
                    offY = mouseY - y;
                    ptr.lClick = false;
                    break;
                }
            }
        }

        guideX = false;
        guideY = false;
        if (dragging != null) {
            if (!ptr.l) {
                dragging = null;
                ConfigManager.markDirty();
            } else {
                int nx = mouseX - offX, ny = mouseY - offY;
                int w = dragging.hudW, h = dragging.hudH;
                if (Math.abs(nx + w / 2 - width / 2) < 5) { nx = width / 2 - w / 2; guideX = true; }
                if (Math.abs(ny + h / 2 - height / 2) < 5) { ny = height / 2 - h / 2; guideY = true; }
                if (Math.abs(nx) < 5) nx = 0;
                if (Math.abs(nx + w - width) < 5) nx = width - w;
                if (Math.abs(ny) < 5) ny = 0;
                if (Math.abs(ny + h - height) < 5) ny = height - h;
                dragging.hudX = Math.max(0, Math.min(nx, Math.max(0, width - w)));
                dragging.hudY = Math.max(0, Math.min(ny, Math.max(0, height - h)));
                ConfigManager.markDirty();
            }
        }

        for (Module m : huds) {
            if (!m.enabled) continue;
            int x = clampX(m), y = clampY(m);
            boolean hov = mouseX >= x && mouseX < x + m.hudW && mouseY >= y && mouseY < y + m.hudH;
            int col = (dragging == m) ? sec : hov ? prim : Gfx.a(prim, 0.7f);
            g.fill(x - 1, y - 1, x + m.hudW + 1, y + m.hudH + 1, Gfx.a(prim, hov || dragging == m ? 0.18f : 0.08f));
            Gfx.outline(g, x - 1, y - 1, m.hudW + 2, m.hudH + 2, col);
            Gfx.text(g, m.name, x, y - 11, Gfx.a(Theme.TEXT, 0.9f), true);
        }

        // add / remove chips
        int total = 0;
        for (Module m : huds) total += Gfx.w(m.name) + 40;
        int cx = (width - total) / 2, cy = height - 34;
        for (Module m : huds) {
            int cw = Gfx.w(m.name) + 36;
            boolean hov = mouseX >= cx && mouseX < cx + cw && mouseY >= cy && mouseY < cy + 22;
            int base = m.enabled ? Gfx.a(prim, hov ? 0.65f : 0.45f) : (hov ? 0xAA3A3A52 : 0xAA20202E);
            Gfx.rrect(g, cx, cy, cw, 22, 8, base);
            g.drawItem(Gfx.stack(m.icon), cx + 4, cy + 3);
            Gfx.text(g, m.name, cx + 26, cy + 7, m.enabled ? Theme.TEXT : Theme.MUTED, false);
            if (hov && ptr.lClick) {
                ptr.lClick = false;
                m.toggle();
            }
            cx += cw + 4;
        }
    }

    private int clampX(Module m) {
        return Math.max(0, Math.min(m.hudX, width - m.hudW));
    }

    private int clampY(Module m) {
        return Math.max(0, Math.min(m.hudY, height - m.hudH));
    }
}
