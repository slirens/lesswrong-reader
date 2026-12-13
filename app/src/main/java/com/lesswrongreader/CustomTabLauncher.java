package com.lesswrongreader;

import android.app.Activity;
import android.app.PendingIntent;
import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.view.View;

/** Opens the OpenAI authorization page in the user's default browser's Custom Tab. */
final class CustomTabLauncher {
    private static final String SESSION = "android.support.customtabs.extra.SESSION";
    private static final String SERVICE = "android.support.customtabs.action.CustomTabsService";
    private static final String ACTION_BUTTON = "android.support.customtabs.extra.ACTION_BUTTON_BUNDLE";
    private static final String TINT_ACTION_BUTTON = "android.support.customtabs.extra.TINT_ACTION_BUTTON";
    private static final String CUSTOM_ACTION = "android.support.customtabs.customaction.";
    private static final String TAB_EXTRA = "androidx.browser.customtabs.extra.";
    private static final Uri DEFAULT_BROWSER_PROBE = Uri.parse("https://example.invalid/");

    private CustomTabLauncher() {}

    /** Call from the visible Activity's main thread. Returns false when a Custom Tab is unavailable. */
    static boolean open(Activity activity, Uri uri, long attemptId) {
        if (activity.isFinishing() || activity.isDestroyed() || !isAuthorizationPage(uri)) return false;

        PackageManager packages = activity.getPackageManager();
        ResolveInfo browser = packages.resolveActivity(webIntent(DEFAULT_BROWSER_PROBE),
                PackageManager.MATCH_DEFAULT_ONLY);
        if (browser == null || browser.activityInfo == null) return false;

        String packageName = browser.activityInfo.packageName;
        ResolveInfo tabs = packages.resolveService(new Intent(SERVICE).setPackage(packageName), 0);
        if (tabs == null || tabs.serviceInfo == null || !tabs.serviceInfo.exported) return false;

        Intent intent = webIntent(uri).setPackage(packageName);
        Bundle extras = new Bundle();
        extras.putBinder(SESSION, null);
        PendingIntent complete = toolbarAction(activity, attemptId, PendingIntent.FLAG_CANCEL_CURRENT);
        String label = activity.getString(R.string.auth_check_action);
        Bundle action = new Bundle();
        action.putInt(CUSTOM_ACTION + "ID", 0);
        action.putParcelable(CUSTOM_ACTION + "ICON", checkIcon(activity));
        action.putString(CUSTOM_ACTION + "DESCRIPTION", label);
        action.putParcelable(CUSTOM_ACTION + "PENDING_INTENT", complete);
        extras.putBundle(ACTION_BUTTON, action);
        extras.putBoolean(TINT_ACTION_BUTTON, true);

        // Keep the calling Activity visible while Chrome waits for official consent.
        // ColorOS can stop delivering loopback connections once Reader is fully covered.
        View window = activity.getWindow().getDecorView();
        int width = window.getWidth();
        int height = window.getHeight();
        if (width > 0 && height > 0) {
            extras.putInt(TAB_EXTRA + "INITIAL_ACTIVITY_WIDTH_PX", Math.round(width * .72f));
            extras.putInt(TAB_EXTRA + "INITIAL_ACTIVITY_HEIGHT_PX", Math.round(height * .80f));
            extras.putInt(TAB_EXTRA + "ACTIVITY_SIDE_SHEET_BREAKPOINT_DP", 840);
            // AndroidX ACTIVITY_HEIGHT_FIXED. Preserve the visible area on small screens.
            extras.putInt(TAB_EXTRA + "ACTIVITY_HEIGHT_RESIZE_BEHAVIOR", 2);
        }

        intent.putExtras(extras);

        // Chrome forwards the result relationship to the Custom Tab in the reader's task.
        try {
            activity.startActivityForResult(intent, requestCode(attemptId));
            return true;
        } catch (ActivityNotFoundException | SecurityException unavailable) {
            return false;
        }
    }

    static void finish(Context context, Activity activity, long attemptId) {
        PendingIntent action = toolbarAction(context, attemptId, PendingIntent.FLAG_NO_CREATE);
        if (action != null) action.cancel();
        close(activity, attemptId);
    }

    static void close(Activity activity, long attemptId) {
        if (activity != null && !activity.isFinishing() && !activity.isDestroyed()) {
            activity.finishActivity(requestCode(attemptId));
        }
    }

    private static PendingIntent toolbarAction(Context context, long attemptId, int flags) {
        Intent action = new Intent(context, ChatGptCallbackReceiver.class)
                .setAction(ChatGptCallbackReceiver.ACTION_CHECK)
                .putExtra(ChatGptCallbackReceiver.EXTRA_ATTEMPT_ID, attemptId);
        if (Build.VERSION.SDK_INT >= 31) flags |= PendingIntent.FLAG_MUTABLE;
        return PendingIntent.getBroadcast(context, requestCode(attemptId), action, flags);
    }

    static int requestCode(long attemptId) {
        return 10_000 + (int) (attemptId % 50_000);
    }

    private static Bitmap checkIcon(Context context) {
        int size = Math.round(24 * context.getResources().getDisplayMetrics().density);
        Bitmap icon = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(icon);
        canvas.scale(size / 24f, size / 24f);
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        paint.setColor(Color.BLACK);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(2.4f);
        paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setStrokeJoin(Paint.Join.ROUND);
        Path path = new Path();
        canvas.drawArc(5, 5, 19, 19, -65, 294, false, paint);
        path.moveTo(5, 6);
        path.lineTo(5, 12);
        path.lineTo(11, 12);
        canvas.drawPath(path, paint);
        return icon;
    }

    private static Intent webIntent(Uri uri) {
        return new Intent(Intent.ACTION_VIEW, uri).addCategory(Intent.CATEGORY_BROWSABLE);
    }

    private static boolean isAuthorizationPage(Uri uri) {
        if (uri == null || !"https".equals(uri.getScheme()) || uri.getFragment() != null) return false;
        String authority = uri.getEncodedAuthority();
        return ("auth.openai.com".equals(authority) || "auth.openai.com:443".equals(authority))
                && "/api/accounts/authorize".equals(uri.getEncodedPath());
    }
}
