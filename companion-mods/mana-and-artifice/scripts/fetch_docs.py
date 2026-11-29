"""Fetch the NeoForge documentation pages for the exact version the port targets.

The port targets MC 1.21.1 / NeoForge 21.1.x, and NeoForge keeps versioned docs at
https://docs.neoforged.net/docs/1.21.1/<path>/. This script pulls the pages the port needs and
rewrites them into plain markdown (code blocks preserved) under docs/neoforge-1.21.1/, so the
migration work is checked against the documented API instead of decompiled guesses.

Usage: py scripts/fetch_docs.py [--version 1.21.1]
"""
import html
import re
import sys
import urllib.request
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
OUT = ROOT / "docs"

PAGES = [
    "gettingstarted/",
    "gettingstarted/modfiles",
    "gettingstarted/structuring",
    "gettingstarted/versioning",
    "concepts/registries",
    "concepts/events",
    "concepts/sides",
    "blocks/",
    "blocks/states",
    "blockentities/",
    "blockentities/ber",
    "items/",
    "items/datacomponents",
    "items/interactionpipeline",
    "items/mobeffects",
    "items/tools",
    "inventories/capabilities",
    "inventories/container",
    "inventories/menus",
    "gui/menus",
    "gui/screens",
    "datastorage/attachments",
    "datastorage/codecs",
    "datastorage/nbt",
    "datastorage/saveddata",
    "networking/",
    "networking/payload",
    "networking/streamcodecs",
    "networking/entities",
    "networking/configuration-tasks",
    "resources/server/advancements",
    "resources/server/recipes/",
    "resources/server/recipes/ingredients",
    "resources/server/loottables/",
    "resources/server/loottables/glm",
    "resources/server/enchantments/",
    "resources/server/datamaps/",
    "resources/client/models/",
    "resources/client/models/bakedmodel",
    "resources/client/models/modelloaders",
    "resources/client/particles",
    "resources/client/textures",
    "advanced/accesstransformers",
    "misc/config",
    "misc/keymappings",
    "misc/resourcelocation",
]


def fetch(url):
    req = urllib.request.Request(url, headers={"User-Agent": "mna-port-docs/1.0"})
    with urllib.request.urlopen(req, timeout=60) as r:
        return r.read().decode("utf-8", errors="replace")


def to_markdown(page_html):
    # keep the article body only
    m = re.search(r'<article[^>]*>(.*?)</article>', page_html, re.S)
    body = m.group(1) if m else page_html
    body = re.sub(r"<script.*?</script>", "", body, flags=re.S)
    # code blocks first, so their contents survive tag stripping
    blocks = []

    def keep_code(mm):
        code = mm.group(1)
        code = re.sub(r"<[^>]+>", "", code)
        blocks.append(html.unescape(code))
        return f"\n@@CODE{len(blocks) - 1}@@\n"

    body = re.sub(r"<pre[^>]*>(.*?)</pre>", keep_code, body, flags=re.S)
    body = re.sub(r"<(h[1-6])[^>]*>(.*?)</\1>", lambda m: "\n\n### " + re.sub(r"<[^>]+>", "", m.group(2)) + "\n", body, flags=re.S)
    body = re.sub(r"<li[^>]*>", "\n- ", body)
    body = re.sub(r"</p>|<br\s*/?>", "\n", body)
    body = re.sub(r"<[^>]+>", "", body)
    body = html.unescape(body)
    body = re.sub(r"\n{3,}", "\n\n", body)
    for i, code in enumerate(blocks):
        body = body.replace(f"@@CODE{i}@@", "```java\n" + code.strip("\n") + "\n```")
    return body.strip()


def main():
    version = "1.21.1"
    if "--version" in sys.argv:
        version = sys.argv[sys.argv.index("--version") + 1]
    dest = OUT / f"neoforge-{version}"
    dest.mkdir(parents=True, exist_ok=True)
    index = [f"# NeoForge {version} documentation, mirrored for the port", "",
             "Source: https://docs.neoforged.net/docs/{}/<path>/".format(version), ""]
    for page in PAGES:
        url = f"https://docs.neoforged.net/docs/{version}/{page}"
        try:
            text = to_markdown(fetch(url))
        except Exception as exc:  # 404 for pages that do not exist in this version
            index.append(f"- `{page}` - not available ({exc})")
            continue
        slug = page.strip("/").replace("/", "-") or "index"
        (dest / f"{slug}.md").write_text(f"<!-- {url} -->\n\n" + text, encoding="utf-8")
        index.append(f"- [{page}]({slug}.md) - {url}")
    (dest / "INDEX.md").write_text("\n".join(index) + "\n", encoding="utf-8")
    print("\n".join(index))


if __name__ == "__main__":
    main()
