package com.arnav.devtools.log;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.CyclingButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;

public final class LogViewerScreen extends Screen {
    private static final int LINE_H    = 11;
    private static final int HEADER_H  = 36;
    private static final int PADDING   = 4;

    private static final int[] LEVEL_COLORS = {
        0xFF5555, // FATAL
        0xFF5555, // ERROR
        0xFFFF55, // WARN
        0xAAAAAA, // INFO
        0x555555, // DEBUG
        0x555555, // TRACE
    };

    private static final String[] LEVELS = {"ALL", "DEBUG", "INFO", "WARN", "ERROR"};
    private static final SimpleDateFormat TIME_FMT = new SimpleDateFormat("HH:mm:ss");

    private TextFieldWidget filterField;
    private int levelIndex   = 0;  // 0 = ALL
    private boolean autoScroll = true;
    private int scrollOffset   = 0;
    private List<LogBuffer.LogLine> filtered = List.of();

    public LogViewerScreen() {
        super(Text.translatable("screen.devtools.log_viewer.title"));
    }

    @Override
    protected void init() {
        filterField = this.addDrawableChild(
            new TextFieldWidget(textRenderer, PADDING, HEADER_H, this.width - 130, 18,
                Text.translatable("screen.devtools.log_viewer.filter")));
        filterField.setMaxLength(128);
        filterField.setSuggestion("Filter...");
        filterField.setChangedListener(s -> { scrollOffset = 0; rebuildFiltered(); });

        this.addDrawableChild(CyclingButtonWidget.<String>builder(Text::literal)
            .values(List.of(LEVELS))
            .initially(LEVELS[levelIndex])
            .build(this.width - 122, HEADER_H, 60, 18,
                Text.literal("Level"), (btn, v) -> {
                    for (int i = 0; i < LEVELS.length; i++) if (LEVELS[i].equals(v)) levelIndex = i;
                    scrollOffset = 0;
                    rebuildFiltered();
                }));

        this.addDrawableChild(CyclingButtonWidget.onOffBuilder(autoScroll)
            .build(this.width - 58, HEADER_H, 54, 18,
                Text.translatable("screen.devtools.log_viewer.autoscroll"),
                (btn, v) -> autoScroll = v));

        rebuildFiltered();
    }

    private void rebuildFiltered() {
        String query = filterField == null ? "" : filterField.getText().toLowerCase();
        String levelFilter = LEVELS[levelIndex];

        filtered = LogBuffer.snapshot().stream()
            .filter(l -> {
                if (!levelFilter.equals("ALL") && !l.level().equals(levelFilter)) return false;
                if (query.isEmpty()) return true;
                return l.logger().toLowerCase().contains(query)
                    || l.message().toLowerCase().contains(query);
            })
            .toList();
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        ctx.fill(0, 0, this.width, this.height, 0xC8000000);
        super.render(ctx, mouseX, mouseY, delta);

        ctx.drawCenteredTextWithShadow(textRenderer, this.title, this.width / 2, 8, 0xFFFFFF);
        ctx.drawHorizontalLine(0, this.width - 1, HEADER_H - 2, 0x44FFFFFF);

        rebuildFiltered();

        int viewportTop = HEADER_H + 22;
        int viewportBot = this.height - PADDING;
        int viewportH   = viewportBot - viewportTop;
        int maxVisible  = viewportH / LINE_H;

        if (autoScroll) {
            scrollOffset = Math.max(0, filtered.size() - maxVisible);
        }
        scrollOffset = Math.max(0, Math.min(scrollOffset, Math.max(0, filtered.size() - maxVisible)));

        if (filtered.isEmpty()) {
            ctx.drawCenteredTextWithShadow(textRenderer,
                Text.translatable("screen.devtools.log_viewer.empty"),
                this.width / 2, viewportTop + viewportH / 2, 0x888888);
            return;
        }

        ctx.enableScissor(0, viewportTop, this.width, viewportBot);
        int y = viewportTop;
        for (int i = scrollOffset; i < filtered.size() && y + LINE_H <= viewportBot; i++, y += LINE_H) {
            LogBuffer.LogLine line = filtered.get(i);
            int color = levelColor(line.level());
            String timestamp = TIME_FMT.format(new Date(line.timestampMs()));
            String prefix = timestamp + " [" + line.level().charAt(0) + "] " + line.logger() + ": ";
            String full   = prefix + line.message();

            int maxChars = (this.width - PADDING * 2) / 6;
            if (full.length() > maxChars) full = full.substring(0, maxChars - 1) + "…";
            ctx.drawTextWithShadow(textRenderer, full, PADDING, y, color);
        }
        ctx.disableScissor();
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        scrollOffset = Math.max(0, scrollOffset - (int) Math.signum(verticalAmount) * 3);
        return true;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == 256) { this.close(); return true; }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    private static int levelColor(String level) {
        return switch (level) {
            case "FATAL", "ERROR" -> LEVEL_COLORS[0];
            case "WARN"           -> LEVEL_COLORS[2];
            case "DEBUG", "TRACE" -> LEVEL_COLORS[4];
            default               -> LEVEL_COLORS[3]; // INFO
        };
    }
}
