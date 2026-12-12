# Voxy portal rendering

The Prism instance export defaults to `-Dvoxy.portalCrossDim=false`. This
prevents Voxy from creating secondary renderers for portals to other dimensions;
ordinary distant terrain remains enabled.

For CurseForge and other launchers using the client pack, add
`-Dvoxy.portalCrossDim=false` to the launcher's Java or JVM arguments before
starting Minecraft. Keep your other arguments intact. The pack cannot set this
launcher argument automatically for these exports.

To opt back into cross-dimension portal LODs, change that argument to
`-Dvoxy.portalCrossDim=true` in your launcher before starting the game. In
Prism, edit the instance's Java arguments and replace the existing `false`
argument rather than adding a second copy. This setting is read at startup.
