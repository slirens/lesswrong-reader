import android.net.Uri;

import java.io.IOException;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;

/** Uses synthetic callbacks and the reader's real HTTP listener. No OpenAI traffic is generated. */
public final class CallbackRegression {
    private static final String LOOPBACK = "127.0.0.1";
    private static final String STATE = "synthetic-state";
    private static final String CODE = "synthetic-code";
    private static final int BROWSER_TIMEOUT_MS = 2_000;

    public static void main(String[] args) throws Exception {
        Method callback = Class.forName("com.lesswrongreader.ChatGptClient").getDeclaredMethod(
                "waitForCallback", ServerSocket.class, String.class, String.class);
        callback.setAccessible(true);

        try (ServerSocket listener = new ServerSocket()) {
            listener.bind(new InetSocketAddress(InetAddress.getByName(LOOPBACK), 0));
            int port = listener.getLocalPort();
            String host = LOOPBACK + ":" + port;
            FutureTask<Uri> received = new FutureTask<>(() -> (Uri) callback.invoke(null, listener, host, STATE));
            Thread worker = new Thread(received, "offline-oauth-callback");
            worker.setDaemon(true);
            worker.start();

            String wrongHost = request(port, "localhost:" + port, STATE);
            require(wrongHost.startsWith("HTTP/1.1 400 "), "Callback accepted a different Host");
            require(!received.isDone(), "Listener stopped after a wrong Host");

            String wrongState = request(port, host, "unrelated-state");
            require(wrongState.startsWith("HTTP/1.1 400 "), "Callback accepted a different state");
            require(!received.isDone(), "Listener stopped after a wrong state");

            String accepted = request(port, host, STATE);
            require(accepted.startsWith("HTTP/1.1 200 "), "Browser did not receive a successful response");
            require(accepted.contains("Cache-Control: no-store"), "Callback page permits caching");
            require(!accepted.contains(CODE) && !accepted.contains(STATE), "Callback page reflects URL parameters");
            require(CODE.equals(received.get(BROWSER_TIMEOUT_MS, TimeUnit.MILLISECONDS)
                    .getQueryParameter("code")), "Valid callback did not reach the authorization worker");
        }

        verifyExpiredSessionHint();
        System.out.println("PASS: OAuth callback validation, expired-session hint, and explicit sign-out.");
    }

    private static void verifyExpiredSessionHint() throws Exception {
        Class<?> credential = Class.forName("com.lesswrongreader.ChatGptClient$Credential");
        Constructor<?> create = credential.getDeclaredConstructor(String.class, String.class, String.class,
                String.class, String.class, String.class, long.class);
        create.setAccessible(true);
        Object session = create.newInstance("synthetic-client", "synthetic-account", "access", "refresh", "id",
                "resource.invoke chatgpt.tokens.use.direct", 1L);
        Method expire = credential.getDeclaredMethod("withoutSessionTokens");
        Method disconnect = credential.getDeclaredMethod("withoutTokens");
        Method canInvoke = credential.getDeclaredMethod("hasPlanAccess");
        Method hasGrant = credential.getDeclaredMethod("hasPlanGrant");
        Field idToken = credential.getDeclaredField("idToken");
        Field refreshToken = credential.getDeclaredField("refreshToken");
        for (var member : new java.lang.reflect.AccessibleObject[] {
                expire, disconnect, canInvoke, hasGrant, idToken, refreshToken
        }) member.setAccessible(true);

        Object expired = expire.invoke(session);
        require("id".equals(idToken.get(expired)), "Session expiry lost the verified account hint");
        require("".equals(refreshToken.get(expired)), "Session expiry retained a failed refresh token");
        require(!(Boolean) canInvoke.invoke(expired), "An account hint was treated as valid access");
        require((Boolean) hasGrant.invoke(expired), "Session expiry lost the previous grant metadata");

        Object disconnected = disconnect.invoke(expired);
        require("".equals(idToken.get(disconnected)), "Sign-out retained the account hint");
        require(!(Boolean) hasGrant.invoke(disconnected), "Sign-out retained the previous grant");
    }

    private static String request(int port, String host, String state) throws IOException {
        try (Socket browser = new Socket()) {
            browser.connect(new InetSocketAddress(LOOPBACK, port), BROWSER_TIMEOUT_MS);
            browser.setSoTimeout(BROWSER_TIMEOUT_MS);
            String request = "GET /auth/callback?state=" + state + "&code=" + CODE + " HTTP/1.1\r\n"
                    + "Host: " + host + "\r\nConnection: close\r\n\r\n";
            browser.getOutputStream().write(request.getBytes(StandardCharsets.US_ASCII));
            return new String(browser.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
