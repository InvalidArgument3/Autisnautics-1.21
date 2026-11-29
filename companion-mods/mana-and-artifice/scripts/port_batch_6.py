"""Batch 6 of 1.21.1 ports:
1. BlockEntity#onDataPacket(Connection, ClientboundBlockEntityDataPacket, HolderLookup.Provider)
   + super.onDataPacket(..., registries)
   + this.load(...) -> this.loadAdditional(..., registries) inside onDataPacket
   + this.saveAdditional(x) -> this.saveAdditional(x, pRegistries) inside getUpdateTag
2. HUDOverlayRenderer Tesselator.begin / buildOrThrow
"""
import re
from pathlib import Path

SRC = Path(__file__).resolve().parent.parent / "neoforge" / "src" / "main" / "java"


def add_import(text: str, imp: str) -> str:
    if f"import {imp};" in text:
        return text
    m = re.search(r"^(package [^;]+;\s*\n)", text, re.MULTILINE)
    if m:
        return text[:m.end()] + f"\nimport {imp};\n" + text[m.end():]
    return text


def main():
    changed = 0
    tile_dirs = [SRC / "com" / "mna" / "blocks" / "tileentities", SRC / "com" / "mna" / "api" / "blocks" / "tile"]
    for d in tile_dirs:
        if not d.exists():
            continue
        for f in d.rglob("*.java"):
            text = f.read_text(encoding="utf-8")
            orig = text
            touched = False

            # Fix broken onDataPacket(Provider registries, ClientboundBlockEntityDataPacket pkt)
            if re.search(r"onDataPacket\(\s*(?:net\.minecraft\.core\.)?HolderLookup\.Provider\s+\w+\s*,\s*ClientboundBlockEntityDataPacket\s+\w+\s*\)", text):
                text = re.sub(
                    r"public\s+void\s+onDataPacket\(\s*(?:net\.minecraft\.core\.)?HolderLookup\.Provider\s+(\w+)\s*,\s*ClientboundBlockEntityDataPacket\s+(\w+)\s*\)",
                    r"public void onDataPacket(Connection net, ClientboundBlockEntityDataPacket \2, HolderLookup.Provider \1)",
                    text,
                )
                text = add_import(text, "net.minecraft.network.Connection")
                touched = True

            # Fix 2-arg onDataPacket(Connection net, ClientboundBlockEntityDataPacket pkt)
            if re.search(r"public\s+void\s+onDataPacket\(\s*Connection\s+\w+\s*,\s*ClientboundBlockEntityDataPacket\s+\w+\s*\)", text):
                text = re.sub(
                    r"public\s+void\s+onDataPacket\(\s*(Connection\s+\w+\s*,\s*ClientboundBlockEntityDataPacket\s+\w+)\s*\)",
                    r"public void onDataPacket(\1, HolderLookup.Provider registries)",
                    text,
                )
                touched = True

            # Fix super.onDataPacket(net, pkt) -> super.onDataPacket(net, pkt, registries)
            text = re.sub(
                r"super\.onDataPacket\(\s*(\w+)\s*,\s*(\w+)\s*\);",
                r"super.onDataPacket(\1, \2, registries);",
                text,
            )

            # Fix this.load(...) inside onDataPacket
            m = re.search(r"public\s+void\s+onDataPacket\([^)]*HolderLookup\.Provider\s+(\w+)\s*\)\s*\{", text)
            if m:
                reg_var = m.group(1)
                start = m.end()
                # Find matching brace
                depth = 1
                i = start
                while i < len(text) and depth > 0:
                    if text[i] == "{":
                        depth += 1
                    elif text[i] == "}":
                        depth -= 1
                    i += 1
                body = text[start:i]
                new_body = re.sub(r"this\.load\(([^;]+?)\);", rf"this.loadAdditional(\1, {reg_var});", body)
                text = text[:start] + new_body + text[i:]

            # Fix this.saveAdditional(tag) inside getUpdateTag(HolderLookup.Provider pRegistries)
            m2 = re.search(r"public\s+CompoundTag\s+getUpdateTag\(\s*HolderLookup\.Provider\s+(\w+)\s*\)\s*\{", text)
            if m2:
                reg_var = m2.group(1)
                start = m2.end()
                depth = 1
                i = start
                while i < len(text) and depth > 0:
                    if text[i] == "{":
                        depth += 1
                    elif text[i] == "}":
                        depth -= 1
                    i += 1
                body = text[start:i]
                new_body = re.sub(r"this\.saveAdditional\(([^,;)]+?)\);", rf"this.saveAdditional(\1, {reg_var});", body)
                text = text[:start] + new_body + text[i:]

            if touched:
                text = add_import(text, "net.minecraft.core.HolderLookup")

            if text != orig:
                f.write_text(text, encoding="utf-8")
                changed += 1

    # HUDOverlayRenderer.java
    hud = SRC / "com" / "mna" / "gui" / "HUDOverlayRenderer.java"
    if hud.exists():
        text = hud.read_text(encoding="utf-8")
        orig = text
        text = text.replace(
            "BufferBuilder bufferbuilder = Tesselator.getInstance().getBuilder();\r\n            bufferbuilder.begin(Mode.QUADS, DefaultVertexFormat.POSITION_TEX);",
            "BufferBuilder bufferbuilder = Tesselator.getInstance().begin(Mode.QUADS, DefaultVertexFormat.POSITION_TEX);",
        )
        text = text.replace(
            "BufferBuilder bufferbuilder = Tesselator.getInstance().getBuilder();\n            bufferbuilder.begin(Mode.QUADS, DefaultVertexFormat.POSITION_TEX);",
            "BufferBuilder bufferbuilder = Tesselator.getInstance().begin(Mode.QUADS, DefaultVertexFormat.POSITION_TEX);",
        )
        text = text.replace("BufferUploader.drawWithShader(bufferbuilder.end());", "BufferUploader.drawWithShader(bufferbuilder.buildOrThrow());")
        text = text.replace(
            "Tesselator tesselator = Tesselator.getInstance();\r\n        BufferBuilder bufferbuilder = tesselator.getBuilder();\r\n        bufferbuilder.begin(Mode.QUADS, DefaultVertexFormat.POSITION_TEX);",
            "BufferBuilder bufferbuilder = Tesselator.getInstance().begin(Mode.QUADS, DefaultVertexFormat.POSITION_TEX);",
        )
        text = text.replace(
            "Tesselator tesselator = Tesselator.getInstance();\n        BufferBuilder bufferbuilder = tesselator.getBuilder();\n        bufferbuilder.begin(Mode.QUADS, DefaultVertexFormat.POSITION_TEX);",
            "BufferBuilder bufferbuilder = Tesselator.getInstance().begin(Mode.QUADS, DefaultVertexFormat.POSITION_TEX);",
        )
        text = text.replace("bufferbuilder.addVertex(0.0, this.screenHeight, -90.0)", "bufferbuilder.addVertex(0.0F, (float)this.screenHeight, -90.0F)")
        text = text.replace("bufferbuilder.addVertex(this.screenWidth, this.screenHeight, -90.0)", "bufferbuilder.addVertex((float)this.screenWidth, (float)this.screenHeight, -90.0F)")
        text = text.replace("bufferbuilder.addVertex(this.screenWidth, 0.0, -90.0)", "bufferbuilder.addVertex((float)this.screenWidth, 0.0F, -90.0F)")
        text = text.replace("bufferbuilder.addVertex(0.0, 0.0, -90.0)", "bufferbuilder.addVertex(0.0F, 0.0F, -90.0F)")
        text = text.replace("tesselator.end();", "BufferUploader.drawWithShader(bufferbuilder.buildOrThrow());")
        if text != orig:
            hud.write_text(text, encoding="utf-8")
            changed += 1

    print(f"{changed} files changed")


if __name__ == "__main__":
    main()
