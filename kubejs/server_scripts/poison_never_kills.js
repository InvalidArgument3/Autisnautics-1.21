/*
 * Keeps poison from ever reaching the death event.
 *
 * EnigmaticLegacy+ Poison cancels LivingDeathEvent and resets health to 1.0F
 * when poison damage is lethal, so the player survives at half a heart. The
 * event still fires, though, and listeners that do not check isCanceled()
 * (such as the retired steamchatbridge mod) broadcast a false
 * "was killed by magic" death message. Restore the intended half-heart result
 * in LivingDamageEvent.Post, before LivingEntity.hurt checks isDeadOrDying(),
 * so die()/LivingDeathEvent never runs for poison damage.
 */

const $LivingDamagePostEvent = Java.loadClass('net.neoforged.neoforge.event.entity.living.LivingDamageEvent$Post')
const $DamageTypeTags = Java.loadClass('net.neoforged.neoforge.common.Tags$DamageTypes')

NativeEvents.onEvent($LivingDamagePostEvent, event => {
    try {
        let entity = event.getEntity()
        if (entity.getHealth() > 0) return
        if (!event.getSource().is($DamageTypeTags.IS_POISON)) return
        entity.setHealth(1.0)
    } catch (e) {
        console.error('[poison_never_kills] error: ' + e)
    }
})
