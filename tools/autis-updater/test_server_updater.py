#!/usr/bin/env python3
"""Offline tests for .pakku/server-overrides/UPDATEFROMGITHUB.sh stock-tracked updates.

Run from anywhere:
  python3 tools/autis-updater/test_server_updater.py
"""

import hashlib
import os
import subprocess
import tempfile
import unittest

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.dirname(os.path.dirname(HERE))
UPDATE_SCRIPT = os.path.join(ROOT, ".pakku", "server-overrides", "UPDATEFROMGITHUB.sh")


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


def write_manifest(root, entries):
    lines = ["# Autisnautics stock file SHA-1 manifest"]
    for rel in sorted(entries):
        lines.append(f"{entries[rel]}\t{rel}")
    write_file(root, ".autis/stock-sha1.txt", "\n".join(lines) + "\n")


def read_manifest(root):
    path = os.path.join(root, ".autis", "stock-sha1.txt")
    if not os.path.isfile(path):
        return {}
    out = {}
    with open(path, "r", encoding="utf-8") as handle:
        for raw in handle:
            line = raw.strip()
            if not line or line.startswith("#"):
                continue
            h, rel = line.split("\t", 1)
            out[rel] = h
    return out


def extract_apply_python():
    with open(UPDATE_SCRIPT, "r", encoding="utf-8") as handle:
        text = handle.read()
    marker = "python3 - \"$mode\" \"$stage_dir\" \"$deletions_file\" \".\" \"$STOCK_MANIFEST\" \"$local_only_csv\" \"$managed_csv\" <<'PY'\n"
    start = text.index(marker) + len(marker)
    end = text.index("\nPY\n", start)
    return text[start:end] + "\n"


LOCAL_ONLY_CSV = ",".join([
    "server_starter.conf",
    "server.properties",
    "eula.txt",
    "ops.json",
    "whitelist.json",
    "banned-ips.json",
    "banned-players.json",
    "usercache.json",
])
MANAGED_CSV = "config,defaultconfigs,kubejs,mods,resourcepacks,shaderpacks"


class ServerUpdaterTests(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.apply_py = extract_apply_python()

    def run_apply(self, server_dir, mode, stage_dir, deletions_file=""):
        manifest_path = os.path.join(server_dir, ".autis", "stock-sha1.txt")
        proc = subprocess.run(
            [
                "python3", "-", mode, stage_dir, deletions_file,
                server_dir, manifest_path, LOCAL_ONLY_CSV, MANAGED_CSV,
            ],
            input=self.apply_py,
            capture_output=True,
            text=True,
        )
        self.assertEqual(proc.returncode, 0, proc.stdout + proc.stderr)
        return proc.stdout

    def test_delta_updates_untouched_preserves_custom_across_two_updates(self):
        with tempfile.TemporaryDirectory() as tmp:
            server = os.path.join(tmp, "server")
            write_file(server, "config/stock.toml", b"v1-stock")
            write_file(server, "config/custom.toml", b"local-edit")
            write_file(server, "config/extra-local.toml", b"local-only")
            write_manifest(server, {
                "config/stock.toml": sha1(b"v1-stock"),
                "config/custom.toml": sha1(b"v1-custom"),
            })

            stage1 = os.path.join(tmp, "stage1")
            write_file(stage1, "config/stock.toml", b"v2-stock")
            write_file(stage1, "config/custom.toml", b"v2-custom")
            write_file(stage1, "config/added.toml", b"v2-added")
            self.run_apply(server, "delta", stage1)

            self.assertEqual(read_file(server, "config/stock.toml"), b"v2-stock")
            self.assertEqual(read_file(server, "config/custom.toml"), b"local-edit")
            self.assertEqual(read_file(server, "config/extra-local.toml"), b"local-only")
            self.assertEqual(read_file(server, "config/added.toml"), b"v2-added")
            m = read_manifest(server)
            self.assertEqual(m["config/stock.toml"], sha1(b"v2-stock"))
            self.assertEqual(m["config/custom.toml"], sha1(b"v1-custom"))
            self.assertEqual(m["config/added.toml"], sha1(b"v2-added"))

            # Second update: custom.toml must STILL be protected.
            stage2 = os.path.join(tmp, "stage2")
            write_file(stage2, "config/stock.toml", b"v3-stock")
            write_file(stage2, "config/custom.toml", b"v3-custom")
            self.run_apply(server, "delta", stage2)

            self.assertEqual(read_file(server, "config/stock.toml"), b"v3-stock")
            self.assertEqual(read_file(server, "config/custom.toml"), b"local-edit")

    def test_full_pack_preserves_custom_and_deletes_only_pristine(self):
        with tempfile.TemporaryDirectory() as tmp:
            server = os.path.join(tmp, "server")
            write_file(server, "config/stock.toml", b"v1-stock")
            write_file(server, "config/custom.toml", b"local-edit")
            write_file(server, "config/drop-pristine.toml", b"v1-drop")
            write_file(server, "config/drop-custom.toml", b"local-drop-edit")
            write_file(server, "config/local-extra.toml", b"keep-me")
            write_file(server, "server.properties", b"motd=custom")
            write_manifest(server, {
                "config/stock.toml": sha1(b"v1-stock"),
                "config/custom.toml": sha1(b"v1-custom"),
                "config/drop-pristine.toml": sha1(b"v1-drop"),
                "config/drop-custom.toml": sha1(b"v1-drop-orig"),
            })

            stage = os.path.join(tmp, "full")
            write_file(stage, "config/stock.toml", b"v2-stock")
            write_file(stage, "config/custom.toml", b"v2-custom")
            write_file(stage, "config/new.toml", b"v2-new")
            write_file(stage, "server.properties", b"motd=default")
            self.run_apply(server, "full", stage)

            self.assertEqual(read_file(server, "config/stock.toml"), b"v2-stock")
            self.assertEqual(read_file(server, "config/custom.toml"), b"local-edit")
            self.assertEqual(read_file(server, "config/new.toml"), b"v2-new")
            self.assertFalse(os.path.exists(os.path.join(server, "config", "drop-pristine.toml")))
            self.assertEqual(read_file(server, "config/drop-custom.toml"), b"local-drop-edit")
            self.assertEqual(read_file(server, "config/local-extra.toml"), b"keep-me")
            self.assertEqual(read_file(server, "server.properties"), b"motd=custom")

    def test_delta_deletions_only_remove_pristine(self):
        with tempfile.TemporaryDirectory() as tmp:
            server = os.path.join(tmp, "server")
            write_file(server, "mods/pristine.jar", b"old-jar")
            write_file(server, "mods/edited.jar", b"custom-jar")
            write_file(server, "mods/unknown.jar", b"unknown-jar")
            write_manifest(server, {
                "mods/pristine.jar": sha1(b"old-jar"),
                "mods/edited.jar": sha1(b"orig-jar"),
            })

            stage = os.path.join(tmp, "stage")
            os.makedirs(stage, exist_ok=True)
            dels = os.path.join(tmp, "deletions.txt")
            with open(dels, "w", encoding="utf-8") as handle:
                handle.write("mods/pristine.jar\nmods/edited.jar\nmods/unknown.jar\n")
            self.run_apply(server, "delta", stage, dels)

            self.assertFalse(os.path.exists(os.path.join(server, "mods", "pristine.jar")))
            self.assertEqual(read_file(server, "mods/edited.jar"), b"custom-jar")
            self.assertEqual(read_file(server, "mods/unknown.jar"), b"unknown-jar")

    def test_protected_llm_configs_preserved_and_llm_jars_follow_stock_sha1(self):
        with tempfile.TemporaryDirectory() as tmp:
            server = os.path.join(tmp, "server")
            write_file(server, "config/autisnautics_npc/settings.toml", b"npc-local")
            write_file(server, "config/llmchat-server.toml", b"llm-local")
            write_file(server, "mods/autisnautics_npc-1.0.jar", b"npc-jar-stock")
            write_file(server, "mods/llmchat-1.0.jar", b"llm-jar-local")
            write_manifest(server, {
                "config/autisnautics_npc/settings.toml": sha1(b"npc-local"),
                "config/llmchat-server.toml": sha1(b"llm-local"),
                "mods/autisnautics_npc-1.0.jar": sha1(b"npc-jar-stock"),
                "mods/llmchat-1.0.jar": sha1(b"llm-jar-stock"),
            })

            stage = os.path.join(tmp, "stage")
            write_file(stage, "config/autisnautics_npc/settings.toml", b"npc-upstream")
            write_file(stage, "config/llmchat-server.toml", b"llm-upstream")
            write_file(stage, "config/llmchat-new.toml", b"llm-new")
            write_file(stage, "mods/autisnautics_npc-1.0.jar", b"npc-jar-upstream")
            write_file(stage, "mods/llmchat-1.0.jar", b"llm-jar-upstream")
            self.run_apply(server, "full", stage)

            self.assertEqual(read_file(server, "config/autisnautics_npc/settings.toml"), b"npc-local")
            self.assertEqual(read_file(server, "config/llmchat-server.toml"), b"llm-local")
            self.assertEqual(read_file(server, "config/llmchat-new.toml"), b"llm-new")
            self.assertEqual(read_file(server, "mods/autisnautics_npc-1.0.jar"), b"npc-jar-upstream")
            self.assertEqual(read_file(server, "mods/llmchat-1.0.jar"), b"llm-jar-local")

    def test_missing_manifest_is_conservative_and_records_identical(self):
        with tempfile.TemporaryDirectory() as tmp:
            server = os.path.join(tmp, "server")
            write_file(server, "config/same.toml", b"identical")
            write_file(server, "config/diff.toml", b"local-version")

            stage = os.path.join(tmp, "stage")
            write_file(stage, "config/same.toml", b"identical")
            write_file(stage, "config/diff.toml", b"upstream-version")
            write_file(stage, "config/missing.toml", b"new-file")
            self.run_apply(server, "full", stage)

            self.assertEqual(read_file(server, "config/same.toml"), b"identical")
            self.assertEqual(read_file(server, "config/diff.toml"), b"local-version")
            self.assertEqual(read_file(server, "config/missing.toml"), b"new-file")
            m = read_manifest(server)
            self.assertEqual(m["config/same.toml"], sha1(b"identical"))
            self.assertEqual(m["config/missing.toml"], sha1(b"new-file"))
            self.assertNotIn("config/diff.toml", m)


if __name__ == "__main__":
    unittest.main(verbosity=2)
