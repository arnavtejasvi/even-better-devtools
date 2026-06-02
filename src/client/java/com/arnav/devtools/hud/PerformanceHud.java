package com.arnav.devtools.hud;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.ClientPlayNetworkHandler;
import net.minecraft.client.network.PlayerListEntry;

import java.lang.management.GarbageCollectorMXBean;
import java.lang.management.ManagementFactory;
import java.util.List;

public final class PerformanceHud {
    public static boolean enabled = false;

    private static final int BG   = 0xAA000000;
    private static final int WHITE = 0xFFFFFF;
    private static final int PAD  = 4;

    private PerformanceHud() {}

    public static void render(DrawContext ctx) {
        if (!enabled) return;
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null) return;

        Runtime rt = Runtime.getRuntime();
        long usedMb  = (rt.totalMemory() - rt.freeMemory()) / (1024 * 1024);
        long maxMb   = rt.maxMemory() / (1024 * 1024);

        long gcCount = 0, gcTimeMs = 0;
        for (GarbageCollectorMXBean gc : ManagementFactory.getGarbageCollectorMXBeans()) {
            long c = gc.getCollectionCount(), t = gc.getCollectionTime();
            if (c > 0) gcCount  += c;
            if (t > 0) gcTimeMs += t;
        }

        int fps = client.getCurrentFps();
        float frameMs = fps > 0 ? 1000f / fps : 0f;

        int ping = -1;
        ClientPlayNetworkHandler handler = client.getNetworkHandler();
        if (handler != null) {
            PlayerListEntry entry = handler.getPlayerListEntry(client.player.getUuid());
            if (entry != null) ping = entry.getLatency();
        }

        List<String> lines = buildLines(fps, frameMs, usedMb, maxMb, gcCount, gcTimeMs, ping);

        var tr = client.textRenderer;
        int lineH  = tr.fontHeight + 2;
        int panelW = 180;
        int panelH = PAD * 2 + lineH * lines.size();

        ctx.fill(2, 2, 2 + panelW, 2 + panelH, BG);
        int y = 2 + PAD;
        for (String line : lines) {
            ctx.drawTextWithShadow(tr, line, 2 + PAD, y, WHITE);
            y += lineH;
        }
    }

    private static List<String> buildLines(int fps, float frameMs, long usedMb, long maxMb,
                                           long gcCount, long gcTimeMs, int ping) {
        int pct = (int)(usedMb * 100 / Math.max(maxMb, 1));
        String fpsLine  = "FPS   " + fpsColor(fps) + fps + " §7(" + String.format("%.1f", frameMs) + "ms)";
        String memLine  = "Mem   " + memColor(pct) + usedMb + "§7/" + maxMb + " MB §7(" + pct + "%)";
        String gcLine   = "GC    §7" + gcCount + " coll · " + String.format("%.1fs", gcTimeMs / 1000.0);
        if (ping >= 0) {
            String pingLine = "Ping  " + pingColor(ping) + ping + "ms";
            return List.of(fpsLine, memLine, gcLine, pingLine);
        }
        return List.of(fpsLine, memLine, gcLine);
    }

    private static String fpsColor(int fps) {
        if (fps >= 60) return "§a"; if (fps >= 30) return "§e"; return "§c";
    }
    private static String memColor(int pct) {
        if (pct < 60) return "§a"; if (pct < 80) return "§e"; return "§c";
    }
    private static String pingColor(int ping) {
        if (ping < 100) return "§a"; if (ping < 200) return "§e"; return "§c";
    }
}
