package com.backrt.gameontv;

import android.app.Activity;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.hardware.input.InputManager;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.view.Gravity;
import android.view.InputDevice;
import android.view.KeyEvent;
import android.view.View;
import android.view.WindowManager;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import com.backrt.gameontv.api.GameRuntimeEntry;
import com.backrt.gameontv.content.GameContentEntry;
import com.backrt.gameontv.runtime.LanGameController;
import com.google.zxing.BarcodeFormat;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import org.json.JSONObject;
import java.io.IOException;
import java.security.SecureRandom;
import java.util.Locale;

/** Uses the device's WebView; the downloadable Gecko package remains optional. */
final class SystemBrowserGameScreen implements GameRuntimeEntry {
    private final GameContentEntry entry;
    private final ClassLoader contentLoader;
    private final Runnable exit;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private Activity host;
    private FrameLayout root;
    private WebView browser;
    private TextView message;
    private LinearLayout connectionCard;
    private LanGameController controller;
    private InputManager inputManager;
    private boolean started, destroyed, loaded, pageFailed, phoneConnected, returnedToGameHome;
    private long lastExitBackAt;
    private final InputManager.InputDeviceListener gamepadListener = new InputManager.InputDeviceListener() {
        @Override public void onInputDeviceAdded(int id) { updateConnectionCard(); }
        @Override public void onInputDeviceRemoved(int id) { updateConnectionCard(); }
        @Override public void onInputDeviceChanged(int id) { updateConnectionCard(); }
    };

    SystemBrowserGameScreen(GameContentEntry entry, ClassLoader contentLoader, Runnable exit) {
        this.entry = entry;
        this.contentLoader = contentLoader;
        this.exit = exit;
    }

    @Override public void create(Activity activity) {
        host = activity;
        host.getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        host.getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_FULLSCREEN
                | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY);
        root = new FrameLayout(host);
        root.setBackgroundColor(0xff0d1326);
        browser = new WebView(host);
        browser.setBackgroundColor(0xff0d1326);
        browser.setFocusable(true);
        browser.setFocusableInTouchMode(true);
        browser.getSettings().setJavaScriptEnabled(true);
        browser.getSettings().setDomStorageEnabled(true);
        browser.getSettings().setMediaPlaybackRequiresUserGesture(false);
        browser.getSettings().setUseWideViewPort(true);
        browser.getSettings().setLoadWithOverviewMode(true);
        browser.setWebViewClient(new WebViewClient() {
            @Override public void onPageStarted(WebView view, String url, Bitmap icon) {
                loaded = false;
                pageFailed = false;
                showMessage("正在加载游戏…", false);
            }
            @Override public void onPageFinished(WebView view, String url) {
                if (destroyed || view != browser) return;
                if (!pageFailed) {
                    loaded = true;
                    if (message != null) message.setVisibility(View.GONE);
                    browser.requestFocus();
                }
            }
            @Override public void onReceivedError(WebView view, int code, String description, String url) {
                if (!destroyed && view == browser && entry.entryUrl().equals(url)) pageError();
            }
            @Override public void onReceivedError(WebView view, WebResourceRequest request, WebResourceError error) {
                if (!destroyed && view == browser && request.isForMainFrame()) pageError();
            }
            @Override public void onReceivedHttpError(WebView view, WebResourceRequest request, WebResourceResponse response) {
                if (!destroyed && view == browser && request.isForMainFrame()) pageError();
            }
        });
        root.addView(browser, new FrameLayout.LayoutParams(-1, -1));
        host.setContentView(root);
        browser.loadUrl(entry.entryUrl());
    }

    private void pageError() {
        pageFailed = true;
        loaded = false;
        showMessage("游戏加载失败，按确定重试", true);
    }

    private void showMessage(String text, boolean retry) {
        if (message == null) {
            message = label(text, 18);
            message.setGravity(Gravity.CENTER);
            message.setPadding(dp(24), dp(16), dp(24), dp(16));
            message.setBackgroundColor(0xee12273d);
            root.addView(message, new FrameLayout.LayoutParams(-2, -2, Gravity.CENTER));
        }
        message.setText(text);
        message.setVisibility(View.VISIBLE);
        message.setFocusable(retry);
        message.setOnClickListener(retry ? v -> browser.reload() : null);
        if (retry) message.requestFocus();
    }

    @Override public void start() {
        if (destroyed || started) return;
        started = true;
        browser.onResume();
        startController();
        inputManager = (InputManager) host.getSystemService(Context.INPUT_SERVICE);
        if (inputManager != null) inputManager.registerInputDeviceListener(gamepadListener, handler);
        updateConnectionCard();
    }

    private void startController() {
        String address = LanGameController.localAddress();
        if (address == null) return;
        String code = String.format(Locale.ROOT, "%04d", new SecureRandom().nextInt(10_000));
        try {
            controller = new LanGameController(contentLoader, entry.remoteAsset(), address, code,
                    new LanGameController.Listener() {
                        @Override public boolean ready() { return loaded && !destroyed; }
                        @Override public void connected() {
                            host.runOnUiThread(() -> { phoneConnected = true; updateConnectionCard(); });
                        }
                        @Override public void key(String key, boolean down) {
                            host.runOnUiThread(() -> { if (!destroyed) input(key, down); });
                        }
                    });
            showConnection(controller.url(), code);
        } catch (IOException failure) {
            android.util.Log.w("GameOnTVGame", "Local controller unavailable", failure);
        }
    }

    private void showConnection(String url, String code) {
        connectionCard = new LinearLayout(host);
        connectionCard.setOrientation(LinearLayout.VERTICAL);
        connectionCard.setPadding(dp(14), dp(12), dp(14), dp(12));
        GradientDrawable background = new GradientDrawable();
        background.setColor(0xee12273d);
        background.setCornerRadius(dp(17));
        background.setStroke(dp(2), 0xff5ed8dd);
        connectionCard.setBackground(background);
        connectionCard.addView(label("扫码连接手机遥控器", 17));
        ImageView qr = new ImageView(host);
        qr.setImageBitmap(qrCode(url + "#code=" + code));
        LinearLayout.LayoutParams qrParams = new LinearLayout.LayoutParams(dp(140), dp(140));
        qrParams.gravity = Gravity.CENTER_HORIZONTAL;
        qrParams.topMargin = dp(8);
        connectionCard.addView(qr, qrParams);
        TextView address = label(url, 11);
        address.setGravity(Gravity.CENTER);
        connectionCard.addView(address);
        connectionCard.addView(label("电视码  " + code, 17));
        connectionCard.addView(label("菜单键显示或隐藏", 11));
        FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(dp(180), -2, Gravity.TOP | Gravity.END);
        params.topMargin = dp(18);
        params.rightMargin = dp(18);
        root.addView(connectionCard, params);
    }

    private void updateConnectionCard() {
        if (connectionCard == null) return;
        boolean gamepad = false;
        if (inputManager != null) for (int id : inputManager.getInputDeviceIds()) {
            InputDevice device = inputManager.getInputDevice(id);
            if (device != null && !device.isVirtual()
                    && (device.getSources() & InputDevice.SOURCE_GAMEPAD) == InputDevice.SOURCE_GAMEPAD) {
                gamepad = true;
                break;
            }
        }
        connectionCard.setVisibility(phoneConnected || gamepad ? View.GONE : View.VISIBLE);
    }

    private void input(String key, boolean down) {
        if ("Back".equals(key)) { if (down) handleBack(); return; }
        if (!loaded || browser == null) return;
        String script = "(function(){var keys={ArrowUp:['ArrowUp','ArrowUp'],ArrowDown:['ArrowDown','ArrowDown'],"
                + "ArrowLeft:['ArrowLeft','ArrowLeft'],ArrowRight:['ArrowRight','ArrowRight'],"
                + "Shift:['Shift','ShiftLeft'],Space:[' ','Space'],Enter:['Enter','Enter'],"
                + "Escape:['Escape','Escape'],r:['r','KeyR']};var pair=keys[" + JSONObject.quote(key) + "];"
                + "if(!pair)return;var target=document.activeElement||document.body||document;"
                + "target.dispatchEvent(new KeyboardEvent('" + (down ? "keydown" : "keyup")
                + "',{key:pair[0],code:pair[1],bubbles:true,cancelable:true}));})()";
        browser.evaluateJavascript(script, null);
        if (down) { returnedToGameHome = false; lastExitBackAt = 0; }
    }

    private void handleBack() {
        if (!returnedToGameHome) {
            returnedToGameHome = true;
            lastExitBackAt = 0;
            browser.loadUrl(entry.entryUrl());
            Toast.makeText(host, "已返回游戏主页", Toast.LENGTH_SHORT).show();
            return;
        }
        long now = SystemClock.elapsedRealtime();
        if (now - lastExitBackAt <= 2200) { exit.run(); return; }
        lastExitBackAt = now;
        Toast.makeText(host, "再按一次返回退出游戏", Toast.LENGTH_SHORT).show();
    }

    @Override public boolean dispatchKeyEvent(KeyEvent event) {
        if (event.getKeyCode() == KeyEvent.KEYCODE_BACK) {
            if (event.getAction() == KeyEvent.ACTION_DOWN && event.getRepeatCount() == 0) handleBack();
            return true;
        }
        if (event.getKeyCode() == KeyEvent.KEYCODE_MENU && connectionCard != null) {
            if (event.getAction() == KeyEvent.ACTION_DOWN)
                connectionCard.setVisibility(connectionCard.getVisibility() == View.VISIBLE ? View.GONE : View.VISIBLE);
            return true;
        }
        return false;
    }

    @Override public void stop() {
        if (!started) return;
        started = false;
        if (inputManager != null) { inputManager.unregisterInputDeviceListener(gamepadListener); inputManager = null; }
        if (controller != null) { controller.close(); controller = null; }
        if (browser != null) browser.onPause();
    }

    @Override public void destroy() {
        if (destroyed) return;
        destroyed = true;
        stop();
        if (browser != null) {
            browser.stopLoading();
            browser.destroy();
            browser = null;
        }
        if (host != null) host.getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
    }

    private int dp(int value) { return Math.round(value * host.getResources().getDisplayMetrics().density); }
    private TextView label(String text, int size) {
        TextView view = new TextView(host);
        view.setText(text); view.setTextSize(size); view.setTextColor(Color.WHITE);
        return view;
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
