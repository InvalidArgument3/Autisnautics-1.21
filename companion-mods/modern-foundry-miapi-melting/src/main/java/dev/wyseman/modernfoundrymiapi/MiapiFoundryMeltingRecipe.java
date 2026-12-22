package dev.wyseman.modernfoundrymiapi;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import modernmods.modernfoundry.library.materials.definition.MaterialId;
import modernmods.modernfoundry.library.recipe.casting.material.MaterialCastingLookup;
import modernmods.modernfoundry.library.recipe.casting.material.MaterialFluidRecipe;
import modernmods.modernfoundry.library.recipe.material.MaterialRecipe;
import modernmods.modernfoundry.library.recipe.material.MaterialRecipeCache;
import modernmods.modernfoundry.library.recipe.melting.IMeltingContainer;
import modernmods.modernfoundry.library.recipe.melting.IMeltingRecipe;
import modernmods.modernfoundry.smeltery.block.entity.module.MeltingModule;
import modernmods.modernfoundry.smeltery.block.entity.tank.SmelteryTank;
import net.minecraft.core.NonNullList;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import smartin.miapi.datapack.ReloadEvents;
import smartin.miapi.item.modular.ModularItem;
import smartin.miapi.material.ComponentMaterial;
import smartin.miapi.material.MaterialProperty;
import smartin.miapi.material.base.Material;
import smartin.miapi.material.composite.CompositeMaterial;
import smartin.miapi.material.properties.AllowedMaterial;
import smartin.miapi.modules.ItemModule;
import smartin.miapi.modules.ModuleInstance;
import smartin.miapi.modules.StackStorageComponent;
import smartin.miapi.modules.abilities.gun.GunMagazineComponent;
import smartin.miapi.modules.properties.inventory.InventoryComponent;
import smartin.miapi.registries.RegistryInventory;

public final class MiapiFoundryMeltingRecipe implements IMeltingRecipe {
    private static final ResourceLocation DEFAULT_ID =
            ResourceLocation.fromNamespaceAndPath(ModernFoundryMiapiCompat.MOD_ID, "truly_modular_melting");
    private static final TagKey<Fluid> METAL_FLUIDS =
            TagKey.create(Registries.FLUID, ResourceLocation.fromNamespaceAndPath("modernfoundry", "tooltips/metal"));
    private static final Map<String, String> EXPLICIT_FLUIDS = Map.of(
            "miapi:metal/iron", "modernfoundry:molten_iron",
            "miapi:metal/copper", "modernfoundry:molten_copper",
            "miapi:metal/gold", "modernfoundry:molten_gold",
            "miapi:metal/netherite", "modernfoundry:molten_netherite"
    );
    private static final int MAX_MODULES = 256;
    private static final double MAX_TOTAL_COST = 64.0;
    private static final int DEFAULT_MOLTEN_AMOUNT = 90;

    private final ResourceLocation id;

    public MiapiFoundryMeltingRecipe(ResourceLocation id) {
        this.id = id == null ? DEFAULT_ID : id;
    }

    public ResourceLocation getId() {
        return id;
    }

    @Override
    public boolean matches(IMeltingContainer inv, Level level) {
        return resolve(inv.getStack()) != null;
    }

    @Override
    public FluidStack getOutput(IMeltingContainer inv) {
        ResolvedOutput output = resolve(inv.getStack());
        return output == null || output.outputs().isEmpty() ? FluidStack.EMPTY : output.outputs().get(0).copy();
    }

    @Override
    public int getTemperature(IMeltingContainer inv) {
        ResolvedOutput output = resolve(inv.getStack());
        return output == null ? 0 : output.temperature();
    }

    @Override
    public int getTime(IMeltingContainer inv) {
        ResolvedOutput output = resolve(inv.getStack());
        if (output == null || output.outputs().isEmpty()) {
            return 0;
        }
        int totalAmount = output.outputs().stream().mapToInt(FluidStack::getAmount).sum();
        return Math.max(1, IMeltingRecipe.calcTimeForAmount(output.temperature(), totalAmount));
    }

    @Override
    public NonNullList<Ingredient> getIngredients() {
        return NonNullList.create();
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return ModernFoundryMiapiCompat.MELTING_SERIALIZER.get();
    }

    public boolean fillAllFluids(MeltingModule module, IFluidHandler handler) {
        if (module == null || handler == null) {
            return false;
        }
        ResolvedOutput output = resolve(module.getStack());
        if (output == null || output.outputs().isEmpty()) {
            return false;
        }
        List<FluidStack> outputs = output.outputs();
        if (handler instanceof SmelteryTank<?> tank) {
            int required = outputs.stream().mapToInt(FluidStack::getAmount).sum();
            if (tank.getRemainingSpace() < required) {
                return false;
            }
            List<FluidStack> filled = new ArrayList<>();
            for (FluidStack stack : outputs) {
                int amount = tank.fill(stack.copy(), FluidAction.EXECUTE);
                if (amount != stack.getAmount()) {
                    if (amount > 0) {
                        tank.drain(stack.copyWithAmount(amount), FluidAction.EXECUTE);
                    }
                    for (FluidStack done : filled) {
                        tank.drain(done, FluidAction.EXECUTE);
                    }
                    return false;
                }
                filled.add(stack.copy());
            }
            return true;
        }
        if (outputs.size() != 1) {
            return false;
        }
        FluidStack single = outputs.get(0);
        if (handler.fill(single.copy(), FluidAction.SIMULATE) != single.getAmount()) {
            return false;
        }
        return handler.fill(single.copy(), FluidAction.EXECUTE) == single.getAmount();
    }

    static ResolvedOutput resolve(ItemStack stack) {
        if (ReloadEvents.isInReload() || stack == null || stack.isEmpty() || stack.getCount() != 1) {
            return null;
        }
        try {
            if (!isEligibleItem(stack)) {
                return null;
            }
            ModuleInstance root = ItemModule.getModules(stack);
            if (root == null || root.getModule() == ItemModule.empty) {
                return null;
            }
            List<ModuleInstance> modules = root.getFlatList();
            if (modules == null || modules.isEmpty() || modules.size() > MAX_MODULES) {
                return null;
            }

            Map<Fluid, FluidTotal> totals = new LinkedHashMap<>();
            double totalCost = 0.0;
            boolean materialBearing = false;
            for (ModuleInstance instance : modules) {
                if (instance == null || instance.getModule() == ItemModule.empty) {
                    continue;
                }
                if (AllowedMaterial.property.getData(instance).isEmpty()) {
                    continue;
                }
                double cost = AllowedMaterial.getMaterialCost(instance);
                if (!(cost > 0.0) || !Double.isFinite(cost)) {
                    return null;
                }
                materialBearing = true;
                Material material = MaterialProperty.getMaterial(instance);
                if (material == null || isUnsupportedMaterial(material)) {
                    return null;
                }
                if (!isMetalLike(material)) {
                    continue;
                }
                ResolvedFluid fluid = resolveFluid(material);
                if (fluid == null) {
                    return null;
                }
                totalCost += cost;
                if (totalCost > MAX_TOTAL_COST) {
                    return null;
                }
                totals.merge(
                        fluid.fluid(),
                        new FluidTotal(fluid.fluid(), fluid.unitAmount(), fluid.temperature(), cost),
                        FluidTotal::merge
                );
            }
            if (!materialBearing || totals.isEmpty()) {
                return null;
            }

            List<FluidStack> outputs = new ArrayList<>();
            int maxTemperature = 0;
            for (FluidTotal total : totals.values()) {
                int rawAmount = (int) Math.round((double) total.unitAmount() * total.cost());
                if (rawAmount <= 0) {
                    return null;
                }
                int amount = scaleForDurability(rawAmount, total.unitAmount(), stack);
                if (amount <= 0) {
                    return null;
                }
                outputs.add(new FluidStack(total.fluid(), amount));
                maxTemperature = Math.max(maxTemperature, total.temperature());
            }
            outputs.sort(Comparator.<FluidStack>comparingInt(FluidStack::getAmount).reversed()
                    .thenComparing(stack2 -> BuiltInRegistries.FLUID.getKey(stack2.getFluid()).toString()));
            return new ResolvedOutput(List.copyOf(outputs), maxTemperature);
        } catch (RuntimeException exception) {
            return null;
        }
    }

    private static boolean isEligibleItem(ItemStack stack) {
        if (!ModularItem.isModularItem(stack) || !ModularItem.isModularItemNoComponent(stack)) {
            return false;
        }
        if (stack.is(RegistryInventory.MIAPI_FORBIDDEN_TAG) || stack.getItem() == RegistryInventory.brokenModualrItem) {
            return false;
        }
        Map<String, ItemStack> stackStorage = stack.get(StackStorageComponent.STACK_STORAGE_COMPONENT);
        if (stackStorage != null && stackStorage.values().stream().anyMatch(s -> s != null && !s.isEmpty())) {
            return false;
        }
        InventoryComponent inventory = stack.get(InventoryComponent.ITEM_INVENTORIES);
        if (inventory != null && inventory.inventories().values().stream()
                .anyMatch(cached -> cached != null && cached.containerContents.stream().anyMatch(s -> !s.isEmpty()))) {
            return false;
        }
        List<ItemStack> magazine = stack.get(GunMagazineComponent.STACK_STORAGE_COMPONENT);
        if (magazine != null && magazine.stream().anyMatch(s -> s != null && !s.isEmpty())) {
            return false;
        }
        int maxDamage = stack.getMaxDamage();
        if (maxDamage > 0 && stack.getDamageValue() >= maxDamage) {
            return false;
        }
        return true;
    }

    private static boolean isUnsupportedMaterial(Material material) {
        if (material instanceof CompositeMaterial || material instanceof ComponentMaterial) {
            return true;
        }
        ResourceLocation id = material.getID();
        if (id == null) {
            return true;
        }
        String fullId = id.toString();
        return fullId.equals("miapi:none") || fullId.equals("miapi:unknown") || fullId.equals("miapi:empty_material")
                || fullId.equals("miapi:component_runtime_material") || fullId.equals("miapi:composite_material");
    }

    private static boolean isMetalLike(Material material) {
        List<String> groups = material.getGroups();
        if (groups != null) {
            for (String group : groups) {
                if ("metal".equalsIgnoreCase(group)) {
                    return true;
                }
            }
        }
        String path = material.getID().getPath();
        return path.equals("metal") || path.startsWith("metal/") || path.contains("/metal/");
    }

    private static ResolvedFluid resolveFluid(Material miMaterial) {
        String materialId = miMaterial.getID().toString();
        String explicitFluid = EXPLICIT_FLUIDS.get(materialId);
        if (explicitFluid != null) {
            ResolvedFluid resolved = fromFluidId(ResourceLocation.tryParse(explicitFluid));
            if (resolved != null) {
                return resolved;
            }
        }

        Set<String> matchedMaterials = new LinkedHashSet<>();
        for (MaterialRecipe recipe : MaterialRecipeCache.getAllRecipes()) {
            if (recipe == null || recipe.getIngredient() == null || recipe.getMaterial() == null
                    || recipe.getMaterial().getVariant() == null || recipe.getMaterial().getVariant().getId() == null) {
                continue;
            }
            for (ItemStack candidate : recipe.getIngredient().getItems()) {
                if (candidate == null || candidate.isEmpty()) {
                    continue;
                }
                if (miMaterial.getValueOfItem(candidate) > 0.0) {
                    matchedMaterials.add(recipe.getMaterial().getVariant().getId().toString());
                    break;
                }
            }
            if (matchedMaterials.size() > 1) {
                return null;
            }
        }
        if (matchedMaterials.size() == 1) {
            String modernFoundryMaterialId = matchedMaterials.iterator().next();
            ResolvedFluid casting = fromModernFoundryMaterial(modernFoundryMaterialId);
            if (casting != null) {
                return casting;
            }
            ResourceLocation materialLocation = ResourceLocation.tryParse(modernFoundryMaterialId);
            if (materialLocation != null) {
                ResolvedFluid convention = fromFluidId(ResourceLocation.fromNamespaceAndPath(
                        "modernfoundry", "molten_" + materialLocation.getPath()));
                if (convention != null) {
                    return convention;
                }
            }
            return null;
        }

        String path = miMaterial.getID().getPath();
        String suffix = path.substring(path.lastIndexOf('/') + 1);
        if (suffix.isEmpty()) {
            return null;
        }
        return fromFluidId(ResourceLocation.fromNamespaceAndPath("modernfoundry", "molten_" + suffix));
    }

    private static ResolvedFluid fromModernFoundryMaterial(String modernFoundryMaterialId) {
        MaterialId materialId = MaterialId.tryParse(modernFoundryMaterialId);
        if (materialId == null) {
            return null;
        }
        for (MaterialFluidRecipe recipe : MaterialCastingLookup.getCastingFluids(materialId)) {
            if (recipe == null || recipe.getOutput() == null || !recipe.getOutput().matchesVariant(materialId)) {
                continue;
            }
            List<FluidStack> fluids = recipe.getFluids();
            if (fluids == null || fluids.isEmpty()) {
                continue;
            }
            FluidStack base = fluids.get(0);
            if (base == null || base.isEmpty() || base.getAmount() <= 0) {
                continue;
            }
            Fluid fluid = base.getFluid();
            if (!isAllowedMetalFluid(fluid)) {
                continue;
            }
            int temperature = recipe.getTemperature();
            if (temperature <= 0) {
                temperature = IMeltingRecipe.getTemperature(fluid);
            }
            if (temperature <= 0) {
                continue;
            }
            return new ResolvedFluid(fluid, base.getAmount(), temperature);
        }
        return null;
    }

    private static ResolvedFluid fromFluidId(ResourceLocation fluidId) {
        if (fluidId == null) {
            return null;
        }
        Fluid fluid = BuiltInRegistries.FLUID.get(fluidId);
        if (fluid == null || fluid == Fluids.EMPTY || !isAllowedMetalFluid(fluid)) {
            return null;
        }
        for (MaterialFluidRecipe recipe : MaterialCastingLookup.getAllCastingFluids()) {
            if (recipe == null || !recipe.matches(fluid)) {
                continue;
            }
            List<FluidStack> fluids = recipe.getFluids();
            if (fluids == null || fluids.isEmpty() || fluids.get(0).isEmpty() || fluids.get(0).getAmount() <= 0) {
                continue;
            }
            int temperature = recipe.getTemperature();
            if (temperature <= 0) {
                temperature = IMeltingRecipe.getTemperature(fluid);
            }
            if (temperature > 0) {
                return new ResolvedFluid(fluid, fluids.get(0).getAmount(), temperature);
            }
        }
        int temperature = IMeltingRecipe.getTemperature(fluid);
        if (temperature <= 0) {
            return null;
        }
        return new ResolvedFluid(fluid, DEFAULT_MOLTEN_AMOUNT, temperature);
    }

    private static boolean isAllowedMetalFluid(Fluid fluid) {
        return BuiltInRegistries.FLUID.getTag(METAL_FLUIDS)
                .map(named -> named.stream().anyMatch(holder -> holder.value() == fluid))
                .orElse(false);
    }

    private static int scaleForDurability(int rawAmount, int unitAmount, ItemStack stack) {
        int maxDamage = stack.getMaxDamage();
        if (maxDamage <= 0 || stack.getDamageValue() <= 0) {
            return rawAmount;
        }
        int remaining = maxDamage - stack.getDamageValue();
        if (remaining <= 0) {
            return 0;
        }
        int unitSize = Math.min(rawAmount, Math.max(1, unitAmount / 9));
        long scaled = (long) rawAmount * remaining / maxDamage;
        if (scaled <= 0) {
            scaled = 1;
        }
        if (scaled <= unitSize) {
            return unitSize;
        }
        if (unitSize > 1) {
            scaled -= scaled % unitSize;
            if (scaled <= 0) {
                scaled = unitSize;
            }
        }
        return (int) Math.min(scaled, rawAmount);
    }

    private record FluidTotal(Fluid fluid, int unitAmount, int temperature, double cost) {
        private FluidTotal merge(FluidTotal other) {
            return new FluidTotal(fluid, unitAmount, Math.max(temperature, other.temperature), cost + other.cost);
        }
    }

    private record ResolvedFluid(Fluid fluid, int unitAmount, int temperature) {
    }

    record ResolvedOutput(List<FluidStack> outputs, int temperature) {
    }
}
