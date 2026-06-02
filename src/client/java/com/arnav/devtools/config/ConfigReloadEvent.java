package com.arnav.devtools.config;

import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.event.EventFactory;

import java.nio.file.Path;

public final class ConfigReloadEvent {
    public static final Event<Listener> EVENT = EventFactory.createArrayBacked(
        Listener.class,
        listeners -> path -> {
            for (Listener l : listeners) l.onReload(path);
        }
    );

    @FunctionalInterface
    public interface Listener {
        void onReload(Path configFile);
    }

    private ConfigReloadEvent() {}
}
