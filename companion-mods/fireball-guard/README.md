# Fireball Guard

Thaumaturge 1.1.0 calls CultSpells.cast from EntityCultistRangerCaptain.performRangedAttack.
Its volley submits three vanilla SmallFireballs with the shooter as owner, normalized
aim and the same X/Z as the shooter. There is no outstanding-shot check. If shots
remain near their shooter, Projectile.checkLeftOwner repeatedly queries the crowded
section. Nonzero velocity should move them in AbstractHurtingProjectile.tick.
The exact reason movement stalled in the live pack remains unknown.

Limit loaded vanilla small fireballs to 24 per owner across dimensions. Reject
excess on join, before their first tick, including chunk loads. This leaves
eight volleys available but can suppress further shots until some unload or die.
Ownerless shots are exempt. The UUID field is needed because an owner may not
yet be available during load. No world or chunk queries are needed.

## Verification

Use Java 21 and ./gradlew build. Copy build/libs/fireball-guard-1.0.0.jar to
.pakku/overrides/mods at the repository root. For an isolated development server
with the Minecraft EULA accepted in run/eula.txt, use ./gradlew -Psmoke runServer
and check for PASS. The probe creates 1024 stationary NBT-restored shots through
the legacy chunk-load path, checks fresh admission and removal, and stops the
server. Use a disposable world. This does not exercise region-file I/O.
