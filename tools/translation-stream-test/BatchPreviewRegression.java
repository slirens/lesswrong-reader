package com.lesswrongreader;

import java.util.ArrayList;
import java.util.List;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

public final class BatchPreviewRegression {
    public static void main(String[] args) throws Exception {
        String first = "首段含有引号 \"、反斜线 \\ 和括号 }]\n第二行 🪴";
        String record = "{\"id\":1,\"text\":" + JSONObject.quote(first) + "}";
        List<String> previews = new ArrayList<>();
        ChatGptClient.BatchPreview stream = new ChatGptClient.BatchPreview(2,
                (index, value) -> previews.add(index + "=" + value));
        stream.accept("{\"translations\": [");
        // Exercise arbitrary transport boundaries, including inside escapes and surrogate pairs.
        for (int i = 0; i < record.length() - 1; i++) stream.accept(record.substring(i, i + 1));
        if (previews.isEmpty()) throw new AssertionError("No preview while the first item was generating");
        for (String draft : previews) {
            if (!("0=" + first).startsWith(draft) || Character.isHighSurrogate(draft.charAt(draft.length() - 1))) {
                throw new AssertionError("Corrupt JSON or surrogate in draft: " + draft);
            }
        }
        stream.accept("}");
        if (!previews.get(previews.size() - 1).equals("0=" + first)) throw new AssertionError("Lost final text");
        previews.clear();
        stream.accept(",{\"text\":\"\\u7b2c\\u4e8c");
        expect(previews, List.of());
        stream.accept("\",\"id\":2}]}");
        expect(previews, List.of("1=第二"));

        previews.clear();
        ChatGptClient.BatchPreview unicode = new ChatGptClient.BatchPreview(2,
                (index, value) -> previews.add(index + "=" + value));
        unicode.accept("{\"translations\":[{\"id\":1,\"text\":\"\\uD8");
        unicode.accept("3E\\uDE");
        expect(previews, List.of());
        unicode.accept("B4\\n\\\"引号\\\"\\\\");
        expect(previews, List.of("0=🪴\n\"引号\"\\"));
        unicode.accept("结尾\"},{\"id\":2,\"text\":\"第二条草稿");
        expect(previews, List.of("0=🪴\n\"引号\"\\", "0=🪴\n\"引号\"\\结尾", "1=第二条草稿"));
        unicode.accept("\"}]}");
        if (previews.size() != 3) throw new AssertionError("Emitted identical final draft twice");

        for (String invalid : List.of(
                "{\"other\":[{\"id\":1,\"text\":\"wrong field\"}]}",
                "{\"translations\":[{\"id\":2,\"text\":\"out of order\"}]}",
                "{\"translations\":[{\"id\":1,\"text\":\"  \"}]}",
                "{\"translations\":[{\"id\":1,\"text\":42}]}",
                "{\"translations\":[{\"id\":2,\"text\":\"out of order",
                "{\"translations\":[{\"id\":1,\"text\":\"\\uD83E",
                "{\"translations\":[{\"id\":1,\"text\":\"\\uDEB4\"}]}",
                "{\"translations\":[{\"id\":1,\"text\":\"unfinished\\")) {
            ChatGptClient.BatchPreview bad = new ChatGptClient.BatchPreview(2,
                    (i, value) -> { throw new AssertionError("Previewed invalid item: " + invalid); });
            bad.accept(invalid);
        }

        previews.clear();
        ChatGptClient.BatchPreview interrupted = new ChatGptClient.BatchPreview(3,
                (index, value) -> previews.add(value));
        interrupted.accept("{\"translations\":[{\"id\":1,\"text\":\"first\"},{\"id\":1,\"text\":\"duplicate\"},");
        interrupted.accept("{\"id\":3,\"text\":\"third\"}]}");
        expect(previews, List.of("first"));

        String pair = "[1," + JSONObject.quote(first) + "]";
        String compact = " [" + pair + ",[2,\"第二\"]] ";
        previews.clear();
        ChatGptClient.BatchPreview pairs = new ChatGptClient.BatchPreview(2,
                (index, value) -> previews.add(index + "=" + value));
        pairs.accept(" [");
        for (int i = 0; i < pair.length() - 1; i++) pairs.accept(pair.substring(i, i + 1));
        if (previews.isEmpty()) throw new AssertionError("No streaming compact preview");
        for (String draft : previews) {
            if (!("0=" + first).startsWith(draft) || Character.isHighSurrogate(draft.charAt(draft.length() - 1))) {
                throw new AssertionError("Invalid compact preview: " + draft);
            }
        }
        pairs.accept("],[2,\"\\u7");
        if (!previews.get(previews.size() - 1).equals("0=" + first)) throw new AssertionError("Lost first pair");
        previews.clear();
        pairs.accept("b2c\\u4e8c");
        expect(previews, List.of("1=第二"));
        pairs.accept("\"]] ");
        expect(previews, List.of("1=第二"));
        if (!ChatGptClient.batchTranslations(compact, 2).getString(0).equals(first)) {
            throw new AssertionError("Compact result mismatch");
        }
        String legacy = "{\"translations\":[" + record + ",{\"id\":2,\"text\":\"第二\"}]}";
        if (!ChatGptClient.batchTranslations(compact, 2).toString()
                .equals(ChatGptClient.batchTranslations(legacy, 2).toString())) {
            throw new AssertionError("Batch formats disagree");
        }
        for (int size : List.of(2, 4, 6)) {
            JSONArray input = new JSONArray();
            for (int i = 1; i <= size; i++) input.put(new JSONArray().put(i).put("段" + i));
            JSONArray completed = ChatGptClient.batchTranslations(input.toString(), size);
            if (!completed.getString(size - 1).equals("段" + size)) throw new AssertionError("Lost final pair");
        }
        for (String invalid : List.of(
                "[[1,\"missing\"]]", "[[1,\"one\"],[1,\"duplicate\"]]", "[[2,\"two\"],[1,\"one\"]]",
                "[[1,\"one\"],[2,null]]", "[[1,\"one\"],[2,\"  \"]]", "[[1,\"one\"],[2,42]]",
                "[[1,\"one\"],[2,\"unpaired\\uD83E\"]]", "[[1,\"one\"],[2,\"broken\\u03",
                "[[1,\"one\"],[2,\"two\",3]]", "[[1,\"one\"],[\"2\",\"two\"]]",
                "[[1,\"one\"],{\"id\":2,\"text\":\"two\"}]", compact + "junk", compact.trim().substring(0, compact.trim().length() - 1))) {
            try {
                ChatGptClient.batchTranslations(invalid, 2);
                throw new AssertionError("Accepted invalid compact response: " + invalid);
            } catch (JSONException | ChatGptClient.RequestException expected) {
                // Any provisional text is discarded when the terminal response is invalid.
            }
        }
        previews.clear();
        ChatGptClient.BatchPreview compactInterrupted = new ChatGptClient.BatchPreview(3,
                (index, value) -> previews.add(value));
        compactInterrupted.accept("[[1,\"first\"],[1,\"duplicate");
        compactInterrupted.accept("\"],[3,\"third\"]]");
        expect(previews, List.of("first"));
        System.out.println("Batch stream regression passed.");
    }

    private static void expect(List<String> actual, List<String> expected) {
        if (!actual.equals(expected)) throw new AssertionError("Expected " + expected + ", received " + actual);
    }
}
