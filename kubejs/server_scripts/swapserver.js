// /swapserver - move a player between the live and build servers.
// Edit these constants to change the destinations.
const SWAP_LIVE_HOST = 'mc.invalserb.com'
const SWAP_LIVE_PORT = 28451
const SWAP_BUILD_HOST = 'mc2.invalserb.com'
const SWAP_BUILD_PORT = 27453
const SWAP_BUILD_INTERNAL_PORT = 27453

const $ClientboundTransferPacket = Java.loadClass('net.minecraft.network.protocol.common.ClientboundTransferPacket')
const $Component = Java.loadClass('net.minecraft.network.chat.Component')

ServerEvents.commandRegistry(event => {
    const { commands: Commands } = event
    event.register(Commands.literal('swapserver').executes(ctx => {
        try {
            let sp = ctx.source.player
            if (!sp) {
                return 0
            }

            let srv = ctx.source.server
            let port = srv.getPort()

            // Build server sends players to live; anything else (live/unknown) sends to build.
            let host, targetPort, destinationName
            if (port === SWAP_BUILD_INTERNAL_PORT) {
                host = SWAP_LIVE_HOST
                targetPort = SWAP_LIVE_PORT
                destinationName = 'main server'
            } else {
                host = SWAP_BUILD_HOST
                targetPort = SWAP_BUILD_PORT
                destinationName = 'building server'
            }

            let switchMessage = sp.getScoreboardName() + ' switched to the ' + destinationName + '!'
            srv.getPlayerList().broadcastSystemMessage($Component.literal(switchMessage), false)

            sp.sendSystemMessage($Component.literal('Switching servers...'))
            sp.connection.send(new $ClientboundTransferPacket(host, targetPort))
            return 1
        } catch (err) {
            console.error('[swapserver] failed: ' + err)
            return 0
        }
    }))
})
