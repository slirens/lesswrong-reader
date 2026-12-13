package com.lesswrongreader;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;

import java.io.IOException;
import java.net.URI;
import java.util.HashSet;
import java.util.Set;

/** Public links from the full LessWrong site menu, including its streamed event list. */
final class SiteNavigation {
    private static final URI HOME = URI.create("https://www.lesswrong.com/");
    private static final String MENU = ".TabNavigationMenu-root:not(.TabNavigationMenu-iconOnlyRoot)";
    private static final String ITEMS = ".TabNavigationMenu-divider, a.TabNavigationItem-menuItem[href], "
            + "a.SubscribeWidget-root, a.TabNavigationEventsList-eventWrapper[href], template[id]";

    private enum Destination {
        FRONT("home", "Home", "首页", "/"),
        POSTS("posts", "All Posts", "全部帖子", "/allPosts"),
        CONCEPTS("concepts", "Concepts", "概念索引", "/wikitags/all"),
        LIBRARY("library", "Library", "文库", "/library"),
        BEST("best", "Best of LessWrong", "LessWrong 精选", "/bestoflesswrong"),
        HIGHLIGHTS("highlights", "Sequence Highlights", "系列精选", "/highlights"),
        RATIONALITY("rationality", "Rationality: A-Z", "理性 A–Z", "/rationality"),
        CODEX("codex", "The Codex", "The Codex", "/codex"),
        HPMOR("hpmor", "HPMOR", "哈利·波特与理性之道", "/hpmor"),
        EVENTS("events", "Community Events", "社区活动", "/community"),
        ALBUM("album", "LW the Album", "LessWrong 专辑",
                "/posts/hrZAvpLnBTgRhNmgk/you-have-not-been-a-good-user-lesswrong-s-second-album"),
        LEADERBOARD("leaderboard", "Leaderboard", "排行榜", "/leaderboard"),
        ABOUT("about", "About", "关于 LessWrong", "/about"),
        FAQ("faq", "FAQ", "常见问题", "/faq");

        final String id, original, label, path;
        Destination(String id, String original, String label, String path) {
            this.id = id;
            this.original = original;
            this.label = label;
            this.path = path;
        }

        JSONObject link() throws JSONException {
            return row(id, label).put("url", HOME.resolve(path).toString());
        }
    }

    private SiteNavigation() {}

    static JSONArray defaults() {
        try {
            JSONArray library = new JSONArray();
            for (Destination item : new Destination[]{Destination.BEST, Destination.HIGHLIGHTS,
                    Destination.RATIONALITY, Destination.CODEX, Destination.HPMOR}) {
                library.put(item.link());
            }
            JSONArray more = new JSONArray().put(subscribe()).put(Destination.ALBUM.link())
                    .put(Destination.LEADERBOARD.link()).put(Destination.ABOUT.link()).put(Destination.FAQ.link());
            return new JSONArray().put(Destination.FRONT.link()).put(Destination.POSTS.link())
                    .put(Destination.CONCEPTS.link()).put(Destination.LIBRARY.link().put("children", library))
                    .put(Destination.EVENTS.link().put("children", new JSONArray()))
                    .put(row("more", "更多站点入口").put("children", more));
        } catch (JSONException invalidConstant) {
            throw new AssertionError(invalidConstant);
        }
    }

    static JSONArray fetch() throws IOException, JSONException {
        return parse(ArticleRepository.fetch(HOME.toString(), 7_000, 6 * 1024 * 1024, false).parse());
    }

    static JSONArray parse(Document document) throws IOException, JSONException {
        if (!isSiteUrl(document.location())) throw new IOException("站点目录来源无效。");
        Element menu = document.selectFirst(MENU);
        if (menu == null) throw new IOException("未能读取 LessWrong 站点目录。");
        JSONArray rows = new JSONArray();
        Set<String> seen = new HashSet<>();
        JSONObject group = null;
        JSONObject more = null;
        for (Element item : menu.select(ITEMS)) {
            if (item.hasClass("TabNavigationMenu-divider")) {
                if (more == null) {
                    more = row("more", "更多站点入口");
                    rows.put(more);
                }
                group = more;
            } else if (item.hasClass("SubscribeWidget-root")) {
                if (group != null && seen.add("site-subscribe")) children(group).put(subscribe());
            } else if (item.hasClass("TabNavigationEventsList-eventWrapper")) {
                addEvent(group, item, seen);
            } else if (item.normalName().equals("template")) {
                if (group != null && "events".equals(group.optString("id"))) {
                    addEventStream(document, item, group, seen, new HashSet<>());
                }
            } else {
                JSONObject link = readLink(item);
                if (link == null || !seen.add(link.getString("url"))) continue;
                if (item.hasClass("TabNavigationItem-navButton")) {
                    rows.put(link);
                    group = link;
                } else if (group != null) {
                    children(group).put(link);
                }
            }
        }
        if (rows.length() < 2 || !seen.contains(HOME.toString())) throw new IOException("站点目录暂未加载完整。");
        return rows;
    }

    private static JSONObject row(String id, String label) throws JSONException {
        return new JSONObject().put("id", id).put("label", label);
    }

    private static JSONObject subscribe() throws JSONException {
        return row("subscribe", "订阅（RSS / 邮件）").put("action", "site-subscribe");
    }

    private static JSONArray children(JSONObject group) throws JSONException {
        JSONArray entries = group.optJSONArray("children");
        if (entries == null) {
            entries = new JSONArray();
            group.put("children", entries);
        }
        return entries;
    }

    private static JSONObject readLink(Element item) throws JSONException {
        String url = siteLink(item);
        String label = item.text().trim();
        if (url.isEmpty() || label.isEmpty()) return null;
        String path = URI.create(url).getPath();
        for (Destination dest : Destination.values()) {
            if (dest.original.equalsIgnoreCase(label) || dest.path.equals(path)) {
                return row(dest.id, dest.label).put("url", url);
            }
        }
        return row(url, label).put("url", url);
    }

    private static void addEvent(JSONObject group, Element item, Set<String> seen) throws JSONException {
        if (group == null || !"events".equals(group.optString("id"))) return;
        Element title = item.selectFirst(".TabNavigationEventsList-event > span");
        String url = siteLink(item);
        if (title == null || title.text().isEmpty() || url.isEmpty()
                || !URI.create(url).getPath().startsWith("/events/") || !seen.add(url)) return;
        children(group).put(row(url, title.text()).put("url", url));
    }

    // React streams a boundary B:x or placeholder P:x as an out-of-tree element S:x.
    // Follow only the placeholders in the site menu so article markup cannot supply links.
    private static void addEventStream(Document doc, Element placeholder, JSONObject group, Set<String> seen,
                                       Set<String> visited) throws IOException, JSONException {
        String id = placeholder.id();
        if (!id.matches("[BP]:[0-9a-fA-F]+") || !visited.add(id)) return;
        Element stream = doc.getElementById("S:" + id.substring(2));
        if (stream == null) throw new IOException("社区活动目录仍在载入。");
        for (Element part : stream.select("a.TabNavigationEventsList-eventWrapper[href], template[id]")) {
            if (part.normalName().equals("template")) addEventStream(doc, part, group, seen, visited);
            else addEvent(group, part, seen);
        }
    }

    private static boolean isSiteUrl(String address) {
        try {
            URI uri = URI.create(address);
            return "https".equalsIgnoreCase(uri.getScheme()) && uri.getRawUserInfo() == null && uri.getPort() == -1
                    && ("www.lesswrong.com".equalsIgnoreCase(uri.getHost()) || "lesswrong.com".equalsIgnoreCase(uri.getHost()));
        } catch (IllegalArgumentException error) {
            return false;
        }
    }

    private static String siteLink(Element item) {
        try {
            String value = item.attr("href").trim();
            if (value.isEmpty() || value.startsWith("#")) return "";
            String absolute = HOME.resolve(value).toASCIIString();
            return isSiteUrl(absolute) ? absolute : "";
        } catch (IllegalArgumentException error) {
            return "";
        }
    }
}
