// Colour maths for the Contrast and Colour scale tools (same formulas as the Java app).

/** "#abc", "abc", "#aabbcc" → 0xRRGGBB, or null. */
export function parseHex(s: string): number | null {
  let h = s.trim().replace('#', '');
  if (h.length === 3) h = h.split('').map((c) => c + c).join('');
  return /^[0-9a-fA-F]{6}$/.test(h) ? parseInt(h, 16) : null;
}

export const hex = (c: number) => '#' + c.toString(16).toUpperCase().padStart(6, '0');
const rgb = (c: number) => [(c >> 16) & 255, (c >> 8) & 255, c & 255];

function lum(c: number) {
  const [r, g, b] = rgb(c).map((v) => { const x = v / 255; return x <= 0.03928 ? x / 12.92 : Math.pow((x + 0.055) / 1.055, 2.4); });
  return 0.2126 * r + 0.7152 * g + 0.0722 * b;
}

/** WCAG contrast ratio, 1–21. */
export function ratio(a: number, b: number) {
  const la = lum(a), lb = lum(b);
  return (Math.max(la, lb) + 0.05) / (Math.min(la, lb) + 0.05);
}

function toHsl(c: number): [number, number, number] {
  const [r, g, b] = rgb(c).map((v) => v / 255);
  const max = Math.max(r, g, b), min = Math.min(r, g, b), l = (max + min) / 2, d = max - min;
  let h = 0, s = 0;
  if (d !== 0) {
    s = d / (1 - Math.abs(2 * l - 1));
    if (max === r) h = ((g - b) / d) % 6;
    else if (max === g) h = (b - r) / d + 2;
    else h = (r - g) / d + 4;
    h *= 60;
    if (h < 0) h += 360;
  }
  return [h, s, l];
}

function fromHsl(h: number, s: number, l: number) {
  const c = (1 - Math.abs(2 * l - 1)) * s, x = c * (1 - Math.abs(((h / 60) % 2) - 1)), m = l - c / 2;
  const [r, g, b] = h < 60 ? [c, x, 0] : h < 120 ? [x, c, 0] : h < 180 ? [0, c, x] : h < 240 ? [0, x, c] : h < 300 ? [x, 0, c] : [c, 0, x];
  return (Math.round((r + m) * 255) << 16) | (Math.round((g + m) * 255) << 8) | Math.round((b + m) * 255);
}

export const STEPS = [50, 100, 200, 300, 400, 500, 600, 700, 800, 900];

/** A 50–900 scale around a base colour (the base becomes 500). */
export function scale(base: number): number[] {
  const [h, s, l] = toHsl(base);
  const light = [0.97, 0.93, 0.85, 0.75, 0.64, l, 0.42, 0.34, 0.26, 0.18];
  return STEPS.map((_, i) => i === 5 ? base
    : fromHsl(h, Math.min(1, s * (i < 5 ? 0.9 + i * 0.02 : 1)), i < 5 ? Math.max(light[i], l) : Math.min(light[i], l)));
}

/** White or black, whichever reads better on c. */
export const onColor = (c: number) => (ratio(0xffffff, c) >= ratio(0x000000, c) ? 0xffffff : 0x000000);

/** "16", "1.25", "0.5": a number without trailing zeros. */
export function trim(n: number) {
  return Number.isInteger(n) ? String(n) : n.toFixed(2).replace(/0+$/, '').replace(/\.$/, '');
}
