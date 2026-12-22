package dev.wyseman.navtablexaerowaypoints.client;

import dev.simulated_team.simulated.content.blocks.nav_table.NavTableBlockEntity;
import dev.wyseman.navtablexaerowaypoints.NavTableWaypointAccess;
import dev.wyseman.navtablexaerowaypoints.network.SetNavTableTargetPayload;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class NavTableWaypointScreen extends Screen {
    private static final int PANEL_W = 310;
    private static final int PANEL_H = 236;
    private static final int ROW_H = 18;

    private final BlockPos blockPos;
    private final NavTableBlockEntity navTable;
    private final List<XaeroWaypointReader.Entry> allWaypoints;
    private final List<XaeroWaypointReader.Entry> filteredWaypoints = new ArrayList<>();

    private EditBox searchBox;
    private EditBox xBox;
    private EditBox yBox;
    private EditBox zBox;
    private EditBox nameBox;

    private int panelLeft;
    private int panelTop;
    private int listLeft;
    private int listTop;
    private int listWidth;
    private int listHeight;

    private int scrollOffset = 0;
    private int selectedIndex = -1;
    private long lastClickMs = 0L;
    private int lastClickedIndex = -1;
    private String errorMessage = "";

    public NavTableWaypointScreen(BlockPos blockPos, NavTableBlockEntity navTable) {
        super(Component.literal("Navigation Table — Waypoints"));
        this.blockPos = blockPos;
        this.navTable = navTable;
        Vec3 origin = navTable.getProjectedSelfPos();
        this.allWaypoints = XaeroWaypointReader.loadCurrentDimensionWaypoints(origin);
    }

    @Override
    protected void init() {
        this.panelLeft = (this.width - PANEL_W) / 2;
        this.panelTop = (this.height - PANEL_H) / 2;
        this.listLeft = this.panelLeft + 10;
        this.listTop = this.panelTop + 56;
        this.listWidth = PANEL_W - 20;
        this.listHeight = 108;

        this.searchBox = new EditBox(this.font, this.panelLeft + 10, this.panelTop + 34, PANEL_W - 20, 16, Component.literal("Search"));
        this.searchBox.setHint(Component.literal("Search Xaero waypoints..."));
        this.searchBox.setResponder(s -> {
            this.scrollOffset = 0;
            this.selectedIndex = -1;
            rebuildFilter();
        });
        this.addRenderableWidget(this.searchBox);

        int coordY = this.panelTop + 178;
        int fieldW = 60;
        this.xBox = new EditBox(this.font, this.panelLeft + 22, coordY, fieldW, 16, Component.literal("X"));
        this.yBox = new EditBox(this.font, this.panelLeft + 98, coordY, 44, 16, Component.literal("Y"));
        this.zBox = new EditBox(this.font, this.panelLeft + 158, coordY, fieldW, 16, Component.literal("Z"));
        this.nameBox = new EditBox(this.font, this.panelLeft + 224, coordY, 76, 16, Component.literal("Label"));
        this.nameBox.setHint(Component.literal("Label"));
        this.nameBox.setMaxLength(64);

        if (this.navTable instanceof NavTableWaypointAccess access && access.navtablexaero$hasCustomTarget()) {
            Vec3 t = access.navtablexaero$getCustomTarget();
            if (t != null) {
                this.xBox.setValue(Long.toString(Math.round(t.x)));
                this.yBox.setValue(Long.toString(Math.round(t.y)));
                this.zBox.setValue(Long.toString(Math.round(t.z)));
            }
            this.nameBox.setValue(access.navtablexaero$getCustomName());
        } else {
            Vec3 self = this.navTable.getProjectedSelfPos();
            this.yBox.setValue(Long.toString(Math.round(self.y)));
        }

        this.addRenderableWidget(this.xBox);
        this.addRenderableWidget(this.yBox);
        this.addRenderableWidget(this.zBox);
        this.addRenderableWidget(this.nameBox);

        int btnY = this.panelTop + 204;
        this.addRenderableWidget(Button.builder(Component.literal("Set Target"), b -> submitCoordinates())
            .bounds(this.panelLeft + 10, btnY, 94, 20)
            .build());
        this.addRenderableWidget(Button.builder(Component.literal("Clear"), b -> clearTarget())
            .bounds(this.panelLeft + 112, btnY, 86, 20)
            .build());
        this.addRenderableWidget(Button.builder(Component.literal("Cancel"), b -> this.onClose())
            .bounds(this.panelLeft + 206, btnY, 94, 20)
            .build());

        rebuildFilter();
        this.setInitialFocus(this.searchBox);
    }

    private void rebuildFilter() {
        this.filteredWaypoints.clear();
        String query = this.searchBox == null ? "" : this.searchBox.getValue().trim().toLowerCase(Locale.ROOT);
        for (XaeroWaypointReader.Entry e : this.allWaypoints) {
            if (query.isEmpty()
                || e.name().toLowerCase(Locale.ROOT).contains(query)
                || e.setName().toLowerCase(Locale.ROOT).contains(query)) {
                this.filteredWaypoints.add(e);
            }
        }
        clampScroll();
    }

    private int visibleRows() {
        return Math.max(1, this.listHeight / ROW_H);
    }

    private void clampScroll() {
        int maxScroll = Math.max(0, this.filteredWaypoints.size() - visibleRows());
        this.scrollOffset = Mth.clamp(this.scrollOffset, 0, maxScroll);
    }

    private void applyWaypointToFields(XaeroWaypointReader.Entry e) {
        this.xBox.setValue(Integer.toString(e.x()));
        this.yBox.setValue(Integer.toString(e.y()));
        this.zBox.setValue(Integer.toString(e.z()));
        this.nameBox.setValue(e.name());
        this.errorMessage = "";
    }

    private void submitCoordinates() {
        if (this.minecraft == null || this.minecraft.getConnection() == null
            || !this.minecraft.getConnection().hasChannel(SetNavTableTargetPayload.TYPE)) {
            this.errorMessage = "Server needs navtablexaerowaypoints installed first";
            return;
        }
        try {
            double x = Double.parseDouble(this.xBox.getValue().trim());
            double y = this.yBox.getValue().trim().isEmpty() ? 64.0 : Double.parseDouble(this.yBox.getValue().trim());
            double z = Double.parseDouble(this.zBox.getValue().trim());
            String label = this.nameBox.getValue().trim();
            PacketDistributor.sendToServer(new SetNavTableTargetPayload(this.blockPos, true, x, y, z, label));
            this.onClose();
        } catch (NumberFormatException ex) {
            this.errorMessage = "Enter valid numeric X, Y, Z coordinates";
        }
    }

    private void clearTarget() {
        if (this.minecraft == null || this.minecraft.getConnection() == null
            || !this.minecraft.getConnection().hasChannel(SetNavTableTargetPayload.TYPE)) {
            this.errorMessage = "Server needs navtablexaerowaypoints installed first";
            return;
        }
        PacketDistributor.sendToServer(new SetNavTableTargetPayload(this.blockPos, false, 0.0, 0.0, 0.0, ""));
        this.onClose();
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0
            && mouseX >= this.listLeft && mouseX < this.listLeft + this.listWidth
            && mouseY >= this.listTop && mouseY < this.listTop + this.listHeight) {
            int row = (int) ((mouseY - this.listTop) / ROW_H);
            int idx = this.scrollOffset + row;
            if (idx >= 0 && idx < this.filteredWaypoints.size()) {
                this.selectedIndex = idx;
                XaeroWaypointReader.Entry entry = this.filteredWaypoints.get(idx);
                applyWaypointToFields(entry);
                long now = System.currentTimeMillis();
                if (idx == this.lastClickedIndex && (now - this.lastClickMs) < 350L) {
                    submitCoordinates();
                }
                this.lastClickedIndex = idx;
                this.lastClickMs = now;
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (mouseX >= this.listLeft && mouseX < this.listLeft + this.listWidth
            && mouseY >= this.listTop && mouseY < this.listTop + this.listHeight) {
            this.scrollOffset -= (int) Math.signum(scrollY);
            clampScroll();
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == 257 || keyCode == 335) { // Enter / KP Enter
            if (this.xBox.isFocused() || this.yBox.isFocused() || this.zBox.isFocused() || this.nameBox.isFocused()) {
                submitCoordinates();
                return true;
            }
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public void renderBackground(GuiGraphics gfx, int mouseX, int mouseY, float partialTick) {
        // In 1.21.1, Screen.render() calls renderBackground() before rendering widgets.
        // Drawing the panel and waypoint list here (after super.renderBackground() blurs
        // the world behind the screen) keeps the entire panel razor-sharp instead of
        // getting blurred over by super.render().
        super.renderBackground(gfx, mouseX, mouseY, partialTick);

        // Panel frame
        gfx.fill(this.panelLeft, this.panelTop, this.panelLeft + PANEL_W, this.panelTop + PANEL_H, 0xE6181A20);
        gfx.renderOutline(this.panelLeft, this.panelTop, PANEL_W, PANEL_H, 0xFF5A6372);

        // Title + active status
        gfx.drawString(this.font, "Navigation Table — Xaero Waypoints", this.panelLeft + 10, this.panelTop + 8, 0xFFE8EDF5);

        String status;
        int statusColor = 0xFFA0AABB;
        if (!this.navTable.getHeldItem().isEmpty()) {
            status = "Note: Held item on table overrides waypoint until removed";
            statusColor = 0xFFFFC857;
        } else if (this.navTable instanceof NavTableWaypointAccess access && access.navtablexaero$hasCustomTarget()) {
            Vec3 t = access.navtablexaero$getCustomTarget();
            String label = access.navtablexaero$getCustomName().isEmpty() ? "Custom" : access.navtablexaero$getCustomName();
            status = String.format("Active: %s (%d, %d, %d)", label, Math.round(t.x), Math.round(t.y), Math.round(t.z));
            statusColor = 0xFF7CE89B;
        } else {
            status = "Active: None (click a waypoint or enter X/Y/Z)";
        }
        gfx.drawString(this.font, status, this.panelLeft + 10, this.panelTop + 21, statusColor);

        // Waypoint list box
        gfx.fill(this.listLeft, this.listTop, this.listLeft + this.listWidth, this.listTop + this.listHeight, 0xCC0F1116);
        gfx.renderOutline(this.listLeft, this.listTop, this.listWidth, this.listHeight, 0xFF3A414D);

        int rows = visibleRows();
        if (this.filteredWaypoints.isEmpty()) {
            String emptyMsg = this.allWaypoints.isEmpty()
                ? "No Xaero waypoints found in this dimension"
                : "No waypoints match your search";
            gfx.drawCenteredString(this.font, emptyMsg, this.listLeft + this.listWidth / 2, this.listTop + this.listHeight / 2 - 4, 0xFF8892A0);
        } else {
            for (int r = 0; r < rows; r++) {
                int idx = this.scrollOffset + r;
                if (idx >= this.filteredWaypoints.size()) {
                    break;
                }
                XaeroWaypointReader.Entry entry = this.filteredWaypoints.get(idx);
                int rowY = this.listTop + r * ROW_H;
                boolean hovered = mouseX >= this.listLeft && mouseX < this.listLeft + this.listWidth
                    && mouseY >= rowY && mouseY < rowY + ROW_H;
                if (idx == this.selectedIndex) {
                    gfx.fill(this.listLeft + 1, rowY + 1, this.listLeft + this.listWidth - 1, rowY + ROW_H - 1, 0xFF2D4A6E);
                } else if (hovered) {
                    gfx.fill(this.listLeft + 1, rowY + 1, this.listLeft + this.listWidth - 1, rowY + ROW_H - 1, 0xFF222834);
                }

                // Color swatch
                gfx.fill(this.listLeft + 5, rowY + 5, this.listLeft + 13, rowY + 13, 0xFF000000 | entry.colorRgb());

                String distStr = formatDist(entry.horizontalDist());
                String coordsStr = String.format("%d, %d, %d  (%s)", entry.x(), entry.y(), entry.z(), distStr);
                int coordsW = this.font.width(coordsStr);
                int maxNameW = this.listWidth - 26 - coordsW;
                String displayName = this.font.plainSubstrByWidth(entry.name(), Math.max(30, maxNameW));

                int nameColor = entry.disabled() ? 0xFF888F9A : 0xFFE6ECF5;
                gfx.drawString(this.font, displayName, this.listLeft + 18, rowY + 5, nameColor);
                gfx.drawString(this.font, coordsStr, this.listLeft + this.listWidth - coordsW - 6, rowY + 5, 0xFF9BA6B8);
            }

            // Simple scrollbar thumb if scrollable
            int total = this.filteredWaypoints.size();
            if (total > rows) {
                int barH = Math.max(14, (int) ((float) rows / total * (this.listHeight - 4)));
                int maxScroll = total - rows;
                int barY = this.listTop + 2 + (int) ((float) this.scrollOffset / maxScroll * (this.listHeight - 4 - barH));
                gfx.fill(this.listLeft + this.listWidth - 3, barY, this.listLeft + this.listWidth - 1, barY + barH, 0xFF7C8A9E);
            }
        }

        // Coordinate labels
        int coordLabelY = this.panelTop + 182;
        gfx.drawString(this.font, "X:", this.panelLeft + 10, coordLabelY, 0xFFC5CEDB);
        gfx.drawString(this.font, "Y:", this.panelLeft + 86, coordLabelY, 0xFFC5CEDB);
        gfx.drawString(this.font, "Z:", this.panelLeft + 146, coordLabelY, 0xFFC5CEDB);

        if (!this.errorMessage.isEmpty()) {
            gfx.drawString(this.font, this.errorMessage, this.panelLeft + 10, this.panelTop + 167, 0xFFFF6B6B);
        } else {
            gfx.drawString(this.font, "Double-click a waypoint to set immediately", this.panelLeft + 10, this.panelTop + 167, 0xFF7D8898);
        }
    }

    @Override
    public void render(GuiGraphics gfx, int mouseX, int mouseY, float partialTick) {
        super.render(gfx, mouseX, mouseY, partialTick);
    }

    private static String formatDist(double meters) {
        if (meters >= 1000.0) {
            return String.format(Locale.ROOT, "%.1fkm", meters / 1000.0);
        }
        return String.format(Locale.ROOT, "%dm", Math.round(meters));
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
