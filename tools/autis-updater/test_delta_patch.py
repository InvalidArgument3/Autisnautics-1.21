#!/usr/bin/env python3
"""Offline tests for delta patch generation and Updater.java patch application.

Run from anywhere:
  python3 tools/autis-updater/test_delta_patch.py
"""

import hashlib
import json
import os
import shutil
import subprocess
import sys
import tempfile
import unittest
import zipfile

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.dirname(os.path.dirname(HERE))
BUILD_PATCH = os.path.join(ROOT, "tools", "build_patch.py")
UPDATER_JAVA = os.path.join(HERE, "Updater.java")
HARNESS_JAVA = os.path.join(HERE, "tests", "PatchTestHarness.java")


def sha1(data):
    return hashlib.sha1(data).hexdigest()


def write_file(root, rel, data):
    path = os.path.join(root, *rel.split("/"))
    os.makedirs(os.path.dirname(path), exist_ok=True)
    if isinstance(data, str):
        data = data.encode("utf-8")
    with open(path, "wb") as handle:
        handle.write(data)


def read_file(root, rel):
    with open(os.path.join(root, *rel.split("/")), "rb") as handle:
        return handle.read()


def make_zip_from_dir(root, zip_path, prefix="", date_time=(2021, 2, 3, 4, 5, 6)):
    with zipfile.ZipFile(zip_path, "w", zipfile.ZIP_DEFLATED) as zf:
        for dirpath, dirnames, filenames in os.walk(root):
            dirnames.sort()
            filenames.sort()
            for filename in filenames:
                full = os.path.join(dirpath, filename)
                rel = os.path.relpath(full, root).replace(os.sep, "/")
                info = zipfile.ZipInfo(prefix + rel, date_time=date_time)
                info.compress_type = zipfile.ZIP_DEFLATED
                info.external_attr = 0o100644 << 16
                with open(full, "rb") as handle:
                    zf.writestr(info, handle.read())


def build_patch(base, target, out, base_version, target_version, kind="client"):
    subprocess.run(
        [
            sys.executable, BUILD_PATCH,
            "--base", base, "--target", target, "--out", out,
            "--base-version", base_version, "--target-version", target_version,
            "--kind", kind,
        ],
        check=True,
        capture_output=True,
        text=True,
    )


def rewrite_zip(src, dst, replace=None, drop=()):
    replace = replace or {}
    with zipfile.ZipFile(src) as zin, zipfile.ZipFile(dst, "w", zipfile.ZIP_DEFLATED) as zout:
        for info in zin.infolist():
            if info.filename in drop:
                continue
            data = replace.get(info.filename, zin.read(info.filename))
            zout.writestr(info, data)


def make_base_tree(root, version="1.0.0"):
    write_file(root, ".autis/version.txt", version + "\n")
    write_file(root, "mods/keep.jar", b"keep-mod")
    write_file(root, "mods/old.jar", b"old-mod")
    write_file(root, "config/a.txt", b"old-a")
    write_file(root, "config/remove.txt", b"remove-me")
    write_file(root, "autis/extra.txt", b"updater-sidecar")
    write_file(root, "saves/world.dat", b"precious-world")
    write_file(root, "logs/latest.log", b"log-line")
    write_file(root, "options.txt", b"local-options")


def make_target_tree(root, version="1.1.0"):
    write_file(root, ".autis/version.txt", version + "\n")
    write_file(root, "mods/keep.jar", b"keep-mod")
    write_file(root, "mods/new.jar", b"new-mod")
    write_file(root, "config/a.txt", b"new-a")
    write_file(root, "config/b.txt", b"new-b")
    write_file(root, "autis/extra.txt", b"changed-by-pack-but-protected")
    write_file(root, "saves/world.dat", b"changed-by-pack-but-protected")
    write_file(root, "logs/latest.log", b"log-line")
    write_file(root, "options.txt", b"local-options")


class DeltaPatchTests(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.compile_dir = tempfile.mkdtemp(prefix="autis-patch-test-")
        javac = os.environ.get("JAVAC", "javac")
        subprocess.run(
            [javac, "--release", "21", "-encoding", "UTF-8", "-d", cls.compile_dir,
             UPDATER_JAVA, HARNESS_JAVA],
            check=True,
            capture_output=True,
            text=True,
        )
        cls.java = os.environ.get("JAVA", "java")

    @classmethod
    def tearDownClass(cls):
        shutil.rmtree(cls.compile_dir, ignore_errors=True)

    def run_harness(self, args):
        return subprocess.run(
            [self.java, "-cp", self.compile_dir, "PatchTestHarness"] + args,
            capture_output=True,
            text=True,
        )

    def make_client_patch(self, tmp, base_version="1.0.0", target_version="1.1.0"):
        base = os.path.join(tmp, "base")
        target = os.path.join(tmp, "target")
        make_base_tree(base, base_version)
        make_target_tree(target, target_version)
        base_zip = os.path.join(tmp, "base.zip")
        target_zip = os.path.join(tmp, "target.zip")
        make_zip_from_dir(base, base_zip)
        make_zip_from_dir(target, target_zip)
        patch = os.path.join(tmp, "patch.zip")
        build_patch(base_zip, target_zip, patch, base_version, target_version)
        return patch, base_zip, target_zip

    def make_game_dir(self, tmp, version="1.0.0"):
        game = os.path.join(tmp, "game")
        make_base_tree(game, version)
        return game

    def test_build_patch_diff_hashes_and_determinism(self):
        with tempfile.TemporaryDirectory() as tmp:
            patch1, base_zip, target_zip = self.make_client_patch(tmp)
            patch2 = os.path.join(tmp, "patch2.zip")
            build_patch(base_zip, target_zip, patch2, "1.0.0", "1.1.0")
            with open(patch1, "rb") as a, open(patch2, "rb") as b:
                self.assertEqual(a.read(), b.read(), "patch zip must be deterministic")

            with zipfile.ZipFile(patch1) as zf:
                names = sorted(zf.namelist())
                manifest = json.loads(zf.read("patch-manifest.json"))
                self.assertEqual(manifest["format"], 1)
                self.assertEqual(manifest["kind"], "client")
                self.assertEqual(manifest["algorithm"], "sha1")
                self.assertEqual(manifest["baseVersion"], "1.0.0")
                self.assertEqual(manifest["targetVersion"], "1.1.0")
                changed = {item["path"]: item for item in manifest["files"]}
                self.assertEqual(
                    sorted(changed),
                    ["autis/extra.txt", "config/a.txt", "config/b.txt",
                     "mods/new.jar", "saves/world.dat"],
                )
                self.assertEqual(
                    manifest["deletions"],
                    ["config/remove.txt", "mods/old.jar"],
                )
                for path, item in changed.items():
                    payload = zf.read("files/" + path)
                    self.assertEqual(item["sha1"], sha1(payload))
                    self.assertEqual(item["size"], len(payload))
                self.assertEqual(zf.read(".autis/version.txt"), b"1.1.0\n")
                self.assertIn("patch-manifest.json", names)
                self.assertNotIn("files/mods/keep.jar", names)
                self.assertNotIn("files/.autis/version.txt", names)

            # Directory inputs produce the same diff.
            patch3 = os.path.join(tmp, "patch3.zip")
            build_patch(os.path.join(tmp, "base"), os.path.join(tmp, "target"),
                        patch3, "1.0.0", "1.1.0")
            with zipfile.ZipFile(patch1) as a, zipfile.ZipFile(patch3) as b:
                self.assertEqual(json.loads(a.read("patch-manifest.json")),
                                 json.loads(b.read("patch-manifest.json")))

    def test_server_patch_strips_overrides_tree(self):
        with tempfile.TemporaryDirectory() as tmp:
            base = os.path.join(tmp, "base")
            target = os.path.join(tmp, "target")
            write_file(base, "overrides/config/server.toml", b"old")
            write_file(base, "overrides/mods/old.jar", b"old-mod")
            write_file(base, "overrides/.autis/version.txt", b"1.0.0\n")
            write_file(base, "manifest.json", b"{}")
            write_file(target, "overrides/config/server.toml", b"new")
            write_file(target, "overrides/mods/new.jar", b"new-mod")
            write_file(target, "overrides/.autis/version.txt", b"1.1.0\n")
            write_file(target, "manifest.json", b"{\"changed\":true}")
            base_zip = os.path.join(tmp, "server-base.zip")
            target_zip = os.path.join(tmp, "server-target.zip")
            with zipfile.ZipFile(base_zip, "w", zipfile.ZIP_DEFLATED) as zf:
                for dirpath, _dirs, files in os.walk(base):
                    for filename in sorted(files):
                        full = os.path.join(dirpath, filename)
                        zf.write(full, os.path.relpath(full, base).replace(os.sep, "/"))
            with zipfile.ZipFile(target_zip, "w", zipfile.ZIP_DEFLATED) as zf:
                for dirpath, _dirs, files in os.walk(target):
                    for filename in sorted(files):
                        full = os.path.join(dirpath, filename)
                        zf.write(full, os.path.relpath(full, target).replace(os.sep, "/"))
            patch = os.path.join(tmp, "server-patch.zip")
            build_patch(base_zip, target_zip, patch, "1.0.0", "1.1.0", kind="server")
            with zipfile.ZipFile(patch) as zf:
                manifest = json.loads(zf.read("patch-manifest.json"))
                self.assertEqual(manifest["kind"], "server")
                self.assertEqual([f["path"] for f in manifest["files"]],
                                 ["config/server.toml", "mods/new.jar"])
                self.assertEqual(manifest["deletions"], ["mods/old.jar"])
                self.assertEqual(zf.read(".autis/version.txt"), b"1.1.0\n")

    def test_apply_patch_valid_changed_added_removed_and_safety(self):
        with tempfile.TemporaryDirectory() as tmp:
            patch, _base_zip, _target_zip = self.make_client_patch(tmp)
            game = self.make_game_dir(tmp)
            result = self.run_harness([
                "apply", patch, game, "1.1.0", "1.0.0",
            ])
            self.assertEqual(result.returncode, 0, result.stdout + result.stderr)
            self.assertEqual(read_file(game, "config/a.txt"), b"new-a")
            self.assertEqual(read_file(game, "config/b.txt"), b"new-b")
            self.assertFalse(os.path.exists(os.path.join(game, "config", "remove.txt")))
            self.assertEqual(read_file(game, "mods/new.jar"), b"new-mod")
            self.assertFalse(os.path.exists(os.path.join(game, "mods", "old.jar")))
            self.assertEqual(read_file(game, "mods/keep.jar"), b"keep-mod")
            self.assertEqual(read_file(game, "saves/world.dat"), b"precious-world")
            self.assertEqual(read_file(game, "logs/latest.log"), b"log-line")
            self.assertEqual(read_file(game, "options.txt"), b"local-options")
            self.assertEqual(read_file(game, "autis/extra.txt"), b"updater-sidecar")
            self.assertEqual(read_file(game, ".autis/version.txt"), b"1.1.0\n")
            backups = os.path.join(game, ".autis", "backups")
            self.assertTrue(os.path.isdir(backups))
            self.assertTrue(any(name.startswith("1.1.0-") for name in os.listdir(backups)))
            applied = read_file(game, ".autis/applied.txt").decode("utf-8")
            self.assertIn("config/a.txt\t", applied)
            self.assertNotIn("config/remove.txt", applied)

    def test_apply_patch_wrong_base_fails_without_changes(self):
        with tempfile.TemporaryDirectory() as tmp:
            patch, _b, _t = self.make_client_patch(tmp)
            game = self.make_game_dir(tmp, version="0.9.0")
            before = read_file(game, "config/a.txt")
            result = self.run_harness(["apply", patch, game, "1.1.0", "0.9.0"])
            self.assertNotEqual(result.returncode, 0)
            self.assertIn("does not match installed", result.stdout)
            self.assertEqual(read_file(game, "config/a.txt"), before)
            self.assertFalse(os.path.exists(os.path.join(game, "config", "b.txt")))
            self.assertEqual(read_file(game, ".autis/version.txt"), b"0.9.0\n")

    def test_apply_patch_corrupt_hash_fails_without_changes(self):
        with tempfile.TemporaryDirectory() as tmp:
            patch, _b, _t = self.make_client_patch(tmp)
            corrupted = os.path.join(tmp, "corrupt.zip")
            rewrite_zip(patch, corrupted, replace={"files/config/a.txt": b"XXXXX"})
            game = self.make_game_dir(tmp)
            result = self.run_harness(["apply", corrupted, game, "1.1.0", "1.0.0"])
            self.assertNotEqual(result.returncode, 0)
            self.assertIn("hash mismatch", result.stdout)
            self.assertEqual(read_file(game, "config/a.txt"), b"old-a")
            self.assertFalse(os.path.exists(os.path.join(game, "config", "b.txt")))
            self.assertEqual(read_file(game, ".autis/version.txt"), b"1.0.0\n")

    def test_apply_patch_path_traversal_rejected(self):
        with tempfile.TemporaryDirectory() as tmp:
            patch, _b, _t = self.make_client_patch(tmp)
            evil = os.path.join(tmp, "evil.zip")
            manifest_bytes = json.dumps({
                "format": 1,
                "kind": "client",
                "algorithm": "sha1",
                "baseVersion": "1.0.0",
                "targetVersion": "1.1.0",
                "files": [{"path": "../evil.txt", "sha1": sha1(b"evil"), "size": 4}],
                "deletions": ["../gone.txt"],
            }).encode("utf-8")
            with zipfile.ZipFile(evil, "w", zipfile.ZIP_DEFLATED) as zf:
                zf.writestr("patch-manifest.json", manifest_bytes)
                zf.writestr(".autis/version.txt", b"1.1.0\n")
                zf.writestr("files/../evil.txt", b"evil")
            game = self.make_game_dir(tmp)
            result = self.run_harness(["apply", evil, game, "1.1.0", "1.0.0"])
            self.assertNotEqual(result.returncode, 0)
            self.assertIn("unsafe patch path", result.stdout)
            self.assertFalse(os.path.exists(os.path.join(tmp, "evil.txt")))
            self.assertEqual(read_file(game, "config/a.txt"), b"old-a")

            # A traversal inside the zip payload entry is rejected too.
            evil2 = os.path.join(tmp, "evil2.zip")
            manifest_bytes = json.dumps({
                "format": 1,
                "kind": "client",
                "algorithm": "sha1",
                "baseVersion": "1.0.0",
                "targetVersion": "1.1.0",
                "files": [{"path": "config/x.txt", "sha1": sha1(b"evil"), "size": 4}],
                "deletions": [],
            }).encode("utf-8")
            with zipfile.ZipFile(evil2, "w", zipfile.ZIP_DEFLATED) as zf:
                zf.writestr("patch-manifest.json", manifest_bytes)
                zf.writestr(".autis/version.txt", b"1.1.0\n")
                zf.writestr("files/../../evil2.txt", b"evil")
            result = self.run_harness(["apply", evil2, game, "1.1.0", "1.0.0"])
            self.assertNotEqual(result.returncode, 0)
            self.assertIn("unsafe patch path", result.stdout)
            self.assertFalse(os.path.exists(os.path.join(tmp, "evil2.txt")))

    def test_server_script_patch_verifier_accepts_valid_and_rejects_bad(self):
        with tempfile.TemporaryDirectory() as tmp:
            base = os.path.join(tmp, "base")
            target = os.path.join(tmp, "target")
            write_file(base, "overrides/config/server.toml", b"old")
            write_file(base, "overrides/mods/old.jar", b"old-mod")
            write_file(base, "overrides/.autis/version.txt", b"1.0.0\n")
            write_file(target, "overrides/config/server.toml", b"new")
            write_file(target, "overrides/mods/new.jar", b"new-mod")
            write_file(target, "overrides/.autis/version.txt", b"1.1.0\n")
            base_zip = os.path.join(tmp, "server-base.zip")
            target_zip = os.path.join(tmp, "server-target.zip")
            make_zip_from_dir(base, base_zip)
            make_zip_from_dir(target, target_zip)
            patch = os.path.join(tmp, "server-patch.zip")
            build_patch(base_zip, target_zip, patch, "1.0.0", "1.1.0", kind="server")

            script = os.path.join(ROOT, ".pakku", "server-overrides", "UPDATEFROMGITHUB.sh")
            with open(script, encoding="utf-8") as handle:
                text = handle.read()
            marker = "python3 - \"$patch_zip\" \"$stage_dir\" \"$deletions_file\" \"$INSTALLED_VERSION\" \"$LATEST_VERSION\" <<'PY'\n"
            start = text.index(marker) + len(marker)
            end = text.index("\nPY\n", start)
            verifier = text[start:end] + "\n"

            stage = os.path.join(tmp, "stage")
            deletions = os.path.join(tmp, "deletions.txt")
            ok = subprocess.run(
                [sys.executable, "-", patch, stage, deletions, "1.0.0", "1.1.0"],
                input=verifier, capture_output=True, text=True,
            )
            self.assertEqual(ok.returncode, 0, ok.stderr)
            self.assertEqual(read_file(stage, "config/server.toml"), b"new")
            self.assertEqual(read_file(stage, "mods/new.jar"), b"new-mod")
            with open(deletions, encoding="utf-8") as handle:
                self.assertEqual(handle.read().splitlines(), ["mods/old.jar"])

            corrupted = os.path.join(tmp, "corrupt-server.zip")
            rewrite_zip(patch, corrupted, replace={"files/config/server.toml": b"XXX"})
            bad = subprocess.run(
                [sys.executable, "-", corrupted, os.path.join(tmp, "stage2"),
                 os.path.join(tmp, "del2.txt"), "1.0.0", "1.1.0"],
                input=verifier, capture_output=True, text=True,
            )
            self.assertNotEqual(bad.returncode, 0)
            self.assertIn("hash mismatch", bad.stderr)

            wrong_base = subprocess.run(
                [sys.executable, "-", patch, os.path.join(tmp, "stage3"),
                 os.path.join(tmp, "del3.txt"), "0.9.0", "1.1.0"],
                input=verifier, capture_output=True, text=True,
            )
            self.assertNotEqual(wrong_base.returncode, 0)
            self.assertIn("base version", wrong_base.stderr)

    def test_fallback_to_full_zip_on_patch_failure(self):
        with tempfile.TemporaryDirectory() as tmp:
            patch, _base_zip, target_zip = self.make_client_patch(tmp)
            corrupted = os.path.join(tmp, "corrupt.zip")
            rewrite_zip(patch, corrupted, replace={"files/config/a.txt": b"XXXXX"})
            game = self.make_game_dir(tmp)
            full = os.path.join(tmp, "full.zip")
            make_zip_from_dir(os.path.join(tmp, "target"), full)
            result = self.run_harness([
                "fallback", corrupted, full, game, "1.1.0", "1.0.0",
            ])
            self.assertEqual(result.returncode, 0, result.stdout + result.stderr)
            self.assertIn("FULL", result.stdout)
            self.assertEqual(read_file(game, "config/a.txt"), b"new-a")
            self.assertEqual(read_file(game, "config/b.txt"), b"new-b")
            self.assertEqual(read_file(game, "mods/new.jar"), b"new-mod")
            self.assertEqual(read_file(game, "saves/world.dat"), b"precious-world")
            self.assertEqual(read_file(game, ".autis/version.txt"), b"1.1.0\n")

    def test_fallback_prefers_valid_patch(self):
        with tempfile.TemporaryDirectory() as tmp:
            patch, _base_zip, _target_zip = self.make_client_patch(tmp)
            game = self.make_game_dir(tmp)
            full = os.path.join(tmp, "full.zip")
            make_zip_from_dir(os.path.join(tmp, "target"), full)
            result = self.run_harness([
                "fallback", patch, full, game, "1.1.0", "1.0.0",
            ])
            self.assertEqual(result.returncode, 0, result.stdout + result.stderr)
            self.assertIn("PATCH", result.stdout)
            self.assertEqual(read_file(game, "config/a.txt"), b"new-a")
            self.assertEqual(read_file(game, "config/b.txt"), b"new-b")
            self.assertEqual(read_file(game, ".autis/version.txt"), b"1.1.0\n")

    def test_fallback_on_wrong_base(self):
        with tempfile.TemporaryDirectory() as tmp:
            patch, _base_zip, target_zip = self.make_client_patch(tmp)
            game = self.make_game_dir(tmp, version="0.9.0")
            full = os.path.join(tmp, "full.zip")
            make_zip_from_dir(os.path.join(tmp, "target"), full)
            result = self.run_harness([
                "fallback", patch, full, game, "1.1.0", "0.9.0",
            ])
            self.assertEqual(result.returncode, 0, result.stdout + result.stderr)
            self.assertIn("FULL", result.stdout)
            self.assertEqual(read_file(game, "config/a.txt"), b"new-a")
            self.assertEqual(read_file(game, ".autis/version.txt"), b"1.1.0\n")


if __name__ == "__main__":
    unittest.main(verbosity=2)
