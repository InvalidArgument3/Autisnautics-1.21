"""Build Forge/SRG -> Mojang-official mapping files from Mojang proguard txt + mcp_config joined.tsrg.

Outputs (in ../maps):
  obf2official.tsrg  : obf jar -> official names (deobfuscates the vanilla client jar)
  srg2official.tsrg  : srg-named jar (the mod) -> official names (class names are already official;
                       only method/field names change, so class lines are identity)

Descriptors are written in the *source* jar's namespace, which is what the remapper matches on.
"""
import re
from pathlib import Path

MAPS = Path(__file__).resolve().parent.parent / "maps"

CLASS_RE = re.compile(r"^(\S+) -> (\S+):$")
MEMBER_RE = re.compile(r"^    (.*?) -> (\S+)$")
LINE_NUM_RE = re.compile(r"^\d+:\d+:")
TYPE_RE = re.compile(r"L([^;]+);")
PRIMS = {"void": "V", "boolean": "Z", "byte": "B", "char": "C", "short": "S",
         "int": "I", "long": "J", "float": "F", "double": "D"}


def to_desc(t, clsmap):
    """java type name -> JVM descriptor, remapping class names through clsmap."""
    dims = 0
    while t.endswith("[]"):
        dims += 1
        t = t[:-2]
    if t in PRIMS:
        d = PRIMS[t]
    else:
        d = "L" + clsmap.get(t.replace(".", "/"), t.replace(".", "/")) + ";"
    return "[" * dims + d


def parse_proguard(path):
    """-> ({obf_class: official_class}, {obf_class: [(obf_member, kind, official_name, ret, args)]})"""
    classes, members = {}, {}
    cur = None
    with open(path, encoding="utf-8") as f:
        for raw in f:
            line = raw.rstrip("\n")
            if not line.strip():
                continue
            m = CLASS_RE.match(line)
            if m:
                cur = m.group(2)
                classes[cur] = m.group(1)
                members[cur] = []
                continue
            m = MEMBER_RE.match(line)
            if not m or cur is None:
                continue
            left, obfname = LINE_NUM_RE.sub("", m.group(1).strip()), m.group(2)
            if "(" in left:
                sig, argstr = left[:left.index("(")], left[left.index("(") + 1:left.rindex(")")]
                ret = sig.rsplit(" ", 1)[0].strip()
                offname = sig.rsplit(" ", 1)[-1].strip()
                args = [a.strip() for a in argstr.split(",") if a.strip()]
                members[cur].append((obfname, "M", offname, ret, args))
            else:
                members[cur].append((obfname, "F", left.rsplit(" ", 1)[-1].strip(), None, None))
    return classes, members


def parse_joined_tsrg(path):
    """joined.tsrg (tsrg2, columns obf/srg/id) -> [(obf_class, [(obf_member, srg_member, obf_desc)])]"""
    out, cur = [], None
    with open(path, encoding="utf-8") as f:
        f.readline()
        for raw in f:
            line = raw.rstrip("\n")
            if not line.strip():
                continue
            if not line.startswith("\t"):
                cur = [line.split(" ")[0], []]
                out.append(cur)
                continue
            if line.startswith("\t\t"):
                continue
            parts = line[1:].split(" ")
            # field: <obf> <srg> [id]     method: <obf> <desc> <srg> [id]
            if len(parts) >= 3 and parts[1].startswith("("):
                cur[1].append((parts[0], parts[2], parts[1]))
            else:
                cur[1].append((parts[0], parts[1], None))
    return out


def remap_desc(desc, clsmap):
    return TYPE_RE.sub(lambda m: "L" + clsmap.get(m.group(1), m.group(1)) + ";", desc)


def emit_obf_to_official(classes, members):
    """Vanilla obfuscated jar -> official names."""
    off_to_obf = {o.replace(".", "/"): ob for ob, o in classes.items()}
    lines = ["tsrg2 obf official"]
    for obf in sorted(classes):
        off = classes[obf].replace(".", "/")
        lines.append(f"{obf} {off}")
        for name, kind, offname, ret, args in members[obf]:
            if kind == "F":
                lines.append(f"\t{name} {offname}")
            else:
                desc = "(" + "".join(to_desc(a, off_to_obf) for a in args) + ")" + to_desc(ret, off_to_obf)
                lines.append(f"\t{name} {desc} {offname}")
    return lines


def emit_srg_to_official(client_classes, client_members, server_classes, server_members, tsrg):
    """Mod jar (official class names, srg member names) -> official member names."""
    out = ["tsrg2 srg official"]
    stats = dict(classes=0, fields=0, methods=0, no_class=0, no_member=0, ambiguous=0)
    for obf, members in tsrg:
        if obf in client_classes:
            off_class, off_members, cls_src = client_classes[obf], client_members[obf], client_classes
        elif obf in server_classes:
            off_class, off_members, cls_src = server_classes[obf], server_members[obf], server_classes
        else:
            stats["no_class"] += 1
            continue
        off_to_obf = {o.replace(".", "/"): ob for ob, o in cls_src.items()}
        by_name = {}
        for name, kind, offname, ret, args in off_members:
            by_name.setdefault(name, []).append((kind, offname, ret, args))
        entries = []
        for obfname, srg, desc in members:
            candidates = by_name.get(obfname)
            if not candidates:
                stats["no_member"] += 1
                continue
            offname = None
            if desc is None:
                for kind, on, _ret, _args in candidates:
                    if kind == "F":
                        offname = on
                        break
                if offname is None:
                    stats["no_member"] += 1
                    continue
                entries.append(f"\t{srg} {offname}")
                stats["fields"] += 1
            else:
                # match the overload by its obf descriptor, reconstructed from the official signature
                want = remap_desc(desc, {})  # desc is already obf-namespaced
                for kind, on, ret, args in candidates:
                    if kind != "M":
                        continue
                    obfdesc = "(" + "".join(to_desc(a, off_to_obf) for a in args) + ")" + to_desc(ret, off_to_obf)
                    if obfdesc == want:
                        offname = on
                        break
                if offname is None:
                    ms = [c for c in candidates if c[0] == "M"]
                    if len(ms) == 1:
                        offname = ms[0][1]
                    else:
                        stats["ambiguous"] += 1
                        if not ms:
                            stats["no_member"] += 1
                            continue
                        offname = ms[0][1]
                entries.append(f"\t{srg} {remap_desc(desc, off_to_obf)} {offname}")
                stats["methods"] += 1
        if entries:
            c = off_class.replace(".", "/")
            out.append(f"{c} {c}")
            out.extend(entries)
            stats["classes"] += 1
    return out, stats


def main():
    client_classes, client_members = parse_proguard(MAPS / "client-1.20.1-mojang.txt")
    server_classes, server_members = ({}, {})
    srv = MAPS / "server-1.20.1-mojang.txt"
    if srv.exists():
        server_classes, server_members = parse_proguard(srv)
    print(f"mojang txt: {len(client_classes)} client classes, {len(server_classes)} server classes")

    (MAPS / "obf2official.tsrg").write_text(
        "\n".join(emit_obf_to_official(client_classes, client_members)) + "\n", encoding="utf-8")

    tsrg = parse_joined_tsrg(MAPS / "mcp_config" / "config" / "joined.tsrg")
    print(f"joined.tsrg classes: {len(tsrg)}")
    lines, stats = emit_srg_to_official(client_classes, client_members, server_classes, server_members, tsrg)
    (MAPS / "srg2official.tsrg").write_text("\n".join(lines) + "\n", encoding="utf-8")
    print(stats)

    # Two-hop variant: FART only renames members of classes it actually renames, and this map's class
    # lines are all identity, so hop A renames class *references* to obf names while fixing members,
    # then hop B (obf2official.tsrg) puts the official class names back.
    off_to_obf = {o.replace(".", "/"): ob for ob, o in client_classes.items()}
    hop_a = ["tsrg2 official obf"]
    for line in lines[1:]:
        if line.startswith("\t"):
            hop_a.append(line)
        else:
            src = line.split(" ", 1)[0]
            hop_a.append(f"{src} {off_to_obf.get(src, src)}")
    (MAPS / "srg2obf-officialmembers.tsrg").write_text("\n".join(hop_a) + "\n", encoding="utf-8")


if __name__ == "__main__":
    main()
