package com.backrt.gameontv.runtime;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import org.junit.Test;

public class LanGameControllerTest {
    @Test public void pointerRequiresCodeAndValidCoordinates() throws Exception {
        final float[] point = {-1, -1};
        final String[] state = {null};
        try (LanGameController controller = new LanGameController(getClass().getClassLoader(),
                "game_arcade_remote.html", "127.0.0.1", "1234", new LanGameController.Listener() {
                    @Override public boolean ready() { return true; }
                    @Override public void connected() { }
                    @Override public void key(String key, boolean down) { }
                    @Override public void pointer(float x, float y, String action) {
                        point[0] = x; point[1] = y; state[0] = action;
                    }
                })) {
            assertEquals(403, post(controller.url(), "pointer", "code=0000&x=0.4&y=0.6&state=down"));
            assertEquals(400, post(controller.url(), "pointer", "code=1234&x=1.4&y=0.6&state=down"));
            assertEquals(200, post(controller.url(), "pointer", "code=1234&x=0.4&y=0.6&state=down"));
            assertTrue(Math.abs(point[0] - 0.4f) < 0.0001f);
            assertTrue(Math.abs(point[1] - 0.6f) < 0.0001f);
            assertEquals("down", state[0]);
        }
    }

    private static int post(String base, String path, String body) throws Exception {
        HttpURLConnection connection = (HttpURLConnection) new URL(base + path).openConnection();
        connection.setRequestMethod("POST");
        connection.setDoOutput(true);
        connection.setConnectTimeout(2000);
        connection.setReadTimeout(2000);
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        connection.setFixedLengthStreamingMode(bytes.length);
        try {
            connection.getOutputStream().write(bytes);
            return connection.getResponseCode();
        } finally { connection.disconnect(); }
    }
}
