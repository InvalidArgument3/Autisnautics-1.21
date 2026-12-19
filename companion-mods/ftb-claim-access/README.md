# FTB Claim Access

The FTB Teams panel has an **Allow allies in my claims** control for the signed-in player's main Open Parties and Claims (OPAC) config. Off selects Party (`P`). On selects Allies (`A`), which includes party members. Full Access covers placing and breaking blocks, opening containers, and using items in claims that use this config. A subclaim with its own Full Access setting keeps that setting.

The control sends OPAC's native Full Access update and displays the value synced back by OPAC. Locked settings and other group choices stay read-only in FTB Teams. If OPAC uses a player's config for shared party claims, the shortcut is read-only for that player.

## Build

Use Java 21. Run `./gradlew build` from this directory, or `gradlew.bat build` on Windows. To build with the pack's installed OPAC jar, pass `-PopacJar=<absolute path to the jar>`. The output is `build/libs/ftb-claim-access-1.0.1.jar`.

## Workstation test

1. Put the jar in the test **client's** `mods` folder with FTB Teams 2101.1.12, FTB Library 2101.1.39 or newer in the 2101.1.x line (the pack's 2101.1.41 qualifies), and OPAC 0.33.0. Use a disposable world with the branch's OPAC server config (`primaryPartySystem = "ftb_teams"`, `partyOwnedClaims = false`). Start with a clean default player config. A world that ran the previous override can have its own copy under `serverconfig/openpartiesandclaims-default-player-config.toml`.
2. Use non-operator accounts to set up an owner, a teammate, an FTB ally, and an unaffiliated player. Claim an ordinary chunk as the owner. Open FTB Teams from its sidebar button or keybind. Check that the footer reads **Off (party only)** and its tooltip explains Full Access. Verify that the teammate has access and the ally and unaffiliated player are blocked.
3. Turn the control on as the owner. Check that the footer updates to **On (party + allies)** and OPAC **My Player Config → Full Access** reads **Allies**. Check that the ally can place and break a block, open a chest, and use a protected item, while the unaffiliated player is still blocked. Check that a different owner's claim and a subclaim with an explicit Full Access override keep their own settings.
4. Reopen the panel and reconnect to verify persistence. Turn the setting off and verify that ally access is revoked and teammate access continues. Repeat the opt-in as a regular team member with a separate personal claim to verify that FTB team leadership is unnecessary.
5. Set Full Access to **Nobody** or a custom group in OPAC. Verify that the FTB footer reads **Custom** and a click leaves the value alone. In another disposable world, remove `claims.protection.exceptions.fullAccess` from OPAC's player-configurable options before launch. Verify that the FTB footer shows the locked value and leaves it alone.
