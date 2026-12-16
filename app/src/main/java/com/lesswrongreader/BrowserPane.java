package com.lesswrongreader;

import android.app.Activity;
import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.InsetDrawable;
import android.graphics.drawable.RippleDrawable;
import android.graphics.drawable.StateListDrawable;
import android.net.Uri;
import android.net.http.SslError;
import android.os.Build;
import android.os.Message;
import android.text.InputType;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.TextUtils;
import android.text.style.ForegroundColorSpan;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.webkit.ClientCertRequest;
import android.webkit.GeolocationPermissions;
import android.webkit.HttpAuthHandler;
import android.webkit.JsPromptResult;
import android.webkit.JsResult;
import android.webkit.PermissionRequest;
import android.webkit.RenderProcessGoneDetail;
import android.webkit.SafeBrowsingResponse;
import android.webkit.SslErrorHandler;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.PopupWindow;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.URI;
import java.net.URISyntaxException;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.function.IntConsumer;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/** The original website, in its own WebView and outside of the reader's JavaScript interface. */
public final class BrowserPane extends LinearLayout {
    public interface Callbacks {
        void close();
        void read(String url, String format);
        void loginToTranslate(String format);
        default void reloginToTranslate(String format) { loginToTranslate(format); }
        String translationLanguage();
        boolean followsSystemLanguage();
        String translationModel();
        long translationSession();
        void prepareArticle(String url);
        void selectTranslationLanguage(String language);
        void openTools();
        void translatePage(int ticket, String url, JSONArray items);
    }

    private static final String READER_ASSETS = "appassets.androidplatform.net";
    private static final String CHATGPT_LOGIN = "auth.openai.com";
    private static final String ORIGINAL = "original";
    private static final String TRANSLATED = "chinese";
    private static final String COMPARE = "compare";
    private static final int MAX_PAGE_BATCHES = 2;
    private static final int COMPACT_TOOLBAR_WIDTH = 450;
    private static final int LARGE_TEXT_TOOLBAR_WIDTH = 600;
    private final Callbacks callbacks;
    private final LinearLayout toolbar;
    private final LinearLayout addressRow;
    private final LinearLayout actionsRow;
    private final LinearLayout translationActions;
    private final LinearLayout notice;
    private final EditText address;
    private final Button addressDisplay;
    private final TextView noticeText;
    private final ImageButton tools;
    private final Button translate;
    private final ImageButton translationDropdown;
    private final View translationDivider;
    private final Button exitReading;
    private final Button retry;
    private final ImageButton dismissNotice;
    private final ProgressBar progress;
    private final View separator;
    private final FrameLayout webFrame;
    private final LinearLayout bookmarkFeedback;
    private WebView web;
    private ReaderChrome theme;
    private PopupWindow translationPopup;
    private String activeUrl = "";
    private boolean loading;
    private boolean dark;
    private boolean destroyed;
    private boolean toolsOpen;
    private boolean addressEditing;
    private boolean compactToolbar;
    private boolean chatConnected;
    private boolean readingMode;
    private String readingFormat = TRANSLATED;
    private String inlineArticle = "";
    private String openedArticle = "";
    private final String pageProgram;
    private final String pageKey = "reader_" + UUID.randomUUID().toString();
    private int generation;
    private long navigationVersion;
    private long titleCacheVersion;
    private String titleProfile = "";
    private long translationSession;
    private boolean articlePrepared;
    private final Runnable prepareArticle = this::prepareVisibleArticle;
    private int nextTicket;
    private final Set<Integer> activeTickets = new HashSet<>();
    private boolean translationPaused;
    private boolean waitingForConnectionResume;
    private boolean preserveNextSamplePosition;
    private Runnable noticeAction;
    private boolean sampling;
    private final Runnable sample = this::samplePage;
    private String anchorUrl = "";
    private String pendingAnchor = "";
    private double pendingAnchorRatio;
    private int anchorAttempts;
    private final Runnable restoreAnchor = this::tryRestoreAnchor;
    private float startX;
    private float startY;
    private boolean edgeCandidate;
    private final Runnable hideBookmarkFeedback = this::clearBookmarkFeedback;

    private void clearBookmarkFeedback() {
        bookmarkFeedback.setVisibility(GONE);
    }

    public BrowserPane(Activity activity, Callbacks callbacks) {
        super(activity);
        this.callbacks = Objects.requireNonNull(callbacks);
        pageProgram = readPageProgram();
        setOrientation(VERTICAL);
        setFocusableInTouchMode(true);

        toolbar = new LinearLayout(activity);
        toolbar.setOrientation(VERTICAL);
        addView(toolbar, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT));

        addressRow = new LinearLayout(activity);
        addressRow.setOrientation(HORIZONTAL);
        addressRow.setGravity(Gravity.CENTER_VERTICAL);
        addressRow.setPadding(dp(ReaderChrome.TOOLBAR_INSET), dp(ReaderChrome.TOOLBAR_VERTICAL),
                dp(ReaderChrome.TOOLBAR_INSET), dp(ReaderChrome.TOOLBAR_VERTICAL));
        toolbar.addView(addressRow, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT));

        tools = iconButton(text(R.string.reader_tools));
        tools.setOnClickListener(view -> callbacks.openTools());
        addressRow.addView(tools, new LayoutParams(dp(ReaderChrome.TOOLBAR_TARGET), dp(ReaderChrome.TOOLBAR_TARGET)));

        FrameLayout addressField = new FrameLayout(activity);
        addressDisplay = button(text(R.string.reader_input), text(R.string.reader_address));
        addressDisplay.setTypeface(Typeface.create("sans-serif", Typeface.NORMAL));
        addressDisplay.setGravity(Gravity.CENTER_VERTICAL | Gravity.START);
        addressDisplay.setEllipsize(TextUtils.TruncateAt.END);
        addressDisplay.setMinWidth(0);
        addressDisplay.setMinimumWidth(0);
        addressDisplay.setOnClickListener(view -> editAddress());
        addressField.addView(addressDisplay, new FrameLayout.LayoutParams(-1, -1));

        address = new EditText(activity) {
            @Override public boolean onKeyPreIme(int keyCode, KeyEvent event) {
                if (keyCode == KeyEvent.KEYCODE_BACK && event.getAction() == KeyEvent.ACTION_UP && addressEditing) {
                    finishAddressEdit();
                    addressDisplay.requestFocus();
                    return true;
                }
                return super.onKeyPreIme(keyCode, event);
            }
        };
        address.setSingleLine(true);
        address.setSelectAllOnFocus(true);
        address.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI
                | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        address.setImeOptions(EditorInfo.IME_ACTION_GO | EditorInfo.IME_FLAG_NO_EXTRACT_UI);
        address.setHint(text(R.string.reader_input));
        address.setContentDescription(text(R.string.reader_address));
        address.setTextSize(14);
        address.setPadding(dp(12), 0, dp(12), 0);
        address.setOnEditorActionListener((view, action, event) -> {
            boolean enter = event != null && event.getKeyCode() == KeyEvent.KEYCODE_ENTER
                    && event.getAction() == KeyEvent.ACTION_DOWN;
            if (action == EditorInfo.IME_ACTION_GO || enter) {
                submitAddress();
                return true;
            }
            return false;
        });
        address.setOnKeyListener((view, code, event) -> {
            if (code != KeyEvent.KEYCODE_ESCAPE || event.getAction() != KeyEvent.ACTION_UP) return false;
            finishAddressEdit();
            addressDisplay.requestFocus();
            return true;
        });
        address.setVisibility(GONE);
        addressField.addView(address, new FrameLayout.LayoutParams(-1, -1));
        LayoutParams addressParams = new LayoutParams(0, dp(ReaderChrome.TOOLBAR_TARGET), 1);
        addressParams.setMarginStart(dp(ReaderChrome.TOOLBAR_GAP));
        addressRow.addView(addressField, addressParams);

        translate = button(text(R.string.reader_translate), null);
        translate.setOnClickListener(view -> {
            finishAddressEdit();
            enterReadingMode(TRANSLATED);
        });
        translationDropdown = iconButton(text(R.string.reader_menu));
        translationDropdown.setOnClickListener(view -> {
            finishAddressEdit();
            showTranslationMenu();
        });
        translationActions = new LinearLayout(activity);
        translationActions.setGravity(Gravity.CENTER_VERTICAL);
        translate.setMinWidth(dp(64));
        translate.setMinimumWidth(dp(64));
        translate.setPadding(dp(8), 0, dp(8), 0);
        FrameLayout arrowSlot = new FrameLayout(activity);
        arrowSlot.addView(translationDropdown, new FrameLayout.LayoutParams(-1, -1));
        translationDivider = new View(activity);
        translationDivider.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        arrowSlot.addView(translationDivider, new FrameLayout.LayoutParams(dp(1), dp(24), Gravity.START | Gravity.CENTER_VERTICAL));
        translationActions.addView(translate, new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT));
        translationActions.addView(arrowSlot, new LayoutParams(dp(ReaderChrome.TOOLBAR_TARGET), LayoutParams.MATCH_PARENT));
        exitReading = button(text(R.string.reader_exit), null);
        exitReading.setOnClickListener(view -> exitReadingMode());
        exitReading.setMinWidth(dp(112));
        exitReading.setMinimumWidth(dp(112));
        exitReading.setSingleLine(false);
        actionsRow = new LinearLayout(activity);
        actionsRow.setGravity(Gravity.END | Gravity.CENTER_VERTICAL);
        actionsRow.setPaddingRelative(dp(ReaderChrome.TOOLBAR_INSET), 0,
                dp(ReaderChrome.TOOLBAR_INSET), dp(ReaderChrome.TOOLBAR_VERTICAL));
        actionsRow.setVisibility(GONE);
        toolbar.addView(actionsRow, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT));
        attachToolbarActions(addressRow, false);

        separator = new View(activity);
        toolbar.addView(separator, new LayoutParams(LayoutParams.MATCH_PARENT, dp(1)));
        progress = new ProgressBar(activity, null, android.R.attr.progressBarStyleHorizontal);
        progress.setContentDescription(text(R.string.reader_progress));
        progress.setMax(100);
        progress.setVisibility(GONE);
        addView(progress, new LayoutParams(LayoutParams.MATCH_PARENT, dp(3)));

        notice = new LinearLayout(activity);
        notice.setOrientation(HORIZONTAL);
        notice.setGravity(Gravity.CENTER_VERTICAL);
        notice.setPadding(dp(16), 0, dp(8), 0);
        noticeText = new TextView(activity);
        noticeText.setTextSize(14);
        noticeText.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        notice.addView(noticeText, new LayoutParams(0, LayoutParams.WRAP_CONTENT, 1));
        retry = button(text(R.string.reader_retry), null);
        retry.setOnClickListener(view -> {
            Runnable action = noticeAction;
            hideNotice();
            if (action != null) action.run();
        });
        notice.addView(retry, new LayoutParams(LayoutParams.WRAP_CONTENT, dp(48)));
        dismissNotice = iconButton(text(R.string.reader_close));
        dismissNotice.setOnClickListener(view -> hideNotice());
        notice.addView(dismissNotice, new LayoutParams(dp(48), dp(48)));
        notice.setVisibility(GONE);
        addView(notice, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT));

        webFrame = new FrameLayout(activity);
        addView(webFrame, new LayoutParams(LayoutParams.MATCH_PARENT, 0, 1));
        bookmarkFeedback = new LinearLayout(activity);
        bookmarkFeedback.setGravity(Gravity.CENTER_VERTICAL);
        bookmarkFeedback.setVisibility(GONE);
        FrameLayout.LayoutParams feedbackParams = new FrameLayout.LayoutParams(-2, -2, Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
        feedbackParams.setMargins(dp(16), 0, dp(16), dp(16));
        webFrame.addView(bookmarkFeedback, feedbackParams);
        setDark(false);
        createWebView();
        updateActions();
    }

    @Override protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int width = View.MeasureSpec.getSize(widthMeasureSpec);
        float fontScale = getResources().getConfiguration().fontScale;
        boolean compact = View.MeasureSpec.getMode(widthMeasureSpec) != View.MeasureSpec.UNSPECIFIED
                && (width <= dp(COMPACT_TOOLBAR_WIDTH)
                || (fontScale >= 1.25f && width <= dp(LARGE_TEXT_TOOLBAR_WIDTH)));
        if (compact != compactToolbar) {
            compactToolbar = compact;
            View focusedAction = exitReading.hasFocus() ? exitReading : translationActions.findFocus();
            LinearLayout previous = compact ? addressRow : actionsRow;
            previous.removeView(translationActions);
            previous.removeView(exitReading);
            attachToolbarActions(compact ? actionsRow : addressRow, compact);
            actionsRow.setVisibility(compact ? VISIBLE : GONE);
            if (translationPopup != null) translationPopup.dismiss();
            if (focusedAction != null && focusedAction.isShown()) focusedAction.requestFocus();
        }
        super.onMeasure(widthMeasureSpec, heightMeasureSpec);
    }

    private void attachToolbarActions(LinearLayout row, boolean compact) {
        LayoutParams translationParams = new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT);
        if (!compact) translationParams.setMarginStart(dp(ReaderChrome.TOOLBAR_GAP));
        row.addView(translationActions, translationParams);
        LayoutParams exitParams = compact
                ? new LayoutParams(0, LayoutParams.WRAP_CONTENT, 1)
                : new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT);
        exitParams.setMarginStart(dp(ReaderChrome.TOOLBAR_GAP));
        row.addView(exitReading, exitParams);
    }

    @Override public boolean onInterceptTouchEvent(MotionEvent event) {
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                startX = event.getX();
                startY = event.getY();
                edgeCandidate = startX >= dp(24) && startX <= dp(80) && startY > toolbar.getBottom();
                break;
            case MotionEvent.ACTION_POINTER_DOWN:
            case MotionEvent.ACTION_CANCEL:
            case MotionEvent.ACTION_UP:
                edgeCandidate = false;
                break;
            case MotionEvent.ACTION_MOVE:
                if (edgeCandidate) {
                    float dx = event.getX() - startX;
                    float dy = Math.abs(event.getY() - startY);
                    if (dy > dp(24) || dx < -dp(12)) edgeCandidate = false;
                    else if (dx >= dp(46) && dx > dy * 2) {
                        edgeCandidate = false;
                        callbacks.openTools();
                        return true;
                    }
                }
                break;
            default:
                break;
        }
        return super.onInterceptTouchEvent(event);
    }

    public void open(String url) {
        if (destroyed) {
            return;
        }
        String target = upgradeLessWrong(url == null ? "" : url.trim());
        if (!isBrowsableAddress(target)) {
            showNotice(text(R.string.reader_invalid), false);
            return;
        }
        if (sameAddress(target, activeUrl)) {
            return;
        }
        beginLoad(target);
        web.loadUrl(target);
    }

    public void goBackOrClose() {
        if (destroyed) {
            return;
        }
        if (translationPopup != null) {
            translationPopup.dismiss();
            return;
        }
        if (addressEditing) {
            finishAddressEdit();
            addressDisplay.requestFocus();
            return;
        }
        if (readingMode) {
            exitReadingMode();
        } else if (web.canGoBack()) {
            hideNotice();
            web.goBack();
        } else {
            callbacks.close();
        }
    }

    public String currentUrl() {
        return activeUrl;
    }

    public String activeAddress() { return activeUrl; }
    public boolean isReadingMode() { return readingMode; }
    String readingFormat() { return readingFormat; }
    long navigationVersion() { return navigationVersion; }

    boolean canBookmarkInlineArticle() {
        return readingMode && isLessWrongArticle(activeUrl) && sameAddress(inlineArticle, activeUrl);
    }

    String currentPageTitle() {
        return web != null && !TextUtils.isEmpty(web.getTitle()) ? web.getTitle() : activeUrl;
    }

    void setToolsOpen(boolean open) {
        toolsOpen = open;
        paintToolsButton();
        if (!open && tools.isShown()) tools.requestFocus();
    }

    void showInlineBookmarkResult(String result, Runnable onRetry) {
        if (!isShown() || !canBookmarkInlineArticle()) return;
        boolean failed = !"saved".equals(result) && !"duplicate".equals(result);
        String message = ("saved".equals(result) || "duplicate".equals(result)) ? text(R.string.reader_saved)
                : text(R.string.reader_save_failed);
        removeCallbacks(hideBookmarkFeedback);
        bookmarkFeedback.removeAllViews();
        bookmarkFeedback.setMinimumHeight(dp(56));
        bookmarkFeedback.setPaddingRelative(dp(16), dp(4), dp(8), dp(4));
        bookmarkFeedback.setBackground(theme.shape(Color.rgb(33, 31, 28), 10));
        bookmarkFeedback.setElevation(dp(4));
        TextView label = new TextView(getContext());
        label.setText(message);
        label.setTextSize(14);
        label.setTextColor(Color.WHITE);
        label.setPaddingRelative(0, 0, dp(8), 0);
        label.setCompoundDrawablesRelative(theme.icon(failed ? R.drawable.reader_bookmark
                : R.drawable.reader_bookmark_check, Color.WHITE), null, null, null);
        label.setCompoundDrawablePadding(dp(8));
        label.setAccessibilityLiveRegion(ACCESSIBILITY_LIVE_REGION_POLITE);
        bookmarkFeedback.addView(label);
        if (failed && onRetry != null) {
            Button again = theme.row(text(R.string.reader_retry), Color.TRANSPARENT, Color.WHITE, 48);
            again.setOnClickListener(view -> {
                hideBookmarkFeedback.run();
                onRetry.run();
            });
            bookmarkFeedback.addView(again);
        }
        bookmarkFeedback.setVisibility(VISIBLE);
        if (!failed) postDelayed(hideBookmarkFeedback, 5000);
    }

    void openSubscription() {
        String page = allowsPageTranslation(activeUrl) ? activeUrl : "https://www.lesswrong.com/";
        showWebAddress(page);
        openSubscription(page, 0, false);
    }

    private void openSubscription(String page, int attempt, boolean openedMenu) {
        if (destroyed || !isShown() || !sameAddress(page, activeUrl)) return;
        // This official entry opens a form and has no href. Let the site handle the click.
        String script = """
                (() => {
                  if (!['www.lesswrong.com', 'lesswrong.com'].includes(location.hostname)) return 'wait';
                  const shown = el => el.getClientRects().length && getComputedStyle(el).visibility === 'visible';
                  const entry = [...document.querySelectorAll('.TabNavigationMenu-root .SubscribeWidget-root')].find(shown);
                  if (entry) { entry.click(); return 'opened'; }
                  const menu = [...document.querySelectorAll('button.Header-menuButton')].find(shown);
                  if (menu && %s) { menu.click(); return 'menu'; }
                  return 'wait';
                })()
                """.replace("%s", Boolean.toString(!openedMenu));
        web.evaluateJavascript(script, result -> {
            if (destroyed || !isShown() || !sameAddress(page, activeUrl) || "\"opened\"".equals(result)) return;
            if (attempt >= 15) {
                showNotice("请在 LessWrong 网站菜单中点 Subscribe (RSS/Email) 打开订阅选项。", false);
                return;
            }
            boolean menu = openedMenu || "\"menu\"".equals(result);
            postDelayed(() -> openSubscription(page, attempt + 1, menu), 400);
        });
    }

    public void showWebAddress() { exitReadingMode(); }

    public void showWebAddress(String url) {
        exitReadingMode();
        if (url != null) open(url);
    }

    public void enterReadingMode(String format) {
        if (destroyed || activeUrl.isEmpty()) return;
        if (!allowsPageTranslation(activeUrl)) {
            showNotice("阅读翻译适用于 LessWrong 公开页面。", false);
            return;
        }
        String next = normalizeFormat(format);
        if (!ORIGINAL.equals(next) && !chatConnected) {
            callbacks.loginToTranslate(next);
            return;
        }
        if (waitingForConnectionResume) {
            resetPageWork();
            preserveNextSamplePosition = !ORIGINAL.equals(next);
            hideNotice();
        }
        if (ORIGINAL.equals(next)) navigationVersion++;
        if (!readingMode || !next.equals(readingFormat)) {
            if (ORIGINAL.equals(next)) resetPageWork();
            readingFormat = next;
            showInlineFormat();
            if (!translationPaused) hideNotice();
        }
        readingMode = true;
        updateActions();
        updateReadingPage();
    }

    public void exitReadingMode() {
        if (destroyed || !readingMode) return;
        navigationVersion++;
        restorePage(chatConnected);
        resetPageWork();
        readingMode = false;
        readingFormat = TRANSLATED;
        openedArticle = "";
        inlineArticle = "";
        hideNotice();
        updateActions();
    }

    void resumeAfterSignIn(String format) {
        if (translationPaused && !waitingForConnectionResume) {
            resetPageWork();
            hideNotice();
        }
        enterReadingMode(format);
    }

    public void openReadingAddress(String url, String format) {
        if (destroyed || !isBrowsableAddress(url)) return;
        String next = normalizeFormat(format);
        if (!allowsPageTranslation(url)) {
            showWebAddress(url);
            return;
        }
        readingFormat = chatConnected ? next : ORIGINAL;
        readingMode = true;
        if (sameAddress(activeUrl, url)) {
            openedArticle = "";
            showInlineFormat();
            updateActions();
            updateReadingPage();
        } else {
            open(url);
        }
    }

    public void showInlineReading(String url, String format) {
        if (destroyed || !allowsPageTranslation(url)) return;
        if (!sameAddress(activeUrl, url)) open(url);
        inlineArticle = url;
        enterReadingMode(format);
    }

    public static boolean isLessWrongArticle(String url) {
        if (!allowsPageTranslation(url)) return false;
        return urlPath(URI.create(url)).matches("/(?:posts/[^/]+|s/[^/]+/p/[^/]+)(?:/.*)?");
    }

    private static boolean allowsPageTranslation(String url) {
        if (!isBrowsableAddress(url)) return false;
        URI uri = URI.create(url);
        String host = normalizedHost(uri);
        if (!"https".equalsIgnoreCase(uri.getScheme()) || (uri.getPort() != -1 && uri.getPort() != 443)
                || !(host.equals("www.lesswrong.com") || host.equals("lesswrong.com"))) return false;
        String path = uri.getPath().toLowerCase(Locale.ROOT);
        return !path.matches("/(?:inbox|messages|moderation|admin|account|users/me|login|signup|resetpassword|editpost|newpost)(?:/.*)?")
                && !path.matches(".*/(?:edit|drafts)(?:/.*)?");
    }

    void setChatConnected(boolean connected) {
        long session = callbacks.translationSession();
        if (chatConnected == connected && translationSession == session) return;
        translationSession = session;
        titleCacheVersion++;
        chatConnected = connected;
        if (readingMode && !ORIGINAL.equals(readingFormat)) {
            settleOutgoingDrafts();
            resetPageWork();
            waitingForConnectionResume = true;
            String message = connected
                    ? "已切换翻译服务。已完成的译文仍可阅读。"
                    : "翻译服务已断开。已完成的译文仍可阅读。";
            showNotice(message, connected ? text(R.string.reader_resume) : text(R.string.reader_connect), () -> enterReadingMode(readingFormat), false);
            updateActions();
            return;
        }
        restorePage(false);
        resetPageWork();
        updateActions();
        if (connected) updateReadingPage();
    }

    boolean waitingForConnectionResume() { return waitingForConnectionResume; }

    public void setDark(boolean dark) {
        this.dark = dark;
        theme = new ReaderChrome(getContext(), dark);
        setBackgroundColor(theme.paper);
        toolbar.setBackgroundColor(theme.paper);
        separator.setBackgroundColor(theme.divider);
        progress.setProgressTintList(ColorStateList.valueOf(theme.primary));
        progress.setProgressBackgroundTintList(ColorStateList.valueOf(theme.divider));
        GradientDrawable editingSurface = theme.shape(theme.surface2, 10);
        editingSurface.setStroke(dp(2), theme.link);
        address.setBackground(editingSurface);
        address.setTextColor(theme.ink);
        address.setHintTextColor(theme.muted);
        paintButton(addressDisplay, theme.ink, theme.surface2);
        syncAddress();
        notice.setBackgroundColor(theme.surface2);
        noticeText.setTextColor(theme.ink);
        paintToolsButton();
        paintTranslateButton();
        paintButton(retry, theme.link, Color.TRANSPARENT);
        dismissNotice.setImageDrawable(theme.icon(R.drawable.reader_close, theme.ink));
        dismissNotice.setBackground(theme.control(Color.TRANSPARENT, 8));
        if (web != null) {
            web.setBackgroundColor(theme.paper);
            if (Build.VERSION.SDK_INT >= 33) {
                web.getSettings().setAlgorithmicDarkeningAllowed(dark);
            }
        }
    }

    public void destroy() {
        if (destroyed) {
            return;
        }
        destroyed = true;
        resetPageWork();
        finishAddressEdit();
        removeCallbacks(hideBookmarkFeedback);
        if (translationPopup != null) translationPopup.dismiss();
        WebView old = web;
        web = null;
        old.stopLoading();
        webFrame.removeView(old);
        old.destroy();
    }

    public static boolean isBrowsable(Uri uri) {
        return uri != null && isBrowsableAddress(uri.toString());
    }

    private static boolean isBrowsableAddress(String serialized) {
        return isWebAddress(serialized, true);
    }

    private static boolean isWebAddress(String serialized, boolean topLevel) {
        if (serialized == null) {
            return false;
        }
        try {
            URI address = new URI(serialized);
            String scheme = address.getScheme();
            if (!("http".equalsIgnoreCase(scheme) || "https".equalsIgnoreCase(scheme))
                    || address.getHost() == null || address.getRawUserInfo() != null
                    || address.getPort() > 65535) {
                return false;
            }
            String host = normalizedHost(address);
            return !host.equals(READER_ASSETS) && !host.endsWith("." + READER_ASSETS)
                    && (!topLevel || !host.equals(CHATGPT_LOGIN));
        } catch (URISyntaxException exception) {
            return false;
        }
    }

    private static String upgradeLessWrong(String target) {
        if (!target.regionMatches(true, 0, "http://", 0, 7) || !isBrowsableAddress(target)) {
            return target;
        }
        URI address = URI.create(target);
        String host = normalizedHost(address);
        if (!(host.equals("lesswrong.com") || host.equals("www.lesswrong.com"))
                || (address.getPort() != -1 && address.getPort() != 80)) {
            return target;
        }
        String authority = address.getRawAuthority();
        return "https://" + address.getHost() + target.substring(7 + authority.length());
    }

    private static String normalizedHost(URI url) {
        String host = url.getHost().toLowerCase(Locale.ROOT);
        return host.endsWith(".") ? host.substring(0, host.length() - 1) : host;
    }

    private static boolean sameAddress(String first, String second) {
        if (first.equals(second)) {
            return true;
        }
        if (first.isEmpty() || second.isEmpty()) {
            return false;
        }
        try {
            URI left = new URI(first).normalize();
            URI right = new URI(second).normalize();
            return left.getScheme().equalsIgnoreCase(right.getScheme())
                    && left.getHost().equalsIgnoreCase(right.getHost())
                    && effectivePort(left) == effectivePort(right)
                    && urlPath(left).equals(urlPath(right))
                    && Objects.equals(left.getRawQuery(), right.getRawQuery())
                    && Objects.equals(left.getRawFragment(), right.getRawFragment());
        } catch (URISyntaxException exception) {
            return false;
        }
    }

    private static int effectivePort(URI url) {
        if (url.getPort() >= 0) {
            return url.getPort();
        }
        return "https".equalsIgnoreCase(url.getScheme()) ? 443 : 80;
    }

    private static String urlPath(URI url) {
        String path = url.getRawPath();
        return path == null || path.isEmpty() ? "/" : path;
    }

    @SuppressWarnings("deprecation")
    private void createWebView() {
        web = new WebView(getContext());
        WebSettings settings = web.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setAllowFileAccess(false);
        settings.setAllowContentAccess(false);
        settings.setAllowFileAccessFromFileURLs(false);
        settings.setAllowUniversalAccessFromFileURLs(false);
        settings.setJavaScriptCanOpenWindowsAutomatically(false);
        settings.setSupportMultipleWindows(false);
        settings.setGeolocationEnabled(false);
        settings.setMediaPlaybackRequiresUserGesture(true);
        settings.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
        settings.setSafeBrowsingEnabled(true);
        web.setWebViewClient(new WebsiteClient());
        web.setWebChromeClient(new WebsiteChrome());
        web.setDownloadListener((url, agent, disposition, mime, length) ->
                showNotice("这个浏览器只打开网页。", false));
        web.setBackgroundColor(theme.paper);
        webFrame.addView(web, 0, new FrameLayout.LayoutParams(-1, -1));
    }

    private void submitAddress() {
        String entered = address.getText().toString().trim();
        Uri candidate = Uri.parse(entered);
        if (entered.startsWith("//")) {
            entered = "https:" + entered;
        } else if (candidate.getScheme() == null || entered.matches("^[^:/?#]+:\\d+(?:[/?#].*)?$")) {
            entered = "https://" + entered;
        }
        if (!isBrowsable(Uri.parse(entered))) {
            address.setError(text(R.string.reader_invalid));
            return;
        }
        address.setError(null);
        finishAddressEdit();
        if (sameAddress(activeUrl, upgradeLessWrong(entered))) retryPage();
        else open(entered);
        syncAddress();
    }

    private void retryPage() {
        if (destroyed || activeUrl.isEmpty()) {
            return;
        }
        finishAddressEdit();
        String url = activeUrl;
        beginLoad(url);
        String actual = web.getUrl();
        if (isBrowsableAddress(actual) && sameAddress(url, actual)) {
            web.reload();
        } else {
            web.loadUrl(url);
        }
    }

    private void finishAddressEdit() {
        if (!addressEditing) return;
        addressEditing = false;
        InputMethodManager keyboard = (InputMethodManager) getContext().getSystemService(Context.INPUT_METHOD_SERVICE);
        if (keyboard != null) keyboard.hideSoftInputFromWindow(address.getWindowToken(), 0);
        requestFocus();
        address.setVisibility(GONE);
        addressDisplay.setVisibility(VISIBLE);
        syncAddress();
    }

    private void editAddress() {
        if (destroyed || addressEditing) return;
        addressEditing = true;
        address.setError(null);
        address.setText(activeUrl);
        addressDisplay.setVisibility(GONE);
        address.setVisibility(VISIBLE);
        address.requestFocus();
        address.selectAll();
        InputMethodManager keyboard = (InputMethodManager) getContext().getSystemService(Context.INPUT_METHOD_SERVICE);
        if (keyboard != null) address.post(() -> {
            if (addressEditing) keyboard.showSoftInput(address, InputMethodManager.SHOW_IMPLICIT);
        });
    }

    private void beginLoad(String url) {
        navigationVersion++;
        titleCacheVersion++;
        articlePrepared = false;
        resetPageWork();
        changeAddress(url);
        hideNotice();
        syncAddress();
        updateActions();
        loading = true;
        progress.setProgress(0);
        progress.setVisibility(VISIBLE);
    }

    private void changeAddress(String url) {
        if (!sameAddress(activeUrl, url)) {
            removeCallbacks(hideBookmarkFeedback);
            hideBookmarkFeedback.run();
            navigationVersion++;
            titleCacheVersion++;
            restorePage(false);
            resetPageWork();
            articlePrepared = false;
            openedArticle = "";
            inlineArticle = "";
            if (!allowsPageTranslation(url)) readingMode = false;
            hideNotice();
        }
        activeUrl = url;
    }

    private void finishLoading() {
        loading = false;
        progress.setVisibility(GONE);
    }

    private void syncAddress() {
        if (addressEditing) return;
        String hint = text(R.string.reader_input);
        if (activeUrl.isEmpty()) {
            addressDisplay.setText(hint);
            addressDisplay.setContentDescription(hint);
            return;
        }
        Uri target = Uri.parse(activeUrl);
        String host = target.getEncodedAuthority();
        String path = activeUrl.substring(activeUrl.indexOf("://") + 3);
        int hostEnd = host == null ? 0 : host.length();
        SpannableString label = new SpannableString(path);
        if (hostEnd < label.length()) label.setSpan(new ForegroundColorSpan(theme.muted),
                hostEnd, label.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        addressDisplay.setText(label);
        addressDisplay.setContentDescription(text(R.string.reader_address) + " · " + activeUrl);
    }

    private void updateActions() {
        boolean enabled = !activeUrl.isEmpty();
        translate.setContentDescription(chatConnected ? text(R.string.reader_translate) : text(R.string.reader_translate) + " · " + text(R.string.reader_connect));
        translate.setEnabled(enabled);
        translationDropdown.setEnabled(enabled);
        exitReading.setVisibility(readingMode ? VISIBLE : GONE);
        paintTranslateButton();
    }

    private void paintToolsButton() {
        tools.setSelected(toolsOpen);
        tools.setImageDrawable(theme.icon(toolsOpen ? R.drawable.reader_panel_left_active : R.drawable.reader_panel_left,
                toolsOpen ? theme.link : theme.ink));
        tools.setBackground(new InsetDrawable(theme.control(toolsOpen ? theme.current : Color.TRANSPARENT, 8), dp(6)));
        tools.setPadding(0, 0, 0, 0);
    }

    private void paintTranslateButton() {
        int ink = chatConnected ? theme.onPrimary : theme.ink;
        int fill = chatConnected ? theme.primary : theme.surface2;
        translate.setTextColor(ink);
        translate.setBackgroundTintList(null);
        paintTranslationHalf(translate, fill, true);
        paintTranslationHalf(translationDropdown, fill, false);
        updateTranslationChevron();
        translationDivider.setBackgroundColor((ink & 0x00FFFFFF) | 0x55000000);
        paintButton(exitReading, theme.ink, theme.surface2);
    }

    private void paintTranslationHalf(View view, int fill, boolean start) {
        float corner = dp(10);
        float left = start ? corner : 0;
        float right = start ? 0 : corner;
        GradientDrawable shape = new GradientDrawable();
        shape.setColor(fill);
        shape.setCornerRadii(new float[] {left, left, right, right, right, right, left, left});
        view.setBackground(new RippleDrawable(ColorStateList.valueOf(theme.ripple), shape, null));
        GradientDrawable focus = theme.shape(Color.TRANSPARENT, 8);
        focus.setStroke(dp(2), chatConnected ? theme.onPrimary : theme.link);
        StateListDrawable ring = new StateListDrawable();
        ring.addState(new int[] {android.R.attr.state_focused}, new InsetDrawable(focus, dp(2)));
        view.setForeground(ring);
    }

    private void updateTranslationChevron() {
        boolean open = translationPopup != null;
        translationDropdown.setImageDrawable(theme.icon(open ? R.drawable.reader_chevron_up : R.drawable.reader_chevron_down,
                chatConnected ? theme.onPrimary : theme.ink));
        translationDropdown.setContentDescription(open ? text(R.string.reader_collapse) + " · " + text(R.string.reader_menu) : text(R.string.reader_menu));
    }

    private void showTranslationPopup(String[] labels, int selected, int heading, IntConsumer choose) {
        if (!isShown() || translationPopup != null || !translationDropdown.isShown()) return;
        Context context = getContext();
        LinearLayout list = new LinearLayout(context);
        list.setOrientation(VERTICAL);
        list.setPadding(dp(4), dp(4), dp(4), dp(4));
        ScrollView viewport = new ScrollView(context);
        viewport.addView(list, new ScrollView.LayoutParams(-1, -2));
        int popupWidth = Math.min(dp(ReaderChrome.MENU_WIDTH), getWidth());
        PopupWindow popup = new PopupWindow(viewport, popupWidth, LayoutParams.WRAP_CONTENT, true);
        popup.setBackgroundDrawable(theme.shape(theme.surface, 12));
        popup.setElevation(dp(6));
        popup.setOutsideTouchable(true);
        popup.setInputMethodMode(PopupWindow.INPUT_METHOD_NOT_NEEDED);
        popup.setOnDismissListener(() -> {
            if (translationPopup == popup) translationPopup = null;
            updateTranslationChevron();
            if (translationDropdown.isShown()) translationDropdown.requestFocus();
        });
        for (int index = 0; index < labels.length; index++) {
            int position = index;
            boolean checked = selected == index;
            Button item = theme.row(labels[index], checked ? theme.current : theme.surface,
                    checked ? theme.link : theme.ink, 52);
            if (checked) {
                item.setSelected(true);
                item.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
            }
            int endIcon = checked ? R.drawable.reader_check : index == heading ? R.drawable.reader_chevron_right : 0;
            if (endIcon != 0) {
                item.setCompoundDrawablesRelative(null, null, theme.icon(endIcon, theme.link), null);
                item.setCompoundDrawablePadding(dp(8));
            }
            item.setOnClickListener(view -> {
                popup.dismiss();
                choose.accept(position);
            });
            list.addView(item, new LinearLayout.LayoutParams(-1, -2));
        }
        translationPopup = popup;
        updateTranslationChevron();
        int availableHeight = popup.getMaxAvailableHeight(translationDropdown, dp(6));
        if (availableHeight > 0) {
            viewport.measure(View.MeasureSpec.makeMeasureSpec(popupWidth, View.MeasureSpec.EXACTLY),
                    View.MeasureSpec.makeMeasureSpec(availableHeight, View.MeasureSpec.AT_MOST));
            popup.setHeight(viewport.getMeasuredHeight());
        }
        popup.showAsDropDown(translationDropdown, 0, dp(6), Gravity.END);
    }

    private void showTranslationMenu() {
        ReaderLanguage target = ReaderLanguage.fromCode(callbacks.translationLanguage());
        int checked = !readingMode ? -1 : ORIGINAL.equals(readingFormat) ? 0 : COMPARE.equals(readingFormat) ? 1 : -1;
        String[] labels = {text(R.string.reader_original), text(R.string.reader_bilingual),
                text(R.string.reader_target) + " · " + (target == null ? ReaderLanguage.system() : target).label};
        showTranslationPopup(labels, checked, 2, position -> {
            switch (position) {
                case 0 -> enterReadingMode(ORIGINAL);
                case 1 -> enterReadingMode(COMPARE);
                case 2 -> post(this::showTranslationLanguages);
            }
        });
    }

    private void showTranslationLanguages() {
        String target = callbacks.translationLanguage();
        ReaderLanguage[] languages = ReaderLanguage.values();
        String[] labels = new String[languages.length + 2];
        labels[0] = text(R.string.reader_back);
        labels[1] = text(R.string.reader_follow_system) + " · " + ReaderLanguage.system().label;
        boolean followSystem = callbacks.followsSystemLanguage();
        int checked = followSystem ? 1 : -1;
        for (int i = 0; i < languages.length; i++) {
            labels[i + 2] = languages[i].label;
            if (!followSystem && languages[i].code.equals(target)) checked = i + 2;
        }
        showTranslationPopup(labels, checked, -1, position -> {
            if (position == 0) {
                post(this::showTranslationMenu);
                return;
            }
            callbacks.selectTranslationLanguage(position == 1 ? ReaderLanguage.SYSTEM : languages[position - 2].code);
            enterReadingMode(readingMode && COMPARE.equals(readingFormat) ? COMPARE : TRANSLATED);
        });
    }

    private String text(int resource) {
        return getResources().getString(resource);
    }

    private static String normalizeFormat(String selected) {
        if (ORIGINAL.equals(selected) || COMPARE.equals(selected)) return selected;
        return TRANSLATED;
    }

    private String readPageProgram() {
        try (InputStreamReader file = new InputStreamReader(getContext().getAssets().open("lw-page.js"),
                StandardCharsets.UTF_8)) {
            char[] buffer = new char[4096];
            StringBuilder source = new StringBuilder();
            int count;
            while ((count = file.read(buffer)) != -1) source.append(buffer, 0, count);
            return source.toString();
        } catch (IOException error) {
            throw new IllegalStateException("Missing LessWrong page reader asset", error);
        }
    }

    private void resetPageWork() {
        removeCallbacks(sample);
        removeCallbacks(prepareArticle);
        generation++;
        activeTickets.clear();
        sampling = false;
        translationPaused = false;
        waitingForConnectionResume = false;
        preserveNextSamplePosition = false;
    }

    private boolean canSample() {
        return !destroyed && readingMode && chatConnected && !ORIGINAL.equals(readingFormat)
                && !translationPaused && !waitingForConnectionResume && isShown()
                && getWindowVisibility() == VISIBLE && allowsPageTranslation(activeUrl)
                && (!isLessWrongArticle(activeUrl) || sameAddress(inlineArticle, activeUrl));
    }

    private void updateReadingPage() {
        if (destroyed || !isShown() || waitingForConnectionResume || !allowsPageTranslation(activeUrl)) return;
        if (!readingMode) {
            if (!loading) scheduleArticlePreparation();
            return;
        }
        if (isLessWrongArticle(activeUrl) && !sameAddress(inlineArticle, activeUrl)) {
            if (!sameAddress(openedArticle, activeUrl)) {
                openedArticle = activeUrl;
                callbacks.read(activeUrl, readingFormat);
            }
        } else {
            scheduleSample(0);
        }
    }

    private void scheduleArticlePreparation() {
        if (destroyed || readingMode || !chatConnected || articlePrepared || !isShown()
                || !isLessWrongArticle(activeUrl)) return;
        removeCallbacks(prepareArticle);
        postDelayed(prepareArticle, 400);
    }

    private void prepareVisibleArticle() {
        if (destroyed || readingMode || !chatConnected || articlePrepared || !isShown()
                || getWindowVisibility() != VISIBLE || !isLessWrongArticle(activeUrl)) return;
        String current = web.getUrl();
        if (current == null || !sameAddress(activeUrl, current)) return;
        URI page = URI.create(activeUrl);
        if (!urlPath(page).matches("/(?:posts/[A-Za-z0-9_-]+|s/[A-Za-z0-9_-]+/p/[A-Za-z0-9_-]+)(?:/[^/]+)?/?")) return;
        if (page.getRawQuery() != null) {
            for (String param : page.getRawQuery().split("&")) {
                if (!param.matches("utm_(?:source|medium|campaign)=.*")) return;
            }
        }
        articlePrepared = true;
        callbacks.prepareArticle(activeUrl.split("[?#]", 2)[0]);
    }

    private void scheduleSample(long delay) {
        if (!canSample() || activeTickets.size() >= MAX_PAGE_BATCHES || sampling) return;
        removeCallbacks(sample);
        postDelayed(sample, delay);
    }

    private static String jsString(String value) {
        return JSONObject.quote(value).replace("\u2028", "\\u2028").replace("\u2029", "\\u2029");
    }

    private String documentGuard() {
        return "window.top===window && location.protocol==='https:' && "
                + "(location.hostname==='www.lesswrong.com'||location.hostname==='lesswrong.com') && "
                + "(!location.port||location.port==='443') && location.href===new URL("
                + jsString(activeUrl) + ").href";
    }

    private void samplePage() {
        if (!canSample() || sampling || activeTickets.size() >= MAX_PAGE_BATCHES || web == null) return;
        int epoch = generation;
        int ticket = ++nextTicket;
        String url = activeUrl;
        String key = "window[" + jsString(pageKey) + "]";
        String profile = callbacks.translationLanguage() + ":" + callbacks.translationModel();
        if (!profile.equals(titleProfile)) {
            titleProfile = profile;
            titleCacheVersion++;
        }
        boolean anchorBeforeSampling = preserveNextSamplePosition;
        String dispatch = "(()=>{if(!(" + documentGuard() + ")||!document.body)return null;"
                + "const p=" + key + "||(" + key + "=" + pageProgram + ");"
                + (anchorBeforeSampling ? captureViewport() : "") + "const batch=p.take("
                + epoch + "," + ticket + "," + jsString(readingFormat) + "," + titleCacheVersion + ");"
                + (anchorBeforeSampling ? restoreViewport() : "") + "return batch})()";
        sampling = true;
        web.evaluateJavascript(dispatch, encoded -> {
            if (epoch != generation || destroyed) return;
            sampling = false;
            preserveNextSamplePosition = false;
            if (!sameAddress(activeUrl, url)) return;
            if (!canSample()) {
                applyPageTranslations(epoch, ticket, null, null);
                return;
            }
            String current = web.getUrl();
            if (isBrowsableAddress(current) && !sameAddress(current, url)) {
                changeAddress(current);
                syncAddress();
                updateActions();
                updateReadingPage();
                return;
            }
            try {
                JSONArray batch = encoded == null || encoded.equals("null") ? new JSONArray() : new JSONArray(encoded);
                int chars = 0;
                if (batch.length() > 6) throw new JSONException("Too many items");
                for (int i = 0; i < batch.length(); i++) {
                    JSONObject item = batch.getJSONObject(i);
                    if (!item.getString("id").matches("w[0-9]+")) throw new JSONException("Invalid page item");
                    chars += item.getString("text").length();
                }
                if (chars > 4500) throw new JSONException("Page batch exceeds limit");
                if (batch.length() == 0) {
                    scheduleSample(850);
                    return;
                }
                activeTickets.add(ticket);
                callbacks.translatePage(ticket, url, batch);
                scheduleSample(0);
            } catch (JSONException invalid) {
                pauseTranslation("invalid_response");
            }
        });
    }

    public boolean acceptsPageTranslation(int ticket, String url) {
        return !destroyed && readingMode && activeTickets.contains(ticket) && sameAddress(activeUrl, url);
    }

    public void previewPageTranslation(int ticket, String id, String text) {
        if (!acceptsPageTranslation(ticket, activeUrl)) return;
        String page = "window[" + jsString(pageKey) + "]";
        web.evaluateJavascript("(()=>{if(" + documentGuard() + "&&" + page + ")" + page
                + ".preview(" + generation + "," + ticket + "," + jsString(id) + "," + jsString(text) + ")})()", null);
    }

    public void finishPageTranslation(int ticket, JSONObject translations, String error) {
        if (!acceptsPageTranslation(ticket, activeUrl)) return;
        int epoch = generation;
        boolean failed = error != null && !error.isEmpty();
        applyPageTranslations(epoch, ticket, translations, result -> {
            if (destroyed || generation != epoch) return;
            activeTickets.remove(ticket);
            if (failed || !"true".equals(result)) {
                pauseTranslation(failed ? error : "invalid_response");
            } else {
                scheduleSample(35);
            }
        });
    }

    private void applyPageTranslations(int epoch, int ticket, JSONObject translations, ValueCallback<String> result) {
        String key = "window[" + jsString(pageKey) + "]";
        String data = translations == null ? "{}" : translations.toString();
        String apply = "(()=>{if(" + documentGuard() + "&&" + key + ")return "
                + key + ".apply(" + epoch + "," + ticket + ",JSON.parse(" + jsString(data) + "));return true})()";
        web.evaluateJavascript(apply, result);
    }

    private void settleOutgoingDrafts() {
        if (web == null || !allowsPageTranslation(activeUrl) || activeTickets.isEmpty() && !sampling) return;
        Set<Integer> tickets = new HashSet<>(activeTickets);
        if (sampling) tickets.add(nextTicket);
        String key = "window[" + jsString(pageKey) + "]";
        StringBuilder discard = new StringBuilder();
        for (int ticket : tickets) {
            discard.append("page.apply(").append(generation).append(',').append(ticket).append(",{});");
        }
        web.evaluateJavascript("(()=>{if(!(" + documentGuard() + "))return;const page=" + key
                + ";if(!page)return;" + captureViewport() + discard + restoreViewport() + "})()", null);
    }

    private static String captureViewport() {
        return "const hit=document.elementFromPoint(innerWidth/2,Math.min(96,innerHeight/3));"
                + "const anchor=hit?.closest('p,li,blockquote,h1,h2,h3,h4,tr')||hit;"
                + "const top=anchor?.getBoundingClientRect().top;";
    }

    private static String restoreViewport() {
        return "if(anchor?.isConnected){const delta=anchor.getBoundingClientRect().top-top;"
                + "if(Math.abs(delta)>1)window.scrollBy(0,delta);}";
    }

    private void pauseTranslation(String error) {
        translationPaused = true;
        String reason = switch (error) {
            case "quota" -> "已达到当前服务用量上限。已完成的译文仍可阅读。";
            case "network" -> "暂时无法连接翻译服务。已完成的译文仍可阅读。";
            case "expired", "ineligible", "invalid_key", "not_connected" -> "需要重新连接翻译服务。已完成的译文仍可阅读。";
            default -> "部分内容待翻译。已完成的译文仍可阅读。";
        };
        boolean signIn = java.util.Set.of("expired", "ineligible", "invalid_key", "not_connected").contains(error);
        showNotice(reason, signIn ? text(R.string.reader_repair) : text(R.string.reader_resume), signIn
                ? () -> callbacks.reloginToTranslate(readingFormat) : this::retryInlineTranslation, false);
    }

    void showTranslationAdvice(String message, String label, Runnable action) {
        if (isShown() && readingMode && !translationPaused && notice.getVisibility() != VISIBLE) {
            showNotice(message, label, action, true);
        }
    }

    private void restorePage(boolean keepTitles) {
        if (web == null || !allowsPageTranslation(activeUrl)) return;
        String key = "window[" + jsString(pageKey) + "]";
        web.evaluateJavascript("(()=>{if(" + documentGuard() + "&&" + key + "){"
                + captureViewport() + key + ".restore(" + keepTitles + ");"
                + (keepTitles ? "" : "delete " + key + ";") + restoreViewport() + "}})()", null);
    }

    private void showInlineFormat() {
        if (web == null || !allowsPageTranslation(activeUrl)) return;
        String key = "window[" + jsString(pageKey) + "]";
        web.evaluateJavascript("(()=>{if(" + documentGuard() + "&&" + key + "){"
                + key + ".present(" + jsString(readingFormat) + ")}})()", null);
    }

    public void retryInlineTranslation() {
        if (!readingMode) return;
        boolean preservePosition = preserveNextSamplePosition;
        resetPageWork();
        preserveNextSamplePosition = preservePosition;
        hideNotice();
        updateReadingPage();
    }

    public void retranslateInlinePage() {
        if (!readingMode) return;
        restorePage(false);
        retryInlineTranslation();
    }

    public void restoreReadingPosition(String anchor) {
        restoreReadingPosition(anchor, 0);
    }

    public void restoreReadingPosition(String anchor, double ratio) {
        removeCallbacks(restoreAnchor);
        pendingAnchor = anchor == null ? "" : anchor;
        if (pendingAnchor.startsWith("#")) pendingAnchor = pendingAnchor.substring(1);
        anchorUrl = activeUrl;
        anchorAttempts = 0;
        pendingAnchorRatio = Double.isFinite(ratio) ? Math.max(0, Math.min(1, ratio)) : 0;
        if (pendingAnchor.length() <= 1024 && (!pendingAnchor.isEmpty() || pendingAnchorRatio > 0)) {
            post(restoreAnchor);
        }
    }

    private void tryRestoreAnchor() {
        if (destroyed || web == null || !sameAddress(activeUrl, anchorUrl)
                || !allowsPageTranslation(activeUrl)) return;
        String target = pendingAnchor;
        String script = "(()=>{if(!(" + documentGuard() + "))return false;const id=" + jsString(target)
                + ";const el=id&&(document.getElementById(id)||document.getElementsByName(id)[0]);"
                + "if(el){el.scrollIntoView({block:'start'});return true}"
                + "const ratio=" + pendingAnchorRatio + ";if(!ratio||!document.scrollingElement)return false;"
                + "const max=document.scrollingElement.scrollHeight-innerHeight;"
                + "if(max<=0&&document.readyState!=='complete')return false;scrollTo(0,ratio*Math.max(0,max));return true})()";
        web.evaluateJavascript(script, result -> {
            if (!destroyed && sameAddress(activeUrl, anchorUrl) && target.equals(pendingAnchor)
                    && !"true".equals(result) && ++anchorAttempts < 12) postDelayed(restoreAnchor, 225);
        });
    }

    @Override protected void onVisibilityChanged(View changedView, int visibility) {
        super.onVisibilityChanged(changedView, visibility);
        if (web != null && !destroyed) {
            if (isShown()) post(this::updateReadingPage);
            else removeCallbacks(sample);
        }
    }

    @Override protected void onWindowVisibilityChanged(int visibility) {
        super.onWindowVisibilityChanged(visibility);
        if (web != null && !destroyed) {
            if (visibility == VISIBLE) post(this::updateReadingPage);
            else removeCallbacks(sample);
        }
    }

    private void showNotice(String message, boolean retryable) {
        showNotice(message, text(R.string.reader_retry), retryable ? this::retryPage : null, false);
    }

    private void showNotice(String message, String label, Runnable action, boolean dismissible) {
        noticeAction = action;
        noticeText.setText(message);
        retry.setText(label);
        retry.setVisibility(action != null ? VISIBLE : GONE);
        dismissNotice.setVisibility(dismissible ? VISIBLE : GONE);
        notice.setMinimumHeight(action != null || dismissible ? dp(48) : dp(44));
        notice.setVisibility(VISIBLE);
    }

    private void hideNotice() {
        noticeAction = null;
        notice.setVisibility(GONE);
    }

    private void failPage(String url, String message) {
        if (!activeUrl.isEmpty() && (url == null || sameAddress(activeUrl, url))) {
            finishLoading();
            showNotice(message, true);
        }
    }

    private Button button(String label, String description) {
        Button button = new Button(getContext());
        button.setText(label);
        button.setTextSize(14);
        button.setAllCaps(false);
        button.setLetterSpacing(0);
        button.setSingleLine(true);
        button.setMinWidth(dp(48));
        button.setMinimumWidth(dp(48));
        button.setMinHeight(dp(48));
        button.setMinimumHeight(dp(48));
        button.setPadding(dp(12), 0, dp(12), 0);
        button.setStateListAnimator(null);
        if (description != null) {
            button.setContentDescription(description);
        }
        return button;
    }

    private ImageButton iconButton(String description) {
        ImageButton control = new ImageButton(getContext());
        control.setContentDescription(description);
        control.setPadding(0, 0, 0, 0);
        control.setScaleType(android.widget.ImageView.ScaleType.CENTER);
        control.setStateListAnimator(null);
        return control;
    }

    private void paintButton(Button button, int ink, int fill) {
        button.setTextColor(ink);
        button.setBackgroundTintList(null);
        button.setBackground(theme.control(fill, 10));
    }

    private int dp(int value) {
        return Math.round(getResources().getDisplayMetrics().density * value);
    }

    private final class WebsiteClient extends WebViewClient {
        @Override public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
            if (view != web) {
                return true;
            }
            if (isWebAddress(request.getUrl().toString(), request.isForMainFrame())) {
                return false;
            }
            if (request.isForMainFrame()) {
                finishLoading();
                showNotice("这个链接无法在浏览器中打开。", false);
            }
            return true;
        }

        @Override public WebResourceResponse shouldInterceptRequest(WebView view, WebResourceRequest request) {
            Uri uri = request.getUrl();
            String scheme = uri == null ? null : uri.getScheme();
            // Web pages routinely use data and blob for their own subresources.
            if ((uri != null && isWebAddress(uri.toString(), request.isForMainFrame())) || (!request.isForMainFrame()
                    && ("data".equalsIgnoreCase(scheme) || "blob".equalsIgnoreCase(scheme)))) {
                return null;
            }
            return new WebResourceResponse("text/plain", "UTF-8", 403, "Blocked", null,
                    new ByteArrayInputStream(new byte[0]));
        }

        @Override public void onPageStarted(WebView view, String url, android.graphics.Bitmap favicon) {
            if (view != web) {
                return;
            }
            if (isBrowsableAddress(url)) {
                beginLoad(url);
            } else if (!activeUrl.isEmpty()) {
                view.stopLoading();
                finishLoading();
            }
        }

        @Override public void onPageCommitVisible(WebView view, String url) {
            if (view == web && url != null && sameAddress(activeUrl, url)) scheduleArticlePreparation();
        }

        @Override public void onPageFinished(WebView view, String url) {
            if (view == web && isBrowsableAddress(url) && sameAddress(activeUrl, url)) {
                finishLoading();
                updateReadingPage();
            }
        }

        @Override public void doUpdateVisitedHistory(WebView view, String url, boolean isReload) {
            if (view == web && isBrowsableAddress(url)) {
                changeAddress(url);
                syncAddress();
                updateActions();
                updateReadingPage();
            }
        }

        @Override public void onReceivedError(WebView view, WebResourceRequest request, WebResourceError error) {
            if (view == web && request.isForMainFrame()) {
                failPage(request.getUrl().toString(), "网页加载失败，请重试。");
            }
        }

        @Override public void onReceivedHttpError(WebView view, WebResourceRequest request, WebResourceResponse response) {
            if (view == web && request.isForMainFrame()) {
                failPage(request.getUrl().toString(), "网站返回错误（" + response.getStatusCode() + "）。");
            }
        }

        @Override public void onReceivedSslError(WebView view, SslErrorHandler handler, SslError error) {
            handler.cancel();
            if (view == web) {
                failPage(error.getUrl(), "无法验证网站的安全证书。");
            }
        }

        @Override public void onReceivedHttpAuthRequest(WebView view, HttpAuthHandler handler, String host, String realm) {
            handler.cancel();
        }

        @Override public void onReceivedClientCertRequest(WebView view, ClientCertRequest request) {
            request.cancel();
        }

        @Override public void onFormResubmission(WebView view, Message dontResend, Message resend) {
            dontResend.sendToTarget();
        }

        @Override public void onSafeBrowsingHit(WebView view, WebResourceRequest request, int threatType,
                                               SafeBrowsingResponse response) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) response.backToSafety(false);
            if (view == web && request.isForMainFrame()) {
                failPage(request.getUrl().toString(), "浏览器已拦截这个网页。");
            }
        }

        @Override public boolean onRenderProcessGone(WebView view, RenderProcessGoneDetail detail) {
            if (view == web && !destroyed) {
                webFrame.removeView(view);
                view.destroy();
                createWebView();
                setDark(dark);
                failPage(null, "网页已停止运行，请重试。");
            }
            return true;
        }
    }

    private final class WebsiteChrome extends WebChromeClient {
        @Override public void onProgressChanged(WebView view, int value) {
            if (view == web && loading) {
                progress.setProgress(value);
                if (value == 100) {
                    finishLoading();
                }
            }
        }

        @Override public void onPermissionRequest(PermissionRequest request) {
            request.deny();
        }

        @Override public void onGeolocationPermissionsShowPrompt(String origin, GeolocationPermissions.Callback callback) {
            callback.invoke(origin, false, false);
        }

        @Override public boolean onShowFileChooser(WebView view, ValueCallback<Uri[]> callback, FileChooserParams params) {
            callback.onReceiveValue(null);
            return true;
        }

        @Override public boolean onJsAlert(WebView view, String url, String message, JsResult result) {
            result.cancel();
            return true;
        }

        @Override public boolean onJsConfirm(WebView view, String url, String message, JsResult result) {
            result.cancel();
            return true;
        }

        @Override public boolean onJsPrompt(WebView view, String url, String message, String defaultValue,
                                            JsPromptResult result) {
            result.cancel();
            return true;
        }

        @Override public boolean onJsBeforeUnload(WebView view, String url, String message, JsResult result) {
            // Honor an existing navigation and keep webpages from trapping the user in a dialog.
            result.confirm();
            return true;
        }
    }
}
