package com.ebicep.chatplus.features.chatchannel

import com.ebicep.chatplus.config.Config
import com.ebicep.chatplus.config.queueUpdateConfig
import com.ebicep.chatplus.events.EventBus
import com.ebicep.chatplus.features.chattabs.ChatTab
import com.ebicep.chatplus.features.textbarelements.AddTextBarElementEvent
import com.ebicep.chatplus.hud.ChatManager
import com.ebicep.chatplus.hud.ChatScreenInputEvent
import com.ebicep.chatplus.hud.ChatScreenKeyPressedEvent
import com.ebicep.chatplus.hud.ChatScreenRenderEvent
import com.ebicep.chatplus.util.KeyUtil.isDown
import kotlinx.serialization.Serializable
import net.minecraft.ChatFormatting
import net.minecraft.client.Minecraft
import net.minecraft.network.chat.Component

/**
 * The channel a player's outgoing message is routed to, independent of the tab they are viewing.
 *
 * [AUTO] follows the currently viewed tab (Local -> Local, Global -> Global, Team -> Team, and the
 * All tab -> Global). An explicit Local/Global/Team selection overrides the tab, so the player can
 * keep the All tab open (to see every channel) while choosing where their next message goes.
 */
@Serializable
enum class SendChannel(
    val label: String,
    val formatting: ChatFormatting,
) {
    AUTO("Auto", ChatFormatting.GRAY),
    LOCAL("Local", ChatFormatting.WHITE),
    GLOBAL("Global", ChatFormatting.GOLD),
    TEAM("Team", ChatFormatting.AQUA),
}

object SendChannelManager {

    /** Channels reachable by cycling / clicking the selector button, in order. */
    val cycleOrder = listOf(
        SendChannel.AUTO,
        SendChannel.LOCAL,
        SendChannel.GLOBAL,
        SendChannel.TEAM,
    )

    private var resolved: SendChannel? = null

    /** The explicitly selected channel (persisted in config). */
    val selected: SendChannel
        get() {
            resolved?.let { return it }
            val loaded = Config.values.sendChannel
            resolved = loaded
            return loaded
        }

    /**
     * The channel a message would actually use right now. [SendChannel.AUTO] follows the viewed
     * tab; an explicit Local/Global/Team selection overrides the tab.
     */
    val current: SendChannel
        get() = resolve(selected)

    fun resolve(channel: SendChannel): SendChannel {
        return if (channel == SendChannel.AUTO) resolvedFromTab() else channel
    }

    /** Resolve [SendChannel.AUTO] from the currently selected tab. */
    fun resolvedFromTab(): SendChannel {
        val tab: ChatTab = try {
            ChatManager.globalSelectedTab
        } catch (_: Exception) {
            return SendChannel.GLOBAL
        }
        if (tab.sendToTeam) {
            return SendChannel.TEAM
        }
        if (tab.autoPrefix.startsWith("!")) {
            return SendChannel.GLOBAL
        }
        val name = tab.name.lowercase()
        return when {
            name.contains("global") -> SendChannel.GLOBAL
            name.contains("team") -> SendChannel.TEAM
            name.contains("local") -> SendChannel.LOCAL
            isAllTab(tab) -> SendChannel.GLOBAL
            else -> SendChannel.LOCAL
        }
    }

    private fun isAllTab(tab: ChatTab): Boolean {
        return tab.name.equals("All", ignoreCase = true) ||
                (tab.alwaysAdd && tab.autoPrefix.isEmpty() && !tab.sendToTeam)
    }

    init {
        EventBus.register<ChatScreenKeyPressedEvent> {
            if (Config.values.keyCycleSendChannel.isDown(ChatScreenInputEvent(it))) {
                cycle()
                it.returnFunction = true
            }
        }
        EventBus.register<ChatScreenRenderEvent> {
            renderIndicator(it)
        }
        EventBus.register<AddTextBarElementEvent> {
            if (!Config.values.vanillaInputBox) {
                it.elements.add(SendChannelTextBarElement)
            }
        }
    }

    /** Drop the cached channel so the next read picks up the freshly loaded config. */
    fun reloadFromConfig() {
        resolved = null
    }

    fun cycle(reverse: Boolean = false) {
        val size = cycleOrder.size
        var index = cycleOrder.indexOf(selected)
        if (index < 0) {
            index = 0
        }
        val nextIndex = Math.floorMod(if (reverse) index - 1 else index + 1, size)
        set(cycleOrder[nextIndex])
    }

    fun set(channel: SendChannel) {
        resolved = channel
        Config.values.sendChannel = channel
        queueUpdateConfig = true
        Minecraft.getInstance().player?.sendSystemMessage(indicatorComponent())
    }

    /**
     * Whether a message composed right now should be handed to FTB Teams instead of vanilla chat.
     * [SendChannel.AUTO] defers to the old per-tab `sendToTeam` flag.
     */
    fun shouldSendToTeam(tabSendToTeam: Boolean): Boolean {
        return when (current) {
            SendChannel.TEAM -> true
            SendChannel.AUTO -> tabSendToTeam
            else -> false
        }
    }

    fun indicatorComponent(): Component {
        val selected = selected
        val component = Component.literal("Send: ").withStyle(ChatFormatting.GRAY)
            .append(Component.literal(selected.label).withStyle(selected.formatting))
        if (selected == SendChannel.AUTO) {
            val effective = current
            component.append(Component.literal(" (").withStyle(ChatFormatting.GRAY))
                .append(Component.literal(effective.label).withStyle(effective.formatting))
                .append(Component.literal(")").withStyle(ChatFormatting.GRAY))
        }
        return component
    }

    private fun renderIndicator(event: ChatScreenRenderEvent) {
        val guiGraphics = event.guiGraphics
        val font = Minecraft.getInstance().font
        val text = indicatorComponent()
        val x = 4
        val y = 4
        val width = font.width(text) + 6
        guiGraphics.fill(x - 2, y - 2, x - 2 + width, y - 2 + font.lineHeight + 4, 0x80000000.toInt())
        guiGraphics.drawString(font, text, x, y, 0xFFFFFF)
    }

}
