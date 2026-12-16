package com.lesswrongreader;

import android.app.Activity;
import android.app.Dialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.graphics.drawable.StateListDrawable;
import android.os.Build;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.view.inputmethod.InputMethodManager;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.concurrent.Executor;

final class TranslationServiceDialog {
    private final Activity activity;
    private final TranslationConnections connections;
    private final Executor executor;
    private final ReaderChrome theme;
    private final boolean resume;
    private final boolean dark;
    private final Runnable changed, ready, authorize, disconnect, cancel;
    private final Dialog panel;
    private final LinearLayout surface;
    private final View owner;
    private final View.OnLayoutChangeListener resize = (view, left, top, right, bottom, oldLeft, oldTop, oldRight, oldBottom) -> {
        if (right - left != oldRight - oldLeft) resizeWindow();
    };

    private LinearLayout body;
    private Runnable back;
    private EditText password;
    private boolean saving;
    private long screen;

    static void show(Activity activity, TranslationConnections connections, Executor executor, boolean resume,
                     boolean dark, Runnable changed, Runnable ready, Runnable authorizeChatGpt,
                     Runnable disconnectChatGpt, Runnable canceled) {
        TranslationServiceDialog page = new TranslationServiceDialog(activity, connections, executor, resume, dark,
                changed, ready, authorizeChatGpt, disconnectChatGpt, canceled);
        page.menu();
        page.panel.show();
        page.resizeWindow();
        page.owner.addOnLayoutChangeListener(page.resize);
    }

    private TranslationServiceDialog(Activity activity, TranslationConnections connections, Executor executor,
                                     boolean resume, boolean dark, Runnable changed, Runnable ready,
                                     Runnable authorize, Runnable disconnect, Runnable cancel) {
        this.activity = activity;
        this.connections = connections;
        this.executor = executor;
        this.resume = resume;
        this.dark = dark;
        this.changed = changed;
        this.ready = ready;
        this.authorize = authorize;
        this.disconnect = disconnect;
        this.cancel = cancel;
        theme = new ReaderChrome(activity, dark);
        owner = activity.getWindow().getDecorView();
        panel = new Dialog(activity, dark ? android.R.style.Theme_Material_Dialog_NoActionBar
                : android.R.style.Theme_Material_Light_Dialog_NoActionBar) {
            @Override public void onBackPressed() { goBack(); }
        };
        surface = column();
        surface.setBackgroundColor(theme.surface);
        panel.setContentView(surface);
        panel.setCanceledOnTouchOutside(true);
        panel.setOnCancelListener(ignored -> cancel.run());
        panel.setOnDismissListener(ignored -> {
            owner.removeOnLayoutChangeListener(resize);
            clearPassword();
        });
        Window window = panel.getWindow();
        if (window != null) {
            window.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            window.setGravity(Gravity.LEFT | Gravity.TOP);
            window.setDimAmount(.32f);
            window.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
            window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE
                    | WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN);
        }
    }

    private void resizeWindow() {
        Window window = panel.getWindow();
        if (window == null) return;
        int available = owner.getWidth();
        if (available <= 0) available = activity.getResources().getDisplayMetrics().widthPixels;
        window.setLayout(available <= theme.dp(600) ? available : theme.dp(440), -1);
    }

    private void page(String title, String detail, Runnable returnAction, boolean secure) {
        screen++;
        clearPassword();
        back = returnAction;
        surface.removeAllViews();
        Window window = panel.getWindow();
        if (window != null) {
            if (secure) window.addFlags(WindowManager.LayoutParams.FLAG_SECURE);
            else window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE);
        }
        LinearLayout heading = new LinearLayout(activity);
        heading.setGravity(Gravity.CENTER_VERTICAL);
        heading.setMinimumHeight(theme.dp(64));
        heading.setPaddingRelative(theme.dp(returnAction == null ? 20 : 8), 0, theme.dp(8), 0);
        if (returnAction != null) heading.addView(icon(R.drawable.reader_chevron_left, activity.getString(R.string.reader_back), this::goBack));
        TextView name = text(title, 22, theme.ink);
        name.setTypeface(theme.sans(), Typeface.BOLD);
        if (Build.VERSION.SDK_INT >= 28) name.setAccessibilityHeading(true);
        heading.addView(name, new LinearLayout.LayoutParams(0, -2, 1));
        heading.addView(icon(R.drawable.reader_close, activity.getString(R.string.reader_close), this::close));
        surface.addView(heading);
        divider(surface);
        ScrollView scroll = new ScrollView(activity);
        body = column();
        body.setPaddingRelative(theme.dp(20), theme.dp(12), theme.dp(20), theme.dp(20));
        scroll.addView(body);
        surface.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
        if (!detail.trim().isEmpty()) message(detail);
    }

    private void goBack() {
        if (saving) return;
        if (back != null) back.run();
        else close();
    }

    private void close() {
        if (saving) return;
        panel.dismiss();
        cancel.run();
    }

    private void launchAuthorization() {
        panel.dismiss();
        authorize.run();
    }

    private void menu() {
        ArrayList<JSONObject> saved = new ArrayList<>();
        JSONArray available = connections.connections();
        for (int index = 0; index < available.length(); index++) {
            JSONObject item = available.optJSONObject(index);
            if (item == null || (TranslationConnections.PLAN.equals(item.optString("id"))
                    && !item.optBoolean("connected"))) continue;
            saved.add(item);
        }
        if (saved.isEmpty()) {
            providers(null);
            return;
        }
        page(activity.getString(R.string.reader_services), resume ? activity.getString(R.string.reader_choose_service) : "", null, false);
        for (JSONObject item : saved) {
            if (!item.optBoolean("selected")) continue;
            section(activity.getString(R.string.reader_active));
            connectionRow(item, true);
        }
        boolean otherHeading = false;
        for (JSONObject item : saved) {
            if (item.optBoolean("selected")) continue;
            if (!otherHeading) section(activity.getString(R.string.reader_others));
            otherHeading = true;
            connectionRow(item, false);
        }
        row(activity.getString(R.string.reader_add), () -> providers(this::menu));
    }

    private String connectionLabel(JSONObject item) {
        return TranslationConnections.PLAN.equals(item.optString("id"))
                ? activity.getString(R.string.reader_plan) : item.optString("label");
    }

    private String connectionError(ChatGptClient.RequestException failure) {
        return switch (failure.code) {
            case "quota" -> activity.getString(R.string.reader_quota);
            case "invalid_key" -> activity.getString(R.string.reader_bad_key);
            case "network", "endpoint_unavailable" -> activity.getString(R.string.reader_network);
            case "model_unavailable" -> activity.getString(R.string.reader_model_unavailable);
            default -> failure.getMessage();
        };
    }

    private void connectionRow(JSONObject item, boolean active) {
        String label = connectionLabel(item);
        boolean usable = item.optBoolean("connected");
        String description = usable ? (active ? activity.getString(R.string.reader_selected) : activity.getString(R.string.reader_available)) : activity.getString(R.string.reader_repair);
        if (!item.optBoolean("persistent")) description += " · " + activity.getString(R.string.reader_session);
        LinearLayout line = new LinearLayout(activity);
        line.setGravity(Gravity.CENTER_VERTICAL);
        if (active) line.setBackground(theme.shape(theme.current, 10));
        if (active && usable && !resume) {
            TextView selected = text("✓  " + label + "\n" + description, 14, theme.ink);
            selected.setPaddingRelative(theme.dp(12), theme.dp(8), theme.dp(8), theme.dp(8));
            selected.setMinHeight(theme.dp(56));
            line.addView(selected, new LinearLayout.LayoutParams(0, -2, 1));
        } else {
            Button connect = theme.row(label + "\n" + description, Color.TRANSPARENT, theme.ink, 56);
            connect.setOnClickListener(view -> {
                if (usable) switchConnection(item);
                else manage(item);
            });
            line.addView(connect, new LinearLayout.LayoutParams(0, -2, 1));
        }
        line.addView(button(activity.getString(R.string.reader_manage), false, () -> manage(item)), new LinearLayout.LayoutParams(-2, -2));
        body.addView(line);
        divider(body);
    }

    private void switchConnection(JSONObject item) {
        boolean selected = item.optBoolean("selected");
        String label = connectionLabel(item);
        boolean plan = TranslationConnections.PLAN.equals(item.optString("id"));
        page(activity.getString(R.string.reader_switch), label, this::menu, false);
        message(plan ? activity.getString(R.string.reader_plan_cost) : activity.getString(R.string.reader_api_cost) + "\n" + item.optString("endpoint"));
        footer(null, null, resume ? activity.getString(R.string.reader_confirm) : activity.getString(R.string.reader_activate),
                () -> activate(item.optString("id"), selected));
    }

    private void providers(Runnable returnAction) {
        page(activity.getString(R.string.reader_connect), resume ? activity.getString(R.string.reader_choose_service) : "", returnAction, false);
        section(activity.getString(R.string.reader_authorization));
        row(activity.getString(R.string.reader_use_plan) + "\n" + activity.getString(R.string.reader_plan_cost), this::launchAuthorization);
        row(activity.getString(R.string.reader_eligibility), () -> eligibility(returnAction));
        section(activity.getString(R.string.reader_use_key));
        message(activity.getString(R.string.reader_api_cost));
        Runnable returnToProviders = () -> providers(returnAction);
        row("OpenAI\n" + activity.getString(R.string.reader_openai_cost),
                () -> editor(TranslationApi.Provider.OPENAI, null, returnToProviders));
        row("Gemini", () -> editor(TranslationApi.Provider.GEMINI, null, returnToProviders));
        row("Claude", () -> editor(TranslationApi.Provider.CLAUDE, null, returnToProviders));
        row("DeepSeek", () -> editor(TranslationApi.Provider.DEEPSEEK, null, returnToProviders));
        row("Kimi", () -> regions(false, returnToProviders));
        row("GLM", () -> regions(true, returnToProviders));
        divider(body);
        row(activity.getString(R.string.reader_compatible), () -> editor(TranslationApi.Provider.CUSTOM, null, returnToProviders));
    }

    private void eligibility(Runnable returnAction) {
        Runnable returnToProviders = () -> providers(returnAction);
        page(activity.getString(R.string.reader_eligibility), activity.getString(R.string.reader_oauth_hint),
                returnToProviders, false);
        row("Gemini API", () -> editor(TranslationApi.Provider.GEMINI, null, returnToProviders));
        row("Claude API", () -> editor(TranslationApi.Provider.CLAUDE, null, returnToProviders));
    }

    private void regions(boolean glm, Runnable returnAction) {
        page(glm ? "GLM" : "Kimi", activity.getString(R.string.reader_region), returnAction, false);
        TranslationApi.Provider local = glm ? TranslationApi.Provider.GLM_CN : TranslationApi.Provider.KIMI_CN;
        TranslationApi.Provider international = glm ? TranslationApi.Provider.GLM_GLOBAL : TranslationApi.Provider.KIMI_GLOBAL;
        Runnable returnToRegions = () -> regions(glm, returnAction);
        row(local.label + "\n" + local.endpoint, () -> editor(local, null, returnToRegions));
        row(international.label + "\n" + international.endpoint, () -> editor(international, null, returnToRegions));
    }

    private void manage(JSONObject item) {
        String id = item.optString("id");
        String name = connectionLabel(item);
        boolean plan = TranslationConnections.PLAN.equals(id);
        page(name, plan ? activity.getString(R.string.reader_plan_cost) : activity.getString(R.string.reader_recipient) + "\n" + item.optString("endpoint"), this::menu, false);
        if (plan) {
            row(activity.getString(R.string.reader_repair), this::launchAuthorization);
            row(activity.getString(R.string.reader_disconnect), () -> confirmRemoval(item, true));
        } else {
            TranslationApi.Provider provider = TranslationApi.Provider.valueOf(item.optString("provider"));
            message(item.optBoolean("persistent") ? activity.getString(R.string.reader_encrypted) : activity.getString(R.string.reader_session));
            row(activity.getString(R.string.reader_change_key), () -> editor(provider, item, () -> manage(item)));
            row(activity.getString(R.string.reader_remove), () -> confirmRemoval(item, false));
        }
    }

    private void confirmRemoval(JSONObject item, boolean plan) {
        String title = activity.getString(plan ? R.string.reader_disconnect : R.string.reader_remove);
        page(title, connectionLabel(item), () -> manage(item), false);
        message(activity.getString(R.string.reader_remove_note));
        footer(activity.getString(android.R.string.cancel), () -> manage(item), plan ? activity.getString(R.string.reader_disconnect) : activity.getString(R.string.reader_remove), () -> {
            if (plan) {
                panel.dismiss();
                disconnect.run();
                return;
            }
            try {
                connections.remove(item.optString("id"));
                if (item.optBoolean("selected")) changed.run();
                menu();
            } catch (ChatGptClient.RequestException failure) {
                message(connectionError(failure));
            }
        });
    }

    private void activate(String id, boolean selected) {
        try {
            connections.select(id);
            if (!selected) changed.run();
            panel.dismiss();
            if (resume) ready.run();
            else cancel.run();
        } catch (ChatGptClient.RequestException failure) {
            message(connectionError(failure));
        }
    }

    private void editor(TranslationApi.Provider provider, JSONObject previous, Runnable returnAction) {
        String previousId = previous == null ? "" : previous.optString("id");
        page(provider == TranslationApi.Provider.CUSTOM ? activity.getString(R.string.reader_compatible) : provider.label + " API",
                provider == TranslationApi.Provider.CUSTOM ? activity.getString(R.string.reader_https)
                        : activity.getString(R.string.reader_recipient) + "\n" + provider.endpoint, returnAction, true);
        if (!previousId.isEmpty()) message(activity.getString(R.string.reader_key_change_note));
        EditText endpoint = provider == TranslationApi.Provider.CUSTOM
                ? field(body, "HTTPS API URL", previous == null ? "" : previous.optString("endpoint"), false) : null;
        if (endpoint != null) endpoint.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI);
        EditText secret = field(body, activity.getString(R.string.reader_key), "", true);
        password = secret;
        row(activity.getString(R.string.reader_paste), () -> {
            ClipboardManager manager = activity.getSystemService(ClipboardManager.class);
            ClipData data = manager == null ? null : manager.getPrimaryClip();
            if (data == null || data.getItemCount() == 0 || data.getItemAt(0).getText() == null) {
                secret.setError(activity.getString(R.string.reader_empty_clip));
                return;
            }
            secret.setText(data.getItemAt(0).getText());
            secret.setSelection(secret.length());
        });
        CheckBox remember = new CheckBox(activity);
        remember.setMinHeight(theme.dp(48));
        remember.setText(activity.getString(R.string.reader_remember));
        remember.setTextColor(theme.ink);
        remember.setButtonTintList(ColorStateList.valueOf(theme.link));
        remember.setChecked(previous != null && previous.optBoolean("persistent"));
        body.addView(remember);
        TextView storage = bodyText(remember.isChecked() ? activity.getString(R.string.reader_encrypted)
                : activity.getString(R.string.reader_session));
        body.addView(storage);
        remember.setOnCheckedChangeListener((view, checked) -> storage.setText(checked
                ? activity.getString(R.string.reader_encrypted) : activity.getString(R.string.reader_session)));
        LinearLayout more = column();
        more.setVisibility(View.GONE);
        row(activity.getString(R.string.reader_advanced), () -> more.setVisibility(more.getVisibility() == View.VISIBLE ? View.GONE : View.VISIBLE));
        body.addView(more);
        EditText name = field(more, activity.getString(R.string.reader_alias), previous == null ? "" : previous.optString("label"), false);
        boolean manual = provider == TranslationApi.Provider.GLM_CN || provider == TranslationApi.Provider.GLM_GLOBAL
                || provider == TranslationApi.Provider.CUSTOM;
        EditText model = manual ? field(more, activity.getString(R.string.reader_model_id),
                previous == null ? "" : previous.optString("manualModel"), false) : null;
        TextView status = bodyText("");
        status.setTextColor(theme.link);
        status.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        body.addView(status);
        long revision = screen;
        Button submit = footer(activity.getString(R.string.reader_back), returnAction, activity.getString(R.string.reader_check), null);
        submit.setOnClickListener(view -> {
            String key = secret.getText().toString().trim();
            if (key.isEmpty()) { secret.setError(activity.getString(R.string.reader_bad_key)); secret.requestFocus(); return; }
            String host = endpoint == null ? provider.endpoint : endpoint.getText().toString().trim();
            try { TranslationApi.endpoint(provider, host); }
            catch (ChatGptClient.RequestException failure) {
                if (endpoint != null) { endpoint.setError(activity.getString(R.string.reader_https)); endpoint.requestFocus(); }
                return;
            }
            String alias = name.getText().toString().trim();
            String modelId = model == null ? "" : model.getText().toString().trim();
            boolean persist = remember.isChecked();
            hideKeyboard(secret);
            submit.setEnabled(false);
            status.setText(activity.getString(R.string.reader_load_models));
            Runnable resumeForm = () -> {
                submit.setEnabled(true);
                status.setText(activity.getString(R.string.reader_recheck));
            };
            executor.execute(() -> {
                try {
                    TranslationConnections.PreparedApi draft = connections.prepareApi(previousId, provider, host,
                            key, alias, modelId, persist);
                    activity.runOnUiThread(() -> {
                        if (!current(revision)) return;
                        if (!key.equals(secret.getText().toString().trim())
                                || !alias.equals(name.getText().toString().trim())
                                || (entryChanged(endpoint, host) || entryChanged(model, modelId))
                                || persist != remember.isChecked()) {
                            resumeForm.run();
                            return;
                        }
                        review(draft, previous, returnAction);
                    });
                } catch (ChatGptClient.RequestException failure) {
                    activity.runOnUiThread(() -> {
                        if (!current(revision)) return;
                        if (!key.equals(secret.getText().toString().trim()) || entryChanged(endpoint, host)) {
                            resumeForm.run();
                            return;
                        }
                        submit.setEnabled(true);
                        status.setText(connectionError(failure));
                        if ("invalid_key".equals(failure.code)) secret.setError(connectionError(failure));
                        if (model != null && "model_unavailable".equals(failure.code)) more.setVisibility(View.VISIBLE);
                    });
                }
            });
        });
    }

    private static boolean entryChanged(EditText edit, String expected) {
        return edit != null && !expected.equals(edit.getText().toString().trim());
    }

    private void review(TranslationConnections.PreparedApi draft, JSONObject previous, Runnable returnAction) {
        page(activity.getString(R.string.reader_review), draft.label(), returnAction, true);
        message(activity.getString(R.string.reader_recipient) + "\n" + draft.endpoint());
        message(activity.getString(R.string.reader_api_cost));
        message(draft.persistent() ? activity.getString(R.string.reader_encrypted) : activity.getString(R.string.reader_session));
        message(activity.getString(R.string.reader_model_check));
        TextView status = bodyText("");
        status.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        body.addView(status);
        Runnable saveOnly = () -> save(draft, previous, false, status);
        footer(previous == null ? activity.getString(R.string.reader_add_only) : activity.getString(R.string.reader_save_only), saveOnly,
                resume ? activity.getString(R.string.reader_confirm) : activity.getString(R.string.reader_activate), () -> save(draft, previous, true, status));
    }

    private void save(TranslationConnections.PreparedApi draft, JSONObject previous, boolean use, TextView status) {
        if (saving) return;
        saving = true;
        panel.setCancelable(false);
        status.setText(activity.getString(R.string.reader_saving));
        long revision = screen;
        executor.execute(() -> {
            try {
                connections.saveApi(draft);
                activity.runOnUiThread(() -> {
                    if (!current(revision)) return;
                    saving = false;
                    panel.setCancelable(true);
                    boolean wasActive = previous != null && previous.optBoolean("selected")
                            && draft.id().equals(previous.optString("id"));
                    if (wasActive) changed.run();
                    if (use) activate(draft.id(), wasActive);
                    else menu();
                });
            } catch (ChatGptClient.RequestException failure) {
                activity.runOnUiThread(() -> {
                    if (!current(revision)) return;
                    saving = false;
                    panel.setCancelable(true);
                    status.setText(connectionError(failure));
                });
            }
        });
    }

    private boolean current(long revision) {
        return panel.isShowing() && revision == screen && !activity.isFinishing() && !activity.isDestroyed();
    }

    private void hideKeyboard(View field) {
        InputMethodManager input = activity.getSystemService(InputMethodManager.class);
        if (input != null) input.hideSoftInputFromWindow(field.getWindowToken(), 0);
    }

    private void clearPassword() {
        if (password == null) return;
        hideKeyboard(password);
        password.setText("");
        password = null;
    }

    private EditText field(LinearLayout parent, String title, String value, boolean sensitive) {
        TextView label = text(title, 14, theme.ink);
        label.setPaddingRelative(0, theme.dp(8), 0, 0);
        EditText edit = new EditText(activity);
        edit.setId(View.generateViewId());
        label.setLabelFor(edit.getId());
        edit.setTextColor(theme.ink);
        edit.setHintTextColor(theme.muted);
        edit.setMinHeight(theme.dp(48));
        edit.setSingleLine(true);
        edit.setInputType(InputType.TYPE_CLASS_TEXT | (sensitive
                ? InputType.TYPE_TEXT_VARIATION_PASSWORD | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS : 0));
        edit.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO);
        if (sensitive) edit.setSaveEnabled(false);
        edit.setHint(title);
        edit.setText(value);
        parent.addView(label);
        parent.addView(edit);
        return edit;
    }

    private LinearLayout column() {
        LinearLayout column = new LinearLayout(activity);
        column.setOrientation(LinearLayout.VERTICAL);
        return column;
    }

    private TextView text(String content, int size, int color) {
        TextView text = new TextView(activity);
        text.setText(content);
        text.setTextSize(size);
        text.setTextColor(color);
        text.setTypeface(theme.sans());
        return text;
    }

    private TextView bodyText(String content) {
        TextView label = text(content, 14, theme.muted);
        label.setPaddingRelative(0, theme.dp(5), 0, theme.dp(7));
        return label;
    }

    private void message(String content) { body.addView(bodyText(content)); }

    private void section(String title) {
        TextView label = text(title, 14, theme.ink);
        label.setTypeface(theme.sans(), Typeface.BOLD);
        if (Build.VERSION.SDK_INT >= 28) label.setAccessibilityHeading(true);
        label.setPaddingRelative(0, theme.dp(12), 0, theme.dp(4));
        body.addView(label);
    }

    private void divider(LinearLayout target) {
        View line = new View(activity);
        line.setBackgroundColor(theme.divider);
        target.addView(line, new LinearLayout.LayoutParams(-1, theme.dp(1)));
    }

    private ImageButton icon(int icon, String label, Runnable action) {
        ImageButton item = new ImageButton(activity);
        item.setImageDrawable(theme.icon(icon, theme.ink));
        item.setContentDescription(label);
        item.setBackground(theme.control(Color.TRANSPARENT, 10));
        item.setLayoutParams(new LinearLayout.LayoutParams(theme.dp(48), theme.dp(48)));
        item.setPadding(0, 0, 0, 0);
        item.setOnClickListener(view -> action.run());
        return item;
    }

    private Button button(String label, boolean primary, Runnable action) {
        Button button = theme.row(label, primary ? theme.primary : theme.surface2,
                primary ? theme.onPrimary : theme.ink, 48);
        if (primary && dark) {
            GradientDrawable normal = theme.shape(theme.primary, 10);
            normal.setStroke(theme.dp(1), theme.link);
            GradientDrawable focused = theme.shape(theme.primary, 10);
            focused.setStroke(theme.dp(2), theme.link);
            StateListDrawable states = new StateListDrawable();
            states.addState(new int[]{android.R.attr.state_focused}, focused);
            states.addState(new int[0], normal);
            button.setBackground(new RippleDrawable(ColorStateList.valueOf(theme.ripple), states, null));
        }
        button.setGravity(Gravity.CENTER);
        if (action != null) button.setOnClickListener(view -> action.run());
        return button;
    }

    private void row(String label, Runnable action) {
        Button item = theme.row(label, Color.TRANSPARENT, theme.ink, 52);
        item.setOnClickListener(view -> action.run());
        body.addView(item);
        divider(body);
    }

    private Button footer(String secondary, Runnable alternate, String primary, Runnable action) {
        divider(surface);
        LinearLayout actions = new LinearLayout(activity);
        actions.setPaddingRelative(theme.dp(20), theme.dp(8), theme.dp(20), theme.dp(8));
        if (secondary != null) {
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(0, -2, 1);
            params.setMarginEnd(theme.dp(8));
            actions.addView(button(secondary, false, alternate), params);
        }
        Button submit = button(primary, true, action);
        actions.addView(submit, new LinearLayout.LayoutParams(0, -2, 1));
        surface.addView(actions);
        return submit;
    }
}
