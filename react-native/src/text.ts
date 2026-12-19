// Text helpers for the API tester and Text tools. Everything runs on the phone.
import * as Crypto from 'expo-crypto';
import { dateTime, t } from './i18n';

/** JSON gets indented; anything else is returned as is. */
export function pretty(s: string) {
  const x = s.trim();
  if (x.startsWith('{') || x.startsWith('[')) {
    try { return JSON.stringify(JSON.parse(x), null, 2); } catch { /* not JSON */ }
  }
  return s;
}

export function size(n: number) {
  if (n < 1024) return `${n} B`;
  if (n < 1048576) return `${(n / 1024).toFixed(1)} KB`;
  if (n < 1073741824) return `${(n / 1048576).toFixed(1)} MB`;
  return `${(n / 1073741824).toFixed(1)} GB`;
}

const B64 = 'ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789+/';

function toBase64(bytes: Uint8Array) {
  let out = '';
  for (let i = 0; i < bytes.length; i += 3) {
    const n = (bytes[i] << 16) | ((bytes[i + 1] ?? 0) << 8) | (bytes[i + 2] ?? 0);
    out += B64[(n >> 18) & 63] + B64[(n >> 12) & 63] + (i + 1 < bytes.length ? B64[(n >> 6) & 63] : '=') + (i + 2 < bytes.length ? B64[n & 63] : '=');
  }
  return out;
}

/** Standard or URL-safe Base64, with or without padding, to text. */
function fromBase64(s: string) {
  const clean = s.trim().replace(/-/g, '+').replace(/_/g, '/').replace(/[^A-Za-z0-9+/]/g, '');
  const bytes: number[] = [];
  let buf = 0, bits = 0;
  for (const ch of clean) {
    buf = (buf << 6) | B64.indexOf(ch);
    bits += 6;
    if (bits >= 8) { bits -= 8; bytes.push((buf >> bits) & 255); }
  }
  return new TextDecoder('utf-8', { fatal: true }).decode(new Uint8Array(bytes));
}

function jsonOrThrow(s: string) {
  const o = JSON.parse(s.trim());
  if (typeof o !== 'object' || o === null) throw new Error(t('tx_not_json'));
  return o;
}

function jwt(s: string) {
  const p = s.trim().split('.');
  if (p.length < 2) throw new Error(t('jwt_three_parts'));
  const head = fromBase64(p[0]), body = fromBase64(p[1]);
  let out = `${t('jwt_header')}\n${pretty(head)}\n\n${t('jwt_payload')}\n${pretty(body)}`;
  try {
    const j = JSON.parse(body);
    for (const k of ['iat', 'nbf', 'exp']) {
      if (typeof j[k] === 'number') {
        const ms = j[k] * 1000;
        out += `\n${k}: ${dateTime(ms)}`;
        if (k === 'exp') out += '  ' + t(ms < Date.now() ? 'jwt_expired' : 'jwt_valid');
      }
    }
  } catch { /* payload isn't JSON */ }
  return out + '\n\n' + t('jwt_unchecked');
}

function timestamp(s: string) {
  const x = s.trim();
  const show = (ms: number) => `${new Date(ms).toISOString().replace(/\.\d{3}Z$/, 'Z')}\n${dateTime(ms, true)}`;
  if (!x) {
    const now = Date.now();
    return `${t('ts_now')}\n${t('ts_seconds', Math.floor(now / 1000))}\n${t('ts_ms', now)}\n${show(now)}`;
  }
  if (/^\d{9,13}$/.test(x)) return show(x.length <= 10 ? Number(x) * 1000 : Number(x));
  if (/^\d{4}-\d{2}-\d{2}([ T]\d{2}:\d{2}(:\d{2})?)?(Z|[+-]\d{2}:?\d{2})?$/.test(x)) {
    const ms = Date.parse(x.replace(' ', 'T'));
    if (!Number.isNaN(ms)) return `${t('ts_seconds', Math.floor(ms / 1000))}\n${t('ts_ms', ms)}`;
  }
  throw new Error(t('ts_help'));
}

export type TextToolId = 'format' | 'minify' | 'jwt' | 'b64enc' | 'b64dec' | 'urlenc' | 'urldec' | 'sha256' | 'time' | 'uuid';

export const textTools: { id: TextToolId; label: () => string; run: (s: string) => string | Promise<string> }[] = [
  { id: 'format', label: () => t('tx_format_json'), run: (s) => JSON.stringify(jsonOrThrow(s), null, 2) },
  { id: 'minify', label: () => t('tx_minify_json'), run: (s) => JSON.stringify(jsonOrThrow(s)) },
  { id: 'jwt', label: () => t('tx_decode_jwt'), run: jwt },
  { id: 'b64enc', label: () => 'Base64 →', run: (s) => toBase64(new TextEncoder().encode(s)) },
  { id: 'b64dec', label: () => '← Base64', run: fromBase64 },
  { id: 'urlenc', label: () => t('tx_url_encode'), run: (s) => encodeURIComponent(s) },
  { id: 'urldec', label: () => t('tx_url_decode'), run: (s) => decodeURIComponent(s.replace(/\+/g, ' ')) },
  { id: 'sha256', label: () => 'SHA-256', run: (s) => Crypto.digestStringAsync(Crypto.CryptoDigestAlgorithm.SHA256, s) },
  { id: 'time', label: () => t('tx_timestamp'), run: timestamp },
  { id: 'uuid', label: () => t('tx_new_uuid'), run: () => Crypto.randomUUID() },
];
