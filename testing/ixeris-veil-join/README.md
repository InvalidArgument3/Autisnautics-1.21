# Ixeris / Veil window-resize crash

The real multiplayer crash on 0.1.153 starts in Veil framebuffer resizing,
Minecraft's framebuffer-size callback, GLFW event polling, and Ixeris's event
thread. RenderSystem rejects the off-render-thread OpenGL call. See
`crash-excerpt.txt`.

`clientresizeguard-1.0.0.jar` intercepts `Window.onFramebufferResize` at HEAD.
Off-thread calls are queued with `RenderSystem.recordRenderCall`; calls on the
render thread run normally. Ixeris 4.7.1 remains enabled and the original thread
assertion remains intact. The mixin is client-only and requires its injection.

The test-only fixture invokes the actual callback 21 times from a background
thread while an integrated world is loaded, then asserts completion on the
render thread and restoration of the initial dimensions. Without the guard it
reproduces the original `Rendersystem called from wrong thread` exception; with
the guard it passes on Java 25. Final Java 21/latest-Sable results are recorded
with the compatibility evidence once completed.

This is an automated reproduction of the failing callback path. It does not
claim the user has completed a new multiplayer join/resize session.

The separate warning is `ip_aeronautics` discouraging `simulated` above 1.3.2,
with 1.3.3 installed. It is not a Sable exception and is absent from the crash
stack. The upstream warning specifically mentions ropes, joints and handles.
See `../ip-sable-compat` for the narrower API and transfer checks.
