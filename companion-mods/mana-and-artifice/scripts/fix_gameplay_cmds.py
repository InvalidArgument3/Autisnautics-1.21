from pathlib import Path

P = Path("scripts/test-gameplay-rcon.ps1")
text = P.read_text(encoding="utf-8")
text = text.replace("setblock 6 80 0 mna:chimerite_crystal", "setblock 6 80 0 mna:chimerite_crystal_blue")
text = text.replace("summon mna:animated_construct 6 81 8", "summon mna:construct_assembly_stand 6 81 8")
text = text.replace('    "mna reset_all",\n', '    "mna progression level 5",\n    "mna progression faction council",\n')
P.write_text(text, encoding="utf-8")
print("command ids corrected")
