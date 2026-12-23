package net.autisnautics.shipclaims.client;

import java.util.List;
import net.autisnautics.shipclaims.ShipClaims;
import net.autisnautics.shipclaims.ShipRecord;
import net.autisnautics.shipclaims.network.ConsoleActionPayload;
import net.autisnautics.shipclaims.network.ConsoleStatePayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

public final class ConsoleScreen extends Screen {
    private static final int PANEL_W = 324;
    private static final int PANEL_H = 226;

    // Brass & nautical slate palette
    private static final int COL_FRAME_OUTER = 0xFF6B5022;
    private static final int COL_FRAME_BRASS = 0xFFC59B49;
    private static final int COL_FRAME_INNER = 0xFF2E3646;
    private static final int COL_BG_HEADER = 0xFF141820;
    private static final int COL_BG_STRIP = 0xFF1A202B;
    private static final int COL_BG_BODY = 0xFF1F2633;
    private static final int COL_BG_CARD = 0xFF171C26;
    private static final int COL_DIVIDER = 0xFF323C4E;

    private static final int COL_TEXT_TITLE = 0xFFEAC878;
    private static final int COL_TEXT_PRIMARY = 0xFFF0ECE2;
    private static final int COL_TEXT_MUTED = 0xFF9AA6B8;
    private static final int COL_TEXT_DIM = 0xFF6D788A;
    private static final int COL_GREEN = 0xFF4BE082;
    private static final int COL_AMBER = 0xFFF0B454;
    private static final int COL_RED = 0xFFF26D6D;

    private static final int TAB_OVERVIEW = 0;
    private static final int TAB_ACCESS = 1;
    private static final int TAB_LOADING = 2;
    private static final int TAB_OPAC_PARTIES = 3;

    private ConsoleStatePayload state;
    private int activeTab = TAB_OVERVIEW;
    private int trustScroll = 0;
    private int partyScroll = 0;

    private int left;
    private int top;

    private EditBox nameBox;
    private EditBox trustBox;
    private ConsoleButton saveNameBtn;
    private String draftName;
    private String draftTrust = "";

    private final ItemStack consoleIcon = new ItemStack(ShipClaims.BLOCK.get());

    public ConsoleScreen(ConsoleStatePayload initialState) {
        super(Component.translatable("screen.shipclaims.console"));
        this.state = initialState;
        this.draftName = initialState.shipName();
    }

    public boolean isSameConsole(BlockPos pos) {
        return state != null && state.consolePos().equals(pos);
    }

    public void applyState(ConsoleStatePayload next) {
        boolean nameWasSynced = draftName.equals(state.shipName());
        this.state = next;
        if (nameWasSynced) {
            this.draftName = next.shipName();
        }
        if (activeTab == TAB_OPAC_PARTIES && !next.canManageOpacAllies()) {
            activeTab = TAB_OVERVIEW;
        }
        clampScrolls();
        rebuildWidgets();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    protected void init() {
        left = (this.width - PANEL_W) / 2;
        top = (this.height - PANEL_H) / 2;
        clampScrolls();

        // Header close button
        addRenderableWidget(new ConsoleButton(
                left + PANEL_W - 22, top + 6, 16, 16,
                Component.literal("×"), ButtonStyle.DANGER_SUBTLE, true,
                () -> onClose()));

        // Ship name edit box + Save + Refresh
        nameBox = new EditBox(this.font, left + 42, top + 34, 188, 16, Component.literal("Ship Name"));
        nameBox.setMaxLength(ShipRecord.MAX_NAME_LENGTH);
        nameBox.setHint(Component.literal("Unnamed Ship"));
        nameBox.setValue(draftName);
        nameBox.setResponder(val -> {
            draftName = val;
            updateSaveButtonStyle();
        });
        addRenderableWidget(nameBox);

        saveNameBtn = new ConsoleButton(
                left + 235, top + 34, 46, 16,
                Component.literal("Save"), ButtonStyle.SECONDARY, true,
                this::submitShipName);
        saveNameBtn.setTooltip(Tooltip.create(Component.literal("Save custom ship name")));
        updateSaveButtonStyle();
        addRenderableWidget(saveNameBtn);

        ConsoleButton refreshBtn = new ConsoleButton(
                left + 285, top + 34, 29, 16,
                Component.literal("Sync"), ButtonStyle.SECONDARY, true,
                () -> sendAction(ConsoleActionPayload.simple(state.consolePos(), ConsoleActionPayload.ACTION_REFRESH)));
        refreshBtn.setTooltip(Tooltip.create(Component.literal("Refresh live console telemetry from server")));
        addRenderableWidget(refreshBtn);

        // Tab buttons
        buildTabBar();

        // Active tab widgets
        trustBox = null;
        switch (activeTab) {
            case TAB_OVERVIEW -> buildOverviewTab();
            case TAB_ACCESS -> buildAccessTab();
            case TAB_LOADING -> buildLoadingTab();
            case TAB_OPAC_PARTIES -> buildOpacPartiesTab();
        }
    }

    private void buildTabBar() {
        int tabY = top + 73;
        int tabH = 20;
        boolean showOpac = state.canManageOpacAllies();
        int x = left + 8;

        int overviewW = showOpac ? 68 : 88;
        int accessW = showOpac ? 96 : 114;
        int loadingW = showOpac ? 78 : 102;
        int opacW = 62;

        addTabButton(x, tabY, overviewW, tabH, "Overview", TAB_OVERVIEW);
        x += overviewW + 2;
        String accessTitle = state.trustedPlayers().isEmpty()
                ? "Access & Trust"
                : "Access (" + state.trustedPlayers().size() + ")";
        addTabButton(x, tabY, accessW, tabH, accessTitle, TAB_ACCESS);
        x += accessW + 2;
        addTabButton(x, tabY, loadingW, tabH, "Chunk Loading", TAB_LOADING);
        if (showOpac) {
            x += loadingW + 2;
            addTabButton(x, tabY, opacW, tabH, "OPAC", TAB_OPAC_PARTIES);
        }
    }

    private void addTabButton(int x, int y, int w, int h, String label, int tabId) {
        boolean selected = activeTab == tabId;
        addRenderableWidget(new ConsoleButton(
                x, y, w, h,
                Component.literal(label),
                selected ? ButtonStyle.TAB_ACTIVE : ButtonStyle.TAB_INACTIVE,
                true,
                () -> {
                    if (activeTab != tabId) {
                        activeTab = tabId;
                        rebuildWidgets();
                    }
                }));
    }

    private void buildOverviewTab() {
        int btnY = top + 173;
        boolean canClaim = state.claimed()
                || state.maxClaimedShips() <= 0
                || (state.isOp() && state.opsBypassLimit())
                || state.playerClaimedShips() < state.maxClaimedShips();

        String claimLabel;
        ButtonStyle claimStyle;
        if (state.claimed()) {
            claimLabel = "Unclaim Ship";
            claimStyle = ButtonStyle.DANGER;
        } else if (canClaim) {
            claimLabel = "Claim Ship";
            claimStyle = ButtonStyle.PRIMARY_GREEN;
        } else {
            claimLabel = "Ship Limit Reached (" + state.playerClaimedShips() + "/" + state.maxClaimedShips() + ")";
            claimStyle = ButtonStyle.DISABLED;
        }

        ConsoleButton claimBtn = new ConsoleButton(
                left + 10, btnY, 188, 22,
                Component.literal(claimLabel), claimStyle, canClaim,
                () -> sendAction(ConsoleActionPayload.simple(state.consolePos(), ConsoleActionPayload.ACTION_TOGGLE_CLAIM)));
        if (!canClaim) {
            claimBtn.setTooltip(Tooltip.create(Component.literal(
                    "You have claimed " + state.playerClaimedShips() + " of " + state.maxClaimedShips()
                            + " ships. Unclaim another ship or use /shipclaims list.")));
        } else if (!state.claimed()) {
            claimBtn.setTooltip(Tooltip.create(Component.literal(
                    "Protect all " + state.expectedChunks() + " Sable plot chunks on this ship without using OPAC land claims.")));
        } else {
            claimBtn.setTooltip(Tooltip.create(Component.literal(
                    "Release protection on this ship and free 1 ship claim slot.")));
        }
        addRenderableWidget(claimBtn);

        ConsoleButton verifyBtn = new ConsoleButton(
                left + 204, btnY, 110, 22,
                Component.literal("Verify Coverage"), ButtonStyle.SECONDARY, true,
                () -> sendAction(ConsoleActionPayload.simple(state.consolePos(), ConsoleActionPayload.ACTION_CHECK_COVERAGE)));
        verifyBtn.setTooltip(Tooltip.create(Component.literal(
                "Re-scan this ship's Sable plot chunks and synchronize protection.")));
        addRenderableWidget(verifyBtn);
    }

    private void buildAccessTab() {
        // Segmented 3-way access mode selector
        int modeY = top + 99;
        addModeButton(left + 48, modeY, 76, ShipRecord.MODE_PRIVATE, "Private",
                "Only the owner, operators, and trusted players can interact.");
        addModeButton(left + 128, modeY, 106, ShipRecord.MODE_ALLIES, "Team & Allies",
                "Owner, FTB Team / OPAC Party members, allies, and trusted players.");
        addModeButton(left + 238, modeY, 76, ShipRecord.MODE_PUBLIC, "Public",
                "Anyone can build and interact with blocks on this ship.");

        // Add trusted player input
        int addY = top + 135;
        trustBox = new EditBox(this.font, left + 10, addY, 182, 16, Component.literal("Add Trusted Player"));
        trustBox.setMaxLength(32);
        trustBox.setHint(Component.literal("Player username to trust..."));
        trustBox.setValue(draftTrust);
        trustBox.setResponder(val -> draftTrust = val);
        addRenderableWidget(trustBox);

        boolean canAddMore = state.trustedPlayers().size() < ShipRecord.MAX_TRUSTED_PLAYERS;
        ConsoleButton addBtn = new ConsoleButton(
                left + 196, addY, 56, 16,
                Component.literal("+ Trust"), canAddMore ? ButtonStyle.BRASS : ButtonStyle.DISABLED, canAddMore,
                this::submitAddTrusted);
        addBtn.setTooltip(Tooltip.create(Component.literal("Grant this player access on this ship (even in Private mode)")));
        addRenderableWidget(addBtn);

        // Quick-add first online player chip if available
        if (canAddMore && !state.onlineSuggestions().isEmpty()) {
            String firstOnline = state.onlineSuggestions().get(0);
            String chipLabel = "+" + truncate(firstOnline, 8);
            ConsoleButton quickBtn = new ConsoleButton(
                    left + 256, addY, 58, 16,
                    Component.literal(chipLabel), ButtonStyle.SECONDARY, true,
                    () -> sendAction(ConsoleActionPayload.withText(
                            state.consolePos(), ConsoleActionPayload.ACTION_ADD_TRUSTED, firstOnline)));
            quickBtn.setTooltip(Tooltip.create(Component.literal("Quick-trust online player " + firstOnline)));
            addRenderableWidget(quickBtn);
        }

        // Scrollable trusted player rows (2 rows visible in y = 157..199)
        List<ConsoleStatePayload.TrustedEntry> trusted = state.trustedPlayers();
        int visibleRows = 2;
        if (!trusted.isEmpty()) {
            boolean needsScroll = trusted.size() > visibleRows;
            int rowW = needsScroll ? 284 : 304;
            for (int i = 0; i < visibleRows && (trustScroll + i) < trusted.size(); i++) {
                ConsoleStatePayload.TrustedEntry entry = trusted.get(trustScroll + i);
                int rowY = top + 157 + i * 21;
                ConsoleButton removeBtn = new ConsoleButton(
                        left + 10 + rowW - 56, rowY + 2, 52, 15,
                        Component.literal("Remove"), ButtonStyle.DANGER_SUBTLE, true,
                        () -> sendAction(ConsoleActionPayload.withUuid(
                                state.consolePos(), ConsoleActionPayload.ACTION_REMOVE_TRUSTED, entry.id())));
                addRenderableWidget(removeBtn);
            }
            if (needsScroll) {
                addRenderableWidget(new ConsoleButton(
                        left + 298, top + 157, 16, 18,
                        Component.literal("▲"), trustScroll > 0 ? ButtonStyle.SECONDARY : ButtonStyle.DISABLED,
                        trustScroll > 0,
                        () -> {
                            trustScroll = Math.max(0, trustScroll - 1);
                            rebuildWidgets();
                        }));
                addRenderableWidget(new ConsoleButton(
                        left + 298, top + 178, 16, 18,
                        Component.literal("▼"),
                        trustScroll + visibleRows < trusted.size() ? ButtonStyle.SECONDARY : ButtonStyle.DISABLED,
                        trustScroll + visibleRows < trusted.size(),
                        () -> {
                            trustScroll = Math.min(trusted.size() - visibleRows, trustScroll + 1);
                            rebuildWidgets();
                        }));
            }
        } else if (!state.onlineSuggestions().isEmpty() && canAddMore) {
            // Render up to 3 quick-add chips for online players right inside the empty list area
            int chipX = left + 16;
            int chipY = top + 178;
            int count = Math.min(3, state.onlineSuggestions().size());
            for (int i = 0; i < count; i++) {
                String playerName = state.onlineSuggestions().get(i);
                int chipW = Math.min(92, this.font.width("+ " + playerName) + 12);
                if (chipX + chipW > left + PANEL_W - 14) break;
                ConsoleButton chip = new ConsoleButton(
                        chipX, chipY, chipW, 16,
                        Component.literal("+ " + truncate(playerName, 12)), ButtonStyle.SECONDARY, true,
                        () -> sendAction(ConsoleActionPayload.withText(
                                state.consolePos(), ConsoleActionPayload.ACTION_ADD_TRUSTED, playerName)));
                chip.setTooltip(Tooltip.create(Component.literal("Trust online player " + playerName)));
                addRenderableWidget(chip);
                chipX += chipW + 6;
            }
        }
    }

    private void addModeButton(int x, int y, int w, int mode, String label, String tooltip) {
        boolean active = state.accessMode() == mode;
        ConsoleButton btn = new ConsoleButton(
                x, y, w, 18,
                Component.literal(label),
                active ? ButtonStyle.BRASS : ButtonStyle.SECONDARY,
                true,
                () -> {
                    if (state.accessMode() != mode) {
                        sendAction(ConsoleActionPayload.withInt(
                                state.consolePos(), ConsoleActionPayload.ACTION_SET_MODE, mode));
                    }
                });
        btn.setTooltip(Tooltip.create(Component.literal(tooltip)));
        addRenderableWidget(btn);
    }

    private void buildLoadingTab() {
        // Card 1: OPAC Plot Loading
        boolean plotAllowed = state.serverAllowsPlotLoading() && state.claimed();
        boolean plotQuotaOk = state.plotLoadingEnabled()
                || state.maxForceloadedShips() <= 0
                || (state.isOp() && state.opsBypassLimit())
                || state.playerForceloadedShips() < state.maxForceloadedShips();
        boolean plotCanToggle = plotAllowed && plotQuotaOk;

        String plotBtnText = !state.serverAllowsPlotLoading()
                ? "Disabled"
                : (state.plotLoadingEnabled() ? "ON" : "OFF");
        ButtonStyle plotStyle = !plotCanToggle
                ? ButtonStyle.DISABLED
                : (state.plotLoadingEnabled() ? ButtonStyle.PRIMARY_GREEN : ButtonStyle.SECONDARY);

        ConsoleButton plotBtn = new ConsoleButton(
                left + 244, top + 111, 62, 20,
                Component.literal(plotBtnText), plotStyle, plotCanToggle,
                () -> sendAction(ConsoleActionPayload.simple(state.consolePos(), ConsoleActionPayload.ACTION_TOGGLE_PLOT_LOAD)));
        if (!state.serverAllowsPlotLoading()) {
            plotBtn.setTooltip(Tooltip.create(Component.literal("Disabled by server config (allow_plot_chunk_force_load = false)")));
        } else if (!state.claimed()) {
            plotBtn.setTooltip(Tooltip.create(Component.literal("Claim this ship first on the Overview tab.")));
        } else if (!plotQuotaOk) {
            plotBtn.setTooltip(Tooltip.create(Component.literal(
                    "Force-loaded ship limit reached (" + state.playerForceloadedShips() + "/" + state.maxForceloadedShips() + ").")));
        }
        addRenderableWidget(plotBtn);

        // Card 2: Sable Physics Ticket
        boolean physCanToggle = state.serverAllowsPhysicsTicket() && state.claimed() && state.plotLoadingEnabled();
        String physBtnText = !state.serverAllowsPhysicsTicket()
                ? "Disabled"
                : (state.physicsTicketEnabled() ? "ON" : "OFF");
        ButtonStyle physStyle = !physCanToggle
                ? ButtonStyle.DISABLED
                : (state.physicsTicketEnabled() ? ButtonStyle.PRIMARY_GREEN : ButtonStyle.SECONDARY);

        ConsoleButton physBtn = new ConsoleButton(
                left + 244, top + 161, 62, 20,
                Component.literal(physBtnText), physStyle, physCanToggle,
                () -> sendAction(ConsoleActionPayload.simple(state.consolePos(), ConsoleActionPayload.ACTION_TOGGLE_PHYSICS)));
        if (!state.serverAllowsPhysicsTicket()) {
            physBtn.setTooltip(Tooltip.create(Component.literal("Disabled by server config (allow_physics_force_load = false)")));
        } else if (!state.claimed() || !state.plotLoadingEnabled()) {
            physBtn.setTooltip(Tooltip.create(Component.literal("Claim this ship and enable Plot Loading first.")));
        }
        addRenderableWidget(physBtn);
    }

    private void buildOpacPartiesTab() {
        List<ConsoleStatePayload.OpacPartyEntry> parties = state.opacParties();
        int visibleRows = 4;
        boolean needsScroll = parties.size() > visibleRows;
        int rowW = needsScroll ? 284 : 304;
        for (int i = 0; i < visibleRows && (partyScroll + i) < parties.size(); i++) {
            ConsoleStatePayload.OpacPartyEntry entry = parties.get(partyScroll + i);
            int rowY = top + 113 + i * 21;
            ConsoleButton toggleBtn = new ConsoleButton(
                    left + 10 + rowW - 68, rowY + 2, 64, 15,
                    Component.literal(entry.allied() ? "Allied" : "Add Ally"),
                    entry.allied() ? ButtonStyle.PRIMARY_GREEN : ButtonStyle.SECONDARY,
                    true,
                    () -> sendAction(ConsoleActionPayload.withUuid(
                            state.consolePos(), ConsoleActionPayload.ACTION_TOGGLE_OPAC_ALLY, entry.partyId())));
            addRenderableWidget(toggleBtn);
        }
        if (needsScroll) {
            addRenderableWidget(new ConsoleButton(
                    left + 298, top + 113, 16, 38,
                    Component.literal("▲"), partyScroll > 0 ? ButtonStyle.SECONDARY : ButtonStyle.DISABLED,
                    partyScroll > 0,
                    () -> {
                        partyScroll = Math.max(0, partyScroll - 1);
                        rebuildWidgets();
                    }));
            addRenderableWidget(new ConsoleButton(
                    left + 298, top + 157, 16, 38,
                    Component.literal("▼"),
                    partyScroll + visibleRows < parties.size() ? ButtonStyle.SECONDARY : ButtonStyle.DISABLED,
                    partyScroll + visibleRows < parties.size(),
                    () -> {
                        partyScroll = Math.min(parties.size() - visibleRows, partyScroll + 1);
                        rebuildWidgets();
                    }));
        }
    }

    private void updateSaveButtonStyle() {
        if (saveNameBtn != null) {
            boolean dirty = !ShipRecord.sanitizeName(draftName).equals(state.shipName());
            saveNameBtn.setStyle(dirty ? ButtonStyle.BRASS : ButtonStyle.SECONDARY);
        }
    }

    private void submitShipName() {
        String clean = ShipRecord.sanitizeName(draftName);
        draftName = clean;
        if (nameBox != null) nameBox.setValue(clean);
        sendAction(ConsoleActionPayload.withText(state.consolePos(), ConsoleActionPayload.ACTION_SET_NAME, clean));
    }

    private void submitAddTrusted() {
        String target = draftTrust == null ? "" : draftTrust.trim();
        if (target.isEmpty()) return;
        draftTrust = "";
        if (trustBox != null) trustBox.setValue("");
        sendAction(ConsoleActionPayload.withText(state.consolePos(), ConsoleActionPayload.ACTION_ADD_TRUSTED, target));
    }

    private void sendAction(ConsoleActionPayload payload) {
        PacketDistributor.sendToServer(payload);
    }

    private void clampScrolls() {
        int maxTrust = Math.max(0, state.trustedPlayers().size() - 2);
        trustScroll = Math.max(0, Math.min(trustScroll, maxTrust));
        int maxParty = Math.max(0, state.opacParties().size() - 4);
        partyScroll = Math.max(0, Math.min(partyScroll, maxParty));
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == GLFW.GLFW_KEY_ENTER || keyCode == GLFW.GLFW_KEY_KP_ENTER) {
            if (nameBox != null && nameBox.isFocused()) {
                submitShipName();
                return true;
            }
            if (trustBox != null && trustBox.isFocused()) {
                submitAddTrusted();
                return true;
            }
        }
        if (keyCode != GLFW.GLFW_KEY_ESCAPE) {
            if (nameBox != null && nameBox.isFocused()) {
                return nameBox.keyPressed(keyCode, scanCode, modifiers);
            }
            if (trustBox != null && trustBox.isFocused()) {
                return trustBox.keyPressed(keyCode, scanCode, modifiers);
            }
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (activeTab == TAB_ACCESS && state.trustedPlayers().size() > 2) {
            int next = trustScroll + (scrollY > 0 ? -1 : 1);
            next = Math.max(0, Math.min(next, state.trustedPlayers().size() - 2));
            if (next != trustScroll) {
                trustScroll = next;
                rebuildWidgets();
                return true;
            }
        } else if (activeTab == TAB_OPAC_PARTIES && state.opacParties().size() > 4) {
            int next = partyScroll + (scrollY > 0 ? -1 : 1);
            next = Math.max(0, Math.min(next, state.opacParties().size() - 4));
            if (next != partyScroll) {
                partyScroll = next;
                rebuildWidgets();
                return true;
            }
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(g, mouseX, mouseY, partialTick);
        renderPanelFrame(g);
        renderHeaderAndTelemetry(g);
        renderTabContent(g);
        renderFooter(g);
    }

    private void renderPanelFrame(GuiGraphics g) {
        // Drop shadow
        g.fill(left + 4, top + 4, left + PANEL_W + 4, top + PANEL_H + 4, 0x66000000);
        // Outer dark brass border
        g.fill(left - 2, top - 2, left + PANEL_W + 2, top + PANEL_H + 2, COL_FRAME_OUTER);
        // Brass trim bevel
        g.fill(left - 1, top - 1, left + PANEL_W + 1, top + PANEL_H + 1, COL_FRAME_BRASS);
        // Main body canvas
        g.fill(left, top, left + PANEL_W, top + PANEL_H, COL_BG_BODY);
        // Corner brass rivets
        drawRivet(g, left + 3, top + 3);
        drawRivet(g, left + PANEL_W - 5, top + 3);
        drawRivet(g, left + 3, top + PANEL_H - 5);
        drawRivet(g, left + PANEL_W - 5, top + PANEL_H - 5);

        // Header strip
        g.fill(left, top, left + PANEL_W, top + 28, COL_BG_HEADER);
        g.fill(left, top + 27, left + PANEL_W, top + 28, COL_FRAME_OUTER);

        // Identity & telemetry strip
        g.fill(left, top + 28, left + PANEL_W, top + 71, COL_BG_STRIP);
        g.fill(left, top + 71, left + PANEL_W, top + 72, COL_DIVIDER);

        // Tab strip background
        g.fill(left, top + 72, left + PANEL_W, top + 93, COL_BG_HEADER);
        g.fill(left, top + 93, left + PANEL_W, top + 94, COL_DIVIDER);

        // Footer bar
        g.fill(left, top + 204, left + PANEL_W, top + PANEL_H, COL_BG_HEADER);
        g.fill(left, top + 204, left + PANEL_W, top + 205, COL_DIVIDER);
    }

    private void drawRivet(GuiGraphics g, int x, int y) {
        g.fill(x, y, x + 2, y + 2, COL_FRAME_BRASS);
    }

    private void renderHeaderAndTelemetry(GuiGraphics g) {
        // Console item icon + title
        g.renderItem(consoleIcon, left + 8, top + 6);
        g.drawString(this.font, "CONTRAPTION CLAIM CONSOLE", left + 28, top + 10, COL_TEXT_TITLE, true);

        // Claimed / Unclaimed status pill
        int pillX = left + 216;
        int pillY = top + 7;
        int pillW = 78;
        int pillH = 14;
        int pillBg = state.claimed() ? 0xFF173A26 : 0xFF342C1E;
        int pillBorder = state.claimed() ? 0xFF39B568 : 0xFFB88A3C;
        int pillTextCol = state.claimed() ? COL_GREEN : COL_AMBER;
        String pillLabel = state.claimed() ? "● CLAIMED" : "○ UNCLAIMED";

        g.fill(pillX - 1, pillY - 1, pillX + pillW + 1, pillY + pillH + 1, pillBorder);
        g.fill(pillX, pillY, pillX + pillW, pillY + pillH, pillBg);
        int textW = this.font.width(pillLabel);
        g.drawString(this.font, pillLabel, pillX + (pillW - textW) / 2, pillY + 3, pillTextCol, false);

        // Ship name label
        g.drawString(this.font, "Ship:", left + 10, top + 38, COL_TEXT_MUTED, false);

        // Telemetry bar (Owner | Ship Slots | Chunks)
        int teleY = top + 56;
        String ownerStr = "Owner: " + truncate(state.ownerName(), 12);
        g.drawString(this.font, ownerStr, left + 10, teleY, COL_TEXT_MUTED, false);

        String slotsStr;
        int slotsCol;
        if (state.maxClaimedShips() <= 0) {
            slotsStr = "Ships: " + state.playerClaimedShips() + " (∞)";
            slotsCol = COL_GREEN;
        } else {
            slotsStr = "Ships: " + state.playerClaimedShips() + " / " + state.maxClaimedShips();
            boolean full = state.playerClaimedShips() >= state.maxClaimedShips();
            slotsCol = full ? (state.isOp() && state.opsBypassLimit() ? COL_AMBER : COL_RED) : COL_GREEN;
        }
        g.drawString(this.font, slotsStr, left + 130, teleY, slotsCol, false);

        String chunksStr = "Chunks: " + (state.claimed() ? state.protectedChunks() + "/" + state.expectedChunks() : state.expectedChunks());
        int chunksCol = !state.claimed()
                ? COL_TEXT_MUTED
                : (state.protectedChunks() >= state.expectedChunks() && state.coverageError().isEmpty() ? COL_GREEN : COL_AMBER);
        int chunksW = this.font.width(chunksStr);
        g.drawString(this.font, chunksStr, left + PANEL_W - 10 - chunksW, teleY, chunksCol, false);
    }

    private void renderTabContent(GuiGraphics g) {
        switch (activeTab) {
            case TAB_OVERVIEW -> renderOverviewTab(g);
            case TAB_ACCESS -> renderAccessTab(g);
            case TAB_LOADING -> renderLoadingTab(g);
            case TAB_OPAC_PARTIES -> renderOpacPartiesTab(g);
        }
    }

    private void renderOverviewTab(GuiGraphics g) {
        int cardX = left + 10;
        int cardY = top + 101;
        int cardW = PANEL_W - 20;
        int cardH = 65;
        drawCard(g, cardX, cardY, cardW, cardH);

        // Line 1: Protection status
        String dimShort = state.dimension().getPath().replace('_', ' ');
        if (state.claimed() && !state.coverageError().isEmpty()) {
            g.drawString(this.font, "▲ Coverage warning: " + truncate(state.coverageError(), 38),
                    cardX + 8, cardY + 7, COL_AMBER, false);
        } else if (state.claimed()) {
            g.drawString(this.font, "● Active — " + state.protectedChunks() + " plot chunk"
                            + (state.protectedChunks() == 1 ? "" : "s") + " protected (" + dimShort + ")",
                    cardX + 8, cardY + 7, COL_GREEN, false);
        } else {
            g.drawString(this.font, "○ Unclaimed — " + state.expectedChunks() + " plot chunk"
                            + (state.expectedChunks() == 1 ? "" : "s") + " ready to claim",
                    cardX + 8, cardY + 7, COL_TEXT_PRIMARY, false);
        }

        // Line 2: Mode, Trusted count, Force-loading
        String modeName = ShipRecord.MODE_LABELS[ShipRecord.clampMode(state.accessMode())];
        String loadDesc = state.plotLoadingEnabled()
                ? (state.physicsTicketEnabled() ? "Plot + Physics" : "Plot Only")
                : "Off";
        g.drawString(this.font, "Access: " + modeName + "  •  Trusted: " + state.trustedPlayers().size()
                        + "  •  Loading: " + loadDesc,
                cardX + 8, cardY + 22, COL_TEXT_PRIMARY, false);

        // Line 3: Team / Party summary
        g.drawString(this.font, truncate(state.teamSummary(), 48), cardX + 8, cardY + 36, COL_TEXT_MUTED, false);

        // Line 4: Quota note
        g.drawString(this.font, "Ship claims use dedicated ship slots — never your OPAC land claims.",
                cardX + 8, cardY + 50, COL_TEXT_DIM, false);
    }

    private void renderAccessTab(GuiGraphics g) {
        g.drawString(this.font, "Mode:", left + 10, top + 104, COL_TEXT_MUTED, false);

        String hint = switch (ShipRecord.clampMode(state.accessMode())) {
            case ShipRecord.MODE_PRIVATE -> "Only owner, operators, and trusted players listed below.";
            case ShipRecord.MODE_ALLIES -> truncate(state.teamSummary() + " + trusted players.", 52);
            default -> "All players can build and interact on this ship.";
        };
        g.drawString(this.font, hint, left + 10, top + 121, COL_TEXT_DIM, false);
        g.fill(left + 10, top + 131, left + PANEL_W - 10, top + 132, COL_DIVIDER);

        List<ConsoleStatePayload.TrustedEntry> trusted = state.trustedPlayers();
        if (trusted.isEmpty()) {
            drawCard(g, left + 10, top + 157, PANEL_W - 20, 42);
            g.drawString(this.font, "No trusted players added yet.", left + 18, top + 164, COL_TEXT_MUTED, false);
            if (state.onlineSuggestions().isEmpty()) {
                g.drawString(this.font, "Enter a username above to grant per-ship access.", left + 18, top + 178, COL_TEXT_DIM, false);
            }
        } else {
            boolean needsScroll = trusted.size() > 2;
            int rowW = needsScroll ? 284 : 304;
            for (int i = 0; i < 2 && (trustScroll + i) < trusted.size(); i++) {
                ConsoleStatePayload.TrustedEntry entry = trusted.get(trustScroll + i);
                int rowY = top + 157 + i * 21;
                drawCard(g, left + 10, rowY, rowW, 19);
                int dotCol = entry.online() ? COL_GREEN : COL_TEXT_DIM;
                g.drawString(this.font, entry.online() ? "●" : "○", left + 17, rowY + 6, dotCol, false);
                g.drawString(this.font, truncate(entry.name(), 22), left + 28, rowY + 6, COL_TEXT_PRIMARY, false);
                g.drawString(this.font, entry.online() ? "Online" : "Offline",
                        left + 162, rowY + 6, entry.online() ? COL_GREEN : COL_TEXT_DIM, false);
            }
        }
    }

    private void renderLoadingTab(GuiGraphics g) {
        // Card 1: Plot Loading
        int c1Y = top + 101;
        drawCard(g, left + 10, c1Y, PANEL_W - 20, 44);
        g.drawString(this.font, "OPAC Plot Chunk Loading", left + 18, c1Y + 6, COL_TEXT_PRIMARY, false);
        g.drawString(this.font, "Keeps this ship's Sable plot chunks loaded remotely.", left + 18, c1Y + 18, COL_TEXT_MUTED, false);
        String plotPolicy;
        int plotPolicyCol;
        if (!state.serverAllowsPlotLoading()) {
            plotPolicy = "Server policy: Disabled in shipclaims-server.toml";
            plotPolicyCol = COL_AMBER;
        } else if (state.maxForceloadedShips() <= 0) {
            plotPolicy = "Force-loaded ships: " + state.playerForceloadedShips() + " (Unlimited)";
            plotPolicyCol = COL_TEXT_DIM;
        } else {
            plotPolicy = "Force-loaded ships: " + state.playerForceloadedShips() + " / " + state.maxForceloadedShips();
            plotPolicyCol = COL_TEXT_DIM;
        }
        g.drawString(this.font, plotPolicy, left + 18, c1Y + 30, plotPolicyCol, false);

        // Card 2: Physics Ticket
        int c2Y = top + 151;
        drawCard(g, left + 10, c2Y, PANEL_W - 20, 44);
        g.drawString(this.font, "Sable Physics Ticket", left + 18, c2Y + 6, COL_TEXT_PRIMARY, false);
        g.drawString(this.font, "Keeps contraption physics simulating when away.", left + 18, c2Y + 18, COL_TEXT_MUTED, false);
        String physPolicy = !state.serverAllowsPhysicsTicket()
                ? "Server policy: Disabled in shipclaims-server.toml"
                : (state.plotLoadingEnabled() ? "Ready — requires Plot Loading to remain ON." : "Enable Plot Chunk Loading above first.");
        int physPolicyCol = !state.serverAllowsPhysicsTicket() ? COL_AMBER : COL_TEXT_DIM;
        g.drawString(this.font, physPolicy, left + 18, c2Y + 30, physPolicyCol, false);
    }

    private void renderOpacPartiesTab(GuiGraphics g) {
        g.drawString(this.font, "Manage OPAC party alliances (applies to your whole OPAC party):",
                left + 10, top + 100, COL_TEXT_MUTED, false);
        List<ConsoleStatePayload.OpacPartyEntry> parties = state.opacParties();
        if (parties.isEmpty()) {
            drawCard(g, left + 10, top + 114, PANEL_W - 20, 40);
            g.drawString(this.font, "No other OPAC parties found on this server.", left + 18, top + 130, COL_TEXT_MUTED, false);
            return;
        }
        boolean needsScroll = parties.size() > 4;
        int rowW = needsScroll ? 284 : 304;
        for (int i = 0; i < 4 && (partyScroll + i) < parties.size(); i++) {
            ConsoleStatePayload.OpacPartyEntry entry = parties.get(partyScroll + i);
            int rowY = top + 113 + i * 21;
            drawCard(g, left + 10, rowY, rowW, 19);
            g.drawString(this.font, truncate(entry.ownerName() + "'s Party", 28),
                    left + 18, rowY + 6, COL_TEXT_PRIMARY, false);
        }
    }

    private void renderFooter(GuiGraphics g) {
        int footerY = top + 211;
        String msg = state.statusMessage();
        if (msg != null && !msg.isEmpty()) {
            int col = state.statusIsError() ? COL_RED : COL_GREEN;
            g.drawString(this.font, truncate(msg, 56), left + 10, footerY, col, false);
        } else {
            g.drawString(this.font, "Tip: Use /shipclaims list to view or unclaim your ships anywhere.",
                    left + 10, footerY, COL_TEXT_DIM, false);
        }
    }

    private void drawCard(GuiGraphics g, int x, int y, int w, int h) {
        g.fill(x, y, x + w, y + h, COL_BG_CARD);
        g.fill(x, y, x + w, y + 1, COL_FRAME_INNER);
        g.fill(x, y + h - 1, x + w, y + h, COL_FRAME_INNER);
        g.fill(x, y, x + 1, y + h, COL_FRAME_INNER);
        g.fill(x + w - 1, y, x + w, y + h, COL_FRAME_INNER);
    }

    private static String truncate(String s, int maxChars) {
        if (s == null) return "";
        if (s.length() <= maxChars) return s;
        return s.substring(0, Math.max(0, maxChars - 1)) + "…";
    }

    private enum ButtonStyle {
        PRIMARY_GREEN,
        BRASS,
        SECONDARY,
        DANGER,
        DANGER_SUBTLE,
        TAB_ACTIVE,
        TAB_INACTIVE,
        DISABLED
    }

    private static final class ConsoleButton extends AbstractButton {
        private ButtonStyle style;
        private final Runnable onPress;

        ConsoleButton(int x, int y, int w, int h, Component message, ButtonStyle style, boolean active, Runnable onPress) {
            super(x, y, w, h, message);
            this.style = style;
            this.active = active;
            this.onPress = onPress;
        }

        void setStyle(ButtonStyle style) {
            this.style = style;
        }

        @Override
        public void onPress() {
            if (this.active && onPress != null) {
                onPress.run();
            }
        }

        @Override
        protected void renderWidget(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
            boolean hovered = this.active && this.isHoveredOrFocused();
            int bg;
            int border;
            int textCol;

            switch (style) {
                case PRIMARY_GREEN -> {
                    bg = hovered ? 0xFF23663E : 0xFF1B5030;
                    border = hovered ? 0xFF5AE890 : 0xFF39B568;
                    textCol = 0xFFF2FFF7;
                }
                case BRASS -> {
                    bg = hovered ? 0xFF6B5324 : 0xFF4F3D1B;
                    border = hovered ? 0xFFEAC878 : 0xFFC59B49;
                    textCol = 0xFFFFF4DC;
                }
                case DANGER -> {
                    bg = hovered ? 0xFF7D2727 : 0xFF5B1D1D;
                    border = hovered ? 0xFFF27979 : 0xFFC44949;
                    textCol = 0xFFFFECEC;
                }
                case DANGER_SUBTLE -> {
                    bg = hovered ? 0xFF6B2222 : 0xFF272D3B;
                    border = hovered ? 0xFFE06060 : 0xFF3D475B;
                    textCol = hovered ? 0xFFFFE5E5 : COL_TEXT_MUTED;
                }
                case TAB_ACTIVE -> {
                    bg = COL_BG_BODY;
                    border = COL_DIVIDER;
                    textCol = COL_TEXT_TITLE;
                }
                case TAB_INACTIVE -> {
                    bg = hovered ? 0xFF1C222E : COL_BG_HEADER;
                    border = 0xFF242B38;
                    textCol = hovered ? COL_TEXT_PRIMARY : COL_TEXT_MUTED;
                }
                case DISABLED -> {
                    bg = 0xFF1B202A;
                    border = 0xFF2A3140;
                    textCol = COL_TEXT_DIM;
                }
                default -> {
                    bg = hovered ? 0xFF303A4D : 0xFF252D3D;
                    border = hovered ? 0xFF677896 : 0xFF3E4A60;
                    textCol = COL_TEXT_PRIMARY;
                }
            }

            int x = getX();
            int y = getY();
            int w = getWidth();
            int h = getHeight();

            g.fill(x, y, x + w, y + h, bg);
            if (style == ButtonStyle.TAB_ACTIVE) {
                g.fill(x, y, x + w, y + 1, border);
                g.fill(x, y, x + 1, y + h, border);
                g.fill(x + w - 1, y, x + w, y + h, border);
                // Brass active underline
                g.fill(x + 1, y + h - 2, x + w - 1, y + h, COL_FRAME_BRASS);
            } else {
                g.fill(x, y, x + w, y + 1, border);
                g.fill(x, y + h - 1, x + w, y + h, border);
                g.fill(x, y, x + 1, y + h, border);
                g.fill(x + w - 1, y, x + w, y + h, border);
            }

            var font = Minecraft.getInstance().font;
            int labelW = font.width(getMessage());
            g.drawString(font, getMessage(), x + (w - labelW) / 2, y + (h - 8) / 2, textCol, false);
        }

        @Override
        protected void updateWidgetNarration(NarrationElementOutput narration) {
            defaultButtonNarrationText(narration);
        }
    }
}
