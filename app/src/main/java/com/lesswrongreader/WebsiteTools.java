package com.lesswrongreader;

import android.app.Activity;
import android.app.Dialog;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.LayerDrawable;
import android.net.Uri;
import android.os.Build;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.Window;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

import java.text.NumberFormat;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.function.Consumer;

/** Shared site navigation and local Reader actions for the left drawer. */
final class WebsiteTools extends Dialog {
    private final Activity activity;
    private final ReaderChrome theme;
    private final Consumer<String> action;
    private final Consumer<String> visit;
    private final Uri current;
    private final Button account;
    private final Button usage;
    private final Button bookmark;
    private final LinearLayout site;
    private final Map<String, Boolean> expanded = new HashMap<>();
    private final View.OnLayoutChangeListener resize = (view, left, top, right, bottom, oldLeft, oldTop, oldRight, oldBottom) -> {
        if (right - left != oldRight - oldLeft) sizeWindow(right - left);
    };
    private String navigationSnapshot = "";
    private float swipeStartX;
    private float swipeStartY;
    private boolean swipeCandidate;

    WebsiteTools(Activity activity, boolean dark, boolean connected, String currentUrl, boolean canBookmarkArticle,
                 Consumer<String> action, Consumer<String> visit) {
        super(activity, dark ? android.R.style.Theme_Material_Dialog_NoActionBar
                : android.R.style.Theme_Material_Light_Dialog_NoActionBar);
        this.activity = activity;
        this.action = action;
        this.visit = visit;
        current = Uri.parse(currentUrl == null ? "" : currentUrl);
        theme = new ReaderChrome(getContext(), dark);

        ScrollView scroll = new ScrollView(getContext());
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(theme.surface);
        LinearLayout content = column();
        content.setPadding(dp(16), dp(12), dp(16), dp(16));
        scroll.addView(content);

        LinearLayout top = new LinearLayout(getContext());
        top.setGravity(Gravity.CENTER_VERTICAL);
        content.addView(top);
        account = button("", theme.surface, () -> choose("authorize"));
        account.setMinHeight(dp(56));
        account.setPaddingRelative(dp(8), dp(4), dp(8), dp(4));
        account.setCompoundDrawablePadding(dp(8));
        top.addView(account, new LinearLayout.LayoutParams(0, -2, 1));
        ImageButton close = new ImageButton(getContext());
        close.setImageDrawable(theme.icon(R.drawable.reader_close, theme.ink));
        close.setScaleType(ImageView.ScaleType.CENTER);
        close.setPadding(0, 0, 0, 0);
        close.setContentDescription(getContext().getString(R.string.reader_close));
        close.setBackground(theme.control(Color.TRANSPARENT, 8));
        close.setOnClickListener(view -> dismiss());
        top.addView(close, new LinearLayout.LayoutParams(dp(48), dp(48)));
        usage = button("", theme.surface, () -> choose("usage"));
        usage.setPaddingRelative(dp(8), dp(4), dp(8), dp(4));
        usage.setTextColor(theme.muted);
        usage.setMaxLines(2);
        usage.setEllipsize(TextUtils.TruncateAt.END);
        usage.setCompoundDrawablesRelative(null, null, theme.icon(R.drawable.reader_chevron_right, theme.muted), null);
        content.addView(usage, new LinearLayout.LayoutParams(-1, -2));
        setAccount(connected, false, "", "", "", -1);
        rule(content);

        TextView siteTitle = heading(getContext().getString(R.string.reader_site), true);
        siteTitle.setContentDescription(getContext().getString(R.string.reader_site));
        content.addView(siteTitle);
        site = column();
        content.addView(site);
        content.addView(heading(getContext().getString(R.string.reader_tools), false));
        LinearLayout local = column();
        local.setBackground(theme.shape(theme.surface2, 12));
        local.setPadding(dp(4), dp(4), dp(4), dp(4));
        content.addView(local);
        bookmark = canBookmarkArticle ? addTool(local, getContext().getString(R.string.reader_save), "bookmark-article", R.drawable.reader_bookmark) : null;
        addTool(local, getContext().getString(R.string.reader_bookmarks), "bookmarks", R.drawable.reader_star);
        addTool(local, getContext().getString(R.string.reader_history), "history", R.drawable.reader_history);
        addTool(local, getContext().getString(R.string.reader_settings), "settings", R.drawable.reader_settings);
        addTool(local, getContext().getString(R.string.reader_model), "translation-settings", R.drawable.reader_chip);
        addTool(local, getContext().getString(R.string.reader_pdf), "pdf-library", R.drawable.reader_pdf);
        setContentView(scroll);
        setCanceledOnTouchOutside(true);
    }

    @Override protected void onStart() {
        super.onStart();
        Window window = getWindow();
        if (window == null) return;
        window.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        window.setGravity(Gravity.LEFT | Gravity.TOP);
        window.setDimAmount(.32f);
        window.setWindowAnimations(R.style.ReaderDrawerAnimation);
        View owner = activity.getWindow().getDecorView();
        owner.addOnLayoutChangeListener(resize);
        sizeWindow(owner.getWidth());
    }

    @Override protected void onStop() {
        activity.getWindow().getDecorView().removeOnLayoutChangeListener(resize);
        super.onStop();
    }

    @Override public boolean dispatchTouchEvent(MotionEvent event) {
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN -> {
                swipeStartX = event.getX();
                swipeStartY = event.getY();
                swipeCandidate = swipeStartX > dp(24);
            }
            case MotionEvent.ACTION_MOVE -> {
                float horizontal = swipeStartX - event.getX();
                float vertical = Math.abs(swipeStartY - event.getY());
                if (vertical > dp(24) || horizontal < -dp(12)) swipeCandidate = false;
                if (swipeCandidate && horizontal >= dp(56) && horizontal > 2 * vertical) {
                    swipeCandidate = false;
                    MotionEvent cancel = MotionEvent.obtain(event);
                    cancel.setAction(MotionEvent.ACTION_CANCEL);
                    super.dispatchTouchEvent(cancel);
                    cancel.recycle();
                    dismiss();
                    return true;
                }
            }
            case MotionEvent.ACTION_POINTER_DOWN, MotionEvent.ACTION_CANCEL, MotionEvent.ACTION_UP ->
                    swipeCandidate = false;
        }
        return super.dispatchTouchEvent(event);
    }

    private void sizeWindow(int available) {
        if (available <= 0) available = getContext().getResources().getDisplayMetrics().widthPixels;
        Window window = getWindow();
        if (window != null) window.setLayout(Math.min(dp(360), available * 4 / 5), -1);
    }

    void present(JSONObject state) {
        setAccount(state.optBoolean("connected"), state.optBoolean("isPlan"), state.optString("provider"),
                state.optString("name"), state.optString("status"),
                state.has("monthTokens") && !state.isNull("monthTokens") ? state.optLong("monthTokens") : -1);
    }

    private void setAccount(boolean connected, boolean plan, String provider, String name, String status, long tokens) {
        boolean repair = !connected && !status.isEmpty() && !name.trim().isEmpty();
        boolean hasConnection = connected || repair;
        String label = connected ? getContext().getString(R.string.reader_services) : getContext().getString(R.string.reader_connect);
        if (hasConnection) {
            String alias = name.replaceAll("[\\p{Cc}\\p{Cf}]", " ").trim();
            if (alias.contains("@")) alias = alias.replaceAll("([^\\s@])[^\\s@]*@[^\\s@]+", "$1•••");
            String service = plan ? getContext().getString(R.string.reader_plan) : provider.isEmpty() ? getContext().getString(R.string.reader_services) : provider + " API";
            boolean showAlias = !alias.isEmpty() && !alias.equalsIgnoreCase(service)
                    && !alias.equalsIgnoreCase(provider) && !(plan && "ChatGPT 账号".equals(alias));
            label = service + (showAlias ? " · " + alias : "") + (repair ? " · " + getContext().getString(R.string.reader_repair) : "");
        }
        account.setText(label);
        account.setCompoundDrawablesRelative(theme.icon(plan ? R.drawable.reader_users : R.drawable.reader_chip,
                hasConnection ? theme.ink : theme.link), null, theme.icon(R.drawable.reader_chevron_right, theme.muted), null);
        account.setContentDescription(label);
        account.setTextColor(connected ? theme.ink : theme.link);
        account.setMaxLines(2);
        account.setEllipsize(TextUtils.TruncateAt.END);

        usage.setVisibility(hasConnection ? View.VISIBLE : View.GONE);
        String value = tokens > 0 ? getContext().getString(R.string.reader_month) + " · "
                + NumberFormat.getIntegerInstance(Locale.getDefault()).format(tokens) + " Token" : getContext().getString(R.string.reader_usage);
        usage.setText(value);
        usage.setContentDescription(value);
    }

    void setArticleBookmarked(boolean saved) {
        if (bookmark == null) return;
        bookmark.setText(saved ? getContext().getString(R.string.reader_saved) : getContext().getString(R.string.reader_save));
        bookmark.setSelected(saved);
        bookmark.setTypeface(theme.sans(), saved ? Typeface.BOLD : Typeface.NORMAL);
        addRowIcons(bookmark, saved ? R.drawable.reader_bookmark_check : R.drawable.reader_bookmark,
                saved ? theme.link : theme.ink, 0);
    }

    void setNavigation(JSONArray groups) {
        if (groups == null || groups.length() == 0) return;
        String snapshot = groups.toString();
        if (snapshot.equals(navigationSnapshot)) return;
        navigationSnapshot = snapshot;
        View focused = site.findFocus();
        Object restore = focused == null ? null : focused.getTag();
        site.removeAllViews();
        for (int i = 0; i < groups.length(); i++) {
            JSONObject group = groups.optJSONObject(i);
            if (group != null) addSiteGroup(group);
        }
        if (restore != null) {
            View replacement = site.findViewWithTag(restore);
            if (replacement != null && replacement.isShown()) replacement.requestFocus();
        }
    }

    // Keep fetched events and unknown links intact. Resolve cached site IDs in the current locale.
    private String siteLabel(JSONObject group) {
        int resource = switch (group.optString("id")) {
            case "home" -> R.string.reader_home;
            case "posts" -> R.string.reader_posts;
            case "concepts" -> R.string.reader_concepts;
            case "library" -> R.string.reader_library;
            case "events" -> R.string.reader_events;
            case "more" -> R.string.reader_more;
            case "subscribe" -> R.string.reader_subscribe;
            case "highlights" -> R.string.reader_highlights;
            case "best" -> R.string.reader_best;
            case "leaderboard" -> R.string.reader_leaderboard;
            case "about" -> R.string.reader_about;
            case "faq" -> R.string.reader_faq;
            default -> 0;
        };
        if (resource != 0) return getContext().getString(resource);
        return switch (group.optString("id")) {
            case "hpmor" -> "HPMOR";
            case "rationality" -> "Rationality: A–Z";
            case "album" -> "LW the Album";
            default -> group.optString("label");
        };
    }

    private void addSiteGroup(JSONObject group) {
        String label = siteLabel(group);
        if (label.isEmpty()) return;
        String id = group.optString("id", label);
        JSONArray children = group.optJSONArray("children");
        if (children == null || children.length() == 0) {
            if (hasDestination(group)) site.addView(siteLink(group, false));
            return;
        }
        LinearLayout header = new LinearLayout(getContext());
        header.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout links = column();
        site.addView(header);
        site.addView(links);
        boolean containsCurrent = false;
        for (int i = 0; i < children.length(); i++) {
            JSONObject child = children.optJSONObject(i);
            if (child == null || !hasDestination(child) || child.optString("label").isEmpty()) continue;
            Button childLink = siteLink(child, true);
            links.addView(childLink);
            containsCurrent |= childLink.isSelected();
        }
        if (hasDestination(group)) {
            header.addView(siteLink(group, false), new LinearLayout.LayoutParams(0, -2, 1));
        }
        boolean separateArrow = header.getChildCount() > 0;
        if (links.getChildCount() == 0) return;
        Button toggle = button(separateArrow ? "" : label, theme.surface, null);
        toggle.setTag("expand:" + id);
        if (separateArrow) {
            toggle.setGravity(Gravity.CENTER);
            toggle.setPaddingRelative(dp(12), 0, dp(12), 0);
        }
        header.addView(toggle, new LinearLayout.LayoutParams(separateArrow ? dp(48) : -1, -2));
        boolean initial = expanded.getOrDefault(id, containsCurrent);
        Runnable redraw = () -> {
            boolean open = expanded.getOrDefault(id, initial);
            links.setVisibility(open ? View.VISIBLE : View.GONE);
            int indicator = open ? R.drawable.reader_chevron_up : R.drawable.reader_chevron_down;
            if (separateArrow) {
                toggle.setCompoundDrawablesRelative(theme.icon(indicator, theme.muted), null, null, null);
            } else {
                addRowIcons(toggle, siteIcon(id), theme.ink, indicator);
            }
            toggle.setContentDescription((open ? getContext().getString(R.string.reader_collapse) : getContext().getString(R.string.reader_expand)) + " " + label);
        };
        toggle.setOnClickListener(view -> {
            expanded.put(id, links.getVisibility() != View.VISIBLE);
            redraw.run();
        });
        redraw.run();
    }

    private boolean hasDestination(JSONObject item) {
        return !item.optString("url").isEmpty() || !item.optString("action").isEmpty();
    }

    private Button siteLink(JSONObject item, boolean child) {
        String label = siteLabel(item);
        String url = item.optString("url");
        String command = item.optString("action");
        boolean selected = !url.isEmpty() && isCurrent(Uri.parse(url));
        Button link = button(label, selected ? theme.current : theme.surface, () -> {
            if (!command.isEmpty()) choose(command);
            else {
                dismiss();
                visit.accept(url);
            }
        });
        link.setTag("link:" + (url.isEmpty() ? command : url));
        link.setPaddingRelative(dp(child ? 36 : 8), dp(8), dp(8), dp(8));
        if (!child) addRowIcons(link, siteIcon(item.optString("id")), theme.ink, 0);
        link.setSelected(selected);
        if (selected) {
            LayerDrawable background = new LayerDrawable(new Drawable[] {
                    theme.control(theme.current, 6), new ColorDrawable(theme.link)
            });
            background.setLayerWidth(1, dp(2));
            background.setLayerHeight(1, dp(24));
            background.setLayerGravity(1, Gravity.CENTER_VERTICAL | Gravity.START);
            link.setBackground(background);
            link.setTextColor(theme.link);
            link.setTypeface(theme.sans(), Typeface.BOLD);
            link.setContentDescription(label);
        }
        return link;
    }

    private boolean isCurrent(Uri url) {
        if (url.getHost() == null || current.getHost() == null) return false;
        if (!url.getHost().replaceFirst("(?i)^www\\.", "").equalsIgnoreCase(
                current.getHost().replaceFirst("(?i)^www\\.", ""))) return false;
        if (!TextUtils.equals(path(url), path(current))) return false;
        return (url.getEncodedQuery() == null || TextUtils.equals(url.getEncodedQuery(), current.getEncodedQuery()))
                && (url.getEncodedFragment() == null || TextUtils.equals(url.getEncodedFragment(), current.getEncodedFragment()));
    }

    private String path(Uri url) {
        String path = url.getEncodedPath();
        return path == null ? "" : path.replaceFirst("/+$", "");
    }

    private int siteIcon(String id) {
        return switch (id) {
            case "home" -> R.drawable.reader_home;
            case "posts" -> R.drawable.reader_pdf;
            case "concepts" -> R.drawable.reader_book_open;
            case "library" -> R.drawable.reader_library;
            case "events" -> R.drawable.reader_users;
            case "more" -> R.drawable.reader_grid;
            default -> R.drawable.reader_chevron_right;
        };
    }

    private Button addTool(LinearLayout group, String label, String command, int icon) {
        Button item = button(label, Color.TRANSPARENT, () -> choose(command));
        addRowIcons(item, icon, theme.ink, R.drawable.reader_chevron_right);
        group.addView(item, new LinearLayout.LayoutParams(-1, -2));
        return item;
    }

    private void addRowIcons(Button item, int icon, int color, int trailing) {
        item.setCompoundDrawablesRelative(theme.icon(icon, color), null,
                trailing == 0 ? null : theme.icon(trailing, theme.muted), null);
        item.setCompoundDrawablePadding(dp(12));
    }

    private Button button(String text, int background, Runnable click) {
        Button item = theme.row(text, background, theme.ink, 48);
        if (click != null) item.setOnClickListener(view -> click.run());
        return item;
    }

    private TextView heading(String title, boolean editorial) {
        TextView heading = new TextView(getContext());
        heading.setText(title);
        heading.setGravity(Gravity.CENTER_VERTICAL);
        heading.setTextColor(editorial ? theme.ink : theme.muted);
        heading.setTextSize(editorial ? 18 : 14);
        heading.setTypeface(editorial ? theme.serif() : Typeface.create(theme.sans(), Typeface.BOLD));
        heading.setMinHeight(dp(40));
        heading.setPaddingRelative(dp(4), 0, dp(4), 0);
        if (Build.VERSION.SDK_INT >= 28) heading.setAccessibilityHeading(true);
        return heading;
    }

    private LinearLayout column() {
        LinearLayout layout = new LinearLayout(getContext());
        layout.setOrientation(LinearLayout.VERTICAL);
        return layout;
    }

    private void rule(LinearLayout content) {
        View line = new View(getContext());
        line.setBackgroundColor(theme.divider);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, dp(1));
        params.setMargins(0, dp(6), 0, dp(3));
        content.addView(line, params);
    }

    private void choose(String command) {
        dismiss();
        action.accept(command);
    }

    private int dp(float value) {
        return Math.round(value * getContext().getResources().getDisplayMetrics().density);
    }
}
