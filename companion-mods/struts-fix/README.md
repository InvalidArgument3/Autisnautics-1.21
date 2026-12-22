# Struts Tick CME Fix

Minimal NeoForge 1.21.1 `lowcodefml` mixin companion mod fixing
`ConcurrentModificationException` and stale-connection retention in
`struts@1.3.1` (`com.cake.struts.content.block.StrutBlockEntity#tick()V`).

Matches upstream [cakeGit/StrutYourStuff PR #8](https://github.com/cakeGit/StrutYourStuff/pull/8)
(upstream [issue #9](https://github.com/cakeGit/StrutYourStuff/issues/9)).
Autisnautics issues: #331, #333, #334.

## Root Cause

In `struts-1.3.1.jar`, `StrutBlockEntity.tick()` (lines 66-81) has two bugs:

1. **ConcurrentModificationException:** It iterates directly over the live
   `HashSet` field `this.connections` and calls `this.removeConnection(other)`,
   which mutates `this.connections` mid-iteration. Whenever another connection
   remains after the removed entry in `HashSet` order, the next
   `Iterator.next()` throws `ConcurrentModificationException`.
2. **Early return skips remaining entries:** When a valid peer connection is
   found, line 74 executes `return;` instead of `continue;`, leaving any
   remaining stale connections unpruned and skipping `this.removeIfEmpty()`.

## Fix

- `StrutBlockEntityMixin` cancels `StrutBlockEntity.tick()V` at `HEAD` and
  runs the fixed body:
  - Snapshots `this.connections` with `List.copyOf(this.connections)` before
    iterating.
  - Uses `continue;` instead of `return;` when a peer points back.
- Pinned to `struts` `[1.3.1,1.3.2)` in `META-INF/neoforge.mods.toml` so this
  companion mod retires cleanly once upstream ships a fixed release.
- Shipped in `.pakku/overrides/mods/strutsfix-1.0.0.jar` (`mixins` target) so
  both dedicated servers and singleplayer integrated servers are covered.

## Build & Verify

```bash
bash companion-mods/struts-fix/build.sh
```

Compiles against Mojmap Minecraft 1.21.1 and SHA-1-verified `struts-1.3.1.jar`,
runs `MixinAudit` against the compiled mixin bytecode and target jar, and
writes `.pakku/overrides/mods/strutsfix-1.0.0.jar`.
