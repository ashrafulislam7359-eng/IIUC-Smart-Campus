'use strict';
/*
 * IIUC Smart Campus server (no npm packages needed, Node 18+).
 *  - serves the web app
 *  - keeps ONE shared copy of the data, so every phone sees the same thing
 *  - sends real Web Push notifications, so reminders arrive even when the app is closed
 *
 * Run:  node server.js        Settings (optional environment variables):
 *   PORT            default 3000
 *   DATA_DIR        where data is stored, default ./data (use a persistent disk when hosting)
 *   TZ_OFFSET_MIN   campus time zone offset from UTC in minutes, default 360 (Bangladesh, UTC+6)
 *   VAPID_SUBJECT   your contact, for example mailto:you@gmail.com (set this, Apple needs a real one)
 */
const http = require('http'), https = require('https'), fs = require('fs'), path = require('path'), crypto = require('crypto');
const PORT = +process.env.PORT || 3000;
const DIR = process.env.DATA_DIR || path.join(__dirname, 'data');
const SUBJECT = process.env.VAPID_SUBJECT || 'mailto:admin@example.com';
const TZ = process.env.TZ_OFFSET_MIN === undefined ? 360 : +process.env.TZ_OFFSET_MIN;
fs.mkdirSync(DIR, { recursive: true });
const file = n => path.join(DIR, n);
const readJson = (n, d) => { try { return JSON.parse(fs.readFileSync(file(n), 'utf8')); } catch (_) { return d; } };
const writeJson = (n, v) => { const t = file(n) + '.tmp'; fs.writeFileSync(t, JSON.stringify(v)); fs.renameSync(t, file(n)); };

let store = readJson('db.json', { rev: 0, db: null });
let subs = readJson('subs.json', {});      // user id -> [{endpoint, keys}]
let sent = readJson('sent.json', {});      // reminder key -> time sent (so each is sent once)
const queue = {};                           // endpoint -> messages waiting for the phone to fetch

// ---- VAPID keys (identify this server to the push services) ----
let vapid = readJson('vapid.json', null);
if (!vapid) {
  const { publicKey, privateKey } = crypto.generateKeyPairSync('ec', { namedCurve: 'prime256v1' });
  const j = publicKey.export({ format: 'jwk' });
  vapid = { publicKey: Buffer.concat([Buffer.from([4]), Buffer.from(j.x, 'base64url'), Buffer.from(j.y, 'base64url')]).toString('base64url'),
            privatePem: privateKey.export({ type: 'pkcs8', format: 'pem' }) };
  writeJson('vapid.json', vapid);
}
const privKey = crypto.createPrivateKey(vapid.privatePem);
function vapidAuth(endpoint) {
  const enc = o => Buffer.from(JSON.stringify(o)).toString('base64url');
  const unsigned = enc({ typ: 'JWT', alg: 'ES256' }) + '.' + enc({ aud: new URL(endpoint).origin, exp: Math.floor(Date.now() / 1000) + 12 * 3600, sub: SUBJECT });
  const sig = crypto.sign('sha256', Buffer.from(unsigned), { key: privKey, dsaEncoding: 'ieee-p1363' }).toString('base64url');
  return 'vapid t=' + unsigned + '.' + sig + ', k=' + vapid.publicKey;
}

// ---- sending a push (empty push; the phone then fetches the message from /api/pending) ----
const PUSH_HOSTS = /(^|\.)(googleapis\.com|mozilla\.com|mozaws\.net|push\.apple\.com|notify\.windows\.com)$/;
const okEndpoint = e => { try { const u = new URL(e); return process.env.ALLOW_HTTP_PUSH ? true : u.protocol === 'https:' && PUSH_HOSTS.test(u.hostname); } catch (_) { return false; } };
function dropSub(user, endpoint) { subs[user] = (subs[user] || []).filter(s => s.endpoint !== endpoint); writeJson('subs.json', subs); }
function pushOne(user, sub) {
  return new Promise(done => {
    try {
      const u = new URL(sub.endpoint), lib = u.protocol === 'https:' ? https : http;
      const rq = lib.request(u, { method: 'POST', headers: { Authorization: vapidAuth(sub.endpoint), TTL: '3600', Urgency: 'high', 'Content-Length': '0' } }, r => {
        r.resume(); if (r.statusCode === 404 || r.statusCode === 410) dropSub(user, sub.endpoint); done(r.statusCode);
      });
      rq.on('error', () => done()); rq.setTimeout(10000, () => rq.destroy()); rq.end();
    } catch (_) { done(); }
  });
}
function notifyUser(user, msg) {
  for (const s of subs[user] || []) { const q = (queue[s.endpoint] = queue[s.endpoint] || []); q.push(msg); if (q.length > 10) q.shift(); pushOne(user, s); }
}

// ---- campus clock and the reminder scheduler ----
const DAYS = ['Sun', 'Mon', 'Tue', 'Wed', 'Thu', 'Fri', 'Sat'];
const mins = t => +t.slice(0, 2) * 60 + +t.slice(3, 5);
function campusNow() {
  const d = new Date(Date.now() + TZ * 60000);
  return { day: DAYS[d.getUTCDay()], min: d.getUTCHours() * 60 + d.getUTCMinutes(), date: d.toISOString().slice(0, 10), tomorrow: new Date(d.getTime() + 864e5).toISOString().slice(0, 10) };
}
function tick() {
  const db = store.db; if (!db) return;
  const n = campusNow(); let dirty = false;
  const once = (k, fn) => { if (sent[k]) return; sent[k] = Date.now(); dirty = true; fn(); };
  const course = code => (db.courses || []).find(c => c.code === code);
  for (const r of db.routine || []) {
    const c = course(r.course); if (!c || r.day !== n.day) continue;
    const diff = mins(r.time) - n.min;
    if (diff > 0 && diff <= 20) once('c|' + r.id + '|' + r.time + '|' + n.date, () => {
      const body = `Reminder: you have a class in ${r.room} for ${c.code} - ${c.title}. It starts in ${diff} minutes.`;
      [...c.students, c.prof].filter(Boolean).forEach(u => notifyUser(u, { title: 'Class in ' + diff + ' minutes', body, tag: 'class-' + r.id + '-' + n.date }));
    });
  }
  for (const x of db.sched || []) {
    const c = course(x.course); if (!c) continue;
    const who = [...(x.pub ? c.students : []), c.prof].filter(Boolean), where = x.room || 'room to be announced';
    const text = when => `CT ${x.no} ${when}: ${c.code} - ${c.title} at ${x.time}, ${where}.`;
    if (x.date === n.tomorrow && n.min >= 18 * 60)
      once('d|' + x.id + '|' + x.date + '|' + x.time, () => who.forEach(u => notifyUser(u, { title: 'CT tomorrow', body: text('is tomorrow'), tag: 'ctd-' + x.id })));
    const diff = mins(x.time) - n.min;
    if (x.date === n.date && diff > 0 && diff <= 60)
      once('h|' + x.id + '|' + x.date + '|' + x.time, () => who.forEach(u => notifyUser(u, { title: 'CT in ' + diff + ' minutes', body: text('starts in ' + diff + ' minutes'), tag: 'cth-' + x.id })));
  }
  for (const k of Object.keys(sent)) if (Date.now() - sent[k] > 3 * 864e5) { delete sent[k]; dirty = true; }
  if (dirty) writeJson('sent.json', sent);
}
// a professor made a CT visible (or moved it): tell the students straight away
function diffNotify(oldDb, newDb) {
  if (!oldDb) return; const n = campusNow();
  const before = new Map(((oldDb.sched) || []).filter(x => x.pub).map(x => [x.id, x.date + '|' + x.time]));
  for (const x of newDb.sched || []) {
    if (!x.pub || x.date < n.date) continue;
    const prev = before.get(x.id), now = x.date + '|' + x.time; if (prev === now) continue;
    const c = (newDb.courses || []).find(k => k.code === x.course); if (!c) continue;
    const body = `${prev ? 'CT rescheduled' : 'New CT scheduled'}: CT ${x.no} of ${c.code} - ${c.title} on ${x.date} at ${x.time}, ${x.room || 'room to be announced'}.`;
    c.students.forEach(u => notifyUser(u, { title: prev ? 'CT rescheduled' : 'New CT scheduled', body, tag: 'newct-' + x.id + '-' + now }));
  }
}

// ---- HTTP ----
const CORS = { 'Access-Control-Allow-Origin': '*', 'Access-Control-Allow-Methods': 'GET,PUT,POST,OPTIONS', 'Access-Control-Allow-Headers': 'Content-Type' };
const json = (res, code, obj) => { res.writeHead(code, { 'Content-Type': 'application/json', 'Cache-Control': 'no-store', ...CORS }); res.end(JSON.stringify(obj)); };
const readBody = (req, limit = 80e6) => new Promise((ok, bad) => {
  let n = 0; const ch = [];
  req.on('data', c => { n += c.length; if (n > limit) { bad(new Error('too big')); req.destroy(); } else ch.push(c); });
  req.on('end', () => ok(Buffer.concat(ch).toString())); req.on('error', bad);
});
const STATIC = { 'index.html': 'text/html; charset=utf-8', 'sw.js': 'text/javascript', 'manifest.webmanifest': 'application/manifest+json',
  'icon-192.png': 'image/png', 'icon-512.png': 'image/png', 'icon-maskable-512.png': 'image/png', 'apple-touch-icon.png': 'image/png' };

http.createServer(async (req, res) => {
  try {
    const u = new URL(req.url, 'http://x'), p = u.pathname;
    if (req.method === 'OPTIONS') { res.writeHead(204, CORS); return res.end(); }
    if (p === '/health') return json(res, 200, { ok: true });
    if (p === '/api/vapid') return json(res, 200, { publicKey: vapid.publicKey });
    if (p === '/api/db' && req.method === 'GET') {
      if (u.searchParams.get('rev') === String(store.rev) && store.db) return json(res, 200, { rev: store.rev, unchanged: true });
      return json(res, 200, store);
    }
    if (p === '/api/db' && req.method === 'PUT') {
      const b = JSON.parse(await readBody(req));
      if (!b.db || !Array.isArray(b.db.students) || !Array.isArray(b.db.profs) || !Array.isArray(b.db.courses)) return json(res, 400, { error: 'bad data' });
      const old = store.db; store = { rev: store.rev + 1, db: b.db }; writeJson('db.json', store);
      diffNotify(old, b.db); return json(res, 200, { rev: store.rev });
    }
    if (p === '/api/subscribe' && req.method === 'POST') {
      const b = JSON.parse(await readBody(req));
      if (typeof b.user !== 'string' || b.user.length > 60 || !b.sub || !okEndpoint(b.sub.endpoint)) return json(res, 400, { error: 'bad subscription' });
      for (const k of Object.keys(subs)) subs[k] = subs[k].filter(s => s.endpoint !== b.sub.endpoint);   // one user per device at a time
      (subs[b.user] = subs[b.user] || []).push({ endpoint: b.sub.endpoint, keys: b.sub.keys || {} }); writeJson('subs.json', subs);
      return json(res, 200, { ok: true });
    }
    if (p === '/api/unsubscribe' && req.method === 'POST') {
      const b = JSON.parse(await readBody(req));
      for (const k of Object.keys(subs)) subs[k] = subs[k].filter(s => s.endpoint !== b.endpoint); writeJson('subs.json', subs);
      return json(res, 200, { ok: true });
    }
    if (p === '/api/pending' && req.method === 'GET') {
      const e = u.searchParams.get('endpoint') || ''; const q = queue[e] || []; delete queue[e]; return json(res, 200, q);
    }
    if (p === '/api/test' && req.method === 'POST') {
      const b = JSON.parse(await readBody(req)); const n = (subs[b.user] || []).length;
      notifyUser(b.user, { title: 'IIUC Smart Campus', body: 'Background notifications are working. You will get class and CT reminders even when the app is closed.', tag: 'test-' + Date.now() });
      return json(res, 200, { devices: n });
    }
    const name = p === '/' ? 'index.html' : p.slice(1);
    if (STATIC[name]) { res.writeHead(200, { 'Content-Type': STATIC[name], 'Cache-Control': 'no-cache' }); return res.end(fs.readFileSync(path.join(__dirname, name))); }
    res.writeHead(404); res.end('Not found');
  } catch (e) { json(res, 500, { error: String(e.message || e) }); }
}).listen(PORT, () => {
  console.log('IIUC Smart Campus server running on http://localhost:' + PORT + '  (campus time zone UTC' + (TZ >= 0 ? '+' : '') + TZ / 60 + ')');
  setInterval(tick, 20000); tick();
});
