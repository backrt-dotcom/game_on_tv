package com.backrt.gameontv.runtime;

import android.app.Activity;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.util.Log;
import android.view.Gravity;
import android.view.InputDevice;
import android.view.KeyEvent;
import android.view.KeyCharacterMap;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import com.backrt.gameontv.api.GameRuntimeEntry;
import com.backrt.gameontv.content.GameContentEntry;

import org.mozilla.geckoview.GeckoRuntime;
import org.mozilla.geckoview.GeckoSession;
import org.mozilla.geckoview.GeckoSessionSettings;
import org.mozilla.geckoview.GeckoView;
import org.mozilla.geckoview.WebExtension;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.IOException;
import java.security.SecureRandom;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/** Game implementation loaded from the uninstalled game archive by the host activity. */
public final class BrowserGameScreen implements GameRuntimeEntry {
    private final GameContentEntry entry;
    private final ClassLoader contentLoader;
    private final Runnable exit;
    public BrowserGameScreen(GameContentEntry entry, ClassLoader contentLoader, Runnable exit) {
        this.entry = entry; this.contentLoader = contentLoader; this.exit = exit;
    }
    private static final String INPUT_EXTENSION = "resource://android/assets/game_base_input/";
    private static final String INPUT_EXTENSION_ID = "game-input@gameontv.local";
    private static GeckoRuntime runtime;
    private Activity host;
    private GeckoSession session;
    private GeckoView browser;
    private FrameLayout root;
    private LanGameController controller;
    private LinearLayout connectionCard;
    private boolean phoneConnected;
    private long lastExitBackAt;
    private long pointerDownAt;
    private boolean destroyed;
    private boolean started;
    private boolean loading;
    private final Runnable loadTimeout = () -> {
        if (!destroyed && loading) {
            Log.w("GameOnTVGame", "Game page load timed out");
            showLoadError(root);
        }
    };
    private TextView loadMessage;
    private TextView controllerMessage;
    private volatile WebExtension.Port inputPort;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Set<String> held = new HashSet<>();
    private final Map<String, Long> lastPress = new HashMap<>();
    private final Map<String, Long> keyDownAt = new HashMap<>();
    private final Runnable releaseStale = new Runnable() {
        @Override public void run() {
            long now = SystemClock.elapsedRealtime();
            for (String key : new HashSet<>(held)) {
                Long last = lastPress.get(key);
                if (last != null && now - last > 1800) input(key, false);
            }
            handler.postDelayed(this, 500);
        }
    };

    @Override public void create(Activity activity) {
        host = activity;
        host.getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        host.getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_FULLSCREEN
                | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY);
        root = new FrameLayout(host);
        root.setBackgroundColor(0xff0d1326);
        browser = new GeckoView(host);
        browser.setBackgroundColor(0xff0d1326);
        browser.setFocusable(true);
        browser.setFocusableInTouchMode(true);
        root.addView(browser, new FrameLayout.LayoutParams(-1, -1));
        host.setContentView(root);
        if (runtime == null) runtime = GeckoRuntime.create(host.getApplicationContext());
        openSession();
    }

    private void openSession() {
        inputPort = null;
        if (session != null) {
            browser.releaseSession();
            if (session.isOpen()) session.close();
        }
        session = new GeckoSession();
        session.setContentDelegate(new GeckoSession.ContentDelegate() {
            @Override public void onCrash(GeckoSession failed) {
                if (!destroyed && failed == session) showLoadError(root);
            }
            @Override public void onKill(GeckoSession failed) {
                if (!destroyed && failed == session) showLoadError(root);
            }
        });
        session.getSettings().setUserAgentMode(GeckoSessionSettings.USER_AGENT_MODE_DESKTOP);
        session.getSettings().setViewportMode(GeckoSessionSettings.VIEWPORT_MODE_DESKTOP);
        session.setProgressDelegate(new GeckoSession.ProgressDelegate() {
            @Override public void onPageStart(GeckoSession session, String url) {
                if (!destroyed && session == BrowserGameScreen.this.session) showLoading();
            }
            @Override public void onPageStop(GeckoSession session, boolean success) {
                if (destroyed || session != BrowserGameScreen.this.session) return;
                if (!success) showLoadError(root);
                else hideLoading();
            }
        });
        session.open(runtime);
        browser.setSession(session);
        installInputBridge();
        showLoading();
        session.loadUri(entry.entryUrl());
        if (started) session.setActive(true);
    }

    @Override public void start() {
        if (destroyed || started || session == null || !session.isOpen()) return;
        session.setActive(true);
        started = true;
        if (loading) { handler.removeCallbacks(loadTimeout); handler.postDelayed(loadTimeout, 25000); }
        handler.postDelayed(releaseStale, 500);
        startController();
        updateConnectionCard();
    }

    private void startController() {
        phoneConnected = false;
        if (connectionCard != null) {
            root.removeView(connectionCard);
            connectionCard = null;
        }
        if (controllerMessage != null) controllerMessage.setVisibility(View.GONE);
        String address = LanGameController.localAddress();
        if (address != null) {
            String code = String.format(Locale.ROOT, "%04d", new SecureRandom().nextInt(10_000));
            try {
                controller = new LanGameController(contentLoader, entry.remoteAsset(), address, code,
                        new LanGameController.Listener() {
                            @Override public boolean ready() { return inputPort != null; }
                            @Override public void connected() {
                                host.runOnUiThread(() -> {
                                    if (destroyed) return;
                                    phoneConnected = true;
                                    updateConnectionCard();
                                });
                            }
                            @Override public void key(String key, boolean down) {
                                host.runOnUiThread(() -> { if (!destroyed) input(key, down); });
                            }
                            @Override public void pointer(float x, float y, String state) {
                                host.runOnUiThread(() -> { if (!destroyed) inputPointer(x, y, state); });
                            }
                        });
                showConnection(root, controller.url(), code);
            } catch (IOException ignored) { showMessage(root, "局域网遥控器启动失败"); }
        } else showMessage(root, "连接局域网后可使用手机遥控器");
    }

    @Override public void stop() {
        started = false;
        handler.removeCallbacks(releaseStale);
        handler.removeCallbacks(loadTimeout);
        if (controller != null) { controller.close(); controller = null; }
        for (String key : new HashSet<>(held)) input(key, false);
        if (session != null && session.isOpen()) session.setActive(false);
    }

    private void installInputBridge() {
        runtime.getWebExtensionController().ensureBuiltIn(INPUT_EXTENSION, INPUT_EXTENSION_ID).accept(
                extension -> host.runOnUiThread(() -> {
                    if (destroyed || session == null) return;
                    session.getWebExtensionController().setMessageDelegate(extension,
                        new WebExtension.MessageDelegate() {
                            @Override public void onConnect(WebExtension.Port port) {
                                inputPort = port;
                                port.setDelegate(new WebExtension.PortDelegate() {
                                    @Override public void onPortMessage(Object message, WebExtension.Port source) {
                                        if (source != inputPort || !(message instanceof JSONObject)) return;
                                        String type = ((JSONObject) message).optString("type");
                                        if ("backRoot".equals(type)) confirmExit();
                                        else if ("gameReady".equals(type)) hideLoading();
                                    }
                                    @Override public void onDisconnect(WebExtension.Port disconnected) {
                                        if (inputPort == disconnected) inputPort = null;
                                    }
                                });
                                Log.i("GameOnTVGame", "Web input bridge ready");
                            }
                        }, "gameontv.game");
                }),
                error -> Log.e("GameOnTVGame", "Web input bridge unavailable", error));
    }

    private void ensureLoadMessage() {
        if (loadMessage == null) {
            loadMessage = label("游戏加载失败，按确定重试", 18, true);
            loadMessage.setGravity(Gravity.CENTER);
            loadMessage.setPadding(dp(24), dp(16), dp(24), dp(16));
            loadMessage.setBackgroundColor(0xee12273d);
            loadMessage.setFocusable(true);
            loadMessage.setOnClickListener(v -> {
                if (destroyed || loading) return;
                try { openSession(); }
                catch (RuntimeException failed) { Log.e("GameOnTVGame", "Unable to retry game", failed); showLoadError(root); }
            });
            FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(-2, -2, Gravity.CENTER);
            root.addView(loadMessage, params);
        }
    }

    private void showLoading() {
        ensureLoadMessage();loading = true;
        loadMessage.setText("正在加载游戏…");loadMessage.setEnabled(false);loadMessage.setVisibility(View.VISIBLE);
        handler.removeCallbacks(loadTimeout);handler.postDelayed(loadTimeout, 25000);
    }

    private void hideLoading() {
        if (destroyed || !loading) return;
        loading = false;
        handler.removeCallbacks(loadTimeout);
        if (loadMessage != null) loadMessage.setVisibility(View.GONE);
        if (browser != null) browser.requestFocus();
    }

    private void showLoadError(FrameLayout root) {
        if (destroyed || root == null) return;
        ensureLoadMessage();loading = false;handler.removeCallbacks(loadTimeout);
        loadMessage.setText("游戏加载失败，按确定重试");loadMessage.setEnabled(true);
        loadMessage.setVisibility(View.VISIBLE);
        loadMessage.requestFocus();
    }

    private void showConnection(FrameLayout root, String url, String code) {
        connectionCard = new LinearLayout(host);
        connectionCard.setOrientation(LinearLayout.VERTICAL);
        connectionCard.setPadding(dp(14), dp(12), dp(14), dp(12));
        GradientDrawable background = new GradientDrawable();
        background.setColor(0xee12273d);
        background.setCornerRadius(dp(17));
        background.setStroke(dp(2), 0xff5ed8dd);
        connectionCard.setBackground(background);
        connectionCard.addView(label("扫码连接手机遥控器", 17, true));
        ImageView qr = new ImageView(host);
        qr.setImageBitmap(qrCode(url + "#code=" + code));
        LinearLayout.LayoutParams qrParams = new LinearLayout.LayoutParams(dp(140), dp(140));
        qrParams.gravity = Gravity.CENTER_HORIZONTAL;
        qrParams.topMargin = dp(8);
        connectionCard.addView(qr, qrParams);
        TextView address = label(url, 11, false);
        address.setGravity(Gravity.CENTER);
        connectionCard.addView(address);
        TextView pin = label("电视码  " + code, 17, true);
        pin.setGravity(Gravity.CENTER);
        connectionCard.addView(pin);
        TextView hint = label("菜单键显示或隐藏", 11, false);
        hint.setGravity(Gravity.CENTER);
        connectionCard.addView(hint);
        FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(dp(180), -2,
                Gravity.TOP | Gravity.END);
        params.topMargin = dp(18);
        params.rightMargin = dp(18);
        root.addView(connectionCard, params);
    }

    private void updateConnectionCard() {
        if (connectionCard == null) return;
        connectionCard.setVisibility(phoneConnected ? View.GONE : View.VISIBLE);
    }

    private void handleBack() {
        if (session == null) { exit.run(); return; }
        if (!"kart".equals(entry.id())) {
            exit.run();
            return;
        }
        if (inputPort != null) {
            try {
                JSONObject message = new JSONObject();
                message.put("action", "back");
                inputPort.postMessage(message);
                return;
            } catch (JSONException | IllegalStateException error) {
                Log.w("GameOnTVGame", "Web back bridge failed", error);
            }
        }
        input("Escape", true);
        input("Escape", false);
    }

    private void confirmExit() {
        long now = SystemClock.elapsedRealtime();
        if (now - lastExitBackAt <= 2200) { exit.run(); return; }
        lastExitBackAt = now;
        Toast.makeText(host, "再按一次返回退出游戏", Toast.LENGTH_SHORT).show();
    }

    private void showMessage(FrameLayout root, String message) {
        if (controllerMessage == null) {
            controllerMessage = label(message, 18, true);
            FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(-2, -2, Gravity.TOP | Gravity.CENTER_HORIZONTAL);
            root.addView(controllerMessage, params);
        }
        controllerMessage.setText(message);
        controllerMessage.setVisibility(View.VISIBLE);
    }

    private void input(String key, boolean down) {
        if (browser == null) return;
        if ("Back".equals(key)) {
            if (down) handleBack();
            return;
        }
        if (down) {
            lastExitBackAt = 0;
            lastPress.put(key, SystemClock.elapsedRealtime());
            if (!held.add(key)) return;
        } else {
            lastPress.remove(key);
            if (!held.remove(key)) return;
        }
        if (inputPort != null && !nativeKeyboardGame()) {
            try {
                JSONObject message = new JSONObject();
                message.put("key", key);
                message.put("down", down);
                message.put("bodyTarget", !"kart".equals(entry.id()));
                inputPort.postMessage(message);
                return;
            } catch (JSONException | IllegalStateException error) {
                Log.w("GameOnTVGame", "Web input bridge failed", error);
            }
        }
        int code;
        switch (key) {
            case "ArrowUp": code = KeyEvent.KEYCODE_DPAD_UP; break;
            case "ArrowDown": code = KeyEvent.KEYCODE_DPAD_DOWN; break;
            case "ArrowLeft": code = KeyEvent.KEYCODE_DPAD_LEFT; break;
            case "ArrowRight": code = KeyEvent.KEYCODE_DPAD_RIGHT; break;
            case "Shift": code = KeyEvent.KEYCODE_SHIFT_LEFT; break;
            case "Space": code = KeyEvent.KEYCODE_SPACE; break;
            case "Enter": code = KeyEvent.KEYCODE_ENTER; break;
            case "Escape": code = KeyEvent.KEYCODE_ESCAPE; break;
            case "r": code = KeyEvent.KEYCODE_R; break;
            case "w": code = KeyEvent.KEYCODE_W; break;
            case "a": code = KeyEvent.KEYCODE_A; break;
            case "s": code = KeyEvent.KEYCODE_S; break;
            case "d": code = KeyEvent.KEYCODE_D; break;
            case "f": code = KeyEvent.KEYCODE_F; break;
            case "g": code = KeyEvent.KEYCODE_G; break;
            case "c": code = KeyEvent.KEYCODE_C; break;
            case "p": code = KeyEvent.KEYCODE_P; break;
            case "u": code = KeyEvent.KEYCODE_U; break;
            case "x": code = KeyEvent.KEYCODE_X; break;
            case "Tab": code = KeyEvent.KEYCODE_TAB; break;
            case "1": code = KeyEvent.KEYCODE_1; break;
            case "2": code = KeyEvent.KEYCODE_2; break;
            case "3": code = KeyEvent.KEYCODE_3; break;
            case "4": code = KeyEvent.KEYCODE_4; break;
            default: return;
        }
        long now = SystemClock.uptimeMillis();
        Long previous = keyDownAt.get(key);
        long started = down || previous == null ? now : previous;
        if (down) keyDownAt.put(key, started);
        else keyDownAt.remove(key);
        KeyEvent event = new KeyEvent(started, now,
                down ? KeyEvent.ACTION_DOWN : KeyEvent.ACTION_UP, code, 0, 0,
                KeyCharacterMap.VIRTUAL_KEYBOARD, 0, 0, InputDevice.SOURCE_KEYBOARD);
        host.dispatchKeyEvent(event);
    }

    private void inputPointer(float x, float y, String state) {
        if (browser == null || session == null || !session.isOpen()) return;
        long now = SystemClock.uptimeMillis();
        int action;
        if ("down".equals(state)) {
            pointerDownAt = now;
            action = MotionEvent.ACTION_DOWN;
        } else if (pointerDownAt != 0 && "move".equals(state)) {
            action = MotionEvent.ACTION_MOVE;
        } else if (pointerDownAt != 0 && "up".equals(state)) {
            action = MotionEvent.ACTION_UP;
        } else return;
        MotionEvent event = MotionEvent.obtain(pointerDownAt, now, action,
                x * browser.getWidth(), y * browser.getHeight(), 0);
        browser.dispatchTouchEvent(event);
        event.recycle();
        if (action == MotionEvent.ACTION_UP) pointerDownAt = 0;
    }

    @Override public boolean dispatchKeyEvent(KeyEvent event) {
        if (event.getKeyCode() == KeyEvent.KEYCODE_BACK) {
            if (event.getAction() == KeyEvent.ACTION_DOWN && event.getRepeatCount() == 0) handleBack();
            return true;
        }
        if (event.getKeyCode() == KeyEvent.KEYCODE_MENU && event.getAction() == KeyEvent.ACTION_DOWN
                && event.getRepeatCount() == 0 && connectionCard != null) {
            connectionCard.setVisibility(connectionCard.getVisibility() == View.VISIBLE ? View.GONE : View.VISIBLE);
            return true;
        }
        if (event.getKeyCode() == KeyEvent.KEYCODE_MENU) return true;
        if (nativeKeyboardGame() && confirmKey(event.getKeyCode())) {
            if (event.getAction() == KeyEvent.ACTION_DOWN && event.getRepeatCount() == 0) input("Space", true);
            else if (event.getAction() == KeyEvent.ACTION_UP) input("Space", false);
            return true;
        }
        // Phaser reads native keyCode in Gecko's page realm. Synthetic events from
        // a WebExtension content realm lose that legacy property through Xray wrappers.
        if (nativeKeyboardGame() && remoteKey(event.getKeyCode()) != null) return false;
        if (inputPort != null) {
            String key = remoteKey(event.getKeyCode());
            if (key != null) {
                if (event.getAction() == KeyEvent.ACTION_DOWN && event.getRepeatCount() == 0) input(key, true);
                else if (event.getAction() == KeyEvent.ACTION_UP) input(key, false);
                return true;
            }
        }
        if (event.getAction() == KeyEvent.ACTION_DOWN && event.getRepeatCount() == 0) {
            lastExitBackAt = 0;
        }
        return false;
    }

    private static String remoteKey(int code) {
        switch (code) {
            case KeyEvent.KEYCODE_DPAD_UP: return "ArrowUp";
            case KeyEvent.KEYCODE_DPAD_DOWN: return "ArrowDown";
            case KeyEvent.KEYCODE_DPAD_LEFT: return "ArrowLeft";
            case KeyEvent.KEYCODE_DPAD_RIGHT: return "ArrowRight";
            case KeyEvent.KEYCODE_DPAD_CENTER:
            case KeyEvent.KEYCODE_ENTER:
            case KeyEvent.KEYCODE_NUMPAD_ENTER:
            case KeyEvent.KEYCODE_BUTTON_A: return "Enter";
            default: return null;
        }
    }

    private static boolean confirmKey(int code) {
        return code == KeyEvent.KEYCODE_DPAD_CENTER || code == KeyEvent.KEYCODE_ENTER
                || code == KeyEvent.KEYCODE_NUMPAD_ENTER || code == KeyEvent.KEYCODE_BUTTON_A;
    }

    private boolean nativeKeyboardGame() {
        String id = entry.id();
        return "runner".equals(id) || "breakout".equals(id) || "astro".equals(id)
                || "hop".equals(id) || "bubbles".equals(id)
                || "golf".equals(id) || "pinball".equals(id);
    }

    @Override public void destroy() {
        if (destroyed) return;
        destroyed = true;
        stop();
        handler.removeCallbacksAndMessages(null);
        inputPort = null;
        if (session != null) {
            if (session.isOpen()) session.close();
            session = null;
        }
        browser = null;
        root = null;
    }

    private int dp(int value) { return Math.round(value * host.getResources().getDisplayMetrics().density); }
    private TextView label(String value, int size, boolean bold) {
        TextView text = new TextView(host);
        text.setText(value); text.setTextSize(size); text.setTextColor(Color.WHITE);
        if (bold) text.setTypeface(null, android.graphics.Typeface.BOLD);
        return text;
    }
    private Bitmap qrCode(String url) {
        try {
            BitMatrix bits = new QRCodeWriter().encode(url, BarcodeFormat.QR_CODE, 320, 320);
            Bitmap image = Bitmap.createBitmap(320, 320, Bitmap.Config.RGB_565);
            for (int y = 0; y < 320; y++) for (int x = 0; x < 320; x++)
                image.setPixel(x, y, bits.get(x, y) ? Color.BLACK : Color.WHITE);
            return image;
        } catch (Exception ignored) { return null; }
    }
}
