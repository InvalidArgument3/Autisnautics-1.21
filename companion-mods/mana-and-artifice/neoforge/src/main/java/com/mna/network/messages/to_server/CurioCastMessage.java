package com.mna.network.messages.to_server;

import com.mna.ManaAndArtifice;
import com.mna.api.spells.ICanContainSpell;
import com.mna.network.CurioCastSlotType;
import com.mna.network.messages.BaseServerMessage;
import java.util.List;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent.Start;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.SlotResult;

public class CurioCastMessage extends BaseServerMessage {
    private CurioCastSlotType slotType;

    public CurioCastMessage() {
        this.messageIsValid = false;
    }

    public CurioCastMessage(CurioCastSlotType slotType) {
        this.slotType = slotType;
        this.messageIsValid = true;
    }

    public static CurioCastMessage decode(FriendlyByteBuf buf) {
        CurioCastMessage msg = new CurioCastMessage();

        try {
            int ordinal = buf.readInt();
            msg.slotType = CurioCastSlotType.values()[ordinal % CurioCastSlotType.values().length];
        } catch (IllegalArgumentException | IndexOutOfBoundsException e) {
            ManaAndArtifice.LOGGER.error("Exception while reading CurioCastMessage: " + e);
            return msg;
        }

        msg.messageIsValid = true;
        return msg;
    }

    public static void encode(CurioCastMessage msg, FriendlyByteBuf buf) {
        buf.writeInt(msg.slotType.ordinal());
    }

    @Override
    public void Handle(ServerLevel world, ServerPlayer player) {
        if (!player.isSpectator()) {
            CuriosApi.getCuriosInventory(player).ifPresent(curioInventory -> {
                List<SlotResult> slots = curioInventory.findCurios(this.slotType.slotIdentifiers);

                for (int i = 0; i < slots.size(); i++) {
                    ItemStack stack = slots.get(i).stack();
                    if (stack.getItem() instanceof ICanContainSpell iSpell) {
                        Start event = new Start(player, stack, 0);
                        if (event.isCanceled() && iSpell.castFromCurioSlot(stack, player)) {
                            break;
                        }
                    }
                }
            });
        }
    }
}
