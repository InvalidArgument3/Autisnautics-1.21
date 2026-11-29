package com.mna.items.sorcery;

import com.mna.ManaAndArtifice;
import com.mna.items.ItemInit;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.Vec3i;
import net.minecraft.core.Direction.Axis;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraft.core.registries.BuiltInRegistries;
import com.mna.port.Nbt;
import com.mna.port.ItemHelper;

public class EntityCrystal extends Item {
    public EntityCrystal() {
        super(new Properties().stacksTo(1));
    }

    public InteractionResult useOn(UseOnContext context) {
        Level world = context.getLevel();
        if (!world.isClientSide) {
            Entity e = restoreEntity(world, context.getItemInHand());
            if (e != null) {
                context.getItemInHand().shrink(1);
                context.getPlayer().addItem(new ItemStack(Items.DIAMOND));
                Vec3 pos = new Vec3(context.getClickLocation().x, context.getClickLocation().y, context.getClickLocation().z);
                if (context.getClickedFace().getAxis() != Axis.Y) {
                    Vec3i normal = context.getClickedFace().getNormal();
                    pos = pos.add(normal.getX(), normal.getY(), normal.getZ());
                }

                e.setPos(pos);
                world.addFreshEntity(e);
            }

            return InteractionResult.SUCCESS;
        } else {
            return InteractionResult.SUCCESS;
        }
    }

    public void appendHoverText(ItemStack stack, net.minecraft.world.item.Item.TooltipContext worldIn, List<Component> tooltip, TooltipFlag flagIn) {
        super.appendHoverText(stack, worldIn, tooltip, flagIn);
        CompoundTag nbt = Nbt.getOrCreateTag(stack);
        if (nbt.contains("entityType")) {
            String entityID = nbt.getString("entityType");
            EntityType<?> type = BuiltInRegistries.ENTITY_TYPE.get(ResourceLocation.parse(entityID));
            if (type != null) {
                Entity e = type.create(ManaAndArtifice.instance.proxy.getClientWorld());
                tooltip.add(Component.translatable("item.mna.entrapment_crystal.trapped", new Object[]{e.getDisplayName().getString()}));
            } else {
                tooltip.add(Component.translatable("item.mna.entrapment_crystal.missing"));
            }
        } else {
            tooltip.add(Component.translatable("item.mna.entrapment_crystal.empty"));
        }
    }

    @Nullable
    public static EntityType<?> getEntityType(ItemStack stack) {
        CompoundTag entityNBT = Nbt.getOrCreateTag(stack);
        return entityNBT.contains("entityType") ? (EntityType)EntityType.byString(Nbt.getTag(stack).getString("entityType")).orElse(null) : null;
    }

    public static ItemStack storeEntity(Entity e) {
        ItemStack stack = new ItemStack(ItemInit.ENTITY_ENTRAPMENT_CRYSTAL.get());
        CompoundTag nbt = new CompoundTag();
        e.saveWithoutId(nbt);
        Nbt.getOrCreateTag(stack).put("entityData", nbt);
        Nbt.getOrCreateTag(stack).putString("entityType", EntityType.getKey(e.getType()).toString());
        return stack;
    }

    public static Entity restoreEntity(Level world, ItemStack stack) {
        EntityType<?> type = getEntityType(stack);
        if (type == null) {
            return null;
        }

        CompoundTag entityNBT = Nbt.getOrCreateTag(stack);
        Entity e = type.create(world);
        e.load(entityNBT.getCompound("entityData"));
        return e;
    }

    public static void setNoDiamondBack(ItemStack stack) {
        Nbt.getOrCreateTag(stack).putBoolean("noDiamondBack", true);
    }

    public static boolean hasNoDiamondBack(ItemStack stack) {
        CompoundTag nbt = Nbt.getOrCreateTag(stack);
        return !nbt.contains("noDiamondBack") ? false : nbt.getBoolean("noDiamondBack");
    }
}
