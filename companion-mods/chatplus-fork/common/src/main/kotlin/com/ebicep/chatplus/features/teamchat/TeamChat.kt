package com.ebicep.chatplus.features.teamchat

import com.ebicep.chatplus.ChatPlus
import dev.architectury.networking.NetworkManager
import dev.architectury.platform.Platform
import dev.ftb.mods.ftbteams.api.FTBTeamsAPI
import dev.ftb.mods.ftbteams.net.SendMessageMessage
import net.minecraft.ChatFormatting
import net.minecraft.network.chat.Component

/**
 * Optional FTB Teams channel.
 *
 * Sending uses FTB Teams' own client -> server payload ([SendMessageMessage]) so routing is
 * server-authoritative and only online team members receive it. Receiving is done by rewriting
 * the system-chat line FTB Teams already broadcasts ("<Player @TeamName> message") into a
 * "[TEAM] Player: message" component, which ChatPlus then routes through its normal tab filters.
 */
object TeamChat {

    private const val MOD_ID = "ftbteams"
    private const val TEAM_TAG = "[TEAM]"

    val isAvailable: Boolean
        get() = Platform.isModLoaded(MOD_ID)

    /** @return true when the message was handed to FTB Teams (or an error notice was shown). */
    fun sendToTeam(message: String): Boolean {
        if (!isAvailable) {
            notice("FTB Teams is not installed.")
            return false
        }
        return try {
            val team = FTBTeamsAPI.api().clientManager.selfTeam()
            if (team == null || !team.isValid) {
                notice("You are not in an FTB team.")
                false
            } else {
                NetworkManager.sendToServer(SendMessageMessage(message))
                true
            }
        } catch (t: Throwable) {
            ChatPlus.LOGGER.warn("Failed to send FTB team message", t)
            notice("Unable to send team message.")
            false
        }
    }

    /**
     * If [component] is FTB Teams' team-chat system line for the player's own team, return a
     * `[TEAM]`-tagged component; otherwise return it unchanged.
     */
    fun rewriteTeamSystemMessage(component: Component): Component {
        if (!isAvailable) {
            return component
        }
        return try {
            val plain = component.string
            if (!plain.startsWith("<") || plain.startsWith(TEAM_TAG)) {
                return component
            }
            val team = FTBTeamsAPI.api().clientManager.selfTeam() ?: return component
            if (!team.isValid) {
                return component
            }
            val marker = " @" + team.name.string + ">"
            val idx = plain.indexOf(marker)
            if (idx <= 1) {
                return component
            }
            val playerName = plain.substring(1, idx)
            val body = plain.substring(idx + marker.length).trimStart()
            Component.literal("$TEAM_TAG ").withStyle(ChatFormatting.AQUA)
                .append(Component.literal("$playerName: ").withStyle(ChatFormatting.WHITE))
                .append(Component.literal(body))
        } catch (t: Throwable) {
            component
        }
    }

    private fun notice(text: String) {
        ChatPlus.sendMessage(Component.literal(text).withStyle(ChatFormatting.RED))
    }

}
