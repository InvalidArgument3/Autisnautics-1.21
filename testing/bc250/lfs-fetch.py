#!/usr/bin/env python3
"""Replace Git LFS pointer files in a checkout with the real files, without git-lfs.

The Autisnautics repo keeps its custom companion-mod jars (.pakku/*overrides/mods/*.jar)
in Git LFS. A blade has no git-lfs, so this reads each pointer, downloads the object
from GitHub's LFS media endpoint, checks sha256 + size, and caches it by oid so later
updates (and other refs that reuse the same jar) download nothing.

usage: lfs-fetch.py CHECKOUT_DIR SHA CACHE_DIR [REPO_SLUG] [GLOB ...]
"""
import fnmatch, hashlib, os, shutil, sys, urllib.parse, urllib.request

POINTER_MAGIC = b"version https://git-lfs.github.com/spec/v1"


def parse_pointer(path):
    with open(path, "rb") as f:
        head = f.read(512)
    if not head.startswith(POINTER_MAGIC):
        return None
    oid = size = None
    for line in head.decode("ascii", "replace").splitlines():
        if line.startswith("oid sha256:"):
            oid = line.split(":", 1)[1].strip()
        elif line.startswith("size "):
            size = int(line.split()[1])
    return (oid, size) if oid and size is not None else None


def sha256_file(path):
    h = hashlib.sha256()
    with open(path, "rb") as f:
        for chunk in iter(lambda: f.read(1 << 20), b""):
            h.update(chunk)
    return h.hexdigest()


def download(url, dest):
    tmp = dest + ".part"
    req = urllib.request.Request(url, headers={"User-Agent": "autis-bc250-harness"})
    with urllib.request.urlopen(req, timeout=120) as r, open(tmp, "wb") as out:
        shutil.copyfileobj(r, out, 1 << 20)
    os.replace(tmp, dest)


def main():
    if len(sys.argv) < 4:
        sys.exit(__doc__)
    root, sha, cache = sys.argv[1:4]
    slug = sys.argv[4] if len(sys.argv) > 4 else "InvalidArgument3/Autisnautics-1.21"
    globs = sys.argv[5:] or [".pakku/*overrides/mods/*.jar"]
    os.makedirs(cache, exist_ok=True)
    fetched = reused = 0
    for dirpath, _dirs, files in os.walk(os.path.join(root, ".pakku")):
        for name in files:
            full = os.path.join(dirpath, name)
            rel = os.path.relpath(full, root).replace(os.sep, "/")
            if not any(fnmatch.fnmatch(rel, g) for g in globs):
                continue
            ptr = parse_pointer(full)
            if ptr is None:
                continue
            oid, size = ptr
            obj = os.path.join(cache, oid)
            if not (os.path.isfile(obj) and os.path.getsize(obj) == size):
                url = "https://media.githubusercontent.com/media/%s/%s/%s" % (
                    slug, sha, urllib.parse.quote(rel))
                print("lfs: downloading %s (%d bytes)" % (rel, size), flush=True)
                try:
                    download(url, obj)
                except Exception as e:  # noqa: BLE001
                    sys.exit("lfs: download failed for %s: %s" % (rel, e))
                if os.path.getsize(obj) != size or sha256_file(obj) != oid:
                    os.remove(obj)
                    sys.exit("lfs: checksum mismatch for %s" % rel)
                fetched += 1
            else:
                reused += 1
            shutil.copyfile(obj, full)
    print("lfs: %d downloaded, %d from cache" % (fetched, reused))


if __name__ == "__main__":
    main()
