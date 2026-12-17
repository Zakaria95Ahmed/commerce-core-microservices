export interface PlatformRuntimeConfig {
  readonly apiBaseUrl?: string;
  readonly storefrontOrigin?: string;
  readonly adminOrigin?: string;
}

declare global {
  interface Window {
    __ECOM_CONFIG__?: PlatformRuntimeConfig;
  }
}

interface RuntimeGlobalScope {
  readonly __ECOM_CONFIG__?: PlatformRuntimeConfig;
  readonly process?: {
    readonly env?: Record<string, string | undefined>;
  };
}

function readRuntimeGlobal(): RuntimeGlobalScope | undefined {
  if (typeof globalThis === 'undefined') {
    return undefined;
  }
  return globalThis as unknown as RuntimeGlobalScope;
}

function readWindowConfig(): PlatformRuntimeConfig | undefined {
  return readRuntimeGlobal()?.__ECOM_CONFIG__;
}

function readEnvApiBaseUrl(): string | undefined {
  const val = readRuntimeGlobal()?.process?.env?.['ECOM_API_BASE_URL'];
  return typeof val === 'string' ? val : undefined;
}

function isLocalDevHttpOrigin(): boolean {
  if (typeof window === 'undefined' || !window.location) {
    return true; // SSR / Vitest default fallback
  }
  const host = window.location.hostname;
  const port = window.location.port;
  const proto = window.location.protocol;
  const isLoopback = host === 'localhost' || host === '127.0.0.1';
  return isLoopback && proto === 'http:' && (port === '4200' || port === '4300' || port === '3000' || port === '');
}

/**
 * Resolves the API base URL without hardcoding production domains:
 * 1. Explicit runtime override via window.__ECOM_CONFIG__.apiBaseUrl (env-config.js / container entrypoint)
 * 2. SSR / Node process.env['ECOM_API_BASE_URL'] when present
 * 3. Local dev ports (4200/4300) -> local Spring Boot dev server
 * 4. Production / Staging / Reverse Proxy -> Same-Origin relative path ('')
 */
export function resolveApiBaseUrl(): string {
  const cfg = readWindowConfig();
  if (cfg && typeof cfg.apiBaseUrl === 'string') {
    return cfg.apiBaseUrl.replace(/\/+$/, '');
  }
  const envUrl = readEnvApiBaseUrl();
  if (envUrl !== undefined) {
    return envUrl.replace(/\/+$/, '');
  }
  if (isLocalDevHttpOrigin()) {
    return 'http://localhost:8080';
  }
  return '';
}

export function resolveStorefrontOrigin(): string {
  const cfg = readWindowConfig();
  if (cfg && typeof cfg.storefrontOrigin === 'string') {
    return cfg.storefrontOrigin.replace(/\/+$/, '');
  }
  if (isLocalDevHttpOrigin()) {
    return 'http://localhost:4200';
  }
  return typeof window !== 'undefined' && window.location ? window.location.origin : '';
}

export function resolveAdminOrigin(): string {
  const cfg = readWindowConfig();
  if (cfg && typeof cfg.adminOrigin === 'string') {
    return cfg.adminOrigin.replace(/\/+$/, '');
  }
  if (isLocalDevHttpOrigin()) {
    return 'http://localhost:4300';
  }
  return typeof window !== 'undefined' && window.location ? `${window.location.origin}/admin` : '/admin';
}