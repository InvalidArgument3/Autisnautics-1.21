// #43: PassableFoliage deals leaf-impact fall damage via LivingEntity.causeFallDamage
// before Adventurer's Harness Climbing Mode can catch solid ground below.
// Cancel leaf-impact fall damage while Harness Climbing Mode is active.
;(function () {
    const $LivingFallEvent = Java.loadClass('net.neoforged.neoforge.event.entity.living.LivingFallEvent')
    const $ServerPlayer = Java.loadClass('net.minecraft.server.level.ServerPlayer')
    const $HarnessServer = Java.loadClass('com.kompot.adventurersharness.ability.HarnessServer')
    const $ClimbingMode = Java.loadClass('com.kompot.adventurersharness.ability.ClimbingMode')
    const $PassableFoliage = Java.loadClass('snownee.passablefoliage.PassableFoliage')

    NativeEvents.onEvent($LivingFallEvent, event => {
        let entity = event.getEntity()
        if (!(entity instanceof $ServerPlayer)) return
        let session = $HarnessServer.peek(entity)
        if (session == null || !$ClimbingMode.on(session)) return
        let box = entity.getBoundingBox().inflate(0.1)
        let inPassableLeaves = entity.level.getBlockStatesIfLoaded(box).anyMatch(state => $PassableFoliage.isPassable(state))
        if (inPassableLeaves) {
            event.setCanceled(true)
        }
    })
})()
