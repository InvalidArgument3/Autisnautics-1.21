# Ars Nouveau light blocks: no quads for Voxy

`ars_nouveau:light_block` and `ars_nouveau:temporary_light_block` (placed by the Light glyph / magelights)
use `RenderShape.ENTITYBLOCK_ANIMATED` and a `cube_all` model whose only texture, `block/empty`, is fully
transparent (16x16, every pixel RGBA 0). Vanilla and Sodium never mesh that model, so nothing is drawn
in the near field. Voxy (`SoftwareModelTextureBakery.bakeBlockModel`) skips only `RenderShape.INVISIBLE`; for
every other block it rasterizes the baked quads into its opaque bake buffer, which ignores the alpha channel,
so each light block became a solid black cube in LODs (issue #276).

These overrides point both blockstates at a model with no elements, so Voxy bakes no quads and the
block renders as nothing in LODs. Near-field rendering is unchanged because the chunk mesher never used
this model. Client-side asset only (`kubejs/assets` is excluded from the server pack).

Files: `kubejs/assets/ars_nouveau/blockstates/{light_block,temporary_light_block}.json` and
`kubejs/assets/ars_nouveau/models/block/voxy_empty.json`. If Ars Nouveau changes these blocks' render shape to
`INVISIBLE` in a later version, the override is redundant and can be removed.
