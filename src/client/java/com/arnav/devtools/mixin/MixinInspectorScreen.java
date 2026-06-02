package com.arnav.devtools.mixin;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixins;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Set;

public final class MixinInspectorScreen extends Screen {
    private static final int LINE_H   = 11;
    private static final int HEADER_H = 36;
    private static final int PADDING  = 4;

    private record Entry(String text, boolean isHeader, int color) {}

    private final List<Entry> allEntries = new ArrayList<>();
    private List<Entry> filtered = List.of();
    private int scrollOffset = 0;

    private TextFieldWidget searchField;

    public MixinInspectorScreen() {
        super(Text.translatable("screen.devtools.mixin.title"));
        buildEntries();
    }

    private void buildEntries() {
        allEntries.clear();
        try {
            Collection<?> configs = Mixins.getConfigs();
            List<?> sorted = configs.stream()
                .sorted((a, b) -> configName(a).compareToIgnoreCase(configName(b)))
                .toList();

            for (Object cfg : sorted) {
                String name = configName(cfg);
                String pkg  = configPkg(cfg);
                allEntries.add(new Entry("§e" + name + "§7  (pkg: " + pkg + ")", true, 0xFFFF55));

                Set<String> classes = configClasses(cfg);
                if (classes == null || classes.isEmpty()) {
                    allEntries.add(new Entry("  §8(no classes listed)", false, 0x555555));
                } else {
                    classes.stream().sorted().forEach(cls -> {
                        String simple = cls.contains(".") ? cls.substring(cls.lastIndexOf('.') + 1) : cls;
                        allEntries.add(new Entry("  §7" + simple + "  §8" + cls, false, 0xAAAAAA));
                    });
                }
            }
        } catch (Exception e) {
            allEntries.add(new Entry("§cFailed to enumerate mixins: " + e.getMessage(), false, 0xFF5555));
        }

        if (allEntries.isEmpty()) {
            allEntries.add(new Entry("No mixins loaded.", false, 0x888888));
        }
    }

    private static String configName(Object cfg) {
        return invoke(cfg, "getName", "(unknown)");
    }

    private static String configPkg(Object cfg) {
        return invoke(cfg, "getMixinPackage", "");
    }

    @SuppressWarnings("unchecked")
    private static Set<String> configClasses(Object cfg) {
        try {
            Method m = cfg.getClass().getMethod("getClasses");
            return (Set<String>) m.invoke(cfg);
        } catch (Exception e) {
            return null;
        }
    }

    private static String invoke(Object obj, String method, String fallback) {
        try {
            return (String) obj.getClass().getMethod(method).invoke(obj);
        } catch (Exception e) {
            return fallback;
        }
    }

    @Override
    protected void init() {
        searchField = this.addDrawableChild(
            new TextFieldWidget(textRenderer, PADDING, HEADER_H - 14, this.width - PADDING * 2, 12,
                Text.translatable("screen.devtools.mixin.search")));
        searchField.setMaxLength(128);
        searchField.setSuggestion("Search class or config...");
        searchField.setChangedListener(s -> { scrollOffset = 0; rebuildFiltered(); });

        rebuildFiltered();
    }

    private void rebuildFiltered() {
        String q = searchField == null ? "" : searchField.getText().toLowerCase();
        if (q.isEmpty()) { filtered = allEntries; return; }

        List<Entry> result = new ArrayList<>();
        Entry lastHeader = null;
        for (Entry e : allEntries) {
            if (e.isHeader()) {
                lastHeader = e;
            } else if (e.text().toLowerCase().contains(q)) {
                if (lastHeader != null) { result.add(lastHeader); lastHeader = null; }
                result.add(e);
            }
        }
        filtered = result;
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        ctx.fill(0, 0, this.width, this.height, 0xC8000000);
        super.render(ctx, mouseX, mouseY, delta);

        ctx.drawCenteredTextWithShadow(textRenderer, this.title, this.width / 2, 8, 0xFFFFFF);
        ctx.drawHorizontalLine(0, this.width - 1, HEADER_H, 0x44FFFFFF);

        int viewportTop = HEADER_H + 2;
        int viewportBot = this.height - PADDING;
        int maxVisible  = (viewportBot - viewportTop) / LINE_H;
        scrollOffset    = Math.max(0, Math.min(scrollOffset, Math.max(0, filtered.size() - maxVisible)));

        ctx.enableScissor(0, viewportTop, this.width, viewportBot);
        int y = viewportTop;
        for (int i = scrollOffset; i < filtered.size() && y + LINE_H <= viewportBot; i++, y += LINE_H) {
            Entry entry = filtered.get(i);
            if (entry.isHeader()) ctx.fill(0, y, this.width, y + LINE_H, 0x22FFFFFF);
            ctx.drawTextWithShadow(textRenderer, entry.text(), PADDING, y + 1, entry.color());
        }
        ctx.disableScissor();

        long configCount = allEntries.stream().filter(Entry::isHeader).count();
        long classCount  = allEntries.stream().filter(e -> !e.isHeader()).count();
        String summary = configCount + " configs · " + classCount + " mixins";
        ctx.drawTextWithShadow(textRenderer, summary,
            this.width - textRenderer.getWidth(summary) - PADDING,
            this.height - 12, 0x555555);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double h, double v) {
        scrollOffset = Math.max(0, scrollOffset - (int) Math.signum(v) * 3);
        return true;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == 256) { this.close(); return true; }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }
}
