package com.lesswrongreader;

import java.io.File;
import java.io.IOException;
import org.json.JSONArray;
import org.json.JSONObject;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;

public final class SiteNavigationRegression {
    private static final String HOME = "https://www.lesswrong.com/";
    private static JSONObject byId(JSONArray rows, String id) throws Exception {
        for (int i = 0; i < rows.length(); i++) {
            JSONObject row = rows.getJSONObject(i);
            if (id.equals(row.getString("id"))) return row;
        }
        throw new AssertionError("Missing " + id);
    }
    private static void check(boolean result, String message) {
        if (!result) throw new AssertionError(message);
    }
    public static void main(String[] args) throws Exception {
        String start = "<div class=TabNavigationMenu-root>";
        String root = "<a class='TabNavigationItem-menuItem TabNavigationItem-navButton' href='";
        String menu = start + root + "/'>Home</a>" + root + "/community'>Community Events</a>"
                + "<template id=B:3></template><div class=TabNavigationMenu-divider></div>"
                + "<a class=SubscribeWidget-root>Subscribe (RSS/Email)</a></div>";
        String event = "<a class=TabNavigationEventsList-eventWrapper href='/events/summer'>"
                + "<div class=TabNavigationEventsList-event><time>Today</time><span>Summer meet-up</span></div></a>";
        String content = menu + "<div id=S:3><template id=P:7></template></div>"
                + "<div id=S:7>" + event + event + event.replace("/events/summer", "https://evil.test/events/") + "</div>"
                + "<article>" + event.replace("summer", "unrelated") + "</article>";
        JSONArray result = SiteNavigation.parse(Jsoup.parse(content, HOME));
        JSONArray events = byId(result, "events").getJSONArray("children");
        check(events.length() == 1 && events.getJSONObject(0).getString("label").equals("Summer meet-up"),
                "Only unique event labels linked to a streamed menu boundary should appear");
        check(byId(byId(result, "more").getJSONArray("children"), "subscribe").getString("action").equals("site-subscribe"),
                "Preserve the interactive subscription widget");
        try {
            SiteNavigation.parse(Jsoup.parse(menu, HOME));
            throw new AssertionError("Incomplete streamed menu should retain the last snapshot");
        } catch (IOException expected) { }
        try {
            SiteNavigation.parse(Jsoup.parse(content, "https://other.test/"));
            throw new AssertionError("Unexpected menu source");
        } catch (IOException expected) { }
        check(byId(SiteNavigation.defaults(), "events").getJSONArray("children").length() == 0,
                "Offline defaults must not carry calendar entries");
        if (args.length > 0) {
            Document doc = Jsoup.parse(new File(args[0]), "UTF-8", HOME);
            JSONArray actual = SiteNavigation.parse(doc);
            check(byId(actual, "library").getJSONArray("children").length() >= 5, "Library links");
            check(byId(actual, "more").getJSONArray("children").length() >= 5, "Other links");
            System.out.println("Public homepage groups: " + actual.length()
                    + ", events: " + byId(actual, "events").optJSONArray("children"));
        }
        System.out.println("PASS: LessWrong menu groups, event boundaries, subscriptions and fallback.");
    }
}
