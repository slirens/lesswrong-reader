package com.lesswrongreader;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import org.jsoup.Connection;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.nodes.Node;
import org.jsoup.nodes.TextNode;
import org.jsoup.parser.Parser;
import org.jsoup.safety.Safelist;
import org.jsoup.select.Elements;

import java.io.IOException;
import java.net.SocketTimeoutException;
import java.net.URI;
import java.net.URISyntaxException;
import java.net.URLEncoder;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Fetches public documents and converts article content to safe reader blocks. */
public final class ArticleRepository {
    private static final String LESSWRONG = "https://www.lesswrong.com/";
    private static final String FRONT_PAGE_QUERY = "{ClassicFrontpagePosts(settings:{filterSettings:{}},limit:15)"
            + "{results{post{_id slug title postedAt user{displayName}}}}}";
    private static final long FEED_TTL_NANOS = TimeUnit.MINUTES.toNanos(5);
    private static final Object FEED_LOCK = new Object();
    private static volatile FeedSnapshot cachedFeed;
    private static final String[] LESSWRONG_BODIES = {".PostsPage-postContent", ".PostBody-postContent",
            ".PostBody-root .ContentStyles-content", ".PostsPagePostContent-root", ".PostBody-root"};
    private static final String EXTRANEOUS = "script, style, template, noscript, nav, aside, footer, "
            + "form, button, [hidden], [aria-hidden=true], [role=navigation], .share-buttons, "
            + ".related-posts, .advertisement, .newsletter-signup, .CommentsListSection-root";
    private static final String FOOTNOTE = "li[id^=fn], li[id^=footnote], li[data-footnote-id], "
            + "[data-footnote-definition][id], .footnotes li[id], .footnote-list li[id], "
            + "[data-footnotes] li[id]";
    private static final String FOOTNOTE_CONTAINER = ".footnotes, .footnote-list, .footnotes-list, "
            + "[data-footnotes], [data-footnote-section], [role=doc-endnotes]";
    private static final String COMMENT = ".CommentsItem-root, [data-comment-id]";
    private static final String COMMENT_THREAD = ".comments-node-root, .CommentsNode-root, [data-comment-id]";
    private static final String COMMENT_FIELDS = "_id postId parentCommentId parentAnswerId "
            + "postedAt contents{html} user{displayName} deleted deletedPublic draft rejected hideAuthor baseScore answer";
    private static final int COMMENT_PAGE_SIZE = 160;
    private static final Set<String> COMMENT_VIEWS = new HashSet<>(java.util.Arrays.asList(
            "postCommentsTop", "postCommentsNew", "postCommentsOld", "postCommentsBest",
            "postCommentsRecentReplies", "postCommentsMagic", "postLWComments"));
    private static final Pattern PUBLIC_COMMENT_COUNT =
            Pattern.compile("(?i)\\b([\\d,]+)\\s+comments?\\b");
    private static final String QUERY_PAYLOAD = "window.__lwSsrGql.inject(";
    private static final String FORMULA = "math[display=block], .math-display, .math-block, "
            + ".katex-display, .MathJax_Display, mjx-container[display=true]";
    private static final Pattern FOOTNOTE_FRAGMENT = Pattern.compile("(?i)^(?:fn|footnote)[a-z0-9_.:-]*$");
    private static final Pattern POST_PATH = Pattern.compile("^/posts/([A-Za-z0-9]+)(?:/[^/]*)?/?$");
    private static final Pattern SEQUENCE_POST_PATH = Pattern.compile("^/s/[^/]+/p/([A-Za-z0-9]+)/?$");
    private static final Pattern COMMENT_SCORE = Pattern.compile("^[+-]?\\d+$");
    private static final Safelist SAFE_HTML = new Safelist()
            .addTags("a", "b", "blockquote", "br", "caption", "code", "dd", "del", "div", "dl",
                    "dt", "em", "figcaption", "figure", "hr", "i", "img", "kbd", "li", "mark",
                    "ol", "p", "pre", "q", "s", "samp", "small", "span", "strong", "sub", "sup",
                    "table", "tbody", "td", "tfoot", "th", "thead", "tr", "u", "ul", "var",
                    "h1", "h2", "h3", "h4", "h5", "h6", "math", "mrow", "mi", "mo", "mn",
                    "mtext", "msup", "msub", "msubsup", "mfrac", "msqrt", "mroot", "mover",
                    "munder", "munderover", "mtable", "mtr", "mtd", "mspace", "semantics")
            .addAttributes("a", "href", "title")
            .addAttributes("img", "src", "alt", "title")
            .addAttributes("math", "display")
            .addAttributes("ol", "start")
            .addAttributes("td", "colspan", "rowspan")
            .addAttributes("th", "colspan", "rowspan", "scope")
            .addProtocols("a", "href", "https", "http", "#")
            .addProtocols("img", "src", "https", "http")
            .preserveRelativeLinks(true);

    private ArticleRepository() {}

    private static final class FeedSnapshot {
        private final long receivedAt = System.nanoTime();
        private final String entries;

        private FeedSnapshot(JSONArray entries) {
            this.entries = entries.toString();
        }

        private boolean fresh() {
            return System.nanoTime() - receivedAt < FEED_TTL_NANOS;
        }

        private JSONArray copy() throws JSONException {
            return new JSONArray(entries);
        }
    }

    public static JSONObject loadArticle(String url) throws Exception {
        Document document = fetch(url).parse();
        return parseArticle(document, document.location());
    }

    public static JSONArray loadFeed() throws Exception {
        return loadFeed(false);
    }

    public static JSONArray loadFeed(boolean force) throws Exception {
        FeedSnapshot observed = cachedFeed;
        if (!force && observed != null && observed.fresh()) {
            return observed.copy();
        }
        synchronized (FEED_LOCK) {
            FeedSnapshot current = cachedFeed;
            if (current != null && (current != observed || (!force && current.fresh()))) {
                return current.copy();
            }
            try {
                JSONArray updated = fetchFeed();
                cachedFeed = new FeedSnapshot(updated);
                return updated;
            } catch (IOException | JSONException failure) {
                if (!force && current != null) {
                    return current.copy();
                }
                throw failure;
            }
        }
    }

    private static JSONArray fetchFeed() throws IOException, JSONException {
        Exception queryError = null;
        try {
            String url = LESSWRONG + "graphql?query=" + URLEncoder.encode(FRONT_PAGE_QUERY, "UTF-8");
            JSONArray homepage = parseFeedQuery(new JSONObject(fetch(url, 4_500, 128 * 1024, true).body()));
            if (homepage.length() > 0) {
                return homepage;
            }
        } catch (IOException | JSONException error) {
            queryError = error;
        }

        Exception homepageError = null;
        try {
            Document document = fetch(LESSWRONG, 6_000, 4 * 1024 * 1024, false).parse();
            JSONArray homepage = parseHomepage(document);
            if (homepage.length() > 0) {
                return homepage;
            }
        } catch (IOException | JSONException error) {
            homepageError = error;
        }
        try {
            Connection.Response response = fetch(LESSWRONG + "feed.xml?view=frontpage", 4_000,
                    4 * 1024 * 1024, false);
            Document document = Jsoup.parse(response.body(), response.url().toString(), Parser.xmlParser());
            JSONArray feed = parseRss(document);
            if (feed.length() > 0) {
                return feed;
            }
            throw new IOException("LessWrong 暂无可显示的文章。");
        } catch (IOException | JSONException error) {
            if (queryError != null) {
                error.addSuppressed(queryError);
            }
            if (homepageError != null) {
                error.addSuppressed(homepageError);
            }
            throw error;
        }
    }

    private static Connection.Response fetch(String url) throws IOException {
        return fetch(url, 15_000, 12 * 1024 * 1024, false);
    }

    static Connection.Response fetch(String url, int timeout, int maximumBytes, boolean json)
            throws IOException {
        String current = webAddress(url);
        if (current.isEmpty()) {
            throw new IOException("请输入有效的 HTTP 或 HTTPS 网页地址。");
        }
        long deadline = System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(timeout);
        for (int redirects = 0; redirects <= 5; redirects++) {
            long remaining = TimeUnit.NANOSECONDS.toMillis(deadline - System.nanoTime());
            if (remaining <= 0) {
                throw new SocketTimeoutException("网页加载超时。");
            }
            Connection.Response response = Jsoup.connect(current)
                    .userAgent("Mozilla/5.0 (Android) AppleWebKit/537.36 Chrome/131.0 Mobile Safari/537.36")
                    .header("Accept", json ? "application/json"
                            : "text/html,application/xhtml+xml,application/rss+xml;q=0.9,*/*;q=0.1")
                    .ignoreContentType(json)
                    .timeout((int) remaining)
                    .maxBodySize(maximumBytes)
                    .followRedirects(false)
                    .execute();
            int status = response.statusCode();
            if (status < 300 || status >= 400) {
                return response;
            }
            current = resolve(current, response.header("Location"));
            if (current.isEmpty()) {
                throw new IOException("网页返回了无效的跳转地址。");
            }
        }
        throw new IOException("网页跳转次数过多。");
    }

    public static boolean isLessWrongHomepage(String url) {
        if (!isLessWrong(url)) {
            return false;
        }
        String path = URI.create(webAddress(url)).getRawPath();
        return path == null || path.isEmpty() || path.equals("/");
    }

    static JSONArray parseFeedQuery(JSONObject payload) throws JSONException {
        JSONArray posts = payload.getJSONObject("data").getJSONObject("ClassicFrontpagePosts").getJSONArray("results");
        JSONArray feed = new JSONArray();
        Set<String> ids = new HashSet<>();
        for (int i = 0; i < posts.length(); i++) {
            JSONObject row = posts.optJSONObject(i);
            JSONObject post = row == null ? null : row.optJSONObject("post");
            if (post == null) {
                continue;
            }
            String id = post.optString("_id");
            if (!id.matches("[A-Za-z0-9]+")) {
                continue;
            }
            String slug = post.optString("slug");
            String url = LESSWRONG + "posts/" + id + (slug.matches("[A-Za-z0-9_-]+") ? "/" + slug : "");
            JSONObject user = post.optJSONObject("user");
            String author = user == null ? "" : user.optString("displayName");
            String when = post.optString("postedAt");
            if (when.length() >= 10) {
                when = when.substring(0, 10);
            }
            addFeedItem(feed, ids, url, post.optString("title").trim(), joinDetail(author, when));
        }
        return feed;
    }

    static JSONObject parseArticle(Document document, String url) throws IOException, JSONException {
        boolean lessWrong = isLessWrong(url);
        Element content = findContent(document, lessWrong);
        if (content == null) {
            throw new IOException("这个网页没有可提取的文章正文。");
        }
        String title = firstNonEmpty(meta(document, "citation_title"),
                text(document.selectFirst(".PostsPageTitle-root, [itemprop=headline], article h1")),
                meta(document, "og:title"), text(document.selectFirst("main h1, h1")),
                document.title());
        String author = firstNonEmpty(
                meta(document, "author"), meta(document, "citation_author"),
                text(document.selectFirst(".PostsAuthors-root, .LWPostsPageHeader-authors, "
                        + "[itemprop=author], [rel=author], a[class*=PostsPagePostHeader-author]")),
                lessWrong ? text(document.selectFirst("[class*=PostsPagePostHeader] a[href^=/users/]")) : "");
        Element date = lessWrong ? document.selectFirst(".PostsPageDate-date, .PostsPageDate-root, "
                + ".LWPostsPageHeader-date") : null;
        if (date == null) {
            date = document.selectFirst("time[itemprop=datePublished], article header time, article time");
        }
        String when = firstNonEmpty(text(date), attr(date, "datetime"),
                meta(document, "article:published_time"), meta(document, "datePublished"));
        if (when.matches("^\\d{4}-\\d{2}-\\d{2}T.*$")) {
            when = when.substring(0, 10);
        }
        String readTime = text(document.selectFirst(".ReadTime-root, [class*=PostsPagePostHeader-readTime]"));

        Element body = content.clone();
        JSONArray footnotes = extractFootnotes(body, url);
        body.select(EXTRANEOUS).remove();
        JSONArray blocks = new JSONArray();
        addBlocks(body, url, blocks, new HashSet<>());
        if (blocks.length() == 0) {
            throw new IOException("这个网页没有可提取的文章正文。");
        }
        JSONObject article = new JSONObject()
                .put("url", url)
                .put("title", title)
                .put("author", author)
                .put("detail", joinDetail(when, readTime))
                .put("blocks", blocks)
                .put("footnotes", footnotes)
                .put("comments", new JSONArray());
        if (lessWrong) {
            appendInitialComments(document, url, article);
            JSONObject series = new JSONObject();
            addSeriesLink(series, "previous", url, document.selectFirst(
                    ".PostsPagePostFooter-bottomNavigation .BottomNavigation-prevPost a[href], "
                            + ".PostsPagePostFooter-bottomNavigation a.BottomNavigation-prevPost[href]"));
            addSeriesLink(series, "next", url, document.selectFirst(
                    ".PostsPagePostFooter-bottomNavigation .BottomNavigation-nextPost a[href], "
                            + ".PostsPagePostFooter-bottomNavigation a.BottomNavigation-nextPost[href]"));
            if (series.length() > 0) article.put("series", series);
        }
        return article;
    }

    private static void addSeriesLink(JSONObject series, String direction, String article, Element link)
            throws JSONException {
        String destination = resolve(article, attr(link, "href"));
        if (!isLessWrong(destination)) return;
        String path = URI.create(destination).getPath();
        if (path == null || !path.matches("/s/[^/]+/p/[^/]+(?:/[^/]+)?/?")) return;
        String title = firstNonEmpty(text(link.selectFirst(".BottomNavigationItem-postTitle")), text(link));
        if (!title.isEmpty()) series.put(direction, new JSONObject().put("url", destination).put("title", title));
    }

    private static Element findContent(Document document, boolean lessWrong) {
        if (lessWrong) {
            for (String selector : LESSWRONG_BODIES) {
                Element target = document.selectFirst(selector);
                if (hasArticleContent(target, 1)) {
                    return target;
                }
            }
        }
        String[] selectors = {"[itemprop=articleBody]", "article .entry-content, article .post-content",
                "article, [role=article]", "main .entry-content, main .post-content, main .article-content",
                "main, [role=main]"};
        for (String selector : selectors) {
            Element longest = null;
            int best = -1;
            for (Element candidate : document.select(selector)) {
                if (!hasArticleContent(candidate, selector.equals("main, [role=main]") ? 80 : 1)) {
                    continue;
                }
                int paragraphLength = candidate.select("p, blockquote, pre, li, table").text().length();
                if (paragraphLength > best) {
                    best = paragraphLength;
                    longest = candidate;
                }
            }
            if (longest != null) {
                return longest;
            }
        }
        return null;
    }

    private static boolean hasArticleContent(Element candidate, int minimumLength) {
        return candidate != null && (candidate.select("p, blockquote, pre, li, table").text().length() >= minimumLength
                || candidate.selectFirst("p img, figure img, " + FORMULA) != null);
    }

    private static JSONArray extractFootnotes(Element body, String url) throws JSONException {
        JSONArray notes = new JSONArray();
        Set<String> seen = new HashSet<>();
        for (Element note : body.select(FOOTNOTE)) {
            String id = firstNonEmpty(note.id(), note.attr("data-footnote-id"));
            if (id.isEmpty() || !seen.add(id)) {
                continue;
            }
            Element copy = note.clone();
            copy.select("a.footnote-backref, a[data-footnote-backref], a[role=doc-backlink], "
                    + "[data-footnote-back-link], a[href^=#fnref], a[href^=#footnote-ref]").remove();
            notes.put(new JSONObject().put("id", id).put("text", copy.text()).put("html", safeHtml(copy, url)));
            note.remove();
        }
        body.select(FOOTNOTE_CONTAINER).remove();
        return notes;
    }

    private static void addBlocks(Element parent, String url, JSONArray blocks, Set<String> ids)
            throws JSONException {
        Element inline = new Element("p");
        for (Node child : parent.childNodes()) {
            if (child instanceof TextNode) {
                inline.appendChild(child.clone());
                continue;
            }
            if (!(child instanceof Element)) {
                continue;
            }
            Element element = (Element) child;
            String tag = element.normalName();
            String kind = blockKind(element, tag);
            if (kind != null) {
                appendBlock(inline, "paragraph", url, blocks, ids);
                inline.empty();
                appendBlock(element, kind, url, blocks, ids);
            } else if (element.isBlock()) {
                appendBlock(inline, "paragraph", url, blocks, ids);
                inline.empty();
                addBlocks(element, url, blocks, ids);
            } else {
                inline.appendChild(element.clone());
            }
        }
        appendBlock(inline, "paragraph", url, blocks, ids);
    }

    private static String blockKind(Element element, String tag) {
        if (element.is(FORMULA) || (tag.equals("p") && element.childrenSize() == 1
                && element.ownText().isEmpty() && element.child(0).is(FORMULA))) {
            return "formula";
        }
        if (tag.length() == 2 && tag.charAt(0) == 'h' && tag.charAt(1) >= '1' && tag.charAt(1) <= '6') {
            return "heading";
        }
        switch (tag) {
            case "p":
                return element.ownText().isEmpty() && element.childrenSize() == 1
                        && element.child(0).is("img, picture, a:has(img)") ? "figure" : "paragraph";
            case "blockquote":
                return "quote";
            case "pre":
                return "code";
            case "figure":
                if (element.selectFirst("table") != null) {
                    return "table";
                }
                return "figure";
            case "picture":
            case "img":
                return "figure";
            case "ul":
            case "ol":
            case "dl":
                return "list";
            case "table":
                return "table";
            default:
                return null;
        }
    }

    private static void appendBlock(Element element, String kind, String url, JSONArray blocks,
                                    Set<String> ids) throws JSONException {
        JSONObject block = new JSONObject();
        String text = element.text();
        if (kind.equals("figure")) {
            Element image = element.normalName().equals("img") ? element : element.selectFirst("img");
            String src = imageUrl(image, url);
            String caption = firstNonEmpty(text(element.selectFirst("figcaption")), text, attr(image, "alt"));
            if (src.isEmpty()) {
                if (caption.isEmpty()) {
                    return;
                }
                kind = "paragraph";
            } else {
                block.put("src", src).put("caption", caption);
            }
            text = caption;
        } else if (kind.equals("code")) {
            text = element.wholeText();
        } else if (kind.equals("formula")) {
            text = firstNonEmpty(attr(element.selectFirst("annotation[encoding=application/x-tex]"), "data-tex"),
                    text(element.selectFirst("annotation[encoding=application/x-tex]")),
                    attr(element, "data-latex"), attr(element, "data-tex"), attr(element, "aria-label"), text);
        } else if (kind.equals("list")) {
            StringBuilder items = new StringBuilder();
            for (Element item : element.children()) {
                if (items.length() > 0) {
                    items.append('\n');
                }
                items.append(item.text());
            }
            text = firstNonEmpty(items.toString(), text);
        }
        if (text.trim().isEmpty() && !block.has("src")) {
            return;
        }
        String id = firstNonEmpty(element.id(), "block-" + (blocks.length() + 1));
        if (!ids.add(id)) {
            id = "block-" + (blocks.length() + 1);
            while (!ids.add(id)) {
                id += "-";
            }
        }
        if (kind.equals("heading")) {
            block.put("level", Character.digit(element.normalName().charAt(1), 10));
        }
        blocks.put(block.put("id", id).put("kind", kind).put("text", text)
                .put("html", safeHtml(element, url)));
    }

    private static String safeHtml(Element element, String url) {
        Element copy = element.clone();
        copy.select("annotation, annotation-xml").remove();
        for (Element link : copy.select("a[href]")) {
            String href = link.attr("href").trim();
            String value = href.startsWith("#") && FOOTNOTE_FRAGMENT.matcher(href.substring(1)).matches()
                    ? href : resolve(url, href);
            if (value.isEmpty()) {
                link.removeAttr("href");
            } else {
                link.attr("href", value);
            }
        }
        for (Element image : copy.select("img")) {
            String src = imageUrl(image, url);
            if (src.isEmpty()) {
                image.removeAttr("src");
            } else {
                image.attr("src", src);
            }
        }
        Document.OutputSettings output = new Document.OutputSettings().prettyPrint(false);
        return Jsoup.clean(copy.outerHtml(), url, SAFE_HTML, output);
    }

    private static String imageUrl(Element image, String url) {
        return firstNonEmpty(resolve(url, attr(image, "src")), resolve(url, attr(image, "data-src")),
                resolve(url, attr(image, "data-original")));
    }

    private static String postId(String url) {
        if (!isLessWrong(url)) return "";
        String path = URI.create(webAddress(url)).getPath();
        if (path == null) return "";
        Matcher match = POST_PATH.matcher(path);
        if (match.matches()) return match.group(1);
        match = SEQUENCE_POST_PATH.matcher(path);
        return match.matches() ? match.group(1) : "";
    }

    private static void appendInitialComments(Document document, String url, JSONObject article)
            throws JSONException {
        String postId = postId(url);
        Map<String, JSONObject> comments = new LinkedHashMap<>();
        boolean mainThreadSeen = appendStructuredComments(document, url, postId, comments);
        appendRenderedComments(document, url, comments);
        Matcher count = PUBLIC_COMMENT_COUNT.matcher(text(document.selectFirst(
                ".CommentsListSection-commentSorting")));
        int expected = count.find() ? parseCommentCount(count.group(1)) : -1;
        if (expected >= 0) article.put("commentsTotal", Math.max(expected, comments.size()));
        article.put("comments", orderComments(comments));
        article.put("commentsPending", !postId.isEmpty()
                && (!mainThreadSeen || expected < 0 || expected > countDiscussionComments(comments)));
    }

    private static int countDiscussionComments(Map<String, JSONObject> comments) {
        int count = 0;
        for (JSONObject comment : comments.values()) {
            if (!comment.optBoolean("answer") && comment.optString("parentAnswerId").isEmpty()) count++;
        }
        return count;
    }

    private static int parseCommentCount(String value) {
        try {
            return Integer.parseInt(value.replace(",", ""));
        } catch (NumberFormatException ignored) {
            return -1;
        }
    }

    private static void appendRenderedComments(Document document, String url,
                                               Map<String, JSONObject> comments) throws JSONException {
        for (Element comment : document.select(COMMENT)) {
            Element contents = ownCommentElement(comment, ".CommentsItem-commentBody, "
                    + ".CommentsItem-contents, .CommentBody-root, .CommentBody-commentBody, "
                    + ".ContentItemBody-root, .ContentStyles-content");
            if (text(contents).isEmpty()) continue;
            Element thread = comment.closest(COMMENT_THREAD);
            String id = firstNonEmpty(comment.attr("data-comment-id"), comment.id(),
                    attr(thread, "data-comment-id"), attr(thread, "id"));
            if (id.isEmpty()) continue;
            String collapse = text(ownCommentElement(comment, ".CommentsItemMeta-collapseCharacter"));
            JSONObject existing = comments.get(id);
            if (existing != null) {
                if (!collapse.isEmpty()) existing.put("collapsed", "+".equals(collapse));
                continue;
            }
            Element authorElement = ownCommentElement(comment, ".CommentsItemMeta-username, "
                    + ".CommentsItem-author, .CommentTop-author, .CommentUserName-author");
            String author = firstNonEmpty(text(authorElement),
                    text(ownCommentElement(comment, "a[href^=/users/]")));
            Element scoreElement = ownCommentElement(comment, ".OverallVoteAxis-voteScore, "
                    + ".KarmaDisplay-root, .CommentsItem-karma, [data-score]");
            String score = firstNonEmpty(attr(scoreElement, "data-score"), text(scoreElement));
            Element ancestor = thread == null ? comment.parent() : thread.parent();
            Element parentThread = ancestor == null ? null : ancestor.closest(COMMENT_THREAD);
            String parent = firstNonEmpty(attr(parentThread, "data-comment-id"), attr(parentThread, "id"));
            JSONObject item = new JSONObject().put("id", id).put("author", author)
                    .put("text", text(contents)).put("html", safeHtml(contents, url)).put("parentId", parent);
            String postedAt = attr(ownCommentElement(comment, "time[datetime]"), "datetime");
            if (!postedAt.isEmpty()) item.put("postedAt", postedAt);
            if (COMMENT_SCORE.matcher(score).matches()) {
                try {
                    item.put("score", Integer.parseInt(score));
                } catch (NumberFormatException ignored) {
                    // The native score is optional.
                }
            }
            if (!collapse.isEmpty()) item.put("collapsed", "+".equals(collapse));
            comments.put(id, item);
        }
    }

    private static boolean appendStructuredComments(Document document, String url, String postId,
                                                     Map<String, JSONObject> comments) {
        boolean mainThreadSeen = false;
        for (Element script : document.select("script:not([src])")) {
            String source = script.data().trim();
            boolean mainThread = source.startsWith(QUERY_PAYLOAD + "\"postCommentsThreadQuery:");
            if (!mainThread && !source.startsWith(QUERY_PAYLOAD + "\"multiCommentPostsPageQuery:")) continue;
            int closing = source.endsWith(");") ? source.length() - 2 : source.endsWith(")") ? source.length() - 1 : -1;
            if (closing < 0) continue;
            try {
                // The document carries the site's public JSON payload. Nothing is evaluated as JavaScript.
                JSONArray arguments = new JSONArray("[" + source.substring(QUERY_PAYLOAD.length(), closing) + "]");
                JSONObject query = arguments.getJSONObject(1).getJSONObject("data").getJSONObject("comments");
                appendCommentResults(query.getJSONArray("results"), arguments.getJSONObject(2),
                        url, postId, comments);
                mainThreadSeen |= mainThread;
            } catch (JSONException ignored) {
                // Rendered markup and the public pagination request can fill in an unavailable payload.
            }
        }
        return mainThreadSeen;
    }

    private static void appendCommentResults(JSONArray results, JSONObject references, String url,
                                             String postId, Map<String, JSONObject> comments)
            throws JSONException {
        for (int i = 0; i < results.length(); i++) {
            JSONObject comment = reference(results.optJSONObject(i), references);
            if (comment == null || !postId.equals(comment.optString("postId"))
                    || comment.optBoolean("deleted") || comment.optBoolean("deletedPublic")
                    || comment.optBoolean("draft") || comment.optBoolean("rejected")) continue;
            String id = comment.optString("_id");
            JSONObject content = reference(comment.optJSONObject("contents"), references);
            if (id.isEmpty() || content == null || comments.containsKey(id)) continue;
            Element fragment = Jsoup.parseBodyFragment(content.optString("html"), url).body();
            String body = text(fragment);
            if (body.isEmpty() && fragment.selectFirst("img[src], math") == null) continue;
            JSONObject user = reference(comment.optJSONObject("user"), references);
            String author = user == null || comment.optBoolean("hideAuthor") ? "" : user.optString("displayName");
            String parent = firstNonEmpty(comment.optString("parentCommentId"), comment.optString("parentAnswerId"));
            JSONObject item = new JSONObject().put("id", id).put("author", author)
                    .put("text", body).put("html", safeHtml(fragment, url)).put("parentId", parent);
            String postedAt = comment.optString("postedAt");
            if (!postedAt.isEmpty()) item.put("postedAt", postedAt);
            if (comment.optBoolean("answer")) item.put("answer", true);
            String answerId = comment.optString("parentAnswerId");
            if (!answerId.isEmpty()) item.put("parentAnswerId", answerId);
            Object score = comment.opt("baseScore");
            if (score instanceof Number) {
                int value = ((Number) score).intValue();
                item.put("score", value).put("collapsed", value < -4);
            }
            comments.put(id, item);
        }
    }

    private static JSONObject reference(JSONObject value, JSONObject references) {
        return value == null || references == null || !value.has("$ref")
                ? value : references.optJSONObject(value.optString("$ref"));
    }

    private record CommentAtDepth(JSONObject comment, int depth) {}

    private static JSONArray orderComments(Map<String, JSONObject> comments) throws JSONException {
        Map<String, List<JSONObject>> children = new LinkedHashMap<>();
        for (JSONObject comment : comments.values()) {
            String parent = comment.optString("parentId");
            if (!comments.containsKey(parent) || parent.equals(comment.optString("id"))) parent = "";
            children.computeIfAbsent(parent, key -> new ArrayList<>()).add(comment);
        }
        JSONArray ordered = new JSONArray();
        Set<String> emitted = new HashSet<>();
        ArrayDeque<CommentAtDepth> stack = new ArrayDeque<>();
        // Try ordinary roots first, then any malformed cycles left in the remote payload.
        List<JSONObject> roots = new ArrayList<>(children.getOrDefault("", java.util.Collections.emptyList()));
        roots.addAll(comments.values());
        for (JSONObject root : roots) {
            if (emitted.contains(root.getString("id"))) continue;
            stack.push(new CommentAtDepth(root, 0));
            while (!stack.isEmpty()) {
                CommentAtDepth entry = stack.pop();
                String id = entry.comment().getString("id");
                if (!emitted.add(id)) continue;
                ordered.put(entry.comment().put("depth", entry.depth()));
                List<JSONObject> replies = children.get(id);
                if (replies == null) continue;
                for (int i = replies.size() - 1; i >= 0; i--) {
                    stack.push(new CommentAtDepth(replies.get(i), entry.depth() + 1));
                }
            }
        }
        return ordered;
    }

    private static JSONObject readPublicGraphql(String query, long deadline) throws IOException, JSONException {
        long remaining = TimeUnit.NANOSECONDS.toMillis(deadline - System.nanoTime());
        if (remaining <= 0 || Thread.currentThread().isInterrupted()) {
            throw new SocketTimeoutException("评论加载超时。");
        }
        String url = LESSWRONG + "graphql?query=" + URLEncoder.encode(query, "UTF-8");
        Connection.Response response = fetch(url, (int) Math.min(remaining, 12_000), 8 * 1024 * 1024, true);
        if (!isLessWrong(response.url().toString())) throw new IOException("评论数据来源无效。");
        JSONObject payload = new JSONObject(response.body());
        if (payload.optJSONArray("errors") != null) throw new IOException("官网暂无法返回该页评论。");
        return payload.getJSONObject("data");
    }

    private static String queryParameter(String url, String name) {
        String query = URI.create(webAddress(url)).getQuery();
        if (query != null) {
            for (String entry : query.split("&")) {
                if (entry.startsWith(name + "=")) return entry.substring(name.length() + 1);
            }
        }
        return "";
    }

    private static void appendPublicCommentPages(String url, String postId, String selector, long deadline,
                                                 Map<String, JSONObject> comments)
            throws IOException, JSONException {
        Set<String> fetchedIds = new HashSet<>();
        int total = -1;
        for (int offset = 0; ; ) {
            boolean first = offset == 0;
            String query = "{comments(selector:{" + selector + ":{postId:\"" + postId + "\"}},limit:"
                    + COMMENT_PAGE_SIZE + ",offset:" + offset + ",enableTotal:" + first
                    + "){totalCount results{" + COMMENT_FIELDS + "}}}";
            JSONObject commentsPayload = readPublicGraphql(query, deadline).getJSONObject("comments");
            JSONArray results = commentsPayload.getJSONArray("results");
            if (first) total = commentsPayload.optInt("totalCount", -1);
            appendCommentResults(results, null, url, postId, comments);
            int newCount = 0;
            for (int i = 0; i < results.length(); i++) {
                JSONObject result = results.optJSONObject(i);
                if (result != null && fetchedIds.add(result.optString("_id"))) newCount++;
            }
            offset += results.length();
            if (total >= 0 && offset >= total) return;
            if (total < 0 && results.length() < COMMENT_PAGE_SIZE) return;
            if (newCount == 0) throw new IOException("官网评论分页未返回后续结果。");
        }
    }

    /** Completes the public thread without blocking the first article render. */
    public static JSONObject completeComments(JSONObject article) throws JSONException {
        String url = article.optString("url");
        String postId = postId(url);
        Map<String, JSONObject> comments = new LinkedHashMap<>();
        JSONArray initial = article.optJSONArray("comments");
        if (initial != null) {
            for (int i = 0; i < initial.length(); i++) {
                JSONObject comment = initial.optJSONObject(i);
                if (comment != null && !comment.optString("id").isEmpty()) {
                    comments.put(comment.optString("id"), comment);
                }
            }
        }
        boolean error = false;
        int expected = article.optInt("commentsTotal", -1);
        if (!postId.isEmpty()) {
            long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(42);
            try {
                JSONObject post = readPublicGraphql("{post(input:{selector:{_id:\"" + postId
                        + "\"}}){result{_id question debate commentCount commentSortOrder}}}", deadline)
                        .getJSONObject("post").getJSONObject("result");
                if (!postId.equals(post.optString("_id"))) throw new IOException("官网未返回此帖子。");
                String view = queryParameter(url, "view");
                if (!COMMENT_VIEWS.contains(view)) view = post.optString("commentSortOrder");
                if (!COMMENT_VIEWS.contains(view)) view = "postCommentsTop";
                int reportedCount = post.optInt("commentCount", -1);
                expected = Math.max(expected, reportedCount);
                if (post.optBoolean("question")) {
                    appendPublicCommentPages(url, postId, "answersAndReplies", deadline, comments);
                }
                if (post.optBoolean("debate")) {
                    appendPublicCommentPages(url, postId, "debateResponses", deadline, comments);
                }
                appendPublicCommentPages(url, postId, view, deadline, comments);
            } catch (IOException | JSONException failure) {
                error = true;
            }
        }
        JSONObject result = new JSONObject().put("comments", orderComments(comments))
                .put("commentsPending", false).put("commentsError", error);
        if (expected >= 0) result.put("commentsTotal", Math.max(expected, comments.size()));
        return result;
    }

    private static Element ownCommentElement(Element comment, String selector) {
        for (Element item : comment.select(selector)) {
            if (item.closest(COMMENT) == comment) {
                return item;
            }
        }
        return null;
    }

    static JSONArray parseHomepage(Document document) throws JSONException {
        JSONArray feed = new JSONArray();
        Set<String> ids = new HashSet<>();
        Elements links = document.select(".PostsTitle-root a[href], .LWPostsItem-title a[href], "
                + ".PostsItem-title a[href], .PostsItem2-title a[href], a[class*=FeedPostCard-title][href]");
        if (links.isEmpty()) {
            links = document.select("main a[href*=/posts/], a[href^=/posts/]");
        }
        for (Element link : links) {
            Element row = link.closest(".LWPostsItem-root, .PostsItem-root, .PostsItem2-root, [class*=FeedPostCard-root]");
            String byline = text(row == null ? null : row.selectFirst(".LWPostsItem-author, "
                    + ".PostsItem-author, .PostsItem2-author, .PostsUserAndCoauthors-root"));
            String date = text(row == null ? null : row.selectFirst(".PostsItemDate-postedAt, .PostsItemDate-root, time"));
            addFeedItem(feed, ids, resolve(document.location(), link.attr("href")), link.text(), joinDetail(byline, date));
            if (feed.length() >= 30) {
                break;
            }
        }
        return feed;
    }

    private static JSONArray parseRss(Document document) throws JSONException {
        JSONArray feed = new JSONArray();
        Set<String> ids = new HashSet<>();
        for (Element item : document.select("item, entry")) {
            Element link = item.selectFirst("link");
            String href = firstNonEmpty(attr(link, "href"), text(link));
            addFeedItem(feed, ids, resolve(document.location(), href), text(item.selectFirst("title")),
                    text(item.selectFirst("pubDate, published")));
            if (feed.length() >= 30) {
                break;
            }
        }
        return feed;
    }

    private static void addFeedItem(JSONArray feed, Set<String> ids, String url, String title, String detail)
            throws JSONException {
        if (title.length() < 2 || !isLessWrong(url)) {
            return;
        }
        URI address = URI.create(url);
        Matcher post = POST_PATH.matcher(address.getPath());
        Matcher sequence = SEQUENCE_POST_PATH.matcher(address.getPath());
        String id = post.matches() ? post.group(1) : sequence.matches() ? sequence.group(1) : "";
        if (id.isEmpty() || address.getFragment() != null || !ids.add(id)) {
            return;
        }
        feed.put(new JSONObject().put("url", LESSWRONG + (post.matches() ? address.getRawPath().substring(1)
                : "posts/" + id)).put("title", title).put("detail", detail));
    }

    private static String joinDetail(String first, String second) {
        if (first.isEmpty() || second.isEmpty()) {
            return first + second;
        }
        return first + " · " + second;
    }

    private static String meta(Document document, String key) {
        return attr(document.selectFirst("meta[property=" + key + "], meta[name=" + key + "]"), "content");
    }

    private static String text(Element element) {
        return element == null ? "" : element.text().trim();
    }

    private static String attr(Element element, String name) {
        return element == null ? "" : element.attr(name).trim();
    }

    private static String firstNonEmpty(String... values) {
        for (String value : values) {
            if (value != null && !value.trim().isEmpty()) {
                return value.trim();
            }
        }
        return "";
    }

    private static boolean isLessWrong(String url) {
        String safe = webAddress(url);
        if (safe.isEmpty()) {
            return false;
        }
        String host = URI.create(safe).getHost().toLowerCase(Locale.ROOT);
        return host.equals("www.lesswrong.com") || host.equals("lesswrong.com");
    }

    private static String resolve(String base, String value) {
        if (value == null || value.trim().isEmpty()) {
            return "";
        }
        try {
            URI address = new URI(base).resolve(new URI(value.trim().replace(" ", "%20")));
            return webAddress(address.toASCIIString());
        } catch (IllegalArgumentException | URISyntaxException error) {
            return "";
        }
    }

    private static String webAddress(String url) {
        if (url == null || url.trim().isEmpty()) {
            return "";
        }
        try {
            URI address = new URI(url.trim());
            if (address.getHost() == null || address.getRawUserInfo() != null
                    || !("http".equalsIgnoreCase(address.getScheme()) || "https".equalsIgnoreCase(address.getScheme()))) {
                return "";
            }
            return address.toASCIIString();
        } catch (URISyntaxException error) {
            return "";
        }
    }
}
