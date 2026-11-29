package com.mna.rituals.effects;

import com.mna.api.rituals.IRitualContext;
import com.mna.api.rituals.RitualEffect;
import com.mna.entities.EntityInit;
import com.mna.entities.rituals.FlatLands;
import com.mna.items.ItemInit;
import java.util.Iterator;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public class RitualEffectFlatLands extends RitualEffect {
    public static final int MAX_DISTANCE = 6400;
    public static final int MAX_SIZE = 64;

    public RitualEffectFlatLands(ResourceLocation ritualName) {
        super(ritualName);
    }

    @Override
    protected boolean applyRitualEffect(IRitualContext context) {
        ItemStack location_parameter = ItemStack.EMPTY;
        Iterator bb = context.getCollectedReagents(i -> i.getItem() == ItemInit.RUNE_MARKING_PAIR.get()).iterator();
        if (bb.hasNext()) {
            ItemStack stack = (ItemStack)bb.next();
            location_parameter = stack;
        }

        if (location_parameter.isEmpty()) {
            this.dropCollectedReagents(context);
            return false;
        }

        AABB bbx = ItemInit.RUNE_MARKING_PAIR.get().getBounds(location_parameter);
        if (bbx == null) {
            this.dropCollectedReagents(context);
            return false;
        }

        if (!(bbx.getXsize() > 64.0) && !(bbx.getYsize() > 64.0) && !(bbx.getZsize() > 64.0)) {
            Vec3 ritualCenter = Vec3.atCenterOf(context.getCenter());
            double dist = bbx.distanceToSqr(ritualCenter);
            if (dist > 6400.0) {
                context.getCaster().sendSystemMessage(Component.translatable("mna:rituals/flat_lands.tooFar"));
                this.dropCollectedReagents(context);
                return false;
            } else {
                FlatLands flat_lands = new FlatLands(EntityInit.FLAT_LANDS.get(), context.getLevel());
                flat_lands.setPos(Vec3.atCenterOf(context.getCenter().above(2)));
                flat_lands.setCaster(context.getCaster());
                flat_lands.setBounds(bbx);
                context.getLevel().addFreshEntity(flat_lands);
                return true;
            }
        } else {
            context.getCaster().sendSystemMessage(Component.translatable("mna:rituals/flat_lands.tooBig"));
            this.dropCollectedReagents(context);
            return false;
        }
    }

    private void dropCollectedReagents(IRitualContext context) {
        Vec3 drop = Vec3.atCenterOf(context.getCenter().above());
        context.getCollectedReagents().forEach(is -> {
            ItemEntity ie = new ItemEntity(context.getLevel(), drop.x, drop.y, drop.z, is);
            context.getLevel().addFreshEntity(ie);
        });
    }

    @Override
    protected int getApplicationTicks(IRitualContext context) {
        return 0;
    }
}
