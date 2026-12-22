function isNpcBot(player) {
    try {
        if (player.getTags().contains('autisnautics_npc:bot')) return true
        return player.getGameProfile().getProperties().containsKey('autisnautics_npc:bot')
    } catch (e) {
        return false
    }
}

PlayerEvents.loggedIn(event => {
    if (isNpcBot(event.player)) return
    event.player.tell(["Welcome to ", Text.gold("Autisnautics II"), " on 1.21"]);
    event.player.tell(["Report pack issues to ", Text.gold("the Github").underlined().clickOpenUrl("https://github.com/InvalidArgument3/Autisnautics-1.21/issues").hover("Click to open"), "."]);
})
