package com.arnav.devtools.config;

import net.minecraft.client.MinecraftClient;
import net.minecraft.text.Text;

import java.nio.file.FileSystems;
import java.nio.file.Path;
import java.nio.file.WatchEvent;
import java.nio.file.WatchKey;
import java.nio.file.WatchService;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.TimeUnit;

import static java.nio.file.StandardWatchEventKinds.ENTRY_MODIFY;
import static java.nio.file.StandardWatchEventKinds.OVERFLOW;

public final class ConfigWatcher {
    private static final long DEBOUNCE_MS = 300;
    private static Thread thread;

    private ConfigWatcher() {}

    public static void start(Path configDir) {
        thread = new Thread(() -> watch(configDir), "devtools-config-watcher");
        thread.setDaemon(true);
        thread.start();
    }

    public static void stop() {
        if (thread != null) thread.interrupt();
    }

    private static void watch(Path configDir) {
        try (WatchService watcher = FileSystems.getDefault().newWatchService()) {
            configDir.register(watcher, ENTRY_MODIFY);
            Map<String, Long> lastFired = new HashMap<>();

            while (!Thread.currentThread().isInterrupted()) {
                WatchKey key = watcher.poll(500, TimeUnit.MILLISECONDS);
                if (key == null) continue;

                for (WatchEvent<?> event : key.pollEvents()) {
                    if (event.kind() == OVERFLOW) continue;
                    Path changed = (Path) event.context();
                    String name = changed.getFileName().toString();
                    long now = System.currentTimeMillis();
                    if (now - lastFired.getOrDefault(name, 0L) < DEBOUNCE_MS) continue;
                    lastFired.put(name, now);

                    Path full = configDir.resolve(changed);
                    MinecraftClient client = MinecraftClient.getInstance();
                    if (client != null) {
                        client.execute(() -> {
                            ConfigReloadEvent.EVENT.invoker().onReload(full);
                            if (client.player != null) {
                                client.player.sendMessage(
                                    Text.literal("§e[DevTools]§r Config changed: §f" + name), true);
                            }
                        });
                    }
                }
                key.reset();
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } catch (Exception e) {
            // watcher closed or config dir inaccessible — stop silently
        }
    }
}
