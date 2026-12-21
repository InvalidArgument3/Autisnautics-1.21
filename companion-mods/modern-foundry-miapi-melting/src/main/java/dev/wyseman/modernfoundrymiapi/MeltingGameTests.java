package dev.wyseman.modernfoundrymiapi;

import java.util.Map;
import modernmods.modernfoundry.library.recipe.TinkerRecipeTypes;
import modernmods.modernfoundry.library.recipe.melting.IMeltingContainer;
import modernmods.modernfoundry.library.recipe.melting.IMeltingRecipe;
import modernmods.modernfoundry.smeltery.TinkerSmeltery;
import modernmods.modernfoundry.smeltery.block.entity.controller.SmelteryBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import smartin.miapi.item.modular.ModularItem;
import smartin.miapi.modules.ModuleInstance;
import smartin.miapi.modules.StackStorageComponent;

@GameTestHolder("modernfoundrymiapi")
@PrefixGameTestTemplate(false)
public final class MeltingGameTests {
    private static final ResourceLocation MATERIAL_KEY = ResourceLocation.fromNamespaceAndPath("miapi", "material");
    private static final ResourceLocation MODULAR_SWORD = ResourceLocation.fromNamespaceAndPath("miapi", "modular_sword");
    private static final ResourceLocation MODULAR_ARROW = ResourceLocation.fromNamespaceAndPath("miapi", "modular_arrow");
    private static final ResourceLocation MOLTEN_IRON = ResourceLocation.fromNamespaceAndPath("modernfoundry", "molten_iron");
    private static final ResourceLocation MOLTEN_COPPER = ResourceLocation.fromNamespaceAndPath("modernfoundry", "molten_copper");
    private static final ResourceLocation MOLTEN_NETHERITE = ResourceLocation.fromNamespaceAndPath("modernfoundry", "molten_netherite");

    @GameTest(template = "pad")
    public static void meltsIronSwordHeadIntoMoltenIron(GameTestHelper helper) {
        ItemStack sword = buildModularItem(helper, MODULAR_SWORD, "miapi:metal/iron");
        IMeltingContainer container = container(sword);
        IMeltingRecipe recipe = findMeltingRecipe(helper, container);
        helper.assertTrue(recipe instanceof MiapiFoundryMeltingRecipe, "Expected Truly Modular melting recipe, got " + recipe);
        FluidStack output = recipe.getOutput(container);
        helper.assertTrue(output.getFluid() == fluid(MOLTEN_IRON), "Expected molten iron, got " + output);
        helper.assertTrue(output.getAmount() == 180, "Expected 180 mb for a 2-unit iron blade, got " + output.getAmount());
        helper.assertTrue(recipe.getTemperature(container) == 800, "Expected 800 K iron melting temperature");
        helper.assertTrue(recipe.getTime(container) > 0, "Expected positive melting time");
        helper.succeed();
    }

    @GameTest(template = "pad")
    public static void sumsSameMaterialToolHeads(GameTestHelper helper) {
        ModuleInstance ironFront = module(helper, "tm_arsenal:tool/pickaxe_front", "miapi:metal/iron", Map.of());
        ModuleInstance ironBack = module(helper, "tm_arsenal:tool/pickaxe_back", "miapi:metal/iron", Map.of());
        ModuleInstance handle = module(helper, "tm_arsenal:handle/tool", "miapi:wood/wood",
                Map.of("front", ironFront, "back", ironBack));
        ItemStack pickaxe = new ItemStack(item(MODULAR_SWORD));
        handle.writeToItem(pickaxe);
        FluidStack output = MiapiFoundryMeltingRecipe.resolve(pickaxe).fluid();
        helper.assertTrue(output.getFluid() == fluid(MOLTEN_IRON), "Expected molten iron for iron tool heads");
        helper.assertTrue(output.getAmount() == 270, "Expected 270 mb for 2+1 unit iron tool heads, got " + output.getAmount());
        helper.succeed();
    }

    @GameTest(template = "pad")
    public static void rejectsNonMetalWoodAndMixedHeadMaterials(GameTestHelper helper) {
        ItemStack wooden = buildModularItem(helper, MODULAR_SWORD, "miapi:wood/wood");
        helper.assertTrue(MiapiFoundryMeltingRecipe.resolve(wooden) == null, "Wood head must not melt");

        ModuleInstance ironHead = module(helper, "tm_arsenal:tool/pickaxe_front", "miapi:metal/iron", Map.of());
        ModuleInstance copperHead = module(helper, "tm_arsenal:tool/pickaxe_back", "miapi:metal/copper", Map.of());
        ModuleInstance handle = module(helper, "tm_arsenal:handle/tool", "miapi:wood/wood",
                Map.of("front", ironHead, "back", copperHead));
        ItemStack mixed = new ItemStack(item(MODULAR_SWORD));
        handle.writeToItem(mixed);
        helper.assertTrue(MiapiFoundryMeltingRecipe.resolve(mixed) == null, "Ambiguous mixed head materials must not melt");

        ItemStack diamond = buildModularItem(helper, MODULAR_SWORD, "miapi:crystal/diamond");
        helper.assertTrue(MiapiFoundryMeltingRecipe.resolve(diamond) == null, "Non-metal diamond head must not melt");
        helper.succeed();
    }

    @GameTest(template = "pad")
    public static void rejectsBrokenStorageAndStackedItems(GameTestHelper helper) {
        ItemStack visual = buildModularItem(helper, MODULAR_SWORD, "miapi:metal/iron");
        visual.set(ModularItem.IS_VISUAL_ONLY, true);
        helper.assertTrue(MiapiFoundryMeltingRecipe.resolve(visual) == null, "Visual-only/broken items must not melt");

        ItemStack stored = buildModularItem(helper, MODULAR_SWORD, "miapi:metal/iron");
        stored.set(StackStorageComponent.STACK_STORAGE_COMPONENT, Map.of("slot", new ItemStack(Items.STONE)));
        helper.assertTrue(MiapiFoundryMeltingRecipe.resolve(stored) == null, "Items containing stored stacks must not melt");

        ItemStack stacked = buildModularItem(helper, MODULAR_SWORD, "miapi:metal/iron").copyWithCount(2);
        helper.assertTrue(MiapiFoundryMeltingRecipe.resolve(stacked) == null, "Stacked items must not melt as one");
        helper.succeed();
    }

    @GameTest(template = "pad")
    public static void scalesWithDurabilityAndKeepsVanillaPath(GameTestHelper helper) {
        ItemStack sword = buildModularItem(helper, MODULAR_SWORD, "miapi:metal/iron");
        int maxDamage = sword.getMaxDamage();
        helper.assertTrue(maxDamage > 1, "Expected a damageable Truly Modular sword fixture");
        sword.setDamageValue(maxDamage / 2);
        FluidStack damaged = MiapiFoundryMeltingRecipe.resolve(sword).fluid();
        helper.assertTrue(damaged.getAmount() > 0 && damaged.getAmount() < 180,
                "Damaged sword must yield less than full molten iron, got " + damaged.getAmount());

        IMeltingContainer vanilla = container(new ItemStack(Items.IRON_INGOT));
        IMeltingRecipe recipe = findMeltingRecipe(helper, vanilla);
        helper.assertTrue(!(recipe instanceof MiapiFoundryMeltingRecipe), "Vanilla iron ingot must keep existing Modern Foundry recipe");
        FluidStack vanillaOutput = recipe.getOutput(vanilla);
        helper.assertTrue(vanillaOutput.getFluid() == fluid(MOLTEN_IRON) && vanillaOutput.getAmount() == 90,
                "Vanilla iron ingot should still melt to 90 mb molten iron");
        helper.succeed();
    }

    @GameTest(template = "pad")
    public static void meltsArrowHeadByItsHeadMaterial(GameTestHelper helper) {
        ModuleInstance arrow = module(helper, "tm_archery:arrow/head/normal", "miapi:metal/copper", Map.of());
        ItemStack stack = new ItemStack(item(MODULAR_ARROW));
        arrow.writeToItem(stack);
        MiapiFoundryMeltingRecipe.ResolvedOutput output = MiapiFoundryMeltingRecipe.resolve(stack);
        helper.assertTrue(output != null, "Expected arrow head fixture to resolve");
        helper.assertTrue(output.fluid().getFluid() == fluid(MOLTEN_COPPER), "Expected molten copper for copper arrow head");
        helper.assertTrue(output.fluid().getAmount() == 10, "Expected 10 mb for 0.1111 cost copper arrow head, got " + output.fluid().getAmount());
        helper.succeed();
    }

    @GameTest(template = "pad")
    public static void smelteryHeatingStructureMeltsSwordIntoItsTank(GameTestHelper helper) {
        ItemStack sword = buildModularItem(helper, MODULAR_SWORD, "miapi:metal/iron");
        SmelteryBlockEntity smeltery = new SmelteryBlockEntity(
                helper.absolutePos(new BlockPos(1, 1, 1)),
                TinkerSmeltery.smelteryController.get().defaultBlockState());
        smeltery.setLevel(helper.getLevel());
        smeltery.getTank().setCapacity(9000);
        smeltery.getMeltingInventory().resize(3, stack -> {
        });
        smeltery.getMeltingInventory().setStackInSlot(0, sword);
        helper.assertTrue(smeltery.getMeltingInventory().getModule(0).getRequiredTime() > 0,
                "Smeltery melting module should find the Truly Modular recipe and set a melt time");
        helper.assertTrue(smeltery.getMeltingInventory().getModule(0).getRequiredTemp() == 800,
                "Smeltery melting module should require the iron melt temperature");
        smeltery.getMeltingInventory().heatItems(800, 100000);
        smeltery.getMeltingInventory().heatItems(800, 100000);
        FluidStack tankFluid = smeltery.getTank().getFluidInTank(0);
        helper.assertTrue(tankFluid.getFluid() == fluid(MOLTEN_IRON) && tankFluid.getAmount() == 180,
                "Expected smeltery tank to contain 180 mb molten iron, got " + tankFluid);
        helper.assertTrue(smeltery.getMeltingInventory().getStackInSlot(0).isEmpty(),
                "Smeltery should consume the Truly Modular item after melting");
        helper.succeed();
    }

    @GameTest(template = "pad")
    public static void meltsNetheriteHeadThroughExplicitFluidMapping(GameTestHelper helper) {
        ItemStack sword = buildModularItem(helper, MODULAR_SWORD, "miapi:metal/netherite");
        MiapiFoundryMeltingRecipe.ResolvedOutput output = MiapiFoundryMeltingRecipe.resolve(sword);
        helper.assertTrue(output != null, "Expected netherite head to melt");
        helper.assertTrue(output.fluid().getFluid() == fluid(MOLTEN_NETHERITE),
                "Expected molten netherite for a netherite blade, got " + output.fluid());
        helper.assertTrue(output.fluid().getAmount() == 180, "Expected 180 mb for a 2-unit netherite blade");
        helper.succeed();
    }

    private static ItemStack buildModularItem(GameTestHelper helper, ResourceLocation itemId, String material) {
        ModuleInstance blade = module(helper, "tm_arsenal:blade/normal", material, Map.of());
        ModuleInstance guard = module(helper, "tm_arsenal:guard/normal", material, Map.of("blade", blade));
        ModuleInstance handle = module(helper, "tm_arsenal:handle/sword", "miapi:wood/wood", Map.of("guard", guard));
        ItemStack stack = new ItemStack(item(itemId));
        handle.writeToItem(stack);
        return stack;
    }

    private static ModuleInstance module(GameTestHelper helper, String moduleId, String material, Map<String, ModuleInstance> children) {
        return new ModuleInstance(
                ResourceLocation.parse(moduleId),
                Map.of(MATERIAL_KEY, new com.google.gson.JsonPrimitive(material)),
                children,
                helper.getLevel().registryAccess());
    }

    private static Item item(ResourceLocation id) {
        Item item = BuiltInRegistries.ITEM.get(id);
        if (item == null) {
            throw new IllegalStateException("Missing item " + id);
        }
        return item;
    }

    private static Fluid fluid(ResourceLocation id) {
        Fluid fluid = BuiltInRegistries.FLUID.get(id);
        if (fluid == null) {
            throw new IllegalStateException("Missing fluid " + id);
        }
        return fluid;
    }

    private static IMeltingRecipe findMeltingRecipe(GameTestHelper helper, IMeltingContainer container) {
        return helper.getLevel().getRecipeManager()
                .getRecipeFor(TinkerRecipeTypes.MELTING.get(), container, helper.getLevel())
                .map(holder -> holder.value())
                .orElseThrow(() -> new IllegalStateException("No melting recipe found"));
    }

    private static IMeltingContainer container(ItemStack stack) {
        return new IMeltingContainer() {
            @Override
            public ItemStack getStack() {
                return stack;
            }

            @Override
            public IOreRate getOreRate() {
                return new IOreRate() {
                    @Override
                    public int applyOreBoost(OreRateType type, int amount) {
                        return amount;
                    }
                };
            }
        };
    }
}
