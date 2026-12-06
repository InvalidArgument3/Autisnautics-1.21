#!/usr/bin/env node
// One-time interactive Steam login -> saves SteamClient refreshToken (0600) and lists group chat IDs.
// Usage: node auth.mjs [--qr] [--out /var/lib/steam-chat-bridge/refresh_token]

import fs from 'node:fs';
import path from 'node:path';
import readline from 'node:readline/promises';
import { stdin as input, stdout as output } from 'node:process';
import { LoginSession, EAuthTokenPlatformType, EAuthSessionGuardType } from 'steam-session';
import SteamUser from 'steam-user';

const args = process.argv.slice(2);
const useQr = args.includes('--qr');
const outIdx = args.indexOf('--out');
const tokenFile = outIdx !== -1 && args[outIdx + 1]
  ? args[outIdx + 1]
  : (process.env.STEAM_TOKEN_FILE || './refresh_token');

const rl = readline.createInterface({ input, output });

function saveToken(filePath, token) {
  fs.mkdirSync(path.dirname(path.resolve(filePath)), { recursive: true });
  const tmp = `${filePath}.tmp.${process.pid}`;
  fs.writeFileSync(tmp, `${token.trim()}\n`, { mode: 0o600 });
  fs.renameSync(tmp, filePath);
  try { fs.chmodSync(filePath, 0o600); } catch {}
}

async function acquireRefreshToken() {
  const session = new LoginSession(EAuthTokenPlatformType.SteamClient);
  const done = new Promise((resolve, reject) => {
    session.on('authenticated', () => resolve(session.refreshToken));
    session.on('timeout', () => reject(new Error('Steam login timed out')));
    session.on('error', reject);
  });

  if (useQr) {
    const start = await session.startWithQR();
    console.log('\nScan this Steam Guard QR URL with the Steam Mobile app (or paste into a QR generator):');
    console.log(start.qrChallengeUrl);
    console.log('Waiting for approval...\n');
    return await done;
  }

  const accountName = (await rl.question('Dummy Steam username: ')).trim();
  const password = (await rl.question('Dummy Steam password (echoed; clear terminal after): ')).trim();

  const start = await session.startWithCredentials({ accountName, password });
  if (start.actionRequired) {
    const actions = start.validActions || [];
    const types = actions.map(a => a.type);

    if (types.includes(EAuthSessionGuardType.DeviceCode)) {
      const code = (await rl.question('Steam Guard mobile code: ')).trim();
      await session.submitSteamGuardCode(code);
    } else if (types.includes(EAuthSessionGuardType.EmailCode)) {
      const emailAction = actions.find(a => a.type === EAuthSessionGuardType.EmailCode);
      const hint = emailAction?.detail ? ` (${emailAction.detail})` : '';
      const code = (await rl.question(`Steam Guard email code${hint}: `)).trim();
      await session.submitSteamGuardCode(code);
    } else if (types.includes(EAuthSessionGuardType.DeviceConfirmation)) {
      console.log('Approve the login prompt in the Steam Mobile app...');
    } else if (types.includes(EAuthSessionGuardType.EmailConfirmation)) {
      console.log('Click the confirmation link sent to the account email...');
    }
  }

  return await done;
}

async function listGroups(refreshToken) {
  return new Promise((resolve, reject) => {
    const client = new SteamUser();
    const timer = setTimeout(() => {
      client.logOff();
      reject(new Error('Timed out logging into Steam CM'));
    }, 20000);

    client.on('error', err => {
      clearTimeout(timer);
      reject(err);
    });

    client.on('loggedOn', async () => {
      clearTimeout(timer);
      try {
        console.log(`\nLogged in as SteamID64: ${client.steamID.getSteamID64()}`);
        const res = await client.chat.getGroups();
        const groups = Object.values(res.chat_room_groups || {});
        if (groups.length === 0) {
          console.log('No Steam Group Chats found yet. Invite the dummy account to your group chat and re-run.');
        } else {
          console.log('\nJoined Steam Group Chats:');
          for (const g of groups) {
            const s = g.group_summary;
            console.log(`- Group "${s.chat_group_name || '(unnamed)'}"  STEAM_CHAT_GROUP_ID=${s.chat_group_id}  (default STEAM_CHAT_ID=${s.default_chat_id})`);
            for (const r of s.chat_rooms || []) {
              console.log(`    room "${r.chat_name || '(default)'}"  STEAM_CHAT_ID=${r.chat_id}`);
            }
          }
        }
        client.logOff();
        resolve();
      } catch (err) {
        client.logOff();
        reject(err);
      }
    });

    client.logOn({ refreshToken });
  });
}

try {
  const token = await acquireRefreshToken();
  saveToken(tokenFile, token);
  console.log(`\nSaved refreshToken -> ${path.resolve(tokenFile)} (mode 0600)`);
  await listGroups(token);
} finally {
  rl.close();
}
process.exit(0);
