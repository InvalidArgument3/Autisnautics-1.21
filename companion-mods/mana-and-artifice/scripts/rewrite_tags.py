"""Rewrite the 1.20.1 ItemStack NBT API and VertexConsumer builder methods onto compat shims.

  stack.getOrCreateTag()            -> Nbt.getOrCreateTag(stack)
  stack.getTag() / hasTag()         -> Nbt.getTag(stack) / Nbt.hasTag(stack)
  stack.setTag(tag)                 -> Nbt.setTag(stack, tag)
  stack.setHoverName(c)             -> Nbt.setHoverName(stack, c)

  builder.color(r,g,b,a)            -> builder.setColor(a, b, c, d)
  builder.uv(u,v) / uv2(l)          -> setUv(u, v) / setLight(l)
  builder.overlayCoords(o)          -> setOverlay(o)
  builder.normal(x,y,z)             -> setNormal(x,y,z)
  builder.endVertex()               -> (dropped)
"""
import re
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
SRC = ROOT / "neoforge" / "src" / "main" / "java"

RECEIVER = r"[A-Za-z_$][\w$]*(?:\.[A-Za-z_$][\w$]*)*"

# method -> (shim method, drop-call?)
TAG_METHODS = {
    "getOrCreateTag": "Nbt.getOrCreateTag",
    "getTag": "Nbt.getTag",
    "hasTag": "Nbt.hasTag",
    "setTag": "Nbt.setTag",
    "setHoverName": "Nbt.setHoverName",
    "getOrCreateTagElement": "Nbt.getOrCreateTagElement",
}
VERTEX_METHODS = {
    "color": "setColor",
    "uv": "setUv",
    "uv2": "setLight",
    "overlayCoords": "setOverlay",
    "normal": "setNormal",
    "endVertex": None,
}


def find_matching_paren(text, open_idx):
    depth = 0
    for i in range(open_idx, len(text)):
        if text[i] == "(":
            depth += 1
        elif text[i] == ")":
            depth -= 1
            if depth == 0:
                return i
    return -1


SHIM_RECEIVERS = {"Nbt", "Menus", "Effects", "LegacyRegistry", "NonNullLazy"}


def rewrite_calls(text, receiver, methods, shim_prefix=None):
    """Rewrite receiver.method(args). shim_prefix None means drop the call entirely."""
    out = []
    i = 0
    pattern = re.compile(rf"(?<![\w$.])({receiver})\.({'|'.join(methods)})\(")
    while True:
        m = pattern.search(text, i)
        if not m:
            out.append(text[i:])
            break
        recv, method = m.group(1), m.group(2)
        if recv in SHIM_RECEIVERS:
            # already rewritten on a previous run
            out.append(text[i:m.end()])
            i = m.end()
            continue
        open_paren = m.end() - 1
        close = find_matching_paren(text, open_paren)
        if close < 0:
            out.append(text[i:])
            break
        args = text[open_paren + 1:close]
        out.append(text[i:m.start()])
        target = methods[method]
        if target is None:
            pass  # drop the whole call
        elif shim_prefix is not None:
            joined = f"{recv}, {args}" if args.strip() else recv
            out.append(f"{target}({joined})")
        else:
            out.append(f"{recv}.{target}({args})")
        i = close + 1
    return "".join(out)


def rewrite_hover_name(text):
    """stack.setHoverName(c) -> Nbt.setHoverName(stack, c), including chained receivers.

    Walks back from the '.' to the start of the receiver expression (identifiers, calls, new-Expressions).
    """
    marker = ".setHoverName("
    search_from = 0
    while True:
        idx = text.find(marker, search_from)
        if idx < 0:
            return text
        if text[:idx].endswith("Nbt"):
            # already rewritten by an earlier pass
            search_from = idx + len(marker)
            continue
        # find the start of the receiver expression
        i = idx
        depth = 0
        while i > 0:
            i -= 1
            ch = text[i]
            if ch in ")]":
                depth += 1
            elif ch in "([":
                depth -= 1
                if depth < 0:
                    i += 1
                    break
            elif depth == 0 and ch in ";,{}=":
                i += 1
                break
            elif depth == 0 and ch == "\n":
                i += 1
                break
            elif depth == 0 and not (ch.isalnum() or ch in "_$."):
                i += 1
                break
        receiver = text[i:idx].strip()
        # keep a `new Foo(...)` receiver inside the call instead of in front of it
        if text[max(0, i - 4):i] == "new ":
            i -= 4
            receiver = "new " + receiver
        if not receiver:
            search_from = idx + len(marker)
            continue
        open_paren = idx + len(marker) - 1
        depth = 0
        j = open_paren
        while j < len(text):
            if text[j] == "(":
                depth += 1
            elif text[j] == ")":
                depth -= 1
                if depth == 0:
                    break
            j += 1
        args = text[open_paren + 1:j]
        replacement = f"Nbt.setHoverName({receiver}, {args})"
        text = text[:i] + replacement + text[j + 1:]
        search_from = i + len(replacement)


def rewrite_hurt_and_break(text):
    """stack.hurtAndBreak(amount, entity, onBroken) -> ItemHelper.hurtAndBreak(stack, amount, entity, onBroken)."""
    marker = ".hurtAndBreak("
    search_from = 0
    while True:
        idx = text.find(marker, search_from)
        if idx < 0:
            return text
        if text[max(0, idx - 10):idx].endswith("ItemHelper"):
            search_from = idx + len(marker)
            continue
        # backtrack over the receiver expression
        i = idx
        depth = 0
        while i > 0:
            i -= 1
            ch = text[i]
            if ch in ")]":
                depth += 1
            elif ch in "([":
                depth -= 1
                if depth < 0:
                    i += 1
                    break
            elif depth == 0 and ch in ";,{}=":
                i += 1
                break
            elif depth == 0 and ch == "\n":
                i += 1
                break
            elif depth == 0 and not (ch.isalnum() or ch in "_$."):
                i += 1
                break
        receiver = text[i:idx].strip()
        if not receiver:
            search_from = idx + len(marker)
            continue
        open_paren = idx + len(marker) - 1
        depth = 0
        j = open_paren
        while j < len(text):
            if text[j] == "(":
                depth += 1
            elif text[j] == ")":
                depth -= 1
                if depth == 0:
                    break
            j += 1
        args = text[open_paren + 1:j]
        replacement = f"ItemHelper.hurtAndBreak({receiver}, {args})"
        text = text[:i] + replacement + text[j + 1:]
        search_from = i + len(replacement)


def main():
    changed = 0
    for f in SRC.rglob("*.java"):
        original = f.read_text(encoding="utf-8")
        text = original
        # repair double-applied tag rewrites from an earlier non-idempotent pass
        for method in TAG_METHODS:
            text = re.sub(rf"Nbt\.{method}\(Nbt, ", f"Nbt.{method}(", text)
        text = text.replace("ABGR32.setColor(", "ABGR32.color(").replace("ARGB32.setColor(", "ARGB32.color(")
        text = text.replace("ItemHelper.hurtAndBreak(ItemHelper, ItemHelper, ", "ItemHelper.hurtAndBreak(")
        new = text
        if ".setHoverName(" in new:
            new = rewrite_hover_name(new)
        if ".hurtAndBreak(" in new:
            new = rewrite_hurt_and_break(new)
        new = re.sub(r"new ItemStack\((.+?), (\d+), (Nbt\.getTag\(.+?\))\)",
                     r"ItemHelper.stack(\1, \2, \3)", new)
        if re.search(rf"\.({'|'.join(TAG_METHODS)})\(", new):
            new = rewrite_calls(new, RECEIVER, TAG_METHODS, shim_prefix="")
        if new != original:
            f.write_text(new, encoding="utf-8")
            changed += 1
    print(f"{changed} files changed")


if __name__ == "__main__":
    main()
