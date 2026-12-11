import crypto from 'node:crypto';
import http from 'node:http';
import { pathToFileURL } from 'node:url';
import {
  VERIFICATION_STATUSES,
  createJsonStore,
  createSessionToken,
  hashPasswordScrypt,
  verifyPasswordScrypt,
  verifySessionToken
} from './store.mjs';
import { runDiscoveryForAllSources } from './discover.mjs';

function sendJson(res, statusCode, data) {
  const payload = JSON.stringify(data);
  res.writeHead(statusCode, {
    'Content-Type': 'application/json; charset=utf-8',
    'Cache-Control': 'no-store'
  });
  res.end(payload);
}

async function readJsonBody(req) {
  const chunks = [];
  let total = 0;
  for await (const chunk of req) {
    total += chunk.length;
    if (total > 1024 * 1024) throw new Error('Payload too large');
    chunks.push(chunk);
  }
  const raw = Buffer.concat(chunks).toString('utf8').trim();
  if (!raw) return {};
  return JSON.parse(raw);
}

export function createDhammaEventsServer(options = {}) {
  const env = options.env || process.env;
  const allowLocalForTests = Boolean(options.allowLocalForTests || env.ALLOW_LOCAL_TEST_SOURCES === '1');
  const store = options.store || createJsonStore(env.DATA_FILE || './data/dhamma_events_db.json');

  const sessionSecret = env.ADMIN_SESSION_SECRET || crypto.randomBytes(32).toString('hex');
  const adminEmail = String(env.ADMIN_EMAIL || '').trim().toLowerCase();
  const configuredHash = String(env.ADMIN_PASSWORD_SCRYPT_HASH || '').trim()
    || (env.ADMIN_PASSWORD_PLAIN ? hashPasswordScrypt(env.ADMIN_PASSWORD_PLAIN) : '');

  function requireAdmin(req, res) {
    const auth = req.headers.authorization || '';
    if (!auth.startsWith('Bearer ')) {
      sendJson(res, 401, { error: 'Unauthorized: Bearer token required' });
      return null;
    }
    const token = auth.slice('Bearer '.length).trim();
    const session = verifySessionToken(token, sessionSecret, store.revokedSet());
    if (!session) {
      sendJson(res, 401, { error: 'Unauthorized: Invalid or expired admin session' });
      return null;
    }
    if (session.role !== 'ADMIN') {
      sendJson(res, 403, { error: 'Forbidden: Admin role required' });
      return null;
    }
    return { token, session };
  }

  const server = http.createServer(async (req, res) => {
    const url = new URL(req.url || '/', `http://${req.headers.host || 'localhost'}`);
    const pathname = url.pathname.replace(/\/+$/, '') || '/';
    const method = (req.method || 'GET').toUpperCase();

    try {
      if (method === 'GET' && pathname === '/api/health') {
        return sendJson(res, 200, { ok: true, timezone: 'Asia/Yangon', authConfigured: Boolean(adminEmail && configuredHash) });
      }

      // Public read-only endpoint: NEVER leaks PENDING, REJECTED, or HIDDEN events
      if (method === 'GET' && pathname === '/api/events') {
        const verifiedOnly = store.listEvents('VERIFIED');
        return sendJson(res, 200, {
          total: verifiedOnly.length,
          timezone: 'Asia/Yangon',
          items: verifiedOnly
        });
      }

      // Admin Authentication
      if (method === 'POST' && pathname === '/api/admin/auth/login') {
        if (!adminEmail || !configuredHash) {
          return sendJson(res, 503, { error: 'Server admin credentials are not configured (ADMIN_EMAIL / ADMIN_PASSWORD_SCRYPT_HASH missing)' });
        }
        const body = await readJsonBody(req);
        const submittedEmail = String(body.email || '').trim().toLowerCase();
        const submittedPass = String(body.password || '');
        if (!submittedEmail || submittedEmail !== adminEmail || !verifyPasswordScrypt(submittedPass, configuredHash)) {
          return sendJson(res, 401, { error: 'Invalid admin email or password' });
        }
        const { token, session } = createSessionToken({ email: adminEmail, role: 'ADMIN' }, sessionSecret);
        return sendJson(res, 200, {
          token,
          admin: {
            email: session.email,
            role: session.role,
            expiresAt: session.exp
          }
        });
      }

      if (method === 'GET' && pathname === '/api/admin/auth/session') {
        const ctx = requireAdmin(req, res);
        if (!ctx) return;
        return sendJson(res, 200, {
          authenticated: true,
          admin: {
            email: ctx.session.email,
            role: ctx.session.role,
            expiresAt: ctx.session.exp
          }
        });
      }

      if (method === 'POST' && pathname === '/api/admin/auth/logout') {
        const ctx = requireAdmin(req, res);
        if (!ctx) return;
        store.revokeToken(ctx.session.jti, ctx.session.exp);
        return sendJson(res, 200, { ok: true });
      }

      // Protected Admin Routes
      if (pathname.startsWith('/api/admin/')) {
        const ctx = requireAdmin(req, res);
        if (!ctx) return;

        if (method === 'GET' && pathname === '/api/admin/events') {
          const statusParam = (url.searchParams.get('verificationStatus') || '').trim().toUpperCase();
          const filter = VERIFICATION_STATUSES.includes(statusParam) ? statusParam : null;
          const items = store.listEvents(filter);
          return sendJson(res, 200, { total: items.length, items });
        }

        if (method === 'POST' && pathname === '/api/admin/events') {
          const body = await readJsonBody(req);
          const result = store.upsertEvent(body, {
            defaultStatus: VERIFICATION_STATUSES.includes(body.verificationStatus) ? body.verificationStatus : 'PENDING'
          });
          return sendJson(res, result.inserted ? 201 : 200, { inserted: result.inserted, item: result.event });
        }

        if (method === 'POST' && pathname === '/api/admin/events/discover') {
          const summary = await runDiscoveryForAllSources(store, env);
          return sendJson(res, 200, summary);
        }

        const verifyMatch = pathname.match(/^\/api\/admin\/events\/([^/]+)\/verify$/);
        if (method === 'POST' && verifyMatch) {
          const body = await readJsonBody(req);
          const updated = store.verifyEvent(verifyMatch[1], String(body.status || '').toUpperCase(), ctx.session.email, body.note || '');
          if (!updated) return sendJson(res, 404, { error: 'Event not found' });
          return sendJson(res, 200, { item: updated });
        }

        const eventItemMatch = pathname.match(/^\/api\/admin\/events\/([^/]+)$/);
        if (eventItemMatch && (method === 'PATCH' || method === 'PUT')) {
          const body = await readJsonBody(req);
          const updated = store.updateEvent(eventItemMatch[1], body);
          if (!updated) return sendJson(res, 404, { error: 'Event not found' });
          return sendJson(res, 200, { item: updated });
        }
        if (eventItemMatch && method === 'DELETE') {
          const deleted = store.deleteEvent(eventItemMatch[1]);
          if (!deleted) return sendJson(res, 404, { error: 'Event not found' });
          return sendJson(res, 200, { ok: true, id: eventItemMatch[1] });
        }

        if (method === 'GET' && pathname === '/api/admin/event-sources') {
          const items = store.listSources();
          return sendJson(res, 200, { total: items.length, items });
        }
        if (method === 'POST' && pathname === '/api/admin/event-sources') {
          const body = await readJsonBody(req);
          const created = store.createSource(body, { allowLocalForTests });
          return sendJson(res, 201, { item: created });
        }
        const sourceItemMatch = pathname.match(/^\/api\/admin\/event-sources\/([^/]+)$/);
        if (sourceItemMatch && (method === 'PATCH' || method === 'PUT')) {
          const body = await readJsonBody(req);
          const updated = store.updateSource(sourceItemMatch[1], body);
          if (!updated) return sendJson(res, 404, { error: 'Source not found' });
          return sendJson(res, 200, { item: updated });
        }
        if (sourceItemMatch && method === 'DELETE') {
          const deleted = store.deleteSource(sourceItemMatch[1]);
          if (!deleted) return sendJson(res, 404, { error: 'Source not found' });
          return sendJson(res, 200, { ok: true, id: sourceItemMatch[1] });
        }

        if (method === 'GET' && pathname === '/api/admin/discovery-logs') {
          const items = store.listDiscoveryLogs();
          return sendJson(res, 200, { total: items.length, items });
        }

        return sendJson(res, 404, { error: 'Unknown admin endpoint' });
      }

      return sendJson(res, 404, { error: 'Not found' });
    } catch (err) {
      return sendJson(res, 400, { error: err?.message || 'Bad request' });
    }
  });

  return { server, store };
}

const isEntrypoint = process.argv[1] && import.meta.url === pathToFileURL(process.argv[1]).href;
if (isEntrypoint) {
  const port = Number(process.env.PORT || 8787);
  const host = process.env.HOST || '0.0.0.0';
  const { server, store } = createDhammaEventsServer();
  const pollMinutes = Math.max(5, Number(process.env.POLL_INTERVAL_MINUTES || 20));
  setInterval(() => {
    runDiscoveryForAllSources(store, process.env).catch(() => {});
  }, pollMinutes * 60 * 1000).unref();

  server.listen(port, host, () => {
    console.log(`Dhamma Events Admin & Discovery Server listening on http://${host}:${port}`);
  });
}
