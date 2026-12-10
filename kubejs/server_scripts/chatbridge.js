// Cross-server chat bridge publisher.
//
// CT109's mc-chat-bridge service tails this server's logs/latest.log and relays
// GLOBAL player chat to the other server. ChTR ("chatter") handles player chat
// server-side and never writes it to latest.log, so we publish a parseable marker.
//
// Why decorateChat and not PlayerEvents.chat:
//   ChTR cancels ServerChatEvent in a NORMAL-priority listener. KubeJS's
//   PlayerEvents.chat is bound at LOW priority with receiveCanceled=false, so once
//   ChTR has cancelled the event KubeJS never sees it. decorateChat is bound at
//   HIGHEST priority, runs before ChTR, and still exposes the raw text, so it is
//   the only KubeJS hook that sees player chat while ChTR is installed.
//
// Marker format (one line, parsed by tools/server/mc-chat-bridge/bridge.mjs):
//   [chat-bridge] <NAME> <GLOBAL|LOCAL> <message>
//
// GLOBAL_PREFIX must match config/chatter-common.toml globalPrefix (ChTR strips
// it before broadcasting; we see the raw text, so we strip it too).
const CHAT_BRIDGE_MARKER = '[chat-bridge]'
const GLOBAL_PREFIX = '!'
const MAX_MESSAGE_CHARS = 1000

PlayerEvents.decorateChat(event => {
    try {
        const player = event.player
        const raw = event.message
        if (!player || !raw) {
            return
        }

        const trimmed = raw.trim()
        if (!trimmed) {
            return
        }

        const isGlobal = trimmed.startsWith(GLOBAL_PREFIX)
        const body = (isGlobal ? trimmed.substring(GLOBAL_PREFIX.length) : trimmed)
            .replace(/[\r\n\t]+/g, ' ')
            .trim()
        if (!body) {
            return
        }

        let message = body
        if (message.length > MAX_MESSAGE_CHARS) {
            message = message.substring(0, MAX_MESSAGE_CHARS)
        }

        console.info(CHAT_BRIDGE_MARKER + ' ' + player.username + ' ' + (isGlobal ? 'GLOBAL' : 'LOCAL') + ' ' + message)
    } catch (err) {
        console.error('[chatbridge] failed to publish chat marker: ' + err)
    }
})
