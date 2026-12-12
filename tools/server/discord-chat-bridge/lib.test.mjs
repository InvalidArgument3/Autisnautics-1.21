import assert from 'node:assert/strict';
import test from 'node:test';
import { evaluateMessage, createProcessor, sanitizeDiscordMessage, isAuthorized, postToBridge, validateCfg } from './lib.mjs';

const cfg = { channelId: 'C1', guildId: 'G1', allowedRoleIds: 'R1', allowedUserIds: '', allowAnyInChannel: '', botUserId: 'BOT' };
const msg = (over = {}) => ({ id: '1', channel_id: 'C1', guild_id: 'G1', content: 'hello', author: { id: 'U1', username: 'alice', bot: false }, member: { roles: ['R1'] }, ...over });

test('accepts authorized role member, uses username', () => {
  assert.deepEqual(evaluateMessage(msg(), cfg), { who: 'alice', msg: 'hello' });
});
test('rejects bot, webhook, own, wrong channel/guild, empty, DM', () => {
  assert.equal(evaluateMessage(msg({ author: { id: 'U2', username: 'b', bot: true } }), cfg), null);
  assert.equal(evaluateMessage(msg({ webhook_id: '9' }), cfg), null);
  assert.equal(evaluateMessage(msg({ author: { id: 'BOT', username: 'me' } }), cfg), null);
  assert.equal(evaluateMessage(msg({ channel_id: 'X' }), cfg), null);
  assert.equal(evaluateMessage(msg({ guild_id: 'X' }), cfg), null);
  assert.equal(evaluateMessage(msg({ content: '  \n ' }), cfg), null);
  assert.equal(evaluateMessage(msg({ guild_id: undefined }), cfg), null);
});
test('rejects wrong role; user allowlist; channel-only; fail-closed default', () => {
  assert.equal(evaluateMessage(msg({ member: { roles: ['R9'] } }), cfg), null);
  const uc = { ...cfg, allowedRoleIds: '', allowedUserIds: 'U1' };
  assert.ok(evaluateMessage(msg({ member: { roles: [] } }), uc));
  assert.equal(evaluateMessage(msg({ author: { id: 'U9', username: 'x' }, member: { roles: [] } }), uc), null);
  const cc = { ...cfg, allowedRoleIds: '', allowedUserIds: '', allowAnyInChannel: '1' };
  assert.ok(evaluateMessage(msg({ member: { roles: [] } }), cc));
  const fc = { ...cfg, allowedRoleIds: '', allowedUserIds: '', allowAnyInChannel: '' };
  assert.equal(evaluateMessage(msg(), fc), null);
  assert.equal(isAuthorized({ userId: 'U1', roleIds: [], cfg: fc }), false);
  assert.match(validateCfg({ token: 't', channelId: 'C', bridgeToken: 'b' }).join(' '), /authorization/);
});
test('sanitize strips newlines, mentions, caps length', () => {
  assert.equal(sanitizeDiscordMessage('hi\nthere\r\n@everyone <@123> <@&9> @here'), 'hi there everyone @user @user here');
  assert.equal(sanitizeDiscordMessage('x'.repeat(600)).length, 500);
  assert.equal(evaluateMessage(msg({ content: 'a\rb' }), cfg).msg, 'a b');
});
test('dedupe by id and per-user rate limit (2s)', () => {
  let now = 100000;
  const p = createProcessor(cfg, { now: () => now });
  assert.ok(p(msg()));
  assert.equal(p(msg()), null); // duplicate id
  now += 1000;
  assert.equal(p(msg({ id: '2' })), null); // rate limited
  now += 2000;
  assert.ok(p(msg({ id: '3' })));
});
test('postToBridge sends token header and returns status', async () => {
  let seen;
  const st = await postToBridge({ who: 'a', msg: 'b' }, { url: 'http://x/discord', token: 'tok', fetchFn: async (u, o) => { seen = { u, o }; return { status: 200 }; } });
  assert.equal(st, 200);
  assert.equal(seen.o.headers['X-Bridge-Token'], 'tok');
  assert.deepEqual(JSON.parse(seen.o.body), { who: 'a', msg: 'b' });
});
