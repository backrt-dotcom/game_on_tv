package com.backrt.gameontv;

import android.app.Activity;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.SystemClock;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.WindowManager;
import android.webkit.WebView;
import android.webkit.WebChromeClient;
import android.webkit.ConsoleMessage;
import android.webkit.WebViewClient;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import android.util.TypedValue;
import com.backrt.gameontv.api.GameRuntimeEntry;
import com.backrt.gameontv.content.GameContentEntry;
import com.backrt.gameontv.runtime.LanGameController;
import com.google.zxing.BarcodeFormat;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import me.jessyan.autosize.AutoSize;
import org.json.JSONObject;
import java.io.IOException;
import java.security.SecureRandom;
import java.util.Locale;

/** Uses the device's WebView; the downloadable Gecko package remains optional. */
final class SystemBrowserGameScreen implements GameRuntimeEntry {
    private final GameContentEntry entry;
    private final ClassLoader contentLoader;
    private final Runnable exit;
    private Activity host;
    private FrameLayout root;
    private WebView browser;
    private TextView message;
    private LinearLayout connectionCard;
    private LanGameController controller;
    private boolean started, destroyed, loaded, pageFailed, phoneConnected;
    private long lastExitBackAt;
    private float viewportScale;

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
        // Keep the web game's own viewport at the device density. AutoSize is
        // applied to the native game center, not to the third-party HTML game.
        // The downloaded runtime uses a separate process where AutoSize's
        // provider may not be initialized; density is already the device default.
        try { AutoSize.cancelAdapt(host); }
        catch (NullPointerException unavailable) {
            android.util.Log.i("GameOnTVGame", "Using device density in runtime process");
        }
        android.util.DisplayMetrics metrics = host.getResources().getDisplayMetrics();
        viewportScale = metrics.widthPixels / metrics.density / 960f;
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
        browser.setInitialScale(Math.round(viewportScale * 100));
        browser.setWebChromeClient(new WebChromeClient() {
            @Override public boolean onConsoleMessage(ConsoleMessage console) {
                if (!destroyed && console.messageLevel() == ConsoleMessage.MessageLevel.ERROR
                        && console.message().contains("Uncaught SyntaxError")) {
                    pageFailed = true;
                    loaded = false;
                    showMessage("当前设备的系统浏览器内核过旧，无法运行此游戏", false);
                }
                return false;
            }
        });
        browser.setWebViewClient(new WebViewClient() {
            @Override public void onPageStarted(WebView view, String url, Bitmap icon) {
                loaded = false;
                pageFailed = false;
                showMessage("正在加载游戏…", false);
            }
            @Override public void onPageFinished(WebView view, String url) {
                if (destroyed || view != browser) return;
                if (!pageFailed) {
                    String scale = Float.toString(viewportScale);
                    browser.evaluateJavascript("(function(){var m=document.querySelector('meta[name=viewport]');if(m)m.content='width=960, initial-scale="
                            + scale + ", minimum-scale=" + scale + ", maximum-scale=" + scale
                            + ", user-scalable=no, viewport-fit=cover';})()", null);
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
                        @Override public void pointer(float x, float y, String state) {
                            host.runOnUiThread(() -> { if (!destroyed) inputPointer(x, y, state); });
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
        connectionCard.setVisibility(phoneConnected ? View.GONE : View.VISIBLE);
    }

    private void input(String key, boolean down) {
        if ("Back".equals(key)) { if (down) handleBack(); return; }
        if (!loaded || browser == null) return;
        String script = "(function(){var keys={ArrowUp:['ArrowUp','ArrowUp'],ArrowDown:['ArrowDown','ArrowDown'],"
                + "ArrowLeft:['ArrowLeft','ArrowLeft'],ArrowRight:['ArrowRight','ArrowRight'],"
                + "Shift:['Shift','ShiftLeft'],Space:[' ','Space'],Enter:['Enter','Enter'],"
                + "Escape:['Escape','Escape'],r:['r','KeyR'],"
                + "w:['w','KeyW'],a:['a','KeyA'],s:['s','KeyS'],d:['d','KeyD'],"
                + "f:['f','KeyF'],g:['g','KeyG'],c:['c','KeyC'],p:['p','KeyP'],u:['u','KeyU'],x:['x','KeyX'],Tab:['Tab','Tab'],"
                + "1:['1','Digit1'],2:['2','Digit2'],3:['3','Digit3'],4:['4','Digit4']};var pair=keys[" + JSONObject.quote(key) + "];"
                + "if(!pair)return;var target=" + ("kart".equals(entry.id())
                ? "document.activeElement||document.body||document" : "document.body||document") + ";"
                + "var codes={ArrowUp:38,ArrowDown:40,ArrowLeft:37,ArrowRight:39,Shift:16,Space:32,Enter:13,Escape:27,r:82,"
                + "w:87,a:65,s:83,d:68,f:70,g:71,c:67,p:80,u:85,x:88,Tab:9,1:49,2:50,3:51,4:52};"
                + "var event=new KeyboardEvent('" + (down ? "keydown" : "keyup")
                + "',{key:pair[0],code:pair[1],bubbles:true,cancelable:true});"
                + "Object.defineProperty(event,'keyCode',{value:codes[" + JSONObject.quote(key) + "]});"
                + "Object.defineProperty(event,'which',{value:codes[" + JSONObject.quote(key) + "]});"
                + "target.dispatchEvent(event);})()";
        browser.evaluateJavascript(script, null);
        if (down) lastExitBackAt = 0;
    }

    private void inputPointer(float x, float y, String state) {
        if (!loaded || browser == null) return;
        String script = "(function(){var x=" + x + "*innerWidth,y=" + y + "*innerHeight;"
                + "var cursor=document.getElementById('game-base-pointer');"
                + "if(!cursor){cursor=document.createElement('div');cursor.id='game-base-pointer';"
                + "cursor.style.cssText='position:fixed;width:18px;height:18px;border:2px solid #fff;"
                + "border-radius:50%;background:#23bfe9a0;box-shadow:0 0 8px #06172d;"
                + "pointer-events:none;z-index:2147483647';document.documentElement.appendChild(cursor)}"
                + "cursor.style.left=(x-9)+'px';cursor.style.top=(y-9)+'px';"
                + "window.dispatchEvent(new PointerEvent('pointer" + state + "',{clientX:x,clientY:y,"
                + "pointerId:1,pointerType:'mouse',button:0,buttons:" + ("up".equals(state) ? "0" : "1")
                + ",bubbles:true,cancelable:true}));})()";
        browser.evaluateJavascript(script, null);
    }

    private void handleBack() {
        if (!loaded || browser == null) { exit.run(); return; }
        if (!"kart".equals(entry.id())) {
            exit.run();
            return;
        }
        browser.evaluateJavascript("(function(){var step=document.querySelector('li[aria-current=\"step\"]');"
                + "return location.pathname==='/'||(location.pathname.startsWith('/play')"
                + "&&step&&/^1\\b/.test(step.textContent.trim()))})()", result -> {
            if (destroyed || browser == null) return;
            if ("true".equals(result)) confirmExit();
            else { input("Escape", true); input("Escape", false); }
        });
    }

    private void confirmExit() {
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
        String key = arcadeKeyboardGame() && confirmKey(event.getKeyCode())
                ? "Space" : remoteKey(event.getKeyCode());
        if (key != null) {
            if (event.getAction() == KeyEvent.ACTION_DOWN && event.getRepeatCount() == 0) input(key, true);
            else if (event.getAction() == KeyEvent.ACTION_UP) input(key, false);
            return true;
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

    private boolean arcadeKeyboardGame() {
        String id = entry.id();
        return "runner".equals(id) || "breakout".equals(id) || "astro".equals(id)
                || "hop".equals(id) || "bubbles".equals(id)
                || "golf".equals(id) || "pinball".equals(id);
    }

    private static boolean confirmKey(int code) {
        return code == KeyEvent.KEYCODE_DPAD_CENTER || code == KeyEvent.KEYCODE_ENTER
                || code == KeyEvent.KEYCODE_NUMPAD_ENTER || code == KeyEvent.KEYCODE_BUTTON_A;
    }

    @Override public void stop() {
        if (!started) return;
        started = false;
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
        if (host != null) {
            try { AutoSize.autoConvertDensityOfGlobal(host); }
            catch (NullPointerException unavailable) {
                android.util.Log.i("GameOnTVGame", "No density conversion to restore");
            }
            host.getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        }
    }

    private int dp(int value) {
        return Math.round(value * host.getResources().getDisplayMetrics().widthPixels / 960f);
    }
    private TextView label(String text, int size) {
        TextView view = new TextView(host);
        view.setText(text); view.setTextSize(TypedValue.COMPLEX_UNIT_PX, dp(size)); view.setTextColor(Color.WHITE);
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
