package com.lesswrongreader;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Log;

import androidx.room.Room;
import androidx.room.migration.Migration;
import androidx.sqlite.db.SupportSQLiteDatabase;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.Comparator;
import java.util.Map;
import java.util.TreeMap;

/** Stores completion counts without request text or identifying account details. */
final class TranslationUsage {
    private static final String TAG = "ReaderTranslation";
    private static ReaderUsageDatabase requests;
    private final SharedPreferences legacyDays;
    private final ReaderUsageDatabase database;

    TranslationUsage(Context context) {
        legacyDays = context.getSharedPreferences("reader-translation-usage", Context.MODE_PRIVATE);
        database = database(context.getApplicationContext());
    }

    private static synchronized ReaderUsageDatabase database(Context context) {
        if (requests == null) requests = Room.databaseBuilder(context,
                ReaderUsageDatabase.class, "reader-usage-room.db").addMigrations(new Migration(1, 2) {
                    @Override public void migrate(SupportSQLiteDatabase db) {
                        db.execSQL("ALTER TABLE responses ADD COLUMN accountKey TEXT");
                    }
                }, new Migration(2, 3) {
                    @Override public void migrate(SupportSQLiteDatabase db) {
                        db.execSQL("ALTER TABLE responses ADD COLUMN provider TEXT");
                        db.execSQL("ALTER TABLE responses ADD COLUMN model TEXT");
                        db.execSQL("ALTER TABLE responses ADD COLUMN usageStatus TEXT");
                    }
                }).build();
        return requests;
    }

    void record(JSONObject usage, boolean explain, String accountKey) {
        record(usage, explain, accountKey, null, null, true);
    }

    void record(JSONObject usage, boolean explain, String accountKey, String provider, String model, boolean complete) {
        ReaderUsageDatabase.Request entry = new ReaderUsageDatabase.Request();
        entry.day = LocalDate.now().toString();
        entry.explanation = explain;
        entry.inputTokens = reportedCount(usage, "input_tokens");
        entry.outputTokens = reportedCount(usage, "output_tokens");
        entry.totalTokens = reportedCount(usage, "total_tokens");
        entry.accountKey = accountKey;
        entry.provider = provider;
        entry.model = model;
        entry.usageStatus = !complete ? "incomplete" : entry.totalTokens == null ? "unreported" : "reported";
        try {
            database.ledger().add(entry);
        } catch (RuntimeException failure) {
            Log.w(TAG, "Could not persist translation usage");
        }
    }

    long monthTokens(String accountKey) {
        YearMonth month = YearMonth.now();
        Long total = database.ledger().monthTokens(accountKey, month.atDay(1).toString(),
                month.plusMonths(1).atDay(1).toString());
        return total == null ? 0 : total;
    }

    JSONObject snapshot() throws JSONException {
        return snapshot(null);
    }

    JSONObject snapshot(String account) throws JSONException {
        Map<String, JSONObject> legacy = new TreeMap<>(Comparator.reverseOrder());
        for (Map.Entry<String, ?> entry : legacyDays.getAll().entrySet()) {
            if (!(entry.getValue() instanceof String row) || !entry.getKey().matches("\\d{4}-\\d{2}-\\d{2}")) continue;
            JSONObject legacyRow = parseLegacy(entry.getKey(), row);
            if (legacyRow != null) legacy.put(entry.getKey(), legacyRow);
        }
        Counts total = Counts.EMPTY;
        JSONArray measuredDays = new JSONArray();
        try {
            for (ReaderUsageDatabase.Day row : database.ledger().dailyCounts(account)) {
                Counts measured = new Counts(row.inputTokens, row.outputTokens, row.totalTokens,
                        row.requests, row.usageReportedRequests, row.translateRequests, row.explainRequests);
                total = total.plus(measured);
                measuredDays.put(measured.toJson().put("date", row.day));
            }
        } catch (RuntimeException failure) {
            Log.w(TAG, "Could not read translation usage");
        }

        JSONArray legacyDays = new JSONArray();
        for (JSONObject row : legacy.values()) legacyDays.put(row);
        JSONArray models = new JSONArray();
        if (account != null && !account.isEmpty()) {
            YearMonth month = YearMonth.now();
            for (ReaderUsageDatabase.ModelCount row : database.ledger().monthByModel(account,
                    month.atDay(1).toString(), month.plusMonths(1).atDay(1).toString())) {
                models.put(new JSONObject().put("model", row.model == null ? "历史未分类" : row.model)
                        .put("requests", row.requests).put("incomplete", row.incompleteRequests)
                        .put("unreported", row.unreportedRequests)
                        .put("totalTokens", row.totalTokens == null ? JSONObject.NULL : row.totalTokens));
            }
        }
        return new JSONObject()
                .put("measured", total.toJson().put("days", measuredDays))
                .put("legacy", legacyDays).put("models", models);
    }

    private static JSONObject parseLegacy(String day, String row) {
        try {
            JSONObject stored = new JSONObject(row);
            JSONObject copy = new JSONObject().put("date", day);
            boolean known = false;
            for (String key : new String[] {"requests", "inputTokens", "outputTokens", "totalTokens"}) {
                Long count = reportedCount(stored, key);
                if (count != null) known = true;
                copy.put(key, count == null ? JSONObject.NULL : count);
            }
            return known ? copy : null;
        } catch (JSONException unreadable) {
            return null;
        }
    }

    private static Long reportedCount(JSONObject usage, String key) {
        Object value = usage == null ? null : usage.opt(key);
        if (!(value instanceof Number number)) return null;
        long count = number.longValue();
        return count >= 0 && number.doubleValue() == count ? count : null;
    }

    private static final class Counts {
        static final Counts EMPTY = new Counts(0, 0, 0, 0, 0, 0, 0);
        final long input;
        final long output;
        final long total;
        final long requests;
        final long usageReportedRequests;
        final long translateRequests;
        final long explainRequests;

        Counts(long input, long output, long total, long requests, long usageReportedRequests,
               long translateRequests, long explainRequests) {
            this.input = input;
            this.output = output;
            this.total = total;
            this.requests = requests;
            this.usageReportedRequests = usageReportedRequests;
            this.translateRequests = translateRequests;
            this.explainRequests = explainRequests;
        }

        Counts plus(Counts other) {
            return new Counts(input + other.input, output + other.output, total + other.total,
                    requests + other.requests, usageReportedRequests + other.usageReportedRequests,
                    translateRequests + other.translateRequests, explainRequests + other.explainRequests);
        }

        JSONObject toJson() throws JSONException {
            return new JSONObject().put("inputTokens", input).put("outputTokens", output)
                    .put("totalTokens", total).put("requests", requests)
                    .put("usageReportedRequests", usageReportedRequests)
                    .put("translateRequests", translateRequests).put("explainRequests", explainRequests);
        }
    }
}
