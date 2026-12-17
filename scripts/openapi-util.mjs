import fs from 'node:fs';
import path from 'node:path';

const [mode, url, filePath] = process.argv.slice(2);

if (!mode || !url || !filePath) {
  console.error('Usage: node scripts/openapi-util.mjs <sync|check> <apiDocsUrl> <contractFile>');
  process.exit(1);
}

function sortKeys(value) {
  if (Array.isArray(value)) {
    return value.map(sortKeys);
  }
  if (value && typeof value === 'object') {
    const out = {};
    for (const key of Object.keys(value).sort()) {
      out[key] = sortKeys(value[key]);
    }
    return out;
  }
  return value;
}

async function fetchWithIpv4Fallback(targetUrl) {
  try {
    return await fetch(targetUrl);
  } catch (err) {
    if (targetUrl.includes('://localhost:')) {
      const ipv4Url = targetUrl.replace('://localhost:', '://127.0.0.1:');
      return await fetch(ipv4Url);
    }
    throw err;
  }
}

async function fetchNormalized(targetUrl) {
  const res = await fetchWithIpv4Fallback(targetUrl);
  if (!res.ok) {
    throw new Error(`HTTP ${res.status} fetching ${targetUrl}`);
  }
  const json = await res.json();
  return JSON.stringify(sortKeys(json), null, 2) + '\n';
}

try {
  const live = await fetchNormalized(url);

  if (mode === 'sync') {
    fs.mkdirSync(path.dirname(filePath), { recursive: true });
    fs.writeFileSync(filePath, live, 'utf8');
    console.log(`[OK] Saved canonical OpenAPI contract (${live.length} bytes) -> ${filePath}`);
  } else if (mode === 'check') {
    if (!fs.existsSync(filePath)) {
      console.error(`[FAIL] Missing committed OpenAPI contract at ${filePath}. Run sync-openapi-contract first.`);
      process.exit(1);
    }
    const committed = fs.readFileSync(filePath, 'utf8').replace(/\r\n/g, '\n');
    if (live !== committed) {
      console.error('[FAIL] OpenAPI contract drift detected! Run scripts/sync-openapi-contract.ps1 and commit updated contract + client.');
      process.exit(1);
    }
    console.log('[PASS] OpenAPI contract matches live /v3/api-docs (zero drift).');
  } else {
    throw new Error(`Unknown mode: ${mode}`);
  }
} catch (err) {
  const causeMsg = err?.cause ? ` (${err.cause.code || err.cause.message || err.cause})` : '';
  console.error(`[ERROR] ${err.message || err}${causeMsg}`);
  process.exit(1);
}