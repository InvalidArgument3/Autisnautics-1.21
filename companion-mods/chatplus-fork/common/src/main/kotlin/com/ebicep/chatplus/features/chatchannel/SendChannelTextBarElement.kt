package com.ebicep.chatplus.features.chatchannel

import com.ebicep.chatplus.config.Config
import com.ebicep.chatplus.features.textbarelements.TextBarElement
import com.ebicep.chatplus.features.textbarelements.TextBarElements
import com.ebicep.chatplus.hud.ChatPlusScreen.EDIT_BOX_DISPLAY_HEIGHT
import net.minecraft.ChatFormatting
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.GuiGraphics
import net.minecraft.network.chat.Component

/**
 * The clickable send-channel selector drawn to the left of the chat input box.
 *
 * It shows `⇄ <channel>` coloured per channel (Auto grey / Local white / Global gold / Team aqua).
 * When the selection is `Auto`, it also shows the channel that Auto resolves to for the current
 * tab, e.g. `⇄ Auto (Global)`. Left-click cycles forward and right-click cycles backwards. The
 * width is reserved from the widest possible label so cycling never reflows the input row.
 */
object SendChannelTextBarElement : TextBarElement {

    private const val ARROW = "⇄"

    private data class Segment(val text: String, val color: Int)

    private val widestText: String by lazy {
        val font = Minecraft.getInstance().font
        val candidates = SendChannelManager.cycleOrder.map { channel ->
            if (channel == SendChannel.AUTO) "$ARROW ${channel.label} (Global)" else "$ARROW ${channel.label}"
        }
        candidates.maxByOrNull { font.width(it) } ?: "$ARROW Auto (Global)"
    }

    override fun isLeftAligned(): Boolean = true

    override fun getWidth(): Int {
        return Minecraft.getInstance().font.width(widestText)
    }

    override fun getText(): String = segments().joinToString("") { it.text }

    private fun segments(): List<Segment> {
        val selected = SendChannelManager.selected
        val segments = mutableListOf(
            Segment("$ARROW ", 0xFFAAAAAA.toInt()),
            Segment(selected.label, selected.formatting.color ?: 0xFFFFFF),
        )
        if (selected == SendChannel.AUTO) {
            val effective = SendChannelManager.current
            segments.add(Segment(" (", 0xFFAAAAAA.toInt()))
            segments.add(Segment(effective.label, effective.formatting.color ?: 0xFFFFFF))
            segments.add(Segment(")", 0xFFAAAAAA.toInt()))
        }
        return segments
    }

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
        val textY = currentY + (EDIT_BOX_DISPLAY_HEIGHT - font.lineHeight) / 2 + 1
        var x = currentX + TextBarElements.PADDING
        for (segment in segments()) {
            guiGraphics.drawString(font, segment.text, x, textY, segment.color)
            x += font.width(segment.text)
        }
    }

    override fun onHover(guiGraphics: GuiGraphics, pMouseX: Int, pMouseY: Int) {
        val keybind = Config.values.keyCycleSendChannel.getDisplayName(false)
        val selected = SendChannelManager.selected
        val tooltip = Component.literal("Send channel: ").withStyle(ChatFormatting.GRAY)
            .append(Component.literal(selected.label).withStyle(selected.formatting))
        if (selected == SendChannel.AUTO) {
            val effective = SendChannelManager.current
            tooltip.append(Component.literal(" (") .withStyle(ChatFormatting.GRAY))
                .append(Component.literal(effective.label).withStyle(effective.formatting))
                .append(Component.literal(")").withStyle(ChatFormatting.GRAY))
        }
        tooltip.append(Component.literal("\nClick to cycle, right-click to go back").withStyle(ChatFormatting.DARK_GRAY))
            .append(Component.literal("\nKeybind: ").withStyle(ChatFormatting.GRAY))
            .append(keybind)
        guiGraphics.renderTooltip(Minecraft.getInstance().font, tooltip, pMouseX, pMouseY)
    }

}
