#!/usr/bin/env python3
"""Automated NeoOrigins & pack regression suite via ~/bin/autis-test dev_bridge (#34).

Run on THEWORKSTATIONTM while Autisnautics 1.21 is loaded in a singleplayer world:
    python3 testing/test-origins.py
Exits 0 if all checks pass, 1 on any failure.
"""
import json
import os
import subprocess
import sys
import time

BRIDGE = os.path.expanduser("~/bin/autis-test")
ORIGINS = [
    "accursed_one", "alchemist", "angel", "autist", "blobbian",
    "cactoid", "clockwork", "daemon", "duckborn", "haniwa",
    "hedgehog", "khajiit", "rat", "snail",
]

failures = []
passed = 0


def call(side, payload, timeout=45):
    raw = subprocess.check_output(
        [BRIDGE, side, json.dumps(payload), str(timeout)],
        text=True,
        stderr=subprocess.STDOUT,
    )
    return json.loads(raw)


def srv_cmd(command, timeout=45):
    return call("server", {"cmd": "command", "command": command}, timeout)


def check(name, cond, detail=""):
    global passed
    if cond:
        passed += 1
        print(f"[PASS] {name}" + (f" ({detail})" if detail else ""))
    else:
        failures.append((name, detail))
        print(f"[FAIL] {name}" + (f" :: {detail}" if detail else ""))


def set_origin(player, origin_short):
    full = f"autisorigins:{origin_short}"
    srv_cmd(f"origin set {player} neoorigins:origin {full}")
    time.sleep(0.8)
    return call("server", {"cmd": "inspectPlayer"})


def main():
    # Ensure alive, dry stone platform at y=200, clear weather/effects
    c = call("client", {"cmd": "ping"}, 30)
    if c.get("screen") and "DeathScreen" in c["screen"]:
        call("client", {"cmd": "respawn"}, 15)
        time.sleep(1.5)
    call("client", {"cmd": "pauseOnLostFocus", "value": False}, 15)
    call("client", {"cmd": "closeScreen"}, 15)

    p = call("server", {"cmd": "inspectPlayer"}, 25)
    player = p["name"]
    print(f"Testing against player: {player}")

    # Build a dry test platform in the sky (y=200) and a leaf patch (y=201) nearby
    srv_cmd(f"gamemode survival {player}")
    srv_cmd(f"fill -3 199 -3 3 199 3 minecraft:stone")
    srv_cmd(f"fill -3 200 -3 3 210 3 minecraft:air")
    srv_cmd(f"fill 10 198 10 14 198 14 minecraft:stone")
    srv_cmd(f"fill 10 199 10 14 200 14 minecraft:oak_leaves[persistent=true]")
    srv_cmd(f"fill 10 201 10 14 205 14 minecraft:air")
    srv_cmd(f"effect clear {player}")
    srv_cmd(f"clear {player}")
    srv_cmd(f"tp {player} 0.5 200.5 0.5")
    srv_cmd(f"effect give {player} minecraft:instant_health 1 10 true")
    srv_cmd(f"effect give {player} minecraft:saturation 1 10 true")
    time.sleep(1.0)

    # 1. Layer assignment & once-ever starting items across ALL 14 origins (#45, #53)
    EXPECTED_STARTING_ITEMS = {
        "accursed_one": {},
        "alchemist": {"alexscaves:purple_soda_bottle": 1, "createbigcannons:gas_mask": 1},
        "angel": {"supplementaries:candy": 1},
        "autist": {"stellaris:small_red_can": 1},
        "blobbian": {"alexscaves:gelatin_green": 1},
        "cactoid": {"farmersdelight:hamburger": 1},
        "clockwork": {},
        "daemon": None,  # youkaishomecoming:americano absent in 1.21.1; still verify no dupe
        "duckborn": {"alexscaves:gingerbread_crumbs": 1},
        "haniwa": {"youkaisfeasts:onigili": 1},
        "hedgehog": {"brewinandchewin:pizza_slice": 1},
        "khajiit": {"minecraft:sugar": 1},
        "rat": {"brewinandchewin:flaxen_cheese_wedge": 1},
        "snail": {"minecraft:fishing_rod": 1},
    }
    # Start from a clean origin & reset starting-item grant state so every origin is tested fresh
    set_origin(player, "clockwork")
    call("server", {"cmd": "resetOriginStarting"})
    for orig in ORIGINS:
        srv_cmd(f"clear {player}")
        srv_cmd(f"effect clear {player}")
        st = set_origin(player, orig)
        check(
            f"origin:{orig} assigned",
            st.get("origin") == f"autisorigins:{orig}" and st.get("hadAllOrigins"),
            f"origin={st.get('origin')} hadAll={st.get('hadAllOrigins')}",
        )
        inv_before = dict(st.get("inventory", {}))
        expected_inv = EXPECTED_STARTING_ITEMS[orig]
        if expected_inv is not None:
            check(
                f"origin:{orig} grants expected starting item(s) on first pick (#53)",
                inv_before == expected_inv,
                f"expected={expected_inv} got={inv_before}",
            )
        sim_login = call("server", {"cmd": "simulateOriginLogin"})
        time.sleep(0.4)
        st2 = call("server", {"cmd": "inspectPlayer"})
        inv_after_login = dict(st2.get("inventory", {}))
        check(
            f"origin:{orig} no login item dupe (#45/#53)",
            sim_login.get("ok") and sim_login.get("powersFired", 0) > 0 and inv_before == inv_after_login,
            f"sim={sim_login} before={inv_before} after={inv_after_login}",
        )
        sim_reload = call("server", {"cmd": "simulateOriginReload"})
        time.sleep(0.4)
        st3 = call("server", {"cmd": "inspectPlayer"})
        inv_after_reload = dict(st3.get("inventory", {}))
        check(
            f"origin:{orig} no reload/pack-update item dupe (#53)",
            sim_reload.get("ok") and sim_reload.get("powersReloaded", 0) > 0 and inv_before == inv_after_reload,
            f"sim={sim_reload} before={inv_before} after={inv_after_reload}",
        )
    # Re-picking previously owned origins must NOT grant starting items a second time (#53)
    for repick_orig in ("blobbian", "cactoid", "alchemist"):
        set_origin(player, "clockwork")
        srv_cmd(f"clear {player}")
        st_re = set_origin(player, repick_orig)
        check(
            f"origin:{repick_orig} once-ever persists across re-pick (#53)",
            dict(st_re.get("inventory", {})) == {},
            f"inv={st_re.get('inventory')}",
        )

    # 2. Angel (#36): 30% less health (14 HP = 7 hearts), scale 0.55, orphan *_key0_* cleanup
    st = set_origin(player, "angel")
    check("angel maxHealth == 14 (#36)", st["maxHealth"] == 14, f"maxHealth={st['maxHealth']} mods={st['maxHealthModifiers']}")
    check("angel scale ~= 0.55", abs((st["scale"] or 0) - 0.55) < 0.05, f"scale={st['scale']}")
    inj = call("server", {"cmd": "injectOrphanMod"})
    check("orphan miniature_key0 temporarily drops maxHealth to 8", inj["maxHealthAfterInject"] == 8, str(inj))
    time.sleep(1.5)
    st_clean = call("server", {"cmd": "inspectPlayer"})
    check("orphan miniature_key0 stripped automatically back to 14 (#36)", st_clean["maxHealth"] == 14, f"maxHealth={st_clean['maxHealth']} mods={st_clean['maxHealthModifiers']}")

    # 3. Rat (#47): half health (10 HP), inchling scale 0.25 + one-time Pehkui reset
    st = set_origin(player, "rat")
    check("rat maxHealth == 10", st["maxHealth"] == 10, f"maxHealth={st['maxHealth']}")
    check("rat scale ~= 0.25 (#47 inchling size)", abs((st["scale"] or 0) - 0.25) < 0.02, f"scale={st['scale']}")
    srv_cmd(f"scale set pehkui:height 0.5 {player}")
    srv_cmd(f"tag {player} remove autis_pehkui_reset_v1")
    time.sleep(1.5)
    st_pk = call("server", {"cmd": "inspectPlayer"})
    check(
        "legacy Pehkui scale auto-reset once (#47)",
        abs((st_pk.get("pehkuiHeight") or 0) - 1.0) < 0.02 and "autis_pehkui_reset_v1" in st_pk.get("tags", []),
        f"pehkuiHeight={st_pk.get('pehkuiHeight')} tags={st_pk.get('tags')}",
    )

    # 4. Alchemist (#38): spawns with gas mask + soda, debuffs when mask unequipped
    srv_cmd(f"clear {player}")
    srv_cmd(f"effect clear {player}")
    call("server", {"cmd": "resetOriginStarting"})
    st = set_origin(player, "alchemist")
    inv = st.get("inventory", {})
    check(
        "alchemist spawns with gas_mask & soda (#38)",
        inv.get("createbigcannons:gas_mask", 0) == 1 and inv.get("alexscaves:purple_soda_bottle", 0) == 1,
        f"inv={inv}",
    )
    time.sleep(1.0)
    st = call("server", {"cmd": "inspectPlayer"})
    eff_ids = {e["id"] for e in st["effects"]}
    check("alchemist empty_mask applies weakness without mask", "minecraft:weakness" in eff_ids, f"effects={eff_ids}")

    # 5. Cactoid (#45, #46): starting burger once, bush immunities
    srv_cmd(f"clear {player}")
    srv_cmd(f"effect clear {player}")
    call("server", {"cmd": "resetOriginStarting"})
    st = set_origin(player, "cactoid")
    check("cactoid spawns with 1 hamburger", st["inventory"].get("farmersdelight:hamburger", 0) == 1, f"inv={st['inventory']}")
    sim_cact = call("server", {"cmd": "simulateOriginLogin"})
    time.sleep(0.5)
    st = call("server", {"cmd": "inspectPlayer"})
    check(
        "cactoid hamburger NOT duped on login (#45)",
        sim_cact.get("ok") and st["inventory"].get("farmersdelight:hamburger", 0) == 1,
        f"sim={sim_cact} inv={st['inventory']}",
    )
    for dt in [
        "minecraft:cactus",
        "minecraft:sweet_berry_bush",
        "ars_nouveau:sourceberry_bush",
        "undergarden:blisterberry_bush",
        "yungscavebiomes:prickly_vines",
    ]:
        res = call("server", {"cmd": "testDamage", "damageType": dt, "amount": 2.0})
        check(
            f"cactoid immune to {dt} (#46)",
            res.get("ok") and (not res["hurt"]) and res["healthBefore"] == res["healthAfter"],
            str(res),
        )
    # #40: eating rotten flesh produces gunpowder and clears Hunger
    srv_cmd(f"effect clear {player}")
    gp_before = st["inventory"].get("minecraft:gunpowder", 0)
    call("server", {"cmd": "testEatRottenFlesh"})
    time.sleep(0.6)
    st_rf = call("server", {"cmd": "inspectPlayer"})
    gp_after = st_rf["inventory"].get("minecraft:gunpowder", 0)
    rf_effs = {e["id"] for e in st_rf["effects"]}
    check(
        "cactoid eating rotten_flesh grants gunpowder & clears Hunger (#40)",
        gp_after == gp_before + 1 and "minecraft:hunger" not in rf_effs,
        f"gunpowder {gp_before}->{gp_after} effects={rf_effs}",
    )

    # 6. Duckborn (#33): slow_falling on server & client, 0 fall damage from 20-block drop
    srv_cmd(f"effect clear {player}")
    srv_cmd(f"effect give {player} minecraft:instant_health 1 10 true")
    st = set_origin(player, "duckborn")
    time.sleep(1.0)
    st = call("server", {"cmd": "inspectPlayer"})
    ce = call("client", {"cmd": "clientEffects"})
    s_effs = {e["id"] for e in st["effects"]}
    c_effs = {e["id"] for e in ce["effects"]}
    check("duckborn server has slow_falling (#33)", "minecraft:slow_falling" in s_effs, f"server={s_effs}")
    check("duckborn client has slow_falling (#33)", "minecraft:slow_falling" in c_effs, f"client={c_effs}")
    srv_cmd(f"tp {player} 0.5 215.0 0.5")
    time.sleep(0.6)
    mid = call("client", {"cmd": "clientEffects"})
    check("duckborn drifting slowly in air", mid["y"] > 201.0 and mid["vy"] > -0.35, f"y={mid['y']:.2f} vy={mid['vy']:.3f}")
    # Wait until landed (max 15s)
    for _ in range(30):
        time.sleep(0.5)
        ce2 = call("client", {"cmd": "clientEffects"})
        if ce2["onGround"]:
            break
    landed = call("server", {"cmd": "inspectPlayer"})
    check("duckborn takes 0 fall damage on landing (#33)", landed["health"] == landed["maxHealth"], f"hp={landed['health']}/{landed['maxHealth']} y={landed['y']:.2f}")

    # 7. Khajiit (#39): 8 hearts (16 HP), base jump +25%, Skill 1 (F6) night vision, Skill 2 (F7) super jump launch
    srv_cmd(f"effect clear {player}")
    srv_cmd(f"tp {player} 0.5 200.5 0.5")
    st = set_origin(player, "khajiit")
    check("khajiit maxHealth == 16", st["maxHealth"] == 16, f"maxHealth={st['maxHealth']}")
    check("khajiit base jumpStrength > 0.5", (st["jumpStrength"] or 0) > 0.5, f"jump={st['jumpStrength']}")
    ap = st.get("activePowers", [])
    check(
        "khajiit Skill 1=eye_of_night, Skill 2=sprint_jump_pounce (#39)",
        len(ap) >= 2 and ap[0] == "autisorigins:eye_of_night" and "sprint_jump" in ap[1],
        f"activePowers={ap}",
    )
    # Trigger Skill 1 (slot 0 = F6 -> Eye of Night toggle)
    call("client", {"cmd": "activateOriginSlot", "slot": 0})
    time.sleep(0.8)
    st_nv = call("server", {"cmd": "inspectPlayer"})
    check("khajiit Skill 1 toggles night_vision", "minecraft:night_vision" in {e["id"] for e in st_nv["effects"]}, f"effects={st_nv['effects']}")
    # Trigger Skill 2 (slot 1 = F7 -> Pounce launch)
    call("client", {"cmd": "activateOriginSlot", "slot": 1})
    time.sleep(0.25)
    st_jmp = call("server", {"cmd": "inspectPlayer"})
    check("khajiit Skill 2 / F7 launches upward (#39)", st_jmp["y"] > 201.0 or st_jmp["vy"] > 0.3, f"y={st_jmp['y']:.2f} vy={st_jmp['vy']:.3f}")
    time.sleep(1.5)

    # 8. Hedgehog: 7 hearts (14 HP), Skill 1 (slot 0 = F6) spin_jump launch
    srv_cmd(f"tp {player} 0.5 200.5 0.5")
    st = set_origin(player, "hedgehog")
    check("hedgehog maxHealth == 14", st["maxHealth"] == 14, f"maxHealth={st['maxHealth']}")
    call("client", {"cmd": "activateOriginSlot", "slot": 0})
    time.sleep(0.25)
    st_hj = call("server", {"cmd": "inspectPlayer"})
    check("hedgehog Skill 1 spin_jump launches upward", st_hj["y"] > 201.0 or st_hj["vy"] > 0.4, f"y={st_hj['y']:.2f} vy={st_hj['vy']:.3f}")
    time.sleep(1.5)

    # 9. Daemon: 8 hearts (16 HP)
    st = set_origin(player, "daemon")
    check("daemon maxHealth == 16", st["maxHealth"] == 16, f"maxHealth={st['maxHealth']}")

    # 9b. Blobbian (#49): blocks direct XP & loose orbs, allows crunchy XP snacks (experience_nugget)
    set_origin(player, "blobbian")
    srv_cmd(f"xp set {player} 0 points")
    srv_cmd(f"xp set {player} 0 levels")
    srv_cmd("kill @e[type=minecraft:experience_orb]")
    time.sleep(0.3)
    xp_base = call("server", {"cmd": "inspectPlayer"})["totalExperience"]
    res_dir = call("server", {"cmd": "testBlobbianXp", "mode": "direct"})
    check("blobbian blocks direct XP gain (#49)", res_dir["totalExperience"] == xp_base, f"base={xp_base} after={res_dir}")
    call("server", {"cmd": "testBlobbianXp", "mode": "orb"})
    time.sleep(0.7)
    st_orb = call("server", {"cmd": "inspectPlayer"})
    check("blobbian ignores loose XP orbs (#49)", st_orb["totalExperience"] == xp_base, f"base={xp_base} after={st_orb['totalExperience']}")
    srv_cmd("kill @e[type=minecraft:experience_orb]")
    call("server", {"cmd": "testBlobbianXp", "mode": "nugget"})
    time.sleep(0.8)
    st_nug = call("server", {"cmd": "inspectPlayer"})
    check("blobbian gains XP from create:experience_nugget (#49)", st_nug["totalExperience"] > xp_base, f"base={xp_base} xp={st_nug['totalExperience']} lvl={st_nug['experienceLevel']}")
    # Non-Blobbian still gains direct XP normally
    set_origin(player, "autist")
    srv_cmd(f"xp set {player} 0 points")
    srv_cmd(f"xp set {player} 0 levels")
    xp_aut_base = call("server", {"cmd": "inspectPlayer"})["totalExperience"]
    res_aut = call("server", {"cmd": "testBlobbianXp", "mode": "direct"})
    check("non-blobbian still gains direct XP normally (#49)", res_aut["totalExperience"] >= xp_aut_base + 25, f"base={xp_aut_base} after={res_aut}")

    # 10. Pack regression: #35 Charcoal block recipe & fuel & chisel tag
    ch = call("server", {"cmd": "checkCharcoal"})
    check("chisel:charcoal/raw recipe removed (#35)", not ch["chiselRawRecipePresent"], str(ch))
    check("quark charcoal block recipe present (#35)", ch["quarkCharcoalRecipePresent"], str(ch))
    check("quark:charcoal_block accepted as Harness fuel (#35)", ch["quarkCharcoalIsHarnessFuel"], str(ch))
    check("quark:charcoal_block in chisel:carving/charcoal (#35)", ch["quarkCharcoalInChiselTag"], str(ch))
    check(
        "unheated Melter + Mixer molten brass recipe registered",
        ch.get("brassUnheatedPresent") and (not ch.get("brassHeatedPresent")) and ch.get("brassRequiredHeat") == "NONE",
        str(ch),
    )

    # 11. Pack regression: #43 Harness Climbing Mode + PassableFoliage leaf impact
    set_origin(player, "autist")
    srv_cmd(f"effect clear {player}")
    srv_cmd(f"effect give {player} minecraft:instant_health 1 10 true")
    srv_cmd(f"item replace entity {player} armor.chest with adventurers_harness:iron_harness")
    srv_cmd(f"give {player} quark:charcoal_block 4")
    # Put player inside oak leaves at (12, 199, 12) and test fall damage with climbing ON vs OFF
    srv_cmd(f"tp {player} 12.5 199.2 12.5")
    time.sleep(0.6)
    res_on = call("server", {"cmd": "testHarnessLeafFall", "enableClimb": True})
    check(
        "harness climbing ON cancels PassableFoliage leaf fall damage (#43)",
        res_on["climbOn"] and res_on["healthBefore"] == res_on["healthAfter"],
        str(res_on),
    )
    res_off = call("server", {"cmd": "testHarnessLeafFall", "enableClimb": False})
    check(
        "harness climbing OFF still allows normal leaf fall damage (#43)",
        (not res_off["climbOn"]) and res_off["healthAfter"] < res_off["healthBefore"],
        str(res_off),
    )

    # 12. Ponder compile audit (#44)
    pa = call("client", {"cmd": "ponderAuditAll"}, 30)
    check("all registered Ponder items compile cleanly (#44)", pa["ok"] and pa["failureCount"] == 0, f"checked={pa.get('checked')} failures={pa.get('failureCount')}")

    # 13. Ore retrogen (Lead & Gold in existing Overworld chunks)
    rt0 = call("server", {"cmd": "testRetrogen", "cx": 2, "cz": 2, "force": False, "scan": False})
    check(
        "ore retrogen ran automatically on loaded existing chunks with 0 errors",
        rt0["ok"] and rt0["statsAfter"]["errors"] == 0 and rt0["statsAfter"]["doneCount"] > 0,
        str(rt0["statsAfter"]),
    )
    # Build a clean stone column in chunk (2,2) across B3 (205..349, guaranteed >=3 veins: lead_3, tin_3, gold_3), force retrogen, scan
    srv_cmd("fill 32 205 32 47 277 47 minecraft:stone")
    srv_cmd("fill 32 278 32 47 349 47 minecraft:stone")
    rt1 = call("server", {"cmd": "testRetrogen", "cx": 2, "cz": 2, "force": True, "scan": True, "minY": 205, "maxY": 349})
    # Clean up test stone column
    srv_cmd("fill 32 205 32 47 277 47 minecraft:air")
    srv_cmd("fill 32 278 32 47 349 47 minecraft:air")
    check(
        "ore retrogen places Lead/Tin/Silver/Gold veins into existing stone chunk via native PlacedFeatures",
        rt1["ok"] and rt1["isDone"] and (rt1["leadCount"] + rt1["goldCount"] + rt1.get("tinCount", 0) + rt1.get("silverCount", 0)) > 0 and rt1["statsAfter"]["errors"] == 0,
        f"lead={rt1.get('leadCount')} tin={rt1.get('tinCount')} silver={rt1.get('silverCount')} gold={rt1.get('goldCount')} forceRes={rt1.get('forceRes')} stats={rt1.get('statsAfter')}",
    )
    op = call("server", {"cmd": "checkOreProgression"})
    check(
        "Overworld enables Lead & Tin while keeping Uranium gated to Infernal Cross",
        op["ok"] and op["owHasLead"] and op["owHasTin"] and (not op["owHasUranium"]),
        str(op),
    )
    check(
        "Infernal Cross NC ores restored from no_op to minecraft:ore across all biomes",
        op["ok"] and op["ncUraniumType"] == "minecraft:ore" and op["ncBoronType"] == "minecraft:ore" and op["icBasaltHasUranium"] and op["icForlornHasUranium"],
        str(op),
    )

    # Restore creative & clean origin
    srv_cmd(f"gamemode creative {player}")
    srv_cmd(f"effect give {player} minecraft:instant_health 1 10 true")
    print(f"\n=== SUMMARY: {passed} passed, {len(failures)} failed ===")
    if failures:
        for n, d in failures:
            print(f"  FAILED: {n} -> {d}")
        sys.exit(1)


if __name__ == "__main__":
    main()
