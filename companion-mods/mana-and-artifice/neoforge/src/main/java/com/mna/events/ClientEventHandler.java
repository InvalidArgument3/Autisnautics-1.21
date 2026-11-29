package com.mna.events;

import com.mna.KeybindInit;
import com.mna.ManaAndArtifice;
import com.mna.api.affinity.Affinity;
import com.mna.api.blocks.DirectionalPoint;
import com.mna.api.capabilities.IPlayerMagic;
import com.mna.api.capabilities.WellspringNode;
import com.mna.api.config.GeneralConfigValues;
import com.mna.api.items.IAreaItem;
import com.mna.api.items.IPositionalItem;
import com.mna.api.items.IRelic;
import com.mna.api.items.ITieredItem;
import com.mna.api.particles.MAParticleType;
import com.mna.api.particles.ParticleInit;
import com.mna.api.spells.ICanContainSpell;
import com.mna.api.spells.attributes.Attribute;
import com.mna.api.spells.base.ISpellDefinition;
import com.mna.api.tools.MATags;
import com.mna.capabilities.playerdata.magic.PlayerMagicProvider;
import com.mna.capabilities.playerdata.progression.PlayerProgressionProvider;
import com.mna.capabilities.worlddata.WorldMagicProvider;
import com.mna.effects.EffectHelper;
import com.mna.effects.EffectInit;
import com.mna.effects.interfaces.IDoubleTapEndEarly;
import com.mna.effects.interfaces.IInputDisable;
import com.mna.enchantments.framework.EnchantmentInit;
import com.mna.entities.constructs.BubbleBoat;
import com.mna.entities.constructs.animated.Construct;
import com.mna.entities.constructs.animated.ConstructDiagnostics;
import com.mna.factions.Factions;
import com.mna.gui.GuiTextures;
import com.mna.gui.HUDOverlayRenderer;
import com.mna.gui.radial.BellOfBiddingRadialSelect;
import com.mna.gui.radial.EnderDiscPatternRadialSelect;
import com.mna.gui.radial.ItemstackRadialSelect;
import com.mna.gui.radial.ManaweavingWandRadialSelect;
import com.mna.gui.radial.ModifierRadialSelect;
import com.mna.gui.radial.RitualKitRadialSelect;
import com.mna.gui.radial.SpellRadialSelect;
import com.mna.gui.widgets.PlayerInventoryButton;
import com.mna.interop.CuriosInterop;
import com.mna.items.ItemInit;
import com.mna.items.base.IRadialInventorySelect;
import com.mna.items.constructs.BellOfBidding;
import com.mna.items.manaweaving.ItemManaweaverWand;
import com.mna.items.ritual.PractitionersPouch;
import com.mna.items.sorcery.SpellBook;
import com.mna.network.ClientMessageDispatcher;
import com.mna.network.CurioCastSlotType;
import com.mna.network.messages.to_server.PossessionInputMessage;
import com.mna.particles.types.movers.ParticleBezierMover;
import com.mna.particles.types.movers.ParticleOrbitMover;
import com.mna.spells.crafting.SpellRecipe;
import com.mna.tools.DidYouKnowHelper;
import com.mna.tools.PossessionHelper;
import com.mna.tools.math.MathUtils;
import com.mna.tools.render.MARenderTypes;
import com.mna.tools.render.MultiblockRenderer;
import com.mna.tools.render.WorldRenderUtils;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.HashMap;
import java.util.LinkedList;
import java.util.Optional;
import java.util.Map.Entry;
import net.minecraft.ChatFormatting;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.MultiBufferSource.BufferSource;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.Tuple;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DropExperienceBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FogType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.client.event.MovementInputUpdateEvent;
import net.neoforged.neoforge.client.event.RenderBlockScreenEffectEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.InputEvent.InteractionKeyMappingTriggered;
import net.neoforged.neoforge.client.event.InputEvent.MouseScrollingEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent.Stage;
import net.neoforged.neoforge.client.event.ScreenEvent.Init.Post;
import net.neoforged.neoforge.client.event.ViewportEvent.ComputeFogColor;
import net.neoforged.neoforge.client.event.ViewportEvent.RenderFog;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;
import net.neoforged.bus.api.SubscribeEvent;
import com.mna.port.capabilities.Opt;
import org.apache.commons.lang3.mutable.MutableBoolean;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.lwjgl.glfw.GLFW;
import top.theillusivec4.curios.api.CuriosApi;
import com.mna.port.Curios;
import top.theillusivec4.curios.api.SlotResult;
import top.theillusivec4.curios.api.SlotTypePreset;
import com.mna.port.Effects;
import com.mna.port.capabilities.Opt;

public class ClientEventHandler {
    private static boolean toolMenuKeyWasDown;
    private static boolean uiModifierKeyWasDown;
    private static boolean beltInventoryKeyWasDown;
    private static boolean beltSpellKeyWasDown;
    private static boolean handSpellKeyWasDown;
    private static boolean backSpellKeyWasDown;
    private static boolean anySpellKeyWasDown;
    private static boolean spellChordModifierKeyWasUp;
    private static boolean[] slotKeysWereDown = new boolean[]{false, false, false, false, false, false, false, false, false, false};
    public static boolean shiftPressed = false;
    private static float fogAmount = 0.0F;
    private static float fogDecay = 0.01F;
    public static int decrementFog = 0;
    public static float[] fogColor = new float[]{1.0F, 1.0F, 1.0F};
    private static long spaceTapTimer = 0L;
    private static boolean lastTickJump = false;
    private static Entity cachedRenderEntity = null;
    private static final ResourceLocation oredict_ores = ResourceLocation.fromNamespaceAndPath("forge", "ores");

    public static void setFogAmount(float amount) {
        fogAmount = amount;
        decrementFog = 20;
    }

    public static float getFogAmount() {
        return fogAmount;
    }

    public static void wipeOpen() {
        while (KeybindInit.RadialMenuOpen.get().consumeClick()) {
        }
    }

    @SubscribeEvent
    public static void handleKeys(ClientTickEvent.Post ev) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen == null) {
            handleRadialKeyDown();
            handleUIModifierKeyDown();
            handleSpellBookChordsKeyDown();
            handleBeltBagKeyDown();
            handleCurioCastKeysDown();
        } else {
            toolMenuKeyWasDown = true;
            uiModifierKeyWasDown = true;
            spellChordModifierKeyWasUp = true;
            beltInventoryKeyWasDown = false;
            handSpellKeyWasDown = false;
            beltSpellKeyWasDown = false;
            backSpellKeyWasDown = false;
            anySpellKeyWasDown = false;

            for (int i = 0; i < slotKeysWereDown.length; i++) {
                slotKeysWereDown[i] = true;
            }
        }
    }

    private static void handleSpellBookChordsKeyDown() {
        Minecraft mc = Minecraft.getInstance();
        boolean spellChordModifierKeyIsDown = KeybindInit.SpellBookChord.get().isDown();
        if (spellChordModifierKeyIsDown) {
            if (spellChordModifierKeyWasUp) {
                HUDOverlayRenderer.instance.isRenderingSpellBookChords = !HUDOverlayRenderer.instance.isRenderingSpellBookChords;
                spellChordModifierKeyWasUp = false;
            }
        } else {
            spellChordModifierKeyWasUp = true;
        }

        if (HUDOverlayRenderer.instance.isRenderingSpellBookChords) {
            KeyMapping[] slotKeyBinds = mc.options.keyHotbarSlots;

            for (int i = 0; i < slotKeyBinds.length; i++) {
                boolean slotKeyDown = slotKeyBinds[i].isDown();
                if (slotKeyDown != slotKeysWereDown[i]) {
                    while (slotKeyBinds[i].consumeClick()) {
                    }

                    ItemStack mainHandItem = mc.player.getMainHandItem();
                    ItemStack offHandItem = mc.player.getOffhandItem();
                    InteractionHand hand = null;
                    ItemStack inHand = ItemStack.EMPTY;
                    if (mainHandItem.getItem() instanceof SpellBook) {
                        inHand = mainHandItem;
                        hand = InteractionHand.MAIN_HAND;
                    } else if (offHandItem.getItem() instanceof SpellBook) {
                        inHand = offHandItem;
                        hand = InteractionHand.OFF_HAND;
                    }

                    if (!inHand.isEmpty() && hand != null) {
                        SpellBook.setSlot(mc.player, inHand, i, hand, null, true);
                    }

                    HUDOverlayRenderer.instance.isRenderingSpellBookChords = false;
                    spellChordModifierKeyWasUp = true;
                }

                slotKeysWereDown[i] = slotKeyDown;
            }
        }
    }

    private static void handleUIModifierKeyDown() {
        Minecraft mc = Minecraft.getInstance();
        boolean uiModifierKeyIsDown = KeybindInit.InventoryItemOpen.get().isDown();
        if (uiModifierKeyIsDown != uiModifierKeyWasDown) {
            ClientMessageDispatcher.sendItemUIOpenMessage(uiModifierKeyIsDown);
            Opt.of(PlayerMagicProvider.get(mc.player)).ifPresent(m -> m.setModifierPressed(uiModifierKeyIsDown));
        }

        uiModifierKeyWasDown = uiModifierKeyIsDown;
    }

    private static void handleBeltBagKeyDown() {
        boolean keyDown = KeybindInit.OpenBeltPouch.get().isDown();
        if (keyDown != beltInventoryKeyWasDown) {
            ClientMessageDispatcher.sendOpenBeltSlotMessage();
        }

        beltInventoryKeyWasDown = keyDown;
    }

    private static void handleCurioCastKeysDown() {
        boolean keyDown = KeybindInit.CastAnySlot.get().isDown();
        if (keyDown && keyDown != anySpellKeyWasDown) {
            ClientMessageDispatcher.sendCurioCastMessage(CurioCastSlotType.FIRST_FOUND);
        }

        anySpellKeyWasDown = keyDown;
        keyDown = KeybindInit.CastHandSlot.get().isDown();
        if (keyDown && keyDown != handSpellKeyWasDown) {
            ClientMessageDispatcher.sendCurioCastMessage(CurioCastSlotType.SPELL);
        }

        handSpellKeyWasDown = keyDown;
        keyDown = KeybindInit.CastBackSlot.get().isDown();
        if (keyDown && keyDown != backSpellKeyWasDown) {
            ClientMessageDispatcher.sendCurioCastMessage(CurioCastSlotType.BACK);
        }

        backSpellKeyWasDown = keyDown;
        keyDown = KeybindInit.CastBeltSlot.get().isDown();
        if (keyDown && keyDown != beltSpellKeyWasDown) {
            ClientMessageDispatcher.sendCurioCastMessage(CurioCastSlotType.BELT);
        }

        beltSpellKeyWasDown = keyDown;
    }

    private static void handleRadialKeyDown() {
        Minecraft mc = Minecraft.getInstance();
        boolean toolMenuKeyIsDown = KeybindInit.RadialMenuOpen.get().isDown();
        if (toolMenuKeyIsDown && !toolMenuKeyWasDown) {
            while (KeybindInit.RadialMenuOpen.get().consumeClick()) {
                if (mc.screen == null) {
                    ItemStack inHand = mc.player.getMainHandItem();
                    if (inHand.getItem() instanceof SpellBook) {
                        mc.setScreen(new SpellRadialSelect(InteractionHand.MAIN_HAND, null));
                    } else if (inHand.getItem() == ItemInit.MODIFIER_BOOK.get()) {
                        mc.setScreen(new ModifierRadialSelect(false));
                    } else if (inHand.getItem() == ItemInit.ENDER_DISK.get()) {
                        mc.setScreen(new EnderDiscPatternRadialSelect(false));
                    } else if (inHand.getItem() instanceof PractitionersPouch) {
                        mc.setScreen(new RitualKitRadialSelect(false));
                    } else if (inHand.getItem() instanceof BellOfBidding) {
                        mc.setScreen(new BellOfBiddingRadialSelect(false));
                    } else if (inHand.getItem() instanceof ItemManaweaverWand) {
                        mc.setScreen(new ManaweavingWandRadialSelect(false));
                    } else if (inHand.getItem() instanceof IRadialInventorySelect radial) {
                        mc.setScreen(new ItemstackRadialSelect(false).setOverrideStackCount(radial.capacity()).showFullTooltip(radial.showFullTooltip()));
                    }

                    if (mc.screen == null) {
                        inHand = mc.player.getOffhandItem();
                        if (inHand.getItem() instanceof SpellBook) {
                            mc.setScreen(new SpellRadialSelect(InteractionHand.OFF_HAND, null));
                        } else if (inHand.getItem() == ItemInit.MODIFIER_BOOK.get()) {
                            mc.setScreen(new ModifierRadialSelect(true));
                        } else if (inHand.getItem() == ItemInit.ENDER_DISK.get()) {
                            mc.setScreen(new EnderDiscPatternRadialSelect(true));
                        } else if (inHand.getItem() instanceof PractitionersPouch) {
                            mc.setScreen(new RitualKitRadialSelect(true));
                        } else if (inHand.getItem() instanceof BellOfBidding) {
                            mc.setScreen(new BellOfBiddingRadialSelect(true));
                        } else if (inHand.getItem() instanceof ItemManaweaverWand) {
                            mc.setScreen(new ManaweavingWandRadialSelect(true));
                        } else if (inHand.getItem() instanceof IRadialInventorySelect) {
                            mc.setScreen(new ItemstackRadialSelect(true).setOverrideStackCount(((IRadialInventorySelect)inHand.getItem()).capacity()));
                        }
                    }

                    if (mc.screen == null) {
                        Optional<SlotResult> curio = CuriosInterop.GetSingleItem(mc.player, SpellBook.class);
                        if (curio.isPresent()) {
                            mc.setScreen(new SpellRadialSelect(InteractionHand.OFF_HAND, curio.get().slotContext()));
                        }
                    }
                }
            }
        }

        toolMenuKeyWasDown = toolMenuKeyIsDown;
    }

    @SubscribeEvent
    public static void clientTick(ClientTickEvent.Post event) {
        if (!Minecraft.getInstance().isPaused()) {
            Player player = ManaAndArtifice.instance.proxy.getClientPlayer();
            if (player != null) {
                DidYouKnowHelper.CheckAndShowDidYouKnow(player, "helptip.mna.pretty_models");
                Level world = ManaAndArtifice.instance.proxy.getClientWorld();
                renderWellsprings(world, player);
                if (player.hasEffect(Effects.holder(EffectInit.SNOWBLIND.get()))) {
                    fogDecay = 0.01F;
                    if (fogAmount < fogDecay * 2.0F) {
                        fogAmount = fogDecay * 2.0F;
                    }

                    Vec3 pos = player.position();
                    Vec3 lastPos = ManaAndArtifice.instance.proxy.getClientLastTickPosition();
                    lastPos = new Vec3(lastPos.x, 0.0, lastPos.z);
                    pos = new Vec3(pos.x, 0.0, pos.z);
                    if (lastPos != Vec3.ZERO) {
                        double dist = pos.distanceToSqr(lastPos);
                        if (dist > 0.078) {
                            double amount = (dist - 0.078) * 10.0;
                            if (fogAmount < amount) {
                                fogAmount = (float)amount;
                            }
                        }
                    }

                    if (fogAmount > 2.0F) {
                        fogAmount = 2.0F;
                    }
                } else {
                    fogDecay = 0.01F;
                }
            }

            if (fogAmount > 0.0F && decrementFog-- < 0) {
                fogAmount = fogAmount - fogDecay;
            }

            ManaAndArtifice.instance.proxy.incrementTick();
            if (player != null) {
                Level world = ManaAndArtifice.instance.proxy.getClientWorld();
                if (player.hasEffect(Effects.holder(EffectInit.CHOOSING_WELLSPRING.get()))) {
                    Opt.of(WorldMagicProvider.get(world))
                        .ifPresent(
                            m -> {
                                int distx = GeneralConfigValues.WellspringDistance;
                                int halfDist = distx / 2;
                                HashMap<BlockPos, WellspringNode> nodes = m.getWellspringRegistry().getNearbyNodes(player.blockPosition(), 50, distx + halfDist);
                                Vec3 start = player.position();

                                for (Entry<BlockPos, WellspringNode> entry : nodes.entrySet()) {
                                    BlockPos targetPos = entry.getKey();
                                    Vec3 targetVec3d = new Vec3(targetPos.getX(), player.getY() + 1.0, targetPos.getZ());
                                    Vec3 dir = targetVec3d.subtract(start).normalize();
                                    WellspringNode node = entry.getValue();
                                    MAParticleType particle = null;
                                    if (node.isClaimed()) {
                                        int[] color = node.getAffinity().getShiftAffinity().getColor();
                                        particle = new MAParticleType(ParticleInit.SPARKLE_VELOCITY.get()).setColor(color[0], color[1], color[2]);
                                    } else {
                                        particle = new MAParticleType(ParticleInit.SPARKLE_VELOCITY.get()).setColor(255, 255, 255);
                                    }

                                    particle.setScale(0.05F);
                                    world.addParticle(
                                        particle,
                                        player.getX() + dir.x() + Math.random() * 0.2 - 0.1,
                                        player.getY() + 1.0 + dir.y() + Math.random() * 0.2 - 0.1,
                                        player.getZ() + dir.z() + Math.random() * 0.2 - 0.1,
                                        dir.x,
                                        dir.y,
                                        dir.z
                                    );
                                }
                            }
                        );
                }

                if (player.hasEffect(Effects.holder(EffectInit.COLD_DARK.get()))) {
                    fogAmount = 0.95F;
                    fogColor[0] = 0.05F;
                    fogColor[1] = 0.05F;
                    fogColor[2] = 0.05F;
                }

                if (player.hasEffect(Effects.holder(EffectInit.ELDRIN_SIGHT.get())) && ManaAndArtifice.instance.proxy.getGameTicks() % 80L == 0L) {
                    ClientMessageDispatcher.requestWardData(new AABB(player.blockPosition()).inflate(2.0));
                }
            }
        }
    }

    private static void renderWellsprings(Level world, Player player) {
        Opt.of(WorldMagicProvider.get(world))
            .ifPresent(
                m -> m.getWellspringRegistry()
                    .getNearbyNodes(player.blockPosition(), 0, 32)
                    .forEach(
                        (pos, node) -> {
                            if (node.isClaimed() || player.hasEffect(Effects.holder(EffectInit.ELDRIN_SIGHT.get())) || player.hasEffect(Effects.holder(EffectInit.WELLSPRING_SIGHT.get()))) {
                                if (!node.hasForcedYLevel() || !(Math.abs(player.getY() - node.getYLevel()) > 32.0)) {
                                    Affinity aff = node.getAffinity().getShiftAffinity();
                                    double yPos = node.hasForcedYLevel() ? node.getYLevel() : player.getY();
                                    int[] colors = aff.getColor();
                                    int[] sparkleColors = null;
                                    float scale = 1.0F;
                                    float strength = node.getStrength();
                                    float spread = strength / 25.0F / 2.0F;
                                    float lightSpread = spread;
                                    int affPfxAmount = 2;
                                    float lightScale = 1.0F;
                                    float beamVelUp = 0.1F;
                                    int lightLifetime = 20;
                                    float[] velocities = new float[]{0.0F, 0.2F, 0.0F};
                                    Vec3 llPos = new Vec3(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
                                    MAParticleType type = null;
                                    switch (aff) {
                                        case FIRE:
                                        case HELLFIRE:
                                            type = ParticleInit.FLAME.get();
                                            scale = 0.3F;
                                            break;
                                        case WATER:
                                        case ICE:
                                            type = ParticleInit.WATER.get();
                                            scale = 0.02F + (float)Math.random() * 0.04F;
                                            spread = (float)(spread + 0.35);
                                            lightScale = 0.75F;
                                            break;
                                        case EARTH:
                                            type = ParticleInit.DUST.get();
                                            scale = 0.1F + (float)(Math.random() * 0.2F) * spread;
                                            velocities = new float[]{0.0F, -0.13F, 0.0F};
                                            sparkleColors = new int[]{54, 33, 5};
                                            colors = new int[]{28, 85, 17};
                                            affPfxAmount = 3;
                                            lightScale = 0.625F * spread + 0.1F;
                                            lightLifetime = 20;
                                            beamVelUp = 0.01F;
                                            lightSpread = 0.02F * spread;
                                            if (Math.random() < spread + 0.25F) {
                                                world.addParticle(
                                                    new MAParticleType(ParticleInit.EARTH.get())
                                                        .setPhysics(false)
                                                        .setMaxAge(60)
                                                        .setScale(0.1F)
                                                        .setMover(new ParticleOrbitMover(llPos.x(), yPos, llPos.z(), 0.1, -0.025, 1.0F * spread)),
                                                    llPos.x(),
                                                    yPos - 3.0 + Math.random() * 10.0,
                                                    llPos.z(),
                                                    0.0,
                                                    0.0,
                                                    0.0
                                                );
                                            }
                                            break;
                                        case WIND:
                                            type = ParticleInit.AIR_ORBIT.get();
                                            affPfxAmount = (int)Math.ceil(8.0F * spread);
                                            scale = 0.2F;
                                            sparkleColors = new int[]{20, 20, 20};
                                            colors = new int[]{40, 40, 40};
                                            velocities = new float[]{0.3F, 0.2F, spread * 2.0F};
                                            lightScale = 0.5F * spread + 0.15F;
                                            beamVelUp = 0.2F;
                                            spread *= 0.0F;
                                            break;
                                        case ENDER:
                                            type = ParticleInit.ENDER_VELOCITY.get();
                                            scale = 0.3F;
                                            lightScale = 0.4F;
                                            lightSpread = 0.5F - lightSpread;
                                            spread = 0.5F - spread;
                                            world.addParticle(
                                                new MAParticleType(ParticleInit.ENDER_VELOCITY.get())
                                                    .setPhysics(false)
                                                    .setMaxAge(60)
                                                    .setScale(0.1F)
                                                    .setMover(
                                                        new ParticleOrbitMover(
                                                            llPos.x(), yPos, llPos.z(), Math.random() * 0.1, Math.random() * 0.07, 0.4
                                                        )
                                                    ),
                                                llPos.x(),
                                                yPos - 3.0 + Math.random() * 10.0,
                                                llPos.z(),
                                                0.0,
                                                0.0,
                                                0.0
                                            );
                                            break;
                                        case ARCANE:
                                            type = ParticleInit.ARCANE_MAGELIGHT.get();
                                            scale = 0.15F;
                                            affPfxAmount = 3;
                                            colors = new int[]{102, 32, 232};
                                            lightSpread = 0.05F;
                                            if (player.level().getGameTime() % 20L == 0L) {
                                                world.addParticle(
                                                    new MAParticleType(ParticleInit.TRAIL_ORBIT.get())
                                                        .setColor(colors[0], colors[1], colors[2])
                                                        .setPhysics(false)
                                                        .setMaxAge(60),
                                                    llPos.x(),
                                                    yPos - 4.0,
                                                    llPos.z(),
                                                    0.25,
                                                    0.25,
                                                    spread
                                                );
                                            }
                                    }

                                    if (aff != Affinity.UNKNOWN) {
                                        for (int i = 0; i < 15; i++) {
                                            world.addParticle(
                                                new MAParticleType(ParticleInit.LIGHT_VELOCITY.get())
                                                    .setScale(lightScale)
                                                    .setColor(colors[0], colors[1], colors[2])
                                                    .setMaxAge(lightLifetime),
                                                llPos.x() - lightSpread + Math.random() * lightSpread * 2.0,
                                                yPos - 3.0 + Math.random() * 10.0,
                                                llPos.z() - lightSpread + Math.random() * lightSpread * 2.0,
                                                0.0,
                                                beamVelUp,
                                                0.0
                                            );
                                        }
                                    }

                                    if (type != null) {
                                        for (int i = 0; i < affPfxAmount; i++) {
                                            MAParticleType particle = new MAParticleType(type).setScale(scale).setPhysics(false);
                                            if (sparkleColors != null) {
                                                particle.setColor(sparkleColors[0], sparkleColors[1], sparkleColors[2]);
                                            }

                                            world.addParticle(
                                                particle,
                                                llPos.x() - spread + Math.random() * spread * 2.0,
                                                yPos - 3.0 + Math.random() * 10.0,
                                                llPos.z() - spread + Math.random() * spread * 2.0,
                                                velocities[0],
                                                velocities[1],
                                                velocities[2]
                                            );
                                        }
                                    }

                                    if (player.level().getGameTime() % 20L == 0L) {
                                        if (!node.hasForcedYLevel()) {
                                            world.addParticle(
                                                new MAParticleType(ParticleInit.TRAIL_ORBIT.get())
                                                    .setPhysics(false)
                                                    .setMaxAge(100)
                                                    .setColor(colors[0], colors[1], colors[2])
                                                    .setScale(0.2F),
                                                llPos.x(),
                                                yPos - 10.0,
                                                llPos.z(),
                                                0.25,
                                                0.25,
                                                0.95
                                            );
                                        } else {
                                            int rnd = (int)(Math.random() * 4.0);
                                            Vec3 start = new Vec3(llPos.x() - 0.5, yPos - 2.0, llPos.z() - 0.5);
                                            Vec3 end = null;
                                            Vec3 control_a = null;
                                            Vec3 control_b = null;
                                            switch (rnd) {
                                                case 0:
                                                    end = new Vec3(llPos.x(), yPos + 2.0, llPos.z() + 5.0);
                                                    control_a = new Vec3(llPos.x(), yPos + 4.0, llPos.z() + 1.0);
                                                    control_b = new Vec3(llPos.x(), yPos + 4.0, llPos.z() + 3.0);
                                                    break;
                                                case 1:
                                                    end = new Vec3(llPos.x() + 5.0, yPos + 2.0, llPos.z());
                                                    control_a = new Vec3(llPos.x() + 1.0, yPos + 4.0, llPos.z());
                                                    control_b = new Vec3(llPos.x() + 3.0, yPos + 4.0, llPos.z());
                                                    break;
                                                case 2:
                                                    end = new Vec3(llPos.x() - 5.0, yPos + 2.0, llPos.z());
                                                    control_a = new Vec3(llPos.x() - 1.0, yPos + 4.0, llPos.z());
                                                    control_b = new Vec3(llPos.x() - 3.0, yPos + 4.0, llPos.z());
                                                    break;
                                                case 3:
                                                    end = new Vec3(llPos.x(), yPos + 2.0, llPos.z() - 5.0);
                                                    control_a = new Vec3(llPos.x(), yPos + 4.0, llPos.z() - 1.0);
                                                    control_b = new Vec3(llPos.x(), yPos + 4.0, llPos.z() - 3.0);
                                            }

                                            world.addParticle(
                                                new MAParticleType(ParticleInit.TRAIL_BEZIER.get())
                                                    .setColor(colors[0], colors[1], colors[2])
                                                    .setMaxAge(30)
                                                    .setAgePadding(5)
                                                    .setScale(0.2F)
                                                    .setMover(new ParticleBezierMover(start, end, control_a, control_b)),
                                                start.x,
                                                start.y,
                                                start.z,
                                                end.x,
                                                end.y,
                                                end.z
                                            );
                                        }
                                    }
                                }
                            }
                        }
                    )
            );
    }

    @SubscribeEvent
    public static void entityTick(EntityTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc != null && mc.player != null && event.getEntity() instanceof net.minecraft.world.entity.LivingEntity living) {
            if (living != mc.player) {
                MobEffectInstance eldrinSight = mc.player.getEffect(Effects.holder(EffectInit.ELDRIN_SIGHT.get()));
                MobEffectInstance senseLife = mc.player.getEffect(Effects.holder(EffectInit.SENSE_LIFE.get()));
                int range = 0;
                if (eldrinSight != null) {
                    range = 256;
                } else if (senseLife != null) {
                    range = 64 * (senseLife.getAmplifier() + 1);
                }

                if (range != 0) {
                    if (!(living.distanceToSqr(mc.player) > range)) {
                        MobEffectInstance existingEffect = living.getEffect(MobEffects.GLOWING);
                        if (existingEffect == null || existingEffect.getDuration() < 5) {
                            living.addEffect(new MobEffectInstance(MobEffects.GLOWING, 20, 0, false, false));
                        }
                    }
                }
            }
        }
    }

    @SubscribeEvent
    public static void onMouseClick(InteractionKeyMappingTriggered event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null) {
            MobEffectInstance posession = mc.player.getEffect(Effects.holder(EffectInit.POSSESSION.get()));
            if (event.isAttack() && posession != null && posession.getAmplifier() > 0) {
                event.setCanceled(true);
                ClientMessageDispatcher.sendPosessionClickInput();
            }
        }
    }

    @SubscribeEvent
    public static void onMouseWheel(MouseScrollingEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null) {
            if (mc.player.isUsingItem()) {
                ItemStack using = mc.player.getUseItem();
                ISpellDefinition recipe = null;
                if (using.getItem() instanceof SpellBook) {
                    recipe = SpellRecipe.fromNBT(((SpellBook)using.getItem()).getSpellCompound(using, mc.player));
                } else if (using.getItem() instanceof ICanContainSpell) {
                    recipe = ((ICanContainSpell)using.getItem()).getSpell(using);
                }

                if (recipe != null && recipe.isValid() && recipe.isChanneled()) {
                    event.setCanceled(true);
                    float maximum = recipe.getShape().getValue(Attribute.RANGE);
                    Opt.of(PlayerMagicProvider.get(mc.player)).ifPresent(m -> {
                        float delta = (float)event.getScrollDeltaY();
                        m.offsetFocusDistance(delta, maximum);
                        ClientMessageDispatcher.sendPlayerFocusDistanceChange(delta, maximum);
                    });
                }
            }
        }
    }

    @SubscribeEvent
    public static void playerInputEvent(MovementInputUpdateEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null) {
            if (spaceTapTimer > 0L) {
                spaceTapTimer--;
            }

            if (mc.player.hasEffect(Effects.holder(EffectInit.CONFUSION.get())) && GeneralConfigValues.ConfuseAffectsPlayers) {
                event.getInput().forwardImpulse = -event.getInput().forwardImpulse;
                event.getInput().leftImpulse = -event.getInput().leftImpulse;
            }

            MobEffectInstance posession = mc.player.getEffect(Effects.holder(EffectInit.POSSESSION.get()));
            if (posession != null && posession.getAmplifier() > 0) {
                ClientMessageDispatcher.sendPosessionMovementInput(
                    event.getInput().up ? 1.0F : (event.getInput().down ? -1.0F : 0.0F),
                    event.getInput().left ? 1.0F : (event.getInput().right ? -1.0F : 0.0F),
                    event.getInput().jumping,
                    event.getInput().shiftKeyDown,
                    mc.player.getYRot(),
                    mc.player.yHeadRot,
                    mc.player.getXRot()
                );
                PossessionInputMessage msg = PossessionInputMessage.movement(
                    event.getInput().up ? 1.0F : (event.getInput().down ? -1.0F : 0.0F),
                    event.getInput().left ? 1.0F : (event.getInput().right ? -1.0F : 0.0F),
                    event.getInput().jumping,
                    event.getInput().shiftKeyDown,
                    mc.player.getYRot(),
                    mc.player.yHeadRot,
                    mc.player.getXRot()
                );
                if (mc.player.getPersistentData().contains("posessed_entity_id")) {
                    int id = mc.player.getPersistentData().getInt("posessed_entity_id");
                    Entity e = mc.player.level().getEntity(id);
                    if (e != null && e instanceof Mob) {
                        PossessionHelper.handleRemoteInput(msg, mc.player, (Mob)e);
                    }
                }
            }

            if (!mc.player.onGround() && event.getInput().jumping && mc.player.noJumpDelay == 0) {
                ItemStack boots = mc.player.getItemBySlot(EquipmentSlot.FEET);
                int enchLevel = boots.getEnchantmentLevel(EnchantmentInit.CLOUDSTEP.asHolder());
                if (!boots.isEmpty() && enchLevel > 0) {
                    mc.player.noJumpDelay = 10;
                    ClientMessageDispatcher.sendPlayerJump();
                }
            }

            if (!lastTickJump && event.getInput().jumping && mc.player.getActiveEffects().stream().anyMatch(e -> e.getEffect() instanceof IDoubleTapEndEarly)) {
                if (spaceTapTimer == 0L) {
                    spaceTapTimer = 7L;
                } else {
                    EffectHelper.removeDoubleTapEvents(mc.player);
                    ClientMessageDispatcher.sendRequestEndControlEffectEarlyMessage();
                    spaceTapTimer = 0L;
                }
            }

            lastTickJump = event.getInput().jumping;
            int mask = InputDisabler.getDisableInputMask(event.getEntity());
            IPlayerMagic magic = Opt.of(PlayerMagicProvider.get(mc.player)).orElse(null);
            boolean teleporting = magic == null ? false : magic.getIsTeleporting() || magic.getTeleportElapsedTicks() > 0;
            if ((mask & IInputDisable.InputMask.MOVEMENT.mask()) != 0 || teleporting) {
                event.getInput().up = false;
                event.getInput().down = false;
                event.getInput().left = false;
                event.getInput().right = false;
                event.getInput().jumping = false;
                event.getInput().forwardImpulse = 0.0F;
                event.getInput().leftImpulse = 0.0F;
                event.getInput().shiftKeyDown = false;
            } else if ((mask & IInputDisable.InputMask.JUMP.mask()) != 0 || teleporting) {
                event.getInput().jumping = false;
                event.getInput().shiftKeyDown = false;
            }
        }
    }

    public static boolean isKeyDown(KeyMapping keybind) {
        if (keybind.isUnbound()) {
            return false;
        }

        boolean isDown = false;
        switch (keybind.getKey().getType()) {
            case KEYSYM:
                isDown = InputConstants.isKeyDown(Minecraft.getInstance().getWindow().getWindow(), keybind.getKey().getValue());
                break;
            case MOUSE:
                isDown = GLFW.glfwGetMouseButton(Minecraft.getInstance().getWindow().getWindow(), keybind.getKey().getValue()) == 1;
        }

        return isDown && keybind.getKeyConflictContext().isActive() && keybind.getKeyModifier().isActive(keybind.getKeyConflictContext());
    }

    @SubscribeEvent
    public static void onRenderWorldLast(RenderLevelStageEvent rwl) {
        if (rwl.getStage() == Stage.AFTER_PARTICLES) {
            PoseStack matrixStack = rwl.getPoseStack();
            Minecraft mc = Minecraft.getInstance();
            Vec3 projectedView = mc.gameRenderer.getMainCamera().getPosition();
            BufferSource buffers = mc.renderBuffers().bufferSource();
            matrixStack.pushPose();
            matrixStack.translate(-projectedView.x, -projectedView.y, -projectedView.z);
            renderMarkingRunes(mc, matrixStack, projectedView, buffers);
            renderWardedBlocks(mc.level, rwl.getPartialTick().getGameTimeDeltaPartialTick(true), matrixStack, buffers, mc.player);
            renderConstructWorldDiagnostics(mc, matrixStack, projectedView, buffers);
            MobEffectInstance inst = mc.player.getEffect(Effects.holder(EffectInit.DIVINATION.get()));
            if (inst != null) {
                renderNearbyOres(mc, matrixStack, projectedView, buffers, inst.getAmplifier() + 2);
            }

            matrixStack.popPose();
            matrixStack.pushPose();
            matrixStack.translate(-projectedView.x, -projectedView.y, -projectedView.z);
            renderDistantWellsprings(mc.level, mc.getTimer().getGameTimeDeltaPartialTick(true), matrixStack, buffers, mc.player);
            matrixStack.popPose();
            buffers.endBatch();
        }
    }

    private static void renderWardedBlocks(Level world, float partialTicks, PoseStack matrixStack, MultiBufferSource buffers, Player player) {
        VertexConsumer consumer = buffers.getBuffer(MARenderTypes.entityTranslucent(MARenderTypes.TEXTURE_WARD));
        ManaAndArtifice.instance.proxy.getWardRenderers().forEach((pos, dur) -> {
            BlockPos bp = BlockPos.of(pos);
            if (bp.distToCenterSqr(player.position()) < 512.0) {
                BlockState state = world.getBlockState(bp);
                VoxelShape collision = state.getShape(world, bp);
                AABB bounds = null;
                if (collision.isEmpty()) {
                    bounds = MathUtils.createInclusiveBB(bp, bp);
                } else {
                    bounds = collision.bounds().move(bp);
                }

                int alpha = dur > 20 ? 255 : (int)Math.floor(255.0F * (dur.intValue() / 20.0F));
                WorldRenderUtils.renderWardBox(matrixStack, consumer, bounds.inflate(0.005), alpha);
            }
        });
    }

    private static void renderDistantWellsprings(Level world, float partialTicks, PoseStack matrixStack, MultiBufferSource buffer, Player player) {
        Opt.of(WorldMagicProvider.get(world))
            .ifPresent(
                m -> m.getWellspringRegistry()
                    .getNearbyNodes(player.blockPosition(), 0, 128)
                    .forEach(
                        (pos, node) -> {
                            if (node.isClaimed() || player.hasEffect(Effects.holder(EffectInit.ELDRIN_SIGHT.get())) || player.hasEffect(Effects.holder(EffectInit.WELLSPRING_SIGHT.get()))) {
                                if (!node.hasForcedYLevel() || !(Math.abs(player.getY() - node.getYLevel()) > 32.0)) {
                                    BlockPos adjPos = new BlockPos(pos.getX(), player.blockPosition().getY(), pos.getZ());
                                    double dist = Math.sqrt(player.blockPosition().distSqr(adjPos));
                                    Affinity aff = node.getAffinity().getShiftAffinity();
                                    int alpha = 176;
                                    int distFalloff = 12;
                                    int distFalloffStart = 38;
                                    int height = 13;
                                    if (dist < distFalloffStart && aff != Affinity.ENDER && aff != Affinity.UNKNOWN) {
                                        double distAdjusted = distFalloffStart - dist;
                                        double distPct = 1.0 - distAdjusted / distFalloff;
                                        alpha = (int)(alpha * distPct);
                                        if (alpha < 0) {
                                            alpha = 0;
                                        }
                                    }

                                    if (!node.hasForcedYLevel()) {
                                        height = 255;
                                    }

                                    int[] color = aff.getColor();
                                    double yPos = node.hasForcedYLevel() ? node.getYLevel() - 4 : 0.0;
                                    Vec3 llPos = new Vec3(pos.getX() + 0.5, yPos, pos.getZ() + 0.5);
                                    matrixStack.pushPose();
                                    matrixStack.translate(llPos.x, llPos.y, llPos.z);
                                    WorldRenderUtils.renderBeam(
                                        world,
                                        partialTicks,
                                        matrixStack,
                                        buffer,
                                        15728640,
                                        llPos,
                                        llPos.add(0.0, height, 0.0),
                                        1.0F,
                                        color,
                                        alpha,
                                        0.25F,
                                        MARenderTypes.RITUAL_BEAM_RENDER_TYPE
                                    );
                                    matrixStack.popPose();
                                }
                            }
                        }
                    )
            );
    }

    private static void renderConstructWorldDiagnostics(Minecraft mc, PoseStack matrixStack, Vec3 projectedView, BufferSource buffers) {
        Construct c = HUDOverlayRenderer.instance.getTrackedConstruct();
        if (c != null) {
            LinkedList<ConstructDiagnostics.TaskHistoryEntry> taskHistory = c.getDiagnostics().getTaskHistory();
            if (taskHistory.size() != 0) {
                int drawDist = 4096;
                float opacity = 1.0F;
                float opacityDecrease = 0.9F / taskHistory.size();
                RenderSystem.disableDepthTest();

                for (int i = taskHistory.size() - 1; i >= 0; i--) {
                    matrixStack.pushPose();
                    ConstructDiagnostics.TaskHistoryEntry mostRecentTask = taskHistory.get(i);
                    float[] color = mostRecentTask.colorFromStatusCode();
                    if (mostRecentTask.getEntityID() > 0) {
                        if (cachedRenderEntity == null || cachedRenderEntity.getId() != mostRecentTask.getEntityID()) {
                            cachedRenderEntity = mc.level.getEntity(mostRecentTask.getEntityID());
                        }

                        if (cachedRenderEntity != null && cachedRenderEntity.isAlive() && mc.player.distanceToSqr(cachedRenderEntity) < drawDist) {
                            LevelRenderer.renderLineBox(
                                matrixStack,
                                buffers.getBuffer(MARenderTypes.MARKING_RUNE_MARK),
                                new AABB(cachedRenderEntity.blockPosition()).deflate(0.375),
                                color[0],
                                color[1],
                                color[2],
                                opacity
                            );
                        }
                    }

                    if (mostRecentTask.getArea() != null
                        && mc.player.distanceToSqr(mostRecentTask.getArea().getCenter()) < drawDist + Math.pow(mostRecentTask.getArea().getSize() / 2.0, 2.0)) {
                        LevelRenderer.renderLineBox(
                            matrixStack, buffers.getBuffer(MARenderTypes.MARKING_RUNE_MARK), mostRecentTask.getArea(), color[0], color[1], color[2], opacity
                        );
                    }

                    if (mostRecentTask.getPos() != null && mc.player.distanceToSqr(mostRecentTask.getPos()) < drawDist) {
                        LevelRenderer.renderLineBox(
                            matrixStack,
                            buffers.getBuffer(MARenderTypes.MARKING_RUNE_MARK),
                            new AABB(BlockPos.containing(mostRecentTask.getPos())).deflate(0.375),
                            color[0],
                            color[1],
                            color[2],
                            opacity
                        );
                    }

                    opacity -= opacityDecrease;
                    matrixStack.popPose();
                }

                Vec3 targetPos = c.getDiagnostics().getMovePos();
                if (targetPos != null && mc.player.distanceToSqr(targetPos) < drawDist && mc.player.distanceToSqr(c) < drawDist) {
                    VertexConsumer consumer = buffers.getBuffer(MARenderTypes.MARKING_RUNE_MARK);
                    BlockPos blockPos = BlockPos.containing(targetPos);
                    LevelRenderer.renderLineBox(matrixStack, consumer, new AABB(blockPos).deflate(0.375), 1.0F, 1.0F, 1.0F, 1.0F);
                    targetPos = Vec3.atCenterOf(blockPos);
                    Matrix4f positions = matrixStack.last().pose();
                    Matrix3f normals = matrixStack.last().normal();
                    Vec3 cPos = c.position();
                    consumer.addVertex(positions, (float)cPos.x, (float)cPos.y, (float)cPos.z)
                        .setColor(1, 1, 1, 1)
                        .setNormal(matrixStack.last(), 1.0F, 0.0F, 0.0F)
                        ;
                    consumer.addVertex(positions, (float)targetPos.x, (float)targetPos.y, (float)targetPos.z)
                        .setColor(1, 1, 1, 1)
                        .setNormal(matrixStack.last(), 1.0F, 0.0F, 0.0F)
                        ;
                }

                RenderSystem.enableDepthTest();
            }
        }
    }

    private static void renderMarkingRunes(Minecraft mc, PoseStack matrixStack, Vec3 projectedView, BufferSource buffers) {
        int drawDist = 4096;
        ItemStack mainHand = mc.player.getMainHandItem();
        ItemStack offHand = mc.player.getOffhandItem();
        DirectionalPoint mainHandPos = null;
        DirectionalPoint offhandPos = null;
        AABB renderBounds = null;
        boolean render = false;
        boolean drawMainHand = false;
        boolean drawOffHand = false;
        if (mainHand.getItem() instanceof IAreaItem<?> mhAreaItem) {
            renderBounds = mhAreaItem.getBounds(mainHand);
            if (renderBounds != null) {
                renderBounds = renderBounds.expandTowards(1.0, 1.0, 1.0);
                render = true;
                drawMainHand = true;
                drawOffHand = true;
            }
        } else if (offHand.getItem() instanceof IAreaItem<?> ohAreaItem) {
            renderBounds = ohAreaItem.getBounds(offHand);
            if (renderBounds != null) {
                renderBounds = renderBounds.expandTowards(1.0, 1.0, 1.0);
                render = true;
                drawMainHand = true;
                drawOffHand = true;
            }
        } else {
            if (mainHand.getItem() instanceof IPositionalItem<?> mhPosItem) {
                mainHandPos = mhPosItem.getDirectionalPoint(mainHand);
                render = true;
            }

            if (offHand.getItem() instanceof IPositionalItem<?> ohPosItem) {
                offhandPos = ohPosItem.getDirectionalPoint(offHand);
                render = true;
            }
        }

        if (render) {
            RenderSystem.disableDepthTest();
            if (mainHandPos != null
                && mainHandPos.isValid()
                && mc.player.distanceToSqr(mainHandPos.getPosition().getX(), mainHandPos.getPosition().getY(), mainHandPos.getPosition().getZ())
                    < drawDist) {
                Direction face = mainHandPos.getDirection();
                WorldRenderUtils.renderAxisPoint(
                    matrixStack, buffers.getBuffer(MARenderTypes.MARKING_RUNE_AREA), mainHandPos.getPosition(), face, 0.0F, 1.0F, 0.0F, 0.25F
                );
                drawMainHand = true;
            }

            if (offhandPos != null
                && offhandPos.isValid()
                && mc.player.distanceToSqr(offhandPos.getPosition().getX(), offhandPos.getPosition().getY(), offhandPos.getPosition().getZ())
                    < drawDist) {
                Direction face = offhandPos.getDirection();
                WorldRenderUtils.renderAxisPoint(
                    matrixStack, buffers.getBuffer(MARenderTypes.MARKING_RUNE_AREA), offhandPos.getPosition(), face, 1.0F, 0.0F, 0.0F, 0.25F
                );
                drawOffHand = true;
            }

            if (drawMainHand && drawOffHand) {
                if (renderBounds == null) {
                    renderBounds = MathUtils.createInclusiveBB(mainHandPos.getPosition(), offhandPos.getPosition());
                }

                VertexConsumer consumer = buffers.getBuffer(MARenderTypes.MARKING_RUNE_AREA);
                WorldRenderUtils.renderAxisBox(matrixStack, consumer, renderBounds);
            }

            RenderSystem.enableDepthTest();
        }
    }

    private static void renderNearbyOres(Minecraft mc, PoseStack matrixStack, Vec3 projectedView, BufferSource buffers, int radius) {
        ItemStack offhand = mc.player.getOffhandItem();
        boolean searchOffhand = offhand.getItem() instanceof BlockItem;
        BlockPos offset = BlockPos.containing(mc.player.getForward().normalize().scale(radius));
        BlockPos origin = mc.player.blockPosition().offset(offset);

        for (int x = -radius; x <= radius; x++) {
            for (int y = -radius; y <= radius; y++) {
                for (int z = -radius; z <= radius; z++) {
                    BlockPos target = origin.offset(x, y, z);
                    BlockState state = mc.level.getBlockState(target);
                    if (searchOffhand && state.getBlock() == ((BlockItem)offhand.getItem()).getBlock()
                        || !searchOffhand && (state.getBlock() instanceof DropExperienceBlock || MATags.isBlockIn(state.getBlock(), oredict_ores))) {
                        LevelRenderer.renderLineBox(matrixStack, buffers.getBuffer(MARenderTypes.MARKING_RUNE_MARK), new AABB(target), 1.0F, 1.0F, 1.0F, 1.0F);
                    }
                }
            }
        }
    }

    @SubscribeEvent
    public static void onRenderOverlay(RenderBlockScreenEffectEvent event) {
        if (event.getBlockState().getBlock() == Blocks.FIRE) {
            Entity ridingEntity = event.getPlayer().getVehicle();
            if (ridingEntity != null && ridingEntity instanceof BubbleBoat && ((BubbleBoat)ridingEntity).isBrimstone()) {
                event.setCanceled(true);
            } else if (event.getPlayer().getItemBySlot(EquipmentSlot.HEAD).getItem() == ItemInit.BRIMSTONE_BOAT.get()) {
                event.setCanceled(true);
            } else if (Curios.findFirstCurio(event.getPlayer(), ItemInit.EMBERGLOW_BRACELET.get()).isPresent()) {
                event.setCanceled(true);
            } else if (ItemInit.DEMON_ARMOR_CHEST.get().isSetEquipped(event.getPlayer())) {
                event.setCanceled(true);
            }
        }
    }

    @SubscribeEvent
    public static void onInventoryGuiInit(Post evt) {
        Screen screen = evt.getScreen();
        if (screen instanceof InventoryScreen || screen instanceof CreativeModeInventoryScreen) {
            boolean isCreative = screen instanceof CreativeModeInventoryScreen;
            Tuple<Integer, Integer> offsets = PlayerInventoryButton.getOffsets(isCreative);
            int x = (Integer)offsets.getA();
            int y = (Integer)offsets.getB();
            int textureOffsetX = 6;
            AbstractContainerScreen<?> gui = (AbstractContainerScreen<?>)screen;
            if (HUDOverlayRenderer.instance.getPinnedrecipe() != null || HUDOverlayRenderer.instance.getConstructDisplay().isValid()) {
                evt.addListener(
                    new PlayerInventoryButton(
                        gui, gui.getGuiLeft() + x, gui.height / 2 + y, 5, 10, textureOffsetX, 27, 10, GuiTextures.Widgets.WIDGETS, button -> {
                            HUDOverlayRenderer.instance.setPinnedRecipe(null);
                            if (HUDOverlayRenderer.instance.getTrackedConstruct() != null) {
                                HUDOverlayRenderer.instance.getTrackedConstruct().setRequestingDiagnostics(false);
                                HUDOverlayRenderer.instance.setTrackedConstruct(null);
                            }

                            button.active = false;
                            button.visible = false;
                        }, Component.translatable("gui.mna.clear_pinned_prompt")
                    )
                );
            }

            if (MultiblockRenderer.hasMultiblock) {
                evt.addListener(
                    new PlayerInventoryButton(
                        gui,
                        gui.getGuiLeft() + x,
                        gui.height / 2 + y + 10,
                        5,
                        5,
                        textureOffsetX,
                        47,
                        5,
                        GuiTextures.Widgets.WIDGETS,
                        button -> MultiblockRenderer.setMultiblock(null, null, true),
                        Component.translatable("gui.mna.clear_multiblock_prompt")
                    )
                );
                evt.addListener(
                    new PlayerInventoryButton(
                        gui,
                        gui.getGuiLeft() + x,
                        gui.height / 2 + y + 20,
                        5,
                        5,
                        textureOffsetX,
                        57,
                        5,
                        GuiTextures.Widgets.WIDGETS,
                        button -> MultiblockRenderer.toggleLowestLayerMode(),
                        Component.translatable("gui.mna.multiblock_mode_prompt")
                    )
                );
            }
        }
    }

    @SubscribeEvent
    public static void onFogRenderEvent(RenderFog event) {
        if (event.getCamera().getFluidInCamera() == FogType.LAVA) {
            Minecraft mc = Minecraft.getInstance();
            if (ItemInit.DEMON_ARMOR_CHEST.get().isSetEquipped(mc.player)
                || CuriosInterop.IsItemInCurioSlot(ItemInit.EMBERGLOW_BRACELET.get(), mc.player, SlotTypePreset.BRACELET)) {
                event.setNearPlaneDistance(-8.0F);
                event.setFarPlaneDistance(192.0F);
                event.setCanceled(true);
            }
        }

        if (event.getCamera().getFluidInCamera() == FogType.WATER) {
            Minecraft mc = Minecraft.getInstance();
            Opt.of(PlayerProgressionProvider.get(mc.player)).ifPresent(p -> {
                if (p.getAlliedFaction() == Factions.UNDEAD) {
                    event.setNearPlaneDistance(-8.0F);
                    event.setFarPlaneDistance(192.0F);
                    event.setCanceled(true);
                }
            });
        }

        if (fogAmount > 0.0F) {
            float f1 = Mth.lerp(Math.min(1.0F, fogAmount), event.getFarPlaneDistance(), 5.0F);
            float f2 = 0.0F;
            float f3 = f1 * 0.8F;
            RenderSystem.setShaderFogStart(f2);
            RenderSystem.setShaderFogEnd(f3);
        }
    }

    @SubscribeEvent
    public static void onFogColor(ComputeFogColor event) {
        if (fogAmount > 0.0F) {
            event.setRed(fogColor[0]);
            event.setGreen(fogColor[1]);
            event.setBlue(fogColor[2]);
        }
    }

    @SubscribeEvent
    public static void onTooltipRender(ItemTooltipEvent event) {
        Level world = ManaAndArtifice.instance.proxy.getClientWorld();
        if (world != null) {
            if (event.getItemStack().getItem() instanceof IRelic relic) {
                Component c = relic.getHoverAddition(event.getItemStack(), world, event.getToolTip(), event.getFlags());
                if (c != null) {
                    event.getToolTip().add(1, c);
                }
            }

            if (event.getItemStack().getItem() instanceof ITieredItem item) {
                if (com.mna.port.Nbt.hasTag(event.getItemStack()) && com.mna.port.Nbt.getTag(event.getItemStack()).contains("hideTier")) {
                    return;
                }

                int tier = item.getTier(world, event.getItemStack());
                if (tier == -2) {
                    event.getToolTip().add(Component.translatable("gui.mna.item-tier.none").withStyle(ChatFormatting.GREEN));
                } else {
                    MutableBoolean metTier = new MutableBoolean(false);
                    if (tier > 0) {
                        Player clientPlayer = ManaAndArtifice.instance.proxy.getClientPlayer();
                        if (clientPlayer != null) {
                            Opt.of(PlayerProgressionProvider.get(clientPlayer)).ifPresent(p -> {
                                if (p.getTier() >= tier) {
                                    metTier.setTrue();
                                }
                            });
                        }

                        event.getToolTip()
                            .add(
                                Component.translatable("gui.mna.item-tier", new Object[]{tier})
                                    .withStyle(metTier.getValue() ? ChatFormatting.GREEN : ChatFormatting.RED)
                            );
                    } else {
                        event.getToolTip().add(Component.translatable("gui.mna.item-tier.none").withStyle(ChatFormatting.GREEN));
                    }
                }
            }
        }
    }

    @SubscribeEvent
    public static void onClientRecipesUpdated(net.neoforged.neoforge.client.event.RecipesUpdatedEvent event) {
        com.mna.recipes.AMRecipeBase.syncFromRecipeManager(event.getRecipeManager());
    }
}
