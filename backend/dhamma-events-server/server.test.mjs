import test from 'node:test';
import assert from 'node:assert/strict';
import http from 'node:http';
import { createDhammaEventsServer } from './server.mjs';
import { createJsonStore, hashPasswordScrypt } from './store.mjs';

test('Dhamma Events Server enforces Admin auth, discovery quarantine, and public VERIFIED isolation', async () => {
  // 1. Spin up a real local Atom RSS source feed server simulating YouTube Channel Atom XML
  const feedXml = `<?xml version="1.0" encoding="UTF-8"?>
  <feed xmlns:media="http://search.search.yahoo.com/mrss/" xmlns="http://www.w3.org/2005/Atom">
    <title>Sitagu Official</title>
    <entry>
      <title>သီတဂူဆရာတော် တိုက်ရိုက် Live တရားပွဲ</title>
      <link rel="alternate" href="https://youtu.be/abc123Live?si=tracking"/>
      <published>${new Date(Date.now() + 3600_000).toISOString()}</published>
      <media:description>Live Dhamma Discourse Myanmar</media:description>
    </entry>
    <entry>
      <title>Unrelated Cooking Video</title>
      <link rel="alternate" href="https://youtu.be/skip999"/>
      <published>${new Date().toISOString()}</published>
      <media:description>Kitchen recipe vlog</media:description>
    </entry>
  </feed>`;

  const feedServer = http.createServer((req, res) => {
    res.writeHead(200, { 'Content-Type': 'application/atom+xml; charset=utf-8' });
    res.end(feedXml);
  });
  await new Promise((resolve) => feedServer.listen(0, '127.0.0.1', resolve));
  const feedPort = feedServer.address().port;

  // 2. Spin up Dhamma Events Server with scrypt password hash
  const adminEmail = 'dhamma.admin@example.com';
  const adminPass = 'StrongTestPassword!99';
  const { server } = createDhammaEventsServer({
    allowLocalForTests: true,
    store: createJsonStore(null),
    env: {
      ADMIN_EMAIL: adminEmail,
      ADMIN_PASSWORD_SCRYPT_HASH: hashPasswordScrypt(adminPass),
      ADMIN_SESSION_SECRET: 'test-session-secret-0123456789abcdef',
      ALLOW_LOCAL_TEST_SOURCES: '1'
    }
  });
  await new Promise((resolve) => server.listen(0, '127.0.0.1', resolve));
  const port = server.address().port;
  const baseUrl = `http://127.0.0.1:${port}`;

  try {
    // A. Unauthenticated calls to /api/admin/* MUST fail closed with 401
    const unauthEvents = await fetch(`${baseUrl}/api/admin/events`);
    assert.equal(unauthEvents.status, 401);
    const unauthDiscover = await fetch(`${baseUrl}/api/admin/events/discover`, { method: 'POST' });
    assert.equal(unauthDiscover.status, 401);

    // B. Wrong password login MUST return 401
    const badLogin = await fetch(`${baseUrl}/api/admin/auth/login`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ email: adminEmail, password: 'WrongPassword!' })
    });
    assert.equal(badLogin.status, 401);

    // C. Valid Admin Login succeeds and returns Bearer token
    const goodLogin = await fetch(`${baseUrl}/api/admin/auth/login`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ email: adminEmail, password: adminPass })
    });
    assert.equal(goodLogin.status, 200);
    const loginJson = await goodLogin.json();
    assert.ok(loginJson.token);
    assert.equal(loginJson.admin.role, 'ADMIN');

    const authHeaders = {
      'Content-Type': 'application/json',
      Authorization: `Bearer ${loginJson.token}`
    };

    // D. SSRF check blocks private network URLs when allowLocalForTests=false
    const ssrfStore = createJsonStore(null);
    assert.throws(() => {
      ssrfStore.createSource(
        { name: 'SSRF', platform: 'WEBSITE', feedOrPageUrl: 'https://169.254.169.254/latest' },
        { allowLocalForTests: false }
      );
    }, /SSRF protection/);

    // E. Admin adds a valid YouTube RSS Source and runs discovery
    const addSourceRes = await fetch(`${baseUrl}/api/admin/event-sources`, {
      method: 'POST',
      headers: authHeaders,
      body: JSON.stringify({
        name: 'သီတဂူ Channel',
        platform: 'YOUTUBE',
        channelOrPageId: 'UC_TEST_SITAGU',
        feedOrPageUrl: `http://127.0.0.1:${feedPort}/feed.xml`
      })
    });
    assert.equal(addSourceRes.status, 201);

    const discoverRes = await fetch(`${baseUrl}/api/admin/events/discover`, {
      method: 'POST',
      headers: authHeaders
    });
    assert.equal(discoverRes.status, 200);
    const discoverData = await discoverRes.json();
    assert.equal(discoverData.fetchedTotal, 1);
    assert.equal(discoverData.insertedTotal, 1);

    // F. Discovered event MUST be quarantined as PENDING (invisible to public /api/events)
    const publicBefore = await (await fetch(`${baseUrl}/api/events?status=verified`)).json();
    assert.equal(publicBefore.items.length, 0);

    const pendingList = await (await fetch(`${baseUrl}/api/admin/events?verificationStatus=PENDING`, {
      headers: authHeaders
    })).json();
    assert.equal(pendingList.items.length, 1);
    const evtId = pendingList.items[0].id;

    // G. Running discovery again deduplicates the same event
    const discoverAgain = await (await fetch(`${baseUrl}/api/admin/events/discover`, {
      method: 'POST',
      headers: authHeaders
    })).json();
    assert.equal(discoverAgain.insertedTotal, 0);
    assert.equal(discoverAgain.dedupedTotal, 1);

    // H. Admin approves (VERIFIED) -> immediately visible in public /api/events
    const verifyRes = await fetch(`${baseUrl}/api/admin/events/${evtId}/verify`, {
      method: 'POST',
      headers: authHeaders,
      body: JSON.stringify({ status: 'VERIFIED', note: 'Confirmed by Sitagu office' })
    });
    assert.equal(verifyRes.status, 200);
    const publicAfterVerify = await (await fetch(`${baseUrl}/api/events?status=verified`)).json();
    assert.equal(publicAfterVerify.items.length, 1);
    assert.equal(publicAfterVerify.items[0].verificationStatus, 'VERIFIED');

    // H2. Reject & Hide states keep events isolated from public /api/events
    const rejectRes = await fetch(`${baseUrl}/api/admin/events/${evtId}/verify`, {
      method: 'POST',
      headers: authHeaders,
      body: JSON.stringify({ status: 'REJECTED', note: 'Duplicate check' })
    });
    assert.equal(rejectRes.status, 200);
    assert.equal((await (await fetch(`${baseUrl}/api/events?status=verified`)).json()).items.length, 0);

    // I. Admin updates details + hides -> hidden from public immediately
    const updateRes = await fetch(`${baseUrl}/api/admin/events/${evtId}`, {
      method: 'PUT',
      headers: authHeaders,
      body: JSON.stringify({ location: 'ရန်ကုန်မြို့', pinned: true, verificationStatus: 'HIDDEN' })
    });
    assert.equal(updateRes.status, 200);
    const publicAfterHide = await (await fetch(`${baseUrl}/api/events?status=verified`)).json();
    assert.equal(publicAfterHide.items.length, 0);

    // J. Logs record discovery runs
    const logsData = await (await fetch(`${baseUrl}/api/admin/discovery-logs`, { headers: authHeaders })).json();
    assert.equal(logsData.items.length, 2);

    // K. Logout revokes Bearer token so subsequent admin calls fail with 401
    const logoutRes = await fetch(`${baseUrl}/api/admin/auth/logout`, { method: 'POST', headers: authHeaders });
    assert.equal(logoutRes.status, 200);
    const afterLogout = await fetch(`${baseUrl}/api/admin/auth/session`, { headers: authHeaders });
    assert.equal(afterLogout.status, 401);

    // L. Expired session tokens fail closed with 401
    const { createSessionToken } = await import('./store.mjs');
    const shortLived = createSessionToken(
      { email: adminEmail, role: 'ADMIN' },
      'test-session-secret-0123456789abcdef',
      15
    );
    await new Promise((r) => setTimeout(r, 40));
    const expiredRes = await fetch(`${baseUrl}/api/admin/events`, {
      headers: { Authorization: `Bearer ${shortLived.token}` }
    });
    assert.equal(expiredRes.status, 401);
  } finally {
    await new Promise((resolve) => server.close(resolve));
    await new Promise((resolve) => feedServer.close(resolve));
  }
});
