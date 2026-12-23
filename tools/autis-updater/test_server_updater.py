#!/usr/bin/env python3
"""Offline tests for UPDATEFROMGITHUB.sh, using fake packs and a fake curl.

Needs Linux (or WSL) with bash, unzip and python3:
  python3 tools/autis-updater/test_server_updater.py

tests/legacy-updaters/ holds released versions that overwrote themselves while
running; they prove the tests reproduce that failure and that servers still
running one can recover.
"""

import glob
import os
import shutil
import stat
import subprocess
import sys
import tempfile
import unittest
import zipfile

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.dirname(os.path.dirname(HERE))
BUILD_PATCH = os.path.join(ROOT, "tools", "build_patch.py")
SCRIPT = os.path.join(ROOT, ".pakku", "server-overrides", "UPDATEFROMGITHUB.sh")
LEGACY = os.path.join(HERE, "tests", "legacy-updaters")
NAME = "UPDATEFROMGITHUB.sh"

CUSTOM = {
    "server.properties": "server-port=28451\n",
    "server_starter.conf": "heap=custom\n",
    "ops.json": '["me"]\n',
    "whitelist.json": '["friend"]\n',
    "banned-players.json": '["griefer"]\n',
}
STOCK = {
    "server.properties": "server-port=25565\n",
    "server_starter.conf": "heap=stock\n",
}
OLD_PACK = {
    ".autis/version.txt": "1.0.0\n",
    "config/a.txt": "old-a",
    "config/remove.txt": "remove-me",
    "mods/keep.jar": "keep",
    "mods/old.jar": "old-mod",
    "start_server.sh": "#!/bin/bash\n",
}
NEW_PACK = {
    ".autis/version.txt": "1.1.0\n",
    "config/a.txt": "new-a",
    "mods/keep.jar": "keep",
    "mods/new.jar": "new-mod",
    "start_server.sh": "#!/bin/bash\n# new\n",
}

FAKE_CURL = """#!/bin/bash
out=
while [ $# -gt 0 ]; do
  case "$1" in -o) out="$2"; shift ;; http*) url="$1" ;; esac
  shift
done
if [ -n "$out" ]; then /bin/cp "$RELEASE_DIR/${url##*/}" "$out"; else cat "$RELEASE_DIR/latest.json"; fi
"""

# Wraps a file command; SIGKILLs the updater just before or just after call KILL_AT.
FAKE_TOOL = """#!/bin/bash
echo x >> "$CALLS"
n=$(wc -l < "$CALLS")
if [ "$KILL_WHEN" = before ] && [ "$n" -eq "$KILL_AT" ]; then kill -9 $PPID; exit 1; fi
%s "$@"; code=$?
if [ "$KILL_WHEN" = after ] && [ "$n" -eq "$KILL_AT" ]; then kill -9 $PPID; fi
exit $code
"""


def read(path):
    with open(path, encoding="utf-8") as handle:
        return handle.read()


def write(path, text, mode=0o644):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8", newline="\n") as handle:
        handle.write(text)
    os.chmod(path, mode)


def make_zip(path, files):
    with zipfile.ZipFile(path, "w") as zf:
        for rel, text in files.items():
            zf.writestr("overrides/" + rel, text)


@unittest.skipUnless(sys.platform.startswith("linux"), "needs Linux or WSL")
class ServerUpdaterTests(unittest.TestCase):
    def setUp(self):
        self.tmp = tempfile.mkdtemp(prefix="autis-server-updater-")
        self.addCleanup(shutil.rmtree, self.tmp, ignore_errors=True)
        self.bin = os.path.join(self.tmp, "bin")
        write(os.path.join(self.bin, "curl"), FAKE_CURL, 0o755)
        self.killbin = os.path.join(self.tmp, "killbin")
        for tool in ("cp", "mv", "rm", "chmod", "mkdir"):
            write(os.path.join(self.killbin, tool), FAKE_TOOL % shutil.which(tool), 0o755)
        self.count = 0

    def release(self, new_script, delta=False):
        """Publish fake release 1.1.0 whose pack ships new_script."""
        rel = os.path.join(self.tmp, "release")
        shutil.rmtree(rel, ignore_errors=True)
        os.makedirs(rel)
        full = "Autisnautics-1.21-1.1.0-serverpack.zip"
        assets = [full]
        make_zip(os.path.join(rel, full), {**NEW_PACK, **STOCK, NAME: new_script})
        if delta:
            base = os.path.join(self.tmp, "base.zip")
            make_zip(base, {**OLD_PACK, "server.properties": "older-stock\n", NAME: "older\n"})
            patch = "Autisnautics-1.21-1.1.0-serverpatch-1.0.0.zip"
            subprocess.run(
                [sys.executable, BUILD_PATCH, "--base", base, "--target", os.path.join(rel, full),
                 "--out", os.path.join(rel, patch), "--base-version", "1.0.0",
                 "--target-version", "1.1.0", "--kind", "server"],
                check=True, capture_output=True)
            assets.append(patch)
        write(os.path.join(rel, "latest.json"),
              '{\n"tag_name": "1.1.0",\n' + ",\n".join('"name": "%s"' % a for a in assets) + "\n}\n")
        self.env = {**os.environ, "RELEASE_DIR": rel, "PATH": self.bin + ":" + os.environ["PATH"]}

    def server(self, script, custom=CUSTOM):
        self.count += 1
        root = os.path.join(self.tmp, "server%d" % self.count)
        for rel, text in {**OLD_PACK, **custom}.items():
            write(os.path.join(root, rel), text)
        write(os.path.join(root, "world/level.dat"), "world")
        write(os.path.join(root, NAME), script, 0o755)
        return root

    def run_updater(self, root, kill_at=None, when="before"):
        env = self.env
        if kill_at:
            calls = os.path.join(root, "..", "calls")
            write(calls, "")
            env = {**env, "PATH": self.killbin + ":" + env["PATH"], "CALLS": calls,
                   "KILL_AT": str(kill_at), "KILL_WHEN": when}
        return subprocess.run(["./" + NAME], cwd=root, env=env, capture_output=True, text=True)

    def assert_custom(self, root, note=""):
        for rel, text in CUSTOM.items():
            self.assertEqual(read(os.path.join(root, rel)), text, "%s %s" % (rel, note))

    def assert_updated(self, root, script, note=""):
        for rel, text in {**NEW_PACK, NAME: script}.items():
            self.assertEqual(read(os.path.join(root, rel)), text, "%s %s" % (rel, note))
        for rel in ("mods/old.jar", "config/remove.txt", "temp_server_update"):
            self.assertFalse(os.path.exists(os.path.join(root, rel)), "%s %s" % (rel, note))
        self.assertEqual(read(os.path.join(root, "world/level.dat")), "world", note)
        self.assertTrue(os.stat(os.path.join(root, NAME)).st_mode & stat.S_IXUSR, note)

    # Any line bash reads from this replacement leaves a "poisoned" file behind.
    POISON = "#!/bin/bash\n" + "\n" * 200 + "touch poisoned\n" * 2000

    def test_legacy_script_runs_its_replacement(self):
        self.release(self.POISON)
        for path in sorted(glob.glob(os.path.join(LEGACY, "*.sh"))):
            with self.subTest(os.path.basename(path)):
                root = self.server(read(path))
                self.run_updater(root)
                self.assertTrue(os.path.exists(os.path.join(root, "poisoned")))

    def test_replacing_script_does_not_affect_running_copy(self):
        for delta in (False, True):
            with self.subTest(delta=delta):
                self.release(self.POISON, delta)
                root = self.server(read(SCRIPT))
                result = self.run_updater(root)
                self.assertEqual((result.returncode, result.stderr), (0, ""), result.stdout)
                self.assertEqual("Applying server delta patch" in result.stdout, delta)
                self.assertFalse(os.path.exists(os.path.join(root, "poisoned")))
                self.assert_custom(root)
                self.assert_updated(root, self.POISON)

    def test_kill_at_every_step_then_retry(self):
        old, new = read(SCRIPT), read(SCRIPT) + "# next version\n"
        for delta in (False, True):
            self.release(new, delta)
            for when in ("before", "after"):
                step = 0
                while True:
                    step += 1
                    note = "delta=%s killed %s step %d" % (delta, when, step)
                    root = self.server(old)
                    killed = self.run_updater(root, step, when).returncode == -9
                    self.assert_custom(root, note)
                    self.assertIn(read(os.path.join(root, NAME)), (old, new), note)
                    if not killed:
                        break
                    result = self.run_updater(root)
                    self.assertEqual(result.returncode, 0, note + result.stdout + result.stderr)
                    self.assert_custom(root, note)
                    self.assert_updated(root, new, note)
                self.assertGreater(step, 8, "the sweep must reach the copy steps")
                print("  delta=%s, killed %s each of %d steps" % (delta, when, step - 1))

    def test_retry_recovers_settings_lost_by_legacy_script(self):
        new = read(SCRIPT)
        self.release(new)
        for path in sorted(glob.glob(os.path.join(LEGACY, "*.sh"))):
            with self.subTest(os.path.basename(path)):
                root = self.server(read(path))
                first = self.run_updater(root)
                print("  %s: exit %d, port line %r, stderr: %s" % (
                    os.path.basename(path), first.returncode,
                    read(os.path.join(root, "server.properties")), first.stderr.strip()[:300]))
                result = self.run_updater(root)
                self.assertEqual(result.returncode, 0, result.stdout + result.stderr)
                self.assert_custom(root)
                self.assert_updated(root, new)
                self.assertEqual(glob.glob(os.path.join(root, "preserved_local_*")), [])

    def test_old_leftover_does_not_revert_newer_settings(self):
        new = read(SCRIPT)
        self.release(new, delta=True)
        root = self.server(new)
        left = os.path.join(root, "preserved_local_20260101_000000")
        for rel in CUSTOM:
            write(os.path.join(left, rel), "months old\n")
        result = self.run_updater(root)
        self.assertEqual(result.returncode, 0, result.stdout + result.stderr)
        self.assert_custom(root)
        self.assert_updated(root, new)
        self.assertEqual(
            read(os.path.join(root, "recovered_local_20260101_000000", "ops.json")), "months old\n")

    def test_missing_settings_get_stock_files(self):
        self.release(read(SCRIPT))
        root = self.server(read(SCRIPT), custom={})
        self.assertEqual(self.run_updater(root).returncode, 0)
        for rel, text in STOCK.items():
            self.assertEqual(read(os.path.join(root, rel)), text)


if __name__ == "__main__":
    unittest.main(verbosity=2)
