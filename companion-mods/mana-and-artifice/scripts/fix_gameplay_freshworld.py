from pathlib import Path

P = Path("scripts/test-gameplay-rcon.ps1")
text = P.read_text(encoding="utf-8")
anchor = 'Say "starting the dev server"'
addition = (
    "# fresh world each run so setblock/fill results are deterministic\n"
    'if (Test-Path (Join-Path $run "world")) { Remove-Item (Join-Path $run "world") -Recurse -Force }\n\n'
    + anchor
)
if "fresh world each run" not in text:
    text = text.replace(anchor, addition, 1)
    P.write_text(text, encoding="utf-8")
    print("fresh world per run wired")
else:
    print("already wired")
