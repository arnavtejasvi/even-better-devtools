package com.arnav.devtools;

import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.option.KeyBinding;
import org.lwjgl.glfw.GLFW;

public final class DevToolsKeys {
    public static final KeyBinding OPEN_LOG_VIEWER = KeyBindingHelper.registerKeyBinding(
        new KeyBinding("key.devtools.log_viewer", GLFW.GLFW_KEY_UNKNOWN, "key.category.devtools"));

    public static final KeyBinding OPEN_REGISTRY_BROWSER = KeyBindingHelper.registerKeyBinding(
        new KeyBinding("key.devtools.registry_browser", GLFW.GLFW_KEY_UNKNOWN, "key.category.devtools"));

    public static final KeyBinding OPEN_MIXIN_INSPECTOR = KeyBindingHelper.registerKeyBinding(
        new KeyBinding("key.devtools.mixin_inspector", GLFW.GLFW_KEY_UNKNOWN, "key.category.devtools"));

    public static final KeyBinding TOGGLE_PERF_HUD = KeyBindingHelper.registerKeyBinding(
        new KeyBinding("key.devtools.perf_hud", GLFW.GLFW_KEY_UNKNOWN, "key.category.devtools"));

    private DevToolsKeys() {}
}
