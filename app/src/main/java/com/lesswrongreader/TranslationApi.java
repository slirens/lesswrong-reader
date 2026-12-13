package com.lesswrongreader;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import javax.net.ssl.HttpsURLConnection;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.ScheduledThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

/** Provider-specific HTTP and streaming contracts. Credentials stay in the Android process. */
final class TranslationApi {
    private enum Protocol { RESPONSES, GEMINI, MESSAGES, CHAT }

    enum Provider {
        OPENAI("OpenAI", "https://api.openai.com/v1", Protocol.RESPONSES),
        GEMINI("Gemini", "https://generativelanguage.googleapis.com/v1beta", Protocol.GEMINI),
        CLAUDE("Claude", "https://api.anthropic.com/v1", Protocol.MESSAGES),
        DEEPSEEK("DeepSeek", "https://api.deepseek.com/v1", Protocol.CHAT),
        KIMI_CN("Kimi · 国内", "https://api.moonshot.cn/v1", Protocol.CHAT),
        KIMI_GLOBAL("Kimi · 国际", "https://api.moonshot.ai/v1", Protocol.CHAT),
        GLM_CN("GLM · 智谱", "https://open.bigmodel.cn/api/paas/v4", Protocol.CHAT),
        GLM_GLOBAL("GLM · Z.ai", "https://api.z.ai/api/paas/v4", Protocol.CHAT),
        CUSTOM("OpenAI 兼容接口", "", Protocol.CHAT);

        public final String label;
        public final String endpoint;
        private final Protocol protocol;

        Provider(String label, String endpoint, Protocol protocol) {
            this.label = label;
            this.endpoint = endpoint;
            this.protocol = protocol;
        }
    }

    private static final int MAX_BYTES = 2 * 1024 * 1024;
    private static final Set<String> LEVELS = new LinkedHashSet<>(java.util.Arrays.asList(
            "none", "minimal", "low", "medium", "high", "xhigh", "max"));
    private static final ScheduledThreadPoolExecutor WATCH = watchExecutor();

    private TranslationApi() { }

    private static ScheduledThreadPoolExecutor watchExecutor() {
        ScheduledThreadPoolExecutor executor = new ScheduledThreadPoolExecutor(2, operation -> {
            Thread worker = new Thread(operation, "reader-provider-cancel");
            worker.setDaemon(true);
            return worker;
        });
        executor.setRemoveOnCancelPolicy(true);
        return executor;
    }

    static String endpoint(Provider provider, String address) throws ChatGptClient.RequestException {
        String value = address == null ? "" : address.trim().replaceFirst("/+$", "");
        if (provider != Provider.CUSTOM) {
            if (value.isEmpty() || provider.endpoint.equals(value)) return provider.endpoint;
            throw failure("invalid_request");
        }
        try {
            URI parsed = new URI(value);
            String host = parsed.getHost();
            String path = parsed.getRawPath();
            if (value.length() <= 350 && "https".equalsIgnoreCase(parsed.getScheme())
                    && host != null && parsed.getRawUserInfo() == null && parsed.getRawQuery() == null
                    && parsed.getRawFragment() == null && (parsed.getPort() == -1 || parsed.getPort() > 0 && parsed.getPort() <= 65535)
                    && path != null && path.matches("(?:/[a-zA-Z0-9_.~-]+)*")
                    && !path.matches(".*(?:^|/)\\.{1,2}(?:/|$).*")) {
                return parsed.toASCIIString();
            }
        } catch (java.net.URISyntaxException ignored) { }
        throw failure("invalid_request");
    }

    static JSONArray models(Provider provider, String address, String key, String manualModel)
            throws ChatGptClient.RequestException {
        String base = endpoint(provider, address);
        if (!manualModel.isEmpty()) requireModelId(manualModel);
        LinkedHashMap<String, JSONObject> options = new LinkedHashMap<>();
        try {
            HttpsURLConnection connection = null;
            String page = "";
            Set<String> seen = new LinkedHashSet<>();
            for (int number = 0; number < 32; number++) {
                String parameter = switch (provider) {
                    case GEMINI -> "?pageSize=100" + (page.isEmpty() ? "" : "&pageToken=" + form(page));
                    case CLAUDE -> "?limit=100" + (page.isEmpty() ? "" : "&after_id=" + form(page));
                    default -> "";
                };
                try {
                    connection = connect(provider, base + "/models" + parameter, key);
                    int status = connection.getResponseCode();
                    if ((status == 404 || status == 405) && number == 0 && allowsStaticCatalog(provider)) {
                        fallbackModels(provider, manualModel, options);
                        break;
                    }
                    if (status < 200 || status >= 300) throw error(connection, status, false);
                    JSONObject payload;
                    try (InputStream content = connection.getInputStream()) {
                        payload = new JSONObject(readBounded(content));
                    }
                    JSONArray list = payload.optJSONArray(provider == Provider.GEMINI ? "models" : "data");
                    if (list == null) throw failure("invalid_response");
                    for (int i = 0; i < list.length(); i++) {
                        JSONObject row = list.optJSONObject(i);
                        if (row == null) continue;
                        String id = provider == Provider.GEMINI
                                ? row.optString("name").replaceFirst("^models/", "") : row.optString("id");
                        if (!validModelId(id) || !textModel(provider, id, row)) continue;
                        options.putIfAbsent(id, describe(provider, id, row, true));
                    }
                    page = switch (provider) {
                        case GEMINI -> payload.optString("nextPageToken");
                        case CLAUDE -> {
                            if (!payload.optBoolean("has_more")) yield "";
                            String cursor = payload.optString("last_id", "");
                            if (cursor.isEmpty() || "null".equals(cursor)) throw failure("invalid_response");
                            yield cursor;
                        }
                        default -> "";
                    };
                    if (page.isEmpty()) break;
                    if (!seen.add(page) || number == 31) throw failure("invalid_response");
                } finally {
                    if (connection != null) connection.disconnect();
                }
            }
            if (!manualModel.isEmpty() && !options.containsKey(manualModel) && allowsStaticCatalog(provider)) {
                options.put(manualModel, describe(provider, manualModel, new JSONObject(), false));
            }
            if (options.isEmpty()) throw failure("model_unavailable");
            JSONObject preferred = null;
            int best = -1;
            for (JSONObject option : options.values()) {
                int rank = rank(option, manualModel);
                if (rank > best) {
                    preferred = option;
                    best = rank;
                }
            }
            if (preferred != null) preferred.put("recommended", true);
            return new JSONArray(options.values());
        } catch (IOException exception) {
            throw failure("network");
        } catch (JSONException exception) {
            throw failure("invalid_response");
        }
    }

    private static String form(String value) {
        try { return URLEncoder.encode(value, "UTF-8"); }
        catch (java.io.UnsupportedEncodingException impossible) { throw new AssertionError(impossible); }
    }

    private static boolean allowsStaticCatalog(Provider provider) {
        return provider == Provider.GLM_CN || provider == Provider.GLM_GLOBAL || provider == Provider.CUSTOM;
    }

    private static void fallbackModels(Provider provider, String manual, LinkedHashMap<String, JSONObject> destination)
            throws JSONException {
        if (!manual.isEmpty()) destination.put(manual, describe(provider, manual, new JSONObject(), false));
        if (provider == Provider.GLM_CN || provider == Provider.GLM_GLOBAL) {
            for (String id : new String[] {"glm-5.3-flash", "glm-5.4"}) {
                destination.putIfAbsent(id, describe(provider, id, new JSONObject(), false));
            }
        }
    }

    private static boolean textModel(Provider provider, String id, JSONObject row) {
        String model = id.toLowerCase(Locale.ROOT);
        if (model.matches(".*(?:embed|moderation|transcrib|whisper|text-to-speech|tts|realtime|audio|dall-e|gpt-image|imagen|veo|live|banana|-image|sora|computer-use).*")
                || "retired".equals(row.optString("lifecycle")) || "hidden".equals(row.optString("visibility"))) return false;
        String retired = row.optString(provider == Provider.CLAUDE ? "retires_at" : "shutdown_date", "");
        try {
            if (retired.length() == 10) retired += "T00:00:00Z";
            if (!retired.isEmpty() && !Instant.parse(retired).isAfter(Instant.now())) return false;
        } catch (java.time.format.DateTimeParseException ignored) { }
        return switch (provider) {
            case OPENAI -> model.matches("(?:gpt-|o[134](?:-|$)|ft:gpt-).*");
            case GEMINI -> contains(row.optJSONArray("supportedGenerationMethods"), "generateContent")
                    && !model.contains("robotics");
            case CLAUDE -> model.startsWith("claude-");
            case DEEPSEEK -> row.optJSONArray("output_modalities") == null
                    || contains(row.optJSONArray("output_modalities"), "text");
            default -> true;
        };
    }

    private static boolean contains(JSONArray array, String value) {
        for (int i = 0; array != null && i < array.length(); i++) {
            if (value.equals(array.optString(i))) return true;
        }
        return false;
    }

    private static int rank(JSONObject item, String manual) {
        String id = item.optString("id").toLowerCase(Locale.ROOT);
        if (!manual.isEmpty() && id.equalsIgnoreCase(manual)) return 120;
        int rank = item.optBoolean("verified") ? 30 : 0;
        if (id.contains("mini") || id.contains("haiku") || id.contains("flash") || id.contains("highspeed")) rank += 24;
        if (id.contains("nano") || id.contains("flash-lite")) rank -= 5;
        if (id.contains("preview") || id.contains("experimental") || id.contains("codex") || id.contains("code")) rank -= 12;
        if (item.optJSONArray("reasoningEfforts").length() > 0) rank += 2;
        return Math.max(0, rank);
    }

    private static JSONObject describe(Provider provider, String id, JSONObject row, boolean verified)
            throws JSONException {
        LinkedHashSet<String> efforts = new LinkedHashSet<>();
        String model = id.toLowerCase(Locale.ROOT);
        switch (provider) {
            case OPENAI -> {
                String base = model.replaceFirst("-20[0-9]{2}-[0-9]{2}-[0-9]{2}$", "");
                switch (base) {
                    case "gpt-6.2-astra", "gpt-6.2-sol", "gpt-6-astra", "gpt-6.1-sol" ->
                            add(efforts, "low", "medium", "high", "xhigh", "max");
                    case "gpt-6.1-terra", "gpt-6-luna", "gpt-6-sol", "gpt-5.6", "gpt-5.6-sol",
                            "gpt-5.6-terra", "gpt-5.6-luna" -> add(efforts, "none", "low", "medium", "high", "xhigh", "max");
                    case "gpt-5.5", "gpt-5.4", "gpt-5.4-mini", "gpt-5.4-nano", "gpt-5.2" ->
                            add(efforts, "none", "low", "medium", "high", "xhigh");
                    case "gpt-5.5-pro", "gpt-5.4-pro", "gpt-5.2-pro" -> add(efforts, "medium", "high", "xhigh");
                    case "gpt-5.1" -> add(efforts, "none", "low", "medium", "high");
                    case "gpt-5", "gpt-5-mini", "gpt-5-nano" -> add(efforts, "minimal", "low", "medium", "high");
                    case "o3", "o3-mini", "o4-mini" -> add(efforts, "low", "medium", "high");
                }
            }
            case GEMINI -> {
                if (row.optBoolean("thinking", true)) {
                    switch (model) {
                        case "gemini-4-neon", "gemini-4-hydrogen" -> add(efforts, "low", "medium", "high", "xhigh");
                        case "gemini-4-argon", "gemini-4-carbon", "gemini-3.8-flash", "gemini-3.1-pro-preview" ->
                                add(efforts, "low", "medium", "high");
                        case "gemini-3.6-flash", "gemini-3.5-flash-lite", "gemini-3.1-flash-lite", "gemini-3-flash-preview" ->
                                add(efforts, "minimal", "low", "medium", "high");
                        case "gemini-3-pro-preview" -> add(efforts, "low", "high");
                        case "gemini-2.5-pro" -> add(efforts, "budget_1024", "budget_4096", "budget_8192");
                        case "gemini-2.5-flash", "gemini-2.5-flash-lite" ->
                                add(efforts, "none", "budget_1024", "budget_4096", "budget_8192");
                    }
                }
            }
            case CLAUDE -> {
                JSONObject flags = row.optJSONObject("capabilities");
                JSONObject effort = flags == null ? null : flags.optJSONObject("effort");
                for (String level : new String[] {"low", "medium", "high", "xhigh", "max"}) {
                    if (supported(effort, level)) efforts.add(level);
                }
                JSONObject thinking = flags == null ? null : flags.optJSONObject("thinking");
                JSONObject types = thinking == null ? null : thinking.optJSONObject("types");
                if (supported(types, "disabled") && supported(flags, "thinking")) efforts.add("none");
                if (supported(types, "between_tools")) efforts.add("between_tools");
                if (supported(types, "adaptive") && efforts.isEmpty()) efforts.add("adaptive");
                if (supported(types, "enabled")) add(efforts, "budget_1024", "budget_4096");
            }
            case DEEPSEEK -> {
                JSONObject effort = row.optJSONObject("effort");
                JSONArray levels = effort == null ? null : effort.optJSONArray("supported_levels");
                for (int i = 0; levels != null && i < levels.length(); i++) {
                    String level = levels.optString(i);
                    if (LEVELS.contains(level)) efforts.add(level);
                }
                switch (model) {
                    case "deepseek-pro", "deepseek-v4-pro", "deepseek-flash" -> {
                        efforts.add("none");
                        if (levels == null) add(efforts, "low", "high", "max");
                    }
                }
            }
            case KIMI_CN, KIMI_GLOBAL -> {
                switch (model) {
                    case "kimi-k3", "kimi-k3.1-pro", "kimi-k3.1-pro-highspeed" -> add(efforts, "low", "high", "max");
                    case "kimi-k2.6" -> add(efforts, "enabled", "none");
                }
            }
            case GLM_CN, GLM_GLOBAL -> {
                switch (model) {
                    case "glm-5.4", "glm-5.3", "glm-5.3-flash" -> add(efforts, "low", "high", "max");
                    case "glm-5.2" -> add(efforts, "none", "high", "max");
                    case "glm-4.7", "glm-4.7-flash", "glm-4.6" -> add(efforts, "enabled", "none");
                }
            }
            case CUSTOM -> { }
        }
        JSONObject labels = new JSONObject();
        for (String effort : efforts) {
            if (effort.startsWith("budget_")) labels.put(effort, "推理预算 " + effort.substring(7) + " Token");
            else if ("between_tools".equals(effort)) labels.put(effort, "仅在工具间思考");
            else if ("adaptive".equals(effort)) labels.put(effort, "自适应思考");
            else if ("enabled".equals(effort)) labels.put(effort, "开启思考");
        }
        if (provider == Provider.CLAUDE && !verified) efforts.clear();
        String label = row.optString(provider == Provider.GEMINI ? "displayName" : "display_name");
        if (label.trim().isEmpty() && provider == Provider.DEEPSEEK) label = row.optString("name");
        if (label.trim().isEmpty()) label = id;
        label = label.replaceAll("[\\p{Cc}\\p{Cf}]", "").trim();
        if (label.length() > 150) label = id;
        return new JSONObject().put("id", id).put("label", label).put("verified", verified)
                .put("reasoningEfforts", new JSONArray(efforts)).put("effortLabels", labels)
                .put("defaultReasoningEffort", "default").put("recommended", false);
    }

    private static boolean supported(JSONObject parent, String name) {
        JSONObject item = parent == null ? null : parent.optJSONObject(name);
        return item != null && item.optBoolean("supported");
    }

    private static void add(Set<String> values, String... levels) {
        java.util.Collections.addAll(values, levels);
    }

    private static boolean validModelId(String id) {
        return id != null && id.matches("[a-zA-Z0-9_.:-]+(?:/[a-zA-Z0-9_.:-]+)*")
                && id.length() <= 160 && !id.matches(".*(?:^|/)\\.{1,2}(?:/|$).*");
    }

    private static void requireModelId(String id) throws ChatGptClient.RequestException {
        if (!validModelId(id)) throw failure("invalid_request");
    }

    static String infer(Provider provider, String address, String key, String model, String effort,
                        String instruction, String input, Consumer<String> delta, Consumer<JSONObject> usage,
                        BooleanSupplier current) throws ChatGptClient.RequestException {
        String base = endpoint(provider, address);
        requireModelId(model);
        if (provider == Provider.GEMINI && (model.contains("/") || model.contains(":"))) {
            throw failure("invalid_request");
        }
        boolean effortSet = !effort.isEmpty() && !"default".equals(effort);
        String path = switch (provider.protocol) {
            case RESPONSES -> "/responses";
            case GEMINI -> "/models/" + model + ":streamGenerateContent?alt=sse";
            case MESSAGES -> "/messages";
            case CHAT -> "/chat/completions";
        };
        HttpsURLConnection connection = null;
        ScheduledFuture<?> watcher = null;
        AtomicBoolean deadlineExpired = new AtomicBoolean();
        Stream result = new Stream(provider.protocol, delta, current);
        try {
            checkCurrent(current);
            byte[] data = request(provider, model, effortSet ? effort : "", instruction, input).toString()
                    .getBytes(StandardCharsets.UTF_8);
            connection = connect(provider, base + path, key);
            connection.setRequestMethod("POST");
            connection.setRequestProperty("Content-Type", "application/json; charset=utf-8");
            connection.setRequestProperty("Accept", "text/event-stream");
            connection.setDoOutput(true);
            connection.setFixedLengthStreamingMode(data.length);
            checkCurrent(current);
            HttpsURLConnection transport = connection;
            long started = System.nanoTime();
            watcher = WATCH.scheduleWithFixedDelay(() -> {
                if (!current.getAsBoolean()) transport.disconnect();
                else if (System.nanoTime() - started >= TimeUnit.SECONDS.toNanos(150)
                        && deadlineExpired.compareAndSet(false, true)) transport.disconnect();
            }, 200, 200, TimeUnit.MILLISECONDS);
            try (OutputStream output = connection.getOutputStream()) {
                output.write(data);
            }
            int status = connection.getResponseCode();
            checkCurrent(current);
            if (status < 200 || status >= 300) throw error(connection, status, effortSet);
            String type = connection.getContentType();
            if (provider == Provider.CUSTOM && type != null && type.startsWith("application/json")) {
                JSONObject response = new JSONObject(readBounded(connection.getInputStream()));
                JSONObject choice = first(response.optJSONArray("choices"));
                if (choice != null && choice.optJSONObject("message") != null) {
                    result.append(choice.getJSONObject("message").optString("content", ""));
                    result.completed = "stop".equals(choice.optString("finish_reason"));
                    result.mergeUsage(response.optJSONObject("usage"));
                }
            } else {
                stream(connection.getInputStream(), result, current);
            }
            checkCurrent(current);
            if (deadlineExpired.get()) throw failure("network");
            String visible = result.text.toString().trim();
            if (!result.completed || visible.isEmpty()) throw failure("invalid_response");
            return visible;
        } catch (IOException ex) {
            throw failure(current.getAsBoolean() ? "network" : "canceled");
        } catch (JSONException ex) {
            throw failure("invalid_response");
        } finally {
            if (watcher != null) watcher.cancel(false);
            if (connection != null) connection.disconnect();
            JSONObject actual = result.reportedUsage();
            if (usage != null && actual != null) usage.accept(actual);
        }
    }

    private static JSONObject request(Provider provider, String id, String effort, String instruction, String input)
            throws JSONException, ChatGptClient.RequestException {
        int budget = 0;
        if (effort.startsWith("budget_")) {
            try { budget = Integer.parseInt(effort.substring(7)); }
            catch (NumberFormatException ex) { throw failure("unsupported_effort"); }
            if (budget != 1024 && budget != 4096 && budget != 8192) throw failure("unsupported_effort");
        }
        int limit = "max".equals(effort) || "xhigh".equals(effort) || budget > 0 ? 16_384 : 8_192;
        JSONObject request = new JSONObject().put("model", id).put("stream", true);
        JSONObject user = new JSONObject().put("role", "user").put("content", input);
        switch (provider.protocol) {
            case RESPONSES -> {
                request.put("store", false).put("instructions", instruction).put("input", input)
                        .put("max_output_tokens", limit);
                if (!effort.isEmpty()) {
                    if (!LEVELS.contains(effort)) throw failure("unsupported_effort");
                    request.put("reasoning", new JSONObject().put("effort", effort));
                }
            }
            case GEMINI -> {
                JSONObject config = new JSONObject().put("maxOutputTokens", limit).put("candidateCount", 1);
                if (!effort.isEmpty()) {
                    JSONObject think = new JSONObject();
                    if (budget != 0 || "none".equals(effort)) think.put("thinkingBudget", budget);
                    else if (LEVELS.contains(effort)) think.put("thinkingLevel", effort.toUpperCase(Locale.ROOT));
                    else throw failure("unsupported_effort");
                    config.put("thinkingConfig", think);
                }
                request.remove("model");
                request.remove("stream");
                request.put("generationConfig", config)
                        .put("systemInstruction", new JSONObject().put("parts", part(instruction)))
                        .put("contents", new JSONArray().put(new JSONObject().put("role", "user").put("parts", part(input))));
            }
            case MESSAGES -> {
                request.put("system", instruction).put("messages", new JSONArray().put(user)).put("max_tokens", limit);
                if (!effort.isEmpty()) {
                    switch (effort) {
                        case "none" -> request.put("thinking", new JSONObject().put("type", "disabled"));
                        case "adaptive", "between_tools" -> request.put("thinking", new JSONObject().put("type", effort));
                        case "low", "medium", "high", "xhigh", "max" ->
                                request.put("output_config", new JSONObject().put("effort", effort));
                        default -> {
                            if (budget == 0) throw failure("unsupported_effort");
                            request.put("thinking", new JSONObject().put("type", "enabled").put("budget_tokens", budget));
                        }
                    }
                }
            }
            case CHAT -> {
                request.put("messages", new JSONArray().put(new JSONObject().put("role", "system")
                        .put("content", instruction)).put(user)).put("max_tokens", limit);
                if (provider == Provider.KIMI_CN || provider == Provider.KIMI_GLOBAL) {
                    request.put("stream_options", new JSONObject().put("include_usage", true));
                } else if (provider == Provider.GLM_CN) {
                    request.put("stream_options", new JSONObject().put("chunk_include_usage", true));
                }
                if (!effort.isEmpty()) {
                    boolean switchOnly = (provider == Provider.KIMI_CN || provider == Provider.KIMI_GLOBAL)
                            && id.equalsIgnoreCase("kimi-k2.6")
                            || (provider == Provider.GLM_CN || provider == Provider.GLM_GLOBAL)
                            && id.toLowerCase(Locale.ROOT).matches("glm-4\\.(?:6|7)(?:-flash)?");
                    if (switchOnly && ("none".equals(effort) || "enabled".equals(effort))) {
                        request.put("thinking", new JSONObject().put("type", "none".equals(effort) ? "disabled" : "enabled"));
                    } else if (provider != Provider.CUSTOM && LEVELS.contains(effort)) {
                        request.put("reasoning_effort", effort);
                    } else throw failure("unsupported_effort");
                }
            }
        }
        return request;
    }

    private static JSONArray part(String text) throws JSONException {
        return new JSONArray().put(new JSONObject().put("text", text));
    }

    private static void checkCurrent(BooleanSupplier current) throws ChatGptClient.RequestException {
        if (!current.getAsBoolean() || Thread.currentThread().isInterrupted()) throw failure("canceled");
    }

    private static void stream(InputStream input, Stream result, BooleanSupplier current)
            throws IOException, JSONException, ChatGptClient.RequestException {
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(input, StandardCharsets.UTF_8))) {
            StringBuilder event = new StringBuilder();
            int total = 0;
            for (int ch; (ch = reader.read()) != -1;) {
                if (++total > MAX_BYTES * 4) throw failure("invalid_response");
                event.append((char) ch);
                if (ch == '\n' && event.length() > 1) {
                    int previous = event.length() - 2;
                    if (event.charAt(previous) == '\r') previous--;
                    if (previous < 0 || event.charAt(previous) == '\n') {
                        consume(event, result);
                        event.setLength(0);
                        checkCurrent(current);
                        if (result.end) return;
                    }
                }
                if (event.length() > MAX_BYTES) throw failure("invalid_response");
            }
            if (event.length() > 0) consume(event, result);
        }
    }

    private static void consume(StringBuilder event, Stream result)
            throws JSONException, ChatGptClient.RequestException {
        StringBuilder data = new StringBuilder();
        for (String line : event.toString().split("\\r?\\n")) {
            if (line.startsWith("data:")) {
                if (data.length() != 0) data.append('\n');
                int start = line.length() > 5 && line.charAt(5) == ' ' ? 6 : 5;
                data.append(line.substring(start));
            }
        }
        if (data.length() == 0) return;
        if ("[DONE]".contentEquals(data)) result.end = true;
        else result.consume(new JSONObject(data.toString()));
    }

    private static JSONObject first(JSONArray array) { return array == null ? null : array.optJSONObject(0); }

    private static final class Stream {
        final Protocol protocol;
        final StringBuilder text = new StringBuilder();
        final Consumer<String> delta;
        final BooleanSupplier current;
        Long inputTokens, outputTokens, totalTokens, reasoningTokens;
        boolean completed, end, refused;
        String stopReason = "";

        Stream(Protocol protocol, Consumer<String> delta, BooleanSupplier current) {
            this.protocol = protocol;
            this.delta = delta;
            this.current = current;
        }

        void append(String content) throws ChatGptClient.RequestException {
            if (content.isEmpty()) return;
            if (text.length() + content.length() > MAX_BYTES) throw failure("invalid_response");
            text.append(content);
            if (delta != null && current.getAsBoolean()) delta.accept(content);
        }

        void consume(JSONObject payload) throws ChatGptClient.RequestException {
            if (payload.optJSONObject("error") != null || "error".equals(payload.optString("type"))) {
                JSONObject error = payload.optJSONObject("error");
                String code = error == null ? "" : error.optString("type") + " " + error.optString("code");
                if (code.contains("quota") || code.contains("billing")) throw failure("quota");
                if (code.contains("overloaded") || code.contains("rate_limit")) throw failure("rate_limit");
                throw failure("invalid_response");
            }
            switch (protocol) {
                case RESPONSES -> responses(payload);
                case GEMINI -> gemini(payload);
                case MESSAGES -> messages(payload);
                case CHAT -> chat(payload);
            }
        }

        private void responses(JSONObject payload) throws ChatGptClient.RequestException {
            switch (payload.optString("type")) {
                case "response.output_text.delta" -> append(payload.optString("delta"));
                case "response.refusal.delta", "response.refusal.done" -> refused = true;
                case "response.completed", "response.incomplete", "response.failed" -> {
                    JSONObject response = payload.optJSONObject("response");
                    if (response != null) {
                        mergeUsage(response.optJSONObject("usage"));
                        if (text.length() == 0) {
                            JSONArray output = response.optJSONArray("output");
                            for (int i = 0; output != null && i < output.length(); i++) {
                                JSONObject item = output.optJSONObject(i);
                                if (item == null || !"message".equals(item.optString("type"))) continue;
                                JSONArray parts = item.optJSONArray("content");
                                for (int j = 0; parts != null && j < parts.length(); j++) {
                                    JSONObject part = parts.optJSONObject(j);
                                    if (part != null && "output_text".equals(part.optString("type"))) append(part.optString("text"));
                                }
                            }
                        }
                    }
                    completed = "response.completed".equals(payload.optString("type")) && !refused;
                    end = true;
                }
            }
        }

        private void gemini(JSONObject payload) throws ChatGptClient.RequestException {
            JSONObject usage = payload.optJSONObject("usageMetadata");
            if (usage != null) {
                inputTokens = count(usage, "promptTokenCount", inputTokens);
                reasoningTokens = count(usage, "thoughtsTokenCount", reasoningTokens);
                // candidatesTokenCount represents visible output. The total already includes any thoughts.
                outputTokens = count(usage, "candidatesTokenCount", outputTokens);
                totalTokens = count(usage, "totalTokenCount", totalTokens);
            }
            JSONObject candidate = first(payload.optJSONArray("candidates"));
            if (candidate == null) return;
            JSONObject content = candidate.optJSONObject("content");
            JSONArray parts = content == null ? null : content.optJSONArray("parts");
            for (int i = 0; parts != null && i < parts.length(); i++) {
                JSONObject part = parts.optJSONObject(i);
                if (part != null && !part.optBoolean("thought")) append(part.optString("text", ""));
            }
            String finish = candidate.optString("finishReason");
            if (!finish.isEmpty() && !"FINISH_REASON_UNSPECIFIED".equals(finish)) completed = "STOP".equals(finish);
        }

        private void messages(JSONObject payload) throws ChatGptClient.RequestException {
            switch (payload.optString("type")) {
                case "content_block_start" -> {
                    JSONObject part = payload.optJSONObject("content_block");
                    if (part != null && "text".equals(part.optString("type"))) append(part.optString("text"));
                }
                case "content_block_delta" -> {
                    JSONObject block = payload.optJSONObject("delta");
                    if (block != null && "text_delta".equals(block.optString("type"))) append(block.optString("text"));
                }
                case "message_start" -> {
                    JSONObject message = payload.optJSONObject("message");
                    if (message != null) mergeUsage(message.optJSONObject("usage"));
                }
                case "message_delta" -> {
                    mergeUsage(payload.optJSONObject("usage"));
                    JSONObject change = payload.optJSONObject("delta");
                    if (change != null) stopReason = change.optString("stop_reason");
                }
                case "message_stop" -> {
                    completed = "end_turn".equals(stopReason) || "stop_sequence".equals(stopReason);
                    end = true;
                }
            }
        }

        private void chat(JSONObject payload) throws ChatGptClient.RequestException {
            mergeUsage(payload.optJSONObject("usage"));
            JSONObject choice = first(payload.optJSONArray("choices"));
            if (choice == null) return;
            JSONObject part = choice.optJSONObject("delta");
            if (part != null) {
                if (part.opt("content") instanceof String content) append(content);
                if (part.opt("refusal") instanceof String refusal && !refusal.trim().isEmpty()) refused = true;
            }
            if (choice.opt("finish_reason") instanceof String reason) completed = "stop".equals(reason) && !refused;
        }

        void mergeUsage(JSONObject usage) {
            if (usage == null) return;
            inputTokens = count(usage, "input_tokens", count(usage, "prompt_tokens", inputTokens));
            outputTokens = count(usage, "output_tokens", count(usage, "completion_tokens", outputTokens));
            totalTokens = count(usage, "total_tokens", totalTokens);
            JSONObject detail = usage.optJSONObject("output_tokens_details");
            if (detail == null) detail = usage.optJSONObject("completion_tokens_details");
            reasoningTokens = count(detail, "reasoning_tokens", reasoningTokens);
            if (protocol == Protocol.MESSAGES && inputTokens != null && usage.opt("input_tokens") instanceof Number) {
                inputTokens += count(usage, "cache_creation_input_tokens", 0L)
                        + count(usage, "cache_read_input_tokens", 0L);
            }
        }

        JSONObject reportedUsage() {
            if (inputTokens == null && outputTokens == null && totalTokens == null) return null;
            JSONObject row = new JSONObject();
            try {
                if (totalTokens == null && inputTokens != null && outputTokens != null) {
                    totalTokens = inputTokens + outputTokens;
                }
                return row.put("input_tokens", inputTokens).put("output_tokens", outputTokens)
                        .put("total_tokens", totalTokens).put("reasoning_tokens", reasoningTokens);
            } catch (JSONException ex) { throw new IllegalStateException(ex); }
        }

        private static Long count(JSONObject usage, String name, Long fallback) {
            if (usage != null && usage.opt(name) instanceof Number n && n.doubleValue() == n.longValue()
                    && n.longValue() >= 0 && n.longValue() < 10_000_000_000L) return n.longValue();
            return fallback;
        }
    }

    private static HttpsURLConnection connect(Provider provider, String address, String key) throws IOException {
        HttpsURLConnection connection = (HttpsURLConnection) URI.create(address).toURL().openConnection();
        connection.setInstanceFollowRedirects(false);
        connection.setConnectTimeout(12_000);
        connection.setReadTimeout(35_000);
        connection.setUseCaches(false);
        if (provider == Provider.GEMINI) connection.setRequestProperty("x-goog-api-key", key);
        else if (provider == Provider.CLAUDE) {
            connection.setRequestProperty("Authorization", "Bearer " + key);
            connection.setRequestProperty("anthropic-version", "2026-10-21");
        } else connection.setRequestProperty("Authorization", "Bearer " + key);
        return connection;
    }

    private static String readBounded(InputStream stream) throws IOException {
        try (InputStream input = stream; var output = new java.io.ByteArrayOutputStream()) {
            byte[] buffer = new byte[4096];
            for (int read; (read = input.read(buffer)) != -1;) {
                if (output.size() + read > MAX_BYTES) throw new IOException("Oversized response");
                output.write(buffer, 0, read);
            }
            return output.toString("UTF-8");
        }
    }

    private static ChatGptClient.RequestException error(HttpsURLConnection connection, int status, boolean effortSet) {
        String detail = "";
        try (InputStream content = connection.getErrorStream()) {
            if (content != null) detail = readBounded(content).toLowerCase(Locale.ROOT);
        } catch (IOException ignored) { }
        if (status == 401 || detail.contains("api_key_invalid")) return failure("invalid_key");
        if (status == 402 || detail.contains("insufficient_quota") || detail.contains("insufficient_balance")
                || detail.contains("billing_hard_limit_reached")) return failure("quota");
        if (status == 403) return failure("permission_denied");
        if (status == 429 || status == 529) return failure("rate_limit");
        if (status == 404 || detail.contains("model_not_found")) return failure("model_unavailable");
        if (status == 400 || status == 422) {
            return failure(effortSet && (detail.contains("thinking") || detail.contains("effort"))
                    ? "unsupported_effort" : "invalid_request");
        }
        return failure(status >= 500 || status >= 300 && status < 400 ? "endpoint_unavailable" : "network");
    }

    private static ChatGptClient.RequestException failure(String code) { return new ChatGptClient.RequestException(code); }
}
