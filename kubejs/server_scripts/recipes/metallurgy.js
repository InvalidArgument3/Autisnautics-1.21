// priority: 10
// This script is important and needs to run early on.

// Redstone, silver and tin do not exist in A&B and we need a bit of scripting to remove them
// A2: never mind, tin is back
ServerEvents.recipes(event => {
    // event.remove({ output: "#c:nuggets/tin" })
    // event.remove({ output: "#c:ingots/tin" })
    // event.remove({ output: "#c:storage_blocks/tin" })
    // A2: keeping these removed
    // restored original: event.remove({ output: "#c:plates/tin" })
    // restored original: event.remove({ output: "#c:gears/tin" })

    // metal replacements
    // A2: keeping these because it's thermal only and QoL
    const replacementFilter = [{ mod: "thermal", type: "minecraft:crafting_shaped" }, { mod: "thermal", type: "minecraft:crafting_shapeless" }, { mod: "exchangers", type: "minecraft:crafting_shaped" }]
    // restored original: event.replaceInput(replacementFilter, "#c:ingots/tin", "#c:ingots/zinc")
    // restored original: event.replaceInput(replacementFilter, "#c:gears/tin", "#c:gears/lead")

    // restored original: event.replaceInput(replacementFilter, "#c:plates/bronze", "#c:plates/nickel")
    // restored original: event.replaceInput(replacementFilter, "#c:gears/bronze", "#c:gears/nickel")

    // restored original: event.replaceInput(replacementFilter, "#c:plates/silver", "#c:ingots/invar")
    // restored original: event.replaceInput(replacementFilter, "#c:gears/silver", "#c:gears/invar")

    // restored original: event.replaceInput(replacementFilter, "#c:plates/constantan", "#c:plates/signalum")
    // restored original: event.replaceInput(replacementFilter, "#c:gears/constantan", "#c:gears/signalum")

    // restored original: event.replaceInput(replacementFilter, "#c:ingots/electrum", "#c:ingots/constantan")
    // restored original: event.replaceInput(replacementFilter, "#c:plates/electrum", "#c:plates/constantan")
    // restored original: event.replaceInput(replacementFilter, "#c:gears/electrum", "#c:gears/constantan")

    // restored original: event.replaceInput(replacementFilter, "#c:plates/invar", "#c:ingots/invar")

    // // fix recipes broken by replacement
    // restored original: event.replaceInput({ id: "thermal:storage/electrum_nugget_from_ingot" }, "#c:ingots/constantan", "#c:ingots/electrum")
    // restored original: event.replaceInput({ id: "thermal:storage/electrum_block" }, "#c:ingots/constantan", "#c:ingots/electrum")
    // A2: electrum gear is useless
    // event.replaceInput({ id: "thermal:parts/electrum_gear" }, "#c:ingots/constantan", "#c:ingots/electrum")

    if (Platform.isLoaded("thermal")) {
        event.replaceInput({ id: "thermal:storage/electrum_ingot_from_block" }, "thermal:electrum_block", "#c:storage_blocks/electrum")
    }

    // A2: remove useless parts while we're at it
    // restored original: event.remove({ output: "#c:gears/tin" })
    // restored original: event.remove({ output: "#c:gears/bronze" })
    // restored original: event.remove({ output: "#c:gears/silver" })
    // restored original: event.remove({ output: "#c:gears/electrum" })

    // IE support because we enjoy suffering
    // restored original: event.replaceInput({ output: "immersiveengineering:heavy_engineering" }, "#c:ingots/electrum", "#c:ingots/constantan")
    // restored original: event.replaceInput({ output: "immersiveengineering:connector_mv" }, "#c:ingots/electrum", "#c:ingots/constantan")
    // restored original: event.replaceInput({ output: "immersiveengineering:connector_mv_relay" }, "#c:ingots/electrum", "#c:ingots/constantan")
    // restored original: event.replaceInput({ output: "immersiveengineering:wirecoil_electrum" }, "#c:wires/electrum", "#c:wires/gold")

    // Redstone exists in jei to provide a tooltip, we want to remove all of its recipes
    // A2: this ore is obtainable despite not genning, so the recipes should be restored
    // event.remove({ input: "#c:ores/redstone" })
})

// Tweaks for the metals that we actually want
ServerEvents.recipes(event => {
    const hasThermal = Platform.isLoaded("thermal")
    const hasTcon = Platform.isLoaded("tconstruct")
    const skipRecipe = { id() { return this }, energy() { return this } }
    const skipCall = () => skipRecipe
    // Stand-in for the old Proxy: thermal calls no-op when the mod is absent.
    // Arguments are still evaluated, so missing-item and .withChance() calls stay inside hasThermal.
    const thermalRecipes = hasThermal ? event.recipes.thermal : {
        pulverizer: skipCall,
        smelter: skipCall,
        crucible: skipCall
    }
    const custom = (json) => {
        let type = json && json.type
        if (typeof type === "string") {
            let ns = type.split(":")[0]
            // Old type ids (tconstruct, embers, nuclearcraft) whose mod is not loaded.
            if (ns !== "minecraft" && ns !== "kubejs" && !Platform.isLoaded(ns)) return skipRecipe
        }
        return event.custom(json)
    }

    // Thermal recipes for zinc
    // A2: JAOPCA handles this one
    // event.recipes.thermal.pulverizer(["kubejs:zinc_dust"], "#c:ingots/zinc", 0, 2000)
    thermalRecipes.pulverizer(["kubejs:zinc_dust"], "#c:plates/zinc", 0, 2000)
    thermalRecipes.smelter(["create:zinc_ingot"], "#c:plates/zinc", 0, 1600)

    // Thermal's fire charge ingot crafting recipes. We don't want them
    // restored original: event.remove({ id: "thermal:fire_charge/invar_ingot_3" })
    // restored original: event.remove({ id: "thermal:fire_charge/enderium_ingot_2" })
    // restored original: event.remove({ id: "thermal:fire_charge/constantan_ingot_2" })
    // restored original: event.remove({ id: "thermal:fire_charge/bronze_ingot_4" })
    // restored original: event.remove({ id: "thermal:fire_charge/electrum_ingot_2" })
    // restored original: event.remove({ id: "thermal:fire_charge/lumium_ingot_4" })
    // restored original: event.remove({ id: "thermal:fire_charge/signalum_ingot_4" })

    // Duplicate Recipes
    /* A2: JAOPCA handles these probably
    event.remove({ id: "thermal:storage/silver_block"})
    event.remove({ id: "thermal:storage/silver_ingot_from_block"})
    event.remove({ id: "thermal:storage/silver_ingot_from_nuggets"})
    event.remove({ id: "thermal:storage/silver_nugget_from_ingot"})
    event.remove({ id: "thermal:smelting/silver_ingot_from_dust_smelting"})
    event.remove({ id: "thermal:smelting/silver_ingot_from_dust_blasting"})

    event.remove({ id: "thermal:storage/copper_nugget_from_ingot"})
    event.remove({ id: "tconstruct:common/materials/copper_nugget_from_ingot"})
    event.remove({ id: "thermal:storage/copper_ingot_from_nuggets"})
    event.remove({ id: "tconstruct:common/materials/copper_ingot_from_nuggets"})

    event.remove({ id: "thermal:storage/netherite_nugget_from_ingot"})
    event.remove({ id: "tconstruct:common/materials/netherite_nugget_from_ingot"})
    event.remove({ id: "thermal:storage/netherite_ingot_from_nuggets"})
    event.remove({ id: "tconstruct:common/materials/netherite_ingot_from_nuggets"})
    */

    // Remove unwanted Alloying recipes
    // restored original: event.remove({ id: "create:mixing/brass_ingot" })// this is mixing ingots without heat
    // restored original: event.remove({ id: /centrifuge_bronze_dust/ })// does nothing if alchemy.js is used (repurposes centrifuge for reagents)
    // smeltery
    // restored original: event.remove({ id: "tconstruct:smeltery/alloys/molten_bronze" })
    // restored original: event.remove({ id: "tconstruct:smeltery/alloys/molten_brass" })
    // restored original: event.remove({ id: "tconstruct:smeltery/alloys/molten_invar" })
    // restored original: event.remove({ id: "tconstruct:smeltery/alloys/molten_electrum" })
    // restored original: event.remove({ id: "tconstruct:smeltery/alloys/molten_constantan" })
    // restored original: event.remove({ id: "tconstruct:smeltery/alloys/molten_rose_gold" })
    // restored original: event.remove({ id: "tconstruct:smeltery/alloys/molten_enderium" })
    // restored original: event.remove({ id: "tconstruct:smeltery/alloys/molten_lumium" })
    // restored original: event.remove({ id: "tconstruct:smeltery/alloys/molten_signalum" })
    // alloy smelter
    // restored original: event.remove({ id: "thermal:machines/smelter/smelter_alloy_signalum" })
    // restored original: event.remove({ id: "thermal:machines/smelter/smelter_alloy_lumium" })
    // restored original: event.remove({ id: "thermal:machines/smelter/smelter_alloy_enderium" })
    // restored original: event.remove({ id: "thermal:machines/smelter/smelter_alloy_invar" })
    // restored original: event.remove({ id: "thermal:machines/smelter/smelter_alloy_bronze" })
    // restored original: event.remove({ id: "thermal:compat/create/smelter_create_alloy_brass" })
    // restored original: event.remove({ id: "thermal:compat/tconstruct/smelter_alloy_tconstruct_rose_gold_ingot" })
    // thermal handcrafting
    // restored original: event.remove({ type: "minecraft:crafting_shapeless", output: "thermal:constantan_dust" })
    // restored original: event.remove({ type: "minecraft:crafting_shapeless", output: "thermal:electrum_dust" })
    // restored original: event.remove({ type: "minecraft:crafting_shapeless", output: "thermal:lumium_dust" })
    // restored original: event.remove({ type: "minecraft:crafting_shapeless", output: "thermal:signalum_dust" })
    // restored original: event.remove({ type: "minecraft:crafting_shapeless", output: "thermal:enderium_dust" })
    // restored original: event.remove({ type: "minecraft:crafting_shapeless", output: "thermal:bronze_dust" })
    // restored original: event.remove({ type: "minecraft:crafting_shapeless", output: "thermal:invar_dust" })
    // AE2 removed (swapped to Refined Storage): AE2-only recipes kept for revert
    if (Platform.isLoaded("ae2")) {
        // A2: nuclearcraft grinds pearls into ae2:ender_dust, not enderium
        event.remove({ type: "nuclearcraft:manufactory", output: "thermal:enderium_dust" })
        event.remove({ type: "nuclearcraft:manufactory", output: "#c:dusts/enderium" })
        custom({
            "type": "nuclearcraft:manufactory",
            "input": [
                {
                    "count": 1,
                    "item": "minecraft:ender_pearl"
                }
            ],
            "output": [
                {
                    "amount": 1,
                    "item": "ae2:ender_dust"
                }
            ],
            "powerModifier": 1.0,
            "radiation": 1.0,
            "timeModifier": 1.0
        })
    }

    // Create new alloying recipes
    // Mixing Alloys
    let moltenAlloy = function (fluidAlloy, fluid1, fluid2) {
        // Recipe ids are actually important here since the id that comes later in alphabetical order is the one that is prioritized
        custom({
            "type": "create:mixing",
            "ingredients": [
                { "amount": 2, "fluid": fluid1 },
                { "amount": 2, "fluid": fluid2 }
            ],
            "results": [
                { "amount": 2, "fluid": "tconstruct:" + fluidAlloy }
            ],
            processingTime: 1
        }).id(`kubejs:mixing/${fluidAlloy}_2`)
    }
    if (hasTcon) {
        moltenAlloy("molten_brass", "tconstruct:molten_copper", "tconstruct:molten_zinc")
        moltenAlloy("molten_constantan", "tconstruct:molten_copper", "tconstruct:molten_nickel")
        moltenAlloy("molten_rose_gold", "tconstruct:molten_copper", "tconstruct:molten_gold")
        moltenAlloy("molten_electrum", "tconstruct:molten_silver", "tconstruct:molten_gold")
    } else if (Platform.isLoaded("modernfoundry")) {
        // Allow pre-Nether Brass via Seared Melter + unheated Create Mechanical Mixer
        // (modernfoundry:compat/create/alloys/brass requires a Blaze Burner).
        event.remove({ id: "modernfoundry:compat/create/alloys/brass" })
        custom({
            "type": "create:mixing",
            "ingredients": [
                { "type": "neoforge:tag", "amount": 90, "tag": "c:molten_copper" },
                { "type": "neoforge:tag", "amount": 90, "tag": "c:molten_zinc" }
            ],
            "results": [
                { "amount": 180, "id": "modernfoundry:molten_brass" }
            ]
        }).id("kubejs:mixing/modernfoundry_molten_brass")
    }
    // remove existing smelter recipes because they accept dusts
    // restored original: event.remove({ id: "thermal:machines/smelter/smelter_alloy_constantan" })
    // restored original: event.remove({ id: "thermal:machines/smelter/smelter_alloy_electrum" })
    // restored original: event.remove({ id: "thermal:machines/smelter/smelter_alloy_netherite" })
    // alloy smelter recipes
    thermalRecipes.smelter(Item.of("create:brass_ingot", 2), ["#c:ingots/copper", "#c:ingots/zinc"])
    if (hasThermal) {
        if (hasTcon) thermalRecipes.smelter(Item.of("tconstruct:rose_gold_ingot", 2), ["#c:ingots/copper", "#c:ingots/gold"])
        thermalRecipes.smelter(Item.of("thermal:constantan_ingot", 2), ["#c:ingots/copper", "#c:ingots/nickel"])
        thermalRecipes.smelter(Item.of(getPreferredItemFromTag("c:ingots/electrum"), 2), ["#c:ingots/silver", "#c:ingots/gold"])
        thermalRecipes.smelter("3x thermal:bronze_ingot", [Item.of("minecraft:copper_ingot", 3), "#c:sand"])
        event.shapeless("kubejs:nickel_compound", ["thermal:nickel_ingot", "thermal:iron_dust", "thermal:iron_dust", "thermal:iron_dust", "thermal:iron_dust"])
        thermalRecipes.smelter(["kubejs:invar_compound", "kubejs:invar_compound"], ["thermal:nickel_ingot", "minecraft:iron_ingot"])
        event.recipes.create.sequenced_assembly([
            "thermal:invar_ingot",
        ], "kubejs:invar_compound", [
            event.recipes.create.pressing("kubejs:invar_compound", "kubejs:invar_compound")
        ]).transitionalItem("kubejs:invar_compound").loops(16).id("kubejs:invar")
        thermalRecipes.smelter(Item.of("minecraft:netherite_ingot", 1), [Item.of("minecraft:netherite_scrap", 4), Item.of("minecraft:gold_ingot", 4)])
    }
    event.blasting("kubejs:invar_compound", "kubejs:nickel_compound")

    // smeltery alloys
    custom({
        "type": "tconstruct:alloy",
        "inputs": [
            { "name": "tconstruct:molten_silver", "amount": 90 },
            { "name": "tconstruct:molten_copper", "amount": 90 },
            { "name": "thermal:redstone", "amount": 1000 }
        ],
        "result": {
            "fluid": "tconstruct:molten_signalum",
            "amount": 90
        },
        "temperature": 1000
    })
    custom({
        "type": "tconstruct:alloy",
        "inputs": [
            { "name": "tconstruct:molten_silver", "amount": 90 },
            { "name": "tconstruct:molten_copper", "amount": 90 },
            { "name": "thermal:glowstone", "amount": 1000 }
        ],
        "result": {
            "fluid": "tconstruct:molten_lumium",
            "amount": 90
        },
        "temperature": 1000
    })
    custom({
        "type": "tconstruct:alloy",
        "inputs": [
            // A2: bronze is 9:1 copper/tin, no glass
            { "name": "tconstruct:molten_copper", "amount": 9 },
            { "name": "tconstruct:molten_tin", "amount": 1 }
        ],
        "result": {
            "fluid": "tconstruct:molten_bronze",
            "amount": 10// 1 nugget
        },
        "temperature": 1000
    })

    // Thermal alloys
    if (hasThermal) {
        custom({
            "type": "thermal:refinery",
            "ingredient": {
                "fluid": "thermal:glowstone",
                "amount": 1000
            },
            "result": [
                {
                    "item": "thermal:lumium_ingot"
                }
            ],
            "energy": 2000
        })

        custom({
            "type": "thermal:refinery",
            "ingredient": {
                "fluid": "thermal:redstone",
                "amount": 1000
            },
            "result": [
                {
                    "item": "thermal:signalum_ingot"
                }
            ],
            "energy": 2000
        })
    }

    // Plates. Create 6 wants an item result, not a one-element string array.
    let pressPlate = (plate, ingot) => {
        if (!Item.exists(plate) || !Item.exists(ingot)) return
        event.recipes.create.pressing(Item.of(plate), ingot)
    }
    pressPlate("thermal:lead_plate", "thermal:lead_ingot")
    pressPlate("thermal:constantan_plate", "thermal:constantan_ingot")
    pressPlate("thermal:nickel_plate", "thermal:nickel_ingot")
    pressPlate("thermal:signalum_plate", "thermal:signalum_ingot")
    pressPlate("thermal:lumium_plate", "thermal:lumium_ingot")
    pressPlate("thermal:enderium_plate", "thermal:enderium_ingot")

    // dusts. A tag passed through the Create builder is re-read as a sized fluid
    // (amount 1000) and milling then rejects the fluid input. Write the tag plainly.
    let millDust = (dust, ingotTag) => {
        if (!Item.exists(dust)) return
        event.custom({
            type: "create:milling",
            ingredients: [{ tag: ingotTag }],
            results: [{ id: dust }],
            processing_time: 100
        })
    }
    millDust("thermal:iron_dust", "c:ingots/iron")
    millDust("thermal:gold_dust", "c:ingots/gold")
    millDust("thermal:nickel_dust", "c:ingots/nickel")
    millDust("thermal:lead_dust", "c:ingots/lead")
    millDust("thermal:copper_dust", "c:ingots/copper")
    // A2: nuclearcraft has zinc dust now, remove kubejs item
    millDust("nuclearcraft:zinc_dust", "c:ingots/zinc")

    // other metal unification
    /* A2: JAOPCA gets it?
    event.replaceOutput({}, "#c:ingots/silver", "thermal:silver_ingot")
    event.replaceOutput({}, "#c:ingots/bronze", "thermal:bronze_ingot")
    */
    // event.replaceOutput({ id:"occultism:crafting/silver_block"}, "#c:storage_blocks/silver", "thermal:silver_block")


    // Ore processing
    // restored original: event.remove({ id: /thermal:machines\/smelter\/.*dust/ })
    // restored original: event.remove({ id: /tconstruct:smeltery\/.*\/ore/ })
    // restored original: event.remove({ input: "#create:crushed_raw_materials" })

    native_metals.forEach(e => {// see _helper.js
        // restored original: event.remove({ type: "minecraft:smelting", input: "#c:dusts/" + e })
        // restored original: event.remove({ type: "minecraft:blasting", input: "#c:dusts/" + e })
        // restored original: event.remove({ type: "tconstruct:melting", input: "#c:dusts/" + e })
    })
    // restored original: event.remove({ id: "thermal:smelting/silver_ingot_from_dust_smelting" })
    // restored original: event.remove({ id: "thermal:smelting/silver_ingot_from_dust_blasting" })

    const stone = CreateItem.of("minecraft:cobblestone", 0.5)
    let experience = CreateItem.of("create:experience_nugget", 0.75)

    let dust_process = (materialName, byproduct, ByproductName) => {
        let crushedOre = "create:crushed_raw_" + materialName
        let fluid = "tconstruct:molten_" + materialName
        switch (materialName) {
        case "anthralite":
            crushedOre = "scguns:crushed_raw_" + materialName
            fluid = "kubejs:molten_" + materialName// made in generate.js
            break
        case "boron":
        case "lithium":
        case "magnesium":
        case "thorium":
            crushedOre = "jaopca:create_crushed." + materialName
            fluid = "nuclearcraft:" + materialName
            break
        case "cobalt":
            crushedOre = "jaopca:create_crushed." + materialName
            fluid = "tconstruct:molten_" + materialName
            break
        case "calorite":
        case "desh":
        case "ostrum":
            crushedOre = "jaopca:create_crushed." + materialName
            fluid = "tcintegrations:molten_" + materialName
            break
        default:
            crushedOre = "create:crushed_raw_" + materialName
            fluid = "tconstruct:molten_" + materialName
        }

        let oreTag = ("#c:ores/" + materialName)
        let crushedOreBlockTag = ("#c:storage_blocks/raw_" + materialName)
        let dustTag = ("#c:dusts/" + materialName)
        let fluidByproduct = "tconstruct:molten_" + ByproductName
        let rawOreTag = ("#c:raw_materials/" + materialName)
        let fluidTag = ("#c:molten_" + materialName)
        let ingotTag = ("#c:ingots/" + materialName)

        // slightly slower than passing the name directly but it reduces how many parameters this function needs.
        let ingot = getPreferredItemFromTag("c:ingots/" + materialName);
        let nugget = getPreferredItemFromTag("c:nuggets/" + materialName);
        let nuggetByproduct = getPreferredItemFromTag("c:nuggets/" + ByproductName);
        let dust = getPreferredItemFromTag("c:dusts/" + materialName);

        // raw ore block compression and decompression
        // restored original: event.replaceInput({ type: "minecraft:crafting_shaped" }, rawOreTag, crushedOre)
        // restored original: event.replaceOutput({ type: "minecraft:crafting_shapeless" }, rawOreTag, crushedOre)

        // Original smelting, blasting, crushing, pulverizing, and melting stay.
        // The kubejs:ore_processing recipes below are extra. Quark's raw-ore
        // smelting and blasting duplicate iron and gold and stay removed.
        event.remove({ id: /^quark:tweaks\/smelting\/raw.*/ })
        event.remove({ id: /^quark:tweaks\/blasting\/raw.*/ })

        // Create 6 reads a builder tag ingredient as a sized fluid. These write {tag} themselves.
        let tagIng = (tag) => {
            let name = String(tag).replace(/^#/, "")
            if (name.startsWith("forge:")) name = "c:" + name.slice("forge:".length)
            // NuclearCraft's platinum is the lead_platinum alloy and platinum_block.
            // There is no raw platinum item and no platinum ore, so these tags are empty.
            if (name === "c:raw_materials/platinum" || name === "c:ores/platinum") return null
            return { tag: name }
        }
        let out = (id, count, chance) => {
            let row = { id: id }
            if (count && count !== 1) row.count = count
            if (chance !== undefined) row.chance = chance
            return row
        }
        let processing = (type, results, ingredients, id, extra) => {
            let json = { type: type, results: results, ingredients: ingredients }
            if (extra) Object.assign(json, extra)
            event.custom(json).id(id)
        }
        // Missing crushed items (scguns anthralite) must not abort the rest of the recipe pass.
        if (Item.exists(crushedOre)) {
            let rawIng = tagIng(rawOreTag)
            let oreIng = tagIng(oreTag)
            if (rawIng) {
                processing("create:milling", [out(crushedOre, 5)], [rawIng], "kubejs:ore_processing/milling/raw_ore/" + materialName, { processing_time: 100 })
                processing("create:crushing", [out(crushedOre, 5), out(crushedOre, 2, 0.5)], [rawIng], "kubejs:ore_processing/crushing/raw_ore/" + materialName)
            }
            if (oreIng) processing("create:crushing", [out(crushedOre, 3), out(crushedOre, 1, 0.5), out("create:experience_nugget", 1, 0.75), out("minecraft:cobblestone", 1, 0.5)], [oreIng], "kubejs:ore_processing/crushing/ore/" + materialName)
            if (hasThermal) thermalRecipes.pulverizer([Item.of(crushedOre).withChance(4.5), Item.of("minecraft:gravel").withChance(0.2)], oreTag, 0.2).id("kubejs:ore_processing/pulverizing/ore/" + materialName)

            if (nugget && nugget !== "minecraft:barrier" && Item.exists(nugget)) {
                event.smelting(Item.of(nugget, 3), crushedOre).id("kubejs:ore_processing/smelting/crushed/" + materialName)
            }

            if (dust && dust !== "minecraft:barrier" && Item.exists(dust)) {
                processing("create:milling", [out(dust, 3)], [{ item: crushedOre }], "kubejs:ore_processing/milling/crushed/" + materialName, { processing_time: 100 })
                processing("create:crushing", [out(dust, 3), out(dust, 3, 0.5)], [{ item: crushedOre }], "kubejs:ore_processing/crushing/crushed/" + materialName)
                if (hasThermal) thermalRecipes.pulverizer([Item.of(dust, 6)], crushedOre, 0.2, 6400).id("kubejs:ore_processing/pulverizing/crushed/" + materialName)
            }
        }
        if (nugget && nugget !== "minecraft:barrier" && Item.exists(nugget)) {
            let splash = [out(nugget, 2)]
            if (nuggetByproduct && nuggetByproduct !== "minecraft:barrier" && Item.exists(nuggetByproduct)) {
                splash.push(out(nuggetByproduct, 1, 0.85))
            }
            processing("create:splashing", splash, [tagIng(dustTag)], "kubejs:ore_processing/splashing/dust/" + materialName)
        }
        // A2: nuclearcraft clean slurry to dust, tweak to even out the ore amounts
        let cleanSlurryTag = "c:" + materialName + "_clean_slurry"
        // restored original: event.remove({ type: "nuclearcraft:crystallizer", output: dust })
        custom({
            "type": "nuclearcraft:crystallizer",
            "inputFluids": [
                {
                    "amount": 400,
                    "tag": cleanSlurryTag
                }
            ],
            "output": [
                {
                    "count": 3,
                    "item": dust
                }
            ],
            "powerModifier": 1.0,
            "radiation": 1.0,
            "timeModifier": 1.0
        })

        // ore dust to nuggets. A missing dust tag becomes an empty ingredient and the
        // missing nugget becomes a barrier stack; neither recipe should be registered.
        if (nugget && nugget !== "minecraft:barrier" && Item.exists(nugget) && !Ingredient.of(dustTag).isEmpty()) {
            event.smelting(Item.of(nugget, 1), dustTag).cookingTime(40).id("kubejs:ore_processing/smelting/dust/" + materialName)
        }

        // ore dust to fluid
        if (hasThermal && hasTcon) thermalRecipes.crucible(Fluid.of(fluid, 30), dustTag, 0, 3000).id("kubejs:ore_processing/crucible/dust/" + materialName)
        // AE2 -> RS port: matter balls are gone, paraffin wax is the same stand-in used for matter plastics
        let fluidNs = fluid.split(":")[0]
        let fluidOk = false
        try {
            fluidOk = (fluidNs === "kubejs" || Platform.isLoaded(fluidNs)) && Fluid.exists(fluid)
        } catch (e) {
            fluidOk = false
        }
        if (fluidOk && Platform.isLoaded("ae2")) event.recipes.create.mixing([Fluid.of(fluid, 180)], [Item.of(dust, 3), "ae2:matter_ball"]).superheated().id("kubejs:ore_processing/mixing/dust/" + materialName)
        else if (fluidOk && Platform.isLoaded("immersivepetroleum")) event.recipes.create.mixing([Fluid.of(fluid, 180)], [Item.of(dust, 3), "immersivepetroleum:paraffin_wax"]).superheated().id("kubejs:ore_processing/mixing/dust/" + materialName)
        // A2: NC melter
        // restored original: event.remove({ type: "nuclearcraft:melter", input: dustTag })
        custom({
            "type": "nuclearcraft:melter",
            "input": [
                {
                    "tag": dustTag.slice(1)
                }
            ],
            "outputFluids": [
                {
                    "amount": 30,
                    "fluid": fluid
                }
            ],
            "powerModifier": 1.0,
            "radiation": 1.0,
            "timeModifier": 1.0
        })
        // NC melter direct ore melting
        custom({
            "type": "nuclearcraft:melter",
            "input": [
                {
                    "tag": oreTag.slice(1)
                }
            ],
            "outputFluids": [
                {
                    "amount": 180,
                    "fluid": fluid
                }
            ],
            "powerModifier": 1.0,
            "radiation": 1.0,
            "timeModifier": 1.0
        })
        // ingots too I guess
        // restored original: event.remove({ type: "nuclearcraft:melter", input: ingotTag })
        custom({
            "type": "nuclearcraft:melter",
            "input": [
                {
                    "tag": ingotTag.slice(1)
                }
            ],
            "outputFluids": [
                {
                    "amount": 90,
                    "fluid": fluid
                }
            ],
            "powerModifier": 1.0,
            "radiation": 1.0,
            "timeModifier": 1.0
        })

        // ingots to fluid
        // event.recipes.thermal.crucible(Fluid.of(fluid, 90), ingot, 2000).id('kubejs:ore_processing/crucible/ingot/'+materialName) //now automatically ported

        // melting crushed ores to nuggets
        if (hasThermal) {
            custom({
                "type": "thermal:smelter",
                "ingredient": { "item": crushedOre },
                "result": [
                    { "item": nugget, "chance": 9.0 },
                    { "item": byproduct, "chance": (byproduct.endsWith("nugget") ? 1.8 : 0.2) },
                    { "item": "thermal:rich_slag", "chance": 0.2 }
                ],
                "experience": 0.2,
                "energy": 3200
            }).id("kubejs:ore_processing/induction_smelting/crushed/" + materialName)
        }

        // melting ore dusts to fluid
        custom({
            "type": "tconstruct:melting",
            "ingredient": { "tag": dustTag.slice(1) },
            "result": { "fluid": fluid, "amount": 30 },
            "temperature": 500,
            "time": 30,
            "byproducts": [{ "fluid": fluidByproduct, "amount": 10 }]
        }).id("kubejs:ore_processing/melting/dust/" + materialName);
    }

    //		 	  materialName, byproduct, ByproductName
    dust_process("nickel", "create:copper_nugget", "copper")
    dust_process("lead", "minecraft:iron_nugget", "iron")
    dust_process("iron", "thermal:nickel_nugget", "nickel")
    dust_process("gold", "thermal:cinnabar", "zinc")
    dust_process("copper", "minecraft:gold_nugget", "gold")
    dust_process("zinc", "thermal:sulfur", "lead")
    // A2
    dust_process("silver", "minecraft:gold_nugget", "gold")
    dust_process("platinum", "thermal:nickel_nugget", "nickel")
    dust_process("tin", "minecraft:iron_nugget", "iron")
    dust_process("aluminum", "minecraft:quartz", "quartz")
    dust_process("uranium", "thermal:lead_nugget", "lead")
    dust_process("anthralite", "thermal:sulfur", "lead")
    dust_process("boron", "immersiveengineering:nugget_aluminum", "aluminum")
    dust_process("thorium", "nuclearcraft:neodymium_dust", "uranium")
    dust_process("magnesium", "minecraft:iron_nugget", "iron")
    dust_process("lithium", "thermal:apatite", "zinc")
    dust_process("cobalt", "thermal:nickel_nugget", "nickel")
    dust_process("calorite", "tconstruct:debris_nugget", "gold")
    dust_process("desh", "nuclearcraft:titanium_dust", "quartz")
    dust_process("ostrum", "tconstruct:pig_iron_nugget", "pig_iron")

    /* A2: raw silver already accounted for
    event.remove([
        { type: "minecraft:crafting_shaped", input: "#c:raw_materials/silver" },
        { type: "minecraft:crafting_shapeless", input: "#c:raw_materials/silver" },
        { type: "minecraft:smelting", input: "#c:raw_materials/silver" },
        { type: "minecraft:blasting", input: "#c:raw_materials/silver" },
        { type: "create:crushing", input: "#c:raw_materials/silver" },
       // { type: "occultism:crushing", input: "#c:raw_materials/silver" },
        { type: "tconstruct:ore_melting", input: "#c:raw_materials/silver" }
    ])
    event.remove({ id: "thermal:machines/pulverizer/pulverizer_raw_silver"})
    event.remove({ id: "thermal:machines/smelter/smelter_raw_silver"})
    */

    // restored original: event.replaceInput({ id: "thermal:machine/smelter/smelter_iron_ore" }, "minecraft:iron_ore", "create:crushed_raw_iron")
    // restored original: event.replaceInput({ id: "thermal:machine/smelter/smelter_gold_ore" }, "minecraft:gold_ore", "create:crushed_raw_gold")

    // Other Tweaks
    /* A2: not necessary?
    custom({
        "type": "tconstruct:ore_melting",
        "ingredient": {
            "tag": "c:ores/cobalt"
        },
        "result": {
            "fluid": "tconstruct:molten_cobalt",
            "amount": 90
        },
        "temperature": 950,
        "time": 97,
        "rate": "metal",
        "byproducts": [
            {
                "fluid": "tconstruct:molten_iron",
                "amount": 30
            }
        ]
    })
    */

    // A2: netherite redone below
    /*
    custom({
        "type": "tconstruct:ore_melting",
        "ingredient": {
            "tag": "c:ores/netherite_scrap"
        },
        "result": {
            "fluid": "tconstruct:molten_debris",
            "amount": 90
        },
        "temperature": 1175,
        "time": 143,
        "rate": "metal",
        "byproducts": [
            {
                "fluid": "tconstruct:molten_diamond",
                "amount": 25
            },
            {
                "fluid": "tconstruct:molten_gold",
                "amount": 90
            }
        ]
    })
    */

    // metal recycling
    custom({
        "type": "tconstruct:melting",
        "ingredient": { "tag": "kubejs:recycling/iron" },
        "result": {
            "fluid": "tconstruct:molten_iron",
            "amount": 30
        },
        "temperature": 500,
        "time": 40
    })

    custom({
        "type": "tconstruct:melting",
        "ingredient": { "tag": "kubejs:circuit_press" },
        "result": {
            "fluid": "tconstruct:molten_invar",
            "amount": 180
        },
        "temperature": 500,
        "time": 90
    })

    // A2: createaddition rods and wires
    let rodMats = ["brass", "copper", "electrum", "gold"]
    let wireMats = ["iron", "gold"]
    rodMats.forEach(e => {
        custom({
            "type": "tconstruct:casting_table",
            "cast": {
                "tag": "tconstruct:casts/multi_use/rod"
            },
            "fluid": {
                "tag": `c:molten_${e}`,
                "amount": 45
            },
            "result": { "tag": `c:rods/${e}` },
            "cooling_time": 1
        }).id(`kubejs:smeltery/casting/metal/${e}/rod_gold_cast`)

        custom({
            "type": "tconstruct:casting_table",
            "cast": {
                "tag": `tconstruct:casts/single_use/rod`
            },
            "cast_consumed": true,
            "fluid": {
                "tag": `c:molten_${e}`,
                "amount": 45
            },
            "result": { "tag": `c:rods/${e}` },
            "cooling_time": 1
        }).id(`kubejs:smeltery/casting/metal/${e}/rod_sand_cast`)
    })
    wireMats.forEach(e => {
        custom({
            "type": "tconstruct:casting_table",
            "cast": {
                "tag": "tconstruct:casts/multi_use/wire"
            },
            "fluid": {
                "tag": `c:molten_${e}`,
                "amount": 45
            },
            "result": { "tag": `c:wires/${e}` },
            "cooling_time": 1
        }).id(`kubejs:smeltery/casting/metal/${e}/wire_gold_cast`)

        custom({
            "type": "tconstruct:casting_table",
            "cast": {
                "tag": `tconstruct:casts/single_use/wire`
            },
            "cast_consumed": true,
            "fluid": {
                "tag": `c:molten_${e}`,
                "amount": 45
            },
            "result": { "tag": `c:wires/${e}` },
            "cooling_time": 1
        }).id(`kubejs:smeltery/casting/metal/${e}/wire_sand_cast`)
    })

    // A2: Alloys in NC melter
    let alloys = ["steel", "bronze", "constantan", "invar", "brass", "electrum"]
    alloys.forEach(metal => {
        let fluid = "tconstruct:molten_" + metal
        let dustTag = "#c:dusts/" + metal
        let ingotTag = "#c:ingots/" + metal
        // dust melting
        // restored original: event.remove({ type: "nuclearcraft:melter", input: dustTag })
        custom({
            "type": "nuclearcraft:melter",
            "input": [
                {
                    "tag": dustTag.slice(1)
                }
            ],
            "outputFluids": [
                {
                    "amount": 30,
                    "fluid": fluid
                }
            ],
            "powerModifier": 1.0,
            "radiation": 1.0,
            "timeModifier": 1.0
        })
        // ingot melting
        // restored original: event.remove({ type: "nuclearcraft:melter", input: ingotTag })
        custom({
            "type": "nuclearcraft:melter",
            "input": [
                {
                    "tag": ingotTag.slice(1)
                }
            ],
            "outputFluids": [
                {
                    "amount": 90,
                    "fluid": fluid
                }
            ],
            "powerModifier": 1.0,
            "radiation": 1.0,
            "timeModifier": 1.0
        })
    })
    // other alloys mostly unified in datapack: tfmg, createbigcannons
    // event.remove({type: "tfmg:casting"})// only works for steel, and fluid costs are both incorrect and hardcoded
    // event.remove({output: "tfmg:casting_basin"})
    // event.remove({output: "tfmg:casting_spout"})
    // event.remove({output: "tfmg:block_mold"})
    // event.remove({output: "tfmg:ingot_mold"})

    // //A2: ancient debris/netherite tweaks
    // configuring jaopca materials in kubejs because i'm a deranged maniac
    event.remove({ output: "jaopca:create_crushed.netherite_scrap" })
    event.remove({ output: "jaopca:dusts.netherite_scrap" })
    event.remove({ input: "jaopca:create_crushed.netherite_scrap" })
    event.remove({ input: "jaopca:dusts.netherite_scrap" })
    // delete jaopca "molten netherite scrap"
    event.remove({ id: /^jaopca:.*molten.*netherite_scrap$/ })

    // processing debris
    // blasting/smelting: 1 scrap
    // milling/grinding: 2 scrap
    event.recipes.create.milling(Item.of("minecraft:netherite_scrap", 2), "minecraft:ancient_debris")
    // crushing: 2 scrap + 50% chance of 3 + exp + gold byproduct
    event.recipes.create.crushing([Item.of("minecraft:netherite_scrap", 2), CreateItem.of(Item.of("minecraft:netherite_scrap", 1), 0.5), experience, CreateItem.of("minecraft:gold_nugget", 0.5)], "minecraft:ancient_debris")
    // pulverizing: 3 scrap + gold byproduct
    if (hasThermal) thermalRecipes.pulverizer([Item.of("minecraft:netherite_scrap").withChance(3.0), Item.of("minecraft:gold_nugget").withChance(0.2)], "minecraft:ancient_debris", 0.2)
    // melting: 2.66 scrap or 2 scrap + byproducts
    custom({
        "type": "tconstruct:ore_melting",
        "ingredient": {
            "tag": "c:ores/netherite_scrap"
        },
        "result": {
            "fluid": "tconstruct:molten_debris",
            "amount": 180
        },
        "temperature": 1175,
        "time": 143,
        "rate": "metal",
        "byproducts": [
            {
                "fluid": "tconstruct:molten_diamond",
                "amount": 75// actually 25mb
            },
            {
                "fluid": "tconstruct:molten_gold",
                "amount": 90// actually 30mb
            }
        ]
    })
    custom({
        "type": "nuclearcraft:melter",
        "input": [
            {
                "tag": "c:ores/netherite_scrap"
            }
        ],
        "outputFluids": [
            {
                "amount": 240,
                "fluid": "tconstruct:molten_debris"
            }
        ],
        "powerModifier": 2.0,
        "radiation": 1.0,
        "timeModifier": 4.0
    })
    custom({
        "type": "embers:melting",
        "bonus": {
            "amount": 30,
            "fluid": "tconstruct:molten_gold"
        },
        "input": {
            "tag": "c:ores/netherite_scrap"
        },
        "output": {
            "amount": 180,
            "fluid": "tconstruct:molten_debris"
        }
    })

    // processing storage blocks
    // block from casting basin
    custom({
        "type": "tconstruct:casting_basin",
        "cooling_time": 221,
        "fluid": {
            "amount": 810,
            "tag": "c:molten_debris"
        },
        "result": {
            "tag": "c:storage_blocks/netherite_scrap"
        }
    })
    // molten from block
    custom({
        "type": "tconstruct:melting",
        "ingredient": {
            "tag": "c:storage_blocks/netherite_scrap"
        },
        "result": {
            "amount": 810,
            "fluid": "tconstruct:molten_debris"
        },
        "temperature": 1175,
        "time": 221
    })
    custom({
        "type": "embers:melting",
        "input": {
            "tag": "c:storage_blocks/netherite_scrap"
        },
        "output": {
            "amount": 810,
            "fluid": "tconstruct:molten_debris"
        }
    })

    // processing nuggets
    // molten from nugget
    custom({
        "type": "embers:melting",
        "input": {
            "tag": "c:nuggets/netherite_scrap"
        },
        "output": {
            "amount": 10,
            "fluid": "tconstruct:molten_debris"
        }
    })
    // nugget from molten
    custom({
        "type": "embers:stamping",
        "fluid": {
            "amount": 10,
            "fluid": "tconstruct:molten_debris"
        },
        "output": {
            "tag": "c:nuggets/netherite_scrap"
        },
        "stamp": {
            "item": "embers:nugget_stamp"
        }
    })

    // processing scrap
    // molten from scrap
    custom({
        "type": "embers:melting",
        "input": {
            "tag": "c:ingots/netherite_scrap"
        },
        "output": {
            "amount": 90,
            "fluid": "tconstruct:molten_debris"
        }
    })
    // scrap from molten
    custom({
        "type": "embers:stamping",
        "fluid": {
            "amount": 90,
            "fluid": "tconstruct:molten_debris"
        },
        "output": {
            "tag": "c:ingots/netherite_scrap"
        },
        "stamp": {
            "item": "embers:ingot_stamp"
        }
    })

    // jaopca/embers melter output unification
    let offendingMetals = ["zinc", "platinum", "uranium", "brass", "constantan", "invar"]
    offendingMetals.forEach(metal => {
        let idRegex = new RegExp("jaopca:embers.*to_molten\." + metal + "$")
        // restored original: event.remove({ id: idRegex })
    })

    // casting recipes for molten NC metals and kubejs:molten_anthralite
    let ncMetals = ["lithium", "thorium", "magnesium", "boron", "anthralite"]
    let recipeMap = new Map([
        ["nugget", 10],
        ["ingot", 90],
        ["plate", 90]
    ])

    ncMetals.forEach(metal => {
        function ncCast(value, key, map) {
            if (!(metal == "anthralite" && key == "plate")) {// doesn't exist
                custom({
                    "type": "tconstruct:casting_table",
                    "cast": {
                        "tag": "tconstruct:casts/multi_use/" + key
                    },
                    "fluid": {
                        "tag": "c:molten_" + metal,
                        "amount": value
                    },
                    "result": { "tag": "c:" + key + "s/" + metal },
                    "cooling_time": 1
                }).id("kubejs:smeltery/casting/metal/" + metal + "/" + key + "_gold_cast")
                custom({
                    "type": "tconstruct:casting_table",
                    "cast": {
                        "tag": "tconstruct:casts/single_use/" + key
                    },
                    "fluid": {
                        "tag": "c:molten_" + metal,
                        "amount": value
                    },
                    "result": { "tag": "c:" + key + "s/" + metal },
                    "cooling_time": 1
                }).id("kubejs:smeltery/casting/metal/" + metal + "/" + key + "_sand_cast")
            }
        }
        recipeMap.forEach(ncCast)
        custom({
            "type": "tconstruct:casting_basin",
            "cooling_time": 221,
            "fluid": {
                "amount": 810,
                "tag": "c:molten_" + metal
            },
            "result": {
                "tag": "c:storage_blocks/" + metal
            }
        })
    })
})
