package com.backrt.gameontv.runtime;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Canvas;
import android.graphics.Path;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.util.Log;
import androidx.annotation.NonNull;
import androidx.leanback.widget.HorizontalGridView;
import androidx.leanback.widget.VerticalGridView;
import androidx.recyclerview.widget.RecyclerView;
import com.backrt.gameontv.api.GameRuntimeEntry;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Image-led TV game store and the installed game plugin lifecycle. */
public final class GameCenterScreen implements GameRuntimeEntry {
    private static final int INK = 0xff182435;
    private static final int MUTED = 0xff657386;
    private static final int PAPER = 0xfff5f7fa;
    private static final int BLUE = 0xff2476d8;
    private final ExecutorService worker = Executors.newFixedThreadPool(2);
    private final Map<String, View> tiles = new HashMap<>();
    private final GameBrowserFactory browserFactory;
    private final EnhancedLauncher enhancedLauncher;
    private Activity host;
    private FrameLayout root;
    private LinearLayout catalog;
    private VerticalGridView homeBody;
    private TextView status, detailStatus;
    private String lastStatus;
    private GameContentRepository repository;
    private GameRuntimeEntry browser;
    private GameListing currentDetail;
    private boolean visible, destroyed, busy, consumeGameBackUp, chinese, directLaunch;
    private String selected, requestedGame;
    private int sidePadding;

    public GameCenterScreen(GameBrowserFactory browserFactory, EnhancedLauncher enhancedLauncher) {
        this.browserFactory = browserFactory;
        this.enhancedLauncher = enhancedLauncher;
    }

    @Override public void create(Activity activity) {
        host = activity;
        requestedGame = activity.getIntent().getStringExtra(GameRuntimeEntry.GAME_ID_EXTRA);
        directLaunch = requestedGame != null;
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
                    post(() -> { if (!busy && browser == null) setStatus(text("已显示本地游戏列表", "Showing saved games")); });
                }
            } catch (Exception failed) {
                post(() -> setStatus(text("游戏列表加载失败，请返回重试", "Unable to load games. Please try again.")));
            }
        });
    }

    private void buildUi() {
        root = new FrameLayout(host);
        root.setBackgroundColor(PAPER);
        int widthDp = Math.round(host.getResources().getDisplayMetrics().widthPixels
                / host.getResources().getDisplayMetrics().density);
        sidePadding = widthDp < 720 ? 28 : 58;
        catalog = new LinearLayout(host);
        catalog.setOrientation(LinearLayout.VERTICAL);
        catalog.setPadding(dp(sidePadding), dp(19), dp(sidePadding), dp(14));
        catalog.setClipChildren(false);
        catalog.setClipToPadding(false);
        lastStatus = text("发现值得玩的游戏", "Discover something worth playing");
        status = label(lastStatus, 13, false);
        homeBody = new VerticalGridView(host);
        homeBody.setNumColumns(1);
        homeBody.setVerticalScrollBarEnabled(false);
        homeBody.setClipChildren(false);
        homeBody.setClipToPadding(false);
        homeBody.setItemSpacing(dp(4));
        LinearLayout.LayoutParams scrollParams = new LinearLayout.LayoutParams(-1, 0, 1);
        catalog.addView(homeBody, scrollParams);
        root.addView(catalog, new FrameLayout.LayoutParams(-1, -1));
        host.setContentView(root);
    }

    private void render(List<GameListing> games) {
        tiles.clear();
        if (games.isEmpty()) {
            homeBody.setAdapter(null);
            setStatus(text("暂时没有上架的游戏", "No games available yet"));
            return;
        }
        GameListing featured = games.get(0);
        int rows = games.size() > 5 ? 5 : games.size() > 1 ? 4 : 3;
        homeBody.setAdapter(new RecyclerView.Adapter<RecyclerView.ViewHolder>() {
            @NonNull @Override public RecyclerView.ViewHolder onCreateViewHolder(@NonNull android.view.ViewGroup parent, int viewType) {
                FrameLayout frame = new FrameLayout(host);
                frame.setLayoutParams(new android.view.ViewGroup.LayoutParams(-1, -2));
                return new RecyclerView.ViewHolder(frame) {};
            }
            @Override public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
                FrameLayout frame = (FrameLayout) holder.itemView;
                frame.removeAllViews();
                View row;
                if (position == 0) {
                    row = header();
                } else if (position == 1) {
                    LinearLayout feature = new LinearLayout(host);
                    feature.setOrientation(LinearLayout.VERTICAL);
                    TextView eyebrow = label(text("编辑精选", "EDITOR'S PICK"), 12, true);
                    eyebrow.setTextColor(BLUE);
                    feature.addView(eyebrow);
                    FrameLayout hero = hero(featured);
                    LinearLayout.LayoutParams heroParams = new LinearLayout.LayoutParams(-1, dp(224));
                    heroParams.topMargin = dp(9);
                    heroParams.bottomMargin = dp(18);
                    feature.addView(hero, heroParams);
                    tiles.put(featured.id, hero);
                    row = feature;
                } else if (position == 2) {
                    row = shelf(text("本周推荐", "This week"), games, 1, Math.min(5, games.size()));
                } else if (games.size() > 5 && position == 3) {
                    row = shelf(text("继续探索", "Explore more"), games, 5, games.size());
                } else {
                    TextView foot = label(text("选中游戏查看详情  ·  用遥控器或手机操作",
                            "Select a game for details  ·  Play with a remote or phone"), 13, false);
                    foot.setTextColor(MUTED);
                    foot.setPadding(0, dp(14), 0, dp(12));
                    row = foot;
                }
                frame.addView(row, new FrameLayout.LayoutParams(-1, -2));
            }
            @Override public int getItemCount() { return rows; }
        });
        if (requestedGame != null) {
            for (GameListing game : games) if (requestedGame.equals(game.id)) {
                requestedGame = null;
                open(game);
                return;
            }
        }
        homeBody.post(() -> {
            View focus = tiles.get(selected == null ? featured.id : selected);
            if (focus != null && currentDetail == null) focus.requestFocus();
        });
    }

    private View header() {
        LinearLayout block = new LinearLayout(host);
        block.setOrientation(LinearLayout.VERTICAL);
        LinearLayout line = new LinearLayout(host);
        line.setGravity(Gravity.CENTER_VERTICAL);
        TextView brand = label("Game on TV", 26, true);
        line.addView(brand, new LinearLayout.LayoutParams(0, -2, 1));
        TextView update = label(text("应用更新", "Updates"), 14, true);
        update.setGravity(Gravity.CENTER);
        update.setPadding(dp(22), dp(10), dp(22), dp(10));
        focusButton(update, false);
        update.setOnClickListener(v -> host.startActivity(new Intent().setClassName(
                host.getPackageName(), host.getPackageName() + ".AppUpdateActivity")));
        line.addView(update);
        block.addView(line);
        status = label(lastStatus, 13, false);
        status.setTextColor(MUTED);
        LinearLayout.LayoutParams statusParams = new LinearLayout.LayoutParams(-1, -2);
        statusParams.topMargin = dp(4);
        statusParams.bottomMargin = dp(13);
        block.addView(status, statusParams);
        return block;
    }

    private FrameLayout hero(GameListing game) {
        FrameLayout hero = new FrameLayout(host);
        hero.setClipToOutline(true);
        int art = art(game.id, "feature");
        if (art == 0) art = art(game.id, "promo");
        if (art != 0) {
            ImageView image = artwork(art);
            hero.addView(image, new FrameLayout.LayoutParams(-1, -1));
        }
        GradientDrawable shade = new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,
                new int[]{0xf6091325, 0xd3091325, 0x29091325});
        View shading = new View(host);
        shading.setBackground(shade);
        hero.addView(shading, new FrameLayout.LayoutParams(-1, -1));
        LinearLayout copy = new LinearLayout(host);
        copy.setOrientation(LinearLayout.VERTICAL);
        copy.setGravity(Gravity.BOTTOM);
        copy.setPadding(dp(36), dp(30), dp(36), dp(28));
        TextView kicker = label(text("本周精选  ·  " + game.genre, "EDITOR'S PICK  ·  " + game.genreEn), 14, true);
        kicker.setTextColor(0xff9beaff);
        copy.addView(kicker);
        TextView name = label(chinese ? game.title : game.titleEn, 34, true);
        name.setTextColor(Color.WHITE);
        LinearLayout.LayoutParams titleParams = new LinearLayout.LayoutParams(-1, -2);
        titleParams.topMargin = dp(8);
        copy.addView(name, titleParams);
        TextView subtitle = label(chinese ? game.description : game.descriptionEn, 15, false);
        subtitle.setTextColor(0xffe0eaf3);
        LinearLayout.LayoutParams subtitleParams = new LinearLayout.LayoutParams(-1, -2);
        subtitleParams.topMargin = dp(7);
        copy.addView(subtitle, subtitleParams);
        TextView prompt = label(text("查看游戏  ›", "Explore game  ›"), 14, true);
        prompt.setPadding(dp(17), dp(9), dp(17), dp(9));
        prompt.setBackground(pill(0xfff4f8fc, 0xfff4f8fc, 100));
        prompt.setTextColor(INK);
        LinearLayout.LayoutParams promptParams = new LinearLayout.LayoutParams(-2, -2);
        promptParams.topMargin = dp(12);
        copy.addView(prompt, promptParams);
        hero.addView(copy, new FrameLayout.LayoutParams(-1, -1));
        hero.setBackground(pill(0xff15283c, 0xff1d3850, 24));
        hero.setForeground(pill(Color.TRANSPARENT, Color.TRANSPARENT, 20));
        hero.setFocusable(true);
        hero.setClickable(true);
        hero.setOnFocusChangeListener((v, focus) -> {
            hero.setForeground(pill(Color.TRANSPARENT, focus ? 0xff9beaff : Color.TRANSPARENT, 20, focus ? 4 : 0));
            if (focus) selected = game.id;
        });
        hero.setOnClickListener(v -> showDetail(game));
        return hero;
    }

    private View shelf(String title, List<GameListing> games, int from, int to) {
        LinearLayout section = new LinearLayout(host);
        section.setOrientation(LinearLayout.VERTICAL);
        section.setClipChildren(false);
        section.setClipToPadding(false);
        TextView heading = label(title, 21, true);
        LinearLayout.LayoutParams headingParams = new LinearLayout.LayoutParams(-1, -2);
        headingParams.bottomMargin = dp(12);
        section.addView(heading, headingParams);
        HorizontalGridView strip = new HorizontalGridView(host);
        strip.setNumRows(1);
        strip.setRowHeight(cardSize(204));
        strip.setItemSpacing(Math.min(dp(14), 30));
        strip.setHasFixedSize(true);
        strip.setClipChildren(false);
        strip.setClipToPadding(false);
        strip.setAdapter(new RecyclerView.Adapter<RecyclerView.ViewHolder>() {
            @NonNull @Override public RecyclerView.ViewHolder onCreateViewHolder(@NonNull android.view.ViewGroup parent, int viewType) {
                FrameLayout frame = new FrameLayout(host);
                frame.setLayoutParams(new android.view.ViewGroup.LayoutParams(cardWidth(), cardSize(204)));
                return new RecyclerView.ViewHolder(frame) {};
            }
            @Override public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
                GameListing game = games.get(from + position);
                FrameLayout frame = (FrameLayout) holder.itemView;
                frame.removeAllViews();
                View card = gameCard(game);
                frame.addView(card, new FrameLayout.LayoutParams(-1, -1));
                tiles.put(game.id, card);
            }
            @Override public int getItemCount() { return to - from; }
        });
        LinearLayout.LayoutParams stripParams = new LinearLayout.LayoutParams(-1, cardSize(204));
        stripParams.bottomMargin = dp(17);
        section.addView(strip, stripParams);
        return section;
    }

    private View gameCard(GameListing game) {
        LinearLayout card = new LinearLayout(host);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(cardSize(6), cardSize(6), cardSize(6), cardSize(9));
        card.setBackground(pill(Color.WHITE, 0xffdce3eb, 16));
        card.setFocusable(true);
        card.setClickable(true);
        int imageId = art(game.id, "promo");
        if (imageId != 0) {
            ImageView image = cardArtwork(imageId);
            card.addView(image, new LinearLayout.LayoutParams(-1, cardSize(122)));
        } else {
            TextView placeholder = label("◈", 55, true);
            placeholder.setGravity(Gravity.CENTER);
            placeholder.setBackground(pill(0xffd8e9f4, Color.TRANSPARENT, 14));
            card.addView(placeholder, new LinearLayout.LayoutParams(-1, cardSize(122)));
        }
        TextView name = label(chinese ? game.title : game.titleEn, 17, true);
        name.setTextSize(android.util.TypedValue.COMPLEX_UNIT_PX, cardSize(17));
        name.setSingleLine(true);
        name.setEllipsize(android.text.TextUtils.TruncateAt.END);
        LinearLayout.LayoutParams nameParams = new LinearLayout.LayoutParams(-1, -2);
        nameParams.leftMargin = cardSize(8);
        nameParams.topMargin = cardSize(7);
        card.addView(name, nameParams);
        TextView genre = label(chinese ? game.genre : game.genreEn, 12, false);
        genre.setTextSize(android.util.TypedValue.COMPLEX_UNIT_PX, cardSize(12));
        genre.setTextColor(MUTED);
        LinearLayout.LayoutParams genreParams = new LinearLayout.LayoutParams(-1, -2);
        genreParams.leftMargin = cardSize(8);
        card.addView(genre, genreParams);
        card.setOnFocusChangeListener((v, focus) -> {
            card.setBackground(pill(Color.WHITE, focus ? BLUE : 0xffdce3eb, 16, focus ? 4 : 2));
            if (focus) selected = game.id;
        });
        card.setOnClickListener(v -> showDetail(game));
        return card;
    }

    private void showDetail(GameListing game) {
        directLaunch = false;
        currentDetail = game;
        selected = game.id;
        detailStatus = null;
        ScrollView scroll = new ScrollView(host);
        scroll.setVerticalScrollBarEnabled(false);
        LinearLayout page = new LinearLayout(host);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(dp(sidePadding), dp(25), dp(sidePadding), dp(36));
        TextView back = label(text("‹  所有游戏", "‹  All games"), 16, true);
        back.setPadding(dp(16), dp(9), dp(16), dp(9));
        focusButton(back, false);
        back.setOnClickListener(v -> showCatalog());
        page.addView(back, new LinearLayout.LayoutParams(-2, -2));
        int bannerArt = art(game.id, "feature");
        ImageView banner = artwork(bannerArt == 0 ? art(game.id, "promo") : bannerArt);
        LinearLayout.LayoutParams bannerParams = new LinearLayout.LayoutParams(-1, dp(215));
        bannerParams.topMargin = dp(16);
        page.addView(banner, bannerParams);
        TextView genre = label(chinese ? game.genre : game.genreEn, 14, true);
        genre.setTextColor(BLUE);
        LinearLayout.LayoutParams genreParams = new LinearLayout.LayoutParams(-1, -2);
        genreParams.topMargin = dp(24);
        page.addView(genre, genreParams);
        TextView name = label(chinese ? game.title : game.titleEn, 35, true);
        page.addView(name);
        TextView summary = label(chinese ? game.description : game.descriptionEn, 17, false);
        summary.setTextColor(MUTED);
        page.addView(summary);
        TextView play = label(text("开始游戏  ›", "Play now  ›"), 19, true);
        play.setGravity(Gravity.CENTER);
        play.setPadding(dp(32), dp(12), dp(32), dp(12));
        focusButton(play, true);
        play.setOnClickListener(v -> open(game));
        LinearLayout.LayoutParams playParams = new LinearLayout.LayoutParams(-2, -2);
        playParams.topMargin = dp(20);
        page.addView(play, playParams);
        detailStatus = label("", 13, false);
        detailStatus.setTextColor(MUTED);
        LinearLayout.LayoutParams stateParams = new LinearLayout.LayoutParams(-1, -2);
        stateParams.topMargin = dp(8);
        page.addView(detailStatus, stateParams);
        section(page, text("游戏介绍", "About this game"), chinese ? game.detail : game.detailEn);
        section(page, text("操作方式", "Controls"), chinese ? game.controls : game.controlsEn);
        TextView screenshots = label(text("游戏画面", "Screenshots"), 24, true);
        LinearLayout.LayoutParams shotTitleParams = new LinearLayout.LayoutParams(-1, -2);
        shotTitleParams.topMargin = dp(25);
        shotTitleParams.bottomMargin = dp(12);
        page.addView(screenshots, shotTitleParams);
        HorizontalScrollView gallery = new HorizontalScrollView(host);
        gallery.setHorizontalScrollBarEnabled(false);
        LinearLayout images = new LinearLayout(host);
        int count = 0;
        for (int i = 1; i <= 3; i++) {
            int id = art(game.id, "shot_" + i);
            if (id == 0) continue;
            ImageView shot = artwork(id);
            LinearLayout.LayoutParams imageParams = new LinearLayout.LayoutParams(dp(360), dp(204));
            imageParams.rightMargin = dp(16);
            images.addView(shot, imageParams);
            count++;
        }
        if (count == 0) images.addView(artwork(art(game.id, "promo")),
                new LinearLayout.LayoutParams(dp(360), dp(204)));
        gallery.addView(images);
        page.addView(gallery);
        scroll.addView(page);
        root.removeAllViews();
        root.addView(scroll, new FrameLayout.LayoutParams(-1, -1));
        host.setContentView(root);
        play.requestFocus();
    }

    private void section(LinearLayout page, String heading, String body) {
        if (body == null || body.isEmpty()) return;
        TextView title = label(heading, 24, true);
        LinearLayout.LayoutParams titleParams = new LinearLayout.LayoutParams(-1, -2);
        titleParams.topMargin = dp(27);
        page.addView(title, titleParams);
        TextView copy = label(body, 17, false);
        copy.setTextColor(MUTED);
        copy.setLineSpacing(dp(4), 1f);
        LinearLayout.LayoutParams bodyParams = new LinearLayout.LayoutParams(-1, -2);
        bodyParams.topMargin = dp(7);
        page.addView(copy, bodyParams);
    }

    private void showCatalog() {
        currentDetail = null;
        detailStatus = null;
        root.removeAllViews();
        root.addView(catalog, new FrameLayout.LayoutParams(-1, -1));
        host.setContentView(root);
        View focus = tiles.get(selected);
        if (focus == null && !tiles.isEmpty()) focus = tiles.values().iterator().next();
        if (focus != null) focus.requestFocus();
    }

    private void open(GameListing game) {
        if (busy || repository == null) return;
        if (enhancedLauncher != null) {
            enhancedLauncher.launch(game.id);
            return;
        }
        busy = true;
        setStatus(text("正在检查游戏组件…", "Checking game plugin…"));
        worker.execute(() -> {
            try {
                GameContentRepository.Loaded loaded = repository.open(game, (count, total) -> post(() ->
                        setStatus(text("正在下载游戏组件  ", "Downloading game plugin  ") + count * 100 / total + "%")));
                post(() -> {
                    busy = false;
                    try {
                        browser = browserFactory.create(loaded.entry, loaded.loader, this::returnToCenter);
                        browser.create(host);
                        if (visible) browser.start();
                    } catch (Throwable failed) {
                        Log.e("GameOnTVGame", "Unable to start game", failed);
                        closeBrowser();
                        restorePage();
                        setStatus(text("游戏启动失败，请重试", "Unable to start game. Please try again."));
                    }
                });
            } catch (Exception failed) {
                Log.w("GameOnTVGame", "Game download or validation failed", failed);
                post(() -> { busy = false; setStatus(text("游戏组件暂不可用，按确定重试",
                        "Game plugin unavailable. Press OK to retry.")); });
            }
        });
    }

    private void returnToCenter() {
        closeBrowser();
        if (directLaunch && enhancedLauncher == null) {
            // Finish after the matching BACK up reaches this activity, so it cannot
            // also close the detail page underneath the downloadable runtime.
            new Handler(Looper.getMainLooper()).postDelayed(() -> {
                if (!destroyed) host.finish();
            }, 150);
            return;
        }
        restorePage();
        host.getWindow().clearFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        setStatus(text("选择游戏查看详情", "Select a game for details"));
    }

    private void restorePage() {
        if (currentDetail != null) showDetail(currentDetail);
        else showCatalog();
    }

    @Override public void start() { visible = true; if (browser != null) browser.start(); }
    @Override public void stop() { visible = false; if (browser != null) browser.stop(); }
    @Override public boolean dispatchKeyEvent(KeyEvent event) {
        if (event.getKeyCode() == KeyEvent.KEYCODE_BACK) {
            if (event.getAction() == KeyEvent.ACTION_UP && consumeGameBackUp) {
                consumeGameBackUp = false; return true;
            }
            if (browser != null && event.getAction() == KeyEvent.ACTION_DOWN) consumeGameBackUp = true;
        }
        if (browser != null) return browser.dispatchKeyEvent(event);
        if (event.getKeyCode() == KeyEvent.KEYCODE_BACK) {
            if (event.getAction() == KeyEvent.ACTION_UP) {
                if (currentDetail != null) showCatalog();
                else host.finish();
            }
            return true;
        }
        return false;
    }
    @Override public void destroy() {
        destroyed = true;
        worker.shutdownNow();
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
    private void post(Runnable task) {
        host.runOnUiThread(() -> { if (!destroyed && !host.isFinishing()) task.run(); });
    }
    private void setStatus(String message) {
        lastStatus = message;
        if (status != null) status.setText(message);
        if (detailStatus != null) detailStatus.setText(message);
    }
    private int art(String gameId, String role) {
        return host.getResources().getIdentifier("game_base_" + gameId + "_" + role,
                "drawable", host.getPackageName());
    }
    private ImageView artwork(int resource) {
        ImageView image = new ImageView(host);
        image.setScaleType(ImageView.ScaleType.CENTER_CROP);
        image.setBackgroundColor(0xffe3e9ef);
        if (resource != 0) image.setImageResource(resource);
        return image;
    }
    private ImageView cardArtwork(int resource) {
        final float radius = cardSize(12);
        ImageView image = new ImageView(host) {
            private final Path corners = new Path();
            @Override protected void onSizeChanged(int width, int height, int oldWidth, int oldHeight) {
                super.onSizeChanged(width, height, oldWidth, oldHeight);
                corners.reset();
                corners.addRoundRect(0, 0, width, height,
                        new float[]{radius, radius, radius, radius, 0, 0, 0, 0}, Path.Direction.CW);
            }
            @Override protected void onDraw(Canvas canvas) {
                int saved = canvas.save();
                canvas.clipPath(corners);
                super.onDraw(canvas);
                canvas.restoreToCount(saved);
            }
        };
        image.setScaleType(ImageView.ScaleType.CENTER_CROP);
        image.setBackgroundColor(0xffe3e9ef);
        image.setImageResource(resource);
        return image;
    }
    private void focusButton(TextView view, boolean primary) {
        int normal = primary ? BLUE : Color.WHITE;
        view.setTextColor(primary ? Color.WHITE : BLUE);
        view.setBackground(pill(normal, primary ? normal : 0xffd4e1ef, 100));
        view.setFocusable(true);
        view.setClickable(true);
        view.setOnFocusChangeListener((v, focus) -> {
            view.setBackground(pill(focus ? 0xffdcecff : normal, focus ? BLUE : (primary ? BLUE : 0xffd4e1ef), 100, focus ? 4 : 2));
            view.setTextColor(focus ? INK : (primary ? Color.WHITE : BLUE));
        });
    }
    private GradientDrawable pill(int fill, int stroke, int radius) {
        return pill(fill, stroke, radius, 2);
    }
    private GradientDrawable pill(int fill, int stroke, int radius, int strokeWidth) {
        GradientDrawable result = new GradientDrawable();
        result.setColor(fill);
        result.setCornerRadius(dp(radius));
        result.setStroke(dp(strokeWidth), stroke);
        return result;
    }
    private String text(String zh, String en) { return chinese ? zh : en; }
    private int dp(int value) { return Math.round(value * host.getResources().getDisplayMetrics().density); }
    private int cardWidth() { return Math.min(dp(230), 500); }
    private int cardSize(int value) { return Math.round(cardWidth() * value / 230f); }
    private TextView label(String value, int size, boolean bold) {
        TextView view = new TextView(host);
        view.setText(value);
        view.setTextSize(size);
        view.setTextColor(INK);
        if (bold) view.setTypeface(null, Typeface.BOLD);
        return view;
    }
}
