#!/usr/bin/env python3
"""Seed .autis/stock-sha1.txt from a release serverpack zip or directory.

Usage:
  python3 tools/autis-updater/seed_stock_manifest.py \
    --pack Autisnautics-1.21-0.1.156-serverpack.zip \
    --server-dir /path/to/server
"""

import argparse
import hashlib
import os
import sys
import tempfile
import zipfile

LOCAL_ONLY_FILES = {
    "server_starter.conf",
    "server.properties",
    "eula.txt",
    "ops.json",
    "whitelist.json",
    "banned-ips.json",
    "banned-players.json",
    "usercache.json",
}


def is_never_touch(rel):
    if (
        rel.startswith(".autis/")
        or rel.startswith("autis/")
        or rel.startswith("logs/")
        or rel.startswith("crash-reports/")
        or rel.startswith("backups/")
    ):
        return True
    if rel == "world" or rel.startswith("world/") or rel.startswith("world_"):
        return True
    return False


def is_skipped(rel):
    return rel == "UPDATEFROMGITHUB.sh" or rel in LOCAL_ONLY_FILES or is_never_touch(rel)


def sha1_bytes_stream(stream):
    digest = hashlib.sha1()
    while True:
        chunk = stream.read(1024 * 1024)
        if not chunk:
            break
        digest.update(chunk)
    return digest.hexdigest()


def collect_from_zip(zip_path):
    entries = {}
    with zipfile.ZipFile(zip_path, "r") as zf:
        names = [i.filename.replace("\\", "/") for i in zf.infolist() if not i.is_dir()]
        has_overrides = any(n.startswith("overrides/") for n in names)
        for info in zf.infolist():
            if info.is_dir():
                continue
            raw = info.filename.replace("\\", "/")
            if has_overrides:
                if not raw.startswith("overrides/"):
                    continue
                rel = raw[len("overrides/"):]
            else:
                rel = raw
            if not rel or is_skipped(rel):
                continue
            with zf.open(info, "r") as src:
                entries[rel] = sha1_bytes_stream(src)
    return entries


def collect_from_dir(root_dir):
    overrides = os.path.join(root_dir, "overrides")
    base = overrides if os.path.isdir(overrides) else root_dir
    entries = {}
    for dirpath, dirnames, filenames in os.walk(base):
        dirnames.sort()
        filenames.sort()
        for name in filenames:
            full = os.path.join(dirpath, name)
            rel = os.path.relpath(full, base).replace(os.sep, "/")
            if is_skipped(rel):
                continue
            with open(full, "rb") as src:
                entries[rel] = sha1_bytes_stream(src)
    return entries


def write_manifest(path, entries):
    parent = os.path.dirname(os.path.abspath(path))
    os.makedirs(parent, exist_ok=True)
    fd, tmp_path = tempfile.mkstemp(prefix=".autis-manifest-", dir=parent)
    try:
        with os.fdopen(fd, "w", encoding="utf-8", newline="\n") as out:
            out.write("# Autisnautics stock file SHA-1 manifest\n")
            for rel in sorted(entries):
                out.write(f"{entries[rel]}\t{rel}\n")
        os.replace(tmp_path, path)
    except Exception:
        try:
            os.unlink(tmp_path)
        except OSError:
            pass
        raise


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--pack", required=True, help="Path to serverpack zip or extracted directory")
    parser.add_argument("--server-dir", required=True, help="Path to live server directory")
    parser.add_argument("--output", help="Output manifest path (default: <server-dir>/.autis/stock-sha1.txt)")
    parser.add_argument("--dry-run", action="store_true", help="Print summary without writing manifest")
    args = parser.parse_args()

    if os.path.isdir(args.pack):
        entries = collect_from_dir(args.pack)
    elif os.path.isfile(args.pack):
        entries = collect_from_zip(args.pack)
    else:
        print(f"error: pack path not found: {args.pack}", file=sys.stderr)
        return 1

    match = diff = missing = 0
    for rel, stock_hash in entries.items():
        target = os.path.join(args.server_dir, *rel.split("/"))
        if not os.path.isfile(target):
            missing += 1
        else:
            with open(target, "rb") as src:
                cur_hash = sha1_bytes_stream(src)
            if cur_hash == stock_hash:
                match += 1
            else:
                diff += 1

    out_path = args.output or os.path.join(args.server_dir, ".autis", "stock-sha1.txt")
    print(f"Seeded entries: {len(entries)} (matching live={match}, customized={diff}, missing={missing})")
    if not args.dry_run:
        write_manifest(out_path, entries)
        print(f"Wrote {out_path}")
    return 0


if __name__ == "__main__":
    sys.exit(main())
