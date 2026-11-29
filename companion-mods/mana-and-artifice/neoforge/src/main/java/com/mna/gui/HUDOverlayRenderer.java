package com.mna.gui;

import com.mna.api.affinity.Affinity;
import com.mna.api.cantrips.ICantrip;
import com.mna.api.capabilities.IPlayerMagic;
import com.mna.api.capabilities.resource.ICastingResourceGuiProvider;
import com.mna.api.config.ClientConfigValues;
import com.mna.api.guidebook.RecipeRendererBase;
import com.mna.api.items.ChargeableItem;
import com.mna.api.items.inventory.ISpellBookInventory;
import com.mna.api.spells.adjusters.SpellCastStage;
import com.mna.cantrips.CantripRegistry;
import com.mna.capabilities.playerdata.magic.PlayerMagicProvider;
import com.mna.capabilities.playerdata.magic.resources.CastingResourceGuiRegistry;
import com.mna.effects.EffectInit;
import com.mna.entities.constructs.animated.Construct;
import com.mna.gui.widgets.entity.ConstructDiagnosticsDisplay;
import com.mna.items.sorcery.SpellBook;
import com.mna.spells.SpellCaster;
import com.mna.spells.crafting.SpellRecipe;
import com.mna.tools.math.MathUtils;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import com.mojang.datafixers.util.Pair;
import com.mojang.math.Axis;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Map.Entry;
import java.util.stream.Collectors;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor.ARGB32;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent.Pre;
import com.mna.port.capabilities.Opt;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import com.mna.port.capabilities.Opt;
import net.neoforged.neoforge.items.IItemHandlerModifiable;
import org.apache.commons.lang3.mutable.MutableFloat;
import org.joml.Matrix4f;
import top.theillusivec4.curios.api.CuriosApi;
import com.mna.port.Curios;
import com.mna.port.Effects;
import com.mna.port.capabilities.Opt;

public class HUDOverlayRenderer {
    private Minecraft mc;
    private RecipeRendererBase pinnedRecipe;
    private ConstructDiagnosticsDisplay pinnedDiagnostics;
    private int cantripTimer = 0;
    private int cantripTimerMax = 1;
    private int unlockTimer = 0;
    private int unlockTimerMax = 1;
    private boolean showTimerBar = true;
    private String castingCantrip = null;
    private float cantripAlpha = 0.0F;
    public boolean isRenderingSpellBookChords = false;
    private float newEntryUnlockedTextAlpha = 0.0F;
    protected int screenWidth;
    protected int screenHeight;
    // the HUD layers can render before FMLClientSetupEvent runs, so the instance exists up front
    public static HUDOverlayRenderer instance = new HUDOverlayRenderer();
    private static final int NUMBER_WIDTH = 6;
    private static final int NUMBER_HEIGHT = 10;

    public HUDOverlayRenderer() {
        this.mc = Minecraft.getInstance();
        this.pinnedDiagnostics = new ConstructDiagnosticsDisplay(0, 0, null);
    }

    @SubscribeEvent(receiveCanceled = true, priority = EventPriority.LOWEST)
    @OnlyIn(Dist.CLIENT)
    public static void onRenderGameOverlay(Pre event) {
        Player entityPlayerSP = instance.mc.player;
        instance.screenWidth = instance.mc.getWindow().getGuiScaledWidth();
        instance.screenHeight = instance.mc.getWindow().getGuiScaledHeight();
        if (entityPlayerSP != null) {
            if (!entityPlayerSP.isAlive()) {
                instance.setPinnedRecipe(null);
                instance.setTrackedConstruct(null);
            }

            if (!entityPlayerSP.hasEffect(Effects.holder(EffectInit.MIND_VISION.get())) && !entityPlayerSP.hasEffect(Effects.holder(EffectInit.POSSESSION.get()))) {
                if (instance.renderColdDarkFade(instance.mc.getWindow().getGuiScaledWidth(), instance.mc.getWindow().getGuiScaledHeight(), event.getGuiGraphics())
                    || instance.renderTeleportHud(instance.mc.getWindow().getGuiScaledWidth(), instance.mc.getWindow().getGuiScaledHeight(), event.getGuiGraphics())) {
                    event.setCanceled(true);
                    Minecraft.getInstance().setScreen(null);
                }
            } else {
                MutableComponent prompt = Component.translatable("gui.mna.doublejumptoexitprompt");
                int x = instance.mc.getWindow().getGuiScaledWidth() / 2;
                int y = instance.mc.getWindow().getGuiScaledHeight() - 9 - 5;
                event.getGuiGraphics().drawCenteredString(instance.mc.font, prompt, x, y, ChatFormatting.GOLD.getColor());
                event.setCanceled(true);
            }
        }
    }

    @SubscribeEvent
    @OnlyIn(Dist.CLIENT)
    public static void onClientTick(ClientTickEvent.Post event) {
        if (instance.cantripTimer > 0) {
            instance.cantripTimer--;
            if (instance.cantripTimer <= 10) {
                instance.cantripAlpha -= 0.1F;
            } else if (instance.cantripTimer >= instance.cantripTimerMax - 10) {
                instance.cantripAlpha += 0.1F;
            }

            if (instance.cantripTimer == 0) {
                instance.castingCantrip = null;
            }
        }

        if (instance.unlockTimer > 0) {
            instance.unlockTimer--;
            if (instance.unlockTimer <= 10) {
                instance.newEntryUnlockedTextAlpha -= 0.1F;
            } else if (instance.unlockTimer >= instance.unlockTimerMax - 10) {
                instance.newEntryUnlockedTextAlpha += 0.1F;
            }
        }
    }

    public void renderHUD(GuiGraphics pGuiGraphics, int screenWidth, int screenHeight, float partialTicks) {
        Player player = this.mc.player;
        Font fr = this.mc.font;
        IPlayerMagic magic = Opt.of(PlayerMagicProvider.get(player)).orElse(null);
        if (magic != null && magic.isMagicUnlocked()) {
            Pair<Integer, Integer> coord = this.getHudCoordinates(screenWidth, screenHeight);
            int yPos = (Integer)coord.getSecond();
            int xPos = (Integer)coord.getFirst();
            RenderSystem.setShader(GameRenderer::getRendertypeTranslucentShader);
            RenderSystem.setShaderTexture(0, GuiTextures.Hud.BARS);
            this.renderManaBar(pGuiGraphics, xPos, yPos, magic, this.mc.player, partialTicks);
            if (ClientConfigValues.HudAffinity) {
                this.renderAffinity(pGuiGraphics, magic, fr, screenWidth, screenHeight);
            }
        }
    }

    private Pair<Integer, Integer> getHudCoordinates(int screenWidth, int screenHeight) {
        int UIWidth = 170;
        int UIHeight = 35;
        switch (ClientConfigValues.HudPosition) {
            case BottomCenter:
                return new Pair(screenWidth / 2 - UIWidth / 2, screenHeight - UIHeight - 45);
            case BottomLeft:
                return new Pair(10, screenHeight - UIHeight);
            case BottomRight:
                return new Pair(screenWidth - UIWidth, screenHeight - UIHeight);
            case MiddleLeft:
                if (this.pinnedRecipe != null) {
                    return new Pair(-10, screenHeight / 2 + (int)(this.pinnedRecipe.getHeight() * this.getPinSizeScale()) / 2);
                }

                return new Pair(-10, screenHeight / 2 - UIHeight / 2);
            case MiddleRight:
                return new Pair(screenWidth - UIWidth, screenHeight / 2 - UIHeight / 2);
            case TopCenter:
                return new Pair(screenWidth / 2 - UIWidth / 2, 1);
            case TopRight:
                return new Pair(screenWidth - UIWidth, 1);
            case TopLeft:
            default:
                return new Pair(-10, 1);
        }
    }

    private float getPinSizeScale() {
        return ClientConfigValues.PinnedRecipeScale == ClientConfigValues.PinnedRecipeSize.Small
            ? 0.35F
            : (ClientConfigValues.PinnedRecipeScale == ClientConfigValues.PinnedRecipeSize.Medium ? 0.55F : 0.75F);
    }

    public void renderPinnedRecipe(GuiGraphics pGuiGraphics, int screenWidth, int screenHeight) {
        if (this.pinnedRecipe != null && this.mc.player != null) {
            float scale = this.getPinSizeScale();
            float yPos = screenHeight / 2 - this.pinnedRecipe.getHeight() * scale / 2.0F;
            this.pinnedRecipe.setScale(scale);
            this.pinnedRecipe.setX(0);
            this.pinnedRecipe.setY((int)yPos);
            this.pinnedRecipe.render(pGuiGraphics, 0, 0, 0.0F);
            RenderSystem.disableDepthTest();
        }
    }

    public void renderPinnedDiagnostics(GuiGraphics pGuiGraphics, int screenWidth, int screenHeight) {
        if (this.pinnedDiagnostics.isValid() && this.mc.player != null) {
            float yPos = screenHeight / 2 - this.pinnedDiagnostics.getHeight() / 2;
            this.pinnedDiagnostics.setX(0);
            this.pinnedDiagnostics.setY((int)yPos);
            this.pinnedDiagnostics.render(pGuiGraphics, 0, 0, 0.0F);
            RenderSystem.disableDepthTest();
        }
    }

    private void renderManaBar(GuiGraphics pGuiGraphics, int xPos, int yPos, IPlayerMagic magic, Player player, float partialTicks) {
        if (!(magic.getCastingResource().getMaxAmount() <= 0.0F)) {
            ICastingResourceGuiProvider provider = CastingResourceGuiRegistry.Instance.getGuiProvider(magic.getCastingResource().getRegistryName());
            pGuiGraphics.pose().pushPose();
            pGuiGraphics.pose().translate(xPos, yPos, 0.0F);
            int var22 = 14;
            int var23 = 6;
            pGuiGraphics.fill(
                var22 + provider.getFillStartX(),
                var23 + provider.getFillStartY(),
                var22 + provider.getFillStartX() + provider.getFillWidth(),
                var23 + provider.getFillStartY() + provider.getFillHeight(),
                2130706432
            );
            int scaledManaBarWidth = (int)(magic.getCastingResource().getAmount() / magic.getCastingResource().getMaxAmount() * provider.getFillWidth());
            pGuiGraphics.pose().pushPose();
            if (scaledManaBarWidth > 0) {
                pGuiGraphics.fill(
                    var22 + provider.getFillStartX(),
                    var23 + provider.getFillStartY(),
                    var22 + provider.getFillStartX() + scaledManaBarWidth,
                    var23 + provider.getFillStartY() + provider.getFillHeight(),
                    provider.getBarColor()
                );
                SpellRecipe mainHand = null;
                SpellRecipe offHand = null;
                if (player.getMainHandItem().getItem() instanceof SpellBook) {
                    mainHand = SpellRecipe.fromNBT(((SpellBook)player.getMainHandItem().getItem()).getSpellCompound(player.getMainHandItem(), player));
                } else {
                    mainHand = SpellRecipe.fromNBT(com.mna.port.Nbt.getTag(player.getMainHandItem()));
                }

                if (player.getOffhandItem().getItem() instanceof SpellBook) {
                    offHand = SpellRecipe.fromNBT(((SpellBook)player.getOffhandItem().getItem()).getSpellCompound(player.getOffhandItem(), player));
                } else {
                    offHand = SpellRecipe.fromNBT(com.mna.port.Nbt.getTag(player.getOffhandItem()));
                }

                if (mainHand != null && mainHand.isValid()) {
                    SpellCaster.applyAdjusters(player.getMainHandItem(), player, InteractionHand.MAIN_HAND, false, mainHand, SpellCastStage.CALCULATING_MANA_COST);
                }

                if (mainHand != null && offHand.isValid()) {
                    SpellCaster.applyAdjusters(player.getOffhandItem(), player, InteractionHand.OFF_HAND, false, offHand, SpellCastStage.CALCULATING_MANA_COST);
                }

                float manaCost = mainHand.getManaCost() + offHand.getManaCost();
                if (manaCost > 0.0F) {
                    float manaCostPct = MathUtils.clamp01(manaCost / magic.getCastingResource().getMaxAmount());
                    int color = provider.getBarManaCostEstimateColor();
                    if (manaCost > magic.getCastingResource().getAmount()) {
                        color = 16711680;
                    }

                    int blitWidth = (int)(provider.getFrameWidth() * manaCostPct);
                    int startX = Math.max(var22 + provider.getFillStartX() + scaledManaBarWidth - blitWidth, var22 + provider.getFillStartX());
                    pGuiGraphics.fill(
                        startX, var23 + provider.getFillStartY(), startX + blitWidth, var23 + provider.getFillStartY() + provider.getFillHeight(), color
                    );
                    RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
                }
            }

            RenderSystem.setShader(GameRenderer::getRendertypeTranslucentShader);
            int m = (int)((float)magic.getMagicXP() / magic.getXPForLevel(magic.getMagicLevel() + 1) * provider.getFillWidth());
            pGuiGraphics.fill(
                var22 + provider.getXPBarOffsetX(),
                var23 + provider.getXPBarOffsetY(),
                var22 + provider.getXPBarOffsetX() + m,
                var23 + provider.getXPBarOffsetY() + provider.getXPBarHeight(),
                provider.getXPBarColor()
            );
            RenderSystem.setShaderTexture(0, provider.getTexture());
            pGuiGraphics.blit(
                GuiTextures.Hud.BARS, var22, var23, provider.getFrameU(), provider.getFrameV(), provider.getFrameWidth(), provider.getFrameHeight()
            );
            int lcs = this.getLowChargeItemStatus();
            if (lcs != 0) {
                int delta = (provider.getFrameHeight() - provider.getFillHeight()) / 2 + provider.getLowChargeOffsetY();
                int v = lcs == 2 ? 18 : 0;
                pGuiGraphics.blit(GuiTextures.Hud.BARS, var22 + provider.getFrameWidth() + 2, var23 + delta, 20, 18, 230.0F, v, 20, 18, 256, 256);
            }

            int l = magic.getMagicLevel();
            int digitOffset = 0;
            List<Integer> digits = new ArrayList<>();

            while (l > 0) {
                int digit = l % 10;
                l /= 10;
                digits.add(digit);
            }

            int levelXOffset = digits.size() == 1 ? 4 : 0;
            int offsetY = 0;
            switch (ClientConfigValues.HudPosition) {
                case BottomCenter:
                case BottomLeft:
                case BottomRight:
                    offsetY = -30;
                default:
                    for (int i = digits.size() - 1; i >= 0; i--) {
                        int u = 250;
                        int v = 10 * digits.get(i);
                        pGuiGraphics.blit(
                            GuiTextures.Hud.BARS,
                            var22 + provider.getLevelDisplayX() + digitOffset + levelXOffset,
                            var23 + provider.getLevelDisplayY() + offsetY,
                            u,
                            v,
                            6,
                            10
                        );
                        digitOffset += 7;
                    }

                    ItemStack deco = provider.getBadgeItem();
                    if (!deco.isEmpty()) {
                        pGuiGraphics.renderItem(deco, provider.getBadgeItemOffsetX(), provider.getBadgeItemOffsetY());
                    }

                    pGuiGraphics.pose().popPose();
                    Font fr = this.mc.font;
                    String s = String.format("%.2f / %.2f", magic.getCastingResource().getAmount(), magic.getCastingResource().getMaxAmount());
                    int textWidth = fr.width(s);
                    int textX = var22 + provider.getResourceNumericOffsetX() + provider.getFillWidth() / 2 - textWidth / 2;
                    pGuiGraphics.drawString(fr, s, textX, var23 + provider.getResourceNumericOffsetY(), provider.getResourceNumericTextColor(), false);
                    if (this.newEntryUnlockedTextAlpha > 0.0F) {
                        s = Component.translatable("gui.mna.codex_entry_unlocked").getString();
                        textWidth = fr.width(s);
                        textX = var22 + provider.getLevelDisplayX() + digitOffset + levelXOffset + 4;
                        int textY = var23 + provider.getLevelDisplayY() + offsetY + (offsetY < 0 ? 2 : 4);
                        RenderSystem.enableBlend();
                        RenderSystem.defaultBlendFunc();
                        pGuiGraphics.fill(
                            textX - 3, textY - 3, textX + textWidth + 2, textY + 9 + 2, 0 | (int)(255.0F * this.newEntryUnlockedTextAlpha / 2.0F) << 24
                        );
                        pGuiGraphics.drawString(fr, s, textX, textY, 15194046 | (int)(255.0F * this.newEntryUnlockedTextAlpha) << 24, false);
                    }

                    pGuiGraphics.pose().popPose();
            }
        }
    }

    private int getLowChargeItemStatus() {
        MutableFloat lowestPct = new MutableFloat(1.0F);
        this.mc.player.getInventory().armor.stream().forEach(isx -> lowestPct.setValue(Math.min(lowestPct.getValue(), this.getChargePct(isx))));
        this.mc.player.getInventory().items.stream().forEach(isx -> lowestPct.setValue(Math.min(lowestPct.getValue(), this.getChargePct(isx))));
        var lazyCurios = Curios.getEquippedCurios(this.mc.player);
        if (lazyCurios.isPresent()) {
            IItemHandlerModifiable curios = lazyCurios.resolve().get().getEquippedCurios();

            for (int i = 0; i < curios.getSlots(); i++) {
                ItemStack is = curios.getStackInSlot(i);
                lowestPct.setValue(Math.min(lowestPct.getValue(), this.getChargePct(is)));
            }
        }

        if (lowestPct.getValue() == 0.0F) {
            return 2;
        } else {
            return lowestPct.getValue() < 0.1F ? 1 : 0;
        }
    }

    private float getChargePct(ItemStack is) {
        if (is.getItem() instanceof ChargeableItem) {
            ChargeableItem ci = (ChargeableItem)is.getItem();
            return ci.getMana(is) / ci.getMaxMana();
        } else {
            return 1.0F;
        }
    }

    void renderAffinity(GuiGraphics pGuiGraphics, IPlayerMagic magic, Font fr, int screenWidth, int screenHeight) {
        Minecraft mc = Minecraft.getInstance();
        if (fr == null) {
            fr = mc.font;
        }

        if (magic == null) {
            Player p = mc.player;
            if (p == null) {
                return;
            }

            Opt<IPlayerMagic> cap = Opt.of(PlayerMagicProvider.get(p));
            if (!cap.isPresent()) {
                return;
            }

            magic = cap.resolve().get();
        }

        List<Entry<Affinity, Float>> affs = magic.getSortedAffinityDepths()
            .entrySet()
            .stream()
            .filter(e -> e.getKey() == e.getKey().getShiftAffinity())
            .limit(3L)
            .collect(Collectors.toList());
        Pair<Integer, Integer> coords = instance.getHudCoordinates(screenWidth, screenHeight);
        int x = (Integer)coords.getFirst() + 35;
        int y = (Integer)coords.getSecond() + 32;
        boolean above = ClientConfigValues.HudPosition == ClientConfigValues.HudPos.BottomCenter
            || ClientConfigValues.HudPosition == ClientConfigValues.HudPos.BottomLeft
            || ClientConfigValues.HudPosition == ClientConfigValues.HudPos.BottomRight;
        if (above) {
            y = (Integer)coords.getSecond() - 9;
        }

        if (instance.newEntryUnlockedTextAlpha > 0.0F) {
            int amt = 9 + 6;
            if (above) {
                y -= amt;
            } else {
                y += amt;
            }
        }

        for (Entry<Affinity, Float> aff : affs) {
            ItemStack affStack = GuiTextures.affinityIcons.get(aff.getKey());
            if (!affStack.isEmpty()) {
                pGuiGraphics.renderItem(affStack, x, y);
                String s = String.format("%.1f%%", aff.getValue());
                pGuiGraphics.drawCenteredString(fr, s, x + 16 + fr.width(s) / 2, y + 4, 14737632);
                x += 45;
            }
        }
    }

    public void setPinnedRecipe(RecipeRendererBase renderer) {
        this.pinnedRecipe = renderer;
    }

    public void setTrackedConstruct(Construct construct) {
        this.pinnedDiagnostics.setConstruct(construct);
    }

    public Construct getTrackedConstruct() {
        return this.pinnedDiagnostics.getConstruct();
    }

    public void setCastingCantrip(String cantrip, int timer) {
        this.castingCantrip = cantrip;
        if (timer == 0) {
            this.cantripTimer = 60;
            this.showTimerBar = false;
        } else {
            this.cantripTimer = timer;
            this.cantripTimerMax = Math.max(timer, 1);
        }

        this.cantripAlpha = 0.0F;
    }

    public void showCodexEntriesUnlocked() {
        this.newEntryUnlockedTextAlpha = 0.0F;
        this.unlockTimer = 200;
        this.unlockTimerMax = 200;
    }

    public void renderCantripTimer(GuiGraphics pGuiGraphics, int screenWidth, int screenHeight, float partialTicks) {
        if (this.castingCantrip != null) {
            Optional<ICantrip> cantrip = CantripRegistry.INSTANCE.getCantrip(ResourceLocation.parse(this.castingCantrip));
            if (cantrip != null && cantrip.isPresent()) {
                RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
                int x = screenWidth / 2 - GuiTextures.Cantrip_Icon_Size.x / 2;
                int y = screenHeight / 2 - GuiTextures.Cantrip_Icon_Size.y;
                float alphaF = MathUtils.clamp01(this.cantripAlpha);
                int alpha = (int)(255.0F * alphaF);
                RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, alphaF);
                pGuiGraphics.blit(
                    cantrip.get().getIcon(),
                    x,
                    y,
                    0,
                    0.0F,
                    0.0F,
                    GuiTextures.Cantrip_Icon_Size.x,
                    GuiTextures.Cantrip_Icon_Size.y,
                    GuiTextures.Cantrip_Icon_Size.x,
                    GuiTextures.Cantrip_Icon_Size.y
                );
                if (this.showTimerBar) {
                    y += GuiTextures.Cantrip_Icon_Size.y + 10;
                    float pct = (this.cantripTimer + partialTicks) / this.cantripTimerMax;
                    this.renderTimer(pGuiGraphics, pct, alpha, x, y, GuiTextures.Cantrip_Icon_Size.x, 0, 0, 255);
                }

                RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
            }
        }
    }

    public void renderCenteredTimer(GuiGraphics pGuiGraphics, float pct, int alpha, int screenWidth, int screenHeight, int width, int r, int g, int b) {
        this.renderTimer(pGuiGraphics, pct, alpha, screenWidth / 2 - width / 2, screenHeight / 2 + 10, width, r, g, b);
    }

    private void renderTimer(GuiGraphics pGuiGraphics, float pct, int alpha, int x, int y, int width, int r, int g, int b) {
        pGuiGraphics.fill(x, y, (int)(x + width * pct), y + 3, ARGB32.color(255, r, g, b));
    }

    protected boolean renderColdDarkFade(int width, int height, GuiGraphics pGuiGraphics) {
        if (this.mc.player.hasEffect(Effects.holder(EffectInit.COLD_DARK.get()))) {
            int delay = 50;
            int fadeTime = 100;
            int duration = this.mc.player.getEffect(Effects.holder(EffectInit.COLD_DARK.get())).getDuration();
            if (duration < delay + fadeTime) {
                RenderSystem.disableDepthTest();
                float opacity = (float)(fadeTime - (duration - delay)) / fadeTime;
                if (opacity > 1.0F) {
                    opacity = 1.0F;
                }

                int color = (int)(255.0F * opacity) << 24 | 1052704;
                pGuiGraphics.fill(0, 0, width, height, color);
                RenderSystem.enableDepthTest();
            }

            return true;
        } else {
            return false;
        }
    }

    protected boolean renderTeleportHud(int width, int height, GuiGraphics pGuiGraphics) {
        Minecraft mc = Minecraft.getInstance();
        IPlayerMagic playerMagic = Opt.of(PlayerMagicProvider.get(mc.player)).orElse(null);
        if (playerMagic != null && playerMagic.getTeleportElapsedTicks() != 0) {
            long gameTime = mc.player.level().getGameTime();
            int transitionTicks = playerMagic.getTeleportElapsedTicks();
            int transitionDuration = playerMagic.getTeleportTotalTicks();
            int endFadeTicks = Math.max(transitionDuration - 40, transitionDuration);
            float warpPct = (float)transitionTicks / transitionDuration;
            float portalAlpha = (float)Math.max(transitionTicks - (transitionDuration - endFadeTicks), 0) / endFadeTicks;
            long angle = gameTime * 10L;
            float size = Math.max(width, height) * warpPct;
            RenderSystem.disableDepthTest();
            int color = (int)(89.25 * warpPct) << 24;
            pGuiGraphics.fill(0, 0, width, height, color);
            RenderSystem.enableDepthTest();
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
            pGuiGraphics.pose().pushPose();
            pGuiGraphics.pose().translate(width / 2, height / 2, 0.0F);
            pGuiGraphics.pose().mulPose(Axis.ZN.rotationDegrees((float)angle));
            float pX1 = -size;
            float pY1 = -size;
            float pX2 = size;
            float pY2 = size;
            float pMinU = 0.0F;
            float pMaxU = 1.0F;
            float pMinV = 0.0F;
            float pMaxV = 1.0F;
            float pBlitOffset = 0.0F;
            RenderSystem.setShaderTexture(0, GuiTextures.Overlay.TELEPORTING);
            RenderSystem.setShader(GameRenderer::getPositionTexShader);
            RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, (1.0F - portalAlpha) * 0.5F);
            Matrix4f matrix4f = pGuiGraphics.pose().last().pose();
            BufferBuilder bufferbuilder = Tesselator.getInstance().begin(Mode.QUADS, DefaultVertexFormat.POSITION_TEX);
            bufferbuilder.addVertex(matrix4f, pX1, pY1, pBlitOffset).setUv(pMinU, pMinV);
            bufferbuilder.addVertex(matrix4f, pX1, pY2, pBlitOffset).setUv(pMinU, pMaxV);
            bufferbuilder.addVertex(matrix4f, pX2, pY2, pBlitOffset).setUv(pMaxU, pMaxV);
            bufferbuilder.addVertex(matrix4f, pX2, pY1, pBlitOffset).setUv(pMaxU, pMinV);
            BufferUploader.drawWithShader(bufferbuilder.buildOrThrow());
            RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
            pGuiGraphics.pose().popPose();
            return true;
        } else {
            return false;
        }
    }

    protected void renderTextureOverlay(ResourceLocation pTextureLocation, float pAlpha) {
        RenderSystem.disableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShader(GameRenderer::getPositionTexShader);
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, pAlpha);
        RenderSystem.setShaderTexture(0, pTextureLocation);
        BufferBuilder bufferbuilder = Tesselator.getInstance().begin(Mode.QUADS, DefaultVertexFormat.POSITION_TEX);
        bufferbuilder.addVertex(0.0F, (float)this.screenHeight, -90.0F).setUv(0.0F, 1.0F);
        bufferbuilder.addVertex((float)this.screenWidth, (float)this.screenHeight, -90.0F).setUv(1.0F, 1.0F);
        bufferbuilder.addVertex((float)this.screenWidth, 0.0F, -90.0F).setUv(1.0F, 0.0F);
        bufferbuilder.addVertex(0.0F, 0.0F, -90.0F).setUv(0.0F, 0.0F);
        BufferUploader.drawWithShader(bufferbuilder.buildOrThrow());
        RenderSystem.depthMask(true);
        RenderSystem.enableDepthTest();
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
    }

    protected void renderSpellBookChordsHud(Player player, GuiGraphics pGuiGraphics) {
        if (this.isRenderingSpellBookChords) {
            IPlayerMagic magic = Opt.of(PlayerMagicProvider.get(player)).orElse(null);
            if (magic != null) {
                ItemStack mhStack = player.getItemInHand(InteractionHand.MAIN_HAND);
                ItemStack ohStack = player.getItemInHand(InteractionHand.OFF_HAND);
                ISpellBookInventory bookInv = null;
                if (mhStack.getItem() instanceof SpellBook) {
                    bookInv = ((SpellBook)mhStack.getItem()).getInventory(mhStack, magic);
                } else if (ohStack.getItem() instanceof SpellBook) {
                    bookInv = ((SpellBook)ohStack.getItem()).getInventory(ohStack, magic);
                }

                if (bookInv != null) {
                    ItemStack[] spells = bookInv.getActiveSpells();
                    if (spells.length != 0) {
                        int loops = Math.min(spells.length, 9);
                        int xStep = loops * 4;
                        int width = xStep * loops;
                        int xStart = (this.screenWidth - width) / 2;
                        int xEnd = xStart + width;
                        int yStart = 32;
                        int height = 24;
                        int solidColor = ARGB32.color(255, 42, 42, 42);
                        pGuiGraphics.fillGradient(xStart, yStart, xEnd, yStart + height, solidColor, ARGB32.color(0, 42, 42, 42));
                        int xCur = xStart;

                        for (int i = 0; i < 10; i++) {
                            pGuiGraphics.fill(xCur, yStart, xCur + 2, yStart + height, solidColor);
                            xCur += xStep;
                        }

                        xCur = xStart;

                        for (int i = 0; i < loops; i++) {
                            pGuiGraphics.renderItem(spells[i], xCur + xStep / 2 - 8, yStart + height / 2 - 8);
                            xCur += xStep;
                        }

                        xCur = xStart;

                        for (int i = 1; i < 10; i++) {
                            pGuiGraphics.drawString(
                                this.mc.font, Component.literal(String.format("%d", i)), xCur + xStep / 2 + 8, yStart + height - 9, 16777215
                            );
                            xCur += xStep;
                        }
                    }
                }
            }
        }
    }

    public RecipeRendererBase getPinnedrecipe() {
        return this.pinnedRecipe;
    }

    public ConstructDiagnosticsDisplay getConstructDisplay() {
        return this.pinnedDiagnostics;
    }
}
