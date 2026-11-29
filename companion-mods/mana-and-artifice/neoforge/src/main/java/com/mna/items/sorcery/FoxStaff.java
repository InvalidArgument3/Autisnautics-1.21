package com.mna.items.sorcery;

import com.mna.api.tools.MATags;
import com.mna.tools.SummonUtils;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.Vec3;

public class FoxStaff extends MagicStaff {
    public FoxStaff(float attackDamage) {
        super(attackDamage);
    }

    public boolean onLeftClickEntity(ItemStack stack, Player player, Entity entity) {
        if (!player.level().isClientSide() && entity instanceof LivingEntity living && !SummonUtils.isTargetFriendly(living, player)) {
            List<EntityType<?>> woodlandCreatures = MATags.getEntitiesOnTag(MATags.EntityTypes.WOODLAND_CREATURES);
            if (woodlandCreatures.size() > 0) {
                EntityType<?> summon = woodlandCreatures.get((int)(Math.random() * woodlandCreatures.size()));
                if (summon != null) {
                    BlockPos summonPos = entity.blockPosition().offset(new Vec3i((int)(-2.0 + Math.random() * 4.0), 0, (int)(-2.0 + Math.random() * 4.0)));
                    if (player.level().getBlockState(summonPos).isPathfindable(PathComputationType.LAND)) {
                        Entity summonInst = summon.create(player.level());
                        if (summonInst instanceof Mob summonMob) {
                            summonInst.setPos(Vec3.atBottomCenterOf(summonPos));
                            SummonUtils.setSummon(summonMob, player, 60);
                            summonMob.setTarget(living);
                            player.level().addFreshEntity(summonMob);
                        }
                    }
                }
            }
        }

        return false;
    }
}
