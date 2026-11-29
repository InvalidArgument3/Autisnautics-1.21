# NeoForge 1.21.1 API notes for the port

The port targets **MC 1.21.1 / NeoForge 21.1.265** (exactly what the pack runs). Everything below is
taken from the NeoForge documentation *for 1.21.1*, mirrored locally by `scripts/fetch_docs.py` into
[`docs/neoforge-1.21.1/`](neoforge-1.21.1/INDEX.md) (46 pages, source URLs recorded in each file's
first line). Regenerate with `py scripts/fetch_docs.py`.

Rule for the rest of the port: if a bucket below has a documented 1.21.1 shape, port to **that**,
not to a shim that imitates 1.20.1. The `com.mna.port` shims stay only where they are pure
boilerplate (registration ergonomics, NBT access) and are listed as such.

## Capabilities - [docs](neoforge-1.21.1/inventories-capabilities.md)

1.21.1 has **no `LazyOptional`** and no `ICapabilityProvider`/`ICapabilitySerializable`. Query
returns a nullable capability instance:

```java
IItemHandler handler = level.getCapability(Capabilities.ItemHandler.BLOCK, pos, Direction.NORTH);
IFluidHandlerItem fluid = stack.getCapability(Capabilities.FluidHandler.ITEM);
IItemHandler inv = entity.getCapability(Capabilities.ItemHandler.ENTITY, side);
if (handler != null) { /* use it */ }
```

* Provided types: `Capabilities.ItemHandler.{BLOCK,ENTITY,ENTITY_AUTOMATION,ITEM}`,
  `Capabilities.FluidHandler.{BLOCK,ENTITY,ITEM}`, `Capabilities.EnergyStorage.*`.
* Block capabilities are queried **through the level** with a `BlockPos`, not through the block
  entity.
* Custom capabilities: `BlockCapability.create(name, Class, ContextType)`,
  `ItemCapability.create(...)`, `EntityCapability.create(...)`; register the provider on the **mod
  bus** with `RegisterCapabilitiesEvent#registerBlock/registerItem/registerEntity`.
* Hot paths should cache with `BlockCapabilityCache.create(...)`.
* What M&A actually needs this for (mana pools, curio slots, construct inventories) is mostly
  *per-object state*, which the docs point at attachments instead (below).

Bucket: ~400 errors (`LazyOptional` 296, `common.capabilities` package 98, `getCapability` sites).

## Data attachments - [docs](neoforge-1.21.1/datastorage-attachments.md)

`AttachmentType` is the documented replacement for storing mod data on entities/levels/chunk/etc.,
with optional serialization and syncing. This is the right home for M&A's player mana/progression
data that 1.20.1 modelled as a capability.

## Networking - [docs](neoforge-1.21.1/networking-payload.md), [stream codecs](neoforge-1.21.1/networking-streamcodecs.md)

No `SimpleChannel`, no `NetworkDirection`, no `NetworkRegistry`. Payloads:

```java
@SubscribeEvent // mod bus
public static void register(final RegisterPayloadHandlersEvent event) {
    PayloadRegistrar registrar = event.registrar("1");
    registrar.playToClient(MyData.TYPE, MyData.STREAM_CODEC, ClientHandler::handle);
}

public record MyData(String name, int age) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<MyData> TYPE =
        new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath("mna", "my_data"));
    public static final StreamCodec<FriendlyByteBuf, MyData> STREAM_CODEC = ...;
}
```

Handlers run on the netty thread; use `IPayloadContext#enqueueWork` for world access. Menus are
opened with `ServerPlayer#openMenu(provider, buf -> ...)` (our `com.mna.port.Menus` does exactly
this), and `MenuType` is `new MenuType(MyMenu::new, FeatureFlags.DEFAULT_FLAGS)` or
`IMenuTypeExtension.create(...)` when the menu needs extra open data - see
[menus](neoforge-1.21.1/gui-menus.md).

Bucket: ~250 errors (`NetworkDirection`, `SimpleChannel`, `NetworkHooks`, `IForgeMenuType`).`n`nMenu/screen registration is **done**: `MenuScreens.register` is private in 1.21.1, so the 38 calls in GuiInit moved onto a `RegisterMenuScreensEvent` handler (scripts/rewrite_screens.py).

## Mob effects - [docs](neoforge-1.21.1/items-mobeffects.md)

`MobEffect` instances are referenced through `Holder<MobEffect>`; `MobEffects.X` already is a holder,
and `new MobEffectInstance(Holder<MobEffect>, duration, ...)` takes one. Mod effects registered with
`DeferredRegister<MobEffect>` give `DeferredHolder<MobEffect, MobEffect>` which *is* a `Holder`, so
the mod's effect accessors should hand out holders rather than raw instances. `com.mna.port.Effects.holder`
is the temporary bridge for `MAEffects.*` statics.

Bucket: ~470 (mostly resolved now by the wrap rule, remainder needs holder-typed fields).

## Item data components - [docs](neoforge-1.21.1/items-datacomponents.md)

`ItemStack` NBT is gone; custom data is `DataComponents.CUSTOM_DATA` holding an (immutable)
`CustomData`. `com.mna.port.Nbt` reproduces the old `getOrCreateTag`/`setTag`/`hasTag` semantics by
mutating the tag returned by `CustomData#getUnsafe()`. Proper port target: real data components for
the mod's item state (spell book contents, filter lists, ...).

## Recipes - [docs](neoforge-1.21.1/resources-server-recipes.md)

Recipes have no id (they live in a `RecipeHolder`), `matches(RecipeInput, Level)`,
`assemble(RecipeInput, RegistryAccess)`, and serializers expose `MapCodec`. `RecipeManager#byId`
returns `Optional<RecipeHolder<?>>`. `AMRecipeBase` already stores the id itself; the rest of the 52
recipe classes need the `RecipeInput` rewrite.

Bucket: ~250 (126 `incompatible types: Optional<RecipeHolder<?>>`, plus `matches`/`assemble`).

## Advancements / criteria - [docs](neoforge-1.21.1/resources-server-advancements.md)

Triggers extend `SimpleCriterionTrigger<T extends SimpleInstance>`; the instance implements
`SimpleCriterionTrigger.SimpleInstance` with `Optional<ContextAwarePredicate> player()` and a
`Codec<...>`, not `AbstractCriterionTriggerInstance`/`DeserializationContext`.

Bucket: ~350. **Done**: all 29 trigger classes now implement `SimpleCriterionTrigger.SimpleInstance` with a `Codec` supplied by `com.mna.port.criterion.LegacyCriterion`, which keeps M&A's datapack schema by decoding with the existing JSON parser and re-encoding from the raw JSON the instance carries.

## Enchantments - [docs](neoforge-1.21.1/resources-server-enchantments.md)

Since 1.21 enchantments are data-driven JSON, stored on items as data components, registered through
`DeferredRegister.create(Registries.ENCHANTMENT, "mna")`. The mod's `@ObjectHolder`-derived static
`Enchantment` fields cannot exist any more; they must become `Holder<Enchantment>` resolved from a
registry access (`com.mna.port.LegacyRegistry.bindEnchantments` is the placeholder, still unwired).

Bucket: ~350 total including the enchantment-level APIs.

## Config - [docs](neoforge-1.21.1/misc-config.md)

`ForgeConfigSpec` -> `ModConfigSpec` (`ModConfigSpec.Builder`, `configure`). 244 errors' worth of
`ForgeConfigSpec` still need this rename.

## Resource locations - [docs](neoforge-1.21.1/misc-resourcelocation.md)

Confirms the rewrite already applied: `ResourceLocation.fromNamespaceAndPath(ns, path)`,
`ResourceLocation.parse(string)`, `tryParse`, `withDefaultNamespace`.

## Registries - [docs](neoforge-1.21.1/concepts-registries.md)

`DeferredRegister.create(Registry/ResourceKey, modid)` + `DeferredHolder`; the documented id accessor
is `holder.getKey().location()`, not `getId()`. `com.mna.port.RegistryObject`/`DeferredRegister` are
a compile scaffold that keeps the mod's 1350 1.20.1-shaped call sites working; retire them once the
registration surface is hand-checked.

## Access transformers - [docs](neoforge-1.21.1/advanced-accesstransformers.md)

Format is unchanged from 1.20.1, which is why the converted `accesstransformer.cfg` works; targets
must exist in 1.21.1 or the NeoForm AT step fails, so dead lines get pruned (done).
