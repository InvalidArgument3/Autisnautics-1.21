package com.mna.items;


import net.minecraft.world.item.Item;
import com.mna.api.ManaAndArtificeMod;
import com.mna.api.capabilities.CodexBreadcrumb;
import com.mna.api.capabilities.CodexBreadcrumb.Type;
import com.mna.api.items.TieredItem;
import com.mna.capabilities.playerdata.progression.PlayerProgressionProvider;
import com.mna.gui.containers.providers.NamedGuideBook;
import com.mna.items.renderers.books.CodexBookRenderer;
import com.mna.tools.DidYouKnowHelper;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LecternBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import com.mna.port.NonNullLazy;
import com.mna.port.Menus;
import com.mna.port.capabilities.Opt;

public class CodexArcana extends TieredItem {
    private int guiOpenCount = 0;
    private long lastActivateTime = 0L;

    public CodexArcana() {
        super(new Properties().stacksTo(1));
    }

    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        consumer.accept(
            new IClientItemExtensions() {
                private final NonNullLazy<BlockEntityWithoutLevelRenderer> ister = NonNullLazy.of(
                    () -> new CodexBookRenderer(Minecraft.getInstance().getBlockEntityRenderDispatcher(), Minecraft.getInstance().getEntityModels())
                );

                @Override
                public BlockEntityWithoutLevelRenderer getCustomRenderer() {
                    return this.ister.get();
                }
            }
        );
    }

    public InteractionResultHolder<ItemStack> use(Level world, Player player, InteractionHand hand) {
        ItemStack book = player.getItemInHand(hand);
        if (hand == InteractionHand.MAIN_HAND) {
            if (!world.isClientSide) {
                if (!ManaAndArtificeMod.checkMagicUnlock((ServerLevel)world, player)) {
                    Menus.openScreen((ServerPlayer)player, new NamedGuideBook());
                }
            } else {
                Opt.of(PlayerProgressionProvider.get(player)).ifPresent(p -> {
                    if (p.peekCodexBreadcrumb() != null && p.peekCodexBreadcrumb().Type == Type.RECIPE) {
                        if (world.getGameTime() - this.lastActivateTime < 200L) {
                            this.guiOpenCount++;
                            if (this.guiOpenCount >= 4) {
                                DidYouKnowHelper.CheckAndShowDidYouKnow(player, "helptip.mna.pin_recipe");
                            }
                        }
                    } else {
                        this.guiOpenCount = 0;
                    }

                    this.lastActivateTime = world.getGameTime();
                });
            }
        }

        return InteractionResultHolder.success(book);
    }

    public InteractionResult useOn(UseOnContext context) {
        Level world = context.getLevel();
        BlockPos blockpos = context.getClickedPos();
        BlockState blockstate = world.getBlockState(blockpos);
        if (blockstate.is(Blocks.LECTERN)) {
            return LecternBlock.tryPlaceBook(context.getPlayer(), world, blockpos, blockstate, context.getItemInHand())
                ? InteractionResult.sidedSuccess(world.isClientSide)
                : InteractionResult.PASS;
        } else {
            return InteractionResult.PASS;
        }
    }
}
