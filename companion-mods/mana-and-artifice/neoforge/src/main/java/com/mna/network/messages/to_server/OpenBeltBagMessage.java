package com.mna.network.messages.to_server;

import com.mna.gui.containers.providers.NamedRitualKit;
import com.mna.items.ritual.PractitionersPouch;
import com.mna.network.messages.BaseServerMessage;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.SlotResult;
import com.mna.port.Menus;

public class OpenBeltBagMessage extends BaseServerMessage {
    public static OpenBeltBagMessage decode(FriendlyByteBuf buf) {
        OpenBeltBagMessage msg = new OpenBeltBagMessage();
        msg.messageIsValid = true;
        return msg;
    }

    public static void encode(OpenBeltBagMessage msg, FriendlyByteBuf buf) {
    }

    @Override
    public void Handle(ServerLevel world, ServerPlayer player) {
        CuriosApi.getCuriosInventory(player).ifPresent(curioInventory -> {
            for (SlotResult slot : curioInventory.findCurios("belt")) {
                if (slot.stack().getItem() instanceof PractitionersPouch pouch) {
                    Menus.openScreen(player, new NamedRitualKit(slot.stack(), "belt"), t -> {
                        t.writeBoolean(true);
                        t.writeUtf("belt");
                        t.writeInt(slot.slotContext().index());
                    });
                    break;
                }
            }
        });
    }
}
