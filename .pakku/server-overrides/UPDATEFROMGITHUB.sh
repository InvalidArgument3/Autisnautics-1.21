#!/bin/bash

# Colors for output
RED='\033[0;31m'
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
NC='\033[0m' # No Color

# Configuration
GITHUB_REPO="InvalidArgument3/Autisnautics-1.21"

TEMP_DIR="./temp_server_update"
OVERRIDES_BACKUP="./overrides_backup_$(date +%Y%m%d_%H%M%S)"
PRESERVE_DIR="./preserved_local_$(date +%Y%m%d_%H%M%S)"
STOCK_MANIFEST="./.autis/stock-sha1.txt"

# Files to preserve from local server (never overwrite from update)
LOCAL_ONLY_FILES=(
  "server_starter.conf"
  "server.properties"
  "eula.txt"
  "ops.json"
  "whitelist.json"
  "banned-ips.json"
  "banned-players.json"
  "usercache.json"
)

# Folders backed up before an update and eligible for managed deletions
FOLDERS_TO_REPLACE=("config" "defaultconfigs" "kubejs" "mods" "resourcepacks" "shaderpacks")

BACKUP_DONE=false
INSTALLED_VERSION=""
LATEST_VERSION=""
SERVER_ZIP=""
DOWNLOAD_URL=""
PATCH_NAME=""
PATCH_READY=false

is_local_only() {
  local rel="$1" f
  for f in "${LOCAL_ONLY_FILES[@]}"; do
    if [ "$rel" = "$f" ]; then
      return 0
    fi
  done
  return 1
}

is_never_touch() {
  local rel="$1"
  case "$rel" in
    .autis/*|autis/*|logs/*|crash-reports/*|backups/*|world|world/*|world_*|world_*/*)
      return 0
      ;;
  esac
  return 1
}

is_protected_llm() {
  local rel="$1"
  case "$rel" in
    config/autisnautics_npc*|config/llmchat*|mods/autisnautics_npc*.jar|mods/llmchat*.jar)
      return 0
      ;;
  esac
  return 1
}

cleanup() {
  echo -e "${YELLOW}Cleaning up temporary files...${NC}"
  rm -rf "$TEMP_DIR"
}

# Verify and extract a server patch into $TEMP_DIR/patch_stage. Writes deletions
# to $TEMP_DIR/patch_deletions.txt. Never touches the live server tree.
stage_server_patch() {
  local patch_zip="$1"
  local stage_dir="$TEMP_DIR/patch_stage"
  local deletions_file="$TEMP_DIR/patch_deletions.txt"
  command -v python3 >/dev/null 2>&1 || return 1
  python3 - "$patch_zip" "$stage_dir" "$deletions_file" "$INSTALLED_VERSION" "$LATEST_VERSION" <<'PY'
import hashlib, json, os, sys, zipfile

patch_zip, stage_dir, deletions_file, installed, latest = sys.argv[1:6]

def fail(msg):
    print("patch rejected: " + msg, file=sys.stderr)
    sys.exit(1)

def safe_rel(raw):
    if not isinstance(raw, str) or not raw:
        fail("empty path")
    name = raw.replace("\\", "/")
    if name.startswith("/") or ":" in name or "\x00" in name:
        fail("unsafe path: " + raw)
    for part in name.split("/"):
        if part in ("", ".", ".."):
            fail("unsafe path: " + raw)
    return name

with zipfile.ZipFile(patch_zip) as zf:
    names = [i.filename.replace("\\", "/") for i in zf.infolist() if not i.is_dir()]
    if len(names) != len(set(names)):
        fail("duplicate zip entries")
    if "patch-manifest.json" not in names:
        fail("missing patch-manifest.json")
    if ".autis/version.txt" not in names:
        fail("missing .autis/version.txt")
    manifest = json.loads(zf.read("patch-manifest.json").decode("utf-8"))
    if manifest.get("format") != 1:
        fail("unsupported patch format")
    if manifest.get("kind") != "server":
        fail("patch is not a server patch")
    if manifest.get("algorithm") != "sha1":
        fail("unsupported hash algorithm")
    if manifest.get("baseVersion") != installed:
        fail("base version %r does not match installed %r" % (manifest.get("baseVersion"), installed))
    if manifest.get("targetVersion") != latest:
        fail("target version %r does not match release %r" % (manifest.get("targetVersion"), latest))
    stamp = zf.read(".autis/version.txt").decode("utf-8").strip()
    if stamp != latest:
        fail("version stamp %r does not match release %r" % (stamp, latest))

    deletions = manifest.get("deletions")
    files = manifest.get("files")
    if not isinstance(deletions, list) or not isinstance(files, list):
        fail("manifest files/deletions missing")
    safe_deletions = []
    for item in deletions:
        safe_deletions.append(safe_rel(item))

    expected = {}
    for item in files:
        if not isinstance(item, dict):
            fail("bad file entry")
        rel = safe_rel(item.get("path"))
        if rel in expected:
            fail("duplicate file path: " + rel)
        sha1 = item.get("sha1")
        size = item.get("size")
        if not isinstance(sha1, str) or not isinstance(size, int) or size < 0:
            fail("bad hash/size for " + rel)
        expected[rel] = (sha1.lower(), size)

    allowed = {"patch-manifest.json", ".autis/version.txt"} | {"files/" + p for p in expected}
    for name in names:
        if name not in allowed:
            fail("unexpected entry: " + name)

    os.makedirs(stage_dir, exist_ok=True)
    stage_root = os.path.abspath(stage_dir)
    for rel, (want_sha1, want_size) in expected.items():
        entry = "files/" + rel
        if entry not in names:
            fail("missing payload for " + rel)
        dest = os.path.abspath(os.path.join(stage_root, rel))
        if not (dest == stage_root or dest.startswith(stage_root + os.sep)):
            fail("payload escapes stage: " + rel)
        os.makedirs(os.path.dirname(dest), exist_ok=True)
        digest = hashlib.sha1()
        size = 0
        with zf.open(entry) as src, open(dest, "wb") as out:
            while True:
                chunk = src.read(1024 * 1024)
                if not chunk:
                    break
                digest.update(chunk)
                size += len(chunk)
                out.write(chunk)
        if size != want_size:
            fail("size mismatch for " + rel)
        if digest.hexdigest() != want_sha1:
            fail("hash mismatch for " + rel)

    with open(deletions_file, "w", encoding="utf-8", newline="\n") as out:
        for rel in safe_deletions:
            out.write(rel + "\n")
PY
}

stage_full_pack() {
  local zip_path="$TEMP_DIR/$SERVER_ZIP"
  echo -e "${GREEN}Downloading server pack from GitHub...${NC}"
  if ! curl -L -o "$zip_path" "$DOWNLOAD_URL"; then
    echo -e "${RED}Failed to download server pack!${NC}"
    return 1
  fi
  echo -e "${GREEN}Extracting server pack...${NC}"
  rm -rf "$TEMP_DIR/extracted"
  if ! unzip -q "$zip_path" -d "$TEMP_DIR/extracted"; then
    echo -e "${RED}Failed to extract server pack!${NC}"
    return 1
  fi
  if [ ! -d "$TEMP_DIR/extracted/overrides" ]; then
    echo -e "${YELLOW}No overrides folder found, checking root-level format...${NC}"
    if [ -d "$TEMP_DIR/extracted/mods" ] || [ -d "$TEMP_DIR/extracted/config" ]; then
      mkdir -p "$TEMP_DIR/extracted/overrides"
      find "$TEMP_DIR/extracted/" -maxdepth 1 -mindepth 1 ! -name "overrides" -exec mv {} "$TEMP_DIR/extracted/overrides/" \;
    else
      echo -e "${RED}Unsupported serverpack format; no overrides and no root-level server files found.${NC}"
      return 1
    fi
  fi
  return 0
}

preserve_and_backup() {
  # Preserve local-only files before update
  mkdir -p "$PRESERVE_DIR"
  local file
  for file in "${LOCAL_ONLY_FILES[@]}"; do
    if [ -f "./$file" ]; then
      cp "./$file" "$PRESERVE_DIR/$file"
    fi
  done

  # Backup existing folders that will be updated
  local backup_needed=false folder
  for folder in "${FOLDERS_TO_REPLACE[@]}"; do
    if [ -d "./$folder" ]; then
      backup_needed=true
      break
    fi
  done

  if [ "$backup_needed" = true ]; then
    echo -e "${YELLOW}Backing up existing folders to ${OVERRIDES_BACKUP}${NC}"
    mkdir -p "$OVERRIDES_BACKUP"
    for folder in "${FOLDERS_TO_REPLACE[@]}"; do
      if [ -d "./$folder" ]; then
        cp -r "./$folder" "$OVERRIDES_BACKUP/"
      fi
    done

    # Keep only the newest 3 overrides_backup_<timestamp> directories.
    if [ -d "$OVERRIDES_BACKUP" ]; then
      shopt -s nullglob
      local backup_dirs=()
      local candidate old_backup
      for candidate in ./overrides_backup_*; do
        [ -d "$candidate" ] && backup_dirs+=("$candidate")
      done
      shopt -u nullglob
      if [ "${#backup_dirs[@]}" -gt 3 ]; then
        mapfile -t backup_dirs < <(printf '%s\n' "${backup_dirs[@]}" | LC_ALL=C sort -r)
        for old_backup in "${backup_dirs[@]:3}"; do
          if [ -d "$old_backup" ]; then
            echo -e "${YELLOW}Removing old overrides backup ${old_backup}${NC}"
            rm -rf "$old_backup"
          fi
        done
      fi
    fi
  fi
  BACKUP_DONE=true
}

# Apply a staged tree (delta patch or full pack overrides) file-by-file using
# stock SHA-1 tracking so local customizations are never overwritten or deleted.
# Usage: apply_tree_with_stock <mode: delta|full> <stage_dir> [deletions_file]
apply_tree_with_stock() {
  local mode="$1"
  local stage_dir="$2"
  local deletions_file="${3:-}"
  command -v python3 >/dev/null 2>&1 || {
    echo -e "${RED}python3 is required for safe stock-tracked updates.${NC}"
    return 1
  }
  local local_only_csv managed_csv
  local_only_csv=$(IFS=,; echo "${LOCAL_ONLY_FILES[*]}")
  managed_csv=$(IFS=,; echo "${FOLDERS_TO_REPLACE[*]}")
  python3 - "$mode" "$stage_dir" "$deletions_file" "." "$STOCK_MANIFEST" "$local_only_csv" "$managed_csv" <<'PY'
import hashlib, os, shutil, sys, tempfile

mode, stage_dir, deletions_file, target_root, manifest_path, local_only_csv, managed_csv = sys.argv[1:8]
local_only = {x for x in local_only_csv.split(",") if x}
managed_folders = {x for x in managed_csv.split(",") if x}

def sha1_file(path):
    digest = hashlib.sha1()
    with open(path, "rb") as handle:
        while True:
            chunk = handle.read(1024 * 1024)
            if not chunk:
                break
            digest.update(chunk)
    return digest.hexdigest()

def is_never_touch(rel):
    if rel.startswith(".autis/") or rel.startswith("autis/") or rel.startswith("logs/") \
            or rel.startswith("crash-reports/") or rel.startswith("backups/"):
        return True
    if rel == "world" or rel.startswith("world/") or rel.startswith("world_"):
        return True
    return False

def is_protected_llm(rel):
    if rel.startswith("config/autisnautics_npc") or rel.startswith("config/llmchat"):
        return True
    if (rel.startswith("mods/autisnautics_npc") or rel.startswith("mods/llmchat")) and rel.endswith(".jar"):
        return True
    return False

def is_managed(rel):
    top = rel.split("/", 1)[0]
    return top in managed_folders

def atomic_copy(src, dst):
    dst_dir = os.path.dirname(dst)
    os.makedirs(dst_dir, exist_ok=True)
    fd, tmp_path = tempfile.mkstemp(prefix=".autis-tmp-", dir=dst_dir)
    os.close(fd)
    try:
        shutil.copy2(src, tmp_path)
        os.replace(tmp_path, dst)
    except Exception:
        try:
            os.unlink(tmp_path)
        except OSError:
            pass
        raise

def load_manifest(path):
    data = {}
    if not os.path.isfile(path):
        return data, False
    with open(path, "r", encoding="utf-8") as handle:
        for raw in handle:
            line = raw.strip()
            if not line or line.startswith("#"):
                continue
            parts = line.split("\t", 1)
            if len(parts) != 2:
                continue
            h, rel = parts[0].strip().lower(), parts[1].strip().replace("\\", "/")
            if h and rel:
                data[rel] = h
    return data, True

def save_manifest(path, data):
    parent = os.path.dirname(path)
    os.makedirs(parent, exist_ok=True)
    fd, tmp_path = tempfile.mkstemp(prefix=".autis-manifest-", dir=parent)
    try:
        with os.fdopen(fd, "w", encoding="utf-8", newline="\n") as out:
            out.write("# Autisnautics stock file SHA-1 manifest\n")
            for rel in sorted(data):
                out.write(f"{data[rel]}\t{rel}\n")
        os.replace(tmp_path, path)
    except Exception:
        try:
            os.unlink(tmp_path)
        except OSError:
            pass
        raise

stock, had_manifest = load_manifest(manifest_path)
if not had_manifest:
    print("No stock manifest found (.autis/stock-sha1.txt); running conservatively: "
          "only missing files will be added, identical files will be recorded, "
          "and existing differing files will be preserved.")

stage_files = {}
for dirpath, dirnames, filenames in os.walk(stage_dir):
    dirnames.sort()
    filenames.sort()
    for name in filenames:
        full = os.path.join(dirpath, name)
        rel = os.path.relpath(full, stage_dir).replace(os.sep, "/")
        stage_files[rel] = full

added = 0
updated = 0
preserved = 0
deleted = 0
skipped_delete = 0

for rel, src in sorted(stage_files.items()):
    if is_never_touch(rel):
        continue
    dst = os.path.join(target_root, *rel.split("/"))
    exists = os.path.isfile(dst)

    # Always allow updater self-replacement via atomic rename.
    if rel == "UPDATEFROMGITHUB.sh":
        atomic_copy(src, dst)
        os.chmod(dst, 0o755)
        updated += 1
        continue

    if rel in local_only:
        if not exists:
            atomic_copy(src, dst)
            added += 1
        else:
            preserved += 1
        continue

    if is_protected_llm(rel):
        if not exists:
            atomic_copy(src, dst)
            added += 1
            print(f"added protected LLM file: {rel}")
        else:
            preserved += 1
            print(f"preserved protected LLM file: {rel}")
        continue

    new_hash = sha1_file(src)
    if not exists:
        atomic_copy(src, dst)
        stock[rel] = new_hash
        added += 1
        continue

    cur_hash = sha1_file(dst)
    if cur_hash == new_hash:
        # Already identical to incoming release; record as stock.
        stock[rel] = new_hash
        continue

    recorded = stock.get(rel)
    if had_manifest and recorded is not None and cur_hash == recorded:
        atomic_copy(src, dst)
        stock[rel] = new_hash
        updated += 1
    else:
        # Customized locally or unknown origin without matching stock hash:
        # leave untouched and keep old stock hash (or absent) so it stays protected.
        preserved += 1
        reason = "customized locally" if recorded is not None else "no recorded stock hash"
        print(f"preserved local file ({reason}): {rel}")

# Determine deletions
delete_candidates = []
if mode == "delta" and deletions_file and os.path.isfile(deletions_file):
    with open(deletions_file, "r", encoding="utf-8") as handle:
        for raw in handle:
            rel = raw.strip().replace("\\", "/")
            if rel:
                delete_candidates.append(rel)
elif mode == "full" and had_manifest:
    for rel in sorted(stock):
        if is_managed(rel) and rel not in stage_files:
            delete_candidates.append(rel)

for rel in delete_candidates:
    if is_never_touch(rel) or rel in local_only or rel == "UPDATEFROMGITHUB.sh":
        continue
    if is_protected_llm(rel):
        skipped_delete += 1
        print(f"kept protected LLM file (skipping delete): {rel}")
        continue
    dst = os.path.join(target_root, *rel.split("/"))
    if not os.path.isfile(dst):
        stock.pop(rel, None)
        continue
    recorded = stock.get(rel)
    if not had_manifest or recorded is None:
        skipped_delete += 1
        print(f"kept unknown file (skipping delete): {rel}")
        continue
    cur_hash = sha1_file(dst)
    if cur_hash == recorded:
        os.unlink(dst)
        stock.pop(rel, None)
        deleted += 1
    else:
        skipped_delete += 1
        print(f"kept customized file (skipping delete): {rel}")

save_manifest(manifest_path, stock)
print(f"Update summary: added={added}, updated={updated}, preserved={preserved}, "
      f"deleted={deleted}, skipped_delete={skipped_delete}")
PY
}

apply_server_patch() {
  local stage="$TEMP_DIR/patch_stage"
  local deletions="$TEMP_DIR/patch_deletions.txt"
  [ -d "$stage" ] || return 1

  echo -e "${GREEN}Applying server delta patch ${INSTALLED_VERSION} -> ${LATEST_VERSION}...${NC}"
  apply_tree_with_stock "delta" "$stage" "$deletions" || return 1

  mkdir -p ./.autis || return 1
  printf '%s\n' "$LATEST_VERSION" > ./.autis/version.txt || return 1
  chmod -R 755 ./config ./defaultconfigs ./kubejs ./mods ./resourcepacks ./shaderpacks 2>/dev/null || true
  chmod +x ./start_server.sh 2>/dev/null || true
  chmod +x ./UPDATEFROMGITHUB.sh 2>/dev/null || true
  return 0
}

apply_full_pack() {
  local stage="$TEMP_DIR/extracted/overrides"
  [ -d "$stage" ] || return 1

  echo -e "${GREEN}Applying full server pack file-by-file (preserving local customizations)...${NC}"
  apply_tree_with_stock "full" "$stage" "" || return 1

  # Set appropriate permissions
  chmod -R 755 ./config ./defaultconfigs ./kubejs ./mods ./resourcepacks ./shaderpacks 2>/dev/null || true
  chmod +x ./start_server.sh 2>/dev/null || true
  chmod +x ./UPDATEFROMGITHUB.sh 2>/dev/null || true
  mkdir -p ./.autis || return 1
  printf '%s\n' "$LATEST_VERSION" > ./.autis/version.txt || return 1
  return 0
}

main() {
  echo -e "${GREEN}Starting server pack update...${NC}"

  # Fetch the latest release info
  echo -e "${GREEN}Fetching latest release information...${NC}"
  RELEASE_JSON=$(curl -s "https://api.github.com/repos/${GITHUB_REPO}/releases/latest")

  if [ -z "$RELEASE_JSON" ]; then
    echo -e "${RED}Failed to fetch latest release information!${NC}"
    exit 1
  fi

  # Extract the serverpack filename from the release assets
  SERVER_ZIP=$(echo "$RELEASE_JSON" | grep -oP '"name":\s*"\K[^"]*serverpack[^"]*\.zip' | head -1)
  LATEST_VERSION=$(echo "$RELEASE_JSON" | grep -oP '"tag_name":\s*"\K[^"]*' | head -1)
  if [ -n "$SERVER_ZIP" ] && [ -z "$LATEST_VERSION" ]; then
    LATEST_VERSION=$(echo "$SERVER_ZIP" | sed -n 's/^Autisnautics-1\.21-\([^/]*\)-serverpack\.zip$/\1/p')
  fi

  if [ -z "$SERVER_ZIP" ]; then
    echo -e "${RED}No serverpack zip file found in the latest release!${NC}"
    echo -e "${YELLOW}Available assets:${NC}"
    echo "$RELEASE_JSON" | grep -oP '"name":\s*"\K[^"]*'
    exit 1
  fi

  echo -e "${GREEN}Found server pack: ${SERVER_ZIP}${NC}"
  DOWNLOAD_URL="https://github.com/${GITHUB_REPO}/releases/latest/download/${SERVER_ZIP}"

  # Determine the installed version and a matching server delta patch, if published.
  INSTALLED_VERSION=""
  if [ -f "./.autis/version.txt" ]; then
    INSTALLED_VERSION=$(tr -d '[:space:]' < "./.autis/version.txt")
  fi
  PATCH_NAME=""
  if [ -n "$INSTALLED_VERSION" ] \
    && [ -n "$LATEST_VERSION" ] \
    && [ "$INSTALLED_VERSION" != "$LATEST_VERSION" ] \
    && printf '%s' "$INSTALLED_VERSION" | grep -Eq '^[A-Za-z0-9._+-]+$' \
    && printf '%s' "$LATEST_VERSION" | grep -Eq '^[A-Za-z0-9._+-]+$'; then
    CANDIDATE_PATCH="Autisnautics-1.21-${LATEST_VERSION}-serverpatch-${INSTALLED_VERSION}.zip"
    if echo "$RELEASE_JSON" | grep -oP '"name":\s*"\K[^"]*' | grep -Fxq "$CANDIDATE_PATCH"; then
      PATCH_NAME="$CANDIDATE_PATCH"
    fi
  fi

  trap cleanup EXIT

  # Create temporary directory
  rm -rf "$TEMP_DIR"
  mkdir -p "$TEMP_DIR"

  PATCH_READY=false
  if [ -n "$PATCH_NAME" ]; then
    echo -e "${GREEN}Found matching server patch: ${PATCH_NAME}${NC}"
    PATCH_URL="https://github.com/${GITHUB_REPO}/releases/latest/download/${PATCH_NAME}"
    if curl -fsSL -o "$TEMP_DIR/$PATCH_NAME" "$PATCH_URL"; then
      if stage_server_patch "$TEMP_DIR/$PATCH_NAME"; then
        PATCH_READY=true
      else
        echo -e "${YELLOW}Server patch failed verification; falling back to the full server pack.${NC}"
        rm -rf "$TEMP_DIR/patch_stage" "$TEMP_DIR/patch_deletions.txt"
      fi
    else
      echo -e "${YELLOW}Could not download server patch; falling back to the full server pack.${NC}"
    fi
  else
    echo -e "${YELLOW}No matching server patch for installed version '${INSTALLED_VERSION:-unknown}'; using the full server pack.${NC}"
  fi

  if [ "$PATCH_READY" = true ]; then
    preserve_and_backup
    if apply_server_patch; then
      echo -e "${GREEN}Server pack update completed successfully!${NC}"
      echo -e "${YELLOW}Backup of previous overrides saved to: ${OVERRIDES_BACKUP}${NC}"
      if [ -d "$PRESERVE_DIR" ]; then
        rm -rf "$PRESERVE_DIR"
      fi
      exit 0
    fi
    echo -e "${YELLOW}Server patch apply failed; falling back to the full server pack.${NC}"
  fi

  if ! stage_full_pack; then
    exit 1
  fi

  if [ "$BACKUP_DONE" != true ]; then
    preserve_and_backup
  fi

  if ! apply_full_pack; then
    exit 1
  fi

  echo -e "${GREEN}Server pack update completed successfully!${NC}"
  echo -e "${YELLOW}Backup of previous overrides saved to: ${OVERRIDES_BACKUP}${NC}"

  # Show what was updated
  echo -e "${GREEN}Updated folders in server root:${NC}"
  local folder
  for folder in "${FOLDERS_TO_REPLACE[@]}"; do
    if [ -d "./$folder" ]; then
      echo -e "  ✓ $folder"
    fi
  done

  if [ -d "$PRESERVE_DIR" ]; then
    rm -rf "$PRESERVE_DIR"
  fi
}

main "$@"
