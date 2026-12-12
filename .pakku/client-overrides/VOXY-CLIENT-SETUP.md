# Voxy settings

Open **Video Settings > Voxy > General** to change the geometry VRAM budget or cross-dimensional portal LODs. Cross-dimensional portal LODs default to off; ordinary distant terrain remains enabled. The geometry budget defaults to Auto and applies to the next Voxy session (restart Minecraft, or toggle Voxy off and on in settings). Larger budgets can increase memory pressure; the tooltip reports Voxy geometry usage and capacity, not total physical VRAM use.

Existing launcher arguments such as `-Dvoxy.portalCrossDim=false` no longer override the saved in-game setting. If you previously opted in with `-Dvoxy.portalCrossDim=true`, that opt-in is used until you save a setting in the UI. You can remove the old argument from your launcher while keeping all other arguments.
