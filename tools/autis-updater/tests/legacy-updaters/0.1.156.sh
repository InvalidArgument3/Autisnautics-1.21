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

# Folders backed up before an update
FOLDERS_TO_REPLACE=("config" "defaultconfigs" "kubejs" "mods" "resourcepacks" "shaderpacks")

BACKUP_DONE=false

echo -e "${GREEN}Starting server pack update...${NC}"

is_local_only() {
  local rel="$1" f
  for f in "${LOCAL_ONLY_FILES[@]}"; do
    if [ "$rel" = "$f" ]; then
      return 0
    fi
  done
  return 1
}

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

# Function to cleanup on exit
cleanup() {
  echo -e "${YELLOW}Cleaning up temporary files...${NC}"
  rm -rf "$TEMP_DIR"
}
trap cleanup EXIT

# Create temporary directory
rm -rf "$TEMP_DIR"
mkdir -p "$TEMP_DIR"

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
  for file in "${LOCAL_ONLY_FILES[@]}"; do
    if [ -f "./$file" ]; then
      cp "./$file" "$PRESERVE_DIR/$file"
    fi
  done

  # Backup existing folders that will be replaced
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
      backup_dirs=()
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

apply_server_patch() {
  local stage="$TEMP_DIR/patch_stage"
  local deletions="$TEMP_DIR/patch_deletions.txt"
  [ -d "$stage" ] || return 1

  echo -e "${GREEN}Applying server delta patch ${INSTALLED_VERSION} -> ${LATEST_VERSION}...${NC}"
  local rel file
  while IFS= read -r -d '' file; do
    rel="${file#$stage/}"
    if is_local_only "$rel"; then
      continue
    fi
    mkdir -p "./$(dirname "$rel")" || return 1
    cp -f "$file" "./$rel" || return 1
  done < <(find "$stage" -type f -print0)

  if [ -f "$deletions" ]; then
    while IFS= read -r rel || [ -n "$rel" ]; do
      [ -n "$rel" ] || continue
      if is_local_only "$rel"; then
        continue
      fi
      case "$rel" in
        .autis/*|autis/*|logs/*|crash-reports/*|backups/*|world|world/*|world_*|world_*/*)
          continue
          ;;
      esac
      if [ -f "./$rel" ]; then
        rm -f "./$rel" || return 1
      fi
    done < "$deletions"
  fi

  mkdir -p ./.autis || return 1
  printf '%s\n' "$LATEST_VERSION" > ./.autis/version.txt || return 1
  chmod -R 755 ./config ./defaultconfigs ./kubejs ./mods ./resourcepacks ./shaderpacks 2>/dev/null || true
  chmod +x ./start_server.sh 2>/dev/null || true
  chmod +x ./UPDATEFROMGITHUB.sh 2>/dev/null || true
  return 0
}

apply_full_pack() {
  local folder
  # Restore local-only files first so the copy below cannot keep a partial state.
  # Remove existing folders that need to be replaced
  for folder in "${FOLDERS_TO_REPLACE[@]}"; do
    if [ -d "./$folder" ]; then
      echo -e "${YELLOW}Removing existing $folder folder...${NC}"
      rm -rf "./$folder"
    fi
  done

  # Copy new content from overrides directly to server root (including dotfiles)
  echo -e "${GREEN}Copying new content to server root...${NC}"
  cp -r "$TEMP_DIR/extracted/overrides/." "./" || return 1

  # Restore local-only files so custom runtime/server settings survive updates
  for file in "${LOCAL_ONLY_FILES[@]}"; do
    if [ -f "$PRESERVE_DIR/$file" ]; then
      cp "$PRESERVE_DIR/$file" "./$file"
    fi
  done

  # Set appropriate permissions
  chmod -R 755 ./config ./defaultconfigs ./kubejs ./mods ./resourcepacks ./shaderpacks 2>/dev/null || true
  chmod +x ./start_server.sh 2>/dev/null || true
  chmod +x ./UPDATEFROMGITHUB.sh 2>/dev/null || true
  if [ -f "./.autis/version.txt" ]; then
    printf '%s\n' "$LATEST_VERSION" > ./.autis/version.txt
  fi
  return 0
}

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
for folder in "${FOLDERS_TO_REPLACE[@]}"; do
  if [ -d "./$folder" ]; then
    echo -e "  ✓ $folder"
  fi
done

if [ -d "$PRESERVE_DIR" ]; then
  rm -rf "$PRESERVE_DIR"
fi
