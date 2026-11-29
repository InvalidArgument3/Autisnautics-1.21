package com.mna.rituals.effects;

import com.mna.api.rituals.IRitualContext;
import com.mna.api.rituals.RitualEffect;
import com.mna.entities.utility.PresentItem;
import com.mna.items.ItemInit;
import com.mna.items.artifice.ThaumaturgicCompass;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

public class RitualEffectLocate extends RitualEffect {
    public RitualEffectLocate(ResourceLocation ritualName) {
        super(ritualName);
    }

    @Override
    protected boolean applyRitualEffect(IRitualContext context) {
        Optional<ItemStack> thaumLinkOptional = context.getCollectedReagents(i -> i.getItem() == ItemInit.THAUMATURGIC_LINK.get()).stream().findFirst();
        if (!thaumLinkOptional.isPresent()) {
            return false;
        }

        ItemStack outputCompass = new ItemStack(ItemInit.THAUMATURGIC_COMPASS.get());
        ItemStack thaumLink = thaumLinkOptional.get();
        boolean isBiome = false;
        BlockPos targetPos = WorldUtils.locateStructure((ServerLevel)context.getLevel(), context.getCenter(), thaumLink);
        if (targetPos == null) {
            isBiome = true;
            targetPos = WorldUtils.locateBiome((ServerLevel)context.getLevel(), context.getCenter(), thaumLink);
            if (targetPos == null) {
                context.getCollectedReagents()
                    .forEach(
                        i -> {
                            ItemEntity item = new ItemEntity(
                                context.getLevel(),
                                context.getCenter().getX(),
                                context.getCenter().above().getY(),
                                context.getCenter().getZ(),
                                i
                            );
                            context.getLevel().addFreshEntity(item);
                        }
                    );
                if (context.getCaster() != null) {
                    context.getCaster().sendSystemMessage(Component.translatable("mna:rituals/locating.failed"));
                }

                return false;
            }
        }

        context.getLevel().playSound((Player)null, context.getCenter(), SoundEvents.LODESTONE_COMPASS_LOCK, SoundSource.PLAYERS, 1.0F, 1.0F);
        ThaumaturgicCompass.setTrackedPosition(
            outputCompass,
            context.getLevel().dimension(),
            targetPos,
            ItemInit.THAUMATURGIC_LINK.get().getLocationKey(thaumLink),
            isBiome ? ThaumaturgicCompass.TrackType.Biome : ThaumaturgicCompass.TrackType.Structure
        );
        PresentItem epi = new PresentItem(
            context.getLevel(), context.getCenter().getX(), context.getCenter().above().getY(), context.getCenter().getZ(), outputCompass
        );
        context.getLevel().addFreshEntity(epi);
        return false;
    }

    @Override
    protected int getApplicationTicks(IRitualContext context) {
        return 0;
    }
}
