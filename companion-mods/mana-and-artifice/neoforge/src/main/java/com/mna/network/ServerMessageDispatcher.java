package com.mna.network;

import com.mna.api.capabilities.IPlayerMagic;
import com.mna.api.particles.MAParticleType;
import com.mna.blocks.tileentities.ParticleEmitterTile;
import com.mna.blocks.tileentities.wizard_lab.InscriptionTableTile;
import com.mna.capabilities.entity.MAPFXProvider;
import com.mna.capabilities.playerdata.magic.PlayerMagicProvider;
import com.mna.capabilities.playerdata.progression.PlayerProgressionProvider;
import com.mna.capabilities.playerdata.rote.PlayerRoteSpellsProvider;
import com.mna.capabilities.worlddata.WorldMagicProvider;
import com.mna.entities.IAnimPacketSync;
import com.mna.network.messages.to_client.AuraSyncMessageToClient;
import com.mna.network.messages.to_client.CantripCastingTimerMessage;
import com.mna.network.messages.to_client.ClientboundPlayerFocusDistanceMessage;
import com.mna.network.messages.to_client.CloudstepJumpMessage;
import com.mna.network.messages.to_client.EnderDiscGuiDimensionCycle;
import com.mna.network.messages.to_client.EntityStateMessage;
import com.mna.network.messages.to_client.ExtendedSlotContainerContentsMessage;
import com.mna.network.messages.to_client.ExtendedSlotContentsMessage;
import com.mna.network.messages.to_client.LodestarLogicS2CMessage;
import com.mna.network.messages.to_client.MAPFXMessage;
import com.mna.network.messages.to_client.MagicSyncMessageToClient;
import com.mna.network.messages.to_client.MindVisionMessage;
import com.mna.network.messages.to_client.PlayerGreaterInvisibilityDisabledMessage;
import com.mna.network.messages.to_client.PossessionMessage;
import com.mna.network.messages.to_client.ProgressionSyncMessageToClient;
import com.mna.network.messages.to_client.RecalculateGuidebookUnlocks;
import com.mna.network.messages.to_client.RenderWardMessage;
import com.mna.network.messages.to_client.RespondLootTableItems;
import com.mna.network.messages.to_client.RoteProgressSyncMessageToClient;
import com.mna.network.messages.to_client.SetIcarianDataMessage;
import com.mna.network.messages.to_client.SetLiftPositionMessage;
import com.mna.network.messages.to_client.SetLiftSpeedMessage;
import com.mna.network.messages.to_client.SetRitualCollectedReagentsMessage;
import com.mna.network.messages.to_client.ShowDidYouKnow;
import com.mna.network.messages.to_client.SpawnParticleEffectMessage;
import com.mna.network.messages.to_client.SpawnParticleMessage;
import com.mna.network.messages.to_client.StructureSyncMessage;
import com.mna.network.messages.to_client.WanderingWizardInventoryMessage;
import com.mna.network.messages.to_client.WellspringPowerNetworkSyncMessage;
import com.mna.network.messages.to_client.WellspringSyncMessage;
import com.mna.network.messages.to_server.InscriptionTableCraftingUpdateMessage;
import com.mna.recipes.multiblock.MultiblockDefinition;
import com.mna.tools.NBTUtilities;
import com.mna.tools.TeleportHelper;
import com.mna.tools.loot.LootDrop;
import java.util.List;
import net.minecraft.advancements.Advancement;
import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.trading.MerchantOffers;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.Vec3;
import com.mna.port.capabilities.Opt;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.ChunkPos;
import net.neoforged.neoforge.server.ServerLifecycleHooks;

public class ServerMessageDispatcher {
    public static void sendVelocityPacketToAllNearby(Entity entity) {
        if (entity.level() instanceof ServerLevel _sl) {
            _sl.getChunkSource().broadcast(entity, new ClientboundSetEntityMotionPacket(entity));
        }
    }

    public static void sendMagicSyncMessage(ServerPlayer player) {
        Opt<IPlayerMagic> magic = Opt.of(PlayerMagicProvider.get(player));
        if (magic.isPresent()) {
            MAPacketHandler.network.sendToPlayer(player, MagicSyncMessageToClient.fromCapability(magic.orElse(null)));
        }
    }

    public static void sendEnderDiscGuiDimensionCycle(ServerPlayer player, ResourceLocation dimensionID) {
        MAPacketHandler.network.sendToPlayer(player, new EnderDiscGuiDimensionCycle(dimensionID));
    }

    public static void sendRespondLootTableItems(ServerPlayer player, ResourceLocation lootTableID, List<LootDrop> drops) {
        MAPacketHandler.network.sendToPlayer(player, new RespondLootTableItems(lootTableID, drops));
    }

    public static void sendDidYouKnow(ServerPlayer player, String message) {
        MAPacketHandler.network.sendToPlayer(player, new ShowDidYouKnow(message));
    }

    public static void sendAdvancementUnlocked(ServerPlayer player, net.minecraft.advancements.AdvancementHolder advancement) {
        MAPacketHandler.network.sendToPlayer(player, new RecalculateGuidebookUnlocks(advancement.id().toString()));
    }

    public static void sendSetIcarianData(LivingEntity living, Vec3 vel) {
        MAPacketHandler.network.sendToTrackingEntity(living, new SetIcarianDataMessage(living.getId(), vel));
        if (living instanceof ServerPlayer) {
            MAPacketHandler.network.sendToPlayer((ServerPlayer)living, new SetIcarianDataMessage(living.getId(), vel));
        }
    }

    public static void sendStructureSyncMessage(MultiblockDefinition structure, ServerPlayer player) {
        MAPacketHandler.network.sendToPlayer(player, StructureSyncMessage.fromMultiblock(structure, (ServerLevel)player.level()));
    }

    public static void sendEntityStateMessage(IAnimPacketSync<?> entity) {
        MAPacketHandler.network.sendToTrackingEntity((Entity)entity, EntityStateMessage.fromEntity((IAnimPacketSync<? extends Entity>)entity));
    }

    public static void sendEntityStateMessage(IAnimPacketSync<?> entity, ServerPlayer player) {
        MAPacketHandler.network.sendToPlayer(player, EntityStateMessage.fromEntity((IAnimPacketSync<? extends Entity>)entity));
    }

    public static void sendSetLiftSpeedMessage(ServerPlayer player, float speed) {
        MAPacketHandler.network.sendToPlayer(player, new SetLiftSpeedMessage(player.getId(), speed));
    }

    public static void sendMAPFXMessage(LivingEntity entity, ServerPlayer player) {
        Opt.of(MAPFXProvider.get(entity))
            .ifPresent(p -> MAPacketHandler.network.sendToPlayer(player, new MAPFXMessage(entity.getId(), p.getFlags())));
    }

    public static void sendMAPFXMessage(LivingEntity entity) {
        Opt.of(MAPFXProvider.get(entity))
            .ifPresent(p -> MAPacketHandler.network.sendToTrackingEntityAndSelf(entity, new MAPFXMessage(entity.getId(), p.getFlags())));
    }

    public static void sendPlayerFocusDistanceChange(ServerPlayer player, float delta, float maximum) {
        MAPacketHandler.network.sendToPlayer(player, new ClientboundPlayerFocusDistanceMessage(delta, maximum));
    }

    public static void sendCloudstepJumpMessage(ServerPlayer sendingPlayer) {
        Opt.of(MAPFXProvider.get(sendingPlayer))
            .ifPresent(p -> MAPacketHandler.network.sendToTrackingEntityAndSelf(sendingPlayer, new CloudstepJumpMessage(sendingPlayer.getId())));
    }

    public static void sendProgressionSyncMessage(ServerPlayer player) {
        Opt.of(PlayerProgressionProvider.get(player))
            .ifPresent(p -> MAPacketHandler.network.sendToPlayer(player, ProgressionSyncMessageToClient.fromCapability(p)));
    }

    public static void sendRoteSyncMessage(ServerPlayer player) {
        Opt.of(PlayerRoteSpellsProvider.get(player))
            .ifPresent(r -> MAPacketHandler.network.sendToPlayer(player, RoteProgressSyncMessageToClient.fromCapability(r)));
    }

    public static void sendInscriptionTableCraftingUpdate(InscriptionTableTile te) {
        ServerLevel world = (ServerLevel)te.getLevel();
        BlockPos pos = te.getBlockPos();
        MAPacketHandler.network.sendToTrackingChunk(world, new ChunkPos(pos), InscriptionTableCraftingUpdateMessage.fromInscriptionTable(te));
    }

    public static void sendRitualReagentData(CompoundTag ritualReagentData, int entityID, ServerLevel world, BlockPos pos) {
        MAPacketHandler.network.sendToTrackingChunk(world, new ChunkPos(pos), new SetRitualCollectedReagentsMessage(ritualReagentData, entityID));
    }

    public static void sendParticleSpawn(
        double x, double y, double z, double vX, double vY, double vZ, int color, float radius, ResourceKey<Level> dimension, MAParticleType type
    ) {
        SpawnParticleMessage msg = new SpawnParticleMessage(x, y, z, vX, vY, vZ, color, BuiltInRegistries.PARTICLE_TYPE.getKey(type));
        ServerLevel _sl = ServerLifecycleHooks.getCurrentServer().getLevel(dimension);
        if (_sl != null) {
            MAPacketHandler.network.sendToNear(_sl, new Vec3(x, y, z), radius, msg);
        }
    }

    public static void sendParticleEffect(
        ResourceKey<Level> dimension, float radius, double x, double y, double z, SpawnParticleEffectMessage.ParticleTypes type
    ) {
        sendParticleEffect(dimension, radius, x, y, z, type, null);
    }

    public static void sendParticleEffect(
        ResourceKey<Level> dimension, float radius, double x, double y, double z, SpawnParticleEffectMessage.ParticleTypes type, CompoundTag meta
    ) {
        SpawnParticleEffectMessage msg = new SpawnParticleEffectMessage(x, y, z, type, meta);
        ServerLevel _sl = ServerLifecycleHooks.getCurrentServer().getLevel(dimension);
        if (_sl != null) {
            MAPacketHandler.network.sendToNear(_sl, new Vec3(x, y, z), radius, msg);
        }
    }

    public static void sendSetLiftPosition(double x, double y, double z, ServerPlayer player) {
        SetLiftPositionMessage msg = new SetLiftPositionMessage(x, y, z);
        MAPacketHandler.network.sendToPlayer(player, msg);
    }

    public static void sendCantripTimerMessage(String id, int ticks, ServerPlayer player) {
        CantripCastingTimerMessage msg = new CantripCastingTimerMessage(id, ticks);
        MAPacketHandler.network.sendToPlayer(player, msg);
    }

    public static void sendWanderingWizardContainerMessage(
        int containerID, MerchantOffers offers, int level, int xp, boolean hasXPBar, boolean canRestock, boolean isFinal, ServerPlayer player
    ) {
        WanderingWizardInventoryMessage msg = new WanderingWizardInventoryMessage(containerID, offers, level, xp, hasXPBar, canRestock, isFinal);
        MAPacketHandler.network.sendToPlayer(player, msg);
    }

    public static void sendWellspringPowerNetworkSyncMessage(ResourceKey<Level> targetDimension, ServerPlayer player, boolean fullSync) {
        ServerLevel targetWorld = TeleportHelper.resolveRegistryKey((ServerLevel)player.level(), targetDimension);
        sendWellspringPowerNetworkSyncMessage(targetWorld, player, fullSync);
    }

    public static void sendWellspringPowerNetworkSyncMessage(ServerLevel world, ServerPlayer player, boolean fullSync) {
        MAPacketHandler.network.sendToPlayer(player, WellspringPowerNetworkSyncMessage.from(world, player, fullSync));
    }

    public static void sendWellspringSyncMessage(ServerLevel world, ServerPlayer player) {
        sendWellspringSyncMessage(world, player, 64);
    }

    public static void sendWellspringSyncMessage(ServerLevel world, ServerPlayer player, int radius) {
        CompoundTag nbt = new CompoundTag();
        Opt.of(WorldMagicProvider.get(world)).ifPresent(m -> {
            if (m.getWellspringRegistry().writeToNBT(nbt, player.blockPosition(), radius)) {
                MAPacketHandler.network.sendToPlayer(player, new WellspringSyncMessage(nbt));
            }
        });
    }

    public static void sendPlayerMindVisionMessage(ServerPlayer player, Entity entity) {
        MAPacketHandler.network.sendToPlayer(player, new MindVisionMessage(entity != null ? entity.getId() : -1));
    }

    public static void sendPlayerPosessionMessage(ServerPlayer player, Entity entity) {
        MAPacketHandler.network.sendToPlayer(player, new PossessionMessage(entity.getId()));
    }

    public static void sendExtendedItemStack(ServerPlayer player, int screenID, int stateID, int slotID, ItemStack stack) {
        MAPacketHandler.network.sendToPlayer(player, new ExtendedSlotContentsMessage(screenID, stateID, slotID, stack));
    }

    public static void sendExtendedInitialContainer(ServerPlayer player, int screenID, int stateID, NonNullList<ItemStack> items, ItemStack carried) {
        MAPacketHandler.network.sendToPlayer(player, new ExtendedSlotContainerContentsMessage(screenID, stateID, items, carried));
    }

    public static void sendAuraSyncMessage(ServerPlayer player) {
        MAPacketHandler.network.sendToTrackingEntity(player, AuraSyncMessageToClient.fromPlayer(player));
    }

    public static void sendAuraSyncMessage(ServerPlayer sendTo, ServerPlayer dataFor) {
        MAPacketHandler.network.sendToPlayer(sendTo, AuraSyncMessageToClient.fromPlayer(dataFor));
    }

    public static void sendAuraSyncMessage(ParticleEmitterTile tile) {
        if (tile.getLevel() instanceof ServerLevel _sl) {
            MAPacketHandler.network.sendToTrackingChunk(_sl, new ChunkPos(tile.getBlockPos()), AuraSyncMessageToClient.fromTile(tile));
        }
    }

    public static void sendLodestarLogicMessage(ServerPlayer sendTo, BlockPos pos, CompoundTag logic) {
        byte[] bytes = NBTUtilities.toBytes(logic);
        int numMessages = (int)Math.ceil(bytes.length / 30000.0F);

        for (int i = 0; i < numMessages; i++) {
            int startIndex = i * 30000;
            int bufferSize = Math.min(30000, bytes.length - startIndex);
            byte[] buf = new byte[bufferSize];
            System.arraycopy(bytes, startIndex, buf, 0, bufferSize);
            MAPacketHandler.network.sendToPlayer(sendTo, new LodestarLogicS2CMessage(pos, i, numMessages, bytes.length, buf));
        }
    }

    public static void sendGreaterInvisibilityDisabled(ServerPlayer disabledFor, int duration) {
        MAPacketHandler.network.sendToTrackingEntityAndSelf(
            disabledFor,
            new PlayerGreaterInvisibilityDisabledMessage(disabledFor.getId(), duration)
        );
    }

    public static void sendRenderWard(ServerLevel level, long... positions) {
        if (positions.length != 0) {
            MAPacketHandler.network.sendToTrackingChunk(
                level, new ChunkPos(BlockPos.of(positions[0])), new RenderWardMessage(positions)
            );
        }
    }

    public static void sendRenderWard(ServerPlayer sendTo, long... positions) {
        if (positions.length != 0) {
            MAPacketHandler.network.sendToPlayer(sendTo, new RenderWardMessage(positions));
        }
    }
}
