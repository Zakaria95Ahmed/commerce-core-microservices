import {
  AngularNodeAppEngine,
  createNodeRequestHandler,
  isMainModule,
  writeResponseToNodeResponse,
} from '@angular/ssr/node';
import express from 'express';
import { dirname, resolve } from 'node:path';
import { fileURLToPath } from 'node:url';

const serverDistFolder = dirname(fileURLToPath(import.meta.url));
const browserDistFolder = resolve(serverDistFolder, '../browser');

const app = express();
const angularApp = new AngularNodeAppEngine();

function resolveRequestOrigin(req: express.Request): string {
  const proto = (req.headers['x-forwarded-proto'] as string) || req.protocol || 'http';
  const host = (req.headers['x-forwarded-host'] as string) || req.get('host') || 'localhost:4200';
  return `${proto}://${host}`;
}

function escapeXml(value: string): string {
  return value
    .replaceAll('&', '&amp;')
    .replaceAll('<', '&lt;')
    .replaceAll('>', '&gt;')
    .replaceAll('"', '&quot;')
    .replaceAll("'", '&apos;');
}

/**
 * Dynamic robots.txt per Spec v2.1 Section 9.2 (index storefront, disallow transactional/private routes)
 */
app.get('/robots.txt', (req, res) => {
  const origin = resolveRequestOrigin(req);
  const body = [
    'User-agent: *',
    'Allow: /',
    'Disallow: /cart',
    'Disallow: /checkout',
    'Disallow: /account',
    'Disallow: /forgot-password',
    'Disallow: /reset-password',
    'Disallow: /ar/cart',
    'Disallow: /ar/checkout',
    'Disallow: /ar/account',
    'Disallow: /en/cart',
    'Disallow: /en/checkout',
    'Disallow: /en/account',
    `Sitemap: ${origin}/sitemap.xml`,
    '',
  ].join('\n');
  res.type('text/plain; charset=utf-8').send(body);
});

/**
 * Dynamic bilingual XML sitemap with hreflang alternates for Arabic & English
 */
app.get('/sitemap.xml', async (req, res) => {
  const origin = resolveRequestOrigin(req);
  const apiBase = (process.env['ECOM_API_BASE_URL'] || 'http://127.0.0.1:8080').replace(/\/+$/, '');
  const paths: string[] = ['', '/shop', '/support'];

  try {
    const resp = await fetch(`${apiBase}/api/v1/catalog/products?size=100`, {
      signal: AbortSignal.timeout(3000),
    });
    if (resp.ok) {
      const data = (await resp.json()) as { items?: { slug?: string }[] };
      for (const item of data.items ?? []) {
        if (item.slug) {
          paths.push(`/products/${encodeURIComponent(item.slug)}`);
        }
      }
    }
  } catch {
    // Graceful fallback to static core routes when backend is temporarily unreachable
  }

  const entries = paths
    .map((suffix) => {
      const arLoc = escapeXml(`${origin}/ar${suffix}`);
      const enLoc = escapeXml(`${origin}/en${suffix}`);
      return (
        `  <url>\n` +
        `    <loc>${arLoc}</loc>\n` +
        `    <xhtml:link rel="alternate" hreflang="ar" href="${arLoc}"/>\n` +
        `    <xhtml:link rel="alternate" hreflang="en" href="${enLoc}"/>\n` +
        `    <xhtml:link rel="alternate" hreflang="x-default" href="${arLoc}"/>\n` +
        `  </url>`
      );
    })
    .join('\n');

  const xml =
    `<?xml version="1.0" encoding="UTF-8"?>\n` +
    `<urlset xmlns="http://www.sitemaps.org/schemas/sitemap/0.9" xmlns:xhtml="http://www.w3.org/1999/xhtml">\n` +
    `${entries}\n` +
    `</urlset>\n`;

  res.type('application/xml; charset=utf-8').send(xml);
});

app.use(
  express.static(browserDistFolder, {
    maxAge: '1y',
    index: false,
    redirect: false,
  }),
);

app.use('/**', (req, res, next) => {
  angularApp
    .handle(req)
    .then((response) =>
      response ? writeResponseToNodeResponse(response, res) : next(),
    )
    .catch(next);
});

if (isMainModule(import.meta.url) || process.env['pm_id']) {
  const port = process.env['PORT'] || 4000;
  const server = app.listen(port, async (error?: Error) => {
    if (error) {
      throw error;
    }

    console.log(`Node Express server listening on http://localhost:${port}`);
    if (process.env['NX_READY_SIGNAL_SOCKET']) {
      try {
        const load = new Function('s', 'return import(s)') as (
          s: string,
        ) => Promise<{ emitReadySignal(server: unknown): boolean }>;
        (await load('@nx/js/ready-signal')).emitReadySignal(server);
      } catch {
        // @nx/js isn't installed
      }
    }
  });
}

export const reqHandler = createNodeRequestHandler(app);