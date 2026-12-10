package com.ebicep.chatplus.features.chattabs

import com.ebicep.chatplus.config.Config
import com.ebicep.chatplus.config.queueUpdateConfig
import com.ebicep.chatplus.events.ChatPlusTickEvent
import com.ebicep.chatplus.events.EventBus
import com.ebicep.chatplus.events.Events
import com.ebicep.chatplus.features.MovableChatRemoveTabFromWindowEvent
import com.ebicep.chatplus.features.chatwindows.ChatTabSwitchEvent
import com.ebicep.chatplus.features.internal.MessageFilterFormatted
import com.ebicep.chatplus.features.chatwindows.ChatWindow
import com.ebicep.chatplus.features.chatwindows.WindowSwitchEvent
import com.ebicep.chatplus.hud.*
import com.ebicep.chatplus.hud.ChatManager.isChatFocused
import com.ebicep.chatplus.hud.ChatManager.selectedWindow
import com.ebicep.chatplus.mixin.IMixinChatScreen
import dev.architectury.event.EventResult
import dev.architectury.event.events.client.ClientRawInputEvent
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.screens.Screen
import net.minecraft.util.Mth


const val CHAT_TAB_HEIGHT = 15
const val CHAT_TAB_Y_OFFSET = 1 // offset from text box
const val CHAT_TAB_X_SPACE = 1 // space between categories

object ChatTabs {

    fun createDefaultTab(): ChatTab {
        return ChatTab(ServerChatTabSettings("(?s).*").also { settings ->
            settings.name = "All"
            settings.alwaysAdd = true
        })
    }

    /** Matches join/leave/death/advancement lines so the All tab can exclude them. */
    const val SYSTEM_PATTERN = "(?i)(joined the game|left the game|was slain|was shot by|was killed|was blown up|was fireballed|was stung|was poked|was impaled|was squashed|was struck by lightning|was struck down|drowned|burned to death|went up in flames|tried to swim in lava|hit the ground too hard|experienced kinetic energy|discovered the floor was lava|walked into a cactus|froze to death|starved to death|withered away|died|has made the advancement|has completed the challenge|has reached the goal|has just earned|was doomed to fall|fell from a high place|was pricked to death|was killed by magic|suffocated in a wall)"

    /**
     * The shipped default tab set: All / Local / Global / System / Team / Steam.
     *
     * Kept in code so a brand-new config and `/chatplus config reset` both reproduce the pack's
     * default tabs (and the Steam tab), even if the user's config file was lost or edited.
     */
    fun createDefaultTabs(chatWindow: ChatWindow): MutableList<ChatTab> {
        val all = ServerChatTabSettings("(?s).*").also {
            it.name = "All"
            it.alwaysAdd = true
            it.exclusionPattern = MessageFilterFormatted(SYSTEM_PATTERN, false)
        }
        val local = ServerChatTabSettings("(?s).*\\[LOCAL\\].*").also { it.name = "Local" }
        val global = ServerChatTabSettings("(?s).*\\[GLOBAL\\].*").also {
            it.name = "Global"
            it.autoPrefix = "!"
        }
        val system = ServerChatTabSettings(SYSTEM_PATTERN).also {
            it.name = "System"
            it.skipOthers = true
        }
        val team = ServerChatTabSettings("(?s).*\\[TEAM\\].*").also {
            it.name = "Team"
            it.sendToTeam = true
        }
        val steam = ServerChatTabSettings("(?s).*\\[Steam\\].*").also { it.name = "Steam" }
        return mutableListOf(all, local, global, system, team, steam)
            .map { ChatTab(chatWindow, it) }
            .toMutableList()
    }

    private var teamTabsInitialized = false

    init {
        EventBus.register<ChatPlusTickEvent> {
            ensureTeamTabs()
            Config.values.chatWindows.forEach { window ->
                window.tabSettings.tabs.forEach { checkTabRefresh(window, it) }
            }
        }
        EventBus.register<ChatRenderPreLinesEvent>({ 100 }) {
            val chatFocused: Boolean = ChatManager.isChatFocused()
            if (!it.chatWindow.tabSettings.tabPositionsInitialized) {
                it.chatWindow.tabSettings.tabPositionsInitialized = true
                it.chatWindow.tabSettings.renderTabs(guiGraphics = it.guiGraphics)
            } else if (chatFocused || it.chatWindow.tabSettings.showTabsWhenChatNotOpen) {
                it.chatWindow.tabSettings.renderTabs(guiGraphics = it.guiGraphics)
            }
        }
        EventBus.register<ChatScreenKeyPressedEvent> {
            if (Config.values.movableChatEnabled) {
                return@register
            }
            it.screen as IMixinChatScreen
            if (it.screen.input.value.isNotEmpty()) {
                return@register
            }
            val inputEvent = ChatScreenInputEvent(it)
            if (Config.values.keyCycleTabLeft.isDown(inputEvent)) {
                selectedWindow.tabSettings.scrollTab(-1)
            } else if (Config.values.keyCycleTabRight.isDown(inputEvent)) {
                selectedWindow.tabSettings.scrollTab(1)
            }
        }
        ClientRawInputEvent.KEY_PRESSED.register { _, keyCode, _, action, modifiers ->
            if (isChatFocused() || action != 1) {
                return@register EventResult.pass()
            }
            when {
                Config.values.keyCycleTabLeftChatClosed.isDown(keyCode, modifiers) -> {
                    selectedWindow.tabSettings.scrollTab(-1)
                    EventResult.interruptTrue()
                }

                Config.values.keyCycleTabRightChatClosed.isDown(keyCode, modifiers) -> {
                    selectedWindow.tabSettings.scrollTab(1)
                    EventResult.interruptTrue()
                }

                else -> EventResult.pass()
            }
        }
        EventBus.register<ChatScreenMouseScrolledEvent> {
            if (!Config.values.scrollCycleTabEnabled) {
                return@register
            }
            val amountX = it.amountX
            if (amountX == 0.0) {
                return@register
            }
            selectedWindow.tabSettings.scrollTab(Mth.clamp(-amountX.toInt(), -1, 1))
        }
        EventBus.register<ChatScreenMouseClickedEvent> {
            if (selectedWindow.tabSettings.hideTabs) {
                return@register
            }
            val mouseX = it.mouseX
            val mouseY = it.mouseY
            if (it.button == 0) {
                selectedWindow.tabSettings.handleClickedTab(mouseX, mouseY)
            } else if (it.button == 1 && Config.values.tabEditorScreen) {
                val clickedTab = selectedWindow.tabSettings.getClickedTab(mouseX, mouseY) ?: return@register
                if (Config.values.windowEditorScreen && Screen.hasShiftDown()) {
                    Minecraft.getInstance().setScreen(Editor.windowEditor(it.screen, selectedWindow))
                } else {
                    Minecraft.getInstance().setScreen(Editor.tabEditor(it.screen, clickedTab))
                }
            }
        }
        EventBus.register<ChatTabSwitchEvent> {
            it.newTab.unreadCount = 0
        }
        EventBus.register<WindowSwitchEvent> {
            it.newWindow.tabSettings.selectedTab.unreadCount = 0
        }
        EventBus.register<MovableChatRemoveTabFromWindowEvent> {
            if (!it.deleted) {
                it.chatWindow.tabSettings.selectedTab.unreadCount = 0
            }
        }
    }

    /**
     * Adds a default "Team" tab (pattern [TEAM], sendToTeam=true) to each window that does not
     * already have a team-sending tab. Runs once after the config is loaded.
     */
    private fun ensureTeamTabs() {
        if (teamTabsInitialized || !Config.loaded) {
            return
        }
        teamTabsInitialized = true
        Config.values.chatWindows.forEach { window ->
            if (window.tabSettings.tabs.none { it.sendToTeam }) {
                val settings = ServerChatTabSettings("(?s).*\\[TEAM\\].*").also {
                    it.name = "Team"
                    it.sendToTeam = true
                    it.commandsOverrideAutoPrefix = true
                }
                val teamTab = ChatTab(window, settings)
                teamTab.updateCurrentSettings()
                window.tabSettings.tabs.add(teamTab)
                window.tabSettings.resetSortedChatTabs()
                queueUpdateConfig = true
            }
        }
    }

    private fun checkTabRefresh(chatWindow: ChatWindow, chatTab: ChatTab) {
        if (chatTab.resetDisplayMessageAtTick == Events.currentTick) {
            chatTab.refreshDisplayMessages()
        }
    }

}


