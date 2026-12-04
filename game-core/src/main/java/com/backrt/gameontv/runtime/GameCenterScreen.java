package com.backrt.gameontv.runtime;

import android.app.Activity;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.GridLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.util.Log;
import androidx.constraintlayout.widget.ConstraintLayout;
import androidx.constraintlayout.widget.ConstraintSet;
import com.backrt.gameontv.api.GameRuntimeEntry;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** The installed game center owns the catalog and child game plugin lifecycle. */
public final class GameCenterScreen implements GameRuntimeEntry {
    private final ExecutorService worker = Executors.newFixedThreadPool(2);
    private Activity host;
    private FrameLayout root;
    private TextView status;
    private GridLayout cards;
    private GameContentRepository repository;
    private GameRuntimeEntry browser;
    private final GameBrowserFactory browserFactory;
    private final EnhancedLauncher enhancedLauncher;
    private boolean visible, destroyed, busy;
    private boolean consumeGameBackUp;
    private String selected;
    private String requestedGame;
    private boolean chinese;
    private int sidePadding;

    public GameCenterScreen(GameBrowserFactory browserFactory, EnhancedLauncher enhancedLauncher) {
        this.browserFactory = browserFactory;
        this.enhancedLauncher = enhancedLauncher;
    }

    @Override public void create(Activity activity) {
        host = activity;
        requestedGame = activity.getIntent().getStringExtra(GameRuntimeEntry.GAME_ID_EXTRA);
        chinese = "zh".equals(Locale.getDefault().getLanguage());
        buildUi();
        worker.execute(() -> {
            try {
                GameNetwork network = new GameNetwork(host.getIntent().getStringExtra(API_BASE_EXTRA),
                        host.getIntent().getStringExtra(CONTENT_BASE_EXTRA));
                repository = new GameContentRepository(host, network, host.getIntent().getLongExtra(BASE_VERSION_EXTRA, 0));
                List<GameListing> cached = GameListing.parse(repository.cachedCatalog());
                post(() -> render(cached));
                try {
                    List<GameListing> fresh = GameListing.parse(repository.refreshCatalog());
                    post(() -> { if (!busy && browser == null) render(fresh); });
                } catch (Exception offline) {
                    Log.i("GameOnTVGame", "Using saved game catalog", offline);
                    post(() -> { if (!busy && browser == null) status.setText(text("已显示本地游戏列表 · 选择游戏检查更新", "Saved catalog · Select a game to check for updates")); });
                }
            } catch (Exception failed) { post(() -> status.setText(text("游戏列表加载失败，请返回重试", "Unable to load games. Please try again."))); }
        });
    }

    private void buildUi() {
        root = new FrameLayout(host);
        root.setBackground(new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[]{0xff06101c, 0xff183646, 0xff0b1426}));
        int widthDp = Math.round(host.getResources().getDisplayMetrics().widthPixels
                / host.getResources().getDisplayMetrics().density);
        boolean compact = widthDp < 720;
        sidePadding = compact ? 24 : 48;
        ConstraintLayout content = new ConstraintLayout(host);
        content.setPadding(dp(sidePadding), dp(compact ? 20 : 32), dp(sidePadding), dp(compact ? 18 : 28));
        content.setClipChildren(false);
        content.setClipToPadding(false);
        LinearLayout top = new LinearLayout(host);
        top.setId(View.generateViewId());
        top.setOrientation(compact ? LinearLayout.VERTICAL : LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);
        top.setClipChildren(false);
        top.setClipToPadding(false);
        TextView brand = label("Game on TV  /  " + text("游戏", "Games"), 16, false);
        brand.setTextColor(0xff9bb7c9);
        top.addView(brand, new LinearLayout.LayoutParams(compact ? -1 : 0, -2, compact ? 0 : 1));
        TextView update = label(text("应用更新", "App updates"),16,false);
        update.setPadding(dp(18),dp(9),dp(18),dp(9));update.setBackground(background(false));update.setFocusable(true);update.setClickable(true);
        update.setOnFocusChangeListener((v,focus)->{update.setBackground(background(focus));update.setTextColor(focus?0xff101b27:Color.WHITE);});
        update.setOnClickListener(v->host.startActivity(new android.content.Intent().setClassName(host.getPackageName(),host.getPackageName()+".AppUpdateActivity")));
        top.addView(update);
        content.addView(top);
        TextView title = label(text("游戏中心", "Games"), 34, true);
        title.setId(View.generateViewId());
        content.addView(title);
        status = label(text("选择游戏后下载并打开", "Select a game to download and play"), 16, false);
        status.setId(View.generateViewId());
        status.setTextColor(0xffb6c6d6);
        content.addView(status);
        ScrollView scroll = new ScrollView(host);
        scroll.setId(View.generateViewId());
        scroll.setClipToPadding(false); scroll.setClipChildren(false);
        scroll.setPadding(dp(12), dp(12), dp(12), dp(12));
        cards = new GridLayout(host); cards.setColumnCount(3);
        cards.setClipChildren(false); cards.setClipToPadding(false);
        scroll.addView(cards); content.addView(scroll);
        TextView footer = label(text("确定：打开游戏    返回：回到桌面", "OK: Open game    Back: Return to launcher"), 14, false);
        footer.setId(View.generateViewId());
        content.addView(footer);
        ConstraintSet constraints = new ConstraintSet();
        constraints.clone(content);
        for (View view : new View[]{top, title, status, scroll, footer}) {
            constraints.connect(view.getId(), ConstraintSet.START, ConstraintSet.PARENT_ID, ConstraintSet.START);
            constraints.connect(view.getId(), ConstraintSet.END, ConstraintSet.PARENT_ID, ConstraintSet.END);
            constraints.constrainWidth(view.getId(), ConstraintSet.MATCH_CONSTRAINT);
        }
        constraints.connect(top.getId(), ConstraintSet.TOP, ConstraintSet.PARENT_ID, ConstraintSet.TOP);
        constraints.connect(title.getId(), ConstraintSet.TOP, top.getId(), ConstraintSet.BOTTOM, dp(12));
        constraints.connect(status.getId(), ConstraintSet.TOP, title.getId(), ConstraintSet.BOTTOM, dp(8));
        constraints.connect(scroll.getId(), ConstraintSet.TOP, status.getId(), ConstraintSet.BOTTOM, dp(8));
        constraints.connect(scroll.getId(), ConstraintSet.BOTTOM, footer.getId(), ConstraintSet.TOP, dp(8));
        constraints.constrainHeight(scroll.getId(), ConstraintSet.MATCH_CONSTRAINT);
        constraints.connect(footer.getId(), ConstraintSet.BOTTOM, ConstraintSet.PARENT_ID, ConstraintSet.BOTTOM);
        constraints.applyTo(content);
        root.addView(content, new FrameLayout.LayoutParams(-1, -1)); host.setContentView(root);
    }

    private void render(List<GameListing> games) {
        cards.removeAllViews();
        int available = host.getResources().getDisplayMetrics().widthPixels
                - dp(2 * sidePadding + 24);
        int columns = Math.max(1, Math.min(3, available / dp(258)));
        int width = Math.max(dp(160), (available - columns * dp(18)) / columns);
        cards.setColumnCount(columns);
        for (GameListing game : games) {
            LinearLayout card = new LinearLayout(host);
            card.setTag(game.id);
            card.setOrientation(LinearLayout.VERTICAL); card.setGravity(Gravity.CENTER_VERTICAL);
            card.setPadding(dp(24), dp(20), dp(24), dp(20));
            TextView emblem = label("▶", 34, true); emblem.setTextColor(0xff9bd6ed); card.addView(emblem);
            TextView name = label(chinese ? game.title : game.titleEn, 24, true); card.addView(name);
            TextView description = label(chinese ? game.description : game.descriptionEn, 14, false);
            description.setPadding(0, dp(8), 0, 0); card.addView(description);
            card.setBackground(background(false)); card.setFocusable(true); card.setClickable(true);
            card.setOnFocusChangeListener((view, focus) -> {
                card.setBackground(background(focus));
                int color = focus ? 0xff101b27 : Color.WHITE;
                name.setTextColor(color); description.setTextColor(focus ? 0xff465263 : 0xffadbfce);
                emblem.setTextColor(focus ? 0xff246b88 : 0xff9bd6ed);
                card.animate().scaleX(focus ? 1.04f : 1f).scaleY(focus ? 1.04f : 1f).setDuration(150).start();
                if (focus) selected = game.id;
            });
            card.setOnClickListener(view -> open(game));
            GridLayout.LayoutParams params = new GridLayout.LayoutParams();
            params.width = width; params.height = dp(190); params.setMargins(dp(6), dp(8), dp(12), dp(20));
            cards.addView(card, params);
            if (selected == null || selected.equals(game.id)) card.requestFocus();
        }
        if (requestedGame != null) {
            for (GameListing game : games) if (requestedGame.equals(game.id)) {
                requestedGame=null;open(game);return;
            }
        }
        if (games.isEmpty()) status.setText(text("暂时没有上架的游戏", "No games available yet"));
    }

    private void open(GameListing game) {
        if (busy || repository == null) return;
        if (enhancedLauncher != null) {
            enhancedLauncher.launch(game.id);
            return;
        }
        busy = true;
        status.setText(text("正在检查游戏组件…", "Checking game plugin…"));
        worker.execute(() -> {
            try {
                GameContentRepository.Loaded loaded = repository.open(game, (count, total) -> post(() ->
                        status.setText(text("正在下载游戏组件  ", "Downloading game plugin  ") + count * 100 / total + "%")));
                post(() -> {
                    busy = false;
                    try {
                        browser = browserFactory.create(loaded.entry, loaded.loader, this::returnToCenter);
                        browser.create(host);
                        if (visible) browser.start();
                    } catch (Throwable failed) {
                        Log.e("GameOnTVGame", "Unable to start game", failed);
                        closeBrowser(); host.setContentView(root);
                        status.setText(text("游戏启动失败，请重试", "Unable to start game. Please try again."));
                    }
                });
            } catch (Exception failed) {
                Log.w("GameOnTVGame", "Game download or validation failed", failed);
                post(() -> { busy = false; status.setText(text("游戏组件暂不可用，按确定重试", "Game plugin unavailable. Press OK to retry.")); });
            }
        });
    }

    private void returnToCenter() {
        closeBrowser();
        host.setContentView(root);
        host.getWindow().clearFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        for (int i = 0; i < cards.getChildCount(); i++) {
            View card = cards.getChildAt(i);
            if (selected == null || selected.equals(card.getTag())) {
                card.requestFocus();
                root.post(() -> { if (!destroyed && browser == null) card.requestFocus(); });
                break;
            }
        }
        status.setText(text("选择游戏后检查更新并打开", "Select a game to check for updates and play"));
    }
    @Override public void start() { visible = true; if (browser != null) browser.start(); }
    @Override public void stop() { visible = false; if (browser != null) browser.stop(); }
    @Override public boolean dispatchKeyEvent(KeyEvent event) {
        // A game may return to the catalog on BACK down. Its matching up must not exit the catalog.
        if (event.getKeyCode() == KeyEvent.KEYCODE_BACK) {
            if (event.getAction() == KeyEvent.ACTION_UP && consumeGameBackUp) {
                consumeGameBackUp = false; return true;
            }
            if (browser != null && event.getAction() == KeyEvent.ACTION_DOWN) consumeGameBackUp = true;
        }
        if (browser != null) return browser.dispatchKeyEvent(event);
        if (event.getKeyCode() == KeyEvent.KEYCODE_BACK) {
            if (event.getAction() == KeyEvent.ACTION_UP) host.finish();
            return true;
        }
        return false;
    }
    @Override public void destroy() {
        destroyed = true; worker.shutdownNow();
        closeBrowser();
    }
    private void closeBrowser() {
        GameRuntimeEntry previous = browser;
        browser = null;
        if (previous == null) return;
        try { previous.stop(); }
        catch (RuntimeException | LinkageError failed) { Log.w("GameOnTVGame", "Unable to stop game", failed); }
        try { previous.destroy(); }
        catch (RuntimeException | LinkageError failed) { Log.w("GameOnTVGame", "Unable to release game", failed); }
    }
    private void post(Runnable task) { host.runOnUiThread(() -> { if (!destroyed && !host.isFinishing()) task.run(); }); }
    private String text(String zh, String en) { return chinese ? zh : en; }
    private int dp(int value) { return Math.round(value * host.getResources().getDisplayMetrics().density); }
    private TextView label(String text, int size, boolean bold) {
        TextView view = new TextView(host); view.setText(text); view.setTextSize(size); view.setTextColor(Color.WHITE);
        if (bold) view.setTypeface(null, Typeface.BOLD);
        return view;
    }
    private GradientDrawable background(boolean focus) {
        GradientDrawable background = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                focus ? new int[]{0xfff9fcff, 0xffd8e5f0} : new int[]{0xff294b60, 0xff142c41});
        background.setCornerRadius(dp(22)); background.setStroke(dp(1), focus ? Color.WHITE : 0x657fa5bf);
        return background;
    }
}
