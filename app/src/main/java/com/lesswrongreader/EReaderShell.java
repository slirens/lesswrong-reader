package com.lesswrongreader;

import android.animation.ValueAnimator;
import android.content.Context;
import android.content.res.ColorStateList;
import android.content.res.Configuration;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.animation.AlphaAnimation;
import android.view.animation.Animation;
import android.view.inputmethod.EditorInfo;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/** Native screens that surround the E style's local reading WebView. */
final class EReaderShell extends FrameLayout {
    interface Actions {
        void perform(String action, String value);
    }

    private static final int MAX_STATE_LENGTH = 1024 * 1024;
    private static final int WIDE_LAYOUT_DP = 720;
    private final Actions actionHandler;
    private final LayoutInflater inflater;
    private final LinearLayout panel;
    private final TextView status;
    private final LinearLayout toolbar;
    private final TextView brand;
    private final HorizontalScrollView headerActionScroll;
    private final LinearLayout headerActions;
    private final View rule;
    private final ScrollView scroll;
    private final LinearLayout body;
    private final Typeface display;
    private final Typeface sans;
    private final int touchTarget;
    private JSONObject state = new JSONObject();
    private String renderedState = "";
    private String screen = "";
    private boolean websiteVisible;
    private boolean compact;
    private EditText passwordInput;
    private String passwordPrompt = "";
    private TextWatcher passwordWatcher;
    private Context palette;
    private boolean paletteDark;
    private int paper;
    private int cardSurface;
    private int ink;
    private int muted;
    private int divider;
    private int accentText;
    private int accentChip;
    private int accentBlock;
    private int statusBackground;
    private int onAccent;

    EReaderShell(Context context, Actions actions) {
        super(context);
        actionHandler = actions;
        inflater = LayoutInflater.from(context);
        panel = (LinearLayout) inflater.inflate(R.layout.e_reader_shell, this, false);
        status = panel.findViewById(R.id.e_shell_status);
        toolbar = panel.findViewById(R.id.e_shell_toolbar);
        brand = panel.findViewById(R.id.e_shell_brand);
        headerActionScroll = panel.findViewById(R.id.e_shell_header_action_scroll);
        headerActions = panel.findViewById(R.id.e_shell_header_actions);
        rule = panel.findViewById(R.id.e_shell_rule);
        scroll = panel.findViewById(R.id.e_shell_scroll);
        body = panel.findViewById(R.id.e_shell_body);
        display = loadFont("fonts/NotoSerifSC-Variable.ttf", 700, Typeface.create("serif", Typeface.BOLD));
        sans = loadFont("fonts/InterTight-Variable.ttf", 400, Typeface.DEFAULT);
        touchTarget = getResources().getDimensionPixelSize(R.dimen.e_touch_target_min);
        status.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        status.setLetterSpacing(0.08f);
        status.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        brand.setTypeface(display);
        brand.setText("Reader");
        panel.setClickable(true);
        addView(panel, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT));
        setVisibility(GONE);
    }

    void present(String serialized) {
        if (serialized == null || serialized.length() > MAX_STATE_LENGTH || serialized.equals(renderedState)) return;
        JSONObject incoming;
        try {
            incoming = new JSONObject(serialized);
        } catch (JSONException ignored) {
            return;
        }
        String next = incoming.optString("screen");
        boolean sameScreen = screen.equals(next);
        state = incoming;
        screen = next;
        renderedState = serialized;
        if (screen.isEmpty()) clearPassword();
        updateVisibility();
        if (!screen.isEmpty()) draw(sameScreen ? scroll.getScrollY() : 0);
    }

    void setWebsiteVisible(boolean visible) {
        websiteVisible = visible;
        if (visible) clearPassword();
        updateVisibility();
    }

    boolean coversReader() {
        return !compact && getVisibility() == VISIBLE;
    }

    static Context paletteContext(Context context, boolean dark) {
        Configuration config = new Configuration(context.getResources().getConfiguration());
        config.uiMode = (config.uiMode & ~Configuration.UI_MODE_NIGHT_MASK)
                | (dark ? Configuration.UI_MODE_NIGHT_YES : Configuration.UI_MODE_NIGHT_NO);
        return context.createConfigurationContext(config);
    }

    private void applyPalette(boolean dark) {
        if (palette != null && paletteDark == dark) return;
        palette = paletteContext(getContext(), dark);
        paletteDark = dark;
        paper = color(R.color.reader_paper);
        cardSurface = color(R.color.reader_surface);
        ink = color(R.color.reader_ink);
        muted = color(R.color.reader_ink_muted);
        divider = color(R.color.reader_divider);
        accentText = color(R.color.reader_link);
        accentChip = color(R.color.reader_primary);
        accentBlock = color(R.color.reader_primary);
        statusBackground = color(R.color.e_status_strip_bg);
        onAccent = color(R.color.e_on_accent);
    }

    private void updateVisibility() {
        setVisibility(websiteVisible || screen.isEmpty() ? GONE : VISIBLE);
    }

    @Override protected void onSizeChanged(int width, int height, int previousWidth, int previousHeight) {
        super.onSizeChanged(width, height, previousWidth, previousHeight);
        if (screen.isEmpty()) return;
        if (wide(width) != wide(previousWidth) && state.optJSONArray("sections") != null) {
            draw(scroll.getScrollY());
        } else {
            fit(width);
        }
    }

    private void draw(int scrollPosition) {
        JSONObject input = "pdf-error".equals(screen) ? state.optJSONObject("input") : null;
        boolean needsPassword = input != null && input.optBoolean("password");
        String prompt = needsPassword ? input.optString("prompt") : "";
        EditText retained = !prompt.isEmpty() && prompt.equals(passwordPrompt) ? passwordInput : null;
        if (retained != null && passwordWatcher != null) retained.removeTextChangedListener(passwordWatcher);
        if (retained == null) clearPassword();
        passwordPrompt = prompt;
        passwordWatcher = null;
        passwordInput = null;
        boolean dark = state.optBoolean("dark");
        boolean home = "home".equals(screen);
        compact = switch (screen) {
            case "login", "authorizing", "auth-error", "quota", "pdf-error" -> true;
            default -> false;
        };
        applyPalette(dark);
        panel.setBackground(compact ? outline(cardSurface, divider) : null);
        if (!compact) panel.setBackgroundColor(paper);
        status.setText(state.optString("status", fallbackStatus()));
        status.setTextColor(onAccent);
        status.setBackgroundColor(statusBackground);
        status.setVisibility(VISIBLE);
        brand.setTextColor(ink);
        toolbar.setVisibility(home ? VISIBLE : GONE);
        rule.setVisibility(home ? VISIBLE : GONE);
        rule.setBackgroundColor(divider);
        headerActions.removeAllViews();
        body.removeAllViews();

        JSONArray actions = state.optJSONArray("actions");
        if (home) addActions(headerActions, actions, true, 0, 3);
        String title = state.optString("title");
        if (!blank(title) && !home) appendText(body, title, compact ? 23 : 29, ink, display, 0, 10);
        String message = state.optString("message");
        if (!blank(message)) appendText(body, message, 13, home ? muted : ink, sans, 0, 12);
        if (home) addActionBand(actions, 3, 0, 14);

        if (state.has("progress") || "authorizing".equals(screen) || "loading".equals(screen)
                || "pdf-importing".equals(screen)) {
            addProgress(state.optInt("progress", -1));
        }
        addRows(body, state.optJSONArray("rows"));
        addSections(body, state.optJSONArray("sections"));
        if (needsPassword) addPassword(input, retained);
        if (!home) addActionBand(actions, 0, 10, 0);
        fit(getWidth());
        scroll.post(() -> scroll.scrollTo(0, scrollPosition));
    }

    private void addPassword(JSONObject input, EditText retained) {
        String label = input.optString("label", "PDF 密码");
        appendText(body, label, 13, ink, Typeface.create(sans, Typeface.BOLD), 0, 4);
        EditText field = retained == null ? new EditText(getContext()) : retained;
        if (retained == null) {
            field.setSingleLine(true);
            field.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
            field.setImeOptions(EditorInfo.IME_ACTION_DONE | EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING);
            field.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO);
            field.setSaveEnabled(false);
        }
        field.setContentDescription(label);
        field.setHint(input.optString("placeholder", "输入打开文件的密码"));
        field.setTextColor(ink);
        field.setHintTextColor(muted);
        field.setTextSize(14);
        field.setMinimumHeight(touchTarget);
        field.setPadding(dp(10), dp(6), dp(10), dp(6));
        field.setBackground(outline(paper, divider));
        passwordInput = field;
        body.addView(field, new LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT));
        field.post(() -> {
            if (field == passwordInput && isShown()) field.requestFocus();
        });
    }

    private void clearPassword() {
        if (passwordInput == null) return;
        passwordInput.getText().clear();
    }

    private void addProgress(int value) {
        ProgressBar bar = new ProgressBar(getContext(), null, android.R.attr.progressBarStyleHorizontal);
        bar.setIndeterminate(value < 0);
        bar.setMax(100);
        if (value >= 0) bar.setProgress(Math.min(value, 100));
        bar.setContentDescription(value < 0 ? "正在处理" : "当前进度 " + Math.min(value, 100) + "%");
        bar.setProgressTintList(ColorStateList.valueOf(accentBlock));
        bar.setIndeterminateTintList(ColorStateList.valueOf(accentBlock));
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, dp(5));
        params.bottomMargin = dp(14);
        body.addView(bar, params);
    }

    private void addSections(LinearLayout container, JSONArray sections) {
        if (sections == null || sections.length() == 0) return;
        boolean columns = sections.length() >= 2 && wide(getWidth())
                && ("history".equals(screen) || "usage".equals(screen) || "translation-settings".equals(screen));
        LinearLayout group = new LinearLayout(getContext());
        group.setOrientation(columns ? LinearLayout.HORIZONTAL : LinearLayout.VERTICAL);
        container.addView(group, new LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT));
        LinearLayout first = columns ? addColumn(group, dp(20)) : group;
        LinearLayout second = columns ? addColumn(group, 0) : group;
        for (int index = 0; index < sections.length(); index++) {
            JSONObject section = sections.optJSONObject(index);
            if (section == null) continue;
            LinearLayout column = index == 0 ? first : second;
            boolean accountPlan = "plan".equals(section.optString("role"));
            boolean legacy = "legacy".equals(section.optString("role"));
            int sectionSpacing = (!columns && index != 0) || index > 1 ? 14 : 0;
            appendText(column, section.optString("title"), 13, legacy ? muted : accentText, Typeface.create(sans, Typeface.BOLD),
                    sectionSpacing, 8);
            addRows(column, section.optJSONArray("rows"), accountPlan);
        }
    }

    private LinearLayout addColumn(LinearLayout group, int margin) {
        LinearLayout column = new LinearLayout(getContext());
        column.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f);
        params.setMarginEnd(margin);
        group.addView(column, params);
        return column;
    }

    private void addRows(LinearLayout container, JSONArray rows) {
        addRows(container, rows, false);
    }

    private void addRows(LinearLayout container, JSONArray rows, boolean plan) {
        if (rows == null) return;
        boolean home = "home".equals(screen);
        for (int index = 0; index < rows.length(); index++) {
            JSONObject row = rows.optJSONObject(index);
            if (row == null) continue;
            LinearLayout item = (LinearLayout) inflater.inflate(R.layout.e_reader_shell_row, container, false);
            LinearLayout content = item.findViewById(R.id.e_row_main);
            TextView title = item.findViewById(R.id.e_row_title);
            TextView subtitle = item.findViewById(R.id.e_row_subtitle);
            TextView detail = item.findViewById(R.id.e_row_detail);
            TextView badge = item.findViewById(R.id.e_row_state);
            Button retry = item.findViewById(R.id.e_row_retry);
            String rowStatus = row.optString("status");
            boolean selected = "selected".equals(rowStatus) || "active".equals(rowStatus);
            boolean loading = "loading".equals(rowStatus) || "translating".equals(rowStatus);
            boolean failed = "failed".equals(rowStatus);
            int fill = plan ? color(R.color.e_figure_blush) : cardSurface;
            if (selected) fill = accentChip;
            item.setBackground(outline(fill, selected || plan ? fill : divider));
            item.setMinimumHeight(home ? Math.max(touchTarget, dp(82)) : touchTarget);
            title.setTypeface(home ? display : Typeface.create(sans, Typeface.BOLD));
            title.setTextSize(home ? 22 : 17);
            title.setTextColor(selected ? onAccent : ink);
            subtitle.setTypeface(sans);
            subtitle.setTextColor(selected ? onAccent : muted);
            detail.setTypeface(sans);
            detail.setTextColor(selected ? onAccent : loading ? muted : home ? accentText : ink);
            badge.setTypeface(sans, Typeface.BOLD);
            badge.setTextColor(selected ? onAccent : loading ? muted : accentText);
            setText(title, loading ? "" : row.optString("title"));
            setText(subtitle, row.optString("subtitle"));
            setText(detail, row.optString("detail"));
            String retryAction = row.optString("retryAction");
            String action = row.optString("action");
            boolean titleRequest = home && "open".equals(action);
            String badgeText = rowStatus;
            if (selected) badgeText = "";
            else if (failed) badgeText = titleRequest ? "!  翻译失败" : "!  加载失败";
            else if (loading) badgeText = titleRequest ? "正在翻译标题" : "正在加载";
            setText(badge, badgeText);
            if (loading) {
                View placeholder = new View(getContext());
                int base = color(R.color.e_skeleton_base);
                int highlight = color(R.color.e_skeleton_highlight);
                placeholder.setBackground(new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,
                        new int[] { base, highlight, base }));
                LinearLayout.LayoutParams placeholderParams = new LinearLayout.LayoutParams(dp(188), dp(18));
                placeholderParams.bottomMargin = dp(3);
                content.addView(placeholder, 0, placeholderParams);
                if (ValueAnimator.areAnimatorsEnabled()) {
                    AlphaAnimation shimmer = new AlphaAnimation(0.46f, 1f);
                    shimmer.setDuration(850);
                    shimmer.setRepeatMode(Animation.REVERSE);
                    shimmer.setRepeatCount(Animation.INFINITE);
                    placeholder.startAnimation(shimmer);
                }
            }
            if (!blank(action)) {
                item.setFocusable(true);
                item.setOnClickListener(view -> actionHandler.perform(action, row.optString("value")));
                item.setForeground(new RippleDrawable(ColorStateList.valueOf(0x26000000), null, null));
            }
            if (!blank(retryAction)) {
                styleButton(retry, row.optString("retryLabel", "重试"), false, false);
                retry.setVisibility(VISIBLE);
                retry.setOnClickListener(view -> actionHandler.perform(retryAction, row.optString("retryValue")));
            }
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
            params.bottomMargin = dp(home ? 14 : 8);
            container.addView(item, params);
        }
    }

    private void addActionBand(JSONArray actions, int from, int topMargin, int bottomMargin) {
        if (actions == null || from >= actions.length()) return;
        HorizontalScrollView actionScroll = new HorizontalScrollView(getContext());
        actionScroll.setHorizontalScrollBarEnabled(false);
        LinearLayout actionsView = new LinearLayout(getContext());
        actionsView.setGravity(Gravity.START | Gravity.CENTER_VERTICAL);
        addActions(actionsView, actions, false, from, actions.length());
        actionScroll.addView(actionsView);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
        params.topMargin = dp(topMargin);
        params.bottomMargin = dp(bottomMargin);
        body.addView(actionScroll, params);
    }

    private void addActions(LinearLayout container, JSONArray actions, boolean header, int from, int to) {
        if (actions == null) return;
        for (int index = from; index < Math.min(to, actions.length()); index++) {
            JSONObject action = actions.optJSONObject(index);
            if (action == null || blank(action.optString("action")) || blank(action.optString("label"))) continue;
            String actionName = action.optString("action");
            Button button = new Button(getContext());
            styleButton(button, action.optString("label"), action.optBoolean("primary"), header);
            if ("pdf-retry-password".equals(actionName) && passwordInput != null) {
                wirePasswordAction(button, actionName, passwordInput);
            } else {
                button.setOnClickListener(view -> actionHandler.perform(actionName, action.optString("value")));
            }
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT);
            if (index != from) params.setMarginStart(dp(8));
            container.addView(button, params);
        }
    }

    private void wirePasswordAction(Button button, String action, EditText field) {
        boolean busy = state.optJSONObject("input").optBoolean("busy");
        button.setEnabled(!busy && field.length() > 0);
        passwordWatcher = new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence text, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence text, int start, int before, int count) {
                button.setEnabled(!busy && text.length() != 0);
            }
            @Override public void afterTextChanged(Editable text) {}
        };
        field.addTextChangedListener(passwordWatcher);
        button.setOnClickListener(view -> {
            Editable editable = field.getText();
            if (busy || editable.length() == 0) return;
            button.setEnabled(false);
            actionHandler.perform(action, editable.toString());
        });
        field.setOnEditorActionListener((view, actionId, event) -> {
            if (actionId != EditorInfo.IME_ACTION_DONE || !button.isEnabled()) return false;
            button.performClick();
            return true;
        });
    }

    private void styleButton(Button button, String text, boolean primary, boolean header) {
        button.setText(text);
        button.setAllCaps(false);
        button.setTypeface(sans, Typeface.BOLD);
        button.setTextSize(13);
        button.setMinHeight(touchTarget);
        button.setMinimumHeight(touchTarget);
        button.setMinWidth(touchTarget);
        button.setMinimumWidth(touchTarget);
        button.setPadding(dp(12), dp(4), dp(12), dp(4));
        button.setElevation(0f);
        button.setStateListAnimator(null);
        int fill = paper;
        int foreground = ink;
        if (primary) {
            fill = header ? ink : accentChip;
            foreground = header ? paper : onAccent;
        }
        button.setTextColor(foreground);
        button.setBackground(new RippleDrawable(ColorStateList.valueOf(primary ? 0x35ffffff : 0x26000000),
                outline(fill, primary ? fill : divider), null));
    }

    private void fit(int width) {
        if (width <= 0) return;
        boolean home = "home".equals(screen);
        boolean wide = wide(width);
        LayoutParams panelParams = (LayoutParams) panel.getLayoutParams();
        panelParams.width = compact ? Math.min(dp(540), Math.max(dp(100), width - dp(28))) : LayoutParams.MATCH_PARENT;
        panelParams.height = compact ? LayoutParams.WRAP_CONTENT : LayoutParams.MATCH_PARENT;
        panelParams.gravity = compact ? Gravity.BOTTOM | Gravity.END : Gravity.FILL;
        panelParams.setMargins(compact ? dp(14) : 0, 0, compact ? dp(14) : 0, compact ? dp(14) : 0);
        panel.setLayoutParams(panelParams);

        LinearLayout.LayoutParams scrollParams = (LinearLayout.LayoutParams) scroll.getLayoutParams();
        scrollParams.height = compact ? LayoutParams.WRAP_CONTENT : 0;
        scrollParams.weight = compact ? 0 : 1;
        scroll.setLayoutParams(scrollParams);

        toolbar.setOrientation(wide ? LinearLayout.HORIZONTAL : LinearLayout.VERTICAL);
        toolbar.setGravity(wide ? Gravity.CENTER_VERTICAL : Gravity.START);
        brand.setLayoutParams(new LinearLayout.LayoutParams(wide ? 0 : LayoutParams.WRAP_CONTENT,
                LayoutParams.WRAP_CONTENT, wide ? 1f : 0f));
        headerActionScroll.setLayoutParams(new LinearLayout.LayoutParams(wide ? LayoutParams.WRAP_CONTENT
                : LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT));

        FrameLayout.LayoutParams bodyParams = (FrameLayout.LayoutParams) body.getLayoutParams();
        bodyParams.width = home && wide ? Math.min(dp(940), Math.round(width * 0.66f)) : LayoutParams.MATCH_PARENT;
        body.setLayoutParams(bodyParams);
        int horizontalPadding = compact || !wide ? dp(16) : dp(home ? 2 : 34);
        body.setPadding(horizontalPadding, dp(home ? 18 : 22), horizontalPadding, dp(compact ? 16 : 26));
    }

    private boolean wide(int width) {
        return width >= dp(WIDE_LAYOUT_DP);
    }

    private String fallbackStatus() {
        return switch (screen) {
            case "history", "usage" -> "阅读记录与用量 · HISTORY & USAGE";
            case "translation-settings", "login", "authorizing", "auth-error", "quota" -> "翻译设置 · SETTINGS & AUTHORIZATION";
            case "pdf-importing", "pdf-error", "pdf-library" -> "导入 PDF · LOCAL IMPORT";
            default -> "LESSWRONG READER";
        };
    }

    private void appendText(LinearLayout container, String content, int size, int color, Typeface font,
                            int topMargin, int bottomMargin) {
        if (blank(content)) return;
        TextView label = new TextView(getContext());
        label.setText(content);
        label.setTypeface(font);
        label.setTextSize(size);
        label.setTextColor(color);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
        params.topMargin = dp(topMargin);
        params.bottomMargin = dp(bottomMargin);
        container.addView(label, params);
    }

    private int dp(float value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private int color(int resource) {
        return (palette == null ? getContext() : palette).getColor(resource);
    }

    private static void setText(TextView view, String text) {
        view.setText(text);
        view.setVisibility(blank(text) ? GONE : VISIBLE);
    }

    private static boolean blank(String text) {
        return text.trim().isEmpty();
    }

    private GradientDrawable outline(int fill, int line) {
        GradientDrawable background = new GradientDrawable();
        background.setColor(fill);
        background.setStroke(dp(1), line);
        return background;
    }

    private Typeface loadFont(String path, int weight, Typeface fallback) {
        try {
            return new Typeface.Builder(getContext().getAssets(), path).setWeight(weight).build();
        } catch (RuntimeException absent) {
            return fallback;
        }
    }
}
