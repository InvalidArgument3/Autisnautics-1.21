"""Make the casting-resource registry idempotent.

`FMLCommonSetupEvent` reached the mod twice in the dev client (the dedicated server only saw it once),
so `registerDefaults()` re-registered `mna:manais` and threw
`InvalidParameterException: The Casting Resource Identifier mna:manais already in use`, aborting mod
loading. Registering the same id with the same class is now a no-op; a genuinely different class still
throws.
"""
from pathlib import Path

P = Path(__file__).resolve().parents[1] / "neoforge/src/main/java/com/mna/capabilities/playerdata/magic/resources/CastingResourceRegistry.java"

OLD_DEFAULTS = """    private void registerDefaults() {
        this.register(CastingResourceIDs.MANA, Mana.class);"""
NEW_DEFAULTS = """    private void registerDefaults() {
        if (!this._registry.isEmpty()) {
            return;
        }
        this.register(CastingResourceIDs.MANA, Mana.class);"""

OLD_REGISTER = """            if (this._registry.containsKey(identifier)) {
                throw new InvalidParameterException("The Casting Resource Identifier " + identifier.toString() + "is already in use.");
            }"""
NEW_REGISTER = """            if (this._registry.containsKey(identifier)) {
                if (this._registry.get(identifier) == clazz) {
                    return;
                }
                throw new InvalidParameterException("The Casting Resource Identifier " + identifier.toString() + "is already in use.");
            }"""


def main():
    text = P.read_text(encoding="utf-8")
    changed = False
    if OLD_DEFAULTS in text:
        text = text.replace(OLD_DEFAULTS, NEW_DEFAULTS, 1)
        changed = True
    if OLD_REGISTER in text:
        text = text.replace(OLD_REGISTER, NEW_REGISTER, 1)
        changed = True
    P.write_text(text, encoding="utf-8")
    print("patched" if changed else "already patched")


if __name__ == "__main__":
    main()
