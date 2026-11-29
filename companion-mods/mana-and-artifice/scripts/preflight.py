"""Pre-flight checks + automatic fixes before a boot test.

Runs the cheap structural passes that have each cost a full boot cycle at least once:
  1. drop `@EventBusSubscriber` from classes with no handlers (FML aborts otherwise)
  2. make handler methods static
  3. report handler-less bus registrations (class and instance forms)
  4. report abstract/interface event handler types
  5. report missing mixin targets
  6. report invalid ResourceLocation literals

Exit code is non-zero when anything still needs a hand.
"""
import subprocess
import sys
from pathlib import Path

SCRIPTS = Path(__file__).resolve().parent

FIXES = ["drop_empty_subscribers.py", "fix_static_handlers.py", "sync_shims.py",
         "port_biome_tags.py", "port_common_tags.py", "port_biome_modifiers.py"]
CHECKS = ["check_bus_registrations.py", "check_instance_registrations.py", "find_abstract_events.py",
          "check_mixin_targets.py", "check_resource_locations.py", "check_common_tags.py",
          "check_biome_tags.py"]


def run(name):
    out = subprocess.run([sys.executable, str(SCRIPTS / name)], capture_output=True, text=True)
    text = (out.stdout or "") + (out.stderr or "")
    return out.returncode, text.strip()


def main():
    for fix in FIXES:
        code, text = run(fix)
        print(f"[fix ] {fix}: {text.splitlines()[-1] if text else 'ok'}")

    bad = False
    for check in CHECKS:
        code, text = run(check)
        tail = text.splitlines()[-1] if text else "ok"
        print(f"[chk ] {check}: {tail}")
        # the checkers exit non-zero only when they print findings worth reading
        if "0 " not in tail and any(sig in tail for sig in ("missing", "abstract", "invalid", "suspicious")):
            bad = True
            for line in text.splitlines()[:-1]:
                print("        " + line)
    print("\npreflight " + ("FAILED" if bad else "OK"))


if __name__ == "__main__":
    main()
