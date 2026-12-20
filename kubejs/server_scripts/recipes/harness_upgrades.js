// Alternate upgrade recipes for Adventurer's Harnesses:
// - Copper -> Iron
// - Iron -> Diamond
// - Diamond -> Netherite, regular and combat (without smithing template)
// - Andesite -> Brass
// - Brass -> Diamond
// - Brass -> Blaze Burner (late-game Create tier above Brass, burns Blaze Cake)

ServerEvents.recipes(event => {
    function addHarnessUpgrade(id, baseItem, outputItem, pattern, extraKey) {
        let key = Object.assign({ H: baseItem }, extraKey)
        event.shaped(outputItem, pattern, key)
            .modifyResult((grid, result) => {
                let oldHarness = grid.find(baseItem)
                if (oldHarness && !oldHarness.isEmpty()) {
                    let patch = oldHarness.getComponentsPatch()
                    if (patch != null && !patch.isEmpty()) {
                        result.applyComponents(patch)
                    }
                }
                return result
            })
            .id(id)
    }

    // Copper -> Iron
    addHarnessUpgrade(
        'kubejs:harness_upgrade_copper_to_iron',
        'adventurers_harness_portals:copper_harness',
        'adventurers_harness:iron_harness',
        [
            'AHA',
            'III',
            'S S'
        ],
        {
            A: 'adventurers_harness:iron_harness_arm',
            I: '#c:ingots/iron',
            S: 'minecraft:string'
        }
    )

    // Iron -> Diamond
    addHarnessUpgrade(
        'kubejs:harness_upgrade_iron_to_diamond',
        'adventurers_harness:iron_harness',
        'adventurers_harness:diamond_harness',
        [
            'DAD',
            'AHA',
            'DBD'
        ],
        {
            A: 'adventurers_harness:diamond_harness_arm',
            D: '#c:gems/diamond',
            B: 'minecraft:blast_furnace'
        }
    )

    // Diamond -> Netherite (alternate crafting recipe without template)
    addHarnessUpgrade(
        'kubejs:harness_upgrade_diamond_to_netherite',
        'adventurers_harness:diamond_harness',
        'adventurers_harness:netherite_harness',
        [
            'SNS',
            'GHG',
            'SGS'
        ],
        {
            N: '#c:ingots/netherite',
            S: 'minecraft:netherite_scrap',
            G: '#c:ingots/gold'
        }
    )

    // Diamond combat -> Netherite combat (same template-free cost as regular harnesses)
    addHarnessUpgrade(
        'kubejs:harness_upgrade_diamond_warrior_to_netherite',
        'adventurers_harness_portals:diamond_warrior_harness',
        'adventurers_harness:netherite_warrior_harness',
        [
            'SNS',
            'GHG',
            'SGS'
        ],
        {
            N: '#c:ingots/netherite',
            S: 'minecraft:netherite_scrap',
            G: '#c:ingots/gold'
        }
    )

    // Andesite -> Brass
    addHarnessUpgrade(
        'kubejs:harness_upgrade_andesite_to_brass',
        'create_adventurers_harness:andesite_harness',
        'create_adventurers_harness:brass_harness',
        [
            'BAB',
            'AHA',
            'B B'
        ],
        {
            A: 'create_adventurers_harness:brass_harness_arm',
            B: '#c:ingots/brass'
        }
    )

    // Brass -> Diamond
    addHarnessUpgrade(
        'kubejs:harness_upgrade_brass_to_diamond',
        'create_adventurers_harness:brass_harness',
        'adventurers_harness:diamond_harness',
        [
            'DAD',
            'AHA',
            'DBD'
        ],
        {
            A: 'adventurers_harness:diamond_harness_arm',
            D: '#c:gems/diamond',
            B: 'minecraft:blast_furnace'
        }
    )

    // Brass -> Blaze Burner (late-game Create tier above Brass; keeps fuel contents)
    addHarnessUpgrade(
        'kubejs:harness_upgrade_brass_to_blaze',
        'create_adventurers_harness:brass_harness',
        'adventurers_harness_portals:blaze_harness',
        [
            'BPB',
            'CHC',
            'SKS'
        ],
        {
            B: 'create:blaze_burner',
            P: 'create:precision_mechanism',
            C: 'create:brass_casing',
            S: 'create:sturdy_sheet',
            K: 'create:blaze_cake'
        }
    )
})
