"""Make the casting-resource GUI registry idempotent, like the class registry.

`ManaAndArtifice.clientInit` runs `registerDefaults()` and the event reached it more than once in the
dev client, so the second pass threw
`InvalidParameterException: The Casting Resource Identifier mna:manais already in use` and aborted the
client. Re-registering an id is now a no-op; the "not registered in CastingResourceRegistrationEvent"
check stays for genuinely unknown ids.
"""
from pathlib import Path

P = (Path(__file__).resolve().parents[1]
     / "neoforge/src/main/java/com/mna/capabilities/playerdata/magic/resources/CastingResourceGuiRegistry.java")

OLD_DEFAULTS = """    public void registerDefaults() {
        Instance.registerResourceGui(CastingResourceIDs.MANA, new ICastingResourceGuiProvider() {"""
NEW_DEFAULTS = """    public void registerDefaults() {
        if (!this._guiProviders.isEmpty()) {
            return;
        }
        Instance.registerResourceGui(CastingResourceIDs.MANA, new ICastingResourceGuiProvider() {"""

OLD_DUP = """            if (this._guiProviders.containsKey(identifier)) {
                throw new InvalidParameterException("The Casting Resource Identifier " + identifier.toString() + " is already in use.");
            }"""
NEW_DUP = """            if (this._guiProviders.containsKey(identifier)) {
                // idempotent: the setup events can reach this twice in a dev client
                return;
            }"""


def main():
    text = P.read_text(encoding="utf-8")
    changed = False
    if OLD_DEFAULTS in text:
        text = text.replace(OLD_DEFAULTS, NEW_DEFAULTS, 1)
        changed = True
    if OLD_DUP in text:
        text = text.replace(OLD_DUP, NEW_DUP, 1)
        changed = True
    P.write_text(text, encoding="utf-8")
    print("patched" if changed else "already patched")


if __name__ == "__main__":
    main()
