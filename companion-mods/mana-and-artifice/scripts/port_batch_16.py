"""Batch 16 of 1.21.1 ports:
1. ImageButton -> SheetImageButton in com/mna/gui/
"""
import re
from pathlib import Path

SRC = Path(__file__).resolve().parent.parent / "neoforge" / "src" / "main" / "java"


def main():
    changed = 0
    for f in (SRC / "com" / "mna" / "gui").rglob("*.java"):
        text = f.read_text(encoding="utf-8")
        orig = text
        if "ImageButton" in text:
            if "import com.mna.port.SheetImageButton;" in text:
                text = re.sub(r"import net\.minecraft\.client\.gui\.components\.ImageButton;\s*\n", "", text)
            else:
                text = text.replace(
                    "import net.minecraft.client.gui.components.ImageButton;",
                    "import com.mna.port.SheetImageButton;",
                )
            text = re.sub(r"\bImageButton\b", "SheetImageButton", text)
            if "import com.mna.port.SheetImageButton;" not in text and "SheetImageButton" in text:
                m = re.search(r"^(package [^;]+;\s*\n)", text, re.MULTILINE)
                if m:
                    text = text[:m.end()] + "\nimport com.mna.port.SheetImageButton;\n" + text[m.end():]
        if text != orig:
            f.write_text(text, encoding="utf-8")
            changed += 1
    print(f"{changed} files changed")


if __name__ == "__main__":
    main()
