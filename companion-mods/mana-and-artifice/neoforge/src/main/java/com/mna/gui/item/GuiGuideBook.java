package com.mna.gui.item;

import com.google.common.collect.Lists;
import com.mna.ManaAndArtifice;
import com.mna.Registries;
import com.mna.api.capabilities.CodexBreadcrumb;
import com.mna.api.capabilities.CodexBreadcrumb.Type;
import com.mna.api.capabilities.IPlayerProgression;
import com.mna.api.config.ClientConfigValues;
import com.mna.api.guidebook.RecipeRendererBase;
import com.mna.api.sound.SFX;
import com.mna.api.spells.base.ISpellComponent;
import com.mna.api.timing.DelayedEventQueue;
import com.mna.api.timing.TimedDelayedEvent;
import com.mna.capabilities.playerdata.progression.PlayerProgressionProvider;
import com.mna.config.ClientConfig;
import com.mna.gui.GuiTextures;
import com.mna.gui.HUDOverlayRenderer;
import com.mna.gui.base.GuiJEIDisable;
import com.mna.gui.containers.item.ContainerGuideBook;
import com.mna.gui.widgets.ImageItemStackButton;
import com.mna.guide.EntryCategory;
import com.mna.guide.GuideBookEntries;
import com.mna.guide.GuidebookEntry;
import com.mna.guide.RelatedRecipe;
import com.mna.guide.interfaces.IEntrySection;
import com.mna.guide.recipe.RecipeBlank;
import com.mna.recipes.AMRecipeBase;
import com.mojang.blaze3d.systems.RenderSystem;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Map.Entry;
import java.util.stream.Collectors;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import com.mna.port.SheetImageButton;
import net.minecraft.client.gui.components.Renderable;
import net.minecraft.client.gui.components.Button.OnPress;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import org.apache.commons.lang3.mutable.MutableInt;
import net.minecraft.core.registries.BuiltInRegistries;
import com.mna.port.ItemHelper;
import com.mna.port.capabilities.Opt;

@OnlyIn(Dist.CLIENT)
public class GuiGuideBook extends GuiJEIDisable<ContainerGuideBook> {
    private static final int X_PAGE_LEFT = 15;
    private static final int X_PAGE_RIGHT = 133;
    public static final int X_MAX = 108;
    public static final int Y_PAGE_START = 10;
    public static final int Y_MAX = 168;
    GuidebookEntry currentEntry = null;
    SheetImageButton prevPage = null;
    SheetImageButton nextPage = null;
    SheetImageButton back = null;
    SheetImageButton switchConfig_HUD = null;
    SheetImageButton switchConfig_HUDPOS = null;
    SheetImageButton switchConfig_BACK = null;
    SheetImageButton switchConfig_PINSIZE = null;
    SheetImageButton search = null;
    Component searchTerm;
    EditBox searchBox;
    RecipeBlank searchBackground;
    RecipeRendererBase currentRecipe = null;
    SheetImageButton closeRecipe = null;
    SheetImageButton pinRecipe = null;
    int page = 0;
    int max_pages = 1;
    boolean isSearching = false;
    IPlayerProgression progression = null;
    static List<Component> currentTooltip = new ArrayList<>();
    private ArrayList<SheetImageButton> relatedTabs;
    private ArrayList<GuiGuideBook.CategoryItemButton> categoryButtons;
    private ArrayList<GuiGuideBook.CodexSearchResult> searchResults;
    private HashMap<Integer, Collection<AbstractWidget>> pageWidgets;
    private EntryCategory currentCategory = EntryCategory.BASICS;

    public GuiGuideBook(ContainerGuideBook container, Inventory playerInventory, Component textComponent) {
        super(container, playerInventory, textComponent);
        this.imageWidth = 256;
        this.imageHeight = 178;
        this.relatedTabs = new ArrayList<>();
        this.categoryButtons = new ArrayList<>();
        this.searchResults = new ArrayList<>();
        this.pageWidgets = new HashMap<>();
        if (this.minecraft == null) {
            this.minecraft = Minecraft.getInstance();
        }

        this.progression = Opt.of(PlayerProgressionProvider.get(this.minecraft.player)).orElse(null);
    }

    protected void init() {
        super.init();
        GuideBookEntries.INSTANCE.reload();
        GuideBookEntries.INSTANCE.updateUnlockedEntries(null);
        this.categoryButtons.clear();
        int i = this.leftPos;
        int j = this.topPos;
        this.prevPage = new GuiGuideBook.PaperImageButton(
            i + 10, j + 158, 14, 14, 0, 0, 14, GuiTextures.Items.GUIDE_BOOK_WIDGETS, 256, 256, button -> this.decrementPage()
        );
        this.nextPage = new GuiGuideBook.PaperImageButton(
            i + 233, j + 158, 14, 14, 14, 0, 14, GuiTextures.Items.GUIDE_BOOK_WIDGETS, 256, 256, button -> this.incrementPage()
        );
        this.prevPage.active = false;
        this.prevPage.visible = false;
        this.addRenderableWidget(this.prevPage);
        this.addRenderableWidget(this.nextPage);
        this.search = new GuiGuideBook.PaperImageButton(
                i + 15, j + this.imageHeight - 6, 18, 28, 118, 0, 28, GuiTextures.Items.GUIDE_BOOK_WIDGETS, 256, 256, button -> this.toggleSearch()
            )
            .setTooltip(Component.translatable("gui.mna.codex_search"));
        this.searchTerm = Component.translatable("gui.mna.codex_search");
        this.searchBox = new EditBox(this.minecraft.font, i + this.imageWidth / 2 - 80, j - 33, 160, 20, this.searchTerm);
        this.searchBox.setMaxLength(60);
        this.searchBox.setResponder(this::runSearch);
        this.searchBackground = new RecipeBlank(this.leftPos + (this.imageWidth - 218) / 2, this.topPos + (this.imageHeight - 256) / 2);
        this.addRenderableWidget(this.search);
        this.back = new GuiGuideBook.PaperImageButton(
            i - 20, j + this.imageHeight / 2 - 14, 20, 38, 84, 0, 38, GuiTextures.Items.GUIDE_BOOK_WIDGETS, 256, 256, button -> this.displayBreadcrumb(false)
        );
        this.addRenderableWidget(this.back);
        this.switchConfig_HUD = new GuiGuideBook.PaperImageButton(
                i + 35, j + this.imageHeight - 6, 18, 28, 136, 0, 28, GuiTextures.Items.GUIDE_BOOK_WIDGETS, 256, 256, button -> {
                    int cur = ClientConfigValues.CodexBackMode.ordinal();
                    ClientConfig.setCodexBackStyle((cur + 1) % ClientConfigValues.CodexMode.values().length);
                    ClientConfig.bakeConfig();
                    ((GuiGuideBook.PaperImageButton)button).setTooltip(Component.translatable(ClientConfigValues.CodexBackMode.getLocalizationKey()));
                }
            )
            .setTooltip(Component.translatable(ClientConfigValues.CodexBackMode.getLocalizationKey()));
        this.switchConfig_HUDPOS = new GuiGuideBook.PaperImageButton(
                i + 55, j + this.imageHeight - 6, 18, 28, 172, 0, 28, GuiTextures.Items.GUIDE_BOOK_WIDGETS, 256, 256, button -> {
                    int cur = ClientConfigValues.HudPosition.ordinal();
                    ClientConfig.setHudPosition((cur + 1) % ClientConfigValues.HudPos.values().length);
                    ClientConfig.bakeConfig();
                    ((GuiGuideBook.PaperImageButton)button).setTooltip(Component.translatable(ClientConfigValues.HudPosition.getLocalizationKey()));
                }
            )
            .setTooltip(Component.translatable(ClientConfigValues.HudPosition.getLocalizationKey()));
        this.switchConfig_PINSIZE = new GuiGuideBook.PaperImageButton(
                i + 75, j + this.imageHeight - 6, 18, 28, 190, 0, 28, GuiTextures.Items.GUIDE_BOOK_WIDGETS, 256, 256, button -> {
                    int cur = ClientConfigValues.PinnedRecipeScale.ordinal();
                    ClientConfig.setPinnedRecipeScale((cur + 1) % ClientConfigValues.HudMode.values().length);
                    ClientConfig.bakeConfig();
                    ((GuiGuideBook.PaperImageButton)button).setTooltip(Component.translatable(ClientConfigValues.PinnedRecipeScale.getLocalizationKey()));
                }
            )
            .setTooltip(Component.translatable(ClientConfigValues.PinnedRecipeScale.getLocalizationKey()));
        this.switchConfig_BACK = new GuiGuideBook.PaperImageButton(
                i + 95, j + this.imageHeight - 6, 18, 28, 154, 0, 28, GuiTextures.Items.GUIDE_BOOK_WIDGETS, 256, 256, button -> {
                    int cur = ClientConfigValues.ShowHudMode.ordinal();
                    ClientConfig.setHudMode((cur + 1) % ClientConfigValues.HudMode.values().length);
                    ClientConfig.bakeConfig();
                    ((GuiGuideBook.PaperImageButton)button).setTooltip(Component.translatable(ClientConfigValues.ShowHudMode.getLocalizationKey()));
                }
            )
            .setTooltip(Component.translatable(ClientConfigValues.ShowHudMode.getLocalizationKey()));
        this.addRenderableWidget(this.switchConfig_HUD);
        this.addRenderableWidget(this.switchConfig_HUDPOS);
        this.addRenderableWidget(this.switchConfig_PINSIZE);
        this.addRenderableWidget(this.switchConfig_BACK);
        this.closeRecipe = new GuiGuideBook.PaperImageButton(
            i + 210, j - 30, 14, 14, 104, 0, 14, GuiTextures.Items.GUIDE_BOOK_WIDGETS, 256, 256, button -> this.displayBreadcrumb(false)
        );
        this.pinRecipe = new SheetImageButton(i + 30, j - 30, 14, 14, 104, 43, 14, GuiTextures.Items.GUIDE_BOOK_WIDGETS, 256, 256, button -> {
            if (HUDOverlayRenderer.instance.getPinnedrecipe() != null && HUDOverlayRenderer.instance.getPinnedrecipe().equals(this.currentRecipe)) {
                HUDOverlayRenderer.instance.setPinnedRecipe(null);
            } else {
                HUDOverlayRenderer.instance.setPinnedRecipe(this.currentRecipe.clone(0, 0, true));
            }
        });
        this.displayBreadcrumb(false);
        ManaAndArtifice.instance.proxy.playSingleSound(SFX.Gui.BOOK_OPEN);
    }

    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if ((
                ClientConfigValues.CodexBackMode == ClientConfigValues.CodexMode.EscUIBack
                    || ClientConfigValues.CodexBackMode == ClientConfigValues.CodexMode.RMouseUIEscBack
            )
            && keyCode == 256) {
            if (this.isSearching) {
                this.clearSearch(false);
            } else if (this.currentRecipe != null) {
                this.clearDisplayedRecipe(false);
            } else if (this.progression.peekCodexBreadcrumb() == null) {
                this.onClose();
                return true;
            }

            this.displayBreadcrumb(false);
            return true;
        } else if (this.isSearching && keyCode != 256 && this.getFocused() != null) {
            this.getFocused().keyPressed(keyCode, scanCode, modifiers);
            return true;
        } else {
            return super.keyPressed(keyCode, scanCode, modifiers);
        }
    }

    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if ((
                ClientConfigValues.CodexBackMode == ClientConfigValues.CodexMode.RMouseUIBackEscOut
                    || ClientConfigValues.CodexBackMode == ClientConfigValues.CodexMode.RMouseUIEscBack
            )
            && button == 1) {
            if (this.isSearching) {
                if (this.searchBox.isMouseOver(mouseX, mouseY)) {
                    this.searchBox.setValue("");

                    for (GuiGuideBook.CodexSearchResult r : this.searchResults) {
                        this.removeWidget(r);
                    }

                    this.searchResults.clear();
                    return true;
                }

                this.clearSearch(false);
            } else if (this.currentRecipe != null) {
                this.clearDisplayedRecipe(false);
            }

            this.displayBreadcrumb(false);
            return true;
        } else {
            return super.mouseClicked(mouseX, mouseY, button);
        }
    }

    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double delta) {
        if (this.currentRecipe == null && !this.isSearching) {
            if (delta > 0.0) {
                this.decrementPage();
            } else {
                this.incrementPage();
            }

            return true;
        } else {
            return super.mouseScrolled(mouseX, mouseY, scrollX, delta);
        }
    }

    private void toggleSearch() {
        if (this.isSearching) {
            this.clearSearch(true);
        } else {
            this.showSearch(true);
        }
    }

    private void showSearch(boolean pushBreadcrumb) {
        if (pushBreadcrumb) {
            this.pushCategoryBreadcrumb();
            this.clearDisplayedRecipe(true);
        }

        for (Renderable widget : this.renderables) {
            if (widget instanceof AbstractWidget) {
                ((AbstractWidget)widget).active = false;
            }
        }

        for (AbstractWidget widget : this.pageWidgets.getOrDefault(this.page, new ArrayList<>())) {
            if (widget instanceof AbstractWidget && !this.relatedTabs.contains(widget)) {
                widget.active = false;
                widget.visible = false;
            }
        }

        for (AbstractWidget widget : this.pageWidgets.getOrDefault(this.page + 1, new ArrayList<>())) {
            if (widget instanceof AbstractWidget && !this.relatedTabs.contains(widget)) {
                widget.active = false;
                widget.visible = false;
            }
        }

        this.addRenderableWidget(this.searchBackground);
        this.addRenderableWidget(this.searchBox);
        this.addRenderableWidget(this.closeRecipe);
        DelayedEventQueue.pushEvent(this.minecraft.level, new TimedDelayedEvent<>("focus", 10, "focus", this::fixFocus));
        this.isSearching = true;
    }

    private void clearSearch(boolean pushBreadcrumb) {
        if (pushBreadcrumb) {
            this.pushBreadcrumb(Type.SEARCH, this.searchBox.getValue());
        }

        this.removeWidget(this.searchBox);
        this.removeWidget(this.searchBackground);
        this.removeWidget(this.closeRecipe);

        for (GuiGuideBook.CodexSearchResult r : this.searchResults) {
            this.removeWidget(r);
        }

        this.searchResults.clear();
        this.searchBox.setValue("");

        for (Renderable widget : this.renderables) {
            if (widget instanceof AbstractWidget) {
                ((AbstractWidget)widget).active = true;
            }
        }

        for (AbstractWidget widget : this.pageWidgets.getOrDefault(this.page, new ArrayList<>())) {
            if (widget instanceof AbstractWidget && !this.relatedTabs.contains(widget)) {
                widget.active = true;
                widget.visible = true;
            }
        }

        for (AbstractWidget widget : this.pageWidgets.getOrDefault(this.page + 1, new ArrayList<>())) {
            if (widget instanceof AbstractWidget && !this.relatedTabs.contains(widget)) {
                widget.active = true;
                widget.visible = true;
            }
        }

        this.isSearching = false;
    }

    private void runSearch(String term) {
        if (term.length() >= 3) {
            for (GuiGuideBook.CodexSearchResult r : this.searchResults) {
                this.removeWidget(r);
            }

            this.searchResults.clear();
            MutableInt yCoord = new MutableInt(this.topPos - 10);

            for (GuideBookEntries.GuidebookSearchResult e : GuideBookEntries.INSTANCE.searchEntries(term, this.progression.getTier(), 24)) {
                if (e.isEntry()) {
                    GuiGuideBook.CodexSearchResult csr = new GuiGuideBook.CodexSearchResult(
                        this.leftPos + 35,
                        yCoord.getValue(),
                        e.getEntry().getCategory().getDisplayStack().getHoverName().getString() + " > " + e.getEntry().getFirstTitle(),
                        button -> {
                            this.clearSearch(true);
                            this.setCurrentEntry(e.getEntry().getName(), false);
                        }
                    );
                    this.addRenderableWidget(csr);
                    this.searchResults.add(csr);
                    yCoord.add(csr.getHeight() + 2);
                } else if (e.isRecipe()) {
                    MutableComponent ttc = Component.translatable("gui.mna.codex_search.recipe." + e.getRecipe().getType());
                    GuiGuideBook.CodexSearchResult csr;
                    if (!e.getOutputStack().isEnchanted()) {
                        csr = new GuiGuideBook.CodexSearchResult(
                            this.leftPos + 35, yCoord.getValue(), ttc.append(e.getOutputStack().getHoverName()).getString(), button -> {
                                this.clearSearch(true);
                                this.displayRecipe(e.getRecipe(), false);
                            }
                        );
                    } else {
                        var enchs = e.getOutputStack().getTagEnchantments();

                        for (var enchantment : enchs.entrySet()) {
                            ttc.append(Enchantment.getFullname(enchantment.getKey(), enchantment.getIntValue()));
                        }

                        csr = new GuiGuideBook.CodexSearchResult(this.leftPos + 35, yCoord.getValue(), ttc.getString(), button -> {
                            this.clearSearch(true);
                            this.displayRecipe(e.getRecipe(), false);
                        });
                    }

                    this.addRenderableWidget(csr);
                    this.searchResults.add(csr);
                    yCoord.add(csr.getHeight() + 2);
                }

                if (yCoord.intValue() > this.topPos + 200 - 9) {
                    break;
                }
            }
        }
    }

    private ItemStack lookupResource(ResourceLocation rLoc) {
        Item item = BuiltInRegistries.ITEM.get(rLoc);
        if (item != null && item != Items.AIR) {
            return new ItemStack(item);
        }

        Block block = BuiltInRegistries.BLOCK.get(rLoc);
        return block != null && block != Blocks.AIR ? new ItemStack(block) : ItemStack.EMPTY;
    }

    private ISpellComponent lookupSpell(ResourceLocation rLoc) {
        ISpellComponent output = null;
        output = Registries.Shape.get().getValue(rLoc);
        if (output != null) {
            return output;
        }

        output = Registries.SpellEffect.get().getValue(rLoc);
        return output != null ? output : Registries.Modifier.get().getValue(rLoc);
    }

    private void fixFocus(String identifier, String data) {
        this.searchBox.setFocused(true);
        this.setFocused(this.searchBox);
    }

    private void displayRecipe(RelatedRecipe rr, boolean pushBreadcrumb) {
        if (pushBreadcrumb) {
            this.pushBreadcrumb(Type.ENTRY, this.currentEntry.getName());
        }

        this.clearDisplayedRecipe(true);
        this.currentRecipe = rr.constructRenderer(this.leftPos + (this.imageWidth - 218) / 2, this.topPos + (this.imageHeight - 256) / 2, this::setTooltip);
        if (this.currentRecipe != null) {
            for (Renderable widget : this.renderables) {
                if (widget instanceof AbstractWidget && !this.relatedTabs.contains(widget)) {
                    ((AbstractWidget)widget).active = false;
                }
            }

            for (AbstractWidget widget : this.pageWidgets.getOrDefault(this.page, new ArrayList<>())) {
                if (widget instanceof AbstractWidget && !this.relatedTabs.contains(widget)) {
                    widget.active = false;
                    widget.visible = false;
                }
            }

            for (AbstractWidget widget : this.pageWidgets.getOrDefault(this.page + 1, new ArrayList<>())) {
                if (widget instanceof AbstractWidget && !this.relatedTabs.contains(widget)) {
                    widget.active = false;
                    widget.visible = false;
                }
            }

            this.addRenderableWidget(this.currentRecipe);
            this.addRenderableWidget(this.closeRecipe);
            this.addRenderableWidget(this.pinRecipe);
        }
    }

    private void clearDisplayedRecipe(boolean pushBreadcrumb) {
        if (this.currentRecipe != null) {
            if (pushBreadcrumb) {
                CodexBreadcrumb lastBreadcrumb = this.progression.peekCodexBreadcrumb();
                if (lastBreadcrumb.Type == Type.RECIPE) {
                    this.progression.popCodexBreadcrumb();
                }

                this.pushBreadcrumb(
                    Type.RECIPE,
                    this.currentRecipe.getRegistryName().toString(),
                    Arrays.asList(this.currentRecipe.getRecipeIds()).stream().map(rLoc -> rLoc.toString()).collect(Collectors.toList()).toArray(new String[0])
                );
            }

            this.removeWidget(this.currentRecipe);
            this.removeWidget(this.closeRecipe);
            this.removeWidget(this.pinRecipe);

            for (Renderable widget : this.renderables) {
                if (widget instanceof AbstractWidget) {
                    ((AbstractWidget)widget).active = true;
                }
            }

            for (AbstractWidget widget : this.pageWidgets.getOrDefault(this.page, new ArrayList<>())) {
                if (widget instanceof AbstractWidget && !this.relatedTabs.contains(widget)) {
                    widget.active = true;
                    widget.visible = true;
                }
            }

            for (AbstractWidget widget : this.pageWidgets.getOrDefault(this.page + 1, new ArrayList<>())) {
                if (widget instanceof AbstractWidget && !this.relatedTabs.contains(widget)) {
                    widget.active = true;
                    widget.visible = true;
                }
            }

            this.currentRecipe = null;
        }
    }

    private void lookupAndShowRecipe(String recipeId, boolean pushBreadcrumb) {
        ResourceLocation search = ResourceLocation.parse(recipeId);

        for (Entry<String, GuidebookEntry> e : GuideBookEntries.INSTANCE.getAllEntries()) {
            for (RelatedRecipe rr : e.getValue().getRelatedRecipes()) {
                for (ResourceLocation s : rr.getResourceLocations()) {
                    if (s.equals(search)) {
                        this.displayRecipe(rr, pushBreadcrumb);
                        return;
                    }
                }
            }
        }
    }

    private void decrementPage() {
        if (!this.hasOverlay()) {
            this.page -= 2;
            if (this.max_pages > 1) {
                this.nextPage.visible = true;
                this.nextPage.active = true;
            }

            if (this.page <= 0) {
                this.page = 0;
                this.prevPage.visible = false;
                this.prevPage.active = false;
            }
        }
    }

    private void incrementPage() {
        if (!this.hasOverlay()) {
            this.page += 2;
            if (this.max_pages > 1) {
                this.prevPage.visible = true;
                this.prevPage.active = true;
            }

            if (this.page >= this.max_pages - 1) {
                this.page = this.max_pages - 1;
                if (this.page % 2 == 1) {
                    this.page++;
                }

                this.nextPage.visible = false;
                this.nextPage.active = false;
            }
        }
    }

    private void pushCategoryBreadcrumb() {
        if (this.currentCategory != null && this.currentRecipe == null && !this.isSearching) {
            String key = this.currentCategory.getId();
            this.pushBreadcrumb(Type.CATEGORY, key);
        }
    }

    private void pushBreadcrumb(CodexBreadcrumb.Type type, String key, String... metadata) {
        this.progression.pushCodexBreadcrumb(type, key, this.page, metadata);
    }

    private void displayBreadcrumb(boolean peek) {
        CodexBreadcrumb breadcrumb = peek ? this.progression.peekCodexBreadcrumb() : this.progression.popCodexBreadcrumb();
        if (breadcrumb == null) {
            this.setupIndexView(false, 0);
        } else {
            this.clearDisplayedRecipe(false);
            this.clearSearch(false);
            switch (breadcrumb.Type) {
                case ENTRY:
                    this.setCurrentEntry(breadcrumb.Key, false);
                    break;
                case RECIPE:
                    this.lookupAndShowRecipe(breadcrumb.Key, false);
                    break;
                case SEARCH:
                    this.showSearch(false);
                    this.searchBox.setValue(breadcrumb.Key);
                    break;
                case CATEGORY:
                    try {
                        this.setupCategoryView(EntryCategory.valueOf(breadcrumb.Key), breadcrumb.Page, false);
                        this.setupIndexView(false, breadcrumb.Page);
                    } catch (Throwable t) {
                        this.setupIndexView(false, 0);
                    }
                    break;
                case INDEX:
                    this.setupIndexView(false, breadcrumb.Page);
                    break;
                default:
                    return;
            }
        }
    }

    private void setupIndexView(boolean pushBreadcrumb, int page) {
        if (pushBreadcrumb) {
            this.pushCategoryBreadcrumb();
        }

        this.currentEntry = null;
        this.clearRelatedTabs();
        this.setupCategorySelectionButtons();
        this.setupCategoryItemButtons();
        this.setupCategoryView(this.currentCategory, page, false);
        this.pageWidgets.clear();
    }

    private void setupCategoryView(EntryCategory value, boolean pushBreadcrumb) {
        this.setupCategoryView(value, 0, pushBreadcrumb);
    }

    private void setupCategoryView(EntryCategory value, int page, boolean pushBreadcrumb) {
        if (pushBreadcrumb) {
            this.pushCategoryBreadcrumb();
        }

        int playerTier = this.progression.getTier();
        this.max_pages = 1;
        this.categoryButtons.forEach(c -> {
            c.active = c.category == value && c.tier <= playerTier;
            c.visible = c.active;
            if (c.active) {
                this.max_pages = Math.max(this.max_pages, c.page);
            }
        });
        this.prevPage.visible = this.prevPage.active = page > 0;
        this.page = Mth.clamp(page, 0, this.max_pages);
        if (this.max_pages > 1) {
            this.nextPage.visible = true;
            this.nextPage.active = true;
        } else {
            this.nextPage.visible = false;
            this.nextPage.active = false;
        }

        this.back.active = this.back.visible = false;
        this.currentCategory = value;
    }

    private void setCurrentEntry(String id, boolean pushBreadcrumb) {
        if (pushBreadcrumb) {
            this.pushCategoryBreadcrumb();
        }

        this.hideCategoryView();
        this.clearRelatedTabs();
        this.currentEntry = GuideBookEntries.INSTANCE.getEntry(id);
        this.currentEntry.setRead();
        this.setupEntryRelatedButtons();
        this.setupEntryPages();
        this.page = 0;
    }

    private void hideCategoryView() {
        this.categoryButtons.forEach(c -> c.active = c.visible = false);
        this.back.active = this.back.visible = true;
    }

    private void setupCategoryItemButtons() {
        for (GuiGuideBook.CategoryItemButton catBtn : this.categoryButtons) {
            this.removeWidget(catBtn);
        }

        this.categoryButtons.clear();

        for (EntryCategory value : EntryCategory.values()) {
            int x = this.leftPos + 15;
            int y = this.topPos + 10 + 20;
            int y_max = this.topPos + 168;
            int render_page = 0;
            int entryCount = 1;
            String entryPrefix = "* ";
            List<GuidebookEntry> entries = GuideBookEntries.INSTANCE.getEntries(value).stream().collect(Collectors.toList());
            Collections.sort(entries, new Comparator<GuidebookEntry>() {
                public int compare(GuidebookEntry o1, GuidebookEntry o2) {
                    Integer index1 = o1.getIndex();
                    Integer index2 = o2.getIndex();
                    return index1 == index2 ? o1.getName().compareTo(o2.getName()) : index1.compareTo(index2);
                }
            });

            for (GuidebookEntry e : entries) {
                if (e.getTier() <= this.progression.getTier()) {
                    String disp = I18n.get(e.getFirstTitle(), new Object[0]);
                    if (!e.isRead()) {
                        disp = entryPrefix + disp;
                    }

                    int countWidth = this.font.width(" " + entryCount);
                    List<FormattedText> split_lines = this.font.getSplitter().splitLines(disp, 108 - countWidth, Style.EMPTY);
                    disp = split_lines.get(split_lines.size() - 1).getString();
                    char spacer = '.';
                    int width = this.font.width(disp);
                    int padding = 15 - countWidth;
                    int spacerWidth = this.font.width(spacer + "");
                    int nonPaddedWidth = 108 - countWidth - padding;
                    int requiredPaddingWidth = nonPaddedWidth - width;
                    int numSpacers = 0;
                    if (nonPaddedWidth > 0 && requiredPaddingWidth > spacerWidth) {
                        numSpacers = requiredPaddingWidth / spacerWidth;
                    }

                    if (numSpacers > 0) {
                        char[] spacers = new char[numSpacers];
                        Arrays.fill(spacers, spacer);
                        disp = disp + String.copyValueOf(spacers);
                    }

                    split_lines.set(split_lines.size() - 1, Component.literal(disp));
                    List<Component> split_lines_cast = new ArrayList<>();

                    for (FormattedText split : split_lines) {
                        String s = split.getString();
                        if (s.startsWith(entryPrefix)) {
                            split_lines_cast.add(
                                Component.literal(entryPrefix)
                                    .withStyle(ChatFormatting.AQUA)
                                    .append(Component.literal(s.substring(2)).withStyle(ChatFormatting.BLACK))
                            );
                        } else {
                            split_lines_cast.add(Component.literal(s));
                        }
                    }

                    GuiGuideBook.CategoryItemButton btn = new GuiGuideBook.CategoryItemButton(
                        value, render_page, entryCount, x, y, e, split_lines_cast, button -> {
                            this.hideCategoryView();
                            this.setCurrentEntry(e.getName(), true);
                        }
                    );
                    if (y + btn.getHeight() > y_max) {
                        render_page++;
                        y = this.topPos + 10 + 20;
                        if (render_page % 2 == 1) {
                            x = this.leftPos + 133;
                        } else {
                            x = this.leftPos + 15;
                        }

                        btn.setX(x);
                        btn.setY(y);
                        btn.page = render_page;
                    }

                    this.addRenderableWidget(btn);
                    this.categoryButtons.add(btn);
                    y += btn.getHeight();
                    entryCount++;
                }
            }
        }
    }

    private void clearRelatedTabs() {
        for (SheetImageButton btn : this.relatedTabs) {
            this.removeWidget(btn);
        }
    }

    private void setupEntryPages() {
        this.max_pages = 1;
        this.pageWidgets.entrySet().forEach(e -> e.getValue().forEach(widget -> this.removeWidget(widget)));
        this.pageWidgets.clear();
        if (this.currentEntry != null) {
            int x = 15;
            int y = 10;
            int page = -1;

            for (IEntrySection section : this.currentEntry.getSections().stream().sorted((a, b) -> b.getPage() - a.getPage()).collect(Collectors.toList())) {
                if (section.getPage() > this.max_pages) {
                    this.max_pages = section.getPage();
                }

                if (page != section.getPage()) {
                    page = section.getPage();
                    y = this.topPos + 10;
                    x = this.leftPos + (page % 2 == 0 ? 15 : 133);
                }

                ArrayList<AbstractWidget> curPageWidgets = new ArrayList<>(this.pageWidgets.getOrDefault(section.getPage(), new ArrayList<>()));
                curPageWidgets.addAll(section.getWidgets(this, x, y, 108, 168, this::setTooltip, this::lookupAndShowRecipe, this::setCurrentEntry));
                this.pageWidgets.put(section.getPage(), curPageWidgets);
                y += section.getHeight(168);
            }
        }

        this.prevPage.visible = false;
        this.prevPage.active = false;
        if (this.max_pages > 1) {
            this.nextPage.visible = true;
            this.nextPage.active = true;
        } else {
            this.nextPage.visible = false;
            this.nextPage.active = false;
        }
    }

    private void setupCategorySelectionButtons() {
        int step = 19;
        int x = this.leftPos + this.imageWidth - 7;
        int y = this.topPos + 4;
        int x_custom = this.leftPos + this.imageWidth - step - 7;
        int y_custom = this.topPos + this.imageHeight - 4;

        for (EntryCategory value : EntryCategory.values()) {
            boolean entryShown = false;

            for (GuidebookEntry e : GuideBookEntries.INSTANCE.getEntries(value).stream().collect(Collectors.toList())) {
                if (e.getTier() <= this.progression.getTier()) {
                    entryShown = true;
                    break;
                }
            }

            if (entryShown) {
                ItemStack stack = value.getDisplayStack();
                if (!stack.isEmpty()) {
                    int width = value.isCustom() ? 18 : 28;
                    int height = value.isCustom() ? 28 : 18;
                    int u = value.isCustom() ? 208 : 28;
                    int v = value.isCustom() ? 0 : 54;
                    int hoverOffset = height;
                    ImageItemStackButton btn = new ImageItemStackButton(
                        value.isCustom() ? x_custom : x,
                        value.isCustom() ? y_custom : y,
                        width,
                        height,
                        u,
                        v,
                        hoverOffset,
                        GuiTextures.Items.GUIDE_BOOK_WIDGETS,
                        256,
                        256,
                        button -> this.setupCategoryView(value, true),
                        this::setTooltip,
                        stack,
                        false
                    );
                    this.addRenderableWidget(btn);
                    this.relatedTabs.add(btn);
                    if (value.isCustom()) {
                        x_custom -= step;
                    } else {
                        y += step;
                    }
                }
            }
        }
    }

    private void setupEntryRelatedButtons() {
        if (this.currentEntry != null) {
            int i = this.leftPos;
            int j = this.topPos;
            int x = i + this.imageWidth - 7;
            int y = j + 5;
            int y_step = 19;
            if (this.currentEntry.getRelatedRecipes().size() > 0) {
                y_step = Math.min(20, 170 / this.currentEntry.getRelatedRecipes().size());
            }

            int playerTier = this.progression.getTier();

            for (RelatedRecipe rr : this.currentEntry.getRelatedRecipes()) {
                if (rr.getTier() <= playerTier) {
                    if (rr.getType().equals("spell_part")) {
                        ISpellComponent part = this.lookupSpell(rr.getResourceLocations()[0]);
                        if (part == null) {
                            continue;
                        }

                        GuiGuideBook.ImageSpellPartButton btn = new GuiGuideBook.ImageSpellPartButton(
                            x,
                            y,
                            28,
                            18,
                            56,
                            0,
                            18,
                            GuiTextures.Items.GUIDE_BOOK_WIDGETS,
                            256,
                            256,
                            button -> this.displayRecipe(rr, true),
                            part.getGuiIcon(),
                            part.getRegistryName()
                        );
                        this.addRenderableWidget(btn);
                        this.relatedTabs.add(btn);
                    } else {
                        ItemStack stack = this.lookupResource(rr.getResourceLocations()[0]);
                        if (stack.isEmpty()) {
                            Optional<? extends Recipe<?>> pattern = this.minecraft.level.getRecipeManager().byKey(rr.getResourceLocations()[0]).map(net.minecraft.world.item.crafting.RecipeHolder::value);
                            if (pattern.isPresent()) {
                                if (pattern.get() instanceof AMRecipeBase) {
                                    stack = ((AMRecipeBase)pattern.get()).getGuiRepresentationStack();
                                } else {
                                    stack = pattern.get().getResultItem(this.minecraft.level.registryAccess());
                                }
                            }
                        }

                        if (!stack.isEmpty()) {
                            ImageItemStackButton btn = new ImageItemStackButton(
                                x,
                                y,
                                28,
                                18,
                                56,
                                0,
                                18,
                                GuiTextures.Items.GUIDE_BOOK_WIDGETS,
                                256,
                                256,
                                button -> this.displayRecipe(rr, true),
                                this::setTooltip,
                                stack
                            );
                            this.addRenderableWidget(btn);
                            this.relatedTabs.add(btn);
                        }
                    }

                    y += y_step;
                }
            }
        }
    }

    private boolean hasOverlay() {
        return this.isSearching || this.currentRecipe != null;
    }

    public void onClose() {
        if (this.isSearching) {
            this.pushBreadcrumb(Type.SEARCH, this.searchBox.getValue());
        } else if (this.currentRecipe != null) {
            this.pushBreadcrumb(Type.RECIPE, this.currentRecipe.getRegistryName().toString());
        } else if (this.currentEntry != null) {
            this.pushBreadcrumb(Type.ENTRY, this.currentEntry.getName());
        } else if (this.currentCategory != null) {
            this.pushBreadcrumb(Type.CATEGORY, this.currentCategory.name());
        }

        ManaAndArtifice.instance.proxy.playSingleSound(SFX.Gui.BOOK_CLOSE);
        super.onClose();
    }

    public void renderWidget(GuiGraphics pGuiGraphics, int mouseX, int mouseY, float partialTick) {
        currentTooltip.clear();
        super.render(pGuiGraphics, mouseX, mouseY, partialTick);
        if (this.isSearching) {
            this.fixFocus("focus", "focus");
        }

        this.pageWidgets.getOrDefault(this.page, new ArrayList<>()).forEach(w -> w.render(pGuiGraphics, mouseX, mouseY, partialTick));
        this.pageWidgets.getOrDefault(this.page + 1, new ArrayList<>()).forEach(w -> w.render(pGuiGraphics, mouseX, mouseY, partialTick));
        if (!currentTooltip.isEmpty()) {
            pGuiGraphics.renderTooltip(this.font, Lists.transform(currentTooltip, Component::getVisualOrderText), mouseX, mouseY);
        }
    }

    protected void renderBg(GuiGraphics pGuiGraphics, float partialTicks, int mouseX, int mouseY) {
        super.renderBackground(pGuiGraphics, 0, 0, 0);
        int i = this.leftPos;
        int j = this.topPos;
        pGuiGraphics.blit(GuiTextures.Items.GUIDE_BOOK, i, j, 0, 0, this.imageWidth, this.imageHeight);
    }

    protected void renderLabels(GuiGraphics pGuiGraphics, int mouseX, int mouseY) {
        if (this.currentRecipe == null && !this.isSearching) {
            if (this.currentEntry == null) {
                this.renderIndex(pGuiGraphics);
            }
        }
    }

    private void renderIndex(GuiGraphics pGuiGraphics) {
        String str = this.currentCategory.getDisplayStack().getHoverName().getString();
        int padding = (108 - this.minecraft.font.width(str)) / 2;
        pGuiGraphics.drawString(this.font, str, 15 + padding, 15, 4210752, false);
    }

    private void setTooltip(List<Component> tooltip) {
        currentTooltip.clear();
        currentTooltip.addAll(tooltip);
    }

    public class CategoryItemButton extends Button {
        public int page;
        public final EntryCategory category;
        private final String count;
        private final int tier;
        private final int overrideColor;
        private final List<Component> tooltipLines;
        private final List<Component> textLines;

        public CategoryItemButton(EntryCategory category, int page, int count, int x, int y, GuidebookEntry entry, List<Component> text, OnPress onPress) {
            super(x, y, 108, 9 * text.size() + 5, text.get(0), onPress, DEFAULT_NARRATION);
            this.page = page;
            this.category = category;
            this.count = count + "";
            this.textLines = text;
            this.tier = entry.getTier();
            this.overrideColor = entry.getOverrideColor();
            this.tooltipLines = entry.getTooltip();
        }

        public void setPage(int page) {
            this.page = page;
        }

        public void playDownSound(SoundManager soundHandler) {
            soundHandler.play(SimpleSoundInstance.forUI(SFX.Gui.PAGE_FLIP, (float)(0.8 + Math.random() * 0.4)));
        }

        protected boolean clicked(double mouseX, double mouseY) {
            return (this.page == GuiGuideBook.this.page || this.page - 1 == GuiGuideBook.this.page)
                && this.active
                && this.visible
                && mouseX >= this.getX()
                && mouseY >= this.getY()
                && mouseX < this.getX() + this.width
                && mouseY < this.getY() + this.height;
        }

        @Override
        public void renderWidget(GuiGraphics pGuiGraphics, int p_renderButton_1_, int p_renderButton_2_, float p_renderButton_3_) {
            if (GuiGuideBook.this.page != this.page && GuiGuideBook.this.page != this.page - 1) {
                return;
            }
            Minecraft minecraft = Minecraft.getInstance();
            Font fontrenderer = minecraft.font;
            RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, this.alpha);
            int j = this.getFGColor();
            int renderY = this.getY();

            for (FormattedText s : this.textLines) {
                int color = j | Mth.ceil(this.alpha * 255.0F) << 24;
                int xOffset = 0;
                if (s instanceof MutableComponent mutableComponent) {
                    for (Component c : mutableComponent.toFlatList()) {
                        if (c.getStyle().getColor() != null) {
                            color = c.getStyle().getColor().getValue();
                        }

                        if (color == 0) {
                            pGuiGraphics.drawString(
                                fontrenderer, c.getString(), this.getX() + xOffset, renderY, j | Mth.ceil(this.alpha * 255.0F) << 24, false
                            );
                        } else {
                            pGuiGraphics.drawString(
                                fontrenderer, c, this.getX() + xOffset, renderY, color | Mth.ceil(this.alpha * 255.0F) << 24, false
                            );
                            xOffset += fontrenderer.width(c);
                        }
                    }
                } else {
                    pGuiGraphics.drawString(fontrenderer, s.getString(), this.getX(), renderY, color, false);
                }

                renderY += 9;
            }

            renderY -= 9;
            pGuiGraphics.drawString(
                fontrenderer,
                this.count,
                this.getX() + this.width - fontrenderer.width(this.count),
                renderY,
                j | Mth.ceil(this.alpha * 255.0F) << 24,
                false
            );
            if (this.tooltipLines != null && this.isHovered) {
                GuiGuideBook.this.setTooltip(this.tooltipLines);
            }
        }

        public int getFGColor() {
            if (this.isHovered && this.active) {
                return 11731123;
            } else {
                return this.overrideColor == -1 ? 4473924 : this.overrideColor;
            }
        }
    }

    public class CodexSearchResult extends Button {
        private List<FormattedText> split_lines;

        public CodexSearchResult(int x, int y, String text, OnPress pressedAction) {
            super(
                x,
                y,
                205,
                9 * GuiGuideBook.this.font.getSplitter().splitLines(Component.literal(text), 200, Style.EMPTY).size(),
                Component.literal(text),
                pressedAction,
                DEFAULT_NARRATION
            );
            this.split_lines = GuiGuideBook.this.font.getSplitter().splitLines(Component.literal(text), 200, Style.EMPTY);
        }

        public void renderWidget(GuiGraphics pGuiGraphics, int mouseX, int mouseY, float partialTicks) {
            Minecraft minecraft = Minecraft.getInstance();
            Font fontrenderer = minecraft.font;
            int renderY = this.getY();

            for (FormattedText props : this.split_lines) {
                pGuiGraphics.drawString(fontrenderer, props.getString(), this.getX(), renderY, this.getFGColor(), false);
                renderY += 9;
            }
        }

        public int getFGColor() {
            return this.isHoveredOrFocused() ? 11731123 : 4473924;
        }
    }

    public class ImageSpellPartButton extends SheetImageButton {
        final ResourceLocation spellTexture;
        final String translateKey;

        public ImageSpellPartButton(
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
            ResourceLocation spellTexture,
            ResourceLocation spellName
        ) {
            super(x, y, width, height, xTexStart, yTexStart, hoverOffset, textureFile, texWidth, texHeight, clickHandler, Component.literal(""));
            this.spellTexture = spellTexture;
            this.translateKey = spellName.toString();
        }

        public void renderWidget(GuiGraphics pGuiGraphics, int p_renderButton_1_, int p_renderButton_2_, float p_renderButton_3_) {
            super.renderWidget(pGuiGraphics, p_renderButton_1_, p_renderButton_2_, p_renderButton_3_);
            RenderSystem.disableDepthTest();
            pGuiGraphics.blit(this.spellTexture, this.getX() + 3, this.getY() + 1, 0.0F, 0.0F, 16, 16, 16, 16);
            RenderSystem.enableDepthTest();
            if (this.active && this.isHovered) {
                List<Component> tt = new ArrayList<>();
                tt.add(Component.translatable(this.translateKey));
                GuiGuideBook.currentTooltip = tt;
            }
        }

        public void playDownSound(SoundManager soundHandler) {
            soundHandler.play(SimpleSoundInstance.forUI(SFX.Gui.PAGE_FLIP, (float)(0.8 + Math.random() * 0.4)));
        }
    }

    public class PaperImageButton extends SheetImageButton {
        private Component tooltip;

        public PaperImageButton(
            int xIn,
            int yIn,
            int widthIn,
            int heightIn,
            int xTexStartIn,
            int yTexStartIn,
            int yDiffTextIn,
            ResourceLocation resourceLocationIn,
            OnPress onPressIn
        ) {
            super(xIn, yIn, widthIn, heightIn, xTexStartIn, yTexStartIn, yDiffTextIn, resourceLocationIn, onPressIn);
        }

        public PaperImageButton(
            int xIn,
            int yIn,
            int widthIn,
            int heightIn,
            int xTexStartIn,
            int yTexStartIn,
            int yDiffTextIn,
            ResourceLocation resourceLocationIn,
            int p_i51136_9_,
            int p_i51136_10_,
            OnPress onPressIn,
            Component textIn
        ) {
            super(xIn, yIn, widthIn, heightIn, xTexStartIn, yTexStartIn, yDiffTextIn, resourceLocationIn, p_i51136_9_, p_i51136_10_, onPressIn, textIn);
        }

        public PaperImageButton(
            int xIn,
            int yIn,
            int widthIn,
            int heightIn,
            int xTexStartIn,
            int yTexStartIn,
            int yDiffTextIn,
            ResourceLocation resourceLocationIn,
            int p_i51135_9_,
            int p_i51135_10_,
            OnPress onPressIn
        ) {
            super(xIn, yIn, widthIn, heightIn, xTexStartIn, yTexStartIn, yDiffTextIn, resourceLocationIn, p_i51135_9_, p_i51135_10_, onPressIn);
        }

        public GuiGuideBook.PaperImageButton setTooltip(Component tooltip) {
            this.tooltip = tooltip;
            return this;
        }

        public void renderWidget(GuiGraphics pGuiGraphics, int mouseX, int mouseY, float partialTicks) {
            super.renderWidget(pGuiGraphics, mouseX, mouseY, partialTicks);
            if (this.active && this.visible && this.isHoveredOrFocused() && this.tooltip != null) {
                GuiGuideBook.currentTooltip.add(this.tooltip);
            }
        }

        public void playDownSound(SoundManager soundHandler) {
            soundHandler.play(SimpleSoundInstance.forUI(SFX.Gui.PAGE_FLIP, (float)(0.8 + Math.random() * 0.4)));
        }
    }
}
