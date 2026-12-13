package android.net;

import java.net.URI;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;

/** JVM substitute for the two android.net.Uri calls used by the callback listener. */
public final class Uri {
    private final URI value;

    private Uri(String value) {
        this.value = URI.create(value);
    }

    public static Uri parse(String value) {
        return new Uri(value);
    }

    public String getQueryParameter(String key) {
        String query = value.getRawQuery();
        if (query == null) return null;
        for (String parameter : query.split("&")) {
            String[] pair = parameter.split("=", 2);
            if (key.equals(URLDecoder.decode(pair[0], StandardCharsets.UTF_8))) {
                return pair.length == 2 ? URLDecoder.decode(pair[1], StandardCharsets.UTF_8) : "";
            }
        }
        return null;
    }
}
