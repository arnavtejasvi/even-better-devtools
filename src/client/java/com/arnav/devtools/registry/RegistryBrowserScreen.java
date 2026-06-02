package com.arnav.devtools.registry;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.registry.Registries;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class RegistryBrowserScreen extends Screen {
    private static final int LINE_H   = 11;
    private static final int HEADER_H = 58;
    private static final int PADDING  = 4;

    private static final String[] TAB_KEYS = {
        "screen.devtools.registry.tab.blocks",
        "screen.devtools.registry.tab.items",
        "screen.devtools.registry.tab.entities",
        "screen.devtools.registry.tab.sounds",
        "screen.devtools.registry.tab.particles",
    };

    @SuppressWarnings("unchecked")
    private final List<String>[] tabCache = new List[TAB_KEYS.length];
    private int activeTab    = 0;
    private int scrollOffset = 0;
    private String copiedId  = null;
    private long   copiedAt  = 0;

    private TextFieldWidget searchField;
    private List<String> filtered = List.of();

    public RegistryBrowserScreen() {
        super(Text.translatable("screen.devtools.registry.title"));
    }

    @Override
    protected void init() {
        int tabW = (this.width - PADDING * 2) / TAB_KEYS.length;
        for (int i = 0; i < TAB_KEYS.length; i++) {
            final int idx = i;
            ButtonWidget btn = ButtonWidget.builder(Text.translatable(TAB_KEYS[i]),
                    b -> { activeTab = idx; scrollOffset = 0; this.clearAndInit(); })
                .position(PADDING + idx * tabW, 22).size(tabW - 2, 16).build();
            btn.active = (i != activeTab);
            this.addDrawableChild(btn);
        }

        searchField = this.addDrawableChild(
            new TextFieldWidget(textRenderer, PADDING, 42, this.width - PADDING * 2, 14,
                Text.translatable("screen.devtools.registry.search")));
        searchField.setMaxLength(128);
        searchField.setSuggestion("Search...");
        searchField.setChangedListener(s -> { scrollOffset = 0; rebuildFiltered(); });

        rebuildFiltered();
    }

    private List<String> loadTab(int tab) {
        List<String> list = new ArrayList<>();
        Iterable<Identifier> ids = switch (tab) {
            case 0 -> Registries.BLOCK.getIds();
            case 1 -> Registries.ITEM.getIds();
            case 2 -> Registries.ENTITY_TYPE.getIds();
            case 3 -> Registries.SOUND_EVENT.getIds();
            case 4 -> Registries.PARTICLE_TYPE.getIds();
            default -> List.of();
        };
        for (Identifier id : ids) list.add(id.toString());
        Collections.sort(list);
        return list;
    }

    private List<String> tabEntries() {
        if (tabCache[activeTab] == null) tabCache[activeTab] = loadTab(activeTab);
        return tabCache[activeTab];
    }

    private void rebuildFiltered() {
        String q = searchField == null ? "" : searchField.getText().toLowerCase();
        if (q.isEmpty()) {
            filtered = tabEntries();
        } else {
            filtered = tabEntries().stream().filter(s -> s.contains(q)).toList();
        }
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        ctx.fill(0, 0, this.width, this.height, 0xC8000000);
        super.render(ctx, mouseX, mouseY, delta);

        ctx.drawCenteredTextWithShadow(textRenderer, this.title, this.width / 2, 8, 0xFFFFFF);
        ctx.drawHorizontalLine(0, this.width - 1, HEADER_H - 2, 0x44FFFFFF);

        int viewportTop = HEADER_H + 2;
        int viewportBot = this.height - PADDING;
        int viewportH   = viewportBot - viewportTop;
        int maxVisible  = viewportH / LINE_H;
        scrollOffset    = Math.max(0, Math.min(scrollOffset, Math.max(0, filtered.size() - maxVisible)));

        ctx.enableScissor(0, viewportTop, this.width, viewportBot);
        int y = viewportTop;
        for (int i = scrollOffset; i < filtered.size() && y + LINE_H <= viewportBot; i++, y += LINE_H) {
            String entry = filtered.get(i);
            boolean hovered = mouseX >= PADDING && mouseX <= this.width - PADDING
                           && mouseY >= y && mouseY < y + LINE_H;
            if (hovered) ctx.fill(0, y, this.width, y + LINE_H, 0x33FFFFFF);
            String[] parts = entry.split(":", 2);
            String ns = parts.length == 2 ? "§7" + parts[0] + "§r:§f" + parts[1] : entry;
            ctx.drawTextWithShadow(textRenderer, ns, PADDING, y, 0xFFFFFF);
        }
        ctx.disableScissor();

        if (filtered.isEmpty()) {
            ctx.drawCenteredTextWithShadow(textRenderer,
                Text.literal("No entries found."),
                this.width / 2, viewportTop + viewportH / 2, 0x888888);
        }

        if (copiedId != null && System.currentTimeMillis() - copiedAt < 1200) {
            String msg = "§a✔ Copied: §f" + copiedId;
            int w = textRenderer.getWidth(msg);
            ctx.fill(this.width / 2 - w / 2 - 3, this.height - 18,
                     this.width / 2 + w / 2 + 3, this.height - 4, 0xCC000000);
            ctx.drawCenteredTextWithShadow(textRenderer, msg, this.width / 2, this.height - 14, 0xFFFFFF);
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (super.mouseClicked(mouseX, mouseY, button)) return true;

        int viewportTop = HEADER_H + 2;
        int viewportBot = this.height - PADDING;

        if (mouseY >= viewportTop && mouseY < viewportBot) {
            int idx = scrollOffset + (int) ((mouseY - viewportTop) / LINE_H);
            if (idx >= 0 && idx < filtered.size()) {
                String id = filtered.get(idx);
                MinecraftClient.getInstance().keyboard.setClipboard(id);
                copiedId = id;
                copiedAt = System.currentTimeMillis();
                return true;
            }
        }
        return false;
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
