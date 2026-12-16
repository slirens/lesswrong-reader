package com.lesswrongreader;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.animation.ValueAnimator;
import android.graphics.Color;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.SystemClock;
import android.view.View;
import android.view.HapticFeedbackConstants;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.view.accessibility.AccessibilityManager;
import android.webkit.JavascriptInterface;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.window.OnBackInvokedCallback;
import android.window.OnBackInvokedDispatcher;
import android.widget.FrameLayout;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class MainActivity extends Activity {
    private static final String ASSET_HOST = "appassets.androidplatform.net";
    private static final String APP_URL = "https://" + ASSET_HOST + "/index.html";
    private static final String LESSWRONG_HOME = "https://www.lesswrong.com/";
    private static final long SLOW_TRANSLATION_MS = 18_000;
    private static final Pattern SHARED_URL = Pattern.compile("https?://[^\\s<>\\\"]+", Pattern.CASE_INSENSITIVE);
    private static final Pattern NUMBER = Pattern.compile("\\b[0-9]{2,}\\b");
    private final ExecutorService workers = Executors.newFixedThreadPool(4);
    private final AtomicBoolean preparingTranslation = new AtomicBoolean();
    private FrameLayout surface;
    private WebView reader;
    private EReaderShell eShell;
    private BrowserPane browser;
    private WebsiteTools websiteTools;
    private boolean updatingNavigation;
    private long lastNavigationAttempt;
    private AlertDialog websiteNotice;
    private boolean websiteToolOpen;
    private volatile String pageModel = "";
    private volatile String pageLanguage = ReaderLanguage.system().code;
    private boolean pageFollowsSystem = true;
    private String pageEffort = "";
    private int accountStateGeneration;
    private long lastWebsiteSuggestion = -1;
    private boolean darkMode;
    private ChatGptClient chat;
    private TranslationConnections services;
    private OnBackInvokedCallback backCallback;
    private String pendingLink;
    private Boolean pendingSharedAuthorization;
    private Integer pdfImportRequest;
    private int pdfPickerSequence;
    private Integer pdfPickerRequest;
    private PdfArticles.ImportControl pdfImportControl;
    private Future<?> pdfImportWorker;
    private boolean ready;

    private static final class WebsiteAuthorization {
        final BrowserPane pane;
        final long origin;
        final String url;

        WebsiteAuthorization(BrowserPane pane) {
            this.pane = pane;
            this.origin = pane.navigationVersion();
            this.url = pane.currentUrl();
        }
    }

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        chat = new ChatGptClient(this);
        services = TranslationConnections.get(this, chat);
        pendingLink = state == null ? readSharedIntent(getIntent()) : null;
        surface = new FrameLayout(this);
        surface.setBackgroundColor(getColor(R.color.reader_paper));
        if (Build.VERSION.SDK_INT >= 30) {
            getWindow().setDecorFitsSystemWindows(false);
        } else {
            getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                    | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION);
        }
        getWindow().setStatusBarColor(Color.TRANSPARENT);
        getWindow().setNavigationBarColor(Color.TRANSPARENT);
        surface.setOnApplyWindowInsetsListener((view, insets) -> {
            if (Build.VERSION.SDK_INT >= 30) {
                var safe = insets.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
                var keyboard = insets.getInsets(WindowInsets.Type.ime());
                view.setPadding(safe.left, safe.top, safe.right, Math.max(safe.bottom, keyboard.bottom));
            } else {
                view.setPadding(insets.getSystemWindowInsetLeft(), insets.getSystemWindowInsetTop(),
                        insets.getSystemWindowInsetRight(), insets.getSystemWindowInsetBottom());
            }
            return insets;
        });
        reader = new WebView(this);
        WebSettings settings = reader.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setAllowFileAccess(false);
        settings.setAllowContentAccess(false);
        settings.setJavaScriptCanOpenWindowsAutomatically(false);
        settings.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
        reader.addJavascriptInterface(new Bridge(), "ReaderBridge");
        reader.setWebViewClient(new LocalPage());
        surface.addView(reader, new FrameLayout.LayoutParams(-1, -1));
        eShell = new EReaderShell(this, (action, value) -> runScript("window.ReaderNative.eAction("
                + JSONObject.quote(action) + "," + JSONObject.quote(value) + ")"));
        surface.addView(eShell, new FrameLayout.LayoutParams(-1, -1));
        setContentView(surface);
        if (Build.VERSION.SDK_INT >= 33) {
            backCallback = this::handleBack;
            getOnBackInvokedDispatcher().registerOnBackInvokedCallback(OnBackInvokedDispatcher.PRIORITY_DEFAULT, backCallback);
        }
        String appearance = getSharedPreferences("reader-appearance", MODE_PRIVATE).getString("theme", "system");
        boolean systemDark = (getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK)
                == Configuration.UI_MODE_NIGHT_YES;
        setSystemTheme("dark".equals(appearance) || ("system".equals(appearance) && systemDark));
        reader.loadUrl(APP_URL);
        showBrowser(pendingLink != null && BrowserPane.isBrowsable(Uri.parse(pendingLink)) ? pendingLink : LESSWRONG_HOME);
        pendingLink = null;
    }

    @Override protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        pendingLink = readSharedIntent(intent);
        setIntent(intent);
        deliverLink();
    }

    @Override protected void onResume() {
        super.onResume();
        prepareTranslation(pageModel);
        if (ready) {
            syncSystemTheme();
            runScript("window.ReaderNative.resume()");
            updateAccountState();
        }
    }

    private void prepareTranslation(String model) {
        if (!services.isConnected() || workers.isShutdown() || !preparingTranslation.compareAndSet(false, true)) return;
        workers.execute(() -> {
            try {
                services.prepare(model);
            } finally {
                preparingTranslation.set(false);
            }
        });
    }

    @Override public void onBackPressed() {
        handleBack();
    }

    private void handleBack() {
        if (browser != null && browser.getVisibility() == View.VISIBLE) browser.goBackOrClose();
        else if (ready) runScript("window.ReaderNative.back()");
        else super.onBackPressed();
    }

    @Override public void onConfigurationChanged(Configuration configuration) {
        super.onConfigurationChanged(configuration);
        if (ready) {
            syncSystemTheme();
            runScript("window.ReaderNative.resize()");
        }
    }

    private void syncSystemTheme() {
        int nightMode = getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK;
        runScript("window.ReaderNative.systemTheme(" + (nightMode == Configuration.UI_MODE_NIGHT_YES) + ")");
        runScript("window.ReaderNative.fontScale(" + getResources().getConfiguration().fontScale + ")");
    }

    @Override protected void onDestroy() {
        if (Build.VERSION.SDK_INT >= 33 && backCallback != null) {
            getOnBackInvokedDispatcher().unregisterOnBackInvokedCallback(backCallback);
        }
        interruptPdfExtraction();
        pdfImportRequest = null;
        resetPdfSource();
        workers.shutdownNow();
        if (websiteTools != null) websiteTools.dismiss();
        if (websiteNotice != null) websiteNotice.dismiss();
        if (browser != null) {
            surface.removeView(browser);
            browser.destroy();
            browser = null;
        }
        if (reader != null) {
            surface.removeView(reader);
            reader.destroy();
            reader = null;
        }
        if (eShell != null) {
            surface.removeView(eShell);
            eShell = null;
        }
        super.onDestroy();
    }

    private void deliverLink() {
        if (!ready) return;
        if (pendingSharedAuthorization != null) {
            if (!authorizationInProgress() && !browserVisible()) {
                runScript("window.ReaderNative.sharedAuthorization(" + pendingSharedAuthorization + ")");
            }
            pendingSharedAuthorization = null;
        }
        if (pendingLink != null) {
            showBrowser(pendingLink);
            pendingLink = null;
        }
    }

    private String readSharedIntent(Intent intent) {
        String link = sharedLink(intent);
        if (!ChatGptClient.isLoopbackCallbackAddress(link)) return link;
        // The authorization URL is sensitive. Keep it out of the stored Activity intent and browser pane.
        intent.removeExtra(Intent.EXTRA_TEXT);
        intent.removeExtra(Intent.EXTRA_HTML_TEXT);
        intent.setClipData(null);
        pendingSharedAuthorization = chat.receiveSharedCallback(link);
        return null;
    }

    private static String sharedLink(Intent intent) {
        if (!Intent.ACTION_SEND.equals(intent.getAction())) return null;
        CharSequence text = intent.getCharSequenceExtra(Intent.EXTRA_TEXT);
        if (text == null) return null;
        Matcher matcher = SHARED_URL.matcher(text);
        return matcher.find() ? matcher.group().replaceFirst("[).,;]+$", "") : null;
    }

    private void setSystemTheme(boolean dark) {
        darkMode = dark;
        int background = EReaderShell.paletteContext(this, dark).getColor(R.color.reader_paper);
        reader.setBackgroundColor(background);
        surface.setBackgroundColor(background);
        if (browser != null) browser.setDark(dark);
        if (Build.VERSION.SDK_INT >= 30) {
            WindowInsetsController controller = getWindow().getInsetsController();
            if (controller != null) {
                int mask = WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS
                        | WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS;
                controller.setSystemBarsAppearance(dark ? 0 : mask, mask);
            }
        } else {
            View decor = getWindow().getDecorView();
            int mask = View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
            decor.setSystemUiVisibility((decor.getSystemUiVisibility() & ~mask) | (dark ? 0 : mask));
        }
    }

    private void applyReaderAppearance(JSONObject input) {
        String preference = input.optString("preference");
        if ("system".equals(preference) || "light".equals(preference) || "dark".equals(preference)) {
            var saved = getSharedPreferences("reader-appearance", MODE_PRIVATE);
            if (!preference.equals(saved.getString("theme", ""))) saved.edit().putString("theme", preference).apply();
        }
        setSystemTheme(input.optBoolean("dark"));
    }

    private void openChatGptUsage() {
        Intent link = new Intent(Intent.ACTION_VIEW, Uri.parse("https://chatgpt.com/settings/usage"))
                .addCategory(Intent.CATEGORY_BROWSABLE);
        try {
            startActivity(link);
        } catch (ActivityNotFoundException | SecurityException error) {
            runScript("window.ReaderNative.notice('无法打开 ChatGPT 用量页。')");
        }
    }

    private void runScript(String script) {
        runOnUiThread(() -> {
            if (reader != null && !isDestroyed()) reader.evaluateJavascript(script, null);
        });
    }

    private void respond(int request, Object value, String error, String detail) {
        String result = value == null ? "null" : value instanceof String
                ? JSONObject.quote((String) value) : value.toString();
        runScript("window.ReaderNative.complete(" + request + "," + result + ","
                + JSONObject.quote(error) + "," + JSONObject.quote(detail) + ")");
    }

    private void showBrowser(String url) {
        if (url != null && (!BrowserPane.isBrowsable(Uri.parse(url)) || ChatGptClient.isLoopbackCallbackAddress(url))) {
            runScript("window.ReaderNative.notice('此地址无法在网页模式打开。')");
            return;
        }
        if (browser == null) {
            if (url == null) return;
            browser = new BrowserPane(this, new BrowserPane.Callbacks() {
                @Override public void close() {
                    finish();
                }

                @Override public void read(String page, String format) {
                    hideBrowser();
                    runScript("window.ReaderNative.openFromBrowser(" + JSONObject.quote(page) + "," + JSONObject.quote(format) + ",true)");
                }

                @Override public void loginToTranslate(String format) { confirmWebsiteLogin(format); }

                @Override public void reloginToTranslate(String format) {
                    showWebsiteServices(format);
                }

                @Override public String translationLanguage() { return pageLanguage; }

                @Override public boolean followsSystemLanguage() { return pageFollowsSystem; }

                @Override public String translationModel() { return pageModel; }

                @Override public long translationSession() { return services.translationSession(); }

                @Override public void prepareArticle(String url) {
                    if (ready && services.isConnected()) {
                        runScript("window.ReaderNative.prepareArticle(" + JSONObject.quote(url) + ")");
                    }
                }

                @Override public void selectTranslationLanguage(String language) {
                    pageFollowsSystem = ReaderLanguage.SYSTEM.equals(language);
                    applyWebsiteTranslationProfile(pageModel, pageFollowsSystem ? ReaderLanguage.system().code : language,
                            pageEffort);
                    // An explicit choice must stick even when it equals the current system language.
                    runScript("window.ReaderNative.selectWebsiteLanguage(" + JSONObject.quote(language) + ")");
                }

                @Override public void openTools() {
                    openNavigation(browser.currentUrl(), browser.isReadingMode(), browser.readingFormat(), true,
                            browser.canBookmarkInlineArticle(), false);
                }

                @Override public void translatePage(int ticket, String url, JSONArray items) {
                    translateWebsite(ticket, url, items);
                }
            });
            surface.addView(browser, new FrameLayout.LayoutParams(-1, -1));
            browser.setDark(darkMode);
        }
        websiteToolOpen = false;
        browser.setChatConnected(services.isConnected());
        eShell.setWebsiteVisible(true);
        reader.setVisibility(View.GONE);
        browser.setVisibility(View.VISIBLE);
        if (url != null) browser.open(url);
    }

    private boolean browserVisible() {
        return browser != null && browser.getVisibility() == View.VISIBLE;
    }

    private void openNavigation(String url, boolean reading, String format, boolean fromWebsite,
                                boolean canBookmarkArticle, boolean bookmarked) {
        if (isFinishing() || isDestroyed() || browserVisible() != fromWebsite || websiteTools != null) return;
        WebsiteTools tools = new WebsiteTools(this, darkMode, services.isConnected(), url, canBookmarkArticle, action -> {
            if ("site-subscribe".equals(action)) {
                if (!fromWebsite) runScript("window.ReaderNative.leavingForSite()");
                showBrowser(null);
                if (browser != null) browser.openSubscription();
            } else if (!fromWebsite) {
                runScript("window.ReaderNative.eAction(" + JSONObject.quote(action) + ")");
            } else if ("authorize".equals(action)) {
                showWebsiteServices(null);
            } else if ("bookmark-article".equals(action)) {
                bookmarkWebsiteArticle(url, format);
            } else {
                websiteToolOpen = true;
                hideBrowser();
                runScript("window.ReaderNative.websiteTool(" + JSONObject.quote(action) + ")");
            }
        }, destination -> {
            if (!fromWebsite) runScript("window.ReaderNative.leavingForSite()");
            browse(destination, reading, format);
        });
        websiteTools = tools;
        tools.setArticleBookmarked(bookmarked);
        tools.setOnDismissListener(dialog -> {
            if (websiteTools == tools) websiteTools = null;
            if (!fromWebsite && !isDestroyed() && reader != null) {
                runScript("window.ReaderNative.navigationClosed()");
            } else if (fromWebsite && browser != null) {
                browser.setToolsOpen(false);
            }
        });
        SharedPreferences cache = getSharedPreferences("lesswrong-navigation", MODE_PRIVATE);
        String saved = cache.getString("items", "");
        JSONArray items = null;
        try { if (!saved.isEmpty()) items = new JSONArray(saved); }
        catch (JSONException ignored) { }
        boolean hasCache = items != null && items.length() > 0;
        tools.setNavigation(hasCache ? items : SiteNavigation.defaults());
        tools.show();
        if (fromWebsite) {
            browser.setToolsOpen(true);
            if (ready && canBookmarkArticle) {
                reader.evaluateJavascript("window.ReaderNative.articleBookmarked(" + JSONObject.quote(url) + ")", answer -> {
                    if (websiteTools == tools) tools.setArticleBookmarked("true".equals(answer));
                });
            }
        }
        updateAccountState();
        long age = System.currentTimeMillis() - cache.getLong("updated", 0);
        long elapsed = SystemClock.elapsedRealtime();
        if (hasCache && age >= 0 && age < 900_000 || updatingNavigation ||
                lastNavigationAttempt > 0 && elapsed - lastNavigationAttempt < 30_000) return;
        lastNavigationAttempt = elapsed;
        updatingNavigation = true;
        workers.execute(() -> {
            try {
                JSONArray fresh = SiteNavigation.fetch();
                String serialized = fresh.toString();
                cache.edit().putString("items", serialized).putLong("updated", System.currentTimeMillis()).apply();
                runOnUiThread(() -> {
                    if (!isDestroyed() && websiteTools != null && !serialized.equals(saved)) {
                        websiteTools.setNavigation(fresh);
                    }
                });
            } catch (IOException | JSONException ignored) {
                // The bundled links or the previous site menu remain usable offline.
            } finally {
                runOnUiThread(() -> updatingNavigation = false);
            }
        });
    }

    private void bookmarkWebsiteArticle(String url, String format) {
        if (!ready || !browserVisible() || !browser.canBookmarkInlineArticle() || !url.equals(browser.currentUrl())) return;
        String title = browser.currentPageTitle();
        reader.evaluateJavascript("window.ReaderNative.websiteBookmark(" + JSONObject.quote(url) + ","
                + JSONObject.quote(title == null ? "" : title) + "," + JSONObject.quote(format) + ")", answer -> {
            if (!browserVisible() || !url.equals(browser.currentUrl())) return;
            String result = "\"saved\"".equals(answer) ? "saved"
                    : "\"duplicate\"".equals(answer) ? "duplicate" : "failed";
            browser.showInlineBookmarkResult(result, () -> bookmarkWebsiteArticle(url, format));
        });
    }

    private AlertDialog.Builder websiteDialog() {
        return new AlertDialog.Builder(this, darkMode ? android.R.style.Theme_Material_Dialog_Alert
                : android.R.style.Theme_Material_Light_Dialog_Alert);
    }

    private void confirmWebsiteLogin(String format) {
        if (!browserVisible() || authorizationInProgress()) return;
        if (services.isConnected()) {
            browser.setChatConnected(true);
            browser.enterReadingMode(format);
            return;
        }
        showWebsiteServices(format);
    }

    private void showWebsiteServices(String format) {
        WebsiteAuthorization origin = new WebsiteAuthorization(browser);
        AtomicBoolean atOrigin = new AtomicBoolean(true);
        showTranslationServices(format != null, () -> {
            if (format != null && atOrigin.get() && browserVisible() && browser == origin.pane
                    && origin.url.equals(browser.currentUrl())) {
                browser.resumeAfterSignIn(format);
            }
        }, ignored -> { }, () -> atOrigin.set(stillAtWebsiteOrigin(origin)));
    }

    private void showTranslationServices(boolean resume, Runnable resumeAction, Consumer<Boolean> done) {
        showTranslationServices(resume, resumeAction, done, () -> { });
    }

    private void showTranslationServices(boolean resume, Runnable resumeAction, Consumer<Boolean> done,
                                         Runnable beforeChange) {
        if (isFinishing() || isDestroyed() || authorizationInProgress()) {
            done.accept(false);
            return;
        }
        Runnable publishChange = () -> { beforeChange.run(); connectionChanged(); };
        TranslationServiceDialog.show(this, services, workers, resume, darkMode, publishChange,
                () -> { resumeAction.run(); done.accept(true); },
                () -> chat.authorize(this, chat.isConnected(), result -> {
                    boolean allowed = "ok".equals(result.code) && chat.isConnected();
                    if (allowed) {
                        try { services.select(TranslationConnections.PLAN); }
                        catch (ChatGptClient.RequestException ignored) { }
                        publishChange.run();
                        resumeAction.run();
                    } else if (!"canceled".equals(result.code) && !isDestroyed() && !isFinishing()) {
                        websiteDialog().setTitle(R.string.reader_connection_failed).setMessage(result.message)
                                .setPositiveButton(android.R.string.ok, null).show();
                    }
                    done.accept(allowed);
                }, ignored -> { }),
                () -> chat.disconnect(result -> {
                    connectionChanged();
                    done.accept(false);
                }),
                () -> done.accept(false));
    }

    private void connectionChanged() {
        if (isDestroyed() || isFinishing()) return;
        pageModel = "";
        pageEffort = "";
        updateAccountState();
    }

    private boolean stillAtWebsiteOrigin(WebsiteAuthorization context) {
        return browserVisible() && browser == context.pane && browser.navigationVersion() == context.origin
                && context.url.equals(browser.currentUrl());
    }

    private boolean authorizationInProgress() {
        return switch (chat.authorizationStatus()) {
            case "starting", "pending", "verifying" -> true;
            default -> false;
        };
    }

    private void updateAccountState() {
        if (browser != null) browser.setChatConnected(services.isConnected());
        if (isDestroyed() || workers.isShutdown()) return;
        int generation = ++accountStateGeneration;
        workers.execute(() -> {
            try {
                JSONObject state = services.accountState();
                runOnUiThread(() -> {
                    if (isDestroyed() || generation != accountStateGeneration
                            || state.optBoolean("connected") != services.isConnected()) return;
                    if (websiteTools != null) websiteTools.present(state);
                    runScript("window.ReaderNative.accountState(" + state + ")");
                });
            } catch (JSONException ignored) { }
        });
    }

    private void browse(String url, boolean reading, String format) {
        if (url == null || url.isEmpty() || !BrowserPane.isBrowsable(Uri.parse(url))
                || ChatGptClient.isLoopbackCallbackAddress(url)) return;
        showBrowser(null);
        if (browser == null) {
            showBrowser(url);
        } else if (reading) {
            browser.openReadingAddress(url, format);
        } else {
            browser.showWebAddress(url);
        }
    }

    private void applyWebsiteTranslationProfile(String model, String language, String effort) {
        if (model.equals(pageModel) && language.equals(pageLanguage) && effort.equals(pageEffort)) return;
        pageEffort = effort;
        boolean languageChanged = !language.equals(pageLanguage);
        pageModel = model;
        pageLanguage = language;
        if (browser != null && browser.isReadingMode() && !browser.waitingForConnectionResume()) {
            if (languageChanged) browser.retranslateInlinePage();
            else browser.retryInlineTranslation();
        }
    }

    private void returnToWebsite(String url, JSONObject anchor) {
        if (browser == null || url != null && !url.isEmpty() && !BrowserPane.isBrowsable(Uri.parse(url))) return;
        showBrowser(null);
        if (url == null || url.isEmpty()) return;
        browser.showWebAddress(url);
        if (anchor != null) browser.restoreReadingPosition(anchor.optString("id"), anchor.optDouble("ratio", 0));
    }

    private void translateWebsite(int ticket, String url, JSONArray items) {
        BrowserPane pane = browser;
        if (pane == null || !pane.acceptsPageTranslation(ticket, url)) return;
        final TranslationConnections.Snapshot task;
        try {
            task = services.snapshot(new JSONObject().put("model", pageModel)
                    .put("language", pageLanguage).put("effort", pageEffort));
        } catch (JSONException | ChatGptClient.RequestException ignored) { return; }
        String language = pageLanguage;
        long started = SystemClock.elapsedRealtime();
        if (items.length() == 0 || items.length() > 6) {
            pane.finishPageTranslation(ticket, new JSONObject(), "invalid_request");
            return;
        }
        AtomicBoolean hasPreview = new AtomicBoolean();
        Runnable slowReminder = () -> {
            if (!hasPreview.get() && browser == pane && pane.acceptsPageTranslation(ticket, url)) {
                showWebsiteSuggestion(url, "slow");
            }
        };
        pane.postDelayed(slowReminder, SLOW_TRANSLATION_MS);
        BiConsumer<String, String> publishPreview = (id, text) -> {
            hasPreview.set(true);
            runOnUiThread(() -> {
                if (services.isCurrent(task) && browser == pane && pane.acceptsPageTranslation(ticket, url)) {
                    pane.previewPageTranslation(ticket, id, text);
                }
            });
        };
        workers.execute(() -> {
            JSONObject translations = new JSONObject();
            String issue = "";
            String error = "";
            try {
                JSONArray excerpts = new JSONArray();
                Set<String> ids = new HashSet<>();
                int characters = 0;
                for (int index = 0; index < items.length(); index++) {
                    JSONObject item = items.getJSONObject(index);
                    String text = item.getString("text");
                    String id = item.getString("id");
                    characters += text.length();
                    if (text.trim().isEmpty() || id.trim().isEmpty() || id.length() > 80
                            || !ids.add(id) || characters > 4_500) {
                        throw new JSONException("Invalid page excerpt");
                    }
                    excerpts.put(text);
                }
                String context = "LessWrong 网页文字。翻译链接标签及文案，保持数字和固定术语。";
                JSONArray output;
                if (excerpts.length() == 1) {
                    String id = items.getJSONObject(0).getString("id");
                    StringBuilder draft = new StringBuilder();
                    Consumer<String> preview = throttledDeltas(fragment ->
                            publishPreview.accept(id, draft.append(fragment).toString()));
                    output = new JSONArray().put(services.translate(task, excerpts.getString(0), context, false, preview));
                } else {
                    output = services.translateBatch(task, excerpts, context, (index, text) ->
                            publishPreview.accept(items.optJSONObject(index).optString("id"), text));
                }
                for (int i = 0; i < output.length(); i++) {
                    String original = excerpts.getString(i);
                    String translated = output.getString(i);
                    if (suspectTranslation(original, translated, language)) issue = "quality";
                    translations.put(items.getJSONObject(i).getString("id"), translated);
                }
                if (issue.isEmpty() && !hasPreview.get()
                        && SystemClock.elapsedRealtime() - started > SLOW_TRANSLATION_MS) issue = "slow";
            } catch (ChatGptClient.RequestException failure) {
                error = failure.code;
                issue = error;
            } catch (JSONException failure) {
                error = "invalid_request";
            }
            String resultError = error;
            String resultIssue = issue;
            runOnUiThread(() -> {
                pane.removeCallbacks(slowReminder);
                if (!services.isCurrent(task) || browser != pane || !pane.acceptsPageTranslation(ticket, url)) return;
                pane.finishPageTranslation(ticket, translations, resultError);
                showWebsiteSuggestion(url, resultIssue);
                if (websiteTools != null) updateAccountState();
            });
        });
    }

    private static boolean suspectTranslation(String original, String translated, String language) {
        if (translated.trim().isEmpty()) return true;
        if (!"en".equals(language) && original.length() > 60 && original.trim().equalsIgnoreCase(translated.trim())
                && original.matches("(?s).*[A-Za-z]{4} [A-Za-z]{4}.*")) return true;
        Matcher numbers = NUMBER.matcher(original);
        String compact = translated.replaceAll("(?<=[0-9])[,，\\s](?=[0-9])", "");
        while (numbers.find()) {
            if (!compact.contains(numbers.group())) return true;
        }
        return false;
    }

    private void showWebsiteSuggestion(String url, String issue) {
        if (!browserVisible() || websiteTools != null || websiteNotice != null
                || lastWebsiteSuggestion == browser.navigationVersion()) return;
        String message;
        String action;
        switch (issue) {
            case "quality", "invalid_response" -> {
                message = "部分文字可能漏译，或原文中的数字没有保留。";
                action = "重新翻译本页";
            }
            case "slow" -> {
                message = "最近一批译文等待超过 18 秒。你可以继续阅读，或查看账号可用的其他模型。";
                action = "查看可用模型";
            }
            default -> { return; }
        }
        lastWebsiteSuggestion = browser.navigationVersion();
        browser.showTranslationAdvice(message, action, () -> {
            if (!browserVisible() || !url.equals(browser.currentUrl())) return;
            if ("slow".equals(issue)) chooseWebsiteModel(url);
            else browser.retranslateInlinePage();
        });
    }

    private void showWebsiteNotice(AlertDialog.Builder builder) {
        AlertDialog dialog = builder.create();
        websiteNotice = dialog;
        dialog.setOnDismissListener(shown -> {
            if (websiteNotice == dialog) websiteNotice = null;
        });
        dialog.show();
    }

    private void chooseWebsiteModel(String url) {
        workers.execute(() -> {
            try {
                JSONArray catalog = services.models(services.snapshot(new JSONObject()));
                var ids = new ArrayList<String>();
                var labels = new ArrayList<String>();
                String active = pageModel;
                if (active.isEmpty() || "auto".equals(active)) {
                    for (int i = 0; i < catalog.length(); i++) {
                        JSONObject model = catalog.getJSONObject(i);
                        if (model.optBoolean("recommended")) active = model.getString("id");
                    }
                }
                for (int i = 0; i < catalog.length(); i++) {
                    JSONObject model = catalog.getJSONObject(i);
                    String id = model.getString("id");
                    if (!id.equals(active)) {
                        ids.add(id);
                        labels.add(model.optString("label", id));
                    }
                }
                runOnUiThread(() -> {
                    if (!browserVisible() || isFinishing() || !url.equals(browser.currentUrl())) return;
                    if (ids.isEmpty()) {
                        showWebsiteNotice(websiteDialog().setTitle("暂无其他可用模型")
                                .setPositiveButton("继续阅读", null));
                        return;
                    }
                    int[] selected = {0};
                    showWebsiteNotice(websiteDialog().setTitle("选择要尝试的翻译模型")
                            .setSingleChoiceItems(labels.toArray(new String[0]), 0, (dialog, index) -> selected[0] = index)
                            .setNegativeButton("保留当前模型", null)
                            .setPositiveButton("确认切换", (dialog, which) ->
                                    runScript("window.ReaderNative.applySuggestedModel("
                                            + JSONObject.quote(ids.get(selected[0])) + ")")));
                });
            } catch (JSONException | ChatGptClient.RequestException failure) {
                runOnUiThread(() -> {
                    if (browserVisible() && !isFinishing() && url.equals(browser.currentUrl())) {
                        showWebsiteNotice(websiteDialog().setTitle("暂时无法读取模型列表")
                                .setPositiveButton("继续阅读", null));
                    }
                });
            }
        });
    }

    private void hideBrowser() {
        if (browser != null) browser.setVisibility(View.GONE);
        reader.setVisibility(View.VISIBLE);
        eShell.setWebsiteVisible(false);
        updateReaderAccessibility();
    }

    private void updateReaderAccessibility() {
        reader.setImportantForAccessibility(eShell.coversReader()
                ? View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS : View.IMPORTANT_FOR_ACCESSIBILITY_AUTO);
    }

    private Uri pendingPdfUri;
    private String pendingPdfPassword = "";
    private boolean pendingPdfImageOnly;

    private void choosePdf(int request) {
        if (pdfImportRequest != null) {
            respond(request, null, "pdf_busy", "阅读器正在导入另一份 PDF。");
            return;
        }
        if (!PdfArticles.isSupported()) {
            PdfArticles.ReadException error = PdfArticles.unsupported();
            respond(request, null, error.code, error.getMessage());
            return;
        }
        Intent picker = new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE)
                .setType("application/pdf").addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        resetPdfSource();
        pdfImportRequest = request;
        pdfPickerRequest = 1_000 + pdfPickerSequence++ % 8_000;
        try {
            startActivityForResult(picker, pdfPickerRequest);
        } catch (ActivityNotFoundException | SecurityException error) {
            finishPdfImport(request, null, "pdf_unreadable", "无法打开系统文件选择器。");
        }
    }

    @Override protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (chat != null) chat.onBrowserResult(this, requestCode, resultCode);
        if (pdfPickerRequest == null || requestCode != pdfPickerRequest || pdfImportRequest == null) return;
        pdfPickerRequest = null;
        int request = pdfImportRequest;
        Uri uri = data == null ? null : data.getData();
        if (resultCode != RESULT_OK || uri == null) {
            finishPdfImport(request, null, "canceled", "已取消导入。");
            return;
        }
        pendingPdfUri = uri;
        importSelectedPdf(request);
    }

    private void retryPdf(int request, JSONObject options) {
        if (pdfImportRequest != null) {
            respond(request, null, "pdf_busy", "阅读器正在导入另一份 PDF。");
            return;
        }
        if (pendingPdfUri == null) {
            respond(request, null, "pdf_unreadable", "请重新选择需要导入的 PDF。");
            return;
        }
        pendingPdfPassword = options.optString("password", pendingPdfPassword);
        pendingPdfImageOnly = options.optBoolean("imageOnly", pendingPdfImageOnly);
        pdfImportRequest = request;
        importSelectedPdf(request);
    }

    private void importSelectedPdf(int request) {
        Uri uri = pendingPdfUri;
        String password = pendingPdfPassword;
        boolean imageOnly = pendingPdfImageOnly;
        PdfArticles.ImportControl control = new PdfArticles.ImportControl();
        pdfImportControl = control;
        pdfImportWorker = workers.submit(() -> {
            try {
                PdfArticles.PreparedArticle prepared = PdfArticles.prepareImport(getApplicationContext(), uri, password, imageOnly,
                        progress -> runOnUiThread(() -> {
                            if (pdfImportControl == control) {
                                runScript("window.ReaderNative.pdfProgress(" + progress + ")");
                            }
                        }), control);
                runOnUiThread(() -> {
                    try (prepared) {
                        if (isDestroyed() || pdfImportControl != control) return;
                        prepared.publish(getApplicationContext());
                        finishPdfImport(request, prepared.article, "", "");
                    } catch (PdfArticles.ReadException error) {
                        finishPdfImport(request, null, error.code, error.getMessage());
                    } catch (RuntimeException error) {
                        finishPdfImport(request, null, "pdf_storage", "无法保存这份 PDF。");
                    }
                });
            } catch (PdfArticles.ReadException error) {
                finishPdfImport(request, null, error.code, error.getMessage());
            } catch (RuntimeException error) {
                finishPdfImport(request, null, "pdf_unreadable", "无法读取这份 PDF，请尝试选择设备上的文件。");
            }
        });
    }

    private void cancelPdfImport() {
        Integer request = pdfImportRequest;
        if (request == null) return;
        Integer picker = pdfPickerRequest;
        interruptPdfExtraction();
        finishPdfImport(request, null, "canceled", "已取消导入。");
        if (picker != null) finishActivity(picker);
    }

    private void interruptPdfExtraction() {
        PdfArticles.ImportControl control = pdfImportControl;
        if (control == null) return;
        control.markCanceled();
        if (pdfImportWorker != null) pdfImportWorker.cancel(true);
        // Provider cancellation and stream closure can involve remote binder calls.
        CompletableFuture.runAsync(control::stopProviderIo);
    }

    private void finishPdfImport(int request, JSONObject article, String error, String detail) {
        runOnUiThread(() -> {
            if (pdfImportRequest == null || pdfImportRequest != request) return;
            pdfImportRequest = null;
            pdfPickerRequest = null;
            pdfImportControl = null;
            pdfImportWorker = null;
            if ("pdf_bad_password".equals(error)) pendingPdfPassword = "";
            else if (!"pdf_no_text".equals(error) && !"pdf_password".equals(error)) resetPdfSource();
            respond(request, article, error, detail);
        });
    }

    private void resetPdfSource() {
        pendingPdfUri = null;
        pendingPdfPassword = "";
        pendingPdfImageOnly = false;
    }

    private void readPdf(int request, String url) {
        try {
            respond(request, PdfArticles.readArticle(getApplicationContext(), url), "", "");
        } catch (PdfArticles.ReadException error) {
            respond(request, null, error.code, error.getMessage());
        }
    }

    private void readPdfAsset(int request, String operation, JSONObject input) {
        try {
            Object result = "pdf-library".equals(operation) ? PdfArticles.listLibrary(getApplicationContext())
                    : PdfArticles.readPage(getApplicationContext(), input.optString("url"), input.optInt("page"),
                    input.optString("password"));
            respond(request, result, "", "");
        } catch (PdfArticles.ReadException error) {
            respond(request, null, error.code, error.getMessage());
        } catch (RuntimeException error) {
            respond(request, null, "pdf_unreadable", "无法读取 PDF 页面。");
        }
    }

    private final class Bridge {
        @JavascriptInterface public void openNavigation(String url, boolean reading, String format,
                                                        boolean canBookmarkArticle, boolean bookmarked) {
            runOnUiThread(() -> {
                if (browserVisible()) {
                    runScript("window.ReaderNative.navigationClosed()");
                } else MainActivity.this.openNavigation(url, reading, format, false, canBookmarkArticle, bookmarked);
            });
        }

        @JavascriptInterface public boolean bookmarkReducedMotion() {
            return !ValueAnimator.areAnimatorsEnabled();
        }

        @JavascriptInterface public int bookmarkFeedbackTimeout() {
            AccessibilityManager manager = getSystemService(AccessibilityManager.class);
            if (Build.VERSION.SDK_INT < 29 || manager == null) return 5000;
            return manager.getRecommendedTimeoutMillis(5000,
                    AccessibilityManager.FLAG_CONTENT_TEXT | AccessibilityManager.FLAG_CONTENT_CONTROLS);
        }

        @JavascriptInterface public void presentEShell(String state) {
            runOnUiThread(() -> {
                if (isDestroyed() || eShell == null || reader == null) return;
                eShell.present(state);
                updateReaderAccessibility();
            });
        }

        @JavascriptInterface public void initialized() {
            runOnUiThread(() -> {
                ready = true;
                syncSystemTheme();
                deliverLink();
                updateAccountState();
            });
        }

        @JavascriptInterface public boolean multiProvider() { return true; }

        @JavascriptInterface public String systemLanguage() { return ReaderLanguage.system().code; }

        @JavascriptInterface public void request(int request, String operation, String body) {
            final JSONObject input;
            try {
                input = new JSONObject(body);
            } catch (JSONException error) {
                respond(request, null, "invalid_request", "请求数据格式有误。");
                return;
            }
            if (("article".equals(operation) || "read-pdf".equals(operation)) && input.has("prepareModel")) {
                prepareTranslation(input.optString("prepareModel"));
            }
            switch (operation) {
                case "translation-services" -> runOnUiThread(() ->
                        showTranslationServices(input.optBoolean("resume"), () -> { },
                                resume -> workers.execute(() -> {
                                    try {
                                        respond(request, services.accountState().put("resume", resume), "", "");
                                    } catch (JSONException unavailable) {
                                        respond(request, null, "extraction", "暂时无法读取翻译连接。");
                                    }
                                })));
                case "authorize" -> runOnUiThread(() -> {
                    if (authorizationInProgress()) {
                        respond(request, null, "canceled", "");
                        return;
                    }
                    chat.authorize(MainActivity.this, input.optBoolean("newAccount"), result -> {
                        updateAccountState();
                        if ("ok".equals(result.code)) respond(request, true, "", "");
                        else respond(request, null, result.code, result.message);
                    }, phase -> runScript("window.ReaderNative.authorizationProgress(" + request + ","
                            + JSONObject.quote(phase) + ")"));
                });
                case "disconnect" -> runOnUiThread(() -> chat.disconnect(result -> {
                    updateAccountState();
                    respond(request, result.code, "", result.message);
                }));
                case "connection" -> respond(request, services.isConnected(), "", "");
                case "authorization-status" -> respond(request, chat.authorizationStatus(), "", "");
                case "appearance" -> runOnUiThread(() -> applyReaderAppearance(input));
                case "bookmark-haptic" -> runOnUiThread(() -> {
                    if (!browserVisible() && reader.isShown()) reader.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK);
                });
                case "chatgpt-usage" -> runOnUiThread(() -> openChatGptUsage());
                case "browse" -> runOnUiThread(() ->
                        browse(input.optString("url"), input.optBoolean("reading"), input.optString("format", "chinese")));
                case "resume-browser" -> runOnUiThread(() ->
                        returnToWebsite(input.optString("url", null), input.optJSONObject("anchor")));
                case "inline-reading" -> runOnUiThread(() -> {
                    String url = input.optString("url");
                    if (browser == null || !BrowserPane.isBrowsable(Uri.parse(url))) return;
                    showBrowser(null);
                    browser.showInlineReading(url, input.optString("format", "chinese"));
                });
                case "website-tool-closed" -> runOnUiThread(() -> {
                    if (websiteToolOpen) showBrowser(null);
                });
                case "translation-profile" -> runOnUiThread(() -> {
                    try {
                        TranslationConnections.Snapshot profile = services.snapshot(input);
                        pageFollowsSystem = input.optBoolean("followSystem", pageFollowsSystem);
                        applyWebsiteTranslationProfile(profile.model(), profile.language(), profile.effort());
                    } catch (ChatGptClient.RequestException ignored) { }
                });
                case "import-pdf" -> runOnUiThread(() -> choosePdf(request));
                case "retry-pdf" -> runOnUiThread(() -> retryPdf(request, input));
                case "cancel-pdf-import" -> runOnUiThread(() -> cancelPdfImport());
                case "release-pdf-import" -> runOnUiThread(() -> {
                    if (pdfImportRequest == null) resetPdfSource();
                });
                case "read-pdf" -> workers.execute(() -> readPdf(request, input.optString("url")));
                case "pdf-library", "read-pdf-page" -> workers.execute(() -> readPdfAsset(request, operation, input));
                case "share" -> runOnUiThread(() -> {
                    Intent send = new Intent(Intent.ACTION_SEND).setType("text/plain")
                            .putExtra(Intent.EXTRA_TEXT, input.optString("text"));
                    startActivity(Intent.createChooser(send, getString(R.string.reader_share)));
                });
                case "copy" -> runOnUiThread(() -> {
                    android.content.ClipboardManager clipboard = getSystemService(android.content.ClipboardManager.class);
                    if (clipboard != null) clipboard.setPrimaryClip(android.content.ClipData.newPlainText(getString(R.string.reader_share), input.optString("text")));
                });
                case "exit" -> runOnUiThread(() -> finish());
                case "models", "verify-connection", "translate", "explain", "translate-batch" -> {
                    try {
                        TranslationConnections.Snapshot task = services.snapshot(input);
                        workers.execute(() -> load(request, operation, input, task));
                    } catch (ChatGptClient.RequestException error) {
                        respond(request, null, error.code, error.getMessage());
                    }
                }
                case "feed", "article", "comments", "usage", "account-state" ->
                        workers.execute(() -> load(request, operation, input, null));
                default -> respond(request, null, "invalid_request", "未知操作。");
            }
        }

        private void load(int request, String operation, JSONObject input, TranslationConnections.Snapshot task) {
            try {
                Object value = switch (operation) {
                    case "feed" -> ArticleRepository.loadFeed(input.optBoolean("force"));
                    case "article" -> ArticleRepository.loadArticle(input.optString("url"));
                    case "comments" -> ArticleRepository.completeComments(input);
                    case "models" -> services.models(task);
                    case "verify-connection" -> services.verify(task);
                    case "usage" -> services.usage();
                    case "account-state" -> services.accountState();
                    case "translate", "explain" -> services.translate(task, input.optString("text"), input.optString("context"),
                            "explain".equals(operation) || input.optBoolean("explain"), previewTranslation(request));
                    case "translate-batch" -> services.translateBatch(task, input.optJSONArray("texts"), input.optString("context"),
                            (index, text) -> runScript("window.ReaderNative.delta(" + request
                                    + ",{index:" + index + ",text:" + JSONObject.quote(text) + "})"));
                    default -> throw new IllegalArgumentException("Unknown Reader operation");
                };
                if (task != null && !services.isCurrent(task)) respond(request, null, "canceled", "");
                else respond(request, value, "", "");
            } catch (ChatGptClient.RequestException error) {
                respond(request, null, error.code, error.getMessage());
                if ("invalid_key".equals(error.code)) runOnUiThread(MainActivity.this::updateAccountState);
            } catch (Exception error) {
                String code = error instanceof java.net.UnknownHostException || error instanceof java.net.SocketException
                        || error instanceof java.net.SocketTimeoutException ? "network" : "extraction";
                respond(request, null, code, error.getMessage());
            }
        }
    }

    private Consumer<String> previewTranslation(int request) {
        return throttledDeltas(fragment -> runScript("window.ReaderNative.delta(" + request + ","
                + JSONObject.quote(fragment) + ")"));
    }

    private static Consumer<String> throttledDeltas(Consumer<String> publish) {
        return new Consumer<>() {
            private final StringBuilder pending = new StringBuilder();
            private long lastPosted;

            @Override public void accept(String delta) {
                if (delta == null || delta.isEmpty()) return;
                pending.append(delta);
                long now = android.os.SystemClock.elapsedRealtime();
                if (lastPosted != 0 && now - lastPosted < 100) return;
                publish.accept(pending.toString());
                pending.setLength(0);
                lastPosted = now;
            }
        };
    }

    private final class LocalPage extends WebViewClient {
        @Override public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
            if (request.isForMainFrame() && !ASSET_HOST.equals(request.getUrl().getHost())) {
                showBrowser(request.getUrl().toString());
            }
            return !APP_URL.equals(request.getUrl().toString());
        }

        @Override public WebResourceResponse shouldInterceptRequest(WebView view, WebResourceRequest request) {
            Uri url = request.getUrl();
            if (!ASSET_HOST.equals(url.getHost())) return null;
            String path = url.getPath();
            if (path == null || !path.matches("/(?:index\\.html|reader\\.css|reader\\.js|demo\\.js|"
                    + "reading/e_style/(?:(?:tokens|reader|reading-patch|bookmarks|translation-controls)\\.css|shell\\.js)"
                    + "|reading/(?:tokens|typography)_v0316\\.css"
                    + "|fonts/[\\w.-]+\\.(?:woff2|ttf))")) {
                return missing();
            }
            String mime = path.endsWith(".css") ? "text/css" : path.endsWith(".js") ? "text/javascript"
                    : path.endsWith(".woff2") ? "font/woff2" : path.endsWith(".ttf") ? "font/ttf" : "text/html";
            try {
                return new WebResourceResponse(mime, mime.startsWith("text/") ? "UTF-8" : null,
                        200, "OK", Collections.singletonMap("X-Content-Type-Options", "nosniff"), getAssets().open(path.substring(1)));
            } catch (IOException error) {
                return missing();
            }
        }

        private WebResourceResponse missing() {
            return new WebResourceResponse("text/plain", "UTF-8", 404, "Not Found", Collections.emptyMap(),
                    new ByteArrayInputStream("Not Found".getBytes(StandardCharsets.UTF_8)));
        }
    }
}
