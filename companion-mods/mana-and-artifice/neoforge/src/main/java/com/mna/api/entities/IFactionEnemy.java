package com.mna.api.entities;

import com.mna.api.ManaAndArtificeMod;
import com.mna.api.capabilities.IChunkMagic;
import com.mna.api.capabilities.IPlayerProgression;
import com.mna.api.config.GeneralConfigValues;
import com.mna.api.faction.IFaction;
import com.mna.capabilities.chunkdata.ChunkMagicProvider;
import java.util.HashMap;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.Entity.RemovalReason;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.chunk.LevelChunk;
import org.apache.commons.lang3.mutable.MutableBoolean;
import org.apache.commons.lang3.mutable.MutableInt;
import com.mna.port.capabilities.Opt;

public interface IFactionEnemy<T extends LivingEntity> {
    void setRaidTarget(Player var1);

    @Nullable
    Player getRaidTarget();

    IFaction getFaction();

    default void setDamageResists(String typeID, int level) {
        this.getDamageResists().put(typeID, level);
    }

    HashMap<String, Integer> getDamageResists();

    int getTier();

    void setTier(int var1);

    default int getTierMax() {
        return 3;
    }

    default void raidTargetDespawn() {
        if (this.getRaidTarget() != null) {
            if (!this.getRaidTarget().isAlive()) {
                this.onDespawnDueToTargetDeath();
                ((LivingEntity)this).remove(RemovalReason.DISCARDED);
            } else if (this.getRaidTarget().distanceToSqr((Entity)this) > 4096.0) {
                this.onDespawnDueToDistance();
                ((LivingEntity)this).remove(RemovalReason.DISCARDED);
            }
        }
    }

    default boolean factionTargetPlayerPredicate(LivingEntity potentialTarget) {
        if (!(potentialTarget instanceof Player)) {
            return false;
        }

        IPlayerProgression progression = (IPlayerProgression)com.mna.port.capabilities.Opt.of(potentialTarget.getData(ManaAndArtificeMod.getProgressionCapability())).orElse(null);
        return progression == null
            ? false
            : potentialTarget.isAlive()
                && progression.getAlliedFaction() != null
                && progression.getAlliedFaction().getEnemyFactions().contains(this.getFaction());
    }

    default boolean factionTargetHelpPredicate(LivingEntity potentialTarget) {
        if (!(potentialTarget instanceof Mob mob)) {
            return false;
        } else if (mob instanceof IFactionEnemy && ((IFactionEnemy)mob).getFaction() == this.getFaction()) {
            return false;
        } else if (mob.isAlive() && mob.getTarget() instanceof Player) {
            MutableBoolean isFaction = new MutableBoolean(false);
            com.mna.port.capabilities.Opt.of(((Player)mob.getTarget()).getData(ManaAndArtificeMod.getProgressionCapability())).ifPresent(p -> {
                IFaction myFaction = this.getFaction();
                IFaction playerFaction = p.getAlliedFaction();
                if (myFaction != null && playerFaction != null && myFaction.isAlliedTo(playerFaction)) {
                    isFaction.setTrue();
                }
            });
            return isFaction.booleanValue();
        } else {
            return false;
        }
    }

    default void writeFactionData(CompoundTag nbt) {
        CompoundTag factionData = new CompoundTag();
        factionData.putInt("tier", this.getTier());
        nbt.put("faction_data", factionData);
    }

    default void readFactionData(CompoundTag nbt) {
        if (nbt.contains("faction_data")) {
            CompoundTag factionData = nbt.getCompound("faction_data");
            if (factionData.contains("tier")) {
                this.setTier(factionData.getInt("tier"));
            }
        }
    }

    default void onKilled(DamageSource source) {
        if (source.getEntity() instanceof Player) {
            com.mna.port.capabilities.Opt.of(((Player)source.getEntity()).getData(ManaAndArtificeMod.getProgressionCapability()))
                .ifPresent(p -> p.getFactionDifficultyStats(this.getFaction()).onFactionMobKilled(source));
        }
    }

    default void onDespawnDueToDistance() {
        if (this.getRaidTarget() != null) {
            com.mna.port.capabilities.Opt.of(this.getRaidTarget().getData(ManaAndArtificeMod.getProgressionCapability()))
                .ifPresent(p -> p.getFactionDifficultyStats(this.getFaction()).onFactionMobDespawnDueToDistance());
        }
    }

    default void onDespawnDueToTargetDeath() {
        if (this.getRaidTarget() != null) {
            com.mna.port.capabilities.Opt.of(this.getRaidTarget().getData(ManaAndArtificeMod.getProgressionCapability()))
                .ifPresent(p -> p.getFactionDifficultyStats(this.getFaction()).onFactionKilledPlayer());
        }
    }

    default float applyDamageResists(DamageSource source, float amount) {
        return amount - amount * (this.getDamageResists().getOrDefault(source.getMsgId(), 0).intValue() * 0.2F);
    }

    default void applyInitialSpawnTier(LevelAccessor world) {
        MutableInt enemyTiers = new MutableInt(0);
        world.players().forEach(player -> com.mna.port.capabilities.Opt.of(player.getData(ManaAndArtificeMod.getProgressionCapability())).ifPresent(p -> {
            if (player.distanceToSqr((LivingEntity)this) < 4096.0) {
                enemyTiers.add(p.getTier());
            }
        }));
        float tierTotal = enemyTiers.getValue().intValue();
        double[] weights = new double[]{
            this.getTierWeight(tierTotal, 0.0F, 8.0F),
            this.getTierWeight(tierTotal, 3.0F, 4.0F),
            tierTotal <= 10.0F ? this.getTierWeight(tierTotal, 6.0F, 8.0F) : 1.0
        };
        double totalWeight = 0.0;

        for (int i = 0; i < weights.length; i++) {
            totalWeight += weights[i];
        }

        int tier = 0;
        double r = Math.random() * totalWeight;

        while (tier < weights.length - 1) {
            r -= weights[tier];
            if (r <= 0.0) {
                break;
            }

            tier++;
        }

        int difficultyOrdinal = world.getDifficulty().ordinal();
        if (tier > difficultyOrdinal - 1) {
            tier = Math.max(difficultyOrdinal - 1, 0);
        }

        if (tier > 2) {
            tier = 2;
        }

        if (tier < 0) {
            tier = 0;
        }

        this.setTier(tier);
    }

    default double getTierWeight(float x, float shift, float steepness) {
        return Math.pow(Math.E, -1.0 * (Math.pow(x - shift, 2.0) / steepness));
    }

    static boolean checkMonsterSpawnRules(
        EntityType<? extends Monster> pType, ServerLevelAccessor pLevel, MobSpawnType pSpawnType, BlockPos pPos, RandomSource pRandom
    ) {
        return !canMnASpawn(pLevel, pPos)
            ? false
            : pLevel.getDifficulty() != Difficulty.PEACEFUL
                && Monster.isDarkEnoughToSpawn(pLevel, pPos, pRandom)
                && Monster.checkMobSpawnRules(pType, pLevel, pSpawnType, pPos, pRandom);
    }

    static boolean canMnASpawn(LevelAccessor world, BlockPos pos) {
        return canMnASpawn(world, pos, false);
    }

    static boolean canMnASpawn(LevelAccessor world, BlockPos pos, boolean ignoreConfig) {
        if (!ignoreConfig && !GeneralConfigValues.ChunkMagicRequiredForSpawns) {
            return true;
        }

        if (world.isAreaLoaded(pos, 1) && world.getChunk(pos) instanceof LevelChunk levelChunk) {
            IChunkMagic chunkMagic = Opt.of(ChunkMagicProvider.get(levelChunk)).orElse(null);
            if (chunkMagic != null && chunkMagic.getResidualMagic() > 0.0F) {
                return true;
            }
        }

        return false;
    }
}
