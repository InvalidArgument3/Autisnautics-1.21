package com.ebicep.chatplus.features.chattabs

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
