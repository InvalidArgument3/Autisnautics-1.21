package com.invalidargument3.chattabs;

import com.invalidargument3.chattabs.ChatFilter.Line;
import com.invalidargument3.chattabs.ChatFilter.Tab;
import com.mojang.blaze3d.vertex.Tesselator;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.le0nia.chatreworked.client.chat.ChatEntry;
import net.le0nia.chatreworked.client.chat.ClientUnifiedChatStore;
import net.le0nia.chatreworked.client.chat.PlayerChatEntry;
import net.le0nia.chatreworked.client.chat.SystemChatEntry;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.neoforged.neoforge.client.gui.widget.ScrollPanel;

final class ChatTabsScreen extends Screen {
    private final ChatFilter filter;
    private final Map<Tab, Button> tabs = new EnumMap<>(Tab.class);
    private List<Line> history = List.of();
    private Tab selected = Tab.ALL;
    private HistoryPanel panel;

    ChatTabsScreen(List<? extends String> keywords) {
        super(Component.translatable("screen.autischattabs.title"));
        filter = new ChatFilter(keywords);
    }

    @Override
    protected void init() {
        int panelWidth = Math.min(width - 16, 640);
        int left = (width - panelWidth) / 2;
        int tabWidth = (panelWidth - 12) / Tab.values().length;
        tabs.clear();
        for (Tab tab : Tab.values()) {
            Component label = Component.translatable("screen.autischattabs." + tab.name().toLowerCase(Locale.ROOT));
            Button button = addRenderableWidget(Button.builder(label, pressed -> select(tab))
                    .bounds(left + tab.ordinal() * (tabWidth + 4), 26, tabWidth, 20).build());
            tabs.put(tab, button);
        }
        panel = addRenderableWidget(new HistoryPanel(panelWidth, left));
        addRenderableWidget(Button.builder(Component.translatable("gui.done"), button -> onClose())
                .bounds(width / 2 - 45, height - 25, 90, 20).build());
        refreshHistory();
        select(selected);
    }

    private void select(Tab tab) {
        selected = tab;
        tabs.forEach((key, button) -> button.active = key != selected);
        panel.show(history, true);
    }

    @Override
    public void tick() {
        if (minecraft.level == null) {
            onClose();
        } else {
            refreshHistory();
        }
    }

    private void refreshHistory() {
        List<Line> latest = ClientUnifiedChatStore.orderedEntries().reversed().stream()
                .map(ChatTabsScreen::displayLine).toList();
        if (!latest.equals(history)) {
            history = latest;
            panel.show(history, false);
        }
    }

    private static Line displayLine(ChatEntry entry) {
        return switch (entry) {
            case PlayerChatEntry player -> {
                var message = player.message();
                String body = ChatFilter.hideSpoilers(message.content());
                if (message.images() > 0) {
                    body += " [image]";
                }
                yield new Line(true, message.ownerDisplayName() + ": " + body);
            }
            case SystemChatEntry system -> new Line(false, system.component().getString());
            default -> new Line(false, "");
        };
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics, mouseX, mouseY, partialTick);
        super.render(graphics, mouseX, mouseY, partialTick);
        graphics.drawCenteredString(font, title, width / 2, 11, 0xFFFFFF);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private final class HistoryPanel extends ScrollPanel {
        private List<FormattedCharSequence> rows = List.of();

        private HistoryPanel(int panelWidth, int left) {
            super(ChatTabsScreen.this.minecraft, panelWidth, ChatTabsScreen.this.height - 80, 50, left);
        }

        void show(List<Line> history, boolean resetScroll) {
            rows = history.stream().filter(line -> filter.shows(selected, line))
                    .flatMap(line -> font.split(Component.literal(line.text()), width - 16).stream())
                    .toList();
            scrollDistance = resetScroll ? 0 : Math.min(scrollDistance, Math.max(0, getContentHeight() - height + border));
        }

        @Override
        protected int getContentHeight() {
            return rows.size() * (font.lineHeight + 2);
        }

        @Override
        public NarrationPriority narrationPriority() {
            return NarrationPriority.NONE;
        }

        @Override
        public void updateNarration(NarrationElementOutput narration) {}

        @Override
        protected void drawPanel(GuiGraphics graphics, int entryRight, int y, Tesselator tess, int mouseX, int mouseY) {
            if (rows.isEmpty()) {
                graphics.drawString(font, Component.translatable("screen.autischattabs.empty"), left + border, y, 0xAAAAAA);
            }
            for (FormattedCharSequence row : rows) {
                if (y + font.lineHeight >= top && y < bottom) {
                    graphics.drawString(font, row, left + border, y, 0xFFFFFF);
                }
                y += font.lineHeight + 2;
            }
        }
    }
}
