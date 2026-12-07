
const originId = function (event) {
    let origins = event.player.getNbt().getCompound("neoforge:attachments").getCompound("neoorigins:origin_data").getCompound("origins")
    return origins.getString("neoorigins:origin") || origins.getString("origins:origin")
}

// Alchemist potion duping
ItemEvents.rightClicked((event) => {
    if (originId(event) == "autisorigins:alchemist" && event.item.id == "minecraft:potion" && event.item.getCustomData().getBoolean("alchemicalAllocated") != true) {
        // allocate_get
        let potionCopy = event.item.copy()
        let data = potionCopy.getCustomData()
        data.putBoolean("alchemicalAllocated", true)
        potionCopy.setCustomData(data)
        // cursed allocate_give
        event.server.scheduleInTicks(32, callback => {// surely this won't break if there's lag
            let oldVial = event.player.inventory.getSelected()
            if (oldVial.id == "minecraft:glass_bottle") {
                oldVial.shrink(1)
                event.server.runCommandSilent(`/execute at ${event.player.getName().getString()} run playsound minecraft:entity.llama.spit player @a`)
                event.player.give(potionCopy)
            }
        })
    }
})


// run by autisorigins:bomb/blastem
// not working yet (resources are broken)
ServerEvents.basicCommand('bomb', event => {
    let look = event.player.getLookAngle()
    event.server.runCommandSilent(`/execute at ${event.player.getName().getString()} run summon supplementaries:bomb ~ ~1.5 ~ {"Timer":200,"Active":1b,"Motion":[${look.x},${look.y},${look.z}]}`)
})

// //Ether Disease
const etherMutationArray = ["autisorigins:ether__carapace","autisorigins:ether__hooves","autisorigins:ether__neck","autisorigins:ether__wing","autisorigins:ether__slaughter","autisorigins:ether__hand","autisorigins:ether__gravity","autisorigins:ether__rain","autisorigins:ether__head","autisorigins:ether__eye","autisorigins:ether__enemy","autisorigins:ether__dementia","autisorigins:ether__weakening","autisorigins:ether__mouth","autisorigins:ether__explodingknees","autisorigins:ether__gigantism","autisorigins:ether__dwarfism","autisorigins:ether__fluorescent","autisorigins:ether__pregnant","autisorigins:ether__ragnarok","autisorigins:ether__stomach","autisorigins:ether__ehekatl","autisorigins:ether__lulwy","autisorigins:ether__kumiromi","autisorigins:ether__regeneration","autisorigins:ether__icyveins","autisorigins:ether__burningblood","autisorigins:ether__weakarm","autisorigins:ether__stupid","autisorigins:ether__litheleg","autisorigins:ether__vampirism","autisorigins:ether__secondheart","autisorigins:ether__hives","autisorigins:ether__placebo"]
const etherMutationMessageArray = ["You are covered by a heavy carapace.","Your feet transformed into hooves.","Your neck is extremely thick.","Your back has grown a single feather.","Desire for violence arises within you.","Poison drips from your hands.","You generate gravity.","Clouds of rain follow you.","Your head has grown huge.","You have 3 eyes.","Your existence provokes living things.","You have dementia.","You suffer debilitation.","You have multiple mouths. Each bite of food feeds a quarter more.","Your knees are explosive.","You feel like everything is getting smaller.","You feel like everything is getting bigger.","You glow in the dark.","You swallow something bad.","Let's Ragnarok!!!","Your stomach can digest rotten things.","You are licked by a passing black cat. 'Umimyaa!'","You feel a lash on your back. 'You're such a slowpoke. Work instead of praying.'","You gain knowledge of a secret experience. 'I shall reward you...'","Your heart regenerates your body.","Your blood runs cold.","Your blood starts to boil.","Your arms become thin and long.","Your brain degenerates.","Your legs become lithe.","Your skin becomes pale.","You grow a second heart.","You have sores on your face.","You feel as though a stroke of good fortune passes by."]

let etherMutation = "autisorigins:ether__fallback"// fallback power
let mutationMessage = "You mutate imperceptibly."// fallback message

const getEtherMutation = function (event) {
    // NeoOrigins stores grants on the neoforge attachment, not the old ForgeCaps/apoli blob.
    let playerPowers = event.player.getNbt().getCompound("neoforge:attachments").getCompound("neoorigins:origin_data").toString()

    for (let i = 0; i < 3; i++) {// you get two rerolls in case you already had the mutation
        let randomIndex = Math.floor(Math.random() * etherMutationArray.length)
        let randomMutation = etherMutationArray[randomIndex]
        if (!playerPowers.includes(randomMutation)) {
            etherMutation = randomMutation
            mutationMessage = etherMutationMessageArray[randomIndex]
            break
        }
        else {
            etherMutation = "autisorigins:ether__fallback"
            mutationMessage = "You mutate imperceptibly."
        }
    }
}

// run by autisorigins:ether_disease
ServerEvents.basicCommand('ether_mutate', event => {
    getEtherMutation(event)
    function callback (e) {
        event.server.scheduleInTicks(1, callback => {// just in case
            if (etherMutation != "autisorigins:ether__fallback") {
                e.server.runCommandSilent(`/power grant ${e.player.getName().getString()} ${etherMutation}`)
            }
            if (mutationMessage != "You mutate imperceptibly.") {
                let playerX = e.player.getX()
                let playerY = e.player.getY()
                let playerZ = e.player.getZ()
                e.server.runCommandSilent(`/particle minecraft:poof ${e.player.getX()} ${e.player.getY()} ${e.player.getZ()} 0 1 0 0.2 100`)
                e.server.runCommandSilent(`/execute at ${e.player.getName().getString()} run playsound minecraft:entity.shulker.shoot neutral @a ~ ~ ~ 1 0.6`)
                e.server.runCommand(`/tellraw ${e.player.getName().getString()} ["",{"text":"Your ether disease has progressed.","italic":true,"color":"gray"},{"text":"\\n"},{"text":"${mutationMessage}","italic":true,"color":"aqua"}]`)
            }
        })
    }
    callback(event)
})

// debug command for now
ServerEvents.basicCommand('ether_cure', event => {
    let etherBlob = event.player.getNbt().getCompound("neoforge:attachments").getCompound("neoorigins:origin_data").toString()
    let etherArray = etherBlob.match(/autisorigins:ether__[a-z_]+/gi) || []

    for (let i = 0; i < etherArray.length; i++) {
        event.server.runCommandSilent(`/power revoke ${event.player.getName().getString()} ${etherArray[i]}`)
        event.server.runCommand(`/tellraw ${event.player.getName().getString()} ["",{"text":"Curing ${etherArray[i]}.","italic":true,"color":"gray"}]`)
    }
    if (etherArray.length > 0) {
        event.server.runCommandSilent(`/execute at ${event.player.getName().getString()} run playsound minecraft:entity.zombie_villager.cure neutral @a ~ ~ ~`)
        event.server.runCommand(`/tellraw ${event.player.getName().getString()} ["",{"text":"Your ether disease has been cured... for now.","italic":true,"color":"aqua"}]`)
    }
})


// //Angel Sugar Resource
/* 1.21: no DietAPI
const DietApi = Java.loadClass("com.illusivesoulworks.diet.api.DietApi")
*/
let nameGroupArray = []
let sugarsValue = 0

function nameGroups(value, key, map) {
    nameGroupArray.push(value.getName())
    if (value.getName() == "sugars") {
        sugarsValue = Math.floor(key * 1000)
    }
}

// Sugary food is handled by autisorigins:sugar_replenishment_food (item tags, scaled).
// This command remains for debugging a flat refill.
ServerEvents.basicCommand('add_sugar', event => {
    event.server.runCommandSilent(`/resource change ${event.player.getName().getString()} autisorigins:sugar_addict 80`)
})

// debug command
ServerEvents.basicCommand('lower_sugar', event => {
    event.server.runCommand(`/resource change ${event.player.getName().getString()} autisorigins:sugar_addict -100`)
})

// Weak Flesh halves every status-effect duration. The datapack power
// autisorigins:weak_flesh_key1 asks NeoOrigins for that, and NeoOrigins applies
// it through MobEffectInstance.update, which keeps the longer time. A tick
// later, the effect that just landed is replaced with one at half the duration.
let $WeakFleshAdded = Java.loadClass('net.neoforged.neoforge.event.entity.living.MobEffectEvent$Added')
let $WeakFleshAttachments = Java.loadClass('com.cyberday1.neoorigins.attachment.OriginAttachments')
let $WeakFleshLayer = Java.loadClass('net.minecraft.resources.ResourceLocation').parse('neoorigins:origin')
let $WeakFleshLegacyLayer = Java.loadClass('net.minecraft.resources.ResourceLocation').parse('origins:origin')
let $WeakFleshDaemon = Java.loadClass('net.minecraft.resources.ResourceLocation').parse('autisorigins:daemon')
let $WeakFleshPlayer = Java.loadClass('net.minecraft.server.level.ServerPlayer')
let $WeakFleshInstance = Java.loadClass('net.minecraft.world.effect.MobEffectInstance')

function getPlayerMainOrigin(player) {
    let data = player.getData($WeakFleshAttachments.originData())
    let origin = data.getOrigin($WeakFleshLayer)
    return origin != null ? origin : data.getOrigin($WeakFleshLegacyLayer)
}

NativeEvents.onEvent($WeakFleshAdded, event => {
    try {
        let entity = event.getEntity()
        if (!(entity instanceof $WeakFleshPlayer)) return
        if (entity.level.isClientSide()) return
        let origin = getPlayerMainOrigin(entity)
        if (origin == null || !origin.equals($WeakFleshDaemon)) return
        let inst = event.getEffectInstance()
        if (inst == null || inst.getDuration() < 0) return
        let effect = inst.getEffect()
        let half = Math.floor(inst.getDuration() / 2)
        let amp = inst.getAmplifier()
        let ambient = inst.isAmbient()
        let visible = inst.isVisible()
        let show = inst.showIcon()
        entity.server.scheduleInTicks(1, () => {
            try {
                if (entity.getEffect(effect) == null) return
                entity.getActiveEffectsMap().put(effect, new $WeakFleshInstance(effect, half, amp, ambient, visible, show))
            } catch (err) {
                console.log('[weak flesh] ' + err)
            }
        })
    } catch (err) {
        console.log('[weak flesh] ' + err)
    }
})

// Fix NeoOrigins leaving players stuck invulnerable when all classes are disabled
// (hadAllOrigins stays false because origins:class is never selected).
function ensureHadAllOrigins(player) {
    try {
        if (!(player instanceof $WeakFleshPlayer)) return
        let data = player.getData($WeakFleshAttachments.originData())
        if (!data.isHadAllOrigins() && getPlayerMainOrigin(player) != null) {
            data.setHadAllOrigins(true)
        }
    } catch (err) {
        console.log('[origin invuln fix] ' + err)
    }
}

// #36: Commit 5114d719 flattened miniature, bite-sized, ether__dwarfism, and ether__gigantism
// from origins:multiple (sub-power *_key0) to top-level origins:attribute. Existing players
// kept orphaned *_key0 permanent attribute modifiers stacked alongside the new ones (e.g.
// Angel losing 6 hearts instead of 3 hearts / 30%). Strip those orphaned modifiers on login.
let $OriginAttributes = Java.loadClass('net.minecraft.world.entity.ai.attributes.Attributes')
let $OrphanOriginModRe = /^neoorigins:power_autisorigins_(miniature|bite-sized|ether__dwarfism|ether__gigantism)_key0_/

function cleanupOrphanedOriginModifiers(player) {
    try {
        if (!(player instanceof $WeakFleshPlayer)) return
        let attrs = [
            $OriginAttributes.MAX_HEALTH,
            $OriginAttributes.ENTITY_INTERACTION_RANGE,
            $OriginAttributes.BLOCK_INTERACTION_RANGE,
            $OriginAttributes.SCALE
        ]
        for (let i = 0; i < attrs.length; i++) {
            let inst = player.getAttribute(attrs[i])
            if (inst == null) continue
            let toRemove = []
            let it = inst.getModifiers().iterator()
            while (it.hasNext()) {
                let mod = it.next()
                if ($OrphanOriginModRe.test(String(mod.id()))) {
                    toRemove.push(mod.id())
                }
            }
            for (let j = 0; j < toRemove.length; j++) {
                inst['removeModifier(net.minecraft.resources.ResourceLocation)'](toRemove[j])
                console.log('[origin orphan fix] removed ' + toRemove[j] + ' from ' + player.getName().getString())
            }
        }
    } catch (err) {
        console.log('[origin orphan fix] ' + err)
    }
}

// #47: One-time Pehkui scale reset for pre-5114d719 players who still have
// persistent pehkui:height/width (scale persist set true) stacked with generic.scale.
function resetLegacyPehkuiScale(player) {
    try {
        if (!(player instanceof $WeakFleshPlayer)) return
        if (player.getTags().contains('autis_pehkui_reset_v1')) return
        player.addTag('autis_pehkui_reset_v1')
        player.server.runCommandSilent('scale reset ' + player.getName().getString())
        console.log('[origin pehkui fix] reset legacy Pehkui scale on ' + player.getName().getString())
    } catch (err) {
        console.log('[origin pehkui fix] ' + err)
    }
}

PlayerEvents.loggedIn(event => {
    ensureHadAllOrigins(event.player)
    cleanupOrphanedOriginModifiers(event.player)
    resetLegacyPehkuiScale(event.player)
})

PlayerEvents.respawned(event => {
    ensureHadAllOrigins(event.player)
    cleanupOrphanedOriginModifiers(event.player)
    resetLegacyPehkuiScale(event.player)
})

PlayerEvents.tick(event => {
    if (event.player.tickCount % 20 === 0) {
        ensureHadAllOrigins(event.player)
        cleanupOrphanedOriginModifiers(event.player)
        resetLegacyPehkuiScale(event.player)
    }
})

// #49: Blobbian ("Brainless") should only gain XP from crunchy snacks or tasty XP drinks
// (nuggets, cakes, gems, bottles o' enchanting). apothic_attributes:experience_gained -100%
// only zeroes block-break and mob-kill drops, leaving furnaces, quests, loose orbs, etc. open.
let $BlobbianOrigin = Java.loadClass('net.minecraft.resources.ResourceLocation').parse('autisorigins:blobbian')
let $PickupXpEvent = Java.loadClass('net.neoforged.neoforge.event.entity.player.PlayerXpEvent$PickupXp')
let $XpChangeEvent = Java.loadClass('net.neoforged.neoforge.event.entity.player.PlayerXpEvent$XpChange')
let $LevelChangeEvent = Java.loadClass('net.neoforged.neoforge.event.entity.player.PlayerXpEvent$LevelChange')
let $BlobbianXpItems = {
    'create:experience_nugget': true,
    'create_enchantment_industry:super_experience_nugget': true,
    'create_enchantment_industry:experience_cake': true,
    'create_enchantment_industry:experience_cake_slice': true,
    'minecraft:experience_bottle': true,
    'ars_nouveau:experience_gem': true,
    'ars_nouveau:greater_experience_gem': true
}
let $BlobbianXpAllowUntil = {}

function isBlobbianPlayer(player) {
    if (!(player instanceof $WeakFleshPlayer)) return false
    let origin = getPlayerMainOrigin(player)
    return origin != null && origin.equals($BlobbianOrigin)
}

function grantBlobbianXpWindow(player, ticks) {
    $BlobbianXpAllowUntil[String(player.stringUUID)] = player.tickCount + ticks
}

function hasBlobbianXpWindow(player) {
    let until = $BlobbianXpAllowUntil[String(player.stringUUID)]
    let now = player.tickCount
    return until != null && now <= until && (until - now) <= 120
}

ItemEvents.rightClicked(event => {
    try {
        if (!isBlobbianPlayer(event.player)) return
        if ($BlobbianXpItems[String(event.item.id)]) {
            grantBlobbianXpWindow(event.player, 80)
        }
    } catch (err) {
        console.log('[blobbian xp] rightClick err: ' + err)
    }
})

BlockEvents.rightClicked(event => {
    try {
        if (!isBlobbianPlayer(event.player)) return
        if (String(event.block.id) === 'create_enchantment_industry:experience_cake') {
            grantBlobbianXpWindow(event.player, 40)
        }
    } catch (err) {
        console.log('[blobbian xp] blockClick err: ' + err)
    }
})

NativeEvents.onEvent($PickupXpEvent, event => {
    try {
        let p = event.getEntity()
        if (isBlobbianPlayer(p) && !hasBlobbianXpWindow(p)) {
            event.setCanceled(true)
        }
    } catch (err) {
        console.log('[blobbian xp] pickup err: ' + err)
    }
})

NativeEvents.onEvent($XpChangeEvent, event => {
    try {
        let p = event.getEntity()
        if (event.getAmount() > 0 && isBlobbianPlayer(p) && !hasBlobbianXpWindow(p)) {
            event.setCanceled(true)
        }
    } catch (err) {
        console.log('[blobbian xp] xpChange err: ' + err)
    }
})

NativeEvents.onEvent($LevelChangeEvent, event => {
    try {
        let p = event.getEntity()
        if (event.getLevels() > 0 && isBlobbianPlayer(p) && !hasBlobbianXpWindow(p)) {
            event.setCanceled(true)
        }
    } catch (err) {
        console.log('[blobbian xp] levelChange err: ' + err)
    }
})

// #53: Once-ever origin starting items for ALL origins with starting_* powers.
//
// NeoOrigins' CompatPower.onLogin() falls back to onGranted() whenever onLogin is
// unset (which origins:action_on_callback never sets), re-firing entity_action_gained
// on every login/restart. The 0.1.129 scoreboard-tag guard also removed its tag in
// entity_action_lost, so PowerReloadReconciler (/reload or pack updates) and origin
// re-applies stripped the tag and re-granted items, and pre-0.1.129 players had no tag.
//
// All 12 item-granting starting_*.json powers now only handle UI display + FTB Quests,
// while item grants happen exclusively on PowerGrantedEvent (which NEVER fires on login,
// respawn, restart, or datapack reload) and persist across 3 redundant stores:
//   1. PlayerOriginData.grantedEquipmentPowers (neoorigins:origin_data attachment, copyOnDeath)
//   2. player.persistentData.autis_starting_granted (copied on PlayerEvent$Clone)
//   3. Permanent entity scoreboard tag autis_starting_<key> (never removed)
;(function () {
    const PowerGrantedEvent = Java.loadClass('com.cyberday1.neoorigins.api.event.PowerGrantedEvent')
    const PlayerCloneEvent = Java.loadClass('net.neoforged.neoforge.event.entity.player.PlayerEvent$Clone')
    const CompoundTag = Java.loadClass('net.minecraft.nbt.CompoundTag')
    const Tag = Java.loadClass('net.minecraft.nbt.Tag')

    const PDATA_KEY = 'autis_starting_granted'

    const ORIGIN_STARTING_ITEMS = {
        'autisorigins:duckborn': {
            key: 'starting_breadcrumbs',
            tag: 'autis_starting_breadcrumbs',
            items: ['alexscaves:gingerbread_crumbs']
        },
        'autisorigins:cactoid': {
            key: 'starting_burger',
            tag: 'autis_starting_burger',
            items: ['farmersdelight:hamburger']
        },
        'autisorigins:angel': {
            key: 'starting_candy',
            tag: 'autis_starting_candy',
            items: ['supplementaries:candy']
        },
        'autisorigins:autist': {
            key: 'starting_canned_food',
            tag: 'autis_starting_canned_food',
            items: ['stellaris:small_red_can[food={nutrition:4,saturation:0.8f}]']
        },
        'autisorigins:rat': {
            key: 'starting_cheese',
            tag: 'autis_starting_cheese',
            items: ['brewinandchewin:flaxen_cheese_wedge']
        },
        'autisorigins:daemon': {
            key: 'starting_coffee',
            tag: 'autis_starting_coffee',
            items: ['youkaishomecoming:americano']
        },
        'autisorigins:snail': {
            key: 'starting_fishing_rod',
            tag: 'autis_starting_fishing_rod',
            items: ['minecraft:fishing_rod']
        },
        'autisorigins:blobbian': {
            key: 'starting_gelatin',
            tag: 'autis_starting_gelatin',
            items: ['alexscaves:gelatin_green']
        },
        'autisorigins:haniwa': {
            key: 'starting_onigili',
            tag: 'autis_starting_onigili',
            items: ['youkaishomecoming:onigili']
        },
        'autisorigins:hedgehog': {
            key: 'starting_pizza',
            tag: 'autis_starting_pizza',
            items: ['brewinandchewin:pizza_slice']
        },
        'autisorigins:alchemist': {
            key: 'starting_soda',
            tag: 'autis_starting_soda',
            items: ['alexscaves:purple_soda_bottle', 'createbigcannons:gas_mask']
        },
        'autisorigins:khajiit': {
            key: 'starting_sugar',
            tag: 'autis_starting_sugar',
            items: ['minecraft:sugar']
        }
    }

    const STARTING_ENTRIES = []
    const STARTING_BY_POWER = {}
    for (let originKey in ORIGIN_STARTING_ITEMS) {
        let entry = ORIGIN_STARTING_ITEMS[originKey]
        STARTING_ENTRIES.push(entry)
        STARTING_BY_POWER['autisorigins:' + entry.key] = entry
        STARTING_BY_POWER['autisorigins:' + entry.key + '_quests'] = entry
        STARTING_BY_POWER['autisorigins:' + entry.key + '_equipment'] = entry
    }

    function grantIdFor(entry) {
        return 'autisorigins:' + entry.key
    }

    function hasGrantedStarting(player, entry) {
        let odata = player.getData($WeakFleshAttachments.originData())
        if (odata.hasGrantedEquipment(grantIdFor(entry))) return true
        if (player.getTags().contains(entry.tag)) return true
        let pdata = player.persistentData
        if (pdata.contains(PDATA_KEY, Tag.TAG_COMPOUND) && pdata.getCompound(PDATA_KEY).getBoolean(entry.key)) {
            return true
        }
        return false
    }

    function markStartingGranted(player, entry) {
        let odata = player.getData($WeakFleshAttachments.originData())
        let gid = grantIdFor(entry)
        if (!odata.hasGrantedEquipment(gid)) {
            odata.markEquipmentGranted(gid)
        }
        if (!player.getTags().contains(entry.tag)) {
            player.addTag(entry.tag)
        }
        let pdata = player.persistentData
        let map = pdata.contains(PDATA_KEY, Tag.TAG_COMPOUND) ? pdata.getCompound(PDATA_KEY) : new CompoundTag()
        if (!map.getBoolean(entry.key)) {
            map.putBoolean(entry.key, true)
            pdata.put(PDATA_KEY, map)
        }
    }

    function grantStartingItemsOnce(player, entry) {
        if (!(player instanceof $WeakFleshPlayer)) return
        if (hasGrantedStarting(player, entry)) {
            // Keep all three persistent stores synchronized without re-granting.
            markStartingGranted(player, entry)
            return
        }
        // Mark BEFORE giving so any error or re-entry can never double-grant.
        markStartingGranted(player, entry)
        let pname = player.getName().getString()
        for (let i = 0; i < entry.items.length; i++) {
            player.server.runCommandSilent('give ' + pname + ' ' + entry.items[i])
        }
    }

    function backfillExistingOriginStarting(player) {
        try {
            if (!(player instanceof $WeakFleshPlayer)) return
            // Existing players logging in with an already-assigned origin (pre-0.1.129
            // or 0.1.129-0.1.134) have their current origin's starting item marked
            // granted silently so pack updates never grant another copy.
            let origin = getPlayerMainOrigin(player)
            if (origin != null) {
                let currentEntry = ORIGIN_STARTING_ITEMS[String(origin)]
                if (currentEntry) {
                    markStartingGranted(player, currentEntry)
                }
            }
            // Mirror any existing grant record (e.g. legacy scoreboard tags) across all 3 stores.
            for (let i = 0; i < STARTING_ENTRIES.length; i++) {
                let entry = STARTING_ENTRIES[i]
                if (hasGrantedStarting(player, entry)) {
                    markStartingGranted(player, entry)
                }
            }
        } catch (err) {
            console.log('[origin starting backfill] ' + err)
        }
    }

    NativeEvents.onEvent(PowerGrantedEvent, event => {
        try {
            let player = event.getEntity()
            if (!(player instanceof $WeakFleshPlayer)) return
            let entry = STARTING_BY_POWER[String(event.getPowerId())]
            if (!entry) return
            grantStartingItemsOnce(player, entry)
        } catch (err) {
            console.log('[origin starting grant] ' + err)
        }
    })

    NativeEvents.onEvent(PlayerCloneEvent, event => {
        try {
            let oldData = event.getOriginal().persistentData
            if (!oldData.contains(PDATA_KEY, Tag.TAG_COMPOUND)) return
            event.getEntity().persistentData.put(PDATA_KEY, oldData.getCompound(PDATA_KEY).copy())
        } catch (err) {
            console.log('[origin starting clone] ' + err)
        }
    })

    PlayerEvents.loggedIn(event => {
        backfillExistingOriginStarting(event.player)
    })
})()
