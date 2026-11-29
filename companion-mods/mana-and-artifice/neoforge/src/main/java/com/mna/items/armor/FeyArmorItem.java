package com.mna.items.armor;


import net.minecraft.world.item.Item;
import com.mna.ManaAndArtifice;
import com.mna.api.capabilities.IPlayerMagic;
import com.mna.api.config.GeneralConfigValues;
import com.mna.api.faction.IFaction;
import com.mna.api.items.IFactionSpecific;
import com.mna.api.items.ITieredItem;
import com.mna.api.particles.MAParticleType;
import com.mna.api.particles.ParticleInit;
import com.mna.api.sound.SFX;
import com.mna.api.tools.RLoc;
import com.mna.capabilities.playerdata.magic.PlayerMagicProvider;
import com.mna.factions.Factions;
import com.mna.items.ItemInit;
import com.mna.items.renderers.FeyArmorRenderer;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.ArmorItem.Type;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import org.jetbrains.annotations.NotNull;
import software.bernie.geckolib.animatable.GeoItem;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.animation.AnimatableManager.ControllerRegistrar;
import software.bernie.geckolib.animation.AnimationController.SoundKeyframeHandler;
import software.bernie.geckolib.animation.keyframe.event.SoundKeyframeEvent;
import software.bernie.geckolib.renderer.GeoArmorRenderer;
import software.bernie.geckolib.util.GeckoLibUtil;
import com.mna.port.capabilities.Opt;
import com.mna.port.capabilities.Opt;

public class FeyArmorItem
    extends ArmorItem
    implements GeoItem,
    SoundKeyframeHandler<FeyArmorItem>,
    ISetItem,
    ITieredItem<FeyArmorItem>,
    IFactionSpecific,
    IBrokenArmorReplaceable<FeyArmorItem> {
    private AnimatableInstanceCache animCache = GeckoLibUtil.createInstanceCache(this);
    private static final ResourceLocation fey_armor_set_bonus = RLoc.create("fey_armor_set_bonus");
    public static final String fey_armor_set_bonus_key = "fey_armor_set_bonus";
    private static final float FLIGHT_MANA_COST_PER_TICK = 0.75F;
    private static final float HOVER_MANA_COST_PER_TICK = 0.25F;
    private int _tier = -1;
    public static LivingEntity renderEntity;

    public FeyArmorItem(net.minecraft.core.Holder<ArmorMaterial> materialIn, Type slot, Properties builder) {
        super(materialIn, slot, builder.rarity(Rarity.EPIC));
    }

    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        consumer.accept(
            new IClientItemExtensions() {
                private GeoArmorRenderer<?> renderer;

                @NotNull
                @Override
                public HumanoidModel<?> getHumanoidArmorModel(
                    LivingEntity livingEntity, ItemStack itemStack, EquipmentSlot equipmentSlot, HumanoidModel<?> original
                ) {
                    if (this.renderer == null) {
                        this.renderer = new FeyArmorRenderer();
                    }

                    this.renderer.prepForRender(livingEntity, itemStack, equipmentSlot, original);
                    return this.renderer;
                }
            }
        );
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.animCache;
    }

    @Override
    public void registerControllers(ControllerRegistrar registrar) {
        AnimationController<FeyArmorItem> controller = new AnimationController<>(this, state -> {
            state.getController().transitionLength(15);
            if (!(renderEntity != null && renderEntity instanceof Player player)) {
                return state.setAndContinue(RawAnimation.begin().thenLoop("animation.fey_armor.notflying"));
            }

            if (player.isFallFlying()) {
                player.getPersistentData().putBoolean("wingsout", true);
                return state.setAndContinue(RawAnimation.begin().thenLoop("animation.fey_armor.flying"));
            }

            if (!player.getAbilities().flying && !player.getPersistentData().contains("wingsout")) {
                return state.setAndContinue(RawAnimation.begin().thenLoop("animation.fey_armor.notflying"));
            }

            if (player.onGround()) {
                player.getPersistentData().remove("wingsout");
            } else {
                player.getPersistentData().putBoolean("wingsout", true);
            }

            return state.setAndContinue(RawAnimation.begin().thenLoop("animation.fey_armor.hovering"));
        });
        controller.setSoundKeyframeHandler(this);
        registrar.add(controller);
    }

    @Override
    public void handle(SoundKeyframeEvent<FeyArmorItem> event) {
        if (event.getKeyframeData().getSound().equals("flap")) {
            Player player = ManaAndArtifice.instance.proxy.getClientPlayer();
            if (player != null && renderEntity != null) {
                double dist = player.distanceTo(renderEntity);
                float volume = dist == 0.0 ? 1.0F : (float)Math.min(1.0, 1.0 / dist);
                renderEntity.playSound(SFX.Event.Player.WING_FLAP, volume, 1.0F);
            }
        }
    }

    @Override
    public ResourceLocation getSetIdentifier() {
        return fey_armor_set_bonus;
    }

    public void onArmorTick(ItemStack stack, Level world, Player player) {
        this.usedByPlayer(player);
        if (stack.getItem() == ItemInit.FEY_ARMOR_CHEST.get() && this.isSetEquipped(player)) {
            Opt.of(PlayerMagicProvider.get(player)).ifPresent(m -> {
                ManaAndArtifice.instance.proxy.setFlightEnabled(player, m.getCastingResource().hasEnoughAbsolute(player, 0.25F));
                if (!player.isCreative() && !player.isSpectator()) {
                    ManaAndArtifice.instance.proxy.setFlySpeed(player, 0.02F);
                } else {
                    ManaAndArtifice.instance.proxy.setFlySpeed(player, 0.05F);
                }

                if (player.getAbilities().flying) {
                    m.getCastingResource().consume(player, 0.25F);
                    player.setSprinting(false);
                }
            });
            if (player.getHealth() < player.getMaxHealth() * 0.1F && !player.getCooldowns().isOnCooldown(this)) {
                player.getCooldowns().addCooldown(this, 6000);
                player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 3, 60));
            }
        }
    }

    @Override
    public void applySetBonus(LivingEntity living, EquipmentSlot... setSlots) {
        if (living instanceof Player) {
            living.getPersistentData().putBoolean("fey_armor_set_bonus", true);
        }
    }

    @Override
    public void removeSetBonus(LivingEntity living, EquipmentSlot... setSlots) {
        if (living instanceof Player) {
            living.getPersistentData().putBoolean("fey_armor_set_bonus", false);
            ManaAndArtifice.instance.proxy.setFlightEnabled((Player)living, false);
            ManaAndArtifice.instance.proxy.setFlySpeed((Player)living, 0.05F);
        }
    }

    @Override
    public int itemsForSetBonus() {
        return 4;
    }

    @Override
    public int getCachedTier() {
        return this._tier;
    }

    @Override
    public void setCachedTier(int tier) {
        this._tier = tier;
    }

    @Override
    public IFaction getFaction() {
        return Factions.FEY;
    }

    public void appendHoverText(ItemStack stack, net.minecraft.world.item.Item.TooltipContext worldIn, List<Component> tooltip, TooltipFlag flagIn) {
        ISetItem.super.addSetTooltip(tooltip);
        super.appendHoverText(stack, worldIn, tooltip, flagIn);
    }

    public boolean elytraFlightTick(ItemStack stack, LivingEntity entity, int flightTicks) {
        if (!(entity instanceof Player)) {
            return false;
        }

        if (flightTicks % 100 == 0) {
            this.usedByPlayer((Player)entity);
        }

        IPlayerMagic magic = Opt.of(PlayerMagicProvider.get(((Player)entity))).orElse(null);
        if (magic != null && magic.getCastingResource().hasEnoughAbsolute(entity, 0.75F)) {
            Vec3 look = entity.getLookAngle();
            if (!entity.isShiftKeyDown()) {
                magic.getCastingResource().consume(entity, 0.75F);
                Vec3 motion = entity.getDeltaMovement();
                float maxLength = 1.75F;
                double lookScale = 0.06;
                Vec3 scaled_look = look.scale(lookScale);
                motion = motion.add(scaled_look);
                if (motion.length() > maxLength) {
                    motion = motion.scale(maxLength / motion.length());
                }

                entity.setDeltaMovement(motion);
            } else {
                magic.getCastingResource().consume(entity, 0.5625F);
                Vec3 motion = entity.getDeltaMovement();
                float minLength = 0.1F;
                double lookScale = -0.01;
                Vec3 scaled_look = look.scale(lookScale);
                motion = motion.add(scaled_look);
                if (motion.length() < minLength) {
                    motion = motion.scale(minLength / motion.length());
                }

                entity.setDeltaMovement(motion);
            }

            if (entity.level().isClientSide()) {
                Vec3 pos = entity.position().add(look.scale(3.0));

                for (int i = 0; i < 5; i++) {
                    entity.level()
                        .addParticle(
                            new MAParticleType(ParticleInit.AIR_VELOCITY.get()).setScale(0.2F).setColor(10, 10, 10),
                            pos.x - 0.5 + Math.random(),
                            pos.y - 0.5 + Math.random(),
                            pos.z - 0.5 + Math.random(),
                            -look.x,
                            -look.y,
                            -look.z
                        );
                }
            }

            return true;
        } else {
            return false;
        }
    }

    public boolean canElytraFly(ItemStack stack, LivingEntity entity) {
        return entity instanceof Player
            && !entity.isInWaterOrBubble()
            && !entity.isInLava()
            && this.isSetEquipped(entity)
            && Opt.of(PlayerMagicProvider.get(((Player)entity))).isPresent()
            && (Opt.of(PlayerMagicProvider.get(((Player)entity))).orElse(null)).getCastingResource().hasEnoughAbsolute(entity, 0.75F);
    }

    public static boolean randomReflectChance() {
        return Math.random() < GeneralConfigValues.DruidicReflectChance;
    }

    public static boolean randomTeleportChance() {
        return Math.random() < GeneralConfigValues.DruidicTeleportChance;
    }

        public <T extends LivingEntity> int damageItem(ItemStack stack, int amount, T entity, Consumer<net.minecraft.world.item.Item> onBroken) {
        return IBrokenArmorReplaceable.super.damageItem(stack, amount * 3, entity, onBroken);
    }
}
