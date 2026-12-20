# Walker Sable Compatibility 1.0.0

This package admits the existing Walker Convoys 0.1.1 and Walker Pistons 0.2.2
builds with Sable 2.0.7. Their original dependency ranges exclude 2.0.7, so
NeoForge rejects them before ordinary compatibility mods can initialize.

The package has two parts:

- Metadata-only patched addon jars, with their Sable dependency set to exactly
  `[2.0.7]`. No addon class, asset, registry ID, or saved-data format changes.
- `walkersablecompat-1.0.0.jar`, declaring the exact supported trio and reporting
  it in the startup log. It intentionally adds no speculative runtime mixins.

All 39 Convoys and 25 Pistons direct Sable member references resolve against
2.0.7. Runtime evidence and its limits are recorded under `testing/ip-sable-compat`.
Do not widen the version bounds without rerunning the compatibility tests.

## Rebuild

Build the companion with Java 21:

```sh
./gradlew --no-daemon build
```

Retrieve the original addon jars from the parent revision (Git LFS required),
then generate the patched jars in a separate directory:

```sh
python3 patch-addons.py /path/to/original-jars /path/to/patched-jars
```

The patcher checks exact input SHA-256 hashes and verifies that only
`META-INF/neoforge.mods.toml` changed. Addon licenses remain their original
licenses; the companion source is MIT. Install all three resulting jars and
Sable 2.0.7 on clients and servers. Remove the old addon jars. No `fml.toml`
overrides are required; the pack updater can replace these jars even when a
user has local configuration changes.

## Bits n Tracks follow-up (not enabled in the active pack)

Sable 2.0.7 replaced `hasCollision` with `sweep` and `shouldStopStepUp`.
Bits n Tracks CE alpha.70 still injects into the removed method and requires two
successful injections, so entity movement fails after startup. The replacement
class under `src/bitsCompat` targets all three current collision-shape call sites
and requires **three** successful injections. It retains the displaced-cogwheel
hook and the original collision-shape logic; it does not disable collision or
weaken the injection requirement.

This class is GPL-3.0-only, adapted from
[upstream source](https://github.com/Atmerek/bits-n-tracks-ce/tree/75843e9961892c1fd26fe6f574f83c2f0ca311c4).
See `LICENSE-bits-n-tracks`. The optional `patchedBitsJar` Gradle task takes
`-PbitsTestJar`, `-PbitsBobsTestJar`, `-PcreateTestJar` and `-PsableTestJar`
absolute paths. It checks the original Bits n Tracks jar hash and preserves all
archive entry contents except the replacement mixin class. The generated addon
remains GPL-3.0-only and separate from the MIT compatibility admission mod.
