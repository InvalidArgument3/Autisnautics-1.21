package com.mna.rituals.effects;

import com.mna.api.capabilities.IPlayerProgression;
import com.mna.api.rituals.IRitualContext;
import com.mna.api.rituals.RitualEffect;
import com.mna.capabilities.playerdata.progression.PlayerProgressionProvider;
import com.mna.entities.EntityInit;
import com.mna.entities.boss.DemonLord;
import com.mna.entities.rituals.DemonStone;
import com.mna.factions.Factions;
import com.mna.tools.StructureUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;
import com.mna.port.capabilities.Opt;

public class RitualEffectBurningHells extends RitualEffect {
    public RitualEffectBurningHells(ResourceLocation ritualName) {
        super(ritualName);
    }

    @Override
    public Component canRitualStart(IRitualContext context) {
        IPlayerProgression progression = Opt.of(PlayerProgressionProvider.get(context.getCaster())).orElse(null);
        if (progression == null) {
            return Component.translatable("Progression could not be found...this is a problem.");
        }

        DemonLord tempBoss = new DemonLord(context.getLevel(), Vec3.atBottomCenterOf(context.getCenter()));
        if (!StructureUtils.isPointInStructure(
            (ServerLevel)context.getLevel(), context.getCenter(), tempBoss.getArenaStructureID(), tempBoss.getArenaStructureSegment()
        )) {
            if (progression.getTierProgress(context.getLevel()) < 1.0F) {
                return Component.translatable("ritual.mna.progression.not_ready");
            }

            if (progression != null && progression.hasAlliedFaction() && progression.getAlliedFaction() != Factions.DEMONS) {
                return Component.translatable("event.mna.faction_ritual_failed");
            }
        }

        return null;
    }

    @Override
    protected boolean applyRitualEffect(IRitualContext context) {
        BlockPos pos = context.getCenter();
        if (context.getCaster() != null && context.getCaster().getUUID() != null) {
            DemonStone e = new DemonStone(EntityInit.DEMON_STONE.get(), context.getLevel());
            e.moveTo(pos.getX() + 0.5F, pos.getY(), pos.getZ() + 0.5F, 0.0F, 0.0F);
            e.setCasterUUID(context.getCaster().getUUID());
            DemonLord tempDemon = new DemonLord(context.getLevel());
            if (StructureUtils.isPointInStructure((ServerLevel)context.getLevel(), pos, tempDemon.getArenaStructureID(), tempDemon.getArenaStructureSegment())) {
                e.setSummonAsHostile();
            }

            context.getLevel().addFreshEntity(e);
            return true;
        } else {
            return false;
        }
    }

    @Override
    protected int getApplicationTicks(IRitualContext context) {
        return 200;
    }
}
