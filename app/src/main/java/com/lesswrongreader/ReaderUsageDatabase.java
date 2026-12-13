package com.lesswrongreader;

import androidx.annotation.NonNull;
import androidx.room.Dao;
import androidx.room.Database;
import androidx.room.Entity;
import androidx.room.Insert;
import androidx.room.PrimaryKey;
import androidx.room.Query;
import androidx.room.RoomDatabase;

import java.util.List;

/** A ledger of completed requests. Stores the date and counts without article or account data. */
@Database(entities = ReaderUsageDatabase.Request.class, version = 3, exportSchema = false)
public abstract class ReaderUsageDatabase extends RoomDatabase {
    public abstract Ledger ledger();

    @Entity(tableName = "responses")
    public static final class Request {
        @PrimaryKey(autoGenerate = true) public long id;
        @NonNull public String day = "";
        public boolean explanation;
        public Long inputTokens;
        public Long outputTokens;
        public Long totalTokens;
        public String accountKey;
        public String provider;
        public String model;
        public String usageStatus;
    }

    public static final class Day {
        public String day;
        public long inputTokens;
        public long outputTokens;
        public long totalTokens;
        public long requests;
        public long usageReportedRequests;
        public long translateRequests;
        public long explainRequests;
    }

    public static final class ModelCount {
        public String provider;
        public String model;
        public long requests;
        public long incompleteRequests;
        public long unreportedRequests;
        public Long totalTokens;
    }

    @Dao
    public interface Ledger {
        String HAS_USAGE = "inputTokens IS NOT NULL AND outputTokens IS NOT NULL AND totalTokens IS NOT NULL";

        @Insert void add(Request request);

        @Query("SELECT day, SUM(CASE WHEN " + HAS_USAGE + " THEN inputTokens ELSE 0 END) AS inputTokens, "
                + "SUM(CASE WHEN " + HAS_USAGE + " THEN outputTokens ELSE 0 END) AS outputTokens, "
                + "SUM(CASE WHEN " + HAS_USAGE + " THEN totalTokens ELSE 0 END) AS totalTokens, COUNT(*) AS requests, "
                + "SUM(CASE WHEN " + HAS_USAGE + " THEN 1 ELSE 0 END) AS usageReportedRequests, "
                + "SUM(CASE WHEN explanation = 0 THEN 1 ELSE 0 END) AS translateRequests, "
                + "SUM(CASE WHEN explanation = 1 THEN 1 ELSE 0 END) AS explainRequests "
                + "FROM responses WHERE (:account IS NULL OR accountKey = :account) GROUP BY day ORDER BY day DESC")
        List<Day> dailyCounts(String account);

        @Query("SELECT provider, model, COUNT(*) AS requests,"
                + " SUM(CASE WHEN usageStatus = 'incomplete' THEN 1 ELSE 0 END) AS incompleteRequests,"
                + " SUM(CASE WHEN NOT (" + HAS_USAGE + ") THEN 1 ELSE 0 END) AS unreportedRequests,"
                + " SUM(totalTokens) AS totalTokens FROM responses"
                + " WHERE accountKey = :account AND day >= :monthStart AND day < :nextMonthStart"
                + " GROUP BY provider, model ORDER BY requests DESC")
        List<ModelCount> monthByModel(String account, String monthStart, String nextMonthStart);

        @Query("SELECT SUM(totalTokens) FROM responses WHERE accountKey = :accountKey AND explanation = 0"
                + " AND day >= :monthStart AND day < :nextMonthStart AND " + HAS_USAGE)
        Long monthTokens(String accountKey, String monthStart, String nextMonthStart);
    }
}
