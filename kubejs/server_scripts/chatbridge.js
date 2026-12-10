// Cross-server chat bridge publisher.
//
// mc-chat-bridge (node) tails latest.log and relays GLOBAL live<->build, and
// forwards GLOBAL+LOCAL chat to Steam. ChTR ("chatter") handles player chat
// server-side and never logs it, so we publish a parseable marker here.
//
// KubeJS/Rhino quirk: `const`/`let` inside the decorateChat handler throw
// "redeclaration of var <name>" (and `player` is a global anyway). Use `var`
// and inline property access. Do not use const/let here.
//
// Marker format:  [chat-bridge] <NAME> <GLOBAL|LOCAL> <message>
PlayerEvents.decorateChat(event => {
    try {
        var raw = event.message
        if (!raw) return
        var trimmed = ('' + raw).trim()
        if (!trimmed) return
        var isGlobal = trimmed.charAt(0) === '!'
        var body = (isGlobal ? trimmed.substring(1) : trimmed).replace(/[\r\n\t]+/g, ' ').trim()
        if (!body) return
        if (body.length > 1000) body = body.substring(0, 1000)
        console.info('[chat-bridge] ' + event.player.username + ' ' + (isGlobal ? 'GLOBAL' : 'LOCAL') + ' ' + body)
    } catch (err) {
        console.error('[chatbridge] failed to publish chat marker: ' + err)
    }
})
