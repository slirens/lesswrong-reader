package com.lesswrongreader;

import java.util.Locale;

/** Native picker and allowlist shared by every translation and explanation provider. */
enum ReaderLanguage {
    SIMPLIFIED("zh-CN", "简体中文", "简体中文"),
    TRADITIONAL("zh-TW", "繁體中文", "繁體中文（台灣用語）"),
    ENGLISH("en", "English", "英语"),
    JAPANESE("ja", "日本語", "日语"),
    KOREAN("ko", "한국어", "韩语"),
    SPANISH("es", "Español", "西班牙语"),
    GERMAN("de", "Deutsch", "德语"),
    FRENCH("fr", "Français", "法语"),
    RUSSIAN("ru", "Русский", "俄语"),
    PORTUGUESE("pt", "Português", "葡萄牙语"),
    INDONESIAN("id", "Bahasa Indonesia", "印度尼西亚语");

    static final String SYSTEM = "system";
    final String code;
    final String label;
    final String promptName;

    ReaderLanguage(String code, String label, String promptName) {
        this.code = code;
        this.label = label;
        this.promptName = promptName;
    }

    static ReaderLanguage fromCode(String code) {
        for (ReaderLanguage language : values()) {
            if (language.code.equals(code)) return language;
        }
        return null;
    }

    static ReaderLanguage forLocale(Locale locale) {
        String language = locale.getLanguage();
        if ("zh".equals(language)) {
            if ("Hant".equals(locale.getScript())) return TRADITIONAL;
            if ("Hans".equals(locale.getScript())) return SIMPLIFIED;
            return switch (locale.getCountry()) {
                case "TW", "HK", "MO" -> TRADITIONAL;
                default -> SIMPLIFIED;
            };
        }
        // Some Android releases use the old ISO code for Indonesian.
        if ("in".equals(language)) return INDONESIAN;
        ReaderLanguage match = fromCode(language);
        return match == null ? ENGLISH : match;
    }

    static ReaderLanguage system() {
        return forLocale(Locale.getDefault());
    }
}
