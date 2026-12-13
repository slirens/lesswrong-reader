import { url } from '@kit.ArkTS';

export const LESSWRONG_HOME: string = 'https://www.lesswrong.com/';

export function parseHttps(value: string): url.URL | undefined {
  const cleaned = value.trim();
  if (!/^https:\/\//i.test(cleaned) || /[\s\\]/.test(cleaned)) {
    return undefined;
  }
  try {
    const parsed = url.URL.parseURL(cleaned);
    if (parsed.protocol === 'https:' && parsed.hostname && !parsed.username && !parsed.password) {
      return parsed;
    }
  } catch (_) {
    return undefined;
  }
  return undefined;
}

export function readerOrigin(value: string): string {
  const parsed = parseHttps(value);
  if (!parsed || parsed.pathname !== '/' || parsed.search || parsed.hash) {
    return '';
  }
  return parsed.origin;
}

export function lessWrongUrl(value: string): url.URL | undefined {
  const parsed = parseHttps(value);
  if (parsed && (parsed.hostname === 'www.lesswrong.com' || parsed.hostname === 'lesswrong.com') &&
    (!parsed.port || parsed.port === '443')) {
    return parsed;
  }
  return undefined;
}

export function readerLinkForPost(origin: string, value: string): string {
  const parsed = lessWrongUrl(value);
  if (!parsed || !/^\/posts\/[A-Za-z0-9]{12,40}(?:\/[A-Za-z0-9_%.-]{1,240})?\/?$/.test(parsed.pathname) ||
    /%(?:2f|5c|00|25)/i.test(parsed.pathname)) {
    return '';
  }
  return `${origin}/?post=${encodeURIComponent('https://www.lesswrong.com' + parsed.pathname)}`;
}
