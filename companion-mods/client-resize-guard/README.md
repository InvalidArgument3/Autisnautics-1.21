# Client Resize Guard 1.0.0

Queues Minecraft framebuffer-size callbacks on the render thread when another
thread invokes them. This fixes the captured Ixeris Event Polling Thread →
Window resize → Veil framebuffer crash without disabling Ixeris or weakening
RenderSystem's thread checks. Callbacks already on the render thread run normally.

Build with Java 21 using `./gradlew --no-daemon build`. Only
`build/libs/clientresizeguard-1.0.0.jar` belongs in the client pack.

The optional `resizeSmokeJar` task produces a TEST-ONLY runtime fixture. It is
never shipped. The client probe invokes 21 real framebuffer resize callbacks
from a background thread and verifies that the original dimensions are restored.
It reproduces the original wrong-thread exception without the guard.

The same test source set contains isolated Sable/Walker server fixtures; see
`testing/ip-sable-compat`. Do not install that fixture in a real world.
