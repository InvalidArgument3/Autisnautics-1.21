# Running the Server Pack

To run the Server Pack:

1. Install the ServerPack in your server of choice
    * Doing it manually or utilizing a third party website should work fine
2. Start the Server Pack
    * You can start it by running the "start_server.bat" file
    * On Linux/macOS, run `./start_server.sh`
    * Or just open the batch file if on a windows machine.
3. The startup script will launch the server and auto-restart on crash/stop.

## Update Behavior

`UPDATEFROMGITHUB.sh` applies both delta server patches and full serverpack updates file-by-file using a stock SHA-1 manifest at `.autis/stock-sha1.txt`:

- **Missing files** are added and recorded in `.autis/stock-sha1.txt`.
- **Untouched stock files** (matching the recorded SHA-1) are updated and their new SHA-1 is recorded.
- **Locally customized files** (differing from the recorded SHA-1, or unknown when no manifest exists yet) are left untouched and kept protected on future updates.
- **Deletions** only remove a file if it exists and matches the recorded stock SHA-1; customized or unknown files are never deleted.
- **Protected server-managed LLM configs** (`config/autisnautics_npc*`, `config/llmchat*`) are never overwritten or deleted once they exist. LLM mod jars (`mods/autisnautics_npc*.jar`, `mods/llmchat*.jar`) update normally under the stock SHA-1 rules above.
- **Local-only root files** (`server_starter.conf`, `server.properties`, `eula.txt`, `ops.json`, `whitelist.json`, `banned-ips.json`, `banned-players.json`, `usercache.json`) and runtime folders (`.autis/*`, `autis/*`, `logs/*`, `crash-reports/*`, `backups/*`, `world*`) are never overwritten or deleted.
- `UPDATEFROMGITHUB.sh` itself is replaced atomically during updates.

Server runtime preferences like Java path should be configured locally on the server host.
They are intentionally not overwritten by pack updates.

### Migrating an Existing Server (Seeding `.autis/stock-sha1.txt`)

On the first run without `.autis/stock-sha1.txt`, `UPDATEFROMGITHUB.sh` runs conservatively: it only adds missing files and records files already byte-identical to the incoming release, preserving all existing differing files.

To seed `.autis/stock-sha1.txt` from the currently installed release's serverpack zip (e.g., `0.1.156`) so untouched stock files continue to update automatically:

```bash
python3 tools/autis-updater/seed_stock_manifest.py \
  --pack Autisnautics-1.21-0.1.156-serverpack.zip \
  --server-dir /path/to/server
```
