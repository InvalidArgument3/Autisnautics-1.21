package com.murllo.beacon.mixin;

import com.google.common.collect.ImmutableList;
import com.google.common.collect.Lists;
import com.murllo.beacon.BeaconOptics;
import com.murllo.beacon.BeaconRegionData;
import com.murllo.beacon.BeaconRetainedData;
import com.murllo.beacon.BeaconRules;
import com.murllo.beacon.BeaconVisualStyle;
import com.murllo.beacon.BeaconWarpRules;
import com.murllo.beacon.MurlloBeaconEntityAccess;
import com.murllo.beacon.api.BeaconHooks;
import com.murllo.beacon.network.BeaconActivateSoundPayload;
import com.murllo.beacon.network.OpenBeaconStylePayload;
import net.neoforged.neoforge.network.PacketDistributor;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FastColor;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BeaconBeamBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BeaconBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

@Mixin(BeaconBlockEntity.class)
public abstract class BeaconBlockEntityMixin extends BlockEntity implements MurlloBeaconEntityAccess {
    @Shadow
    List<BeaconBlockEntity.BeaconBeamSection> beamSections;
    @Shadow
    private List<BeaconBlockEntity.BeaconBeamSection> checkingBeamSections;
    @Shadow
    int levels;
    @Shadow
    private int lastCheckY;
    @Shadow
    @Nullable
    Holder<MobEffect> primaryPower;
    @Shadow
    @Nullable
    Holder<MobEffect> secondaryPower;

    @Unique
    private boolean murllo$activated = false;
    @Unique
    private boolean murllo$paused = false;
    @Unique
    private int murllo$amplifier = 0;
    @Unique
    private int murllo$activeRadius = 0;
    @Unique
    private int murllo$ironCount = 0;
    @Unique
    private int murllo$goldCount = 0;
    @Unique
    private int murllo$emeraldCount = 0;
    @Unique
    private int murllo$diamondCount = 0;
    @Unique
    private int murllo$netheriteCount = 0;
    @Unique
    private int murllo$moddedCount = 0;
    @Unique
    private int murllo$snapshotLevels = 0;
    @Unique
    private int murllo$effectiveLevels = 0;
    @Unique
    private int[] murllo$snapshotBlocks = new int[0];
    @Unique
    private BeaconVisualStyle murllo$visualStyle = BeaconVisualStyle.DEFAULT;
    @Unique
    private String murllo$waypointName = "";
    @Unique
    private boolean murllo$dimensionalUnlocked = false;
    @Unique
    private int murllo$paidTier = 0;
    @Unique
    @Nullable
    private Holder<MobEffect> murllo$retainedEffect = null;
    @Unique
    private int murllo$retainedAmplifier = 0;
    @Unique
    private boolean murllo$tryAutoReactivate = false;

    @Unique
    private final ContainerData murllo$extraData = new ContainerData() {
        @Override
        public int get(int index) {
            return switch (index) {
                case 0 -> murllo$amplifier;
                case 1 -> murllo$activated ? 1 : 0;
                case 2 -> murllo$paused ? 1 : 0;
                case 3 -> murllo$ironCount;
                case 4 -> murllo$goldCount;
                case 5 -> murllo$emeraldCount;
                case 6 -> murllo$diamondCount;
                case 7 -> murllo$netheriteCount;
                case 8 -> murllo$moddedCount;
                case 9 -> murllo$dimensionalUnlocked ? 1 : 0;
                case 10 -> murllo$paidTier;
                default -> 0;
            };
        }

        @Override
        public void set(int index, int value) {
            switch (index) {
                case 0 -> murllo$amplifier = value;
                case 1 -> murllo$activated = value != 0;
                case 2 -> murllo$paused = value != 0;
                case 3 -> murllo$ironCount = value;
                case 4 -> murllo$goldCount = value;
                case 5 -> murllo$emeraldCount = value;
                case 6 -> murllo$diamondCount = value;
                case 7 -> murllo$netheriteCount = value;
                case 8 -> murllo$moddedCount = value;
                case 9 -> murllo$dimensionalUnlocked = value != 0;
                case 10 -> murllo$paidTier = Math.clamp(value, 0, BeaconRules.MAX_PYRAMID_LEVELS);
                default -> {}
            }
        }

        @Override
        public int getCount() {
            return 11;
        }
    };

    @Shadow
    public static void playSound(Level level, BlockPos worldPosition, SoundEvent event) {
        throw new AssertionError();
    }

    protected BeaconBlockEntityMixin(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override
    public ContainerData murllo$getExtraData() {
        return this.murllo$extraData;
    }

    @Unique
    private int murllo$resolvedEffectiveLevels() {
        return Math.max(1, this.murllo$effectiveLevels > 0 ? this.murllo$effectiveLevels : this.murllo$snapshotLevels);
    }

    @Override
    public void murllo$scanCurrentPyramid() {
        if (this.level == null) {
            return;
        }
        PyramidScan scan = murllo$scanPyramid(this.level, this.worldPosition);
        this.levels = scan.effectiveLevels();
        this.murllo$ironCount = scan.iron();
        this.murllo$goldCount = scan.gold();
        this.murllo$emeraldCount = scan.emerald();
        this.murllo$diamondCount = scan.diamond();
        this.murllo$netheriteCount = scan.netherite();
        this.murllo$moddedCount = scan.modded();
    }

    @Override
    public boolean murllo$isBeamActive() {
        return this.murllo$activated && this.primaryPower != null;
    }

    @Override
    public BeaconVisualStyle murllo$getVisualStyle() {
        return this.murllo$visualStyle != null ? this.murllo$visualStyle : BeaconVisualStyle.DEFAULT;
    }

    @Override
    public boolean murllo$setVisualStyle(ServerLevel serverLevel, BeaconVisualStyle style, boolean replayIgnition) {
        BeaconVisualStyle validated = style != null ? style.validated() : BeaconVisualStyle.DEFAULT;
        boolean changed = !validated.equals(this.murllo$visualStyle);
        this.murllo$visualStyle = validated;
        if (changed) {
            this.setChanged();
            serverLevel.sendBlockUpdated(this.worldPosition, this.getBlockState(), this.getBlockState(), 3);
        }
        if (this.murllo$activated && this.primaryPower != null) {
            BeaconRegionData.get(serverLevel).updateVisualStyle(serverLevel, this.worldPosition, validated, replayIgnition);
        }
        return true;
    }

    @Override
    public String murllo$getWaypointName() {
        return this.murllo$waypointName != null ? this.murllo$waypointName : "";
    }

    @Override
    public void murllo$setWaypointName(ServerLevel serverLevel, String name) {
        String clean = BeaconWarpRules.sanitizeName(name);
        if (!clean.equals(this.murllo$waypointName)) {
            this.murllo$waypointName = clean;
            this.setChanged();
            serverLevel.sendBlockUpdated(this.worldPosition, this.getBlockState(), this.getBlockState(), 3);
        }
        if (this.murllo$activated && this.primaryPower != null) {
            BeaconRegionData.get(serverLevel).updateWaypointName(serverLevel, this.worldPosition, clean);
        }
    }

    @Override
    public boolean murllo$isDimensionalUnlocked() {
        return this.murllo$dimensionalUnlocked;
    }

    @Override
    public int murllo$getPaidTier() {
        return this.murllo$paidTier;
    }

    @Override
    public BeaconRetainedData.Data murllo$toRetainedData() {
        Holder<MobEffect> eff = this.primaryPower != null ? this.primaryPower : this.murllo$retainedEffect;
        int amp = this.primaryPower != null ? this.murllo$amplifier : this.murllo$retainedAmplifier;
        ResourceLocation effId = eff != null ? eff.unwrapKey().map(ResourceKey::location).orElse(null) : null;
        int tier = this.murllo$paidTier;
        if (tier <= 0 && this.murllo$activated && eff != null) {
            int req = BeaconRules.getRequiredTier(eff, amp);
            if (req >= 1 && req <= BeaconRules.MAX_PYRAMID_LEVELS) {
                tier = req;
            }
        }
        return new BeaconRetainedData.Data(
            tier, effId, amp, this.murllo$dimensionalUnlocked,
            this.murllo$getWaypointName(), this.murllo$getVisualStyle()
        );
    }

    @Unique
    private void murllo$applyRetainedData(BeaconRetainedData.Data data) {
        if (data == null || data.isEmpty()) {
            return;
        }
        this.murllo$paidTier = Math.max(this.murllo$paidTier, data.paidTier());
        Holder<MobEffect> resolved = data.resolveEffect();
        if (resolved != null) {
            this.murllo$retainedEffect = resolved;
            this.murllo$retainedAmplifier = data.amplifier();
            if (this.murllo$paidTier <= 0) {
                int req = BeaconRules.getRequiredTier(resolved, data.amplifier());
                if (req >= 1 && req <= BeaconRules.MAX_PYRAMID_LEVELS) {
                    this.murllo$paidTier = req;
                }
            }
        }
        if (data.dimensionalUnlocked()) {
            this.murllo$dimensionalUnlocked = true;
        }
        if (!data.waypointName().isEmpty()) {
            this.murllo$waypointName = data.waypointName();
        }
        if (data.visualStyle().customized()) {
            this.murllo$visualStyle = data.visualStyle();
        }
        if (this.murllo$retainedEffect != null && this.murllo$paidTier > 0) {
            this.murllo$tryAutoReactivate = true;
        }
        this.setChanged();
    }

    @Override
    public boolean murllo$unlockDimensionalRift(ServerLevel serverLevel) {
        if (this.murllo$dimensionalUnlocked) {
            return false;
        }
        this.murllo$dimensionalUnlocked = true;
        this.lastCheckY = serverLevel.getMinBuildHeight() - 1;
        this.setChanged();
        serverLevel.sendBlockUpdated(this.worldPosition, this.getBlockState(), this.getBlockState(), 3);
        if (this.murllo$activated && this.primaryPower != null) {
            BeaconOptics.Column column = BeaconOptics.scan(serverLevel, this.worldPosition, true);
            BeaconRegionData.get(serverLevel).putBeacon(
                serverLevel,
                this.worldPosition,
                this.murllo$activeRadius,
                BeaconRules.durationTicks(this.murllo$activeRadius),
                this.primaryPower,
                this.murllo$amplifier,
                column,
                this.murllo$resolvedEffectiveLevels(),
                this.murllo$paused,
                false,
                this.murllo$getVisualStyle(),
                this.murllo$getWaypointName(),
                true
            );
        }
        return true;
    }

    @Override
    public boolean murllo$tryActivate(ServerLevel serverLevel, Holder<MobEffect> effect, int amplifier, int requiredTier) {
        if (effect == null || !BeaconRules.isEffectValid(effect, amplifier, BeaconRules.MAX_PYRAMID_LEVELS)) {
            return false;
        }
        PyramidScan scan = murllo$scanPyramid(serverLevel, this.worldPosition);
        this.levels = scan.effectiveLevels();
        this.murllo$ironCount = scan.iron();
        this.murllo$goldCount = scan.gold();
        this.murllo$emeraldCount = scan.emerald();
        this.murllo$diamondCount = scan.diamond();
        this.murllo$netheriteCount = scan.netherite();
        this.murllo$moddedCount = scan.modded();
        if (scan.effectiveLevels() < requiredTier || scan.physicalLayers() <= 0
            || !BeaconOptics.hasSkyOrRiftClearance(serverLevel, this.worldPosition, this.murllo$dimensionalUnlocked)) {
            return false;
        }
        BeaconRegionData regionData = BeaconRegionData.get(serverLevel);
        if (regionData.hasNearbyActiveBeacon(serverLevel, this.worldPosition, scan.effectiveLevels())) {
            return false;
        }
        Holder<MobEffect> oldPower = this.primaryPower;
        if (oldPower != null && !BeaconRules.sameEffect(oldPower, effect)) {
            regionData.clearRenegaded(this.worldPosition);
        }
        this.murllo$snapshotLevels = scan.physicalLayers();
        this.murllo$effectiveLevels = scan.effectiveLevels();
        this.murllo$snapshotBlocks = scan.blocks();
        this.murllo$activeRadius = scan.radius();
        this.primaryPower = effect;
        this.secondaryPower = null;
        this.murllo$amplifier = amplifier;
        this.murllo$paidTier = Math.max(this.murllo$paidTier, Math.clamp(requiredTier, 1, BeaconRules.MAX_PYRAMID_LEVELS));
        this.murllo$retainedEffect = effect;
        this.murllo$retainedAmplifier = amplifier;
        this.murllo$tryAutoReactivate = false;
        this.murllo$activated = true;
        this.murllo$paused = false;
        BeaconOptics.Column column = BeaconOptics.scan(serverLevel, this.worldPosition, this.murllo$dimensionalUnlocked);
        regionData.putBeacon(
            serverLevel,
            this.worldPosition,
            this.murllo$activeRadius,
            BeaconRules.durationTicks(this.murllo$activeRadius),
            effect,
            amplifier,
            column,
            this.murllo$effectiveLevels,
            false,
            true,
            this.murllo$getVisualStyle(),
            this.murllo$getWaypointName(),
            this.murllo$dimensionalUnlocked
        );
        regionData.applyEffectsToPlayers(serverLevel);
        BeaconRegionData.broadcastSound(serverLevel, this.worldPosition, this.murllo$activeRadius, BeaconActivateSoundPayload.SOUND_ACTIVATE);
        playSound(serverLevel, this.worldPosition, SoundEvents.BEACON_POWER_SELECT);
        this.setChanged();
        serverLevel.sendBlockUpdated(this.worldPosition, this.getBlockState(), this.getBlockState(), 3);
        return true;
    }

    @Override
    public boolean murllo$togglePause(ServerLevel serverLevel) {
        if (!this.murllo$activated || this.primaryPower == null) {
            return false;
        }
        boolean skyBlocked = !BeaconOptics.hasSkyOrRiftClearance(serverLevel, this.worldPosition, this.murllo$dimensionalUnlocked);
        boolean pyramidChanged = !this.murllo$matchesSnapshot(serverLevel, this.worldPosition);
        if (skyBlocked || pyramidChanged) {
            this.murllo$deactivate(serverLevel);
            return false;
        }
        BeaconRegionData regionData = BeaconRegionData.get(serverLevel);
        BeaconOptics.Column column = BeaconOptics.scan(serverLevel, this.worldPosition, this.murllo$dimensionalUnlocked);
        if (!this.murllo$paused) {
            this.murllo$paused = true;
            regionData.putBeacon(
                serverLevel, this.worldPosition, this.murllo$activeRadius,
                BeaconRules.durationTicks(this.murllo$activeRadius),
                this.primaryPower, this.murllo$amplifier, column,
                this.murllo$resolvedEffectiveLevels(), true, false, this.murllo$getVisualStyle(),
                this.murllo$getWaypointName(), this.murllo$dimensionalUnlocked
            );
            this.murllo$clearEffectFromPlayers(serverLevel, this.primaryPower, this.murllo$amplifier);
            regionData.applyEffectsToPlayers(serverLevel);
            BeaconRegionData.broadcastSound(serverLevel, this.worldPosition, this.murllo$activeRadius, BeaconActivateSoundPayload.SOUND_DEACTIVATE);
        } else {
            if (regionData.hasNearbyActiveBeacon(serverLevel, this.worldPosition, this.murllo$resolvedEffectiveLevels())) {
                return false;
            }
            this.murllo$paused = false;
            regionData.putBeacon(
                serverLevel, this.worldPosition, this.murllo$activeRadius,
                BeaconRules.durationTicks(this.murllo$activeRadius),
                this.primaryPower, this.murllo$amplifier, column,
                this.murllo$resolvedEffectiveLevels(), false, false, this.murllo$getVisualStyle(),
                this.murllo$getWaypointName(), this.murllo$dimensionalUnlocked
            );
            regionData.applyEffectsToPlayers(serverLevel);
            BeaconRegionData.broadcastSound(serverLevel, this.worldPosition, this.murllo$activeRadius, BeaconActivateSoundPayload.SOUND_ACTIVATE);
        }
        this.setChanged();
        serverLevel.sendBlockUpdated(this.worldPosition, this.getBlockState(), this.getBlockState(), 3);
        return true;
    }

    @Unique
    private void murllo$clearEffectFromPlayers(ServerLevel serverLevel, @Nullable Holder<MobEffect> effect, int amplifier) {
        if (effect == null) return;
        for (ServerPlayer player : serverLevel.players()) {
            MobEffectInstance inst = player.getEffect(effect);
            if (inst != null && inst.isAmbient() && inst.getAmplifier() == amplifier) {
                player.removeEffect(effect);
            }
        }
    }

    @Unique
    private void murllo$deactivate(ServerLevel serverLevel) {
        Holder<MobEffect> oldPower = this.primaryPower;
        int oldAmplifier = this.murllo$amplifier;
        if (oldPower != null) {
            this.murllo$retainedEffect = oldPower;
            this.murllo$retainedAmplifier = oldAmplifier;
            int req = BeaconRules.getRequiredTier(oldPower, oldAmplifier);
            if (req >= 1 && req <= BeaconRules.MAX_PYRAMID_LEVELS) {
                this.murllo$paidTier = Math.max(this.murllo$paidTier, req);
            }
        }
        this.murllo$tryAutoReactivate = (this.murllo$retainedEffect != null && this.murllo$paidTier > 0);
        this.murllo$activated = false;
        this.murllo$paused = false;
        this.primaryPower = null;
        this.secondaryPower = null;
        this.murllo$amplifier = 0;
        this.murllo$activeRadius = 0;
        this.murllo$snapshotLevels = 0;
        this.murllo$effectiveLevels = 0;
        this.murllo$snapshotBlocks = new int[0];
        BeaconRegionData regionData = BeaconRegionData.get(serverLevel);
        regionData.removeBeacon(serverLevel, this.worldPosition);
        regionData.clearRenegaded(this.worldPosition);
        this.murllo$clearEffectFromPlayers(serverLevel, oldPower, oldAmplifier);
        regionData.applyEffectsToPlayers(serverLevel);
        playSound(serverLevel, this.worldPosition, SoundEvents.BEACON_DEACTIVATE);
        this.setChanged();
        serverLevel.sendBlockUpdated(this.worldPosition, this.getBlockState(), this.getBlockState(), 3);
    }

    @Unique
    private static boolean murllo$arePyramidChunksLoaded(Level level, BlockPos pos, int levels) {
        if (levels <= 0) return true;
        BlockPos.MutableBlockPos corner = new BlockPos.MutableBlockPos();
        int x = pos.getX();
        int y = pos.getY();
        int z = pos.getZ();
        return level.isLoaded(corner.set(x - levels, y, z - levels))
            && level.isLoaded(corner.set(x + levels, y, z - levels))
            && level.isLoaded(corner.set(x - levels, y, z + levels))
            && level.isLoaded(corner.set(x + levels, y, z + levels));
    }

    @Unique
    private boolean murllo$matchesSnapshot(Level level, BlockPos pos) {
        if (this.murllo$snapshotLevels <= 0 || this.murllo$snapshotBlocks.length == 0) return false;
        if (!murllo$arePyramidChunksLoaded(level, pos, this.murllo$snapshotLevels)) return true;
        int x = pos.getX();
        int y = pos.getY();
        int z = pos.getZ();
        int index = 0;
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        for (int step = 1; step <= this.murllo$snapshotLevels; step++) {
            int ly = y - step;
            if (ly < level.getMinBuildHeight()) return false;
            for (int lx = x - step; lx <= x + step; lx++) {
                for (int lz = z - step; lz <= z + step; lz++) {
                    if (index >= this.murllo$snapshotBlocks.length) return false;
                    cursor.set(lx, ly, lz);
                    if (BeaconRules.getBlockId(level.getBlockState(cursor)) != this.murllo$snapshotBlocks[index]) {
                        return false;
                    }
                    index++;
                }
            }
        }
        return index == this.murllo$snapshotBlocks.length;
    }

    @Unique
    private static boolean murllo$hasClearSky(Level level, BlockPos pos) {
        Boolean gridResult = BeaconHooks.hasGridLocalClearSky(level, pos);
        if (gridResult != null) return gridResult;
        int x = pos.getX();
        int z = pos.getZ();
        int maxY = level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z);
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        for (int cy = pos.getY() + 1; cy <= maxY; cy++) {
            cursor.set(x, cy, z);
            BlockState state = level.getBlockState(cursor);
            if (state.is(Blocks.TINTED_GLASS) || state.getBlock() instanceof BeaconBeamBlock
                || state.getBeaconColorMultiplier(level, cursor, pos) != null
                || state.getLightBlock(level, cursor) < 15
                || state.is(Blocks.BEDROCK)) {
                continue;
            }
            return false;
        }
        return true;
    }

    @Unique
    private static PyramidScan murllo$scanPyramid(Level level, BlockPos pos) {
        int x = pos.getX();
        int y = pos.getY();
        int z = pos.getZ();
        int validLevels = 0;
        int iron = 0, gold = 0, emerald = 0, diamond = 0, netherite = 0, modded = 0;
        double radius = 0.0;
        int[] buffer = new int[BeaconRules.MAX_PYRAMID_BLOCKS];
        int totalCount = 0;
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        for (int step = 1; step <= BeaconRules.MAX_PYRAMID_LEVELS; step++) {
            int ly = y - step;
            if (ly < level.getMinBuildHeight()) break;
            int layerSize = (2 * step + 1) * (2 * step + 1);
            int[] layerIds = new int[layerSize];
            int layerIdx = 0;
            int lIron = 0, lGold = 0, lEmerald = 0, lDiamond = 0, lNetherite = 0, lModded = 0;
            double lRadius = 0.0;
            boolean layerValid = true;
            for (int lx = x - step; lx <= x + step && layerValid; lx++) {
                for (int lz = z - step; lz <= z + step; lz++) {
                    cursor.set(lx, ly, lz);
                    if (!level.isLoaded(cursor)) {
                        layerValid = false;
                        break;
                    }
                    int id = BeaconRules.getBlockId(level.getBlockState(cursor));
                    if (id == 0) {
                        layerValid = false;
                        break;
                    }
                    layerIds[layerIdx++] = id;
                    lRadius += BeaconRules.getBlockWeight(id);
                    switch (id) {
                        case BeaconRules.BLOCK_IRON -> lIron++;
                        case BeaconRules.BLOCK_GOLD -> lGold++;
                        case BeaconRules.BLOCK_EMERALD -> lEmerald++;
                        case BeaconRules.BLOCK_DIAMOND -> lDiamond++;
                        case BeaconRules.BLOCK_NETHERITE -> lNetherite++;
                        case BeaconRules.BLOCK_MODDED -> lModded++;
                        default -> {}
                    }
                }
            }
            if (!layerValid) break;
            System.arraycopy(layerIds, 0, buffer, totalCount, layerSize);
            totalCount += layerSize;
            validLevels = step;
            iron += lIron;
            gold += lGold;
            emerald += lEmerald;
            diamond += lDiamond;
            netherite += lNetherite;
            modded += lModded;
            radius += lRadius;
        }
        int[] exactBlocks = new int[totalCount];
        System.arraycopy(buffer, 0, exactBlocks, 0, totalCount);
        int effectiveLevels = BeaconRules.calculateEffectiveLevels(
            validLevels, iron, gold, emerald, diamond, netherite, modded
        );
        int finalRadius = validLevels > 0
            ? BeaconRules.calculateRadius(effectiveLevels, iron, gold, emerald, diamond, netherite, modded)
            : 0;
        return new PyramidScan(validLevels, effectiveLevels, iron, gold, emerald, diamond, netherite, modded, finalRadius, exactBlocks);
    }

    @Inject(method = "tick", at = @At("HEAD"), cancellable = true)
    private static void murllo$tick(Level level, BlockPos pos, BlockState selfState, BeaconBlockEntity entity, CallbackInfo ci) {
        ci.cancel();
        BeaconBlockEntityMixin self = (BeaconBlockEntityMixin) (Object) entity;
        int x = pos.getX();
        int y = pos.getY();
        int z = pos.getZ();
        BlockPos checkPos;
        if (self.lastCheckY < y) {
            checkPos = pos;
            self.checkingBeamSections = Lists.newArrayList();
            self.lastCheckY = pos.getY() - 1;
        } else {
            checkPos = new BlockPos(x, self.lastCheckY + 1, z);
        }
        BeaconBlockEntity.BeaconBeamSection lastBeamSection = self.checkingBeamSections.isEmpty()
            ? null
            : self.checkingBeamSections.get(self.checkingBeamSections.size() - 1);
        int lastSetBlock = BeaconHooks.getMaxBeamScanY(level, pos);
        for (int i = 0; i < 10 && checkPos.getY() <= lastSetBlock; i++) {
            BlockState state = level.getBlockState(checkPos);
            Integer glassColorObj = state.getBeaconColorMultiplier(level, checkPos, pos);
            if (glassColorObj != null) {
                int color = glassColorObj;
                if (self.checkingBeamSections.size() <= 1) {
                    lastBeamSection = new BeaconBlockEntity.BeaconBeamSection(color);
                    self.checkingBeamSections.add(lastBeamSection);
                } else if (lastBeamSection != null) {
                    if (color == lastBeamSection.getColor()) {
                        ((BeaconBeamSectionAccessor) lastBeamSection).murllo$increaseHeight();
                    } else {
                        lastBeamSection = new BeaconBlockEntity.BeaconBeamSection(
                            FastColor.ARGB32.average(lastBeamSection.getColor(), color)
                        );
                        self.checkingBeamSections.add(lastBeamSection);
                    }
                }
            } else {
                boolean ceilingHit = BeaconOptics.isCeilingBlock(level, checkPos, pos, level.dimensionType().hasCeiling());
                if (lastBeamSection == null || ceilingHit) {
                    if (ceilingHit && self.murllo$dimensionalUnlocked
                        && (checkPos.getY() - y) >= BeaconOptics.MIN_RIFT_CLEARANCE
                        && lastBeamSection != null) {
                        self.lastCheckY = lastSetBlock;
                        break;
                    }
                    self.checkingBeamSections.clear();
                    self.lastCheckY = lastSetBlock;
                    break;
                }
                ((BeaconBeamSectionAccessor) lastBeamSection).murllo$increaseHeight();
            }
            checkPos = checkPos.above();
            self.lastCheckY++;
        }
        if (self.lastCheckY >= lastSetBlock) {
            self.lastCheckY = level.getMinBuildHeight() - 1;
            self.beamSections = self.checkingBeamSections;
        }
        if (level instanceof ServerLevel serverLevel && !self.murllo$activated && !self.murllo$paused
            && self.murllo$retainedEffect != null && self.murllo$paidTier > 0
            && (self.murllo$tryAutoReactivate || serverLevel.getGameTime() % 20L == 0L)) {
            self.murllo$tryAutoReactivate = false;
            int reqTier = BeaconRules.getRequiredTier(self.murllo$retainedEffect, self.murllo$retainedAmplifier);
            if (reqTier >= 1 && reqTier <= self.murllo$paidTier) {
                self.murllo$tryActivate(serverLevel, self.murllo$retainedEffect, self.murllo$retainedAmplifier, reqTier);
            }
            return;
        }
        if (level instanceof ServerLevel serverLevel && self.murllo$activated) {
            if (serverLevel.getGameTime() % 5L == 0L) {
                boolean skyBlocked = !BeaconOptics.hasSkyOrRiftClearance(serverLevel, pos, self.murllo$dimensionalUnlocked);
                boolean pyramidChanged = !self.murllo$matchesSnapshot(serverLevel, pos);
                if (skyBlocked || pyramidChanged) {
                    self.murllo$deactivate(serverLevel);
                    return;
                }
            }
            if (serverLevel.getGameTime() % 10L == 0L) {
                if (self.primaryPower != null) {
                    BeaconOptics.Column column = BeaconOptics.scan(serverLevel, pos, self.murllo$dimensionalUnlocked);
                    BeaconRegionData.get(serverLevel).putBeacon(
                        serverLevel,
                        pos,
                        self.murllo$activeRadius,
                        BeaconRules.durationTicks(self.murllo$activeRadius),
                        self.primaryPower,
                        self.murllo$amplifier,
                        column,
                        self.murllo$resolvedEffectiveLevels(),
                        self.murllo$paused,
                        false,
                        self.murllo$getVisualStyle(),
                        self.murllo$getWaypointName(),
                        self.murllo$dimensionalUnlocked
                    );
                }
                if (!self.murllo$paused && serverLevel.getGameTime() % 80L == 0L) {
                    playSound(serverLevel, pos, SoundEvents.BEACON_AMBIENT);
                }
            }
        }
    }

    @Inject(method = "getBeamSections", at = @At("HEAD"), cancellable = true)
    private void murllo$hideBeamWhenInactive(CallbackInfoReturnable<List<BeaconBlockEntity.BeaconBeamSection>> cir) {
        if (!this.murllo$activated) {
            cir.setReturnValue(ImmutableList.of());
        }
    }

    @Inject(method = "createMenu", at = @At("HEAD"))
    private void murllo$scanOnOpen(int containerId, Inventory inventory, Player player, CallbackInfoReturnable<AbstractContainerMenu> cir) {
        if (this.level instanceof ServerLevel serverLevel) {
            if (this.murllo$activated) {
                boolean skyBlocked = !BeaconOptics.hasSkyOrRiftClearance(serverLevel, this.worldPosition, this.murllo$dimensionalUnlocked);
                boolean pyramidChanged = !this.murllo$matchesSnapshot(serverLevel, this.worldPosition);
                if (skyBlocked || pyramidChanged) {
                    this.murllo$deactivate(serverLevel);
                }
            }
            this.murllo$scanCurrentPyramid();
            if (player instanceof ServerPlayer serverPlayer && serverPlayer.connection != null) {
                BeaconRegionData regionData = BeaconRegionData.get(serverLevel);
                regionData.markDiscovered(serverLevel, this.worldPosition, serverPlayer, false);
                PacketDistributor.sendToPlayer(
                    serverPlayer,
                    new OpenBeaconStylePayload(this.worldPosition.immutable(), this.murllo$getVisualStyle())
                );
                PacketDistributor.sendToPlayer(
                    serverPlayer,
                    regionData.createWarpTargetsPayload(
                        serverLevel, this.worldPosition, this.murllo$getWaypointName(),
                        this.murllo$dimensionalUnlocked, serverPlayer.getUUID()
                    )
                );
            }
        }
    }

    @Inject(method = "saveAdditional", at = @At("TAIL"))
    private void murllo$saveAdditional(CompoundTag tag, HolderLookup.Provider registries, CallbackInfo ci) {
        tag.putBoolean("murllo_activated", this.murllo$activated);
        tag.putBoolean("murllo_paused", this.murllo$paused);
        tag.putInt("murllo_amplifier", this.murllo$amplifier);
        tag.putInt("murllo_levels", this.levels);
        tag.putInt("murllo_active_radius", this.murllo$activeRadius);
        tag.putInt("murllo_iron", this.murllo$ironCount);
        tag.putInt("murllo_gold", this.murllo$goldCount);
        tag.putInt("murllo_emerald", this.murllo$emeraldCount);
        tag.putInt("murllo_diamond", this.murllo$diamondCount);
        tag.putInt("murllo_netherite", this.murllo$netheriteCount);
        tag.putInt("murllo_modded", this.murllo$moddedCount);
        tag.putInt("murllo_snapshot_levels", this.murllo$snapshotLevels);
        tag.putInt("murllo_effective_levels", this.murllo$effectiveLevels);
        tag.putIntArray("murllo_snapshot_blocks", this.murllo$snapshotBlocks);
        if (this.primaryPower != null) {
            this.primaryPower.unwrapKey().ifPresent(key -> tag.putString("murllo_effect", key.location().toString()));
        }
        if (this.murllo$visualStyle != null && this.murllo$visualStyle.customized()) {
            tag.put("murllo_visual_style", this.murllo$visualStyle.toTag());
        }
        if (this.murllo$waypointName != null && !this.murllo$waypointName.isEmpty()) {
            tag.putString("murllo_waypoint_name", this.murllo$waypointName);
        }
        if (this.murllo$dimensionalUnlocked) {
            tag.putBoolean("murllo_dimensional_unlocked", true);
        }
        if (this.murllo$paidTier > 0) {
            tag.putInt("murllo_paid_tier", this.murllo$paidTier);
        }
        if (this.murllo$retainedEffect != null) {
            this.murllo$retainedEffect.unwrapKey().ifPresent(key -> tag.putString("murllo_retained_effect", key.location().toString()));
            tag.putInt("murllo_retained_amplifier", this.murllo$retainedAmplifier);
        }
    }

    @Inject(method = "loadAdditional", at = @At("TAIL"))
    private void murllo$loadAdditional(CompoundTag tag, HolderLookup.Provider registries, CallbackInfo ci) {
        boolean prevDimensional = this.murllo$dimensionalUnlocked;
        this.murllo$activated = tag.getBoolean("murllo_activated");
        this.murllo$paused = this.murllo$activated && tag.getBoolean("murllo_paused");
        this.murllo$amplifier = tag.getInt("murllo_amplifier");
        this.levels = tag.getInt("murllo_levels");
        this.murllo$activeRadius = tag.getInt("murllo_active_radius");
        this.murllo$ironCount = tag.getInt("murllo_iron");
        this.murllo$goldCount = tag.getInt("murllo_gold");
        this.murllo$emeraldCount = tag.getInt("murllo_emerald");
        this.murllo$diamondCount = tag.getInt("murllo_diamond");
        this.murllo$netheriteCount = tag.getInt("murllo_netherite");
        this.murllo$moddedCount = tag.getInt("murllo_modded");
        this.murllo$snapshotLevels = tag.getInt("murllo_snapshot_levels");
        this.murllo$effectiveLevels = tag.getInt("murllo_effective_levels");
        this.murllo$snapshotBlocks = tag.contains("murllo_snapshot_blocks") ? tag.getIntArray("murllo_snapshot_blocks") : new int[0];
        this.murllo$visualStyle = tag.contains("murllo_visual_style")
            ? BeaconVisualStyle.fromTag(tag.getCompound("murllo_visual_style"))
            : BeaconVisualStyle.DEFAULT;
        this.murllo$waypointName = tag.contains("murllo_waypoint_name")
            ? BeaconWarpRules.sanitizeName(tag.getString("murllo_waypoint_name"))
            : "";
        this.murllo$dimensionalUnlocked = tag.getBoolean("murllo_dimensional_unlocked");
        this.murllo$paidTier = Math.clamp(tag.getInt("murllo_paid_tier"), 0, BeaconRules.MAX_PYRAMID_LEVELS);
        this.murllo$retainedEffect = null;
        this.murllo$retainedAmplifier = Math.clamp(tag.getInt("murllo_retained_amplifier"), 0, BeaconRules.MAX_PYRAMID_LEVELS - 1);
        if (tag.contains("murllo_retained_effect")) {
            ResourceLocation retId = ResourceLocation.tryParse(tag.getString("murllo_retained_effect"));
            if (retId != null) {
                ResourceKey<MobEffect> retKey = ResourceKey.create(Registries.MOB_EFFECT, retId);
                this.murllo$retainedEffect = BuiltInRegistries.MOB_EFFECT.getHolder(retKey)
                    .filter(e -> BeaconRules.findEffectSpec(e) != null)
                    .orElse(null);
            }
        }
        if (this.murllo$dimensionalUnlocked != prevDimensional && this.level != null) {
            this.lastCheckY = this.level.getMinBuildHeight() - 1;
        }
        this.secondaryPower = null;
        if (this.murllo$activated) {
            this.primaryPower = null;
            if (tag.contains("murllo_effect")) {
                ResourceLocation id = ResourceLocation.tryParse(tag.getString("murllo_effect"));
                if (id != null) {
                    ResourceKey<MobEffect> key = ResourceKey.create(Registries.MOB_EFFECT, id);
                    this.primaryPower = BuiltInRegistries.MOB_EFFECT.getHolder(key)
                        .filter(e -> BeaconRules.findEffectSpec(e) != null)
                        .orElse(null);
                }
            }
            // Backfill paidTier & retained power for beacons saved before retention existed.
            if (this.primaryPower != null) {
                if (this.murllo$retainedEffect == null) {
                    this.murllo$retainedEffect = this.primaryPower;
                    this.murllo$retainedAmplifier = this.murllo$amplifier;
                }
                if (this.murllo$paidTier <= 0) {
                    int req = BeaconRules.getRequiredTier(this.primaryPower, this.murllo$amplifier);
                    if (req >= 1 && req <= BeaconRules.MAX_PYRAMID_LEVELS) {
                        this.murllo$paidTier = req;
                    }
                }
            }
            if (this.murllo$snapshotLevels > 0 && this.murllo$snapshotBlocks.length > 0) {
                this.murllo$effectiveLevels = BeaconRules.calculateEffectiveLevelsFromBlocks(
                    this.murllo$snapshotLevels, this.murllo$snapshotBlocks
                );
                this.murllo$activeRadius = BeaconRules.calculateRadiusFromBlocks(
                    this.murllo$effectiveLevels, this.murllo$snapshotBlocks
                );
                this.levels = this.murllo$effectiveLevels;
            } else if (this.murllo$effectiveLevels <= 0) {
                this.murllo$effectiveLevels = this.murllo$snapshotLevels;
            }
        } else {
            this.primaryPower = null;
        }
    }

    @Inject(method = "collectImplicitComponents", at = @At("TAIL"))
    private void murllo$collectImplicitComponents(DataComponentMap.Builder components, CallbackInfo ci) {
        BeaconRetainedData.Data data = this.murllo$toRetainedData();
        if (!data.isEmpty()) {
            BeaconRetainedData.writeToComponentBuilder(components, data);
        }
    }

    @Inject(method = "applyImplicitComponents", at = @At("TAIL"))
    private void murllo$applyImplicitComponents(BlockEntity.DataComponentInput input, CallbackInfo ci) {
        BeaconRetainedData.Data data = BeaconRetainedData.readFromCustomData(input.get(DataComponents.CUSTOM_DATA));
        if (!data.isEmpty()) {
            this.murllo$applyRetainedData(data);
        }
    }

    @Unique
    private record PyramidScan(
        int physicalLayers, int effectiveLevels,
        int iron, int gold, int emerald, int diamond, int netherite, int modded,
        int radius, int[] blocks
    ) {
    }
}
