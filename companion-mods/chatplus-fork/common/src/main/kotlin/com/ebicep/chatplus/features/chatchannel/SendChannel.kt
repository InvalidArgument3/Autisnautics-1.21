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
 * This is the MMO-style "sending channel": the player can keep the All tab open (to see every
 * channel) while still choosing whether their next message goes to local chat, global chat or
 * their FTB team. [AUTO] falls back to the old per-tab behaviour (tab autoPrefix / sendToTeam);
 * while the All tab is selected it resolves to [GLOBAL] so viewing All sends Global by default.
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
     * The channel a message would actually use right now. [SendChannel.AUTO] means "defer to the
     * viewed tab"; on the All tab that becomes [SendChannel.GLOBAL] so All sends Global.
     */
    val current: SendChannel
        get() {
            val selected = selected
            if (selected == SendChannel.AUTO && isAllTabSelected()) {
                return SendChannel.GLOBAL
            }
            return selected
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

    private fun isAllTabSelected(): Boolean {
        return try {
            val tab: ChatTab = ChatManager.globalSelectedTab
            tab.name.equals("All", ignoreCase = true) || (tab.alwaysAdd && tab.autoPrefix.isEmpty() && !tab.sendToTeam)
        } catch (_: Exception) {
            false
        }
    }

    /** Drop the cached channel so the next read picks up the freshly loaded config. */
    fun reloadFromConfig() {
        resolved = null
    }

    fun cycle(reverse: Boolean = false) {
        val size = cycleOrder.size
        var index = cycleOrder.indexOf(current)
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
        return Component.literal("Send: ").withStyle(ChatFormatting.GRAY)
            .append(Component.literal(current.label).withStyle(current.formatting))
    }

    fun labelComponent(channel: SendChannel = current): Component {
        return Component.empty()
            .append(Component.literal("⇄ ").withStyle(ChatFormatting.GRAY))
            .append(Component.literal(channel.label).withStyle(channel.formatting))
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
