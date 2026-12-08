package dev.wyseman.modernfoundryvestfix;

import com.mojang.authlib.GameProfile;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CandleCakeBlock;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("modernfoundryvestfix")
@PrefixGameTestTemplate(false)
public class VestGameTests {
    @GameTest(template = "pad")
    public static void emptyHandReachesCandleCake(GameTestHelper helper) {
        // Keep the test player off the player list so Foundry does not try to sync a fake client.
        var level = helper.getLevel();
        ServerPlayer player = new ServerPlayer(level.getServer(), level,
            new GameProfile(UUID.randomUUID(), "vest-test"), ClientInformation.createDefault());
        assertExtinguishes(helper, player, new ItemStack(Items.IRON_CHESTPLATE));
        if (ModList.get().isLoaded("modernfoundry")) {
            var vest = BuiltInRegistries.ITEM.getOptional(
                ResourceLocation.fromNamespaceAndPath("modernfoundry", "travelers_chestplate")).orElseThrow();
            assertExtinguishes(helper, player, new ItemStack(vest));
        }
        helper.succeed();
    }

    private static void assertExtinguishes(GameTestHelper helper, ServerPlayer player, ItemStack chestplate) {
        BlockPos cake = new BlockPos(1, 1, 1);
        helper.setBlock(cake.below(), Blocks.STONE);
        helper.setBlock(cake, Blocks.CANDLE_CAKE.defaultBlockState().setValue(CandleCakeBlock.LIT, true));
        player.setItemSlot(EquipmentSlot.CHEST, chestplate);
        BlockPos worldPos = helper.absolutePos(cake);
        BlockHitResult hit = new BlockHitResult(Vec3.atBottomCenterOf(worldPos).add(0, 0.8, 0), Direction.UP, worldPos, false);
        var result = player.gameMode.useItemOn(player, helper.getLevel(), player.getMainHandItem(), InteractionHand.MAIN_HAND, hit);
        helper.assertTrue(result.consumesAction() && !helper.getBlockState(cake).getValue(CandleCakeBlock.LIT),
            "Empty hand failed to extinguish candle while wearing " + chestplate.getItem());
    }
}
