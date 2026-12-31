// #500: Stellaris's Radioactive Generator checks for the stellaris:radioactive
// data component (RadioactiveComponent) instead of the #c:ingots/uranium tag.
// Attach the same component as stellaris:uranium_ingot (level=0,
// itemBurnDuration=200, isBlock=false) to the pack's obtainable uranium ingots.
const $AutisBuiltInRegistries500 = Java.loadClass('net.minecraft.core.registries.BuiltInRegistries');
const $AutisLocation500 = Java.loadClass('net.minecraft.resources.ResourceLocation');
const $AutisRadioactiveComponent = Java.loadClass('com.st0x0ef.stellaris.common.data_components.RadioactiveComponent');

const AUTIS_URANIUM_INGOTS = [
    'immersiveengineering:ingot_uranium',
    'nuclearcraftneohaul:uranium_ingot',
];

ItemEvents.modification(event => {
    if (!Platform.isLoaded('stellaris')) return;
    const radioactiveType = $AutisBuiltInRegistries500.DATA_COMPONENT_TYPE.get(
        $AutisLocation500.fromNamespaceAndPath('stellaris', 'radioactive')
    );
    if (radioactiveType == null) {
        console.warn('Autisnautics (#500): stellaris:radioactive data component not registered');
        return;
    }
    const component = new $AutisRadioactiveComponent(0, 200, false);
    for (const id of AUTIS_URANIUM_INGOTS) {
        if (!Item.exists(id)) continue;
        event.modify(id, item => {
            item.set(radioactiveType, component);
        });
    }
});
