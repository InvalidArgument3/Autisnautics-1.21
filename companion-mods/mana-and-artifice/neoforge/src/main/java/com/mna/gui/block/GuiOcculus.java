package com.mna.gui.block;

import com.google.common.collect.Lists;
import com.mna.ManaAndArtifice;
import com.mna.Registries;
import com.mna.api.affinity.Affinity;
import com.mna.api.capabilities.IPlayerMagic;
import com.mna.api.capabilities.IPlayerProgression;
import com.mna.api.capabilities.IPlayerRoteSpells;
import com.mna.api.capabilities.IWellspringNodeRegistry;
import com.mna.api.entities.construct.ItemConstructPart;
import com.mna.api.faction.IFaction;
import com.mna.api.sound.SFX;
import com.mna.api.spells.base.ISpellComponent;
import com.mna.blocks.BlockInit;
import com.mna.capabilities.playerdata.magic.PlayerMagicProvider;
import com.mna.capabilities.playerdata.progression.PlayerProgressionProvider;
import com.mna.capabilities.playerdata.rote.PlayerRoteSpellsProvider;
import com.mna.capabilities.worlddata.WorldMagicProvider;
import com.mna.gui.GuiTextures;
import com.mna.gui.base.GuiJEIDisable;
import com.mna.gui.containers.block.ContainerOcculus;
import com.mna.items.ItemInit;
import com.mna.network.ClientMessageDispatcher;
import com.mna.recipes.AMRecipeBase;
import com.mna.recipes.RecipeInit;
import com.mna.recipes.manaweaving.ManaweavingPattern;
import com.mna.recipes.progression.ProgressionCondition;
import com.mna.recipes.spells.ISpellComponentRecipe;
import com.mna.tools.render.GuiRenderUtils;
import java.security.InvalidParameterException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.function.Function;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import com.mna.port.SheetImageButton;
import net.minecraft.client.gui.components.ObjectSelectionList;
import net.minecraft.client.gui.components.Button.OnPress;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor.ARGB32;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag.Default;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeType;
import com.mna.port.Nbt;
import com.mna.port.capabilities.Opt;
import com.mna.port.capabilities.Opt;
import com.mna.port.ItemHelper;

public class GuiOcculus extends GuiJEIDisable<ContainerOcculus> {
    private static final int ICON_WIDTH = 50;
    private static final int ICON_HEIGHT = 40;
    private static final int ICON_SPACING = 10;
    private static final int ICON_SHEET_SIZE = 256;
    float backgroundPositionX = 0.0F;
    float backgroundPositionY = 0.0F;
    int backgroundWidth = 1024;
    int backgroundHeight = 1024;
    int categoryButtonOffset = 0;
    int startTooltipY = 52;
    int tooltipYPos = 52;
    int minTooltipY = this.startTooltipY;
    float backgroundPositionXMax = 1000.0F;
    HashMap<GuiOcculus.IconTypes, GuiOcculus.OcculusEntryList> lists;
    GuiOcculus.OcculusEntryList currentList;
    List<Component> currentTooltip = new ArrayList<>();
    ArrayList<GuiOcculus.TextFormatData> currentProgressionTooltip = new ArrayList<>();
    IPlayerProgression progression;
    IPlayerMagic magic;
    IPlayerRoteSpells rote;
    GuiOcculus.TextFormatData tierConditions = null;

    public GuiOcculus(ContainerOcculus screenContainer, Inventory inv, Component titleIn) {
        super(screenContainer, inv, titleIn);
        this.imageWidth = 256;
        this.imageHeight = 256;
        this.lists = new HashMap<>();
    }

    protected void init() {
        super.init();
        ClientMessageDispatcher.sendRequestWellspringNetworkSyncMessage(false);
        this.clearWidgets();
        this.categoryButtonOffset = 0;
        Minecraft mc = Minecraft.getInstance();
        RecipeManager recipeManager = mc.level.getRecipeManager();
        List<GuiOcculus.ListEntry<AMRecipeBase>> spell_parts = new ArrayList<>();
        this.getRecipes(recipeManager, GuiOcculus.IconTypes.SHAPE, RecipeInit.SHAPE_TYPE.get(), spell_parts, null);
        this.getRecipes(recipeManager, GuiOcculus.IconTypes.COMPONENT, RecipeInit.COMPONENT_TYPE.get(), spell_parts, null);
        this.getRecipes(recipeManager, GuiOcculus.IconTypes.MODIFIER, RecipeInit.MODIFIER_TYPE.get(), spell_parts, null);
        this.setupTierBadges(
            GuiOcculus.IconTypes.PROGRESSION,
            new ArrayList<>(),
            Nbt.setHoverName(new ItemStack(ItemInit.GUIDE_BOOK.get()), Component.translatable("mechanic.mna:progression"))
        );
        this.setupTierBadges(
            GuiOcculus.IconTypes.FACTION_AFFINITY,
            new ArrayList<>(),
            Nbt.setHoverName(new ItemStack(ItemInit.MOTE_ARCANE.get()), Component.translatable("mechanic.mna:faction_affinity"))
        );
        this.setupTierBadges(
            GuiOcculus.IconTypes.SHAPE, spell_parts, Nbt.setHoverName(new ItemStack(ItemInit.VELLUM.get()), Component.translatable("mechanic.mna:sorcery"))
        );
        this.setupTierBadges(
            GuiOcculus.IconTypes.RITUAL,
            this.getRecipes(recipeManager, GuiOcculus.IconTypes.RITUAL, RecipeInit.RITUAL_TYPE.get(), null),
            Nbt.setHoverName(new ItemStack(ItemInit.WIZARD_CHALK.get()), Component.translatable("mechanic.mna:rituals"))
        );
        this.setupTierBadges(
            GuiOcculus.IconTypes.MANAWEAVE_PATTERN,
            this.getRecipes(recipeManager, GuiOcculus.IconTypes.MANAWEAVE_PATTERN, RecipeInit.MANAWEAVING_PATTERN_TYPE.get(), null),
            Nbt.setHoverName(new ItemStack(ItemInit.MANAWEAVER_WAND.get()), Component.translatable("mechanic.mna:manaweave_patterns"))
        );
        this.setupTierBadges(
            GuiOcculus.IconTypes.MANAWEAVE_ALTAR,
            this.getRecipes(
                recipeManager,
                GuiOcculus.IconTypes.MANAWEAVE_ALTAR,
                RecipeInit.MANAWEAVING_RECIPE_TYPE.get(),
                r -> !r.isEnchantment() && !(r.getResultItem().getItem() instanceof ItemConstructPart)
            ),
            Nbt.setHoverName(new ItemStack(BlockInit.MANAWEAVING_ALTAR.get()), Component.translatable("mechanic.mna:manaweave_crafting"))
        );
        this.setupTierBadges(
            GuiOcculus.IconTypes.ELDRIN_ALTAR,
            this.getRecipes(
                recipeManager,
                GuiOcculus.IconTypes.ELDRIN_ALTAR,
                RecipeInit.ELDRIN_ALTAR_TYPE.get(),
                r -> !(r.getResultItem().getItem() instanceof ItemConstructPart)
            ),
            Nbt.setHoverName(new ItemStack(BlockInit.ELDRIN_ALTAR.get()), Component.translatable("mechanic.mna:eldrin_altar"))
        );
        this.setupTierBadges(
            GuiOcculus.IconTypes.RUNESCRIBING,
            this.getRecipes(recipeManager, GuiOcculus.IconTypes.RUNESCRIBING, RecipeInit.RUNESCRIBING_TYPE.get(), null),
            Nbt.setHoverName(new ItemStack(BlockInit.RUNESCRIBING_TABLE.get()), Component.translatable("mechanic.mna:runescribing"))
        );
        this.setupTierBadges(
            GuiOcculus.IconTypes.RUNIC_ANVIL,
            this.getRecipes(recipeManager, GuiOcculus.IconTypes.RUNIC_ANVIL, RecipeInit.RUNEFORGING_TYPE.get(), null),
            Nbt.setHoverName(new ItemStack(BlockInit.RUNIC_ANVIL.get()), Component.translatable("mechanic.mna:runesmithing"))
        );
        List<GuiOcculus.ListEntry<AMRecipeBase>> construct_recipes = this.getRecipes(
            recipeManager,
            GuiOcculus.IconTypes.CONSTRUCTS,
            RecipeInit.MANAWEAVING_RECIPE_TYPE.get(),
            r -> !r.isEnchantment() && r.getResultItem().getItem() instanceof ItemConstructPart
        );
        construct_recipes.addAll(
            this.getRecipes(
                recipeManager,
                GuiOcculus.IconTypes.CONSTRUCTS,
                RecipeInit.ELDRIN_ALTAR_TYPE.get(),
                r -> r.getResultItem().getItem() instanceof ItemConstructPart
            )
        );
        this.setupTierBadges(
            GuiOcculus.IconTypes.CONSTRUCTS,
            construct_recipes,
            Nbt.setHoverName(new ItemStack(ItemInit.CONSTRUCT_BASIC_HEAD_OBSIDIAN.get()), Component.translatable("mechanic.mna:constructs"))
        );
        this.setupTierBadges(
            GuiOcculus.IconTypes.ENCHANTMENT,
            this.getRecipes(recipeManager, GuiOcculus.IconTypes.ENCHANTMENT, RecipeInit.MANAWEAVING_RECIPE_TYPE.get(), r -> r.isEnchantment()),
            Nbt.setHoverName(new ItemStack(Items.ENCHANTED_BOOK), Component.translatable("mechanic.mna:enchantments"))
        );
        this.finalizeLists();
        this.setActiveList(GuiOcculus.IconTypes.PROGRESSION);
        this.setActiveButton(
            this.children().stream().filter(e -> e instanceof GuiOcculus.ImageItemStackButton).map(e -> (GuiOcculus.ImageItemStackButton)e).findFirst().get()
        );
        this.progression = Opt.of(PlayerProgressionProvider.get(this.minecraft.player)).orElse(null);
        this.magic = Opt.of(PlayerMagicProvider.get(this.minecraft.player)).orElse(null);
        this.rote = Opt.of(PlayerRoteSpellsProvider.get(this.minecraft.player)).orElse(null);
        this.currentProgressionTooltip.clear();
        if (this.progression != null) {
            List<ProgressionCondition> conditions = ProgressionCondition.get(this.minecraft.level, this.progression.getTier(), new ArrayList<>());
            Collections.sort(conditions, new Comparator<ProgressionCondition>() {
                public int compare(ProgressionCondition o1, ProgressionCondition o2) {
                    MutableComponent ttc1 = Component.translatable(o1.getId().toString());
                    MutableComponent ttc2 = Component.translatable(o2.getId().toString());
                    return ttc1.getString().compareTo(ttc2.getString());
                }
            });
            List<ResourceLocation> completedConditions = this.progression.getCompletedProgressionSteps();
            this.tierConditions = this.progression.getTier() < 5
                ? new GuiOcculus.TextFormatData(
                    Component.translatable(
                        "gui.mna.tier_progress",
                        new Object[]{
                            ProgressionCondition.getCompletionRequirementForTier(this.minecraft.level, this.progression.getTier()), conditions.size()
                        }
                    ),
                    ChatFormatting.WHITE.getColor()
                )
                : null;

            for (ProgressionCondition cond : conditions) {
                if (completedConditions.contains(cond.getId())) {
                    this.currentProgressionTooltip.add(new GuiOcculus.TextFormatData(cond.getDescription(), ChatFormatting.GREEN.getColor()));
                } else {
                    this.currentProgressionTooltip.add(new GuiOcculus.TextFormatData(cond.getDescription(), ChatFormatting.RED.getColor()));
                }
            }

            if (this.progression.getTierProgress(this.minecraft.level) >= 1.0F) {
                int advancementColor = ChatFormatting.YELLOW.getColor();
                this.currentProgressionTooltip.add(new GuiOcculus.TextFormatData(Component.literal(""), ChatFormatting.WHITE.getColor()));
                int tier = this.progression.getTier();
                if (tier == 1) {
                    this.currentProgressionTooltip
                        .add(new GuiOcculus.TextFormatData(Component.translatable("mna:progresscondition.t1_complete"), advancementColor));
                } else if (tier == 2) {
                    this.currentProgressionTooltip
                        .add(new GuiOcculus.TextFormatData(Component.translatable("mna:progresscondition.t2_complete"), advancementColor));
                    Registries.Factions
                        .get()
                        .forEach(f -> this.currentProgressionTooltip.add(new GuiOcculus.TextFormatData(f.getOcculusTaskPrompt(tier), advancementColor)));
                } else {
                    this.currentProgressionTooltip
                        .add(new GuiOcculus.TextFormatData(Component.translatable("mna:progresscondition.t3+_complete"), advancementColor));
                    this.currentProgressionTooltip
                        .add(new GuiOcculus.TextFormatData(this.progression.getAlliedFaction().getOcculusTaskPrompt(tier), advancementColor));
                }
            }
        }
    }

    private <T extends AMRecipeBase> List<GuiOcculus.ListEntry<AMRecipeBase>> getRecipes(
        RecipeManager recipeManager, GuiOcculus.IconTypes iconType, RecipeType<T> recipeType, Function<T, Boolean> predicate
    ) {
        return this.getRecipes(recipeManager, iconType, recipeType, null, predicate);
    }

    private <T extends AMRecipeBase> List<GuiOcculus.ListEntry<AMRecipeBase>> getRecipes(
        RecipeManager recipeManager,
        GuiOcculus.IconTypes iconType,
        RecipeType<T> recipeType,
        @Nullable List<GuiOcculus.ListEntry<AMRecipeBase>> appendTo,
        @Nullable Function<T, Boolean> predicate
    ) {
        List<T> recipes = recipeManager.getAllRecipesFor(recipeType).stream().map(net.minecraft.world.item.crafting.RecipeHolder::value).toList();
        if (appendTo == null) {
            appendTo = new ArrayList<>();
        }

        for (T recipe : recipes) {
            if (predicate == null || predicate.apply(recipe)) {
                appendTo.add(new GuiOcculus.ListEntry<>(recipe, iconType));
            }
        }

        return appendTo;
    }

    private void setupViewButton(GuiOcculus.IconTypes iconType, ItemStack displayStack) {
        this.addRenderableWidget(
            new GuiOcculus.ImageItemStackButton(
                this.leftPos - 22, this.topPos + this.categoryButtonOffset, 22, 22, 51, 232, -22, GuiTextures.Blocks.OCCULUS_BORDER, 256, 256, button -> {
                    this.setActiveList(iconType);
                    this.setActiveButton(button);
                }, displayStack, this.minecraft.getItemRenderer(), false
            )
        );
        this.categoryButtonOffset += 25;
    }

    private void setupTierBadges(GuiOcculus.IconTypes iconType, List<GuiOcculus.ListEntry<AMRecipeBase>> recipes, ItemStack displayStack) {
        GuiOcculus.OcculusEntryList oel = new GuiOcculus.OcculusEntryList(this.minecraft, this.leftPos, this.topPos, this.imageWidth, this.imageHeight);
        this.lists.put(iconType, oel);
        Collections.sort(recipes, new Comparator<GuiOcculus.ListEntry<AMRecipeBase>>() {
            public int compare(GuiOcculus.ListEntry<AMRecipeBase> o1, GuiOcculus.ListEntry<AMRecipeBase> o2) {
                Integer tier1 = o1.getTier();
                Integer tier2 = o2.getTier();
                int tierComp = tier1.compareTo(tier2);
                if (tierComp != 0) {
                    return tierComp;
                }

                String name1 = o1.getRecipe().getGuiRepresentationStack().getHoverName().getString();
                String name2 = o2.getRecipe().getGuiRepresentationStack().getHoverName().getString();
                return name1.compareTo(name2);
            }
        });

        for (GuiOcculus.ListEntry<? extends AMRecipeBase> entry : recipes) {
            oel.addIcon(entry.getRecipe(), entry.getIcon());
        }

        this.addWidget(oel);
        this.setupViewButton(iconType, displayStack);
    }

    private void finalizeLists() {
        for (GuiOcculus.OcculusEntryList list : this.lists.values()) {
            list.finalize();
        }
    }

    private void setActiveList(GuiOcculus.IconTypes type) {
        this.currentList = this.lists.get(type);
        this.currentList.setScrollAmount(0.0);
    }

    private void setActiveButton(Button btn) {
        this.children().stream().forEach(l -> {
            if (l instanceof GuiOcculus.ImageItemStackButton) {
                ((GuiOcculus.ImageItemStackButton)l).setCurrent(l == btn);
            }
        });
    }

    protected boolean hasClickedOutside(double mouseX, double mouseY, int guiLeftIn, int guiTopIn, int mouseButton) {
        return mouseX < guiLeftIn || mouseY < guiTopIn || mouseX >= guiLeftIn + this.imageWidth || mouseY >= guiTopIn + this.imageHeight;
    }

    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (mouseX < this.leftPos) {
            for (GuiEventListener b : this.children()) {
                if (b instanceof GuiOcculus.ImageItemStackButton && b.mouseClicked(mouseX, mouseY, button)) {
                    return true;
                }
            }
        }

        return super.mouseClicked(mouseX, mouseY, button);
    }

    protected void renderBg(GuiGraphics pGuiGraphics, float partialTick, int pMouseX, int pMouseY) {
        super.renderBackground(pGuiGraphics, 0, 0, 0);
        int i = this.leftPos;
        int j = this.topPos;
        if (this.progression == null
            || this.currentList != this.lists.get(GuiOcculus.IconTypes.PROGRESSION)
                && this.currentList != this.lists.get(GuiOcculus.IconTypes.FACTION_AFFINITY)) {
            pGuiGraphics.blit(
                GuiTextures.Blocks.OCCULUS_BACKGROUND,
                i + 2,
                j + 2,
                this.backgroundPositionX,
                this.backgroundPositionY,
                this.imageWidth - 4,
                this.imageHeight - 4,
                100,
                100
            );
            this.backgroundPositionX = (float)(this.backgroundPositionX + Math.cos((float)this.minecraft.level.getGameTime() / 200.0F) * 0.2F * partialTick);
            this.backgroundPositionY = (float)(this.backgroundPositionY - Math.sin((float)this.minecraft.level.getGameTime() / 200.0F) * 0.2F * partialTick);
        } else {
            pGuiGraphics.fillGradient(i + 2, j + 2, i + this.imageWidth, j + this.imageHeight, ARGB32.color(255, 34, 0, 61), ARGB32.color(255, 0, 0, 0));
        }

        if (this.currentList != null) {
            this.currentList.render(pGuiGraphics, pMouseX, pMouseY, partialTick);
        }

        if (this.progression != null) {
            int height = 210;
            pGuiGraphics.blit(GuiTextures.Blocks.OCCULUS_BORDER, i + this.imageWidth, j, 232.0F, 0.0F, 11, height, 256, 256);
            float fillPct = this.progression.getTierProgress(ManaAndArtifice.instance.proxy.getClientWorld());
            pGuiGraphics.blit(
                GuiTextures.Blocks.OCCULUS_BORDER, i + this.imageWidth, (int)(j + height * (1.0F - fillPct)), 221.0F, 0.0F, 11, (int)(height * fillPct), 256, 256
            );
            pGuiGraphics.blit(GuiTextures.Blocks.OCCULUS_BORDER, i + this.imageWidth, j, 210.0F, 0.0F, 11, this.imageHeight, 256, 256);
            if (pMouseX >= i + this.imageWidth && pMouseX <= i + this.imageWidth + 11 && pMouseY >= j && pMouseY <= j + this.imageHeight) {
                if (this.progression.getTier() < 5) {
                    Component progressSummary = Component.translatable(
                        "gui.mna.your_tier_progress", new Object[]{this.progression.getCompletedProgressionSteps().size()}
                    );
                    pGuiGraphics.renderTooltip(this.font, progressSummary, pMouseX, pMouseY);
                } else {
                    pGuiGraphics.renderTooltip(this.font, Component.translatable("gui.mna.your_tier_max"), pMouseX, pMouseY);
                }
            }
        }
    }

    protected void renderLabels(GuiGraphics pGuiGraphics, int pMouseX, int pMouseY) {
        int i = 0;
        int j = 0;
        int tooltipYStart = 30;
        int tooltipX = 10;
        int tooltipY = this.tooltipYPos;
        int maxWidth = this.imageWidth - 20;
        int totalTooltipHeight = 0;
        if (this.progression != null && this.currentList == this.lists.get(GuiOcculus.IconTypes.PROGRESSION)) {
            String gui_player_tier = I18n.get("gui.mna.your_tier", new Object[]{this.progression.getTier()});
            pGuiGraphics.drawString(this.font, gui_player_tier, 10, 10, 16777215, false);
            if (this.tierConditions != null) {
                for (FormattedText line : this.font.getSplitter().splitLines(this.tierConditions.itc.getString(), maxWidth, Style.EMPTY)) {
                    pGuiGraphics.drawString(this.font, line.getString(), tooltipX, tooltipYStart, this.tierConditions.color, false);
                    tooltipYStart += 9;
                }
            } else {
                tooltipYStart += 9 * 2;
            }

            pGuiGraphics.blit(GuiTextures.Blocks.OCCULUS_BORDER, i, j + tooltipYStart, 0.0F, 0.0F, this.imageWidth, 2, 310, 312);
            if (this.progression.getTier() >= 5) {
                pGuiGraphics.drawString(
                    this.font, Component.translatable("gui.mna.your_tier_max").getString(), tooltipX, tooltipY, ChatFormatting.WHITE.getColor(), false
                );
            } else {
                for (GuiOcculus.TextFormatData tfd : this.currentProgressionTooltip) {
                    for (FormattedText line : this.font.getSplitter().splitLines(tfd.itc.getString(), maxWidth, Style.EMPTY)) {
                        if (tooltipY >= tooltipYStart && tooltipY <= this.imageHeight - 9) {
                            pGuiGraphics.drawString(this.font, line.getString(), tooltipX, tooltipY, tfd.color, false);
                        }

                        tooltipY += 9;
                        totalTooltipHeight += 9;
                    }

                    tooltipY += 2;
                    totalTooltipHeight += 2;
                }
            }
        } else if (this.progression != null && this.currentList == this.lists.get(GuiOcculus.IconTypes.FACTION_AFFINITY)) {
            int y = 10;
            int x = 10;
            String gui_player_faction = I18n.get("gui.mna.your_faction", new Object[0]);
            pGuiGraphics.drawString(this.font, gui_player_faction, x, y, 16777215, false);
            x += this.font.width(gui_player_faction) + 3;
            if (this.progression.hasAlliedFaction()) {
                IFaction faction = this.progression.getAlliedFaction();
                pGuiGraphics.blit(
                    faction.getFactionIcon(),
                    x,
                    y,
                    0.0F,
                    0.0F,
                    faction.getFactionIconTextureSize(),
                    faction.getFactionIconTextureSize(),
                    faction.getFactionIconTextureSize(),
                    faction.getFactionIconTextureSize()
                );
            } else {
                gui_player_faction = I18n.get("gui.mna.your_faction.none", new Object[0]);
                pGuiGraphics.drawString(this.font, gui_player_faction, x, y, 16777215, false);
            }

            int var20 = 30;
            int var24 = 10;
            String gui_player_affinity = I18n.get("gui.mna.affinity", new Object[0]);
            pGuiGraphics.drawString(this.font, gui_player_affinity, var24, var20, 16777215, false);
            var20 += 9;

            for (Affinity aff : Affinity.values()) {
                ItemStack affStack = GuiTextures.affinityIcons.get(aff);
                if (!affStack.isEmpty()) {
                    pGuiGraphics.renderItem(affStack, var24, var20);
                    var24 += 20;
                    pGuiGraphics.drawString(this.font, String.format("%.1f%%", this.magic.getAffinityDepth(aff)), var24, var20 + 5, 16777215, false);
                    var24 = 10;
                    var20 += 20;
                }
            }

            com.mna.port.capabilities.Opt.of(WorldMagicProvider.get(this.minecraft.level))
                .ifPresent(
                    m -> {
                        int posY = 30;
                        int posX = this.getXSize() - 30;
                        String gui_power_network = I18n.get("gui.mna.power_network", new Object[0]);
                        pGuiGraphics.drawString(this.font, gui_power_network, posX - this.font.width(gui_power_network) + 16, posY, 16777215, false);
                        posY += 9;
                        if (ManaAndArtifice.instance.proxy.getGameTicks() % 20L == 0L) {
                            ClientMessageDispatcher.sendRequestWellspringNetworkSyncMessage(false);
                        }

                        IWellspringNodeRegistry wsRegistry = m.getWellspringRegistry();
                        HashMap<Affinity, Float> nodeAmounts = wsRegistry.getNodeNetworkAmountFor(this.minecraft.player);

                        for (Affinity affx : Affinity.values()) {
                            ItemStack affStackx = GuiTextures.affinityIcons.get(affx);
                            if (!affStackx.isEmpty() && nodeAmounts.containsKey(affx)) {
                                pGuiGraphics.renderItem(affStackx, posX, posY);
                                float textScale = 0.75F;
                                pGuiGraphics.pose().pushPose();
                                pGuiGraphics.pose().scale(textScale, textScale, textScale);
                                float amt = nodeAmounts.get(affx);
                                amt = (float)(Math.floor(amt * 10.0F) / 10.0);
                                Component line = Component.translatable("gui.mna.power_network.stored", new Object[]{amt});
                                float mult = wsRegistry.getEldrinGenerationMultiplierFor(this.minecraft.player, affx);
                                mult = (float)(Math.floor(mult * 10.0F) / 10.0);
                                Component genBonus = Component.translatable("gui.mna.power_network.gen_bonus", new Object[]{mult});
                                int valueWidth = this.font.width(line);
                                pGuiGraphics.drawString(
                                    this.font, line, (int)((posX - 5) / textScale) - valueWidth, (int)((posY + 2) / textScale), 16777215, false
                                );
                                posY = (int)(posY + (9 + 1) * textScale);
                                valueWidth = this.font.width(genBonus);
                                pGuiGraphics.drawString(
                                    this.font, genBonus, (int)((posX - 5) / textScale) - valueWidth, (int)((posY + 2) / textScale), 16777215, false
                                );
                                pGuiGraphics.pose().popPose();
                                posY += 20;
                            }
                        }
                    }
                );
        }

        pGuiGraphics.blit(GuiTextures.Blocks.OCCULUS_BORDER, i, j, 0.0F, 0.0F, this.imageWidth, this.imageHeight, 310, 312);
        if (totalTooltipHeight <= this.tooltipYPos - tooltipY + this.imageHeight - tooltipYStart + 20) {
            this.minTooltipY = 52;
        } else {
            this.minTooltipY = this.tooltipYPos - tooltipY + this.imageHeight - tooltipYStart + 20;
        }
    }

    public void renderWidget(GuiGraphics pGuiGraphics, int pMouseX, int pMouseY, float pPartialTick) {
        this.currentTooltip.clear();
        super.render(pGuiGraphics, pMouseX, pMouseY, pPartialTick);
        if (!this.currentTooltip.isEmpty()) {
            pGuiGraphics.renderTooltip(this.font, Lists.transform(this.currentTooltip, Component::getVisualOrderText), pMouseX, pMouseY);
        }
    }

    public boolean mouseDragged(double mouseX, double mouseY, int button, double deltaX, double deltaY) {
        this.backgroundPositionX = (float)(this.backgroundPositionX - deltaX);
        this.backgroundPositionY = (float)(this.backgroundPositionY - deltaY);

        for (GuiOcculus.OcculusEntryList list : this.lists.values()) {
            list.mouseScrolled(mouseX, mouseY, 0.0, deltaY / 20.0);
        }

        if (this.currentList == this.lists.get(GuiOcculus.IconTypes.PROGRESSION)) {
            this.tooltipYPos = this.tooltipYPos + (int)Math.ceil(deltaY);
            if (this.tooltipYPos > 52) {
                this.tooltipYPos = 52;
            }

            if (this.tooltipYPos < this.minTooltipY) {
                this.tooltipYPos = this.minTooltipY;
            }
        }

        return true;
    }

    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double delta) {
        for (GuiOcculus.OcculusEntryList list : this.lists.values()) {
            list.mouseScrolled(mouseX, mouseY, scrollX, delta);
        }

        if (this.currentList == this.lists.get(GuiOcculus.IconTypes.PROGRESSION)) {
            this.tooltipYPos = this.tooltipYPos + (int)Math.ceil(delta) * 10;
            if (this.tooltipYPos > 52) {
                this.tooltipYPos = 52;
            }

            if (this.tooltipYPos < this.minTooltipY) {
                this.tooltipYPos = this.minTooltipY;
            }
        }

        return true;
    }

    enum IconTypes {
        PROGRESSION(0, 0),
        FACTION_AFFINITY(0, 0),
        MANAWEAVE_PATTERN(0, 0),
        MANAWEAVE_ALTAR(50, 0),
        ELDRIN_ALTAR(50, 0),
        SHAPE(100, 0),
        COMPONENT(150, 0),
        MODIFIER(200, 0),
        RUNESCRIBING(0, 80),
        RUNIC_ANVIL(50, 80),
        ENCHANTMENT(100, 80),
        RITUAL(150, 80),
        CONSTRUCTS(200, 80);

        private int texStartX;
        private int texStartY;

        IconTypes(int texStartX, int texStartY) {
            this.texStartX = texStartX;
            this.texStartY = texStartY;
        }

        public int getTexX() {
            return this.texStartX;
        }

        public int getTexY() {
            return this.texStartY;
        }
    }

    public class ImageItemStackButton extends SheetImageButton {
        final ItemStack iconStack;
        final ItemRenderer itemRenderer;
        final boolean includeTooltip;
        private boolean current;

        public ImageItemStackButton(
            int x,
            int y,
            int width,
            int height,
            int xTexStart,
            int yTexStart,
            int hoverOffset,
            ResourceLocation textureFile,
            int texWidth,
            int texHeight,
            OnPress clickHandler,
            ItemStack displayStack,
            ItemRenderer itemRenderer
        ) {
            this(x, y, width, height, xTexStart, yTexStart, hoverOffset, textureFile, texWidth, texHeight, clickHandler, displayStack, itemRenderer, true);
        }

        public ImageItemStackButton(
            int x,
            int y,
            int width,
            int height,
            int xTexStart,
            int yTexStart,
            int hoverOffset,
            ResourceLocation textureFile,
            int texWidth,
            int texHeight,
            OnPress clickHandler,
            ItemStack displayStack,
            ItemRenderer itemRenderer,
            boolean displayFullTooltip
        ) {
            super(x, y, width, height, xTexStart, yTexStart, hoverOffset, textureFile, texWidth, texHeight, clickHandler, displayStack.getHoverName());
            this.iconStack = displayStack;
            this.itemRenderer = itemRenderer;
            this.includeTooltip = displayFullTooltip;
        }

        public boolean isHoveredOrFocused() {
            return this.current;
        }

        public void setCurrent(boolean current) {
            this.current = current;
        }

        protected boolean clicked(double mouseX, double mouseY) {
            return super.clicked(mouseX, mouseY);
        }

        public void renderWidget(GuiGraphics pGuiGraphics, int pMouseX, int pMouseY, float pPartialTick) {
            super.renderWidget(pGuiGraphics, pMouseX, pMouseY, pPartialTick);
            pGuiGraphics.renderItem(this.iconStack, this.getX() + 3, this.getY() + 3);
            if (this.active && this.isHovered) {
                List<Component> lines;
                if (this.includeTooltip) {
                    lines = this.iconStack.getTooltipLines(net.minecraft.world.item.Item.TooltipContext.of(net.minecraft.client.Minecraft.getInstance().level), GuiOcculus.this.minecraft.player, Default.NORMAL);
                } else {
                    lines = new ArrayList<>();
                    lines.add(this.iconStack.getHoverName());
                }

                List<Component> tt = new ArrayList<>();

                for (Component comp : lines) {
                    if (!this.includeTooltip) {
                        String unformatted = ChatFormatting.stripFormatting(comp.getString());
                        MutableComponent stc = Component.literal(unformatted);
                        stc.withStyle(ChatFormatting.ITALIC);
                        tt.add(stc);
                    } else {
                        tt.add(comp);
                    }
                }

                GuiOcculus.this.currentTooltip = tt;
            }
        }

        public void playDownSound(SoundManager soundHandler) {
            soundHandler.play(SimpleSoundInstance.forUI(SFX.Gui.PAGE_FLIP, (float)(0.8 + Math.random() * 0.4)));
        }
    }

    class ListEntry<T extends AMRecipeBase> {
        private T recipe;
        private GuiOcculus.IconTypes iconType;

        public ListEntry(T recipe, GuiOcculus.IconTypes icon) {
            this.recipe = recipe;
            this.iconType = icon;
        }

        public int getTier() {
            return this.recipe.getTier();
        }

        public GuiOcculus.IconTypes getIcon() {
            return this.iconType;
        }

        public T getRecipe() {
            return this.recipe;
        }
    }

    class OcculusEntryList extends ObjectSelectionList<GuiOcculus.OcculusEntryList.OcculusEntry> {
        private int x;
        private GuiOcculus.OcculusEntryList.OcculusEntry current;

        public <T extends AMRecipeBase> OcculusEntryList(Minecraft mcIn, int x, int y, int widthIn, int heightIn) {
            super(mcIn, widthIn, heightIn, y, 50);
            this.x = x;
            this.setRenderHeader(false, 50);
        }

        public <T extends AMRecipeBase> void addIcon(T recipe, GuiOcculus.IconTypes type) {
            if (this.current == null || this.current.countIcons() == 4 || recipe.getTier() > this.current.getTier()) {
                if (recipe instanceof ISpellComponentRecipe) {
                    this.current = new GuiOcculus.OcculusEntryList.OcculusSpellEntry(recipe.getTier());
                } else if (recipe instanceof ManaweavingPattern) {
                    this.current = new GuiOcculus.OcculusEntryList.OcculusManaweaveEntry(recipe.getTier());
                } else {
                    this.current = new GuiOcculus.OcculusEntryList.OcculusEntry(recipe.getTier());
                }

                this.addEntry(this.current);
            }

            if (this.current.getTier() > recipe.getTier()) {
                throw new InvalidParameterException("Cannot add a recipe for a lower tier.  Sort recipes ascending by tier for this to work.");
            }

            this.current.addOutputItem(recipe, type);
        }

        @Override
        public void finalize() {
            for (GuiOcculus.OcculusEntryList.OcculusEntry e : this.children()) {
                e.finalize();
            }
        }

        public void renderWidget(GuiGraphics pGuiGraphics, int pMouseX, int pMouseY, float pPartialTick) {
            int xPos = this.getRowLeft();
            int yPos = this.getY() - (int)this.getScrollAmount();
            this.renderListItems(pGuiGraphics, xPos, yPos, pPartialTick);
            int lastTier = 0;
            int tierItemCount = 0;

            for (Iterator var9 = this.children().iterator(); var9.hasNext(); yPos += 50) {
                for (GuiOcculus.OcculusEntryList.OcculusEntry entry = (GuiOcculus.OcculusEntryList.OcculusEntry)var9.next();
                    lastTier < entry.getTier();
                    yPos += 10
                ) {
                    lastTier++;
                    if (yPos + 15 > this.getY() && yPos + 15 + 9 < this.getBottom()) {
                        String tierStr = String.format("Tier %d", lastTier);
                        if (tierItemCount == 0 && lastTier < entry.getTier()) {
                            tierStr = tierStr + " (No Items)";
                        }

                        pGuiGraphics.drawString(this.minecraft.font, tierStr, xPos, yPos + 15, 16777215, false);
                    }

                    tierItemCount = 0;
                }

                tierItemCount++;
            }
        }

        protected void renderList(GuiGraphics pGuiGraphics, int p_238478_4_, int p_238478_5_, float partialTicks) {
            int count = this.getItemCount();

            for (int i = 0; i < count; i++) {
                int top = this.getRowTop(i);
                int bottom = top + this.itemHeight;
                if (top >= this.getY() && bottom <= this.getBottom()) {
                    int j1 = this.itemHeight - 4;
                    GuiOcculus.OcculusEntryList.OcculusEntry e = (GuiOcculus.OcculusEntryList.OcculusEntry)this.getEntry(i);
                    e.render(pGuiGraphics, i, top, this.getRowLeft(), this.getRowWidth(), j1, p_238478_4_, p_238478_5_, false, partialTicks);
                }
            }
        }

        public int getRowWidth() {
            return this.width - 40;
        }

        public int getRowLeft() {
            return this.x + 12;
        }

        protected int getRowTop(int p_230962_1_) {
            GuiOcculus.OcculusEntryList.OcculusEntry oe = (GuiOcculus.OcculusEntryList.OcculusEntry)this.children().get(p_230962_1_);
            return this.getY() + 15 - (int)this.getScrollAmount() + p_230962_1_ * this.itemHeight + oe.getTier() * 10;
        }

        protected int getMaxPosition() {
            return (this.getItemCount() + 1) * this.itemHeight + 50;
        }

        public class OcculusEntry extends ObjectSelectionList.Entry<GuiOcculus.OcculusEntryList.OcculusEntry> {
            private static final int MAX_ITEMS = 4;
            private ArrayList<ItemStack> outputItems;
            private ArrayList<AMRecipeBase> outputRecipes;
            private ArrayList<GuiOcculus.IconTypes> iconTypes;
            protected ItemRenderer itemRenderer = OcculusEntryList.this.minecraft.getItemRenderer();
            protected Font fontRenderer = OcculusEntryList.this.minecraft.font;
            protected int tier;

            public OcculusEntry(int tier) {
                this.outputItems = new ArrayList<>();
                this.outputRecipes = new ArrayList<>();
                this.iconTypes = new ArrayList<>();
                this.tier = tier;
            }

            public void addOutputItem(AMRecipeBase recipe, GuiOcculus.IconTypes type) {
                if (this.outputItems.size() != 4) {
                    if (!recipe.getGuiRepresentationStack().isEmpty()) {
                        this.outputItems.add(recipe.getGuiRepresentationStack());
                        this.outputRecipes.add(recipe);
                        this.iconTypes.add(type);
                    }
                }
            }

            @Override
            public void finalize() {
                while (this.outputItems.size() < 4) {
                    this.outputItems.add(ItemStack.EMPTY);
                }
            }

            public int countIcons() {
                return this.outputItems.size();
            }

            public int getTier() {
                return this.tier;
            }

            protected IFaction getFaction(int index) {
                return index < this.outputRecipes.size() && this.outputRecipes.get(index) != null
                    ? this.outputRecipes.get(index).getFactionRequirement()
                    : null;
            }

            public void render(
                GuiGraphics pGuiGraphics, int index, int top, int left, int width, int height, int mouseX, int mouseY, boolean isHovered, float partialTicks
            ) {
                for (int i = 0; i < 4 && !this.outputItems.get(i).isEmpty(); i++) {
                    if (GuiOcculus.this.progression == null) {
                        return;
                    }

                    boolean tierMet = this.tier <= GuiOcculus.this.progression.getTier();
                    if (!tierMet) {
                        pGuiGraphics.setColor(0.5F, 0.0F, 0.0F, 1.0F);
                    } else {
                        pGuiGraphics.setColor(1.0F, 1.0F, 1.0F, 1.0F);
                    }

                    this.renderBackground(pGuiGraphics, left + i * 58, top, this.iconTypes.get(i), i, tierMet);
                    this.renderForeground(pGuiGraphics, left + i * 58, top, partialTicks, this.outputItems.get(i), i);
                }
            }

            protected void renderBackground(GuiGraphics pGuiGraphics, int x, int y, GuiOcculus.IconTypes type, int index, boolean tierMet) {
                pGuiGraphics.blit(GuiTextures.Blocks.OCCULUS_ICONS, x + 2, y + 2, type.getTexX(), type.getTexY(), 50, 40, 256, 256);
                IFaction faction = this.getFaction(index);
                if (faction != null) {
                    pGuiGraphics.setColor(1.0F, 1.0F, 1.0F, 1.0F);
                    pGuiGraphics.blit(
                        faction.getFactionIcon(),
                        x + 50 - faction.getFactionIconTextureSize(),
                        y + 40 - faction.getFactionIconTextureSize(),
                        0.0F,
                        0.0F,
                        faction.getFactionIconTextureSize(),
                        faction.getFactionIconTextureSize(),
                        faction.getFactionIconTextureSize(),
                        faction.getFactionIconTextureSize()
                    );
                    if (!tierMet) {
                        pGuiGraphics.setColor(0.5F, 0.0F, 0.0F, 1.0F);
                    }
                }
            }

            public void renderForeground(GuiGraphics pGuiGraphics, int x, int y, float partialTick, ItemStack stack, int index) {
                pGuiGraphics.renderItem(stack, x + 19, y + 3);
                this.renderTextLines(pGuiGraphics, stack, x, y);
            }

            protected void renderTextLines(GuiGraphics pGuiGraphics, ItemStack stack, int x, int y) {
                List<Component> tooltip = new ArrayList<>();
                tooltip.add(stack.getHoverName());
                if (GuiOcculus.this.progression != null) {
                    float scale = 0.7F;
                    pGuiGraphics.pose().pushPose();
                    pGuiGraphics.pose().scale(scale, scale, 1.0F);
                    int yCoord = y + 22;

                    for (Component tc : tooltip) {
                        for (FormattedText line : this.fontRenderer.getSplitter().splitLines(tc, (int)(47.0F / scale), Style.EMPTY)) {
                            int len = (int)(this.fontRenderer.width(line.getString()) * scale);
                            int xCoord = x + 2 + 25 - len / 2;
                            pGuiGraphics.drawString(
                                OcculusEntryList.this.minecraft.font, line.getString(), (int)(xCoord / scale), (int)(yCoord / scale), 16777215, false
                            );
                            yCoord = (int)(yCoord + 9.0F * scale);
                        }
                    }

                    pGuiGraphics.pose().popPose();
                }
            }

            public Component getNarration() {
                return Component.translatable("gui.mna.occulus.select");
            }
        }

        public class OcculusManaweaveEntry extends GuiOcculus.OcculusEntryList.OcculusEntry {
            private ArrayList<ManaweavingPattern> patterns = new ArrayList<>();

            public OcculusManaweaveEntry(int tier) {
                super(tier);
            }

            @Override
            public void addOutputItem(AMRecipeBase recipe, GuiOcculus.IconTypes type) {
                super.addOutputItem(recipe, type);
                if (recipe instanceof ManaweavingPattern) {
                    this.patterns.add((ManaweavingPattern)recipe);
                }
            }

            @Override
            public void renderForeground(GuiGraphics pGuiGraphics, int x, int y, float partialTick, ItemStack stack, int index) {
                float scale = 0.1F;
                GuiRenderUtils.renderManaweavePattern(pGuiGraphics, (int)((x + 33) / scale), (int)((y + 4) / scale), scale, this.patterns.get(index));
                List<Component> tooltip = new ArrayList<>();
                tooltip.add(stack.getHoverName());
                if (GuiOcculus.this.progression != null) {
                    scale = 0.7F;
                    pGuiGraphics.pose().pushPose();
                    pGuiGraphics.pose().scale(scale, scale, 1.0F);
                    int yCoord = y + 22;

                    for (Component tc : tooltip) {
                        for (FormattedText line : this.fontRenderer.getSplitter().splitLines(tc, (int)(47.0F / scale), Style.EMPTY)) {
                            int len = (int)(this.fontRenderer.width(line.getString()) * scale);
                            int xCoord = x + 2 + 25 - len / 2;
                            pGuiGraphics.drawString(this.fontRenderer, line.getString(), (int)(xCoord / scale), (int)(yCoord / scale), 16777215, false);
                            yCoord = (int)(yCoord + 9.0F * scale);
                        }
                    }

                    pGuiGraphics.pose().popPose();
                }
            }

            @Override
            public Component getNarration() {
                return Component.translatable("gui.mna.occulus.select");
            }
        }

        public class OcculusSpellEntry extends GuiOcculus.OcculusEntryList.OcculusEntry {
            ArrayList<ISpellComponent> spellParts = new ArrayList<>();

            public OcculusSpellEntry(int tier) {
                super(tier);
            }

            @Override
            public void addOutputItem(AMRecipeBase recipe, GuiOcculus.IconTypes type) {
                super.addOutputItem(recipe, type);
                if (recipe instanceof ISpellComponentRecipe) {
                    ISpellComponent comp = ((ISpellComponentRecipe)recipe).getComponent();
                    ResourceLocation spellRLoc = comp != null ? comp.getRegistryName() : ResourceLocation.parse("");
                    if (Registries.Shape.get().containsKey(spellRLoc)) {
                        this.spellParts.add(Registries.Shape.get().getValue(spellRLoc));
                    } else if (Registries.SpellEffect.get().containsKey(spellRLoc)) {
                        this.spellParts.add(Registries.SpellEffect.get().getValue(spellRLoc));
                    } else if (Registries.Modifier.get().containsKey(spellRLoc)) {
                        this.spellParts.add(Registries.Modifier.get().getValue(spellRLoc));
                    }
                }
            }

            @Override
            protected void renderBackground(GuiGraphics pGuiGraphics, int x, int y, GuiOcculus.IconTypes type, int index, boolean tierMet) {
                super.renderBackground(pGuiGraphics, x, y, type, index, tierMet);
                if (index < this.spellParts.size()) {
                    ISpellComponent comp = this.spellParts.get(index);
                    if (comp != null && GuiOcculus.this.rote != null) {
                        int color = GuiOcculus.this.rote.isRote(comp) ? ARGB32.color(255, 0, 255, 0) : ARGB32.color(255, 237, 230, 9);
                        float prog = GuiOcculus.this.rote.getRoteProgression(comp);
                        if (prog > 0.0F && prog < 0.02F) {
                            prog = 0.02F;
                        }

                        int width = (int)(prog * 50.0F);
                        pGuiGraphics.fill(x + 2, y + 40, x + 2 + width, y + 40 + 2, color);
                    }
                }
            }

            @Override
            public void renderForeground(GuiGraphics pGuiGraphics, int x, int y, float partialTick, ItemStack stack, int index) {
                if (index >= 0 && index < this.spellParts.size()) {
                    ISpellComponent part = this.spellParts.get(index);
                    if (part != null) {
                        pGuiGraphics.blit(part.getGuiIcon(), x + 19, y + 3, 0.0F, 0.0F, 16, 16, 16, 16);
                        if (part.isSilverSpell()) {
                            GuiRenderUtils.renderSilverSpellBorder(pGuiGraphics, x + 19, y + 3, 16, 16);
                        }
                    }
                }

                this.renderTextLines(pGuiGraphics, stack, x, y);
            }

            @Override
            protected IFaction getFaction(int index) {
                return index < this.spellParts.size() && this.spellParts.get(index) != null ? this.spellParts.get(index).getFactionRequirement() : null;
            }
        }
    }

    class TextFormatData {
        public Component itc;
        public int color;

        public TextFormatData(Component itc, int color) {
            this.itc = itc;
            this.color = color;
        }
    }
}
