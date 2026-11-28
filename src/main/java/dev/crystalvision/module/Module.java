package dev.crystalvision.module;

import dev.crystalvision.config.ConfigManager;
import dev.crystalvision.setting.Setting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.item.Item;

import java.util.ArrayList;
import java.util.List;

public abstract class Module {
    public final String id, name, description;
    public final Category category;
    public final Item icon;
    public final List<Setting> settings = new ArrayList<>();

    public boolean enabled;
    public boolean alwaysOn;

    /** Draggable HUD component data (positions are in scaled GUI pixels). */
    public boolean hasHud;
    public int hudX, hudY, hudW = 100, hudH = 14;

    // defaults captured by ModuleManager (for "reset all")
    public boolean defEnabled;
    public int defX, defY;

    // GUI animation state
    public boolean expanded;
    public float expandAnim, toggleAnim, hoverAnim;

    protected Module(String id, String name, String description, Category category, Item icon) {
        this.id = id;
        this.name = name;
        this.description = description;
        this.category = category;
        this.icon = icon;
    }

    protected <S extends Setting> S add(S s) {
        settings.add(s);
        return s;
    }

    protected void hud(int x, int y) {
        hasHud = true;
        hudX = x;
        hudY = y;
    }

    public void setEnabled(boolean v) {
        if (alwaysOn) v = true;
        if (v == enabled) return;
        enabled = v;
        if (v) onEnable(); else onDisable();
        ConfigManager.markDirty();
    }

    public void toggle() { setEnabled(!enabled); }

    public void onEnable() { }
    public void onDisable() { }
    public void onTick(MinecraftClient mc) { }
    public void onDisconnect() { }

    /** Draggable component. (x, y) is the already-clamped top-left. Must set hudW/hudH. */
    public void renderHud(DrawContext g, int x, int y) { }

    /** Free-floating overlay (crosshair-relative effects, full-screen flashes...). */
    public void renderOverlay(DrawContext g) { }

    /** Restores defaults (settings, HUD position, enabled state). */
    public void resetSettingsInternal() {
        for (Setting s : settings) s.reset();
        hudX = defX;
        hudY = defY;
        setEnabled(defEnabled);
    }

    protected void size(int w, int h) {
        hudW = w;
        hudH = h;
    }
}
