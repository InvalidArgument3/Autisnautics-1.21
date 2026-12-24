#!/usr/bin/env python3
"""Build a deterministic delta patch between two modpack trees.

The diff is entry-by-entry (path + SHA-1 + size), never a zip-level binary
diff.  Only added/changed files are stored in the patch, plus the list of
removed paths, a manifest and the target .autis/version.txt.

Patch zip layout (all names use forward slashes):

  patch-manifest.json      JSON:
      {
        "format": 1,
        "kind": "client" | "server",
        "algorithm": "sha1",
        "baseVersion": "...",
        "targetVersion": "...",
        "files": [{"path": "...", "sha1": "...", "size": 123}, ...],
        "deletions": ["path", ...]
      }
  .autis/version.txt       targetVersion + "\n"
  files/<path>             content of each added/changed file

`<path>` is relative to the instance/game root for client patches and to the
server root (the server pack's overrides/ tree) for server patches.  The
version stamp is intentionally not part of `files`/`deletions`; it is always
shipped as `.autis/version.txt` and written last by the installers.

Output is deterministic: entries are sorted, timestamps and permissions are
fixed, and the manifest JSON is canonical (sorted keys, compact separators).

Usage:
  python3 tools/build_patch.py \
      --base <previous client zip or dir> \
      --target <new client zip or dir> \
      --out <patch zip> \
      --base-version 0.1.154 --target-version 0.1.155 \
      --kind client
"""

import argparse
import hashlib
import json
import os
import sys
import zipfile

VERSION_STAMP = ".autis/version.txt"
FIXED_DATE = (2020, 1, 1, 0, 0, 0)


def fail(message):
    raise SystemExit("build_patch: " + message)


def norm_rel(raw):
    name = raw.replace("\\", "/")
    while name.startswith("./"):
        name = name[2:]
    if not name or name.startswith("/") or ":" in name or "\x00" in name:
        raise ValueError("unsafe path in tree: %r" % raw)
    parts = name.split("/")
    if any(part in ("", ".", "..") for part in parts):
        raise ValueError("unsafe path in tree: %r" % raw)
    return name


def hash_stream(stream):
    digest = hashlib.sha1()
    size = 0
    while True:
        chunk = stream.read(1024 * 1024)
        if not chunk:
            break
        digest.update(chunk)
        size += len(chunk)
    return digest.hexdigest(), size


class Tree:
    """Read-only view of a directory or zip with normalized relative paths."""

    def __init__(self, path, kind):
        self.path = path
        self.kind = kind
        self.zf = None
        self.files = {}
        self._open()

    def _open(self):
        if os.path.isdir(self.path):
            root = os.path.abspath(self.path)
            for dirpath, dirnames, filenames in os.walk(root):
                dirnames.sort()
                filenames.sort()
                for filename in filenames:
                    full = os.path.join(dirpath, filename)
                    rel = os.path.relpath(full, root).replace(os.sep, "/")
                    rel = norm_rel(rel)
                    if rel == VERSION_STAMP:
                        continue
                    self.files[rel] = full
            return

        zf = zipfile.ZipFile(self.path)
        self.zf = zf
        raw = []
        for info in zf.infolist():
            if info.is_dir():
                continue
            name = info.filename.replace("\\", "/")
            while name.startswith("./"):
                name = name[2:]
            raw.append((name, info))

        override_names = None
        if self.kind == "server":
            if any(name.startswith("overrides/") for name, _ in raw):
                override_names = [
                    (name[len("overrides/"):], info)
                    for name, info in raw
                    if name.startswith("overrides/")
                ]
        entries = override_names if override_names is not None else raw
        for name, info in entries:
            rel = norm_rel(name)
            if rel == VERSION_STAMP:
                continue
            if rel in self.files:
                fail("duplicate entry %r in %s" % (rel, self.path))
            self.files[rel] = info

    def close(self):
        if self.zf is not None:
            self.zf.close()

    def digest(self, rel):
        target = self.files[rel]
        if self.zf is None:
            with open(target, "rb") as handle:
                return hash_stream(handle)
        with self.zf.open(target) as handle:
            return hash_stream(handle)

    def copy_to(self, rel, handle):
        target = self.files[rel]
        if self.zf is None:
            with open(target, "rb") as src:
                while True:
                    chunk = src.read(1024 * 1024)
                    if not chunk:
                        break
                    handle.write(chunk)
        else:
            with self.zf.open(target) as src:
                while True:
                    chunk = src.read(1024 * 1024)
                    if not chunk:
                        break
                    handle.write(chunk)


def add_bytes(zout, name, data):
    info = zipfile.ZipInfo(name, date_time=FIXED_DATE)
    info.compress_type = zipfile.ZIP_DEFLATED
    info.create_system = 3
    info.external_attr = 0o100644 << 16
    zout.writestr(info, data, compress_type=zipfile.ZIP_DEFLATED, compresslevel=9)


def add_file_from(zout, name, tree, rel):
    # Already-compressed archives (e.g. mod jars) waste CPU when re-deflated.
    compress_type = zipfile.ZIP_STORED if name.lower().endswith((".jar", ".zip", ".gz", ".png", ".ogg")) else zipfile.ZIP_DEFLATED
    info = zipfile.ZipInfo(name, date_time=FIXED_DATE)
    info.compress_type = compress_type
    info.create_system = 3
    info.external_attr = 0o100644 << 16
    with zout.open(info, "w", force_zip64=True) as handle:
        tree.copy_to(rel, handle)


def clean_version(value, label):
    value = (value or "").strip()
    if not value or "\n" in value or "\r" in value:
        fail("%s version is missing" % label)
    try:
        value.encode("ascii")
    except UnicodeEncodeError:
        fail("%s version must be ASCII" % label)
    return value


def build_patch(base_path, target_path, out_path, base_version, target_version, kind):
    base_version = clean_version(base_version, "base")
    target_version = clean_version(target_version, "target")
    base = Tree(base_path, kind)
    try:
        target = Tree(target_path, kind)
        try:
            base_hashes = {}
            for rel in sorted(base.files):
                base_hashes[rel] = base.digest(rel)
            target_hashes = {}
            for rel in sorted(target.files):
                target_hashes[rel] = target.digest(rel)

            changed = []
            for rel in sorted(target_hashes):
                if rel not in base_hashes or base_hashes[rel] != target_hashes[rel]:
                    sha1, size = target_hashes[rel]
                    changed.append((rel, sha1, size))
            deletions = [rel for rel in sorted(base_hashes) if rel not in target_hashes]

            manifest = {
                "format": 1,
                "kind": kind,
                "algorithm": "sha1",
                "baseVersion": base_version,
                "targetVersion": target_version,
                "files": [
                    {"path": rel, "sha1": sha1, "size": size}
                    for rel, sha1, size in changed
                ],
                "deletions": deletions,
            }
            manifest_bytes = (
                json.dumps(manifest, sort_keys=True, separators=(",", ":"), ensure_ascii=True)
                + "\n"
            ).encode("utf-8")

            out_dir = os.path.dirname(os.path.abspath(out_path))
            if out_dir:
                os.makedirs(out_dir, exist_ok=True)
            tmp_path = out_path + ".tmp"
            with zipfile.ZipFile(tmp_path, "w", zipfile.ZIP_DEFLATED, allowZip64=True) as zout:
                add_bytes(zout, "patch-manifest.json", manifest_bytes)
                add_bytes(zout, VERSION_STAMP, (target_version + "\n").encode("ascii"))
                for rel, _sha1, _size in changed:
                    add_file_from(zout, "files/" + rel, target, rel)
            os.replace(tmp_path, out_path)
            return manifest
        finally:
            target.close()
    finally:
        base.close()


def main(argv=None):
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("--base", required=True, help="previous release tree (zip or directory)")
    parser.add_argument("--target", required=True, help="new release tree (zip or directory)")
    parser.add_argument("--out", required=True, help="patch zip to write")
    parser.add_argument("--base-version", required=True)
    parser.add_argument("--target-version", required=True)
    parser.add_argument("--kind", choices=("client", "server"), default="client")
    args = parser.parse_args(argv)
    manifest = build_patch(
        args.base, args.target, args.out,
        args.base_version, args.target_version, args.kind,
    )
    total = sum(item["size"] for item in manifest["files"])
    print(
        "built %s (%s -> %s, %d changed/added files, %d deletions, %d payload bytes)"
        % (args.out, manifest["baseVersion"], manifest["targetVersion"],
           len(manifest["files"]), len(manifest["deletions"]), total)
    )


if __name__ == "__main__":
    main()
