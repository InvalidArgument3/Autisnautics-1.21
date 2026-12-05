// Keeps #autisnautics:soulbound items (starting with the Copper Adventurer's Harness)
// across death with all 1.21.1 DataComponents intact (fuel, installed Backtank + air,
// enchantments, custom names, etc.):
// - Worn in Curios: DropRule.ALWAYS_KEEP keeps the live ItemStack in-slot (never dropped).
// - In regular inventory/offhand/armor: pulled on LivingDeathEvent (HIGH priority, before
//   Corpse snapshots at LOWEST), serialized via ItemStack.save(registryAccess) into
//   persistentData, copied on PlayerEvent$Clone, and restored on respawn/login.

const SOULBOUND_TAG = 'autisnautics:soulbound'
const SOULBOUND_DATA_KEY = 'autis_soulbound_items'

const $EventPriority = Java.loadClass('net.neoforged.bus.api.EventPriority')
const $LivingDeathEvent = Java.loadClass('net.neoforged.neoforge.event.entity.living.LivingDeathEvent')
const $PlayerCloneEvent = Java.loadClass('net.neoforged.neoforge.event.entity.player.PlayerEvent$Clone')
const $ServerPlayer = Java.loadClass('net.minecraft.server.level.ServerPlayer')
const $GameRules = Java.loadClass('net.minecraft.world.level.GameRules')
const $ItemStack = Java.loadClass('net.minecraft.world.item.ItemStack')
const $CompoundTag = Java.loadClass('net.minecraft.nbt.CompoundTag')
const $ListTag = Java.loadClass('net.minecraft.nbt.ListTag')
const $Tag = Java.loadClass('net.minecraft.nbt.Tag')
const $DropRulesEvent = Java.loadClass('top.theillusivec4.curios.api.event.DropRulesEvent')
const $CurioDropRule = Java.loadClass('top.theillusivec4.curios.api.type.capability.ICurio$DropRule')

ServerEvents.tags('item', event => {
    event.add(SOULBOUND_TAG, 'adventurers_harness_portals:copper_harness')
})

function isSoulboundStack(stack) {
    try {
        if (!stack || stack.isEmpty()) return false
        let wrapped = Item.of(stack)
        return wrapped.id == 'adventurers_harness_portals:copper_harness' || wrapped.hasTag(SOULBOUND_TAG)
    } catch (e) {
        console.error('[soulbound] isSoulboundStack error: ' + e)
        return false
    }
}

function restoreSoulboundItems(player) {
    try {
        if (!(player instanceof $ServerPlayer)) return
        let data = player.persistentData
        if (!data.contains(SOULBOUND_DATA_KEY, $Tag.TAG_LIST)) return

        let saved = data.getList(SOULBOUND_DATA_KEY, $Tag.TAG_COMPOUND)
        data.remove(SOULBOUND_DATA_KEY)

        let inv = player.getInventory()
        let access = player.level.registryAccess()
        for (let i = 0; i < saved.size(); i++) {
            let entry = saved.getCompound(i)
            let slot = entry.getInt('Slot')
            let stack = $ItemStack.parseOptional(access, entry.getCompound('Item'))
            if (stack.isEmpty()) continue
            if (slot >= 0 && slot < inv.getContainerSize() && inv.getItem(slot).isEmpty()) {
                inv.setItem(slot, stack)
            } else if (!inv.add(stack)) {
                player.drop(stack, false)
            }
        }
    } catch (e) {
        console.error('[soulbound] restoreSoulboundItems error: ' + e)
    }
}

NativeEvents.onEvent($DropRulesEvent, event => {
    event.addOverride(stack => isSoulboundStack(stack), $CurioDropRule.ALWAYS_KEEP)
})

NativeEvents.onEvent($EventPriority.HIGH, $LivingDeathEvent, event => {
    try {
        let entity = event.getEntity()
        if (!(entity instanceof $ServerPlayer)) return
        if (entity.level.getGameRules().getBoolean($GameRules.RULE_KEEPINVENTORY)) return

        let inv = entity.getInventory()
        let data = entity.persistentData
        let saved = data.contains(SOULBOUND_DATA_KEY, $Tag.TAG_LIST)
            ? data.getList(SOULBOUND_DATA_KEY, $Tag.TAG_COMPOUND)
            : new $ListTag()

        let access = entity.level.registryAccess()
        let size = inv.getContainerSize()
        for (let slot = 0; slot < size; slot++) {
            let stack = inv.getItem(slot)
            if (!isSoulboundStack(stack)) continue
            let entry = new $CompoundTag()
            entry.putInt('Slot', slot)
            entry.put('Item', stack.save(access))
            saved.add(entry)
            inv.setItem(slot, $ItemStack.EMPTY)
        }

        if (!saved.isEmpty()) {
            data.put(SOULBOUND_DATA_KEY, saved)
        }
    } catch (e) {
        console.error('[soulbound] LivingDeathEvent error: ' + e)
    }
})

NativeEvents.onEvent($PlayerCloneEvent, event => {
    try {
        if (!event.isWasDeath()) return
        let oldData = event.getOriginal().persistentData
        if (!oldData.contains(SOULBOUND_DATA_KEY, $Tag.TAG_LIST)) return
        event.getEntity().persistentData.put(
            SOULBOUND_DATA_KEY,
            oldData.getList(SOULBOUND_DATA_KEY, $Tag.TAG_COMPOUND).copy()
        )
        oldData.remove(SOULBOUND_DATA_KEY)
    } catch (e) {
        console.error('[soulbound] PlayerCloneEvent error: ' + e)
    }
})

PlayerEvents.respawned(event => {
    restoreSoulboundItems(event.player)
})

PlayerEvents.loggedIn(event => {
    restoreSoulboundItems(event.player)
})
