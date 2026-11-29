package dev.wyseman.walkerswimfix.mixin;

import dev.autisnautics.octolegs.config.OctoLegsConfig;
import dev.autisnautics.octolegs.content.controls.LegControlsBlockEntity;
import dev.wyseman.walkerswimfix.CrossPortalHelper;
import dev.wyseman.walkerswimfix.OctoPilotAccess;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Map;
import java.util.UUID;

@Mixin(value = LegControlsBlockEntity.class, remap = false)
public abstract class LegControlsBlockEntityMixin implements OctoPilotAccess {
    @Unique
    private static final String DRIVER_NBT_KEY = "walkerswimfix:driver";

    @Unique
    private UUID walkerswimfix$pendingDriver;

    @Shadow
    private static Map<UUID, LegControlsBlockEntity> DRIVERS;

    @Shadow
    private UUID driver;

    @Shadow
    private long lastInput;

    @Shadow
    private boolean onShip;

    @Shadow
    private boolean helmInWorld;

    @Shadow
    private long lastShipTime;

    @Shadow
    private double helmX;

    @Shadow
    private double helmY;

    @Shadow
    private double helmZ;

    @Override
    public UUID walkerswimfix$getDriver() {
        return this.driver;
    }

    @Inject(method = "write", at = @At("TAIL"))
    private void walkerswimfix$saveDriver(
        CompoundTag tag,
        HolderLookup.Provider registries,
        boolean clientPacket,
        CallbackInfo ci
    ) {
        if (!clientPacket && this.driver != null) {
            tag.putUUID(DRIVER_NBT_KEY, this.driver);
        }
    }

    @Inject(method = "read", at = @At("TAIL"))
    private void walkerswimfix$loadDriver(
        CompoundTag tag,
        HolderLookup.Provider registries,
        boolean clientPacket,
        CallbackInfo ci
    ) {
        if (clientPacket || !tag.hasUUID(DRIVER_NBT_KEY)) {
            return;
        }
        UUID saved = tag.getUUID(DRIVER_NBT_KEY);
        this.walkerswimfix$pendingDriver = saved;
        this.walkerswimfix$applyPendingDriver();
    }

    @Inject(method = "tick", at = @At("HEAD"))
    private void walkerswimfix$onTick(CallbackInfo ci) {
        this.walkerswimfix$applyPendingDriver();
    }

    @Inject(method = "sable$tick", at = @At("HEAD"))
    private void walkerswimfix$onSableTick(dev.ryanhcode.sable.sublevel.ServerSubLevel subLevel, CallbackInfo ci) {
        this.walkerswimfix$applyPendingDriver();
    }

    @Unique
    private void walkerswimfix$applyPendingDriver() {
        UUID saved = this.walkerswimfix$pendingDriver;
        if (saved == null) {
            return;
        }
        LegControlsBlockEntity self = (LegControlsBlockEntity) (Object) this;
        if (self.getLevel() instanceof ServerLevel sl) {
            this.walkerswimfix$pendingDriver = null;
            if (sl.getServer().getPlayerList().getPlayer(saved) != null) {
                this.driver = saved;
                this.lastInput = sl.getGameTime();
                DRIVERS.put(saved, self);
            }
        }
    }

    @Inject(method = "checkPilot", at = @At("HEAD"), cancellable = true)
    private void walkerswimfix$keepCrossPortalPilot(CallbackInfo ci) {
        LegControlsBlockEntity self = (LegControlsBlockEntity) (Object) this;
        if (this.driver == null || !(self.getLevel() instanceof ServerLevel beLevel) || beLevel.isClientSide) {
            return;
        }
        ServerPlayer player = beLevel.getServer().getPlayerList().getPlayer(this.driver);
        if (player == null || !player.isAlive() || player.isDeadOrDying() || player.level() == beLevel) {
            return;
        }

        boolean shipActive = this.onShip
            || (this.lastShipTime != Long.MIN_VALUE && beLevel.getGameTime() - this.lastShipTime <= 2L);
        if (shipActive && !this.helmInWorld) {
            ci.cancel();
            return;
        }

        Vec3 helmPos = shipActive
            ? new Vec3(this.helmX, this.helmY, this.helmZ)
            : Vec3.atCenterOf(self.getBlockPos());

        double maxDist = 8.0;
        try {
            maxDist = Math.max(OctoLegsConfig.MAX_PILOT_DISTANCE.get(), 16.0);
        } catch (Throwable ignored) {
            maxDist = 16.0;
        }

        if (CrossPortalHelper.isWithinCrossPortalRange(player, beLevel, helmPos, maxDist * maxDist)) {
            ci.cancel();
        }
    }
}
