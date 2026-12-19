// The app follows the phone's language (22 languages, copied from the Java app's strings.xml).
import { getLocales } from 'expo-localization';
import { I18nManager } from 'react-native';
import { packs } from './i18n-packs';

const en = packs.en as Record<string, string | string[]>;
const phone = getLocales()[0];
const code = (phone?.languageCode ?? 'en').toLowerCase();

/** The language the app shows, e.g. "hi"; English when the phone's language isn't translated. */
export const lang = packs[code] ? code : 'en';
/** BCP-47 tag for dates and numbers, e.g. "hi-IN". */
export const locale = phone?.languageTag ?? 'en-US';
export const rtl = lang === 'ar' || lang === 'ur';
I18nManager.allowRTL(true);

const pack = packs[lang] as Record<string, string | string[]>;

/** The design system draws its own icons and pass/fail marks, so drop the text symbols the Java app used. */
function tidy(s: string) {
  return s.replace(/^[‹✓✕⇄★+]\s+/, '').replace(/ {2,}/g, ' ');
}

/** A string in the phone's language; {1}, {2}… are filled with args. */
export function t(key: string, ...args: (string | number)[]): string {
  const raw = pack[key] ?? en[key];
  if (typeof raw !== 'string') return key;
  return tidy(raw).replace(/\{(\d)\}/g, (_, n) => String(args[Number(n) - 1] ?? ''));
}

/** A date and time the way the phone's language writes it. */
export function dateTime(ms: number, long = false): string {
  try {
    return new Intl.DateTimeFormat(locale, long
      ? { weekday: 'short', day: 'numeric', month: 'short', year: 'numeric', hour: '2-digit', minute: '2-digit', second: '2-digit', timeZoneName: 'short' }
      : { day: 'numeric', month: 'short', year: 'numeric', hour: '2-digit', minute: '2-digit', second: '2-digit' }).format(new Date(ms));
  } catch {
    return new Date(ms).toString();
  }
}
