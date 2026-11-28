package dev.crystalvision;

import dev.crystalvision.config.ConfigManager;
import dev.crystalvision.gui.ClickGuiScreen;
import dev.crystalvision.module.ModuleManager;
import dev.crystalvision.module.impl.CrosshairModule;
import dev.crystalvision.module.impl.FastCrystalModule;
import dev.crystalvision.util.CombatTracker;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class CrystalVisionClient implements ClientModInitializer {
    public static final String MOD_ID = "crystalvision";
    public static final Logger LOGGER = LoggerFactory.getLogger("CrystalVision");

    /** Default: Right Shift. Rebindable in Options > Controls > Key Binds. */
    public static KeyBinding openKey;

    @Override
    public void onInitializeClient() {
        ModuleManager.init();
        ConfigManager.load();

        KeyBinding.Category category = KeyBinding.Category.create(Identifier.of(MOD_ID, "main"));
        openKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.crystalvision.open_gui", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_SHIFT, category));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (openKey.wasPressed()) {
                if (client.currentScreen == null && client.player != null) {
                    client.setScreen(new ClickGuiScreen());
                }
            }
            ModuleManager.tick(client);
            ConfigManager.tick();
        });

        // Our HUD (draggable components + overlays), drawn after the vanilla HUD.
        HudElementRegistry.addLast(Identifier.of(MOD_ID, "hud"), (graphics, tickCounter) -> ModuleManager.renderHud(graphics));

        // Custom crosshair replaces the vanilla one only while the module is enabled.
        HudElementRegistry.replaceElement(VanillaHudElements.CROSSHAIR, original -> (graphics, tickCounter) -> {
            if (!CrosshairModule.renderIfEnabled(graphics)) original.render(graphics, tickCounter);
        });

        // Passive hooks on the player's own attacks (no packets are created or modified here).
        AttackEntityCallback.EVENT.register((player, world, hand, entity, hitResult) -> {
            if (world.isClient() && player == MinecraftClient.getInstance().player) {
                CombatTracker.onAttack(entity);
                FastCrystalModule fc = ModuleManager.get(FastCrystalModule.class);
                if (fc != null && fc.enabled) fc.onPlayerAttack(world, entity);
            }
            return ActionResult.PASS;
        });

        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> ModuleManager.onDisconnect());
        ClientLifecycleEvents.CLIENT_STOPPING.register(client -> ConfigManager.save());

        LOGGER.info("CrystalVision loaded - press {} in-game to open the menu.", openKey.getBoundKeyLocalizedText().getString());
    }
}
