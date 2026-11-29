package com.mna.items.ritual;


import net.minecraft.world.item.Item;
import com.mna.ManaAndArtifice;
import com.mna.Registries;
import com.mna.api.capabilities.IPlayerMagic;
import com.mna.api.capabilities.IPlayerProgression;
import com.mna.api.items.TieredItem;
import com.mna.api.particles.MAParticleType;
import com.mna.api.particles.ParticleInit;
import com.mna.api.rituals.RitualBlockPos;
import com.mna.api.rituals.RitualEffect;
import com.mna.blocks.BlockInit;
import com.mna.blocks.ritual.ChalkRuneBlock;
import com.mna.capabilities.playerdata.magic.PlayerMagicProvider;
import com.mna.capabilities.playerdata.progression.PlayerProgressionProvider;
import com.mna.entities.EntityInit;
import com.mna.entities.rituals.Ritual;
import com.mna.recipes.rituals.RitualRecipe;
import com.mna.rituals.MatchedRitual;
import com.mna.rituals.contexts.RitualCheckContext;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import org.apache.commons.lang3.mutable.MutableBoolean;
import com.mna.port.capabilities.Opt;
import com.mna.port.capabilities.Opt;

public class PurifiedVinteumDust extends TieredItem {
    public PurifiedVinteumDust(Properties properties) {
        super(new Properties());
    }

    public InteractionResult useOn(UseOnContext context) {
        IPlayerMagic magic = Opt.of(PlayerMagicProvider.get(context.getPlayer())).orElse(null);
        IPlayerProgression progression = Opt.of(PlayerProgressionProvider.get(context.getPlayer())).orElse(null);
        if (!magic.isMagicUnlocked()) {
            return InteractionResult.FAIL;
        }

        if (!context.getLevel().isClientSide
            && context.getPlayer().isShiftKeyDown()
            && context.getLevel().getBlockState(context.getClickedPos()).getBlock() == BlockInit.CHALK_RUNE.get()) {
            this.commandRitualEntity(context, NonNullList.create());
            return InteractionResult.SUCCESS;
        }

        MatchedRitual ritualMatch = RitualRecipe.matchAnyInWorld(context.getClickedPos(), context.getLevel());
        if (ritualMatch != null) {
            if (context.getLevel().isClientSide) {
                this.spawnClientParticles(context);
            } else {
                RitualEffect matchedEffect = Registries.RitualEffect
                    .get()
                    .getValues()
                    .stream()
                    .filter(r -> r.matchRitual(ritualMatch.getRitual().getId()))
                    .findFirst()
                    .orElse(null);
                if (matchedEffect == null && !ritualMatch.getRitual().hasCommand()) {
                    context.getPlayer().sendSystemMessage(Component.translatable("mna:ritual-no-handler"));
                    return InteractionResult.FAIL;
                }

                if (ritualMatch.getRitual().getTier() > progression.getTier()) {
                    context.getPlayer().sendSystemMessage(Component.translatable("mna:ritual-start-tier-fail"));
                    return InteractionResult.FAIL;
                }

                if (matchedEffect != null && (!context.getPlayer().isCreative() || matchedEffect.applyStartCheckInCreative())) {
                    Component cantStartReason = matchedEffect.canRitualStart(
                        new RitualCheckContext(
                            context.getPlayer(), (ServerLevel)context.getLevel(), ritualMatch.getRitual(), context.getClickedPos(), this.getRitualAbove(context)
                        )
                    );
                    if (cantStartReason != null) {
                        context.getPlayer().sendSystemMessage(cantStartReason);
                        return InteractionResult.FAIL;
                    }
                }

                this.updateBlockStates(context, ritualMatch.getPositions(), true);
                PurifiedVinteumDust.RitualInteractResult result = this.commandRitualEntity(context, ritualMatch.getPositions());
                if (result == PurifiedVinteumDust.RitualInteractResult.SPAWN) {
                    this.spawnRitualEntity(context, ritualMatch.getRitual(), ritualMatch.getPositions());
                } else if (result == PurifiedVinteumDust.RitualInteractResult.STARTED && !context.getPlayer().isShiftKeyDown()) {
                    context.getItemInHand().shrink(1);
                }
            }
        }

        return InteractionResult.SUCCESS;
    }

    private void spawnClientParticles(UseOnContext context) {
        for (int i = 0; i < 50; i++) {
            context.getLevel()
                .addParticle(
                    new MAParticleType(ParticleInit.SPARKLE_RANDOM.get()),
                    context.getClickedPos().getX() + context.getLevel().getRandom().nextFloat() * 10.0F - 5.0F,
                    context.getClickedPos().getY() + context.getLevel().getRandom().nextFloat(),
                    context.getClickedPos().getZ() + context.getLevel().getRandom().nextFloat() * 10.0F - 5.0F,
                    0.0,
                    0.0,
                    0.0
                );
        }
    }

    void updateBlockStates(UseOnContext context, NonNullList<RitualBlockPos> matchedPositions, boolean activated) {
        for (RitualBlockPos position : matchedPositions) {
            BlockState state = context.getLevel().getBlockState(position.getBlockPos());
            BlockState newState = (BlockState)state.setValue(ChalkRuneBlock.ACTIVATED, activated);
            context.getLevel().setBlockAndUpdate(position.getBlockPos(), newState);
            context.getLevel().sendBlockUpdated(position.getBlockPos(), state, newState, 2);
        }
    }

    private Ritual getRitualAbove(UseOnContext context) {
        List<Entity> entities = context.getLevel()
            .getEntities(context.getPlayer(), new AABB(context.getClickedPos()).inflate(2.0), e -> e.getType() == EntityInit.RITUAL_ENTITY.get());
        Entity ritualEntity = null;
        if (entities != null && entities.size() == 1) {
            ritualEntity = entities.get(0);
            if (ritualEntity instanceof Ritual) {
                return (Ritual)ritualEntity;
            }
        }

        return null;
    }

    PurifiedVinteumDust.RitualInteractResult commandRitualEntity(UseOnContext context, NonNullList<RitualBlockPos> matchedPositions) {
        Ritual ritualEntity = this.getRitualAbove(context);
        if (ritualEntity != null) {
            if (context.getPlayer().isCrouching()) {
                if (ritualEntity.cancelRitual()) {
                    return PurifiedVinteumDust.RitualInteractResult.CANCELED;
                }
            } else if (ritualEntity.confirmRitualReagents()) {
                return PurifiedVinteumDust.RitualInteractResult.STARTED;
            }

            return PurifiedVinteumDust.RitualInteractResult.NO_ACTION;
        } else {
            return PurifiedVinteumDust.RitualInteractResult.SPAWN;
        }
    }

    boolean spawnRitualEntity(UseOnContext context, RitualRecipe ritual, NonNullList<RitualBlockPos> matchedPositions) {
        if (context.getPlayer() == null) {
            ManaAndArtifice.LOGGER
                .error(
                    "Received a null player reference when trying to spawn a ritual.  This shouln't happen and something has messed with vanilla code!  Aborting."
                );
            return false;
        } else if (context.getPlayer().getUUID() == null) {
            ManaAndArtifice.LOGGER.error("Unable to resolve UUID for a player.  This shouln't happen and something has messed with vanilla code!  Aborting.");
            return false;
        } else {
            MutableBoolean success = new MutableBoolean(false);
            Opt.of(PlayerProgressionProvider.get(context.getPlayer())).ifPresent(p -> {
                float speed = Math.max(1.0F - 0.2F * (p.getTier() - ritual.getTier()), 0.2F);
                Ritual ritualEntity = new Ritual(EntityInit.RITUAL_ENTITY.get(), context.getLevel());
                BlockPos ritualSpawnPos = context.getClickedPos();
                ritualEntity.setPos(ritualSpawnPos.getX() + 0.5F, ritualSpawnPos.getY(), ritualSpawnPos.getZ() + 0.5F);
                ritualEntity.setRitualBlockLocations(matchedPositions);
                ritualEntity.setRitualName(ritual.getId());
                ritualEntity.setSpeed(speed);
                ritualEntity.setCasterUUID(context.getPlayer().getUUID());
                context.getLevel().addFreshEntity(ritualEntity);
                success.setTrue();
            });
            return success.getValue();
        }
    }

    enum RitualInteractResult {
        SPAWN,
        UPDATED,
        STARTED,
        CANCELED,
        NO_ACTION;
    }
}
