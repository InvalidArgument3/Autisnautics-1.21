package com.mna.spells.shapes;

import com.mna.api.capabilities.IPlayerProgression;
import com.mna.api.spells.attributes.Attribute;
import com.mna.api.spells.attributes.AttributeValuePair;
import com.mna.api.spells.base.IModifiedSpellPart;
import com.mna.api.spells.base.ISpellDefinition;
import com.mna.api.spells.parts.Shape;
import com.mna.api.spells.targeting.SpellSource;
import com.mna.api.spells.targeting.SpellTarget;
import com.mna.capabilities.playerdata.progression.PlayerProgressionProvider;
import com.mna.entities.sorcery.targeting.Smite;
import com.mna.factions.Factions;
import com.mna.items.sorcery.MagicStaff;
import java.util.Arrays;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import com.mna.port.capabilities.Opt;

public class ShapeSmite extends ShapeRaytrace {
    public ShapeSmite(ResourceLocation guiIcon) {
        super(
            guiIcon,
            new AttributeValuePair(Attribute.RADIUS, 1.0F, 1.0F, 5.0F, 0.5F, 3.0F),
            new AttributeValuePair(Attribute.RANGE, 8.0F, 8.0F, 32.0F, 1.0F, 2.0F),
            new AttributeValuePair(Attribute.HEIGHT, 1.0F, 1.0F, 3.0F, 0.5F, 3.0F)
        );
    }

    @Override
    public List<SpellTarget> Target(SpellSource source, Level world, IModifiedSpellPart<Shape> modificationData, ISpellDefinition recipe) {
        List<SpellTarget> tgts = super.Target(source, world, modificationData, recipe);
        SpellTarget tgt = tgts.get(0);
        return tgt == SpellTarget.NONE ? tgts : this.targetAfterRaytrace(source, world, modificationData, recipe, tgt);
    }

    @Override
    public List<SpellTarget> TargetNPCCast(
        SpellSource source, Level world, IModifiedSpellPart<Shape> modificationData, ISpellDefinition recipe, SpellTarget targetHint
    ) {
        return this.targetAfterRaytrace(source, world, modificationData, recipe, targetHint);
    }

    private List<SpellTarget> targetAfterRaytrace(
        SpellSource source, Level world, IModifiedSpellPart<Shape> modificationData, ISpellDefinition recipe, SpellTarget hint
    ) {
        if (world.isClientSide) {
            return Arrays.asList(SpellTarget.NONE);
        }

        Vec3 position = null;
        if (hint.isBlock()) {
            BlockPos blockPos = hint.getBlock().relative(hint.getBlockFace(null));
            position = new Vec3(blockPos.getX() + 0.5, blockPos.getY() + 0.5, blockPos.getZ() + 0.5);
        } else if (hint.isEntity()) {
            position = hint.getEntity().position();
        }

        int count = 0;

        for (BlockPos targetPos = BlockPos.containing(position); count < 15; targetPos = targetPos.above()) {
            if (!world.isEmptyBlock(targetPos)) {
                count--;
                break;
            }

            count++;
        }

        position = position.add(0.0, count, 0.0);
        float bonusDamage = 0.0F;
        if (source.isPlayerCaster()) {
            Opt<IPlayerProgression> progression = Opt.of(PlayerProgressionProvider.get(source.getPlayer()));
            if (progression.isPresent() && progression.resolve().get().getAlliedFaction() == Factions.COUNCIL) {
                ItemStack heldItem = source.getCaster().getItemInHand(source.getHand());
                if (heldItem.getItem() instanceof MagicStaff) {
                    bonusDamage = (byte)heldItem.getEnchantmentLevel(com.mna.port.Enchants.holder(Enchantments.POWER)) * 0.1F;
                }
            }
        }

        CompoundTag recipeData = new CompoundTag();
        recipe.writeToNBT(recipeData);
        Smite projectile = new Smite(world, position, recipeData, source.getCaster());
        projectile.setBonusDamagePctFromHeight(bonusDamage);
        world.addFreshEntity(projectile);
        return Arrays.asList(new SpellTarget(projectile));
    }

    @Override
    public boolean spawnsTargetEntity() {
        return true;
    }

    @Override
    public float initialComplexity() {
        return 20.0F;
    }

    @Override
    public int requiredXPForRote() {
        return 500;
    }
}
