"""Port M&A's advancement triggers from the 1.20.1 criterion API to 1.21.1 SimpleCriterionTrigger.

1.20.1 shape (all 29 trigger classes):
  createInstance(JsonObject, ContextAwarePredicate, DeserializationContext) -> Instance
  class Instance extends AbstractCriterionTriggerInstance { fields; ctor(...){super(ID,player);} }

1.21.1 shape (see docs/neoforge-1.21.1/resources-server-advancements.md):
  class Instance implements SimpleCriterionTrigger.SimpleInstance { Optional<ContextAwarePredicate> player(); }
  SimpleCriterionTrigger#codec() returns the Codec for the instance

The JSON parsing stays as-is (M&A has its own datapack dialect); it is reached through
com.mna.port.criterion.LegacyCriterion, which decodes with the existing parser and re-encodes from the
raw JSON the instance keeps.

Usage: py scripts/rewrite_triggers.py [--dry-run]
"""
import re
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
TRIGGERS = ROOT / "neoforge" / "src" / "main" / "java" / "com" / "mna" / "advancements" / "triggers"

CREATE_RE = re.compile(
    r"public\s+(\w+)\.Instance\s+createInstance\(\s*JsonObject\s+(\w+)\s*,\s*ContextAwarePredicate\s+(\w+)\s*,"
    r"\s*DeserializationContext\s+(\w+)\s*\)", re.S)

CTOR_RE = re.compile(
    r"public\s+Instance\(\s*ContextAwarePredicate\s+(\w+)\s*(,[^)]*)?\)\s*\{\s*"
    r"super\((\w+)\.ID,\s*\1\);\s*((?:this\.\w+\s*=\s*\w+;\s*)*)", re.S)

SERIALIZE_RE = re.compile(
    r"\s*public\s+JsonObject\s+serializeToJson\(SerializationContext\s+\w+\)\s*\{\s*"
    r"return\s+super\.serializeToJson\(\w+\);\s*\}\s*", re.S)


def port(path, dry):
    text = path.read_text(encoding="utf-8")
    original = text
    name = path.stem

    if "createInstance" not in text or "AbstractCriterionTriggerInstance" not in text:
        return None, "not a criterion trigger"

    # 1. imports
    text = text.replace("import net.minecraft.advancements.critereon.AbstractCriterionTriggerInstance;\n", "")
    text = text.replace("import net.minecraft.advancements.critereon.DeserializationContext;\n", "")
    text = text.replace("import net.minecraft.advancements.critereon.SerializationContext;\n", "")
    if "import java.util.Optional;" not in text:
        text = text.replace("import net.minecraft.advancements.critereon.ContextAwarePredicate;",
                            "import java.util.Optional;\nimport net.minecraft.advancements.critereon.ContextAwarePredicate;")
    for imp in ("import com.mojang.serialization.Codec;", "import com.mna.port.criterion.LegacyCriterion;"):
        if imp not in text:
            text = text.replace("import java.util.Optional;", "import java.util.Optional;\n" + imp, 1)

    # 2. createInstance -> static fromJson
    m = CREATE_RE.search(text)
    if not m:
        return None, "createInstance signature not matched"
    trigger_name, json_var, pred_var, _ctx = m.groups()
    text = text[:m.start()] + (
        f"public static {trigger_name}.Instance fromJson(JsonObject {json_var}, Optional<ContextAwarePredicate> {pred_var})"
    ) + text[m.end():]

    # pass the raw json into the instance so it can be re-serialized
    text = re.sub(rf"return\s+new\s+{trigger_name}\.Instance\({pred_var}\s*,\s*([^;]*)\);",
                  lambda mm: f"return new {trigger_name}.Instance({pred_var}, {mm.group(1)}, {json_var});", text)

    # 3. inner class: implements SimpleInstance, keeps its fields
    text = text.replace("public static class Instance extends AbstractCriterionTriggerInstance {",
                        "public static class Instance implements SimpleCriterionTrigger.SimpleInstance {\n"
                        "        private final Optional<ContextAwarePredicate> player;\n"
                        "        private final JsonObject raw;\n"
                        f"        public static final Codec<Instance> CODEC = LegacyCriterion.codec({name}::fromJson, Instance::raw);\n"
                        "\n"
                        "        @Override\n"
                        "        public Optional<ContextAwarePredicate> player() {\n"
                        "            return this.player;\n"
                        "        }\n"
                        "\n"
                        "        public JsonObject raw() {\n"
                        "            return this.raw;\n"
                        "        }\n")

    # 4. constructor: takes Optional, stores fields
    m = CTOR_RE.search(text)
    if not m:
        return None, "inner constructor not matched"
    extra = m.group(2) or ""
    extra_params = extra.strip()
    assigns = ["this.player = player;", "this.raw = raw;"]
    # assign record params from the declaration order of private final fields
    for field in re.findall(r"private final (?!Optional<ContextAwarePredicate> player|JsonObject raw)[\w.<>\[\], ?]+ (\w+);", text):
        assigns.append(f"this.{field} = {field};")
    new_params = "Optional<ContextAwarePredicate> player" + (extra_params or "") + ", JsonObject raw"
    text = text[:m.start()] + f"public Instance({new_params}) {{\n            " + "\n            ".join(assigns) + "\n        " + text[m.end():]

    # 5. drop the old serializer
    text = SERIALIZE_RE.sub("\n", text)

    # 6. codec() override on the trigger
    if "public Codec<Instance> codec()" not in text:
        anchor = re.search(r"public\s+ResourceLocation\s+getId\(\)\s*\{[^}]*\}", text)
        if not anchor:
            return None, "getId() not found"
        text = text[:anchor.end()] + (
            "\n\n    @Override\n"
            "    public Codec<" + name + ".Instance> codec() {\n"
            "        return " + name + ".Instance.CODEC;\n"
            "    }") + text[anchor.end():]

    if text != original and not dry:
        path.write_text(text, encoding="utf-8")
    return ("changed" if text != original else "unchanged"), ""


def main():
    dry = "--dry-run" in sys.argv
    ok = failed = 0
    for f in sorted(TRIGGERS.glob("*.java")):
        status, why = port(f, dry)
        if status is None:
            failed += 1
            print(f"SKIP {f.name}: {why}")
        else:
            ok += 1
    print(f"{ok} trigger classes ported, {failed} skipped")


if __name__ == "__main__":
    main()
