// #132: Thaumometer (Thaumaturge) scanning outside the inventory.
// Vanilla tries the main hand first, so a Thaumometer in the offhand never
// fires while the main hand holds anything with its own right-click use
// (wand, block, food, ...): the scan silently does nothing, while inventory
// scanning still works because it keys off the cursor-carried stack.
// When the Thaumometer is in the offhand and the player right-clicks with a
// non-Thaumometer main hand (and is not sneaking, so block placement
// mirroring is untouched), run Thaumaturge's own scan for the aimed target
// and consume the click so the main-hand item does not also fire.
// Main-hand Thaumometer use is left entirely to the mod.
const $ThaumometerItem = Java.loadClass('com.leclowndu93150.thaumaturge.content.item.ThaumometerItem')
const $ScanningManager = Java.loadClass('com.leclowndu93150.thaumaturge.api.research.scan.ScanningManager')
const THAUMOMETER_ID = 'thaumaturge:thaumometer'

function stackId(stack) {
    if (stack == null || stack.isEmpty()) return null
    // KubeJS ItemStackJS exposes .id; raw stacks expose getItem()
    if (stack.id != null) return String(stack.id)
    return String(stack.getItem())
}

function offhandIsThaumometer(player) {
    let off = null
    try { off = player.offhandItem } catch (e) { /* fall through */ }
    if (off == null || stackId(off) === null) {
        try { off = player.getOffhandItem() } catch (e) { return false }
        // Raw ItemStack: compare item directly
        return off != null && !off.isEmpty() && String(off.getItem()).includes(THAUMOMETER_ID)
    }
    return stackId(off) === THAUMOMETER_ID
}

function mainhandIsThaumometer(player, event) {
    try {
        if (event.item != null && String(event.item.id) === THAUMOMETER_ID) return true
    } catch (e) { /* ignore */ }
    let main = null
    try { main = player.getMainHandItem() } catch (e) { return false }
    return main != null && !main.isEmpty() && String(main.getItem()).includes(THAUMOMETER_ID)
}

function tryOffhandScan(event) {
    try {
        if (String(event.hand) !== 'MAIN_HAND') return
        let player = event.player
        if (player == null || player.isSecondaryUseActive()) return
        if (!offhandIsThaumometer(player)) return
        if (mainhandIsThaumometer(player, event)) return
        let target = $ThaumometerItem.resolveTarget(player.level, player)
        if (target == null || !$ScanningManager.isStillScannable(player, target)) return
        $ScanningManager.scan(player, target)
        event.cancel()
    } catch (err) {
        console.log('[thaumometer-scan-fix] err: ' + err)
    }
}

// Right-click with no block in the way (sky / entity / air) carrying a
// main-hand item that would otherwise swallow the offhand Thaumometer use.
ItemEvents.rightClicked(event => tryOffhandScan(event))

// Right-click on a block: same offhand case, before the main-hand item or
// the block itself gets the interaction.
BlockEvents.rightClicked(event => tryOffhandScan(event))
