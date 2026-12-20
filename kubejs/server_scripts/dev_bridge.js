// Reusable KubeJS server-side dev bridge using built-in JsonIO.
// Polls testing/bridge/server_req.json every 5 ticks; writes response to testing/bridge/server_res.json.
;(function () {
    const BlockPos = Java.loadClass('net.minecraft.core.BlockPos')

    const REQ_PATH = 'testing/bridge/server_req.json'
    const RES_PATH = 'testing/bridge/server_res.json'
    let tickCount = 0
    let lastId = ''

    function str(v, def) {
        return (v === null || v === undefined) ? (def || '') : String(v)
    }

    function num(v, def) {
        if (v === null || v === undefined) return def
        let n = Number(v)
        return isNaN(n) ? def : n
    }

    function getTargetPlayer(server, name) {
        let players = server.getPlayerList().getPlayers()
        if (players.isEmpty()) return null
        if (!name) return players.get(0)
        for (let i = 0; i < players.size(); i++) {
            let pl = players.get(i)
            if (String(pl.getGameProfile().getName()) === name) return pl
        }
        return players.get(0)
    }

    function isOpen(level, x, y, z, allowFluid) {
        let state = level.getBlockState(new BlockPos(x, y, z))
        if (state.isAir()) return true
        if (allowFluid && !state.getFluidState().isEmpty()) return true
        return false
    }

    function rayDistance(level, x, y, z, dx, dy, dz, maxDist, allowFluid) {
        for (let d = 1; d <= maxDist; d++) {
            if (!isOpen(level, Math.round(x + dx * d), Math.round(y + dy * d), Math.round(z + dz * d), allowFluid)) {
                return d - 1
            }
        }
        return maxDist
    }

    function findBestView(level, cx, cy, cz, yMin, yMax, radius, step, allowFluid) {
        let dirs = [
            { yaw: 0, dx: 0, dz: 1 },
            { yaw: 45, dx: -0.707, dz: 0.707 },
            { yaw: 90, dx: -1, dz: 0 },
            { yaw: 135, dx: -0.707, dz: -0.707 },
            { yaw: 180, dx: 0, dz: -1 },
            { yaw: -135, dx: 0.707, dz: -0.707 },
            { yaw: -90, dx: 1, dz: 0 },
            { yaw: -45, dx: 0.707, dz: 0.707 }
        ]
        let best = null
        let r = radius || 48
        let s = step || 8
        for (let x = cx - r; x <= cx + r; x += s) {
            for (let z = cz - r; z <= cz + r; z += s) {
                for (let y = yMin; y <= yMax; y += 6) {
                    if (!isOpen(level, x, y, z, allowFluid)) continue
                    if (!isOpen(level, x, y + 1, z, allowFluid)) continue
                    if (!isOpen(level, x, y + 2, z, allowFluid)) continue
                    for (let i = 0; i < dirs.length; i++) {
                        let d = dirs[i]
                        let fwd = rayDistance(level, x, y + 1, z, d.dx, -0.1, d.dz, 44, allowFluid)
                        if (fwd < 6) continue
                        let up = rayDistance(level, x, y + 1, z, 0, 1, 0, 14, allowFluid)
                        let down = rayDistance(level, x, y + 1, z, 0, -1, 0, 14, allowFluid)
                        let score = fwd * 3 + Math.min(up, 10) + Math.min(down, 10)
                        if (!best || score > best.score) {
                            best = { x: x + 0.5, y: y + 0.5, z: z + 0.5, yaw: d.yaw, pitch: 8, fwd: fwd, score: score }
                        }
                    }
                }
            }
        }
        return best
    }

    function dimOf(p) {
        let lvl = p.level
        if (typeof lvl.dimension === 'function') return String(lvl.dimension().location())
        return String(lvl.dimension)
    }

    function handle(server, req) {
        let cmd = str(req.cmd)
        let p, name, dim, level, res
        if (cmd === 'ping') {
            let players = []
            let list = server.getPlayerList().getPlayers()
            for (let i = 0; i < list.size(); i++) {
                p = list.get(i)
                players.push({
                    name: String(p.getGameProfile().getName()),
                    dim: dimOf(p),
                    x: Number(Number(p.x).toFixed(2)),
                    y: Number(Number(p.y).toFixed(2)),
                    z: Number(Number(p.z).toFixed(2)),
                    yaw: Number(Number(p.yaw).toFixed(1)),
                    pitch: Number(Number(p.pitch).toFixed(1))
                })
            }
            return { ok: true, tick: tickCount, players: players }
        }
        if (cmd === 'accessoryEquip') {
            p = getTargetPlayer(server, str(req.player))
            if (!p) return { ok: false, error: 'no player online' }
            var Capability = Java.loadClass('io.wispforest.accessories.api.AccessoriesCapability')
            var cap = Capability.get(p)
            if (!cap) return { ok: false, error: 'accessories capability unavailable' }
            var stack = Item.of(str(req.item))
            var slot = cap.attemptToEquipAccessory(stack)
            return { ok: slot != null, slot: String(slot), item: str(req.item) }
        }
        if (cmd === 'accessoryScreen') {
            p = getTargetPlayer(server, str(req.player))
            if (!p) return { ok: false, error: 'no player online' }
            var ScreenOpen = Java.loadClass('io.wispforest.accessories.networking.server.ScreenOpen')
            var Variant = Java.loadClass('io.wispforest.accessories.menu.AccessoriesMenuVariant')
            var variant = Variant.valueOf(str(req.variant, 'EXPERIMENTAL_V1'))
            ScreenOpen.handlePacket(ScreenOpen.of(false, variant), p)
            return { ok: true, variant: String(variant) }
        }
        if (cmd === 'command') {
            res = server.runCommandSilent(str(req.command))
            return { ok: true, result: res }
        }
        if (cmd === 'tp') {
            p = getTargetPlayer(server, str(req.player))
            if (!p) return { ok: false, error: 'no player online' }
            name = String(p.getGameProfile().getName())
            dim = str(req.dim, dimOf(p))
            let tx = num(req.x, Number(p.x))
            let ty = num(req.y, Number(p.y))
            let tz = num(req.z, Number(p.z))
            let tyaw = num(req.yaw, Number(p.yaw))
            let tpitch = num(req.pitch, Number(p.pitch))
            let c = 'execute in ' + dim + ' run tp ' + name + ' ' + tx + ' ' + ty + ' ' + tz + ' ' + tyaw + ' ' + tpitch
            res = server.runCommandSilent(c)
            return { ok: true, command: c, result: res }
        }
        if (cmd === 'findView') {
            p = getTargetPlayer(server, str(req.player))
            if (!p) return { ok: false, error: 'no player online' }
            level = p.level
            let cx = Math.floor(num(req.x, Number(p.x)))
            let cy = Math.floor(num(req.y, Number(p.y)))
            let cz = Math.floor(num(req.z, Number(p.z)))
            let yMin = num(req.yMin, Math.max(level.getMinBuildHeight() + 8, cy - 30))
            let yMax = num(req.yMax, Math.min(level.getMaxBuildHeight() - 8, cy + 30))
            let best = findBestView(level, cx, cy, cz, yMin, yMax, num(req.radius, 48), num(req.step, 8), !!req.allowFluid)
            if (!best) return { ok: false, error: 'no open view found', dim: dimOf(p) }
            if (req.apply !== false) {
                name = String(p.getGameProfile().getName())
                dim = dimOf(p)
                server.runCommandSilent('execute in ' + dim + ' run tp ' + name + ' ' + best.x + ' ' + best.y + ' ' + best.z + ' ' + best.yaw + ' ' + best.pitch)
            }
            return { ok: true, dim: dimOf(p), view: best }
        }
        if (cmd === 'worlds') {
            let worlds = []
            let levels = server.getAllLevels()
            let it = levels.iterator()
            while (it.hasNext()) {
                let lvl = it.next()
                let dimId = (typeof lvl.dimension === 'function') ? String(lvl.dimension().location()) : String(lvl.dimension)
                let loadedChunks = -1
                try { loadedChunks = Number(lvl.getChunkSource().getLoadedChunksCount()) } catch (e) { /* ignore */ }
                worlds.push({ dim: dimId, loadedChunks: loadedChunks })
            }
            return { ok: true, worlds: worlds }
        }
        if (cmd === 'inspectPlayer') {
            p = getTargetPlayer(server, str(req.player))
            if (!p) return { ok: false, error: 'no player online' }
            let Attributes = Java.loadClass('net.minecraft.world.entity.ai.attributes.Attributes')
            let OriginAttachments = Java.loadClass('com.cyberday1.neoorigins.attachment.OriginAttachments')
            let ResourceLocation = Java.loadClass('net.minecraft.resources.ResourceLocation')
            let odata = p.getData(OriginAttachments.originData())
            let origin = odata.getOrigin(ResourceLocation.parse('neoorigins:origin'))
            if (origin == null) origin = odata.getOrigin(ResourceLocation.parse('origins:origin'))
            let maxHpAttr = p.getAttribute(Attributes.MAX_HEALTH)
            let mods = []
            if (maxHpAttr != null) {
                let mit = maxHpAttr.getModifiers().iterator()
                while (mit.hasNext()) {
                    let m = mit.next()
                    mods.push({ id: String(m.id()), amount: Number(m.amount()), op: String(m.operation()) })
                }
            }
            let effects = []
            let eit = p.getActiveEffects().iterator()
            while (eit.hasNext()) {
                let ef = eit.next()
                effects.push({ id: String(ef.getEffect().getRegisteredName()), amp: Number(ef.getAmplifier()), dur: Number(ef.getDuration()) })
            }
            let tags = []
            let tit = p.getTags().iterator()
            while (tit.hasNext()) tags.push(String(tit.next()))
            let inv = {}
            for (let si = 0; si < p.inventory.getContainerSize(); si++) {
                let st = p.inventory.getItem(si)
                if (!st.isEmpty()) {
                    let sid = String(st.id)
                    inv[sid] = (inv[sid] || 0) + Number(st.count)
                }
            }
            let scaleAttr = p.getAttribute(Attributes.SCALE)
            let jumpAttr = p.getAttribute(Attributes.JUMP_STRENGTH)
            let dmgAttr = p.getAttribute(Attributes.ATTACK_DAMAGE)
            let spdAttr = p.getAttribute(Attributes.MOVEMENT_SPEED)
            let reachAttr = p.getAttribute(Attributes.ENTITY_INTERACTION_RANGE)
            let bReachAttr = p.getAttribute(Attributes.BLOCK_INTERACTION_RANGE)
            let HarnessServer = Java.loadClass('com.kompot.adventurersharness.ability.HarnessServer')
            let ClimbingMode = Java.loadClass('com.kompot.adventurersharness.ability.ClimbingMode')
            let ActiveOriginService = Java.loadClass('com.cyberday1.neoorigins.service.ActiveOriginService')
            let hSession = HarnessServer.peek(p)
            let activePowers = []
            try {
                let apList = ActiveOriginService.activePowers(p)
                for (let api = 0; api < apList.size(); api++) {
                    activePowers.push(String(apList.get(api).id()))
                }
            } catch (eAp) { /* ignore */ }
            let pehkuiHeight = null
            try {
                let ScaleTypes = Java.loadClass('virtuoel.pehkui.api.ScaleTypes')
                pehkuiHeight = Number(ScaleTypes.HEIGHT.getScaleData(p).getScale())
            } catch (ePk) { /* ignore */ }
            return {
                ok: true,
                name: String(p.getGameProfile().getName()),
                origin: origin != null ? String(origin) : null,
                hadAllOrigins: !!odata.isHadAllOrigins(),
                activePowers: activePowers,
                y: Number(p.y),
                onGround: !!p.onGround(),
                fallDistance: Number(p.fallDistance),
                health: Number(p.getHealth()),
                maxHealth: Number(p.getMaxHealth()),
                maxHealthBase: maxHpAttr != null ? Number(maxHpAttr.getBaseValue()) : null,
                maxHealthModifiers: mods,
                scale: scaleAttr != null ? Number(scaleAttr.getValue()) : null,
                pehkuiHeight: pehkuiHeight,
                totalExperience: Number(p.totalExperience),
                experienceLevel: Number(p.experienceLevel),
                jumpStrength: jumpAttr != null ? Number(jumpAttr.getValue()) : null,
                attackDamage: dmgAttr != null ? Number(dmgAttr.getValue()) : null,
                moveSpeed: spdAttr != null ? Number(spdAttr.getValue()) : null,
                entityReach: reachAttr != null ? Number(reachAttr.getValue()) : null,
                blockReach: bReachAttr != null ? Number(bReachAttr.getValue()) : null,
                food: Number(p.getFoodData().getFoodLevel()),
                climbOn: hSession != null && ClimbingMode.on(hSession),
                effects: effects,
                tags: tags,
                inventory: inv,
                vy: Number(p.getDeltaMovement().y())
            }
        }
        if (cmd === 'testDamage') {
            p = getTargetPlayer(server, str(req.player))
            if (!p) return { ok: false, error: 'no player online' }
            let dname = String(p.getGameProfile().getName())
            let before = Number(p.getHealth())
            let dt = str(req.damageType)
            let damt = num(req.amount, 2.0)
            let dRes = server.runCommandSilent('damage ' + dname + ' ' + damt + ' ' + dt)
            let after = Number(p.getHealth())
            return { ok: true, damageType: dt, hurt: after < before, cmdResult: dRes, healthBefore: before, healthAfter: after }
        }
        if (cmd === 'testEatRottenFlesh') {
            p = getTargetPlayer(server, str(req.player))
            if (!p) return { ok: false, error: 'no player online' }
            let Items = Java.loadClass('net.minecraft.world.item.Items')
            let ItemStack3 = Java.loadClass('net.minecraft.world.item.ItemStack')
            let MobEffects = Java.loadClass('net.minecraft.world.effect.MobEffects')
            let MobEffectInstance = Java.loadClass('net.minecraft.world.effect.MobEffectInstance')
            let NeoForge = Java.loadClass('net.neoforged.neoforge.common.NeoForge')
            let FinishEvent = Java.loadClass('net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent$Finish')
            // Guarantee Hunger is present right as rotten flesh finishes (vanilla chance is 80%)
            p.addEffect(new MobEffectInstance(MobEffects.HUNGER, 600, 0))
            let rf = new ItemStack3(Items.ROTTEN_FLESH, 1)
            let beforeRf = rf.copy()
            let resStack = rf.finishUsingItem(p.level, p)
            NeoForge.EVENT_BUS.post(new FinishEvent(p, beforeRf, 0, resStack))
            return { ok: true }
        }
        if (cmd === 'injectOrphanMod') {
            p = getTargetPlayer(server, str(req.player))
            if (!p) return { ok: false, error: 'no player online' }
            let Attributes2 = Java.loadClass('net.minecraft.world.entity.ai.attributes.Attributes')
            let AttributeModifier = Java.loadClass('net.minecraft.world.entity.ai.attributes.AttributeModifier')
            let ResourceLocation6 = Java.loadClass('net.minecraft.resources.ResourceLocation')
            let mhInst = p.getAttribute(Attributes2.MAX_HEALTH)
            let fakeId = ResourceLocation6.parse('neoorigins:power_autisorigins_miniature_key0_mod_0_generic.max_health_add_value_c0180000')
            mhInst.addOrReplacePermanentModifier(new AttributeModifier(fakeId, -6.0, AttributeModifier.Operation.ADD_VALUE))
            return { ok: true, maxHealthAfterInject: Number(p.getMaxHealth()) }
        }
        if (cmd === 'simulateOriginLogin') {
            p = getTargetPlayer(server, str(req.player))
            if (!p) return { ok: false, error: 'no player online' }
            let PowerDataManager = Java.loadClass('com.cyberday1.neoorigins.data.PowerDataManager')
            let OriginDataManager = Java.loadClass('com.cyberday1.neoorigins.data.OriginDataManager')
            let OriginAttachments2 = Java.loadClass('com.cyberday1.neoorigins.attachment.OriginAttachments')
            let ResourceLocation3 = Java.loadClass('net.minecraft.resources.ResourceLocation')
            let odata2 = p.getData(OriginAttachments2.originData())
            let origId = odata2.getOrigin(ResourceLocation3.parse('neoorigins:origin'))
            if (origId == null) origId = odata2.getOrigin(ResourceLocation3.parse('origins:origin'))
            if (origId == null) return { ok: false, error: 'no origin' }
            let origOpt = OriginDataManager.INSTANCE.getOrigin(origId)
            if (origOpt.isEmpty()) return { ok: false, error: 'origin not found: ' + origId }
            let plist = origOpt.get().powers()
            let fired = 0
            for (let pi = 0; pi < plist.size(); pi++) {
                let pid = plist.get(pi)
                let phOpt = PowerDataManager.INSTANCE.getPower(pid)
                if (!phOpt.isEmpty()) {
                    phOpt.get().onLogin(p)
                    fired++
                }
            }
            return { ok: true, origin: String(origId), powersFired: fired }
        }
        if (cmd === 'checkCharcoal') {
            let ResourceLocation4 = Java.loadClass('net.minecraft.resources.ResourceLocation')
            let BuiltInRegistries = Java.loadClass('net.minecraft.core.registries.BuiltInRegistries')
            let ItemStack = Java.loadClass('net.minecraft.world.item.ItemStack')
            let HarnessFuel = Java.loadClass('com.kompot.adventurersharness.harness.HarnessFuel')
            let TagKey = Java.loadClass('net.minecraft.tags.TagKey')
            let Registries2 = Java.loadClass('net.minecraft.core.registries.Registries')
            let rm = server.getRecipeManager()
            let chiselRec = !rm.byKey(ResourceLocation4.parse('chisel:charcoal/raw')).isEmpty()
            let quarkRec = !rm.byKey(ResourceLocation4.parse('quark:building/crafting/compressed/charcoal_block')).isEmpty()
            let qItem = BuiltInRegistries.ITEM.get(ResourceLocation4.parse('quark:charcoal_block'))
            let qStack = new ItemStack(qItem)
            let isFuel = !!HarnessFuel.isFuel(qStack)
            let carveTag = TagKey.create(Registries2.ITEM, ResourceLocation4.parse('chisel:carving/charcoal'))
            let inCarveTag = !!qStack['is(net.minecraft.tags.TagKey)'](carveTag)
            let brassUnheatedOpt = rm.byKey(ResourceLocation4.parse('kubejs:mixing/modernfoundry_molten_brass'))
            let brassHeatedPresent = !rm.byKey(ResourceLocation4.parse('modernfoundry:compat/create/alloys/brass')).isEmpty()
            let brassHeat = null
            if (!brassUnheatedOpt.isEmpty()) {
                brassHeat = String(brassUnheatedOpt.get().value().getRequiredHeat())
            }
            return {
                ok: true,
                chiselRawRecipePresent: chiselRec,
                quarkCharcoalRecipePresent: quarkRec,
                quarkCharcoalIsHarnessFuel: isFuel,
                quarkCharcoalInChiselTag: inCarveTag,
                brassUnheatedPresent: !brassUnheatedOpt.isEmpty(),
                brassHeatedPresent: brassHeatedPresent,
                brassRequiredHeat: brassHeat
            }
        }
        if (cmd === 'testHarnessLeafFall') {
            p = getTargetPlayer(server, str(req.player))
            if (!p) return { ok: false, error: 'no player online' }
            let HarnessServer2 = Java.loadClass('com.kompot.adventurersharness.ability.HarnessServer')
            let ClimbingMode2 = Java.loadClass('com.kompot.adventurersharness.ability.ClimbingMode')
            let WornHarness = Java.loadClass('com.kompot.adventurersharness.harness.WornHarness')
            let HarnessData = Java.loadClass('com.kompot.adventurersharness.harness.HarnessData')
            let BuiltInRegistries2 = Java.loadClass('net.minecraft.core.registries.BuiltInRegistries')
            let ResourceLocation5 = Java.loadClass('net.minecraft.resources.ResourceLocation')
            let ItemStack2 = Java.loadClass('net.minecraft.world.item.ItemStack')
            let worn = WornHarness.find(p)
            if (worn != null && !worn.isEmpty()) {
                let fArr = HarnessData.fuel(worn)
                let qcb = BuiltInRegistries2.ITEM.get(ResourceLocation5.parse('quark:charcoal_block'))
                fArr[0] = new ItemStack2(qcb, 16)
                HarnessData.setFuel(worn, fArr)
            }
            let sess = HarnessServer2.session(p)
            if (req.enableClimb && !ClimbingMode2.on(sess)) {
                ClimbingMode2.toggle(p)
            } else if (req.enableClimb === false && ClimbingMode2.on(sess)) {
                ClimbingMode2.toggle(p)
            }
            let hBefore = Number(p.getHealth())
            let dealt = !!p.causeFallDamage(20.0, 0.5, p.damageSources().fall())
            let hAfter = Number(p.getHealth())
            return { ok: true, climbOn: ClimbingMode2.on(sess), dealt: dealt, healthBefore: hBefore, healthAfter: hAfter }
        }
        if (cmd === 'testRetrogen') {
            let rt = typeof autisOreRetrogen !== 'undefined' ? autisOreRetrogen : null
            if (!rt) return { ok: false, error: 'autisOreRetrogen not loaded' }
            let BlockPos2 = Java.loadClass('net.minecraft.core.BlockPos')
            let BuiltInRegistries3 = Java.loadClass('net.minecraft.core.registries.BuiltInRegistries')
            let ov = server.overworld()
            let stBefore = rt.stats()
            let cx = Math.floor(num(req.cx, 2))
            let cz = Math.floor(num(req.cz, 2))
            let forceRes = req.force ? rt.forceChunk(ov, cx, cz) : null
            let leadCount = 0
            let goldCount = 0
            let tinCount = 0
            let silverCount = 0
            let minY = Math.floor(num(req.minY, 350))
            let maxY = Math.floor(num(req.maxY, 484))
            if (req.scan) {
                let bx0 = cx << 4
                let bz0 = cz << 4
                let mut = new BlockPos2.MutableBlockPos()
                for (let y = minY; y <= maxY; y++) {
                    for (let dx = 0; dx < 16; dx++) {
                        for (let dz = 0; dz < 16; dz++) {
                            mut.set(bx0 + dx, y, bz0 + dz)
                            let bid = String(BuiltInRegistries3.BLOCK.getKey(ov.getBlockState(mut).getBlock()))
                            if (bid === 'immersiveengineering:ore_lead' || bid === 'immersiveengineering:deepslate_ore_lead') leadCount++
                            else if (bid === 'minecraft:gold_ore' || bid === 'minecraft:deepslate_gold_ore') goldCount++
                            else if (bid === 'nuclearcraftneohaul:tin_ore' || bid === 'nuclearcraftneohaul:tin_deepslate_ore') tinCount++
                            else if (bid === 'immersiveengineering:ore_silver' || bid === 'immersiveengineering:deepslate_ore_silver') silverCount++
                        }
                    }
                }
            }
            return {
                ok: true,
                statsBefore: stBefore,
                statsAfter: rt.stats(),
                forceRes: forceRes,
                isDone: rt.isDone(cx, cz),
                leadCount: leadCount,
                goldCount: goldCount,
                tinCount: tinCount,
                silverCount: silverCount
            }
        }
        if (cmd === 'checkOreProgression') {
            let Registries2 = Java.loadClass('net.minecraft.core.registries.Registries')
            let BuiltInRegistries5 = Java.loadClass('net.minecraft.core.registries.BuiltInRegistries')
            let ResourceLocation8 = Java.loadClass('net.minecraft.resources.ResourceLocation')
            let ra = server.registryAccess()
            let cfReg = ra.registryOrThrow(Registries2.CONFIGURED_FEATURE)
            let bReg = ra.registryOrThrow(Registries2.BIOME)
            let cfType = function (id) {
                let cf = cfReg.get(ResourceLocation8.parse(id))
                return cf ? String(BuiltInRegistries5.FEATURE.getKey(cf.feature())) : null
            }
            let biomeHasFeature = function (biomeId, featureId) {
                let b = bReg.get(ResourceLocation8.parse(biomeId))
                if (!b) return false
                let fSets = b.getGenerationSettings().features()
                for (let i = 0; i < fSets.size(); i++) {
                    let hs = fSets.get(i)
                    for (let j = 0; j < hs.size(); j++) {
                        let keyOpt = hs.get(j).unwrapKey()
                        if (keyOpt.isPresent() && String(keyOpt.get().location()) === featureId) return true
                    }
                }
                return false
            }
            return {
                ok: true,
                ncUraniumType: cfType('nuclearcraftneohaul:uranium_large'),
                ncBoronType: cfType('nuclearcraftneohaul:boron_large'),
                ncLeadType: cfType('nuclearcraftneohaul:lead_large'),
                owHasLead: biomeHasFeature('minecraft:plains', 'autisnautics:ore/lead_galena_3'),
                owHasTin: biomeHasFeature('minecraft:plains', 'autisnautics:ore/tin_cassiterite_3'),
                owHasUranium: biomeHasFeature('minecraft:plains', 'autisnautics:ore/uranium_3'),
                icBasaltHasUranium: biomeHasFeature('minecraft:basalt_deltas', 'nuclearcraftneohaul:uranium_placed_large'),
                icForlornHasUranium: biomeHasFeature('alexscaves:forlorn_hollows', 'nuclearcraftneohaul:uranium_placed_large')
            }
        }
        if (cmd === 'testBlobbianXp') {
            p = getTargetPlayer(server, str(req.player))
            if (!p) return { ok: false, error: 'no player online' }
            let mode = str(req.mode)
            if (mode === 'direct') {
                p.giveExperiencePoints(25)
                return { ok: true, totalExperience: Number(p.totalExperience), experienceLevel: Number(p.experienceLevel) }
            }
            if (mode === 'orb') {
                let ExperienceOrb = Java.loadClass('net.minecraft.world.entity.ExperienceOrb')
                let orb = new ExperienceOrb(p.level, p.x, p.y, p.z, 15)
                p.level.addFreshEntity(orb)
                return { ok: true }
            }
            if (mode === 'nugget') {
                let BuiltInRegistries4 = Java.loadClass('net.minecraft.core.registries.BuiltInRegistries')
                let ResourceLocation7 = Java.loadClass('net.minecraft.resources.ResourceLocation')
                let ItemStack4 = Java.loadClass('net.minecraft.world.item.ItemStack')
                let InteractionHand = Java.loadClass('net.minecraft.world.InteractionHand')
                let NeoForge2 = Java.loadClass('net.neoforged.neoforge.common.NeoForge')
                let RightClickItem = Java.loadClass('net.neoforged.neoforge.event.entity.player.PlayerInteractEvent$RightClickItem')
                let nugItem = BuiltInRegistries4.ITEM.get(ResourceLocation7.parse('create:experience_nugget'))
                let nugStack = new ItemStack4(nugItem, 4)
                p.setItemInHand(InteractionHand.MAIN_HAND, nugStack)
                NeoForge2.EVENT_BUS.post(new RightClickItem(p, InteractionHand.MAIN_HAND))
                nugItem.use(p.level, p, InteractionHand.MAIN_HAND)
                return { ok: true }
            }
            return { ok: false, error: 'unknown mode: ' + mode }
        }
        if (cmd === 'checkFlour') {
            let BuiltInRegistries6 = Java.loadClass('net.minecraft.core.registries.BuiltInRegistries')
            let ResourceLocation9 = Java.loadClass('net.minecraft.resources.ResourceLocation')
            let ItemStack5 = Java.loadClass('net.minecraft.world.item.ItemStack')
            let TagKey2 = Java.loadClass('net.minecraft.tags.TagKey')
            let Registries3 = Java.loadClass('net.minecraft.core.registries.Registries')
            let createFlour = new ItemStack5(BuiltInRegistries6.ITEM.get(ResourceLocation9.parse('create:wheat_flour')))
            let tmtedFlour = new ItemStack5(BuiltInRegistries6.ITEM.get(ResourceLocation9.parse('tmted:wheat_flour')))
            let wheatFlourTag = TagKey2.create(Registries3.ITEM, ResourceLocation9.parse('c:flours/wheat'))
            let rm2 = server.getRecipeManager()
            let accepts = function (recipeId, stack) {
                let opt = rm2.byKey(ResourceLocation9.parse(recipeId))
                if (!opt.isPresent()) return null
                let r = opt.get().value()
                let ings = r.getIngredients()
                for (let i = 0; i < ings.size(); i++) {
                    if (ings.get(i).test(stack)) return true
                }
                if (typeof r.input !== 'undefined' && r.input && typeof r.input.test === 'function') {
                    return !!r.input.test(stack)
                }
                return false
            }
            return {
                ok: true,
                createTagged: createFlour['is(net.minecraft.tags.TagKey)'](wheatFlourTag),
                tmtedTagged: tmtedFlour['is(net.minecraft.tags.TagKey)'](wheatFlourTag),
                createSplashAcceptsTmted: accepts('create:splashing/wheat_flour', tmtedFlour),
                createDoughAcceptsTmted: accepts('create:crafting/appliances/dough', tmtedFlour),
                tmtedEggDoughAcceptsCreate: accepts('tmted:wheat_dough_from_egg', createFlour),
                tmtedWaterDoughAcceptsCreate: accepts('tmted:wheat_dough_from_water', createFlour),
                tmtedBottlingPresent: rm2.byKey(ResourceLocation9.parse('tmted:bottling/bottling_wheat_dough')).isPresent(),
                tmtedFermenterPresent: rm2.byKey(ResourceLocation9.parse('tmted:fermenter/ethanol_from_wheat_flour')).isPresent()
            }
        }
        if (cmd === 'assembleRecipe') {
            // Dev-only: build a grid from a shaped recipe's own ingredients and call assemble() on this side.
            // A KubeJS .modifyResult recipe returns null here on the client (no server scripts), which crashes
            // Modern Foundry's Crafting Station lazy result slot.
            let RL = Java.loadClass('net.minecraft.resources.ResourceLocation')
            let CraftingInput = Java.loadClass('net.minecraft.world.item.crafting.CraftingInput')
            let ArrayList = Java.loadClass('java.util.ArrayList')
            let ItemStackCls = Java.loadClass('net.minecraft.world.item.ItemStack')
            let lvl = server.overworld()
            if (!lvl) return { ok: false, error: 'no level' }
            let opt = server.getRecipeManager().byKey(RL.parse(str(req.recipe)))
            if (!opt.isPresent()) return { ok: false, error: 'recipe not found', recipe: str(req.recipe) }
            let recipe = opt.get().value()
            let ings = recipe.getIngredients()
            let w = 3
            let h = 3
            try { w = recipe.getWidth(); h = recipe.getHeight() } catch (eShape) { /* ignore */ }
            let grid = new ArrayList()
            for (let g = 0; g < w * h; g++) {
                grid.add(ItemStackCls.EMPTY)
            }
            for (let i = 0; i < ings.size() && i < w * h; i++) {
                grid.set(i, ings.get(i).getFirst().copy())
            }
            let input = CraftingInput.of(w, h, grid)
            let matched = recipe.matches(input, lvl)
            let out = recipe.assemble(input, lvl.registryAccess())
            return {
                ok: true,
                recipe: str(req.recipe),
                recipeClass: String(recipe).split('@')[0],
                matches: Boolean(matched),
                resultIsNull: out == null,
                result: out == null ? 'NULL' : String(out)
            }
        }
        if (cmd === 'recipeByIds') {
            // Dev-only: presence, type and result of a supplied list of recipe ids.
            let RLs = Java.loadClass('net.minecraft.resources.ResourceLocation')
            let rms = server.getRecipeManager()
            let idList = req.ids || []
            let found = []
            for (let ri = 0; ri < idList.length; ri++) {
                let rreq = String(idList[ri])
                let ropt = rms.byKey(RLs.parse(rreq))
                if (!ropt.isPresent()) {
                    found.push({ id: rreq, present: false })
                    continue
                }
                let rr = ropt.get().value()
                let rout = '?'
                try { rout = String(rr.getResultItem(server.registryAccess())) } catch (er) { /* ignore */ }
                found.push({ id: rreq, present: true, type: String(rr.getType()), result: rout })
            }
            return { ok: true, recipes: found }
        }
        if (cmd === 'biomeScan') {
            let BlockPosB = Java.loadClass('net.minecraft.core.BlockPos')
            let lvlB = server.overworld()
            let radiusB = num(req.radius, 4000)
            let stepB = num(req.step, 256)
            let yB = num(req.y, 100)
            let seen = {}
            for (let xb = -radiusB; xb <= radiusB; xb += stepB) {
                for (let zb = -radiusB; zb <= radiusB; zb += stepB) {
                    try {
                        let holder = lvlB.getBiome(new BlockPosB(xb, yB, zb))
                        let keyOpt = holder.unwrapKey()
                        let key = '?'
                        if (keyOpt && keyOpt.isPresent()) key = String(keyOpt.get().location())
                        seen[key] = true
                    } catch (eb) { /* ignore */ }
                }
            }
            return { ok: true, y: yB, radius: radiusB, step: stepB, biomes: Object.keys(seen).sort() }
        }
        if (cmd === 'spawnCheck') {
            let PXK = Java.loadClass('com.cobblemon.mod.common.util.PlayerExtensionsKt')
            let targetS = getTargetPlayer(server, req.player)
            if (!targetS) return { ok: false, error: 'no player' }
            let spawnerS = PXK.getSpawner(targetS)
            let poolS = spawnerS.getSpawnPool()
            let details = poolS.getDetails()
            let needle = str(req.pokemon, 'squirtle')
            let hits = []
            for (let di = 0; di < details.size(); di++) {
                let d = details.get(di)
                let did = String(d.getId())
                if (did.indexOf(needle) < 0) continue
                hits.push({ id: did, bucket: String(d.getBucket()), positionType: String(d.getSpawnablePositionType()) })
            }
            return { ok: true, pokemon: needle, total: details.size(), matchCount: hits.length, matches: hits }
        }
        if (cmd === 'tagCheck') {
            let RLt = Java.loadClass('net.minecraft.resources.ResourceLocation')
            let TKs = Java.loadClass('net.minecraft.tags.TagKey')
            let RGs = Java.loadClass('net.minecraft.core.registries.Registries')
            let BIRt = Java.loadClass('net.minecraft.core.registries.BuiltInRegistries')
            let ISt = Java.loadClass('net.minecraft.world.item.ItemStack')
            let stackT = new ISt(BIRt.ITEM.get(RLt.parse(str(req.item))))
            let tagList = req.tags || []
            let out = {}
            for (let ti = 0; ti < tagList.length; ti++) {
                let tname = String(tagList[ti])
                try {
                    let tk = TKs.create(RGs.ITEM, RLt.parse(tname))
                    out[tname] = !!stackT['is(net.minecraft.tags.TagKey)'](tk)
                } catch (te) {
                    out[tname] = 'error: ' + String(te)
                }
            }
            return { ok: true, item: str(req.item), tags: out }
        }
        return { ok: false, error: 'unknown cmd: ' + cmd }
    }

    ServerEvents.tick(event => {
        tickCount++
        if (tickCount % 5 !== 0) return
        let req = null
        try {
            req = JsonIO.read(REQ_PATH)
        } catch (e) {
            return
        }
        if (!req || !req.id) return
        let id = String(req.id)
        if (id === lastId) return
        lastId = id
        let res
        try {
            res = handle(event.server, req)
        } catch (err) {
            res = { ok: false, error: String(err) }
        }
        res.id = id
        try {
            JsonIO.write(RES_PATH, res)
        } catch (err) {
            console.warn('[DevBridge] write failed: ' + err)
        }
    })
})()
