# Ixeris / Veil window-resize crash

Observed on the real multiplayer client after upgrading to 0.1.153. The captured stack starts at Veil dynamic framebuffer resizing, then Minecraft's framebuffer-size callback, GLFW event polling, and Ixeris's event-thread dispatcher. RenderSystem rejects the off-render-thread OpenGL call. See `crash-excerpt.txt`.

Remove the optional client-only Ixeris 4.7.1 optimization. This restores Minecraft's normal event polling instead of hiding RenderSystem's thread check or changing ship/world data. There are no remaining Ixeris references in the lockfile. The local jar is preserved outside `mods` in `.autis/manual-backups/ixeris-join-crash`.

Runtime acceptance check: restart the client, join the same multiplayer server, and repeatedly resize/maximize the window. The original report is the failing observation; the post-change multiplayer check is pending user confirmation. The earlier Harness smoke did not exercise window resizing and does not validate this fix.

The separate NeoForge warning is `ip_aeronautics` discouraging `simulated` versions above 1.3.2, with 1.3.3 installed. Its own reason names ropes, joints and handles through portals. It is not a Sable exception and does not occur in the crash stack. Do not suppress the warning or downgrade the live physics stack without validating those interactions and saved ships.
