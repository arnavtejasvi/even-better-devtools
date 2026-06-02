package com.arnav.devtools;

import com.arnav.devtools.config.ConfigWatcher;
import com.arnav.devtools.hud.PerformanceHud;
import com.arnav.devtools.log.DevToolsLogAppender;
import com.arnav.devtools.log.LogViewerScreen;
import com.arnav.devtools.mixin.MixinInspectorScreen;
import com.arnav.devtools.registry.RegistryBrowserScreen;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.core.LoggerContext;
import org.apache.logging.log4j.core.config.Configuration;
import org.apache.logging.log4j.core.config.LoggerConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class DevToolsClient implements ClientModInitializer {
    private static final Logger LOGGER = LoggerFactory.getLogger("devtools");

    // Force DevToolsKeys class loading (and keybinding registration) during init
    private static final net.minecraft.client.option.KeyBinding KEY_LOG = DevToolsKeys.OPEN_LOG_VIEWER;
    private static final net.minecraft.client.option.KeyBinding KEY_REG = DevToolsKeys.OPEN_REGISTRY_BROWSER;
    private static final net.minecraft.client.option.KeyBinding KEY_MIX = DevToolsKeys.OPEN_MIXIN_INSPECTOR;

    @Override
    public void onInitializeClient() {
        installLogAppender();
        ConfigWatcher.start(FabricLoader.getInstance().getConfigDir());

        ClientTickEvents.END_CLIENT_TICK.register(this::onTick);
        ClientLifecycleEvents.CLIENT_STOPPING.register(c -> ConfigWatcher.stop());
        HudRenderCallback.EVENT.register((ctx, tickDeltaManager) -> PerformanceHud.render(ctx));

        LOGGER.info("Even Better Developer Tools initialized.");
    }

    private void onTick(MinecraftClient client) {
        while (DevToolsKeys.OPEN_LOG_VIEWER.wasPressed()) {
            client.setScreen(new LogViewerScreen());
        }
        while (DevToolsKeys.OPEN_REGISTRY_BROWSER.wasPressed()) {
            client.setScreen(new RegistryBrowserScreen());
        }
        while (DevToolsKeys.OPEN_MIXIN_INSPECTOR.wasPressed()) {
            client.setScreen(new MixinInspectorScreen());
        }
        while (DevToolsKeys.TOGGLE_PERF_HUD.wasPressed()) {
            PerformanceHud.enabled = !PerformanceHud.enabled;
        }
    }

    private static void installLogAppender() {
        try {
            LoggerContext ctx = (LoggerContext) LogManager.getContext(false);
            Configuration cfg = ctx.getConfiguration();
            DevToolsLogAppender appender = new DevToolsLogAppender();
            appender.start();
            cfg.addAppender(appender);
            LoggerConfig root = cfg.getRootLogger();
            root.addAppender(appender, null, null);
            ctx.updateLoggers();
        } catch (Exception e) {
            LOGGER.warn("Could not install log appender: {}", e.getMessage());
        }
    }
}
