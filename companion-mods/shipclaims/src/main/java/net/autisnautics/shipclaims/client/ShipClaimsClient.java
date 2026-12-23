package net.autisnautics.shipclaims.client;

import net.autisnautics.shipclaims.network.ConsoleStatePayload;
import net.minecraft.client.Minecraft;

public final class ShipClaimsClient {
    private ShipClaimsClient() {}

    public static void handleStatePayload(ConsoleStatePayload payload) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen instanceof ConsoleScreen current && current.isSameConsole(payload.consolePos())) {
            current.applyState(payload);
        } else {
            mc.setScreen(new ConsoleScreen(payload));
        }
    }
}
