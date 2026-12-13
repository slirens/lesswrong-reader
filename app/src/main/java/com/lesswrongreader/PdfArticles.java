package com.lesswrongreader;

import android.annotation.SuppressLint;
import android.annotation.TargetApi;
import android.content.ContentResolver;
import android.content.Context;
import android.content.res.AssetFileDescriptor;
import android.database.Cursor;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.Matrix;
import android.graphics.pdf.LoadParams;
import android.graphics.pdf.PdfRenderer;
import android.graphics.pdf.PdfRendererPreV;
import android.graphics.pdf.RenderParams;
import android.graphics.pdf.content.PdfPageTextContent;
import android.net.Uri;
import android.os.Build;
import android.os.CancellationSignal;
import android.os.OperationCanceledException;
import android.os.ParcelFileDescriptor;
import android.os.ext.SdkExtensions;
import android.provider.OpenableColumns;
import android.util.AtomicFile;
import android.util.Base64;
import android.util.JsonReader;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import java.util.function.BiConsumer;
import java.util.function.IntConsumer;
import java.util.function.IntFunction;
import java.util.regex.Pattern;

final class PdfArticles {
    private static final String URL_PREFIX = "reader-pdf:";
    private static final int PDF_EXTENSION_VERSION = 13;
    private static final long MAX_FILE_BYTES = 50L * 1024 * 1024;
    private static final int MAX_PAGES = 300;
    private static final int MAX_TEXT_LENGTH = 500_000;
    private static final int MAX_BLOCKS = 4_500;
    private static final int MAX_PARAGRAPH_LENGTH = 1_200;
    private static final int MAX_ARTICLE_BYTES = 4 * 1024 * 1024;
    private static final int MAX_LIBRARY_FILES = 256;
    private static final long MAX_LIBRARY_BYTES = 128L * 1024 * 1024;
    private static final int MAX_RASTER_EDGE = 1200;
    private static final int MAX_RASTER_BYTES = 384 * 1024;
    private static final Pattern PARAGRAPH_BREAK = Pattern.compile("\\n[\\t \\u00A0]*\\n+");
    private static final Pattern CONTROL = Pattern.compile("[\\p{Cntrl}&&[^\\r\\n\\t]]");
    private static final Pattern WRAPPING_SPACE = Pattern.compile("[\\t\\n \\u00A0]+");

    private PdfArticles() {}

    static boolean isSupported() {
        return Build.VERSION.SDK_INT >= 35 || (Build.VERSION.SDK_INT >= 30
                && SdkExtensions.getExtensionVersion(Build.VERSION_CODES.S) >= PDF_EXTENSION_VERSION);
    }

    static PreparedArticle prepareImport(Context context, Uri uri, String password, boolean imageOnly,
                                         IntConsumer progress, ImportControl control) throws ReadException {
        if (!isSupported()) throw unsupported();
        if (uri == null || !ContentResolver.SCHEME_CONTENT.equals(uri.getScheme())) {
            throw new ReadException("pdf_unreadable", "未获得这个 PDF 的读取权限，请重新选择文件。");
        }

        File original = null;
        File metadata = null;
        boolean prepared = false;
        try {
            control.check();
            progress.accept(0);
            String id = UUID.randomUUID().toString();
            ContentResolver resolver = context.getContentResolver();
            String title = documentTitle(resolver, uri, control);
            control.check();
            JSONObject article;
            if (imageOnly) {
                original = File.createTempFile("reader-pdf-source-", ".tmp", context.getCacheDir());
                try (InputStream stream = openStream(resolver, uri, control);
                     FileOutputStream copy = new FileOutputStream(original)) {
                    copyDocument(stream, copy, control);
                    control.check();
                    copy.getFD().sync();
                }
                try (ParcelFileDescriptor input = ParcelFileDescriptor.open(original, ParcelFileDescriptor.MODE_READ_ONLY)) {
                    article = extract(input, title, password, true, progress, control);
                }
            } else {
                article = readDocument(context, resolver, uri, title, password, progress, control);
            }
            control.check();
            article.put("url", URL_PREFIX + id);
            byte[] bytes = article.toString().getBytes(StandardCharsets.UTF_8);
            if (bytes.length > MAX_ARTICLE_BYTES) throw tooMuchText();
            metadata = File.createTempFile("reader-pdf-record-", ".tmp", context.getCacheDir());
            try (FileOutputStream output = new FileOutputStream(metadata)) {
                output.write(bytes);
                output.getFD().sync();
            }
            control.check();
            PreparedArticle pending = new PreparedArticle(id, article, metadata, original);
            prepared = true;
            return pending;
        } catch (OperationCanceledException failure) {
            throw canceled();
        } catch (SecurityException | IOException failure) {
            control.check();
            throw new ReadException("pdf_unreadable", "读取 PDF 失败，请确认文件已经下载到设备并重新选择。");
        } catch (JSONException failure) {
            throw new ReadException("pdf_invalid", "无法整理这个 PDF 的文字，请尝试重新导出文件。");
        } finally {
            if (!prepared) {
                if (metadata != null) metadata.delete();
                if (original != null) original.delete();
            }
        }
    }

    static JSONObject readArticle(Context context, String url) throws ReadException {
        String id = articleId(url);
        File file = new File(libraryDirectory(context), id + ".json");
        if (!file.isFile() || file.length() > MAX_ARTICLE_BYTES) throw missing();
        try {
            JSONObject article = new JSONObject(new String(new AtomicFile(file).readFully(), StandardCharsets.UTF_8));
            if (!url.equals(article.optString("url")) || !"pdf".equals(article.optString("kind"))
                    || article.optJSONArray("blocks") == null) throw missing();
            return article;
        } catch (IOException | JSONException failure) {
            throw missing();
        }
    }

    static JSONArray listLibrary(Context context) throws ReadException {
        JSONArray result = new JSONArray();
        File directory = libraryDirectory(context);
        if (!directory.exists()) return result;
        File[] entries = directory.listFiles((parent, name) -> name.endsWith(".json"));
        if (entries == null) throw storageError();
        Arrays.sort(entries, Comparator.comparingLong(File::lastModified).reversed());
        for (File file : entries) {
            checkCanceled();
            JSONObject item = libraryItem(file);
            if (item != null) result.put(item);
        }
        return result;
    }

    private static JSONObject libraryItem(File file) {
        if (!file.isFile() || file.length() > MAX_ARTICLE_BYTES) return null;
        try (JsonReader reader = new JsonReader(new InputStreamReader(
                new AtomicFile(file).openRead(), StandardCharsets.UTF_8))) {
            JSONObject item = new JSONObject();
            String url = "";
            String kind = "";
            reader.beginObject();
            while (reader.hasNext()) {
                switch (reader.nextName()) {
                    case "url" -> url = reader.nextString();
                    case "kind" -> kind = reader.nextString();
                    case "title" -> item.put("title", reader.nextString());
                    case "pageCount" -> item.put("pageCount", reader.nextInt());
                    case "imageOnly" -> item.put("imageOnly", reader.nextBoolean());
                    default -> reader.skipValue();
                }
            }
            reader.endObject();
            if (!"pdf".equals(kind) || !file.getName().equals(articleId(url) + ".json")) return null;
            return item.put("url", url).put("imageOnly", item.optBoolean("imageOnly"))
                    .put("updatedAt", file.lastModified());
        } catch (ReadException | IOException | JSONException | IllegalStateException | NumberFormatException failure) {
            return null;
        }
    }

    static JSONObject readPage(Context context, String url, int page, String password) throws ReadException {
        if (!isSupported()) throw unsupported();
        File source = new File(libraryDirectory(context), articleId(url) + ".pdf");
        if (!source.isFile() || source.length() > MAX_FILE_BYTES) throw missing();
        if (page < 1 || page > MAX_PAGES) throw pageMissing();
        checkCanceled();
        try (ParcelFileDescriptor file = ParcelFileDescriptor.open(source, ParcelFileDescriptor.MODE_READ_ONLY)) {
            return Build.VERSION.SDK_INT >= 35
                    ? PlatformPdf.render(file, page, password)
                    : ExtensionPdf.render(file, page, password);
        } catch (SecurityException failure) {
            throw passwordRequired(password);
        } catch (IOException | JSONException | RuntimeException failure) {
            throw new ReadException("pdf_invalid", "无法打开这张 PDF 页面图像，请尝试重新导入文件。");
        } catch (LinkageError failure) {
            throw unsupported();
        }
    }

    private static String articleId(String url) throws ReadException {
        if (url == null || !url.startsWith(URL_PREFIX) || url.length() != URL_PREFIX.length() + 36) throw missing();
        String id = url.substring(URL_PREFIX.length());
        try {
            if (UUID.fromString(id).toString().equals(id)) return id;
        } catch (IllegalArgumentException ignored) {
            // The native bridge only accepts canonical generated identifiers.
        }
        throw missing();
    }

    private static String documentTitle(ContentResolver resolver, Uri uri, ImportControl control) {
        String fallback = "未命名 PDF";
        try (Cursor metadata = resolver.query(uri, new String[]{OpenableColumns.DISPLAY_NAME},
                null, null, null, control.signal)) {
            if (metadata == null || !metadata.moveToFirst()) return fallback;
            int column = metadata.getColumnIndex(OpenableColumns.DISPLAY_NAME);
            String title = column < 0 ? null : metadata.getString(column);
            if (title == null) return fallback;
            title = title.replace('\\', '/');
            title = CONTROL.matcher(title.substring(title.lastIndexOf('/') + 1)).replaceAll("")
                    .replace('\r', ' ').replace('\n', ' ').replace('\t', ' ').trim();
            if (title.length() >= 4 && title.regionMatches(true, title.length() - 4, ".pdf", 0, 4)) {
                title = title.substring(0, title.length() - 4).trim();
            }
            if (title.length() > 160) title = title.substring(0, safeBoundary(title, 160)).trim();
            return title.isEmpty() ? fallback : title;
        } catch (OperationCanceledException failure) {
            throw failure;
        } catch (RuntimeException failure) {
            return fallback;
        }
    }

    private static JSONObject readDocument(Context context, ContentResolver resolver, Uri uri, String title,
                                           String password, IntConsumer progress, ImportControl control)
            throws IOException, JSONException, ReadException {
        try (ParcelFileDescriptor input = resolver.openFileDescriptor(uri, "r", control.signal)) {
            if (input != null) {
                long size = input.getStatSize();
                if (size > MAX_FILE_BYTES) throw fileTooLarge();
                if (size >= 0) return extract(input, title, password, false, progress, control);
                try (InputStream stream = new ParcelFileDescriptor.AutoCloseInputStream(
                        ParcelFileDescriptor.dup(input.getFileDescriptor()))) {
                    return stage(context, stream, title, password, progress, control);
                }
            }
        } catch (FileNotFoundException ignored) {
            // Some documents can be read as a stream only.
        }
        try (InputStream stream = openStream(resolver, uri, control)) {
            return stage(context, stream, title, password, progress, control);
        }
    }

    private static InputStream openStream(ContentResolver resolver, Uri uri, ImportControl control)
            throws IOException {
        AssetFileDescriptor asset = resolver.openAssetFileDescriptor(uri, "r", control.signal);
        if (asset == null) throw new FileNotFoundException();
        try {
            return asset.createInputStream();
        } catch (IOException | RuntimeException failure) {
            asset.close();
            throw failure;
        }
    }

    private static JSONObject stage(Context context, InputStream stream, String title,
                                    String password, IntConsumer progress, ImportControl control)
            throws IOException, JSONException, ReadException {
        File staging = File.createTempFile("reader-pdf-", ".tmp", context.getCacheDir());
        try (FileOutputStream copy = new FileOutputStream(staging);
             ParcelFileDescriptor input = ParcelFileDescriptor.open(staging, ParcelFileDescriptor.MODE_READ_ONLY)) {
            // The open descriptors remain valid after unlinking, including if the app process is killed.
            staging.delete();
            copyDocument(stream, copy, control);
            return extract(input, title, password, false, progress, control);
        } finally {
            staging.delete();
        }
    }

    private static void copyDocument(InputStream stream, FileOutputStream copy, ImportControl control)
            throws IOException, ReadException {
        byte[] buffer = new byte[32 * 1024];
        long total = 0;
        control.reading = stream;
        try {
            while (true) {
                control.check();
                int count = stream.read(buffer);
                if (count == -1) break;
                control.check();
                total += count;
                if (total > MAX_FILE_BYTES) throw fileTooLarge();
                copy.write(buffer, 0, count);
            }
        } finally {
            control.reading = null;
        }
    }

    private static JSONObject extract(ParcelFileDescriptor input, String title, String password,
                                      boolean imageOnly, IntConsumer progress, ImportControl control)
            throws ReadException, JSONException {
        control.check();
        // The renderer owns its descriptor. Keep the provider's descriptor tied to the caller's scope.
        try (ParcelFileDescriptor owned = ParcelFileDescriptor.dup(input.getFileDescriptor())) {
            if (Build.VERSION.SDK_INT >= 35) {
                return PlatformPdf.extract(owned, title, password, imageOnly, progress, control);
            }
            return ExtensionPdf.extract(owned, title, password, imageOnly, progress, control);
        } catch (SecurityException failure) {
            control.check();
            throw passwordRequired(password);
        } catch (IOException | RuntimeException failure) {
            control.check();
            throw new ReadException("pdf_invalid", "无法打开这个 PDF，请确认文件完整且可以在 PDF 阅读器中打开。");
        } catch (LinkageError failure) {
            throw unsupported();
        }
    }

    @TargetApi(35)
    private static final class PlatformPdf {
        static JSONObject extract(ParcelFileDescriptor file, String title, String password,
                                  boolean imageOnly, IntConsumer progress, ImportControl control)
                throws IOException, JSONException, ReadException {
            try (PdfRenderer renderer = new PdfRenderer(file, loadParams(password))) {
                return collect(title, renderer.getPageCount(), imageOnly, progress, control, index -> {
                    try (PdfRenderer.Page page = renderer.openPage(index)) {
                        return page.getTextContents();
                    }
                });
            }
        }

        static JSONObject render(ParcelFileDescriptor file, int page, String password)
                throws IOException, JSONException, ReadException {
            try (PdfRenderer renderer = new PdfRenderer(file, loadParams(password))) {
                if (page > renderer.getPageCount()) throw pageMissing();
                try (PdfRenderer.Page current = renderer.openPage(page - 1)) {
                    return encodePage(page, current.getWidth(), current.getHeight(), (bitmap, matrix) ->
                            current.render(bitmap, null, matrix, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY));
                }
            }
        }
    }

    @SuppressLint("NewApi")
    private static final class ExtensionPdf {
        static JSONObject extract(ParcelFileDescriptor file, String title, String password,
                                  boolean imageOnly, IntConsumer progress, ImportControl control)
                throws IOException, JSONException, ReadException {
            try (PdfRendererPreV renderer = new PdfRendererPreV(file, loadParams(password))) {
                return collect(title, renderer.getPageCount(), imageOnly, progress, control, index -> {
                    try (PdfRendererPreV.Page page = renderer.openPage(index)) {
                        return page.getTextContents();
                    }
                });
            }
        }

        static JSONObject render(ParcelFileDescriptor file, int page, String password)
                throws IOException, JSONException, ReadException {
            try (PdfRendererPreV renderer = new PdfRendererPreV(file, loadParams(password))) {
                if (page > renderer.getPageCount()) throw pageMissing();
                try (PdfRendererPreV.Page current = renderer.openPage(page - 1)) {
                RenderParams params = new RenderParams.Builder(RenderParams.RENDER_MODE_FOR_DISPLAY).build();
                    return encodePage(page, current.getWidth(), current.getHeight(), (bitmap, matrix) ->
                            current.render(bitmap, null, matrix, params));
                }
            }
        }
    }

    @SuppressLint("NewApi")
    private static LoadParams loadParams(String password) {
        return new LoadParams.Builder().setPassword(password == null || password.isEmpty() ? null : password).build();
    }

    private static JSONObject encodePage(int page, int sourceWidth, int sourceHeight,
                                         BiConsumer<Bitmap, Matrix> render)
            throws JSONException, ReadException {
        if (sourceWidth <= 0 || sourceHeight <= 0) throw pageMissing();
        for (int edge = MAX_RASTER_EDGE; edge >= 300; edge /= 2) {
            checkCanceled();
            float scale = (float) edge / Math.max(sourceWidth, sourceHeight);
            int width = Math.max(1, Math.round(sourceWidth * scale));
            int height = Math.max(1, Math.round(sourceHeight * scale));
            Bitmap bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
            try {
                bitmap.eraseColor(Color.WHITE);
                Matrix matrix = new Matrix();
                matrix.setScale(scale, scale);
                render.accept(bitmap, matrix);
                ByteArrayOutputStream output = new ByteArrayOutputStream();
                if (bitmap.compress(Bitmap.CompressFormat.PNG, 100, output) && output.size() <= MAX_RASTER_BYTES) {
                    return new JSONObject().put("page", page).put("width", width).put("height", height)
                            .put("image", "data:image/png;base64," + Base64.encodeToString(output.toByteArray(), Base64.NO_WRAP));
                }
            } finally {
                bitmap.recycle();
            }
        }
        throw new ReadException("pdf_page_too_large", "这一页的图像过大，无法在阅读器中打开。");
    }

    @SuppressLint("NewApi")
    private static JSONObject collect(String title, int pageCount, boolean imageOnly, IntConsumer progress,
                                      ImportControl control, IntFunction<List<PdfPageTextContent>> readPage)
            throws JSONException, ReadException {
        if (pageCount > MAX_PAGES) throw new ReadException("pdf_too_large", "PDF 最多支持 300 页，请分成几份后导入。");
        if (pageCount < 1) throw pageMissing();
        JSONArray blocks = new JSONArray();
        if (imageOnly) {
            for (int page = 1; page <= pageCount; page++) {
                control.check();
                blocks.put(pageHeading(page));
                blocks.put(block("pdf-page-" + page + "-image", "pdf-image", "", page).put("skipTranslation", true));
                reportPage(progress, page, pageCount);
            }
            return article(title, pageCount, blocks).put("imageOnly", true);
        }
        int textLength = 0;
        boolean hasText = false;
        for (int index = 0; index < pageCount; index++) {
            control.check();
            int page = index + 1;
            String pageId = "pdf-page-" + page;
            blocks.put(pageHeading(page));
            int paragraph = 0;
            for (PdfPageTextContent content : readPage.apply(index)) {
                control.check();
                String raw = content.getText();
                if (raw.length() > MAX_TEXT_LENGTH - textLength) throw tooMuchText();
                textLength += raw.length();
                String text = CONTROL.matcher(raw).replaceAll("").replace("\r\n", "\n").replace('\r', '\n');
                for (String part : PARAGRAPH_BREAK.split(text)) {
                    String paragraphText = WRAPPING_SPACE.matcher(part).replaceAll(" ").trim();
                    for (int start = 0; start < paragraphText.length(); ) {
                        int end = paragraphEnd(paragraphText, start);
                        String excerpt = paragraphText.substring(start, end).trim();
                        blocks.put(block(pageId + "-" + (++paragraph), "paragraph", excerpt, page));
                        if (blocks.length() > MAX_BLOCKS) throw tooMuchText();
                        start = end;
                        while (start < paragraphText.length() && paragraphText.charAt(start) == ' ') start++;
                    }
                }
            }
            if (paragraph == 0) {
                blocks.put(block(pageId + "-empty", "paragraph", "本页没有可提取的文字。", page).put("skipTranslation", true));
            } else {
                hasText = true;
            }
            reportPage(progress, page, pageCount);
        }
        if (!hasText) throw new ReadException("pdf_no_text", "这份 PDF 可能是扫描件，暂未识别到可提取的文字。");
        return article(title, pageCount, blocks);
    }

    private static JSONObject article(String title, int pageCount, JSONArray blocks) throws JSONException {
        return new JSONObject().put("kind", "pdf").put("source", "本地 PDF").put("title", title)
                .put("author", "").put("detail", "本地 PDF · " + pageCount + " 页").put("pageCount", pageCount)
                .put("blocks", blocks).put("footnotes", new JSONArray()).put("comments", new JSONArray());
    }

    private static JSONObject pageHeading(int page) throws JSONException {
        return block("pdf-page-" + page, "heading", "第 " + page + " 页", page)
                .put("level", 2).put("skipTranslation", true);
    }

    private static void reportPage(IntConsumer progress, int page, int total) {
        int percent = 1 + 98 * page / total;
        if (page == 1 || percent > 1 + 98 * (page - 1) / total) progress.accept(percent);
    }

    private static int paragraphEnd(String text, int start) {
        int end = start + MAX_PARAGRAPH_LENGTH;
        if (text.length() <= end) return text.length();
        for (int index = end - 1; index >= start + MAX_PARAGRAPH_LENGTH / 2; index--) {
            char ch = text.charAt(index);
            if (Character.isWhitespace(ch) || "。！？.!?；;".indexOf(ch) >= 0) return index + 1;
        }
        return safeBoundary(text, end);
    }

    private static int safeBoundary(String text, int length) {
        return Character.isHighSurrogate(text.charAt(length - 1)) ? length - 1 : length;
    }

    private static JSONObject block(String id, String kind, String text, int page) throws JSONException {
        return new JSONObject().put("id", id).put("kind", kind).put("text", text).put("page", page);
    }

    private static synchronized void publish(Context context, String id, File metadata, File original)
            throws ReadException {
        File directory = libraryDirectory(context);
        if (!directory.isDirectory() && !directory.mkdirs() && !directory.isDirectory()) throw storageError();
        File[] entries = directory.listFiles((parent, name) -> name.endsWith(".json") || name.endsWith(".pdf"));
        if (entries == null) throw storageError();
        int articles = 0;
        long used = metadata.length() + (original == null ? 0 : original.length());
        for (File file : entries) {
            used += file.length();
            if (file.getName().endsWith(".json")) articles++;
        }
        if (articles >= MAX_LIBRARY_FILES || used > MAX_LIBRARY_BYTES) {
            throw new ReadException("pdf_storage_full", "阅读器的本地 PDF 存储已满，原有文章仍可打开。");
        }
        File source = original == null ? null : new File(directory, id + ".pdf");
        File articlePath = new File(directory, id + ".json");
        if (articlePath.exists() || source != null && source.exists()) throw storageError();
        boolean sourcePublished = false;
        try {
            if (source != null) {
                if (!original.renameTo(source)) throw storageError();
                sourcePublished = true;
            }
            // The library only reads numbered JSON entries, so the final rename is the publication point.
            if (!metadata.renameTo(articlePath)) throw storageError();
            sourcePublished = false;
        } finally {
            if (sourcePublished) source.delete();
        }
    }

    static final class PreparedArticle implements AutoCloseable {
        private final String id;
        final JSONObject article;
        private final File metadata;
        private final File original;

        PreparedArticle(String id, JSONObject article, File metadata, File original) {
            this.id = id;
            this.article = article;
            this.metadata = metadata;
            this.original = original;
        }

        void publish(Context context) throws ReadException {
            PdfArticles.publish(context, id, metadata, original);
        }

        @Override public void close() {
            metadata.delete();
            if (original != null) original.delete();
        }
    }

    static final class ImportControl {
        private final CancellationSignal signal = new CancellationSignal();
        private volatile boolean canceled;
        private volatile InputStream reading;

        void markCanceled() { canceled = true; }

        void stopProviderIo() {
            InputStream stream = reading;
            try {
                if (stream != null) stream.close();
            } catch (IOException ignored) {
                // The provider can already have closed its stream after interruption.
            } finally {
                signal.cancel();
            }
        }

        void check() throws ReadException {
            if (canceled || Thread.currentThread().isInterrupted()) throw canceled();
        }
    }

    private static File libraryDirectory(Context context) {
        return new File(context.getNoBackupFilesDir(), "pdf-articles");
    }

    private static void checkCanceled() throws ReadException {
        if (Thread.currentThread().isInterrupted()) throw canceled();
    }

    private static ReadException canceled() {
        return new ReadException("canceled", "已取消导入。");
    }

    static ReadException unsupported() {
        return new ReadException("pdf_unsupported", "当前系统没有 PDF 文字提取功能，请更新 Android 系统或 Google Play 系统组件。");
    }

    private static ReadException missing() {
        return new ReadException("pdf_missing", "这份 PDF 没有保存在当前设备，请重新导入原文件。");
    }

    private static ReadException pageMissing() {
        return new ReadException("pdf_page_missing", "这份 PDF 中没有该页，请选择有效页码。");
    }

    private static ReadException passwordRequired(String password) {
        if (password == null || password.isEmpty()) {
            return new ReadException("pdf_password", "该 PDF 需要密码，请输入打开文件用的密码。");
        }
        return new ReadException("pdf_bad_password", "密码错误，请重试。");
    }

    private static ReadException fileTooLarge() {
        return new ReadException("pdf_too_large", "PDF 文件最大支持 50 MB，请压缩或拆分后再导入。");
    }

    private static ReadException tooMuchText() {
        return new ReadException("pdf_too_large", "PDF 文字量过大，请拆分成几份后再导入。");
    }

    private static ReadException storageError() {
        return new ReadException("pdf_storage", "无法保存 PDF 的文字，请检查平板剩余存储空间后重试。");
    }

    static final class ReadException extends Exception {
        final String code;

        ReadException(String code, String message) {
            super(message);
            this.code = code;
        }
    }
}
