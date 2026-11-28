package dev.crystalvision.gui;

import dev.crystalvision.module.impl.InterfaceModule;

/** Central place for GUI colours; accent colours/scale come from the Interface settings. */
public final class Theme {
    public static InterfaceModule iface;

    public static final int BG = 0xFF0C0C14;
    public static final int SIDE = 0xFF08080F;
    public static final int CARD = 0xFF151522;
    public static final int CARD_HOVER = 0xFF1D1D2E;
    public static final int FIELD = 0xFF11111B;
    public static final int TEXT = 0xFFEDEDF7;
    public static final int MUTED = 0xFF8B8BA7;
    public static final int TRACK = 0xFF2A2A3D;

    private Theme() { }

    public static int primary() { return iface == null ? 0xFF8B5CF6 : iface.primary.rgb(); }
    public static int secondary() { return iface == null ? 0xFF22D3EE : iface.secondary.rgb(); }
    public static float scale() { return iface == null ? 1f : iface.scale.getF(); }
    public static float speed() { return iface == null ? 1f : iface.speed.getF(); }
    public static int radius() { return iface == null ? 6 : iface.radius.getInt(); }
    public static float opacity() { return iface == null ? 0.94f : iface.opacity.getF() / 100f; }
}
