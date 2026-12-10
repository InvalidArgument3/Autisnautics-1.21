package com.ebicep.chatplus.features.chatchannel

import com.ebicep.chatplus.config.Config
import com.ebicep.chatplus.config.queueUpdateConfig
import com.ebicep.chatplus.events.EventBus
import com.ebicep.chatplus.features.chatchannel.SendChannelManager.current
import com.ebicep.chatplus.hud.ChatManager
import com.ebicep.chatplus.hud.ChatScreenInputEvent
import com.ebicep.chatplus.hud.ChatScreenKeyPressedEvent
import com.ebicep.chatplus.hud.ChatScreenRenderEvent
import com.ebicep.chatplus.util.KeyUtil.isDown
import dev.architectury.event.EventResult
import dev.architectury.event.events.client.ClientRawInputEvent
import kotlinx.serialization.Serializable
import net.minecraft.ChatFormatting
import net.minecraft.client.Minecraft
import net.minecraft.network.chat.Component

/**
 * The channel a player's outgoing message is routed to, independent of the tab they are viewing.
 *
 * This is the MMO-style "sending channel": the player can keep the All tab open (to see every
 * channel) while still choosing whether their next message goes to local chat, global chat or
 * their FTB team. [AUTO] falls back to the old per-tab behaviour (tab autoPrefix / sendToTeam).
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

    private val cycleOrder = listOf(
        SendChannel.LOCAL,
        SendChannel.GLOBAL,
        SendChannel.TEAM,
        SendChannel.AUTO,
    )

    private var resolved: SendChannel? = null

    val current: SendChannel
        get() {
            resolved?.let { return it }
            val loaded = Config.values.sendChannel
            resolved = loaded
            return loaded
        }

    init {
        EventBus.register<ChatScreenKeyPressedEvent> {
            if (Config.values.keyCycleSendChannel.isDown(ChatScreenInputEvent(it))) {
                cycle()
                it.returnFunction = true
            }
        }
        ClientRawInputEvent.KEY_PRESSED.register { _, keyCode, _, action, modifiers ->
            if (action != 1 || ChatManager.isChatFocused()) {
                return@register EventResult.pass()
            }
            if (Config.values.keyCycleSendChannel.isDown(keyCode, modifiers)) {
                cycle()
                EventResult.interruptTrue()
            } else {
                EventResult.pass()
            }
        }
        EventBus.register<ChatScreenRenderEvent> {
            renderIndicator(it)
        }
    }

    /** Drop the cached channel so the next read picks up the freshly loaded config. */
    fun reloadFromConfig() {
        resolved = null
    }

    fun cycle() {
        val next = cycleOrder[(cycleOrder.indexOf(current) + 1) % cycleOrder.size]
        set(next)
    }

    fun set(channel: SendChannel) {
        resolved = channel
        Config.values.sendChannel = channel
        queueUpdateConfig = true
        val label = Component.literal("Send: ").withStyle(ChatFormatting.GRAY)
            .append(Component.literal(channel.label).withStyle(channel.formatting))
        Minecraft.getInstance().player?.sendSystemMessage(label)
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
