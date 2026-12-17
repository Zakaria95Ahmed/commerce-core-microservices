import fs from 'node:fs';
import path from 'node:path';

const args = process.argv.slice(2);
const url = args[0] || 'http://localhost:8080/v3/api-docs';
const outputFile = args[1] || path.resolve('contracts/openapi/openapi.json');
const checkDrift = args.includes('--check-drift');

try {
  console.log(`Fetching OpenAPI contract from ${url} ...`);
  const res = await fetch(url);
  if (!res.ok) {
    console.error(`HTTP ${res.status} while fetching ${url}`);
    process.exit(1);
  }
  const data = await res.json();
  const formatted = JSON.stringify(data, null, 2) + '\n';

  if (checkDrift) {
    if (!fs.existsSync(outputFile)) {
      console.error(`OpenAPI contract missing at ${outputFile}. Run without --check-drift first.`);
      process.exit(1);
    }
    const committed = fs.readFileSync(outputFile, 'utf8').replace(/\r\n/g, '\n');
    if (committed !== formatted) {
      console.error('OPENAPI CONTRACT DRIFT DETECTED! Update contracts/openapi/openapi.json and re-run npm run api:gen.');
      process.exit(1);
    }
    console.log('[PASS] OpenAPI contract matches committed artifact (0 drift).');
    process.exit(0);
  }

  fs.mkdirSync(path.dirname(outputFile), { recursive: true });
  fs.writeFileSync(outputFile, formatted, 'utf8');
  console.log(`[OK] Saved OpenAPI contract to ${outputFile}`);
} catch (err) {
  console.error(err);
  process.exit(1);
}