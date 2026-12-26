package com.murllo.beacon;

import com.murllo.beacon.api.BeaconHooks;
import com.murllo.beacon.client.MurlloSBeaconClient;
import com.murllo.beacon.network.ActivateBeaconPayload;
import com.murllo.beacon.network.BeaconActivateSoundPayload;
import com.murllo.beacon.network.BeaconWarpSurgePayload;
import com.murllo.beacon.network.BeaconWarpTargetsPayload;
import com.murllo.beacon.network.OpenBeaconStylePayload;
import com.murllo.beacon.network.RenameBeaconPayload;
import com.murllo.beacon.network.RenegadeBeaconEffectPayload;
import com.murllo.beacon.network.SyncBeaconBeamsPayload;
import com.murllo.beacon.network.TogglePauseBeaconPayload;
import com.murllo.beacon.network.UnlockDimensionalRiftPayload;
import com.murllo.beacon.network.UpdateBeaconVisualStylePayload;
import com.murllo.beacon.network.WarpToBeaconPayload;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.inventory.BeaconMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.level.BlockDropsEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Mod(MurlloSBeacon.MOD_ID)
public class MurlloSBeacon {
    public static final String MOD_ID = "murllos_beacon";
    public static final String RESOURCE_NAMESPACE = "murllos-beacon";
    public static final Logger LOGGER = LoggerFactory.getLogger("murllos-beacon");

    public MurlloSBeacon(IEventBus modEventBus, ModContainer modContainer) {
        modContainer.registerConfig(ModConfig.Type.COMMON, BeaconConfig.SPEC, "murllos-beacon-common.toml");
        BeaconMobEffects.MOB_EFFECTS.register(modEventBus);
        modEventBus.addListener(this::registerPayloads);
        BeaconAutoPlacer.register();
        BeaconHooks.registerGridUnloadListener((level, gridId) -> {
            BeaconRegionData data = BeaconRegionData.get(level);
            if (data.snapshotGridPoses(level, gridId)) {
                data.syncToAll(level);
            }
        });
        NeoForge.EVENT_BUS.addListener(this::onLevelTickPost);
        NeoForge.EVENT_BUS.addListener(this::onEntityJoinLevel);
        NeoForge.EVENT_BUS.addListener(this::onBlockDrops);
        if (FMLEnvironment.dist == Dist.CLIENT) {
            MurlloSBeaconClient.init(modEventBus, modContainer);
        }
        LOGGER.info("Murllo's Beacon (1.21.1 NeoForge) initialized.");
    }

    private void registerPayloads(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("1");
        registrar.playToServer(
            ActivateBeaconPayload.TYPE,
            ActivateBeaconPayload.STREAM_CODEC,
            (payload, context) -> context.enqueueWork(() -> {
                if (context.player().containerMenu instanceof MurlloBeaconMenuAccess menu) {
                    if (menu.murllo$activateBeacon(payload.effectId(), payload.amplifier())) {
                        if (context.player() instanceof ServerPlayer player) {
                            menu.murllo$sendWarpTargets(player);
                        }
                    } else if (context.player() instanceof ServerPlayer player) {
                        player.displayClientMessage(
                            Component.literal(menu.murllo$isDimensionalUnlocked()
                                ? "Beacon needs at least 64 blocks of open space above it (and no conflicting nearby beacon)"
                                : "Beacon needs clear sky — or unlock Dimensional Rift (1 Eye of Ender) in the Warp tab for 64+ block caverns!")
                                .withStyle(ChatFormatting.YELLOW),
                            true
                        );
                    }
                }
            })
        );
        registrar.playToServer(
            TogglePauseBeaconPayload.TYPE,
            TogglePauseBeaconPayload.STREAM_CODEC,
            (payload, context) -> context.enqueueWork(() -> {
                if (context.player().containerMenu instanceof MurlloBeaconMenuAccess menu) {
                    if (menu.murllo$togglePause() && context.player() instanceof ServerPlayer player) {
                        menu.murllo$sendWarpTargets(player);
                    }
                }
            })
        );
        registrar.playToServer(
            RenegadeBeaconEffectPayload.TYPE,
            RenegadeBeaconEffectPayload.STREAM_CODEC,
            (payload, context) -> context.enqueueWork(() -> {
                if (context.player() instanceof ServerPlayer player
                    && player.level() instanceof ServerLevel serverLevel) {
                    Holder<MobEffect> effect = BeaconMenu.decodeEffect(payload.effectId());
                    if (effect != null) {
                        BeaconRegionData.get(serverLevel).renegadeEffect(serverLevel, player, effect);
                    }
                }
            })
        );
        registrar.playToServer(
            UpdateBeaconVisualStylePayload.TYPE,
            UpdateBeaconVisualStylePayload.STREAM_CODEC,
            (payload, context) -> context.enqueueWork(() -> {
                if (context.player() instanceof ServerPlayer player
                    && player.containerMenu instanceof MurlloBeaconMenuAccess menu) {
                    if (menu.murllo$updateVisualStyle(payload.style(), payload.replayIgnition())) {
                        menu.murllo$sendWarpTargets(player);
                    }
                }
            })
        );
        registrar.playToServer(
            RenameBeaconPayload.TYPE,
            RenameBeaconPayload.STREAM_CODEC,
            (payload, context) -> context.enqueueWork(() -> {
                if (context.player() instanceof ServerPlayer player
                    && player.containerMenu instanceof MurlloBeaconMenuAccess menu) {
                    menu.murllo$renameBeacon(player, payload.name());
                }
            })
        );
        registrar.playToServer(
            WarpToBeaconPayload.TYPE,
            WarpToBeaconPayload.STREAM_CODEC,
            (payload, context) -> context.enqueueWork(() -> {
                if (context.player() instanceof ServerPlayer player
                    && player.containerMenu instanceof MurlloBeaconMenuAccess menu) {
                    if (menu.murllo$warpToBeacon(player, payload.targetDimensionId(), payload.targetPos())) {
                        player.closeContainer();
                    }
                }
            })
        );
        registrar.playToServer(
            UnlockDimensionalRiftPayload.TYPE,
            UnlockDimensionalRiftPayload.STREAM_CODEC,
            (payload, context) -> context.enqueueWork(() -> {
                if (context.player() instanceof ServerPlayer player
                    && player.containerMenu instanceof MurlloBeaconMenuAccess menu) {
                    menu.murllo$unlockDimensionalRift(player);
                }
            })
        );
        registrar.versioned("6").playToClient(
            SyncBeaconBeamsPayload.TYPE,
            SyncBeaconBeamsPayload.STREAM_CODEC,
            (payload, context) -> {
                if (FMLEnvironment.dist == Dist.CLIENT) {
                    context.enqueueWork(() -> MurlloSBeaconClient.handleSyncBeams(payload));
                }
            }
        );
        registrar.playToClient(
            OpenBeaconStylePayload.TYPE,
            OpenBeaconStylePayload.STREAM_CODEC,
            (payload, context) -> {
                if (FMLEnvironment.dist == Dist.CLIENT) {
                    context.enqueueWork(() -> MurlloSBeaconClient.handleOpenBeaconStyle(payload));
                }
            }
        );
        registrar.playToClient(
            BeaconWarpTargetsPayload.TYPE,
            BeaconWarpTargetsPayload.STREAM_CODEC,
            (payload, context) -> {
                if (FMLEnvironment.dist == Dist.CLIENT) {
                    context.enqueueWork(() -> MurlloSBeaconClient.handleWarpTargets(payload));
                }
            }
        );
        registrar.playToClient(
            BeaconWarpSurgePayload.TYPE,
            BeaconWarpSurgePayload.STREAM_CODEC,
            (payload, context) -> {
                if (FMLEnvironment.dist == Dist.CLIENT) {
                    context.enqueueWork(() -> MurlloSBeaconClient.handleWarpSurge(payload));
                }
            }
        );
        registrar.playToClient(
            BeaconActivateSoundPayload.TYPE,
            BeaconActivateSoundPayload.STREAM_CODEC,
            (payload, context) -> {
                if (FMLEnvironment.dist == Dist.CLIENT) {
                    context.enqueueWork(() -> MurlloSBeaconClient.handleActivateSound(payload));
                }
            }
        );
    }

    private void onLevelTickPost(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel serverLevel)) {
            return;
        }
        if (!serverLevel.tickRateManager().runsNormally()) {
            return;
        }
        BeaconRegionData data = BeaconRegionData.get(serverLevel);
        data.tickPendingThunders(serverLevel);
        long gameTime = serverLevel.getGameTime();
        if (gameTime % 20L == 0L) {
            data.pruneInvalidBeacons(serverLevel);
        }
        if (gameTime % 80L == 0L) {
            data.applyEffectsToPlayers(serverLevel);
            data.syncToAll(serverLevel);
        }
    }

    private void onEntityJoinLevel(EntityJoinLevelEvent event) {
        if (event.getLevel() instanceof ServerLevel serverLevel
            && event.getEntity() instanceof ServerPlayer player) {
            BeaconRegionData data = BeaconRegionData.get(serverLevel);
            data.pruneInvalidBeacons(serverLevel);
            data.syncToPlayer(serverLevel, player);
        }
    }

    private void onBlockDrops(BlockDropsEvent event) {
        if (!event.getState().is(Blocks.BEACON)) {
            return;
        }
        ServerLevel serverLevel = event.getLevel();
        BeaconRegionData.get(serverLevel).removeBeacon(serverLevel, event.getPos());
        if (event.getBlockEntity() instanceof MurlloBeaconEntityAccess beacon) {
            BeaconRetainedData.Data retained = beacon.murllo$toRetainedData();
            if (!retained.isEmpty()) {
                for (ItemEntity drop : event.getDrops()) {
                    ItemStack stack = drop.getItem();
                    if (stack.is(Items.BEACON)) {
                        BeaconRetainedData.writeToStack(stack, retained);
                    }
                }
            }
        }
    }
}
