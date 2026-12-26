// Secrets to set in Cloudflare: GITHUB_TOKEN, REPO (owner/name), APP_KEY (your passcode)
const cors = {
  'Access-Control-Allow-Origin': '*',
  'Access-Control-Allow-Headers': 'X-App-Key, Content-Type',
  'Access-Control-Allow-Methods': 'GET, POST, OPTIONS'
};
const reply = (body, status = 200) => new Response(body, { status, headers: cors });

export default {
  async fetch(request, env) {
    if (request.method === 'OPTIONS') return reply(null, 204);
    if (!env.APP_KEY || request.headers.get('X-App-Key') !== env.APP_KEY) return reply('Wrong passcode', 401);

    const url = new URL(request.url);
    const id = url.searchParams.get('id') || '';
    if (!/^[a-z0-9-]{1,80}$/.test(id)) return reply('Bad id', 400);
    const model = `https://github.com/${env.REPO}/releases/download/${id}/${id}.glb`;

    if (url.pathname === '/upload' && request.method === 'POST') {
      // The phone sends GitHub-ready JSON, so it is passed straight through
      const res = await fetch(`https://api.github.com/repos/${env.REPO}/contents/captures/${id}.zip`, {
        method: 'PUT',
        headers: {
          Authorization: `Bearer ${env.GITHUB_TOKEN}`,
          Accept: 'application/vnd.github+json',
          'User-Agent': 'eazylife-3d'
        },
        body: request.body
      });
      return res.ok ? reply('ok') : reply(await res.text(), res.status);
    }
    if (url.pathname === '/status') {
      const res = await fetch(model, { method: 'HEAD', redirect: 'manual' });
      return reply(JSON.stringify({ ready: res.status === 302 }));
    }
    if (url.pathname === '/model') {
      const res = await fetch(model);
      return reply(res.body, res.status);
    }
    return reply('Not found', 404);
  }
};
