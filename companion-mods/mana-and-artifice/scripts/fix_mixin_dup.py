from pathlib import Path

P = Path("neoforge/src/main/java/com/mna/mixins/EntityMixin.java")
text = P.read_text(encoding="utf-8")
line = '    @Inject(at = @At("HEAD"), method = "playSound", cancellable = true)'
doubled = line + line
if doubled in text:
    text = text.replace(doubled, line)
    P.write_text(text, encoding="utf-8")
    print("deduped playSound inject")
else:
    print("no duplicate found")
