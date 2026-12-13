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
        if (returnAction != null) heading.addView(icon(R.drawable.reader_chevron_left, "返回上一级", this::goBack));
        TextView name = text(title, 22, theme.ink);
        name.setTypeface(theme.sans(), Typeface.BOLD);
        if (Build.VERSION.SDK_INT >= 28) name.setAccessibilityHeading(true);
        heading.addView(name, new LinearLayout.LayoutParams(0, -2, 1));
        heading.addView(icon(R.drawable.reader_close, "关闭翻译服务", this::close));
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
        page("翻译服务", resume ? "选择连接后继续翻译本页。" : "", null, false);
        for (JSONObject item : saved) {
            if (!item.optBoolean("selected")) continue;
            section("使用中");
            connectionRow(item, true);
        }
        boolean otherHeading = false;
        for (JSONObject item : saved) {
            if (item.optBoolean("selected")) continue;
            if (!otherHeading) section("其他连接");
            otherHeading = true;
            connectionRow(item, false);
        }
        row("添加连接", () -> providers(this::menu));
    }

    private void connectionRow(JSONObject item, boolean active) {
        String label = item.optString("label");
        boolean usable = item.optBoolean("connected");
        String description = usable ? (active ? "已选中" : "可切换") : "需修复";
        if (!item.optBoolean("persistent")) description += " · 仅本次使用";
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
        line.addView(button("管理", false, () -> manage(item)), new LinearLayout.LayoutParams(-2, -2));
        body.addView(line);
        divider(body);
    }

    private void switchConnection(JSONObject item) {
        boolean selected = item.optBoolean("selected");
        String label = item.optString("label");
        boolean plan = TranslationConnections.PLAN.equals(item.optString("id"));
        page("切换翻译服务", label, this::menu, false);
        message(plan ? "使用 ChatGPT 套餐额度。" : "按所选 API 项目计费。接收方为 " + item.optString("endpoint"));
        footer(null, null, resume ? "确认并翻译" : "切换到此连接",
                () -> activate(item.optString("id"), selected));
    }

    private void providers(Runnable returnAction) {
        page("连接翻译服务", resume ? "连接后继续翻译本页。" : "", returnAction, false);
        section("账号授权");
        row("使用 ChatGPT 套餐\n前往官方授权，使用套餐额度", this::launchAuthorization);
        row("Gemini 项目与 Claude 组织授权说明", () -> eligibility(returnAction));
        section("使用 API 密钥");
        message("无需账号登录，按所选 API 项目计费。");
        Runnable returnToProviders = () -> providers(returnAction);
        row("OpenAI\nAPI 单独计费，与 ChatGPT 套餐分开",
                () -> editor(TranslationApi.Provider.OPENAI, null, returnToProviders));
        row("Gemini", () -> editor(TranslationApi.Provider.GEMINI, null, returnToProviders));
        row("Claude", () -> editor(TranslationApi.Provider.CLAUDE, null, returnToProviders));
        row("DeepSeek", () -> editor(TranslationApi.Provider.DEEPSEEK, null, returnToProviders));
        row("Kimi", () -> regions(false, returnToProviders));
        row("GLM", () -> regions(true, returnToProviders));
        divider(body);
        row("OpenAI 兼容接口", () -> editor(TranslationApi.Provider.CUSTOM, null, returnToProviders));
    }

    private void eligibility(Runnable returnAction) {
        Runnable returnToProviders = () -> providers(returnAction);
        page("账号授权条件", "当前版本可用 API 密钥连接 Gemini 和 Claude。", returnToProviders, false);
        section("Gemini 项目授权");
        message("需要注册的 OAuth 客户端、项目权限和可用额度。");
        row("使用 Gemini API 密钥", () -> editor(TranslationApi.Provider.GEMINI, null, returnToProviders));
        section("Claude 组织授权");
        message("需要注册的 Claude Platform 应用、后端与符合条件的 API 组织。");
        row("使用 Claude API 密钥", () -> editor(TranslationApi.Provider.CLAUDE, null, returnToProviders));
    }

    private void regions(boolean glm, Runnable returnAction) {
        page(glm ? "选择 GLM 站点" : "选择 Kimi 站点",
                "使用和接收站点对应的 API 密钥。更换站点会清空表单中的密钥。", returnAction, false);
        TranslationApi.Provider local = glm ? TranslationApi.Provider.GLM_CN : TranslationApi.Provider.KIMI_CN;
        TranslationApi.Provider international = glm ? TranslationApi.Provider.GLM_GLOBAL : TranslationApi.Provider.KIMI_GLOBAL;
        Runnable returnToRegions = () -> regions(glm, returnAction);
        row(local.label + "\n" + local.endpoint, () -> editor(local, null, returnToRegions));
        row(international.label + "\n" + international.endpoint, () -> editor(international, null, returnToRegions));
    }

    private void manage(JSONObject item) {
        String id = item.optString("id");
        String name = item.optString("label");
        boolean plan = TranslationConnections.PLAN.equals(id);
        page(name, plan ? "使用 ChatGPT 套餐额度。" : "接收方  " + item.optString("endpoint"), this::menu, false);
        if (plan) {
            row("重新授权", this::launchAuthorization);
            row("断开套餐", () -> confirmRemoval(item, true));
        } else {
            TranslationApi.Provider provider = TranslationApi.Provider.valueOf(item.optString("provider"));
            message(item.optBoolean("persistent") ? "密钥在这台设备上加密保存。" : "密钥仅在本次运行期间使用。");
            row("更新密钥", () -> editor(provider, item, () -> manage(item)));
            row("移除连接", () -> confirmRemoval(item, false));
        }
    }

    private void confirmRemoval(JSONObject item, boolean plan) {
        String title = plan ? "断开 ChatGPT 套餐？" : "移除 API 连接？";
        page(title, item.optString("label"), () -> manage(item), false);
        message("已完成的译文和本机历史用量仍可查看。移除当前连接时需要另选服务。");
        footer("取消", () -> manage(item), plan ? "断开套餐" : "移除连接", () -> {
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
                message(failure.getMessage());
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
            message(failure.getMessage());
        }
    }

    private void editor(TranslationApi.Provider provider, JSONObject previous, Runnable returnAction) {
        String previousId = previous == null ? "" : previous.optString("id");
        page("连接 " + (provider == TranslationApi.Provider.CUSTOM ? provider.label : provider.label + " API"),
                provider == TranslationApi.Provider.CUSTOM ? "填写服务商提供的 HTTPS API 地址。"
                        : "密钥与翻译请求接收方\n" + provider.endpoint, returnAction, true);
        if (!previousId.isEmpty()) message("更换密钥会生成新连接，原连接会保留。");
        EditText endpoint = provider == TranslationApi.Provider.CUSTOM
                ? field(body, "HTTPS API 地址", previous == null ? "" : previous.optString("endpoint"), false) : null;
        if (endpoint != null) endpoint.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI);
        EditText secret = field(body, "API 密钥", "", true);
        password = secret;
        row("粘贴密钥", () -> {
            ClipboardManager manager = activity.getSystemService(ClipboardManager.class);
            ClipData data = manager == null ? null : manager.getPrimaryClip();
            if (data == null || data.getItemCount() == 0 || data.getItemAt(0).getText() == null) {
                secret.setError("剪贴板中没有文本");
                return;
            }
            secret.setText(data.getItemAt(0).getText());
            secret.setSelection(secret.length());
        });
        CheckBox remember = new CheckBox(activity);
        remember.setMinHeight(theme.dp(48));
        remember.setText("在本机加密保存密钥");
        remember.setTextColor(theme.ink);
        remember.setButtonTintList(ColorStateList.valueOf(theme.link));
        remember.setChecked(previous != null && previous.optBoolean("persistent"));
        body.addView(remember);
        TextView storage = bodyText(remember.isChecked() ? "密钥加密保存在这台设备上。"
                : "仅本次使用，应用进程结束后需重新输入。");
        body.addView(storage);
        remember.setOnCheckedChangeListener((view, checked) -> storage.setText(checked
                ? "密钥加密保存在这台设备上。" : "仅本次使用，应用进程结束后需重新输入。"));
        LinearLayout more = column();
        more.setVisibility(View.GONE);
        row("更多设置", () -> more.setVisibility(more.getVisibility() == View.VISIBLE ? View.GONE : View.VISIBLE));
        body.addView(more);
        EditText name = field(more, "连接名称（可选）", previous == null ? "" : previous.optString("label"), false);
        boolean manual = provider == TranslationApi.Provider.GLM_CN || provider == TranslationApi.Provider.GLM_GLOBAL
                || provider == TranslationApi.Provider.CUSTOM;
        EditText model = manual ? field(more, "模型 ID（目录不可用时填写）",
                previous == null ? "" : previous.optString("manualModel"), false) : null;
        TextView status = bodyText("");
        status.setTextColor(theme.link);
        status.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        body.addView(status);
        long revision = screen;
        Button submit = footer("返回", returnAction, "检查连接", null);
        submit.setOnClickListener(view -> {
            String key = secret.getText().toString().trim();
            if (key.isEmpty()) { secret.setError("请输入密钥"); secret.requestFocus(); return; }
            String host = endpoint == null ? provider.endpoint : endpoint.getText().toString().trim();
            try { TranslationApi.endpoint(provider, host); }
            catch (ChatGptClient.RequestException failure) {
                if (endpoint != null) { endpoint.setError("请输入有效的 HTTPS API 地址"); endpoint.requestFocus(); }
                return;
            }
            String alias = name.getText().toString().trim();
            String modelId = model == null ? "" : model.getText().toString().trim();
            boolean persist = remember.isChecked();
            hideKeyboard(secret);
            submit.setEnabled(false);
            status.setText("正在读取模型列表…");
            Runnable resumeForm = () -> {
                submit.setEnabled(true);
                status.setText("设置已更改，请重新检查。");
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
                        status.setText(failure.getMessage());
                        if ("invalid_key".equals(failure.code)) secret.setError(failure.getMessage());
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
        page("确认 API 连接", draft.label(), returnAction, true);
        message("接收方  " + draft.endpoint());
        message("翻译按所选 API 项目计费。");
        message(draft.persistent() ? "在这台设备上加密保存。" : "仅本次使用。");
        message(draft.hasVerifiedModels() ? "已读取模型列表，实际调用权限以翻译结果为准。"
                : "模型待验证，实际调用权限以翻译结果为准。");
        TextView status = bodyText("");
        status.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        body.addView(status);
        Runnable saveOnly = () -> save(draft, previous, false, status);
        footer(previous == null ? "仅添加" : "仅保存", saveOnly,
                resume ? "确认并翻译" : "设为当前连接", () -> save(draft, previous, true, status));
    }

    private void save(TranslationConnections.PreparedApi draft, JSONObject previous, boolean use, TextView status) {
        if (saving) return;
        saving = true;
        panel.setCancelable(false);
        status.setText("正在保存连接…");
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
                    status.setText(failure.getMessage());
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
