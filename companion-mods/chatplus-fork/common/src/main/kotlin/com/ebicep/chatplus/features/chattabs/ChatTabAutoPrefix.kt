package com.ebicep.chatplus.features.chattabs

import com.ebicep.chatplus.features.chatchannel.SendChannel
import com.ebicep.chatplus.features.chatchannel.SendChannelManager
import com.ebicep.chatplus.hud.ChatManager

/**
 * Resolves the text that should actually leave the client for a message that was composed
 * while the currently selected tab is active.
 *
 * The prefix is applied here, at the point the message is handed to the connection, so that
 * it is affixed on every send (not only when a tab is switched) and also covers messages that
 * are sent programmatically (auto-send, speech-to-text, translated messages). Slash commands
 * are left untouched when the tab has `commandsOverrideAutoPrefix` enabled.
 */
object ChatTabAutoPrefix {

    const val GLOBAL_PREFIX = "!"

    /**
     * Resolve the text to send for an explicitly selected [SendChannel]. The send channel wins
     * over the viewed tab's own [ChatTab.autoPrefix] / [ChatTab.sendToTeam]; only
     * [SendChannel.AUTO] falls back to that per-tab behaviour. Slash commands are never prefixed.
     */
    fun applyForSendChannel(message: String, channel: SendChannel = SendChannelManager.current): String {
        if (message.isEmpty()) {
            return message
        }
        val resolved = SendChannelManager.resolve(channel)
        if (resolved == SendChannel.AUTO) {
            // Defensive: AUTO always resolves to a concrete channel, but fall back to per-tab.
            return apply(message)
        }
        if (message.startsWith("/")) {
            return message
        }
        return when (resolved) {
            SendChannel.LOCAL -> message
            SendChannel.GLOBAL -> if (message.startsWith(GLOBAL_PREFIX)) message else GLOBAL_PREFIX + message
            SendChannel.TEAM -> message
            SendChannel.AUTO -> message
        }
    }

    fun apply(message: String): String {
        if (message.isEmpty()) {
            return message
        }
        val tab = ChatManager.globalSelectedTab
        if (tab.sendToTeam) {
            // Team messages are routed by FTB Teams; they must not carry the vanilla chat prefix.
            return message
        }
        val prefix = tab.autoPrefix
        if (prefix.isEmpty()) {
            return message
        }
        if (message.startsWith("/") && tab.commandsOverrideAutoPrefix) {
            return message
        }
        if (message.startsWith(prefix)) {
            return message
        }
        return prefix + message
    }

}
