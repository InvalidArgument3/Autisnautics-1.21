// #338: NeoVitae's throwing daggers only mark and harvest hostile Enemy mobs for Soul Snare.
// Players and non-Enemy bosses (for example Alex's Caves' Hullbreaker) fail the mod's
// `instanceof Enemy` checks in AbstractEntityThrowingDagger.onHitEntity and
// SpiritusEventHandler.handleSnareDrop. Mark any living target hit by a dagger and
// drop the same Raw Spiritus essence for non-Enemy deaths the mod skips.
;(function () {
    if (!Platform.isLoaded('neovitae')) return

    const $SoulSnareIncomingDamage = Java.loadClass('net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent')
    const $SoulSnareDeath = Java.loadClass('net.neoforged.neoforge.event.entity.living.LivingDeathEvent')
    const $SoulSnareLiving = Java.loadClass('net.minecraft.world.entity.LivingEntity')
    const $SoulSnareEnemy = Java.loadClass('net.minecraft.world.entity.monster.Enemy')
    const $SoulSnareSlime = Java.loadClass('net.minecraft.world.entity.monster.Slime')
    const $SoulSnarePlayer = Java.loadClass('net.minecraft.world.entity.player.Player')
    const $SoulSnareEffectInstance = Java.loadClass('net.minecraft.world.effect.MobEffectInstance')
    const $SoulSnareItemEntity = Java.loadClass('net.minecraft.world.entity.item.ItemEntity')
    const $SoulSnareDagger = Java.loadClass('com.breakinblocks.neovitae.common.entity.projectile.AbstractEntityThrowingDagger')
    const $SoulSnareEffects = Java.loadClass('com.breakinblocks.neovitae.common.effect.NVMobEffects')
    const $SoulSnareAttributes = Java.loadClass('com.breakinblocks.neovitae.common.attribute.NVAttributes')
    const $SoulSnareItems = Java.loadClass('com.breakinblocks.neovitae.common.item.NVItems')

    function isDaggerDamageSource(source) {
        if (source == null) return false
        let direct = source.getDirectEntity()
        if (direct != null && direct instanceof $SoulSnareDagger) return true
        let owner = source.getEntity()
        return owner != null && owner instanceof $SoulSnareDagger
    }

    NativeEvents.onEvent($SoulSnareIncomingDamage, event => {
        try {
            if (!isDaggerDamageSource(event.getSource())) return
            let target = event.getEntity()
            if (!(target instanceof $SoulSnareLiving)) return
            let owner = event.getSource().getEntity()
            if (owner != null && target == owner) return
            if (target.hasEffect($SoulSnareEffects.SPIRITUS_SNARE)) return
            target.addEffect(new $SoulSnareEffectInstance($SoulSnareEffects.SPIRITUS_SNARE, 1200, 0, false, true))
        } catch (err) {
            console.error('[neovitae soul snare] hit err: ' + err)
        }
    })

    NativeEvents.onEvent($SoulSnareDeath, event => {
        try {
            let dead = event.getEntity()
            if (!(dead instanceof $SoulSnareLiving)) return
            if (!dead.hasEffect($SoulSnareEffects.SPIRITUS_SNARE)) return
            if (dead.level.isClientSide()) return
            if (dead instanceof $SoulSnareEnemy) return
            if (String(dead.level.getDifficulty()) === 'PEACEFUL') return
            let killer = event.getSource().getEntity()
            if (!(killer instanceof $SoulSnarePlayer)) {
                killer = dead.getKillCredit()
                if (!(killer instanceof $SoulSnarePlayer)) return
            }
            let scale = (dead instanceof $SoulSnareSlime) ? 0.67 : 1.0
            let drop = scale * (1.0 + Math.random() * 4.0) * dead.getMaxHealth() / 20.0
            let bonus = killer.getAttributeValue($SoulSnareAttributes.BONUS_SPIRITUS)
            if (bonus > 0) drop = drop * (1.0 + bonus / 100.0)
            let stack = $SoulSnareItems.MONSTER_SOUL_RAW.get().createSpiritus(drop)
            if (stack == null || stack.isEmpty()) return
            let item = new $SoulSnareItemEntity(dead.level, dead.getX(), dead.getY() + 0.5, dead.getZ(), stack)
            item.setDefaultPickUpDelay()
            dead.level.addFreshEntity(item)
        } catch (err) {
            console.error('[neovitae soul snare] drop err: ' + err)
        }
    })
})()
