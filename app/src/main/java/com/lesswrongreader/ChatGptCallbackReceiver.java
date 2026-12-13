package com.lesswrongreader;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.widget.Toast;

/** Receives the current page address from the auth Custom Tab's toolbar action. */
public final class ChatGptCallbackReceiver extends BroadcastReceiver {
    static final String ACTION_CHECK = "com.lesswrongreader.action.CHECK_CHATGPT_AUTH";
    static final String EXTRA_ATTEMPT_ID = "attempt_id";

    @Override public void onReceive(Context context, Intent intent) {
        if (!ACTION_CHECK.equals(intent.getAction())) return;
        long attemptId = intent.getLongExtra(EXTRA_ATTEMPT_ID, 0);
        if (attemptId <= 0) return;
        String address = intent.getDataString();
        intent.setData(null);
        ChatGptClient client = new ChatGptClient(context);
        String status = client.checkExistingAuthorization(address, attemptId);
        String message = switch (status) {
            case "accepted", "ok" -> null;
            case "verifying" -> "已收到授权结果，正在连接 ChatGPT。";
            case "pending", "starting" -> "Reader 尚未收到授权结果。";
            default -> "此次连接已结束，请回到 Reader 查看。";
        };
        if (message != null) Toast.makeText(context, message, Toast.LENGTH_SHORT).show();
    }
}
