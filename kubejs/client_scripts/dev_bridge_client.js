// Reusable KubeJS client-side dev bridge using built-in JsonIO.
// Polls testing/bridge/client_req.json every 5 ticks; writes response to testing/bridge/client_res.json.
;(function () {
    const Minecraft = Java.loadClass('net.minecraft.client.Minecraft')
    const Screenshot = Java.loadClass('net.minecraft.client.Screenshot')

    const REQ_PATH = 'testing/bridge/client_req.json'
    const RES_PATH = 'testing/bridge/client_res.json'
    let tickCount = 0
    let lastId = ''

    function str(v, def) {
        return (v === null || v === undefined) ? (def || '') : String(v)
    }

    function handle(mc, req) {
        let cmd = str(req.cmd)
        let p = mc.player
        if (cmd === 'ping') {
            return {
                ok: true,
                tick: tickCount,
                inWorld: !!p,
                dim: p ? String(p.level.dimension) : null,
                x: p ? Number(Number(p.x).toFixed(2)) : null,
                y: p ? Number(Number(p.y).toFixed(2)) : null,
                z: p ? Number(Number(p.z).toFixed(2)) : null,
                yaw: p ? Number(Number(p.yaw).toFixed(1)) : null,
                pitch: p ? Number(Number(p.pitch).toFixed(1)) : null,
                hideGui: !!mc.options.hideGui,
                paused: !!mc.isPaused(),
                pauseOnLostFocus: !!mc.options.pauseOnLostFocus,
                screen: mc.screen ? String(mc.screen) : null,
                width: mc.getWindow().getWidth(),
                height: mc.getWindow().getHeight()
            }
        }
        if (cmd === 'pauseOnLostFocus') {
            mc.options.pauseOnLostFocus = !!req.value
            return { ok: true, pauseOnLostFocus: !!mc.options.pauseOnLostFocus }
        }
        if (cmd === 'hideHud') {
            mc.options.hideGui = !!req.hide
            return { ok: true, hideGui: !!mc.options.hideGui }
        }
        if (cmd === 'closeScreen') {
            mc.setScreen(null)
            return { ok: true }
        }
        if (cmd === 'fov') {
            mc.options.fov().set(Number(req.value || 70))
            return { ok: true, fov: Number(mc.options.fov().get()) }
        }
        if (cmd === 'look') {
            if (!p) return { ok: false, error: 'no client player' }
            if (req.yaw !== null && req.yaw !== undefined) {
                p.yaw = Number(req.yaw)
            }
            if (req.pitch !== null && req.pitch !== undefined) {
                p.pitch = Number(req.pitch)
            }
            return { ok: true, yaw: Number(p.yaw), pitch: Number(p.pitch) }
        }
        if (cmd === 'screenshot') {
            let fileName = str(req.file, 'cap_' + Date.now() + '.png')
            Screenshot.grab(mc.gameDirectory, fileName, mc.getMainRenderTarget(), function () {})
            return { ok: true, path: 'screenshots/' + fileName }
        }
        if (cmd === 'clientCommand') {
            if (!p || !mc.player.connection) return { ok: false, error: 'no client connection' }
            let c = str(req.command).replace(/^\//, '')
            mc.player.connection.sendCommand(c)
            return { ok: true, command: c }
        }
        if (cmd === 'mute') {
            let SoundSource = Java.loadClass('net.minecraft.sounds.SoundSource')
            let muted = req.muted !== false
            let vol = muted ? 0.0 : (req.volume !== undefined && req.volume !== null ? Number(req.volume) : 1.0)
            mc.options.getSoundSourceOptionInstance(SoundSource.MASTER).set(vol)
            mc.getSoundManager().updateSourceVolume(SoundSource.MASTER, vol)
            return { ok: true, muted: muted, masterVolume: vol }
        }
        if (cmd === 'openPonder') {
            let ResourceLocation = Java.loadClass('net.minecraft.resources.ResourceLocation')
            let PonderIndex = Java.loadClass('net.createmod.ponder.foundation.PonderIndex')
            let PonderUI = Java.loadClass('net.createmod.ponder.foundation.ui.PonderUI')
            let rl = ResourceLocation.parse(str(req.item))
            let access = PonderIndex.getSceneAccess()
            let exists = access.doScenesExistForId(rl)
            if (!exists) return { ok: false, item: str(req.item), exists: false }
            let scenes = access['compile(net.minecraft.resources.ResourceLocation)'](rl)
            let ids = []
            for (let i = 0; i < scenes.size(); i++) {
                ids.push(String(scenes.get(i).getId()))
            }
            let ui = PonderUI['of(net.minecraft.resources.ResourceLocation)'](rl)
            mc.setScreen(ui)
            return { ok: true, item: str(req.item), sceneCount: scenes.size(), scenes: ids }
        }
        if (cmd === 'ponderAudit') {
            let ResourceLocation2 = Java.loadClass('net.minecraft.resources.ResourceLocation')
            let PonderIndex2 = Java.loadClass('net.createmod.ponder.foundation.PonderIndex')
            let access2 = PonderIndex2.getSceneAccess()
            let items = req.items || ['create:basin', 'create:crushing_wheel', 'create:millstone', 'create:mechanical_press', 'create:mechanical_mixer', 'create:cogwheel']
            let results = []
            for (let k = 0; k < items.length; k++) {
                let itemId = String(items[k])
                try {
                    let rl2 = ResourceLocation2.parse(itemId)
                    let ex = access2.doScenesExistForId(rl2)
                    if (!ex) {
                        results.push({ item: itemId, exists: false })
                        continue
                    }
                    let sc = access2['compile(net.minecraft.resources.ResourceLocation)'](rl2)
                    let sIds = []
                    for (let j = 0; j < sc.size(); j++) sIds.push(String(sc.get(j).getId()))
                    results.push({ item: itemId, exists: true, count: sc.size(), scenes: sIds })
                } catch (e) {
                    results.push({ item: itemId, error: String(e) })
                }
            }
            return { ok: true, results: results }
        }
        if (cmd === 'ponderReload') {
            let PonderIndexR = Java.loadClass('net.createmod.ponder.foundation.PonderIndex')
            PonderIndexR.reload()
            return { ok: true }
        }
        if (cmd === 'ponderAuditAll') {
            let PonderIndex3 = Java.loadClass('net.createmod.ponder.foundation.PonderIndex')
            let access3 = PonderIndex3.getSceneAccess()
            let entries = access3.getRegisteredEntries()
            let seen = {}
            let checked = 0
            let failures = []
            let it3 = entries.iterator()
            while (it3.hasNext()) {
                let ent = it3.next()
                let key = ent.getKey()
                let kstr = String(key)
                if (seen[kstr]) continue
                seen[kstr] = true
                checked++
                try {
                    let sc3 = access3['compile(net.minecraft.resources.ResourceLocation)'](key)
                    if (sc3.isEmpty()) failures.push({ item: kstr, error: 'compiled 0 scenes' })
                } catch (e3) {
                    failures.push({ item: kstr, error: String(e3) })
                }
            }
            return { ok: true, checked: checked, failureCount: failures.length, failures: failures }
        }
        if (cmd === 'clientEffects') {
            if (!p) return { ok: false, error: 'no client player' }
            let ceff = []
            let ceit = p.getActiveEffects().iterator()
            while (ceit.hasNext()) {
                let cef = ceit.next()
                ceff.push({ id: String(cef.getEffect().getRegisteredName()), amp: Number(cef.getAmplifier()), dur: Number(cef.getDuration()) })
            }
            return {
                ok: true,
                y: Number(p.y),
                onGround: !!p.onGround(),
                vy: Number(p.getDeltaMovement().y()),
                fallDistance: Number(p.fallDistance),
                effects: ceff
            }
        }
        if (cmd === 'respawn') {
            if (!p) return { ok: false, error: 'no client player' }
            p.respawn()
            mc.setScreen(null)
            return { ok: true }
        }
        if (cmd === 'activateOriginSlot') {
            let PacketDistributor = Java.loadClass('net.neoforged.neoforge.network.PacketDistributor')
            let ActivatePowerPayload = Java.loadClass('com.cyberday1.neoorigins.network.payload.ActivatePowerPayload')
            let slot = Number(req.slot || 0)
            PacketDistributor.sendToServer(new ActivatePowerPayload(slot))
            return { ok: true, slot: slot }
        }
        if (cmd === 'activateOriginKey') {
            let PacketDistributor2 = Java.loadClass('net.neoforged.neoforge.network.PacketDistributor')
            let ActivatePowerByKeyPayload = Java.loadClass('com.cyberday1.neoorigins.network.payload.ActivatePowerByKeyPayload')
            let keyName = str(req.key)
            PacketDistributor2.sendToServer(new ActivatePowerByKeyPayload(keyName, !!req.held))
            return { ok: true, key: keyName }
        }
        if (cmd === 'checkGeoAmethyst') {
            let GeoNativeRenderer = Java.loadClass('io.github.deftesthawk.geo_mod.client.render.GeoNativeRenderer_neoforge')
            let amethystLight = Number(GeoNativeRenderer.configuredLightLevel('minecraft:amethyst_block'))
            let diamondLight = Number(GeoNativeRenderer.configuredLightLevel('minecraft:diamond_ore'))
            return {
                ok: true,
                amethystLight: amethystLight,
                diamondLight: diamondLight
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
            let lvl = mc.level
            if (!lvl) return { ok: false, error: 'no level' }
            let opt = mc.level.getRecipeManager().byKey(RL.parse(str(req.recipe)))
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
        return { ok: false, error: 'unknown cmd: ' + cmd }
    }

    ClientEvents.tick(event => {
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
            res = handle(Minecraft.getInstance(), req)
        } catch (err) {
            res = { ok: false, error: String(err) }
        }
        res.id = id
        try {
            JsonIO.write(RES_PATH, res)
        } catch (err) {
            console.warn('[DevBridge] client write failed: ' + err)
        }
    })
})()
