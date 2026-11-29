package com.mna.entities.faction;

import com.google.common.collect.ImmutableList;
import com.mna.Registries;
import com.mna.api.events.BrokerSelectingTradesEvent;
import com.mna.api.faction.IFaction;
import com.mna.api.items.IFactionSpecific;
import com.mna.api.items.IRelic;
import com.mna.api.particles.MAParticleType;
import com.mna.api.particles.ParticleInit;
import com.mna.api.sound.SFX;
import com.mna.api.tools.MATags;
import com.mna.capabilities.playerdata.progression.PlayerProgressionProvider;
import com.mna.entities.EntityInit;
import com.mna.items.ItemInit;
import com.mna.items.ritual.ThaumaturgicLink;
import com.mna.items.sorcery.ItemTornJournalPage;
import com.mna.recipes.RecipeInit;
import com.mna.recipes.eldrin.EldrinAltarRecipe;
import com.mna.recipes.manaweaving.ManaweavingRecipe;
import com.mna.spells.components.ComponentFling;
import com.mna.tools.BiomeUtils;
import com.mna.tools.StructureUtils;
import java.util.List;
import java.util.Optional;
import java.util.Random;
import java.util.stream.Collectors;
import net.minecraft.core.Holder;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier.Builder;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.LookAtTradingPlayerGoal;
import net.minecraft.world.entity.ai.goal.TradeWithPlayerGoal;
import net.minecraft.world.entity.npc.WanderingTrader;
import net.minecraft.world.entity.npc.VillagerTrades.ItemListing;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.animation.AnimatableManager.ControllerRegistrar;
import software.bernie.geckolib.util.GeckoLibUtil;
import net.minecraft.core.registries.BuiltInRegistries;
import com.mna.port.capabilities.Opt;

public class Broker extends WanderingTrader implements GeoEntity {
    private static List<Item> allFactionItems;
    private MerchantOffers customerLimitedOffers;
    private AnimatableInstanceCache animCache = GeckoLibUtil.createInstanceCache(this);
    public static final int NUM_FRAGMENTS = 5;
    private static final EntityDataAccessor<Boolean> DESPAWNING = SynchedEntityData.defineId(Broker.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DESPAWNING_HOSTILE = SynchedEntityData.defineId(Broker.class, EntityDataSerializers.BOOLEAN);

    public Broker(EntityType<? extends WanderingTrader> type, Level worldIn) {
        super(type, worldIn);
    }

    public Broker(Level world) {
        this(EntityInit.BROKER.get(), world);
    }

    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new TradeWithPlayerGoal(this));
        this.goalSelector.addGoal(1, new LookAtTradingPlayerGoal(this));
        this.goalSelector.addGoal(10, new LookAtPlayerGoal(this, Mob.class, 8.0F));
    }

    protected SoundEvent getAmbientSound() {
        return null;
    }

    protected SoundEvent getHurtSound(DamageSource damageSourceIn) {
        return null;
    }

    protected SoundEvent getDeathSound() {
        return null;
    }

    public SoundEvent getNotifyTradeSound() {
        return SFX.Entity.Broker.DEAL;
    }

    protected SoundEvent getTradeUpdatedSound(boolean getYesSound) {
        return getYesSound ? SFX.Entity.Broker.DEAL : null;
    }

    protected void defineSynchedData(net.minecraft.network.syncher.SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DESPAWNING, false);
        builder.define(DESPAWNING_HOSTILE, false);
    }

    public void tick() {
        super.tick();
        if (!(Boolean)this.entityData.get(DESPAWNING) && this.getDespawnDelay() == 1) {
            this.setDespawnDelay(10);
            this.entityData.set(DESPAWNING, true);
        }
    }

    public void onRemovedFromLevel() {
        super.onRemovedFromLevel();
        if (this.level().isClientSide()) {
            this.level().playLocalSound(this.getX(), this.getY(), this.getZ(), SFX.Spell.Impact.AoE.ARCANE, SoundSource.NEUTRAL, 1.0F, 1.0F, true);

            for (int i = 0; i < 200; i++) {
                int type = (int)Math.floor(Math.random() * 4.0);
                if (type != 2) {
                    this.level()
                        .addParticle(
                            new MAParticleType(type == 0 ? ParticleInit.ARCANE.get() : (type == 2 ? ParticleInit.DUST.get() : ParticleInit.FLAME.get())),
                            this.getX() + Math.random() * 2.0 - 1.0,
                            this.getY() + Math.random() * 2.5,
                            this.getZ() + Math.random() * 2.0 - 1.0,
                            Math.random() * 0.2 - 0.1,
                            Math.random() * 0.2 - 0.1,
                            Math.random() * 0.2 - 0.1
                        );
                } else {
                    this.level()
                        .addParticle(
                            new MAParticleType(ParticleInit.EARTH.get()),
                            this.getX() + Math.random() * 2.0 - 1.0,
                            this.getY() + Math.random() * 2.5,
                            this.getZ() + Math.random() * 2.0 - 1.0,
                            0.18,
                            0.3,
                            0.03
                        );
                }
            }

            if ((Boolean)this.entityData.get(DESPAWNING_HOSTILE)) {
                int count = 180;
                double angleRads = 0.0;
                double step = (Math.PI * 2) / count;
                double radius = 6.0;

                for (int i = 0; i < count; i++) {
                    angleRads += step;
                    Vec3 dir = new Vec3(Math.cos(angleRads), Math.random() * 0.1, Math.sin(angleRads)).normalize();
                    Vec3 vel = dir.scale(0.3F * radius);
                    dir = dir.scale(0.2);
                    this.level()
                        .addParticle(
                            new MAParticleType(ParticleInit.AIR_VELOCITY.get()).setScale(0.2F).setColor(10, 10, 10),
                            this.getX() + dir.x,
                            this.getY() + Math.random(),
                            this.getZ() + dir.z,
                            vel.x,
                            vel.y,
                            vel.z
                        );
                }
            }
        } else if ((Boolean)this.entityData.get(DESPAWNING_HOSTILE)) {
            Vec3 bEyepos = this.position();
            this.level()
                .getEntities(this, this.getBoundingBox().inflate(6.0), e -> e instanceof LivingEntity && e.isAlive() && e.isAddedToLevel())
                .stream()
                .map(e -> (LivingEntity)e)
                .forEach(e -> {
                    Vec3 direction = e.getEyePosition().subtract(bEyepos);
                    ComponentFling.flingTarget(e, direction, 6.0F, 3.0F, 0.0F);
                });
        }
    }

    public boolean hurt(DamageSource source, float amount) {
        if (source.is(DamageTypes.FELL_OUT_OF_WORLD)) {
            return super.hurt(source, amount);
        }

        if (!(Boolean)this.entityData.get(DESPAWNING)) {
            this.setDespawnDelay(10);
            this.entityData.set(DESPAWNING, true);
            this.entityData.set(DESPAWNING_HOSTILE, true);
        }

        return false;
    }

    public static Builder getGlobalAttributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 120.0).add(Attributes.ATTACK_DAMAGE, 5.0);
    }

    public void notifyTradeUpdated(ItemStack stack) {
    }

    public void notifyTrade(MerchantOffer offer) {
        this.offers.stream().filter(o -> o.satisfiedBy(offer.getCostA(), offer.getCostB())).findFirst().ifPresent(o -> o.increaseUses());
        this.playSound(this.getTradeUpdatedSound(true), this.getSoundVolume(), this.getVoicePitch());
        super.notifyTrade(offer);
    }

    protected void addOffersFromItemListings(MerchantOffers givenMerchantOffers, ItemListing[] newTrades, int maxNumbers) {
        if (!this.level().isClientSide()) {
            givenMerchantOffers.clear();
            if (allFactionItems == null) {
                allFactionItems = BuiltInRegistries.ITEM.stream().filter(i -> i instanceof IFactionSpecific).collect(Collectors.toList());
            }

            Random rand = new Random();
            ServerLevel serverLevel = (ServerLevel)this.level();

            for (Item factionItem : allFactionItems) {
                IFaction thisFaction = ((IFactionSpecific)factionItem).getFaction();
                if (thisFaction != null) {
                    ItemStack output = new ItemStack(factionItem);
                    List<Item> opposingFactionItems = allFactionItems.stream()
                        .filter(i -> ((IFactionSpecific)i).getFaction() != null && ((IFactionSpecific)i).getFaction() != thisFaction)
                        .collect(Collectors.toList());
                    ItemStack opposingItemPrice = new ItemStack(opposingFactionItems.get(rand.nextInt(opposingFactionItems.size())));
                    ItemStack tokenPrice = this.getRandomOpposingToken(thisFaction);
                    if (!tokenPrice.isEmpty() && !opposingItemPrice.isEmpty()) {
                        tokenPrice.setCount(32 + rand.nextInt(32));
                        MerchantOffer offer = new MerchantOffer(new net.minecraft.world.item.trading.ItemCost(opposingItemPrice.getItem(), opposingItemPrice.getCount()), java.util.Optional.of(new net.minecraft.world.item.trading.ItemCost(tokenPrice.getItem(), tokenPrice.getCount())), output, 1, 0, 1.0F);
                        givenMerchantOffers.add(offer);
                    }
                }
            }

            List<IFaction> all_factions = Registries.Factions.get().getValues().stream().toList();

            for (int i = 0; i < 5; i++) {
                IFaction selected = all_factions.get(rand.nextInt(all_factions.size()));
                ItemStack output = ItemTornJournalPage.getRandomPage(rand, selected);
                if (!output.isEmpty()) {
                    ItemStack fragmentPrice = new ItemStack(ItemInit.ENTITY_ENTRAPMENT_CRYSTAL.get());
                    MerchantOffer offer = new MerchantOffer(new net.minecraft.world.item.trading.ItemCost(fragmentPrice.getItem(), fragmentPrice.getCount()), java.util.Optional.empty(), output, 1, 1, 1.0F);
                    givenMerchantOffers.add(offer);
                }
            }

            net.minecraft.world.item.trading.ItemCost costItem = new net.minecraft.world.item.trading.ItemCost(ItemInit.SPELL_PART_THESIS.get());
            net.minecraft.world.item.trading.ItemCost costItemB = new net.minecraft.world.item.trading.ItemCost(ItemInit.SPELL_PART_THESIS.get());
            StructureUtils.getAllStructures(serverLevel).forEach(structureFeature -> {
                if (structureFeature.is(MATags.Structures.BROKER_STRUCTURES)) {
                    ItemStack stack = new ItemStack(ItemInit.THAUMATURGIC_LINK.get());
                    ThaumaturgicLink.setStructureKey(serverLevel, stack, (Holder<Structure>)structureFeature);
                    MerchantOffer offerx = new MerchantOffer(costItem, java.util.Optional.of(costItemB), stack, 1, 0, 1.0F);
                    givenMerchantOffers.add(offerx);
                }
            });
            BiomeUtils.getAllBiomes(serverLevel).forEach(biome -> {
                if (biome.is(MATags.Biomes.BROKER_BIOMES)) {
                    ItemStack stack = new ItemStack(ItemInit.THAUMATURGIC_LINK.get());
                    ThaumaturgicLink.setBiomeKey(serverLevel, stack, (Holder<Biome>)biome);
                    MerchantOffer offerx = new MerchantOffer(costItem, java.util.Optional.of(costItemB), stack, 1, 0, 1.0F);
                    givenMerchantOffers.add(offerx);
                }
            });
            NeoForge.EVENT_BUS
                .post(new BrokerSelectingTradesEvent(this, givenMerchantOffers, newTrades, maxNumbers, ImmutableList.copyOf(allFactionItems)));
        }
    }

    private ItemStack getRandomOpposingToken(IFaction faction) {
        List<IFaction> enemies = faction.getEnemyFactions();
        if (enemies.size() == 0) {
            return ItemStack.EMPTY;
        }

        IFaction selected = enemies.get((int)(Math.random() * enemies.size()));
        return selected.getTokenItem() == null ? ItemStack.EMPTY : new ItemStack(selected.getTokenItem());
    }

    protected void updateTrades() {
        MerchantOffers merchantoffers = this.getOffers();
        this.addOffersFromItemListings(merchantoffers, null, 5);
    }

    public MerchantOffers getOffers() {
        if (this.offers == null) {
            this.offers = new MerchantOffers();
            this.updateTrades();
        }

        return this.customerLimitedOffers != null ? this.customerLimitedOffers : this.offers;
    }

    public void setTradingPlayer(Player player) {
        super.setTradingPlayer(player);
        if (player != null) {
            this.getOffers();
            this.customerLimitedOffers = this.offers.copy();
            Opt.of(PlayerProgressionProvider.get(player))
                .ifPresent(
                    p -> {
                        for (int i = 0; i < this.customerLimitedOffers.size(); i++) {
                            MerchantOffer offer = this.customerLimitedOffers.get(i);
                            Item output = offer.assemble().getItem();
                            if (output != ItemInit.TORN_JOURNAL_PAGE.get() && !(output instanceof IRelic)) {
                                int requiredTier = 0;
                                Optional<ManaweavingRecipe> recipe = this.level()
                                    .getRecipeManager()
                                    .getAllRecipesFor(RecipeInit.MANAWEAVING_RECIPE_TYPE.get())
                                    .stream()
                                    .map(net.minecraft.world.item.crafting.RecipeHolder::value)
                                    .filter(r -> r.getResultItem().getItem() == output)
                                    .findFirst();
                                if (recipe.isPresent()) {
                                    requiredTier = recipe.get().getTier();
                                } else {
                                    Optional<EldrinAltarRecipe> altar_recipe = this.level()
                                        .getRecipeManager()
                                        .getAllRecipesFor(RecipeInit.ELDRIN_ALTAR_TYPE.get())
                                        .stream()
                                        .map(net.minecraft.world.item.crafting.RecipeHolder::value)
                                        .filter(r -> r.getResultItem().getItem() == output)
                                        .findFirst();
                                    if (altar_recipe.isPresent()) {
                                        requiredTier = altar_recipe.get().getTier();
                                    }
                                }

                                if (requiredTier > p.getTier()) {
                                    offer.setToOutOfStock();
                                }
                            }
                        }
                    }
                );
        }
    }

    public Packet<ClientGamePacketListener> getAddEntityPacket(net.minecraft.server.level.ServerEntity serverEntity) {
        return super.getAddEntityPacket(serverEntity);
    }

    public boolean isAffectedByPotions() {
        return false;
    }

    public boolean isPushable() {
        return false;
    }

    public boolean canChangeDimensions(net.minecraft.world.level.Level oldLevel, net.minecraft.world.level.Level newLevel) {
        return false;
    }

    public boolean canBeLeashed(Player player) {
        return false;
    }

    @Override
    public void registerControllers(ControllerRegistrar registrar) {
        registrar.add(
            new AnimationController<>(
                this,
                state -> !this.entityData.get(DESPAWNING)
                    ? state.setAndContinue(RawAnimation.begin().thenLoop("animation.model.idle"))
                    : state.setAndContinue(RawAnimation.begin().thenLoop("animation.model.slam"))
            )
        );
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.animCache;
    }
}
