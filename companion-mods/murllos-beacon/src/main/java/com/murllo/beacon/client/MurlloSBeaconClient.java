package com.murllo.beacon.client;

import com.murllo.beacon.BeaconRetainedData;
import com.murllo.beacon.network.BeaconActivateSoundPayload;
import com.murllo.beacon.network.BeaconWarpSurgePayload;
import com.murllo.beacon.network.BeaconWarpTargetsPayload;
import com.murllo.beacon.network.OpenBeaconStylePayload;
import com.murllo.beacon.network.SyncBeaconBeamsPayload;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

public final class MurlloSBeaconClient {
    private MurlloSBeaconClient() {
    }

    public static void init(IEventBus modEventBus, ModContainer modContainer) {
        BeaconClientConfig.get();
        NeoForge.EVENT_BUS.addListener(MurlloSBeaconClient::onDisconnect);
        NeoForge.EVENT_BUS.addListener(MurlloSBeaconClient::onItemTooltip);
        modContainer.registerExtensionPoint(
            IConfigScreenFactory.class,
            (container, parent) -> new BeaconSettingsScreen(parent)
        );
    }

    public static void handleSyncBeams(SyncBeaconBeamsPayload payload) {
        ClientBeaconBeams.update(payload.dimensionId(), payload.beams());
    }

    public static void handleOpenBeaconStyle(OpenBeaconStylePayload payload) {
        ClientBeaconBeams.setOpenedBeacon(payload.pos(), payload.style());
    }

    public static void handleWarpTargets(BeaconWarpTargetsPayload payload) {
        ClientBeaconBeams.setWarpTargets(payload);
    }

    public static void handleWarpSurge(BeaconWarpSurgePayload payload) {
        BeaconWarpBoltRenderer.spawn(payload);
    }

    public static void handleActivateSound(BeaconActivateSoundPayload payload) {
        DistantBeaconSoundInstance.play(
            payload.pos(),
            payload.radius(),
            payload.soundType(),
            payload.worldX(),
            payload.worldY(),
            payload.worldZ(),
            payload.ownerGridId()
        );
    }

    private static void onDisconnect(ClientPlayerNetworkEvent.LoggingOut event) {
        ClientBeaconBeams.clear();
    }

    private static void onItemTooltip(ItemTooltipEvent event) {
        BeaconRetainedData.appendTooltip(event.getItemStack(), event.getToolTip());
    }
}
