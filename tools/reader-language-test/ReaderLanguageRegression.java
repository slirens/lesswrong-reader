package com.lesswrongreader;

import java.util.Locale;

/** Standalone test. Compile together with ReaderLanguage.java, no Android SDK required. */
public final class ReaderLanguageRegression {
    public static void main(String[] args) {
        String[] codes = {"zh-CN", "zh-TW", "en", "ja", "ko", "es", "de", "fr", "ru", "pt", "id"};
        if (ReaderLanguage.values().length != codes.length) throw new AssertionError("Language count");
        for (String code : codes) {
            check(code, code);
            ReaderLanguage entry = ReaderLanguage.fromCode(code);
            if (entry.label.isBlank() || entry.promptName.isBlank()) throw new AssertionError(code);
        }
        check("zh-HK", "zh-TW");
        check("zh-MO", "zh-TW");
        check("zh-Hant-CN", "zh-TW");
        check("zh-Hans-TW", "zh-CN");
        check("zh-SG", "zh-CN");
        check("in-ID", "id");
        check("pt-BR", "pt");
        check("es-MX", "es");
        check("de-CH", "de");
        check("it-IT", "en");
        for (String invalid : new String[]{null, "", "system", "de-DE", "unsupported"}) {
            if (ReaderLanguage.fromCode(invalid) != null) throw new AssertionError(invalid);
        }
        System.out.println("Native language catalog, locale resolution and invalid targets passed.");
    }

    static void check(String localeTag, String expected) {
        ReaderLanguage actual = ReaderLanguage.forLocale(Locale.forLanguageTag(localeTag));
        if (!actual.code.equals(expected)) throw new AssertionError(localeTag + " returned " + actual.code);
    }
}
