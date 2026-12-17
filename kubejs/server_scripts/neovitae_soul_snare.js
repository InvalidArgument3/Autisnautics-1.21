// #338: NeoVitae's throwing daggers only mark and harvest hostile Enemy mobs for Soul Snare.
// Players and non-Enemy bosses (for example Alex's Caves' Hullbreaker) fail the mod's
// `instanceof Enemy` checks in AbstractEntityThrowingDagger.onHitEntity and
// SpiritusEventHandler.handleSnareDrop. Mark any living target hit by a dagger and
// drop the same Raw Spiritus essence for non-Enemy deaths the mod skips.
if (Platform.isLoaded('neovitae')) {
    const $LivingIncomingDamageEvent = Java.loadClass('net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent')
    const $LivingDeathEvent = Java.loadClass('net.neoforged.neoforge.event.entity.living.LivingDeathEvent')
    const $LivingEntity = Java.loadClass('net.minecraft.world.entity.LivingEntity')
    const $Enemy = Java.loadClass('net.minecraft.world.entity.monster.Enemy')
    const $Slime = Java.loadClass('net.minecraft.world.entity.monster.Slime')
    const $Player = Java.loadClass('net.minecraft.world.entity.player.Player')
    const $MobEffectInstance = Java.loadClass('net.minecraft.world.effect.MobEffectInstance')
    const $ItemEntity = Java.loadClass('net.minecraft.world.entity.item.ItemEntity')
    const $AbstractEntityThrowingDagger = Java.loadClass('com.breakinblocks.neovitae.common.entity.projectile.AbstractEntityThrowingDagger')
    const $NVMobEffects = Java.loadClass('com.breakinblocks.neovitae.common.effect.NVMobEffects')
    const $NVAttributes = Java.loadClass('com.breakinblocks.neovitae.common.attribute.NVAttributes')
    const $NVItems = Java.loadClass('com.breakinblocks.neovitae.common.item.NVItems')

    function isDaggerDamageSource(source) {
        if (source == null) return false
        let direct = source.getDirectEntity()
        if (direct != null && direct instanceof $AbstractEntityThrowingDagger) return true
        let owner = source.getEntity()
        return owner != null && owner instanceof $AbstractEntityThrowingDagger
    }

    NativeEvents.onEvent($LivingIncomingDamageEvent, event => {
        try {
            if (!isDaggerDamageSource(event.getSource())) return
            let target = event.getEntity()
            if (!(target instanceof $LivingEntity)) return
            let owner = event.getSource().getEntity()
            if (owner != null && target == owner) return
            if (target.hasEffect($NVMobEffects.SPIRITUS_SNARE)) return
            target.addEffect(new $MobEffectInstance($NVMobEffects.SPIRITUS_SNARE, 1200, 0, false, true))
        } catch (err) {
            console.error('[neovitae soul snare] hit err: ' + err)
        }
    })

    NativeEvents.onEvent($LivingDeathEvent, event => {
        try {
            let dead = event.getEntity()
            if (!(dead instanceof $LivingEntity)) return
            if (!dead.hasEffect($NVMobEffects.SPIRITUS_SNARE)) return
            if (dead.level.isClientSide()) return
            if (dead instanceof $Enemy) return
            if (String(dead.level.getDifficulty()) === 'PEACEFUL') return
            let killer = event.getSource().getEntity()
            if (!(killer instanceof $Player)) {
                killer = dead.getKillCredit()
                if (!(killer instanceof $Player)) return
            }
            let scale = (dead instanceof $Slime) ? 0.67 : 1.0
            let drop = scale * (1.0 + Math.random() * 4.0) * dead.getMaxHealth() / 20.0
            let bonus = killer.getAttributeValue($NVAttributes.BONUS_SPIRITUS)
            if (bonus > 0) drop = drop * (1.0 + bonus / 100.0)
            let stack = $NVItems.MONSTER_SOUL_RAW.get().createSpiritus(drop)
            if (stack == null || stack.isEmpty()) return
            let item = new $ItemEntity(dead.level, dead.getX(), dead.getY() + 0.5, dead.getZ(), stack)
            item.setDefaultPickUpDelay()
            dead.level.addFreshEntity(item)
        } catch (err) {
            console.error('[neovitae soul snare] drop err: ' + err)
        }
    })
}
