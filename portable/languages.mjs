// Keep API instructions on a fixed allowlist, separate from localized UI labels.
export const targets = Object.freeze({
  en: "English", "zh-CN": "Simplified Chinese", "zh-TW": "Traditional Chinese",
  ja: "Japanese", ko: "Korean", es: "Spanish", de: "German", fr: "French",
  ru: "Russian", pt: "Portuguese", id: "Indonesian"
});

export const nativeNames = Object.freeze({
  en: "English", "zh-CN": "简体中文", "zh-TW": "繁體中文", ja: "日本語",
  ko: "한국어", es: "Español", de: "Deutsch", fr: "Français", ru: "Русский",
  pt: "Português", id: "Bahasa Indonesia"
});

export function systemLanguage(locale) {
  try {
    const language = new Intl.Locale(String(locale).replaceAll("_", "-"));
    if (language.language === "zh") return language.maximize().script === "Hant" ? "zh-TW" : "zh-CN";
    if (Object.hasOwn(targets, language.language)) return language.language;
  } catch { /* Use the same fallback for missing, malformed and unsupported locale tags. */ }
  return "en";
}

export function preference(code) {
  return typeof code === "string" && Object.hasOwn(targets, code) ? code : "system";
}

export function resolveTarget(code, system) {
  return preference(code) === "system" ? system : code;
}
