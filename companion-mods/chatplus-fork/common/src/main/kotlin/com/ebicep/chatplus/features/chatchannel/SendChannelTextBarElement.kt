package com.ebicep.chatplus.features.chatchannel

import com.ebicep.chatplus.config.Config
import com.ebicep.chatplus.features.textbarelements.TextBarElement
import com.ebicep.chatplus.features.textbarelements.TextBarElements
import com.ebicep.chatplus.hud.ChatPlusScreen.EDIT_BOX_DISPLAY_HEIGHT
import com.ebicep.chatplus.hud.ChatScreenMouseClickedEvent
import net.minecraft.ChatFormatting
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.GuiGraphics
import net.minecraft.network.chat.Component

/**
 * The clickable send-channel selector drawn to the left of the chat input box.
 *
 * It shows `⇄ <channel>` coloured per channel (Local white / Global gold / Team aqua), cycles
 * forward on left-click and backwards on right-click. The width is reserved from the widest
 * channel label so cycling never reflows the input row.
 */
object SendChannelTextBarElement : TextBarElement {

    private const val ARROW = "⇄"

    private val widestText: String by lazy {
        SendChannelManager.cycleOrder.maxByOrNull { Minecraft.getInstance().font.width("$ARROW ${it.label}") }
            ?.let { "$ARROW ${it.label}" } ?: "$ARROW Local"
    }

    override fun isLeftAligned(): Boolean = true

    override fun getWidth(): Int {
        return Minecraft.getInstance().font.width(widestText)
    }

    override fun getText(): String = "$ARROW ${SendChannelManager.current.label}"

    override fun onClick(button: Int) {
        when (button) {
            0 -> SendChannelManager.cycle()
            1 -> SendChannelManager.cycle(reverse = true)
        }
    }

    override fun onRender(
        guiGraphics: GuiGraphics,
        currentX: Int,
        currentY: Int,
        mouseX: Int,
        mouseY: Int,
        partialTick: Float,
    ) {
        fill(guiGraphics, currentX, currentY)
        val font = Minecraft.getInstance().font
        val channel = SendChannelManager.current
        val textY = currentY + (EDIT_BOX_DISPLAY_HEIGHT - font.lineHeight) / 2 + 1
        val arrow = "$ARROW "
        val arrowWidth = font.width(arrow)
        guiGraphics.drawString(font, arrow, currentX + TextBarElements.PADDING, textY, 0xFFAAAAAA.toInt())
        guiGraphics.drawString(
            font,
            channel.label,
            currentX + TextBarElements.PADDING + arrowWidth,
            textY,
            channel.formatting.color ?: 0xFFFFFF,
        )
    }

    override fun onHover(guiGraphics: GuiGraphics, pMouseX: Int, pMouseY: Int) {
        val keybind = Config.values.keyCycleSendChannel.getDisplayName(false)
        val tooltip = Component.literal("Send channel: ").withStyle(ChatFormatting.GRAY)
            .append(Component.literal(SendChannelManager.current.label).withStyle(SendChannelManager.current.formatting))
            .append(Component.literal("\nClick to cycle, right-click to go back").withStyle(ChatFormatting.DARK_GRAY))
            .append(Component.literal("\nKeybind: ").withStyle(ChatFormatting.GRAY))
            .append(keybind)
        guiGraphics.renderTooltip(Minecraft.getInstance().font, tooltip, pMouseX, pMouseY)
    }

}
