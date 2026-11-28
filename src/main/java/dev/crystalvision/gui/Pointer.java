package dev.crystalvision.gui;

import net.minecraft.client.MinecraftClient;
import org.lwjgl.glfw.GLFW;

/**
 * Edge-detecting mouse poller. Using GLFW directly keeps the GUI independent of the
 * Screen input method signatures, which Mojang changes between versions.
 */
public final class Pointer {
    public boolean l, r, lClick, rClick;

    private static long win() {
        return MinecraftClient.getInstance().getWindow().getHandle();
    }

    public void sync() {
        l = GLFW.glfwGetMouseButton(win(), GLFW.GLFW_MOUSE_BUTTON_LEFT) == GLFW.GLFW_PRESS;
        r = GLFW.glfwGetMouseButton(win(), GLFW.GLFW_MOUSE_BUTTON_RIGHT) == GLFW.GLFW_PRESS;
        lClick = false;
        rClick = false;
    }

    public void update() {
        boolean nl = GLFW.glfwGetMouseButton(win(), GLFW.GLFW_MOUSE_BUTTON_LEFT) == GLFW.GLFW_PRESS;
        boolean nr = GLFW.glfwGetMouseButton(win(), GLFW.GLFW_MOUSE_BUTTON_RIGHT) == GLFW.GLFW_PRESS;
        lClick = nl && !l;
        rClick = nr && !r;
        l = nl;
        r = nr;
    }
}
