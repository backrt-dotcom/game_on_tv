package com.backrt.gameontv.runtime;

import android.app.Activity;
import android.app.Dialog;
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
import android.view.animation.DecelerateInterpolator;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.util.Log;
import androidx.annotation.NonNull;
import androidx.leanback.widget.HorizontalGridView;
import androidx.leanback.widget.VerticalGridView;
import androidx.recyclerview.widget.RecyclerView;
import androidx.viewpager.widget.PagerAdapter;
import androidx.viewpager.widget.ViewPager;
import com.backrt.gameontv.api.GameRuntimeEntry;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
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
    private VerticalGridView detailBody;
    private TextView status, detailStatus;
    private String lastStatus;
    private GameContentRepository repository;
    private GameRuntimeEntry browser;
    private Dialog exitPrompt;
    private String activeGameId;
    private GameListing currentDetail;
    private View screenshotOverlay;
    private ViewPager screenshotPager;
    private int screenshotReturnPosition;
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
        if (directLaunch) {
            TextView loading = label(text("正在进入游戏…", "Opening game…"), 20, true);
            loading.setTextColor(INK);
            loading.setGravity(Gravity.CENTER);
            root.removeAllViews();
            root.addView(loading, new FrameLayout.LayoutParams(-1, -1));
        }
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
                post(() -> {
                    if (directLaunch) host.finish();
                    else setStatus(text("游戏列表加载失败，请返回重试", "Unable to load games. Please try again."));
                });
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
            if (directLaunch) {
                host.finish();
                return;
            }
            setStatus(text("暂时没有上架的游戏", "No games available yet"));
            return;
        }
        GameListing featured = games.get(0);
        Map<String, List<GameListing>> groups = new LinkedHashMap<>();
        for (String category : new String[]{"racing", "action", "rpg", "shooter", "arcade", "puzzle", "sports", "strategy", "retro"})
            groups.put(category, new ArrayList<>());
        for (GameListing game : games) groups.get(game.category).add(game);
        List<String> categories = new ArrayList<>();
        for (Map.Entry<String, List<GameListing>> group : groups.entrySet())
            if (!group.getValue().isEmpty()) categories.add(group.getKey());
        int rows = categories.size() + 3;
        homeBody.setAdapter(new RecyclerView.Adapter<RecyclerView.ViewHolder>() {
            @NonNull @Override public RecyclerView.ViewHolder onCreateViewHolder(@NonNull android.view.ViewGroup parent, int viewType) {
                FrameLayout frame = new FrameLayout(host);
                frame.setLayoutParams(new android.view.ViewGroup.LayoutParams(-1, -2));
                frame.setClipChildren(false);
                frame.setClipToPadding(false);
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
                    FrameLayout hero = hero(featured, games.size() > 1);
                    LinearLayout.LayoutParams heroParams = new LinearLayout.LayoutParams(-1, dp(224));
                    heroParams.topMargin = dp(9);
                    heroParams.bottomMargin = dp(18);
                    feature.addView(hero, heroParams);
                    tiles.put(featured.id, hero);
                    row = feature;
                } else if (position < categories.size() + 2) {
                    String category = categories.get(position - 2);
                    row = shelf(categoryTitle(category), groups.get(category), position == 2);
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
            if (directLaunch) {
                host.finish();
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

    private FrameLayout hero(GameListing game, boolean hasShelf) {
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
        hero.setForeground(pill(Color.TRANSPARENT, Color.TRANSPARENT, 24));
        hero.setFocusable(true);
        hero.setClickable(true);
        hero.setTag("game_base_home_hero");
        hero.setOnKeyListener((v, keyCode, event) -> {
            if (hasShelf && keyCode == KeyEvent.KEYCODE_DPAD_DOWN && event.getAction() == KeyEvent.ACTION_DOWN) {
                focusGridView(homeBody, 2, "game_base_home_first_card");
                return true;
            }
            return false;
        });
        hero.setOnFocusChangeListener((v, focus) -> {
            hero.setForeground(pill(Color.TRANSPARENT, focus ? BLUE : Color.TRANSPARENT, 24, focus ? 4 : 0));
            animateFocus(hero, focus);
            if (focus) selected = game.id;
        });
        hero.setOnClickListener(v -> showDetail(game));
        return hero;
    }

    private String categoryTitle(String category) {
        switch (category) {
            case "racing": return text("竞速", "Racing");
            case "action": return text("动作冒险", "Action & Adventure");
            case "shooter": return text("射击", "Shooters");
            case "puzzle": return text("益智解谜", "Puzzles");
            case "sports": return text("体育竞技", "Sports");
            case "strategy": return text("策略", "Strategy");
            case "rpg": return text("角色扮演", "Role-playing");
            case "retro": return text("复古游戏", "Retro Games");
            default: return text("街机休闲", "Arcade & Casual");
        }
    }

    private View shelf(String title, List<GameListing> games, boolean firstShelf) {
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
                frame.setClipChildren(false);
                frame.setClipToPadding(false);
                return new RecyclerView.ViewHolder(frame) {};
            }
            @Override public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
                GameListing game = games.get(position);
                FrameLayout frame = (FrameLayout) holder.itemView;
                frame.removeAllViews();
                View card = gameCard(game);
                if (firstShelf) {
                    if (position == 0) card.setTag("game_base_home_first_card");
                    card.setOnKeyListener((v, keyCode, event) -> {
                        if (keyCode == KeyEvent.KEYCODE_DPAD_UP && event.getAction() == KeyEvent.ACTION_DOWN) {
                            focusGridView(homeBody, 1, "game_base_home_hero");
                            return true;
                        }
                        return false;
                    });
                }
                frame.addView(card, new FrameLayout.LayoutParams(-1, -1));
                if (!tiles.containsKey(game.id)) tiles.put(game.id, card);
            }
            @Override public int getItemCount() { return games.size(); }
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
            animateFocus(card, focus);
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
        screenshotOverlay = null;
        screenshotPager = null;
        VerticalGridView detail = new VerticalGridView(host);
        detailBody = detail;
        detail.setNumColumns(1);
        detail.setVerticalScrollBarEnabled(false);
        detail.setClipChildren(false);
        detail.setClipToPadding(false);
        detail.setItemSpacing(dp(14));
        detail.setPadding(dp(sidePadding), dp(22), dp(sidePadding), dp(34));
        detail.setAdapter(new RecyclerView.Adapter<RecyclerView.ViewHolder>() {
            @NonNull @Override public RecyclerView.ViewHolder onCreateViewHolder(@NonNull android.view.ViewGroup parent, int viewType) {
                FrameLayout frame = new FrameLayout(host);
                frame.setLayoutParams(new android.view.ViewGroup.LayoutParams(-1, -2));
                frame.setClipChildren(false);
                frame.setClipToPadding(false);
                return new RecyclerView.ViewHolder(frame) {};
            }
            @Override public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
                FrameLayout frame = (FrameLayout) holder.itemView;
                frame.removeAllViews();
                View row;
                if (position == 0) row = detailHeader(game);
                else if (position == 1) row = detailSection(text("游戏介绍", "About this game"),
                        chinese ? game.detail : game.detailEn, "game_base_detail_about", 0,
                        "game_base_detail_play", 2, "game_base_detail_controls");
                else if (position == 2) row = detailSection(text("操作方式", "Controls"),
                        chinese ? game.controls : game.controlsEn, "game_base_detail_controls", 1,
                        "game_base_detail_about", 3, "game_base_shot_0");
                else row = detailGallery(game);
                frame.addView(row, new FrameLayout.LayoutParams(-1, -2));
            }
            @Override public int getItemCount() { return 4; }
        });
        root.removeAllViews();
        root.addView(detail, new FrameLayout.LayoutParams(-1, -1));
        host.setContentView(root);
        detail.post(() -> {
            if (currentDetail == game) {
                View play = detail.findViewWithTag("game_base_detail_play");
                if (play != null) play.requestFocus();
            }
        });
    }

    private View detailHeader(GameListing game) {
        LinearLayout page = new LinearLayout(host);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setClipChildren(false);
        page.setClipToPadding(false);
        TextView back = label(text("←  游戏中心", "←  Game center"), 15, true);
        back.setTextColor(MUTED);
        back.setPadding(dp(12), dp(8), dp(12), dp(8));
        back.setBackground(pill(Color.TRANSPARENT, Color.TRANSPARENT, 12, 0));
        back.setFocusable(true);
        back.setClickable(true);
        back.setOnFocusChangeListener((v, focused) -> {
            back.setTextColor(focused ? BLUE : MUTED);
            back.setBackground(pill(focused ? 0xffe5f0fc : Color.TRANSPARENT,
                    focused ? BLUE : Color.TRANSPARENT, 12, focused ? 2 : 0));
        });
        back.setOnClickListener(v -> showCatalog());
        page.addView(back, new LinearLayout.LayoutParams(-2, -2));
        int bannerArt = art(game.id, "feature");
        if (bannerArt == 0) bannerArt = art(game.id, "shot_1");
        if (bannerArt == 0) bannerArt = art(game.id, "promo");
        LinearLayout media = new LinearLayout(host);
        int contentWidth = host.getResources().getDisplayMetrics().widthPixels - 2 * dp(sidePadding);
        boolean narrow = contentWidth < dp(650);
        media.setOrientation(narrow ? LinearLayout.VERTICAL : LinearLayout.HORIZONTAL);
        media.setPadding(dp(8), dp(8), dp(8), dp(8));
        media.setBackground(pill(Color.WHITE, 0xffdce3eb, 20, 2));
        media.setClipChildren(false);
        media.setClipToPadding(false);
        LinearLayout.LayoutParams mediaParams = new LinearLayout.LayoutParams(-1, -2);
        mediaParams.topMargin = dp(16);
        page.addView(media, mediaParams);
        ImageView banner = artwork(bannerArt);
        banner.setBackground(pill(0xffdfe8f1, Color.TRANSPARENT, 14, 0));
        banner.setClipToOutline(true);
        LinearLayout.LayoutParams bannerParams = narrow
                ? new LinearLayout.LayoutParams(-1, dp(200))
                : new LinearLayout.LayoutParams(Math.round(contentWidth * .46f), dp(230));
        media.addView(banner, bannerParams);
        LinearLayout overview = new LinearLayout(host);
        overview.setOrientation(LinearLayout.VERTICAL);
        overview.setGravity(Gravity.CENTER_VERTICAL);
        overview.setPadding(dp(28), dp(16), dp(28), dp(16));
        overview.setClipChildren(false);
        overview.setClipToPadding(false);
        LinearLayout.LayoutParams overviewParams = narrow
                ? new LinearLayout.LayoutParams(-1, -2)
                : new LinearLayout.LayoutParams(0, -1, 1);
        media.addView(overview, overviewParams);
        TextView genre = label(chinese ? game.genre : game.genreEn, 14, true);
        genre.setTextColor(BLUE);
        overview.addView(genre);
        TextView name = label(chinese ? game.title : game.titleEn, 35, true);
        overview.addView(name);
        TextView summary = label(chinese ? game.description : game.descriptionEn, 17, false);
        summary.setTextColor(MUTED);
        overview.addView(summary);
        TextView play = label(text("开始游戏  ›", "Play now  ›"), 19, true);
        play.setGravity(Gravity.CENTER);
        play.setPadding(dp(32), dp(12), dp(32), dp(12));
        play.setTag("game_base_detail_play");
        focusButton(play, true);
        play.setOnClickListener(v -> open(game));
        back.setOnKeyListener((v, code, event) -> {
            if (event.getAction() == KeyEvent.ACTION_DOWN && code == KeyEvent.KEYCODE_DPAD_DOWN) {
                play.requestFocus();
                return true;
            }
            return false;
        });
        play.setOnKeyListener((v, code, event) -> {
            if (event.getAction() != KeyEvent.ACTION_DOWN) return false;
            if (code == KeyEvent.KEYCODE_DPAD_UP) {
                back.requestFocus();
                return true;
            }
            if (code == KeyEvent.KEYCODE_DPAD_DOWN) {
                focusDetailView(1, "game_base_detail_about");
                return true;
            }
            return false;
        });
        LinearLayout.LayoutParams playParams = new LinearLayout.LayoutParams(-2, -2);
        playParams.topMargin = dp(16);
        overview.addView(play, playParams);
        detailStatus = label("", 13, false);
        detailStatus.setTextColor(MUTED);
        LinearLayout.LayoutParams stateParams = new LinearLayout.LayoutParams(-1, -2);
        stateParams.topMargin = dp(8);
        overview.addView(detailStatus, stateParams);
        return page;
    }

    private View detailSection(String heading, String body, String tag,
                               int upRow, String upTag, int downRow, String downTag) {
        LinearLayout panel = new LinearLayout(host);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(dp(28), dp(22), dp(28), dp(24));
        panel.setBackground(pill(Color.WHITE, 0xffdce3eb, 20, 2));
        panel.setTag(tag);
        panel.setFocusable(true);
        panel.setOnFocusChangeListener((v, focused) -> {
            panel.setBackground(pill(Color.WHITE, focused ? BLUE : 0xffdce3eb, 20, focused ? 4 : 2));
            animateFocus(panel, focused);
        });
        panel.setOnKeyListener((v, code, event) -> {
            if (event.getAction() != KeyEvent.ACTION_DOWN) return false;
            if (code == KeyEvent.KEYCODE_DPAD_UP) {
                focusDetailView(upRow, upTag);
                return true;
            }
            if (code == KeyEvent.KEYCODE_DPAD_DOWN) {
                focusDetailView(downRow, downTag);
                return true;
            }
            return false;
        });
        TextView title = label(heading, 22, true);
        panel.addView(title);
        TextView copy = label(body, 17, false);
        copy.setTextColor(MUTED);
        copy.setLineSpacing(dp(4), 1f);
        LinearLayout.LayoutParams bodyParams = new LinearLayout.LayoutParams(-1, -2);
        bodyParams.topMargin = dp(9);
        panel.addView(copy, bodyParams);
        return panel;
    }

    private View detailGallery(GameListing game) {
        LinearLayout section = new LinearLayout(host);
        section.setOrientation(LinearLayout.VERTICAL);
        section.setClipChildren(false);
        section.setClipToPadding(false);
        TextView screenshots = label(text("游戏画面", "Screenshots"), 24, true);
        section.addView(screenshots);
        TextView hint = label(text("选择截图，按确定查看大图", "Select a screenshot and press OK to enlarge"), 13, false);
        hint.setTextColor(MUTED);
        LinearLayout.LayoutParams hintParams = new LinearLayout.LayoutParams(-1, -2);
        hintParams.topMargin = dp(4);
        section.addView(hint, hintParams);
        List<Integer> shots = new ArrayList<>();
        for (int i = 1; i <= 3; i++) {
            int id = art(game.id, "shot_" + i);
            if (id != 0) shots.add(id);
        }
        if (shots.isEmpty()) shots.add(art(game.id, "promo"));
        HorizontalGridView gallery = new HorizontalGridView(host);
        gallery.setNumRows(1);
        gallery.setRowHeight(dp(210));
        gallery.setItemSpacing(dp(16));
        gallery.setHasFixedSize(true);
        gallery.setHorizontalScrollBarEnabled(false);
        gallery.setClipChildren(false);
        gallery.setClipToPadding(false);
        gallery.setFocusable(false);
        gallery.setPadding(dp(8), dp(9), dp(8), dp(9));
        gallery.setAdapter(new RecyclerView.Adapter<RecyclerView.ViewHolder>() {
            @NonNull @Override public RecyclerView.ViewHolder onCreateViewHolder(@NonNull android.view.ViewGroup parent, int viewType) {
                FrameLayout frame = new FrameLayout(host);
                frame.setLayoutParams(new android.view.ViewGroup.LayoutParams(Math.min(dp(360), 480), dp(210)));
                frame.setClipChildren(false);
                frame.setClipToPadding(false);
                return new RecyclerView.ViewHolder(frame) {};
            }
            @Override public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
                FrameLayout frame = (FrameLayout) holder.itemView;
                frame.removeAllViews();
                int resource = shots.get(position);
                FrameLayout thumb = new FrameLayout(host);
                thumb.setPadding(dp(6), dp(6), dp(6), dp(6));
                thumb.setBackground(pill(Color.WHITE, 0xffdce3eb, 16, 2));
                thumb.setTag("game_base_shot_" + position);
                thumb.setFocusable(true);
                thumb.setClickable(true);
                ImageView image = artwork(resource);
                image.setBackground(pill(0xffdfe8f1, Color.TRANSPARENT, 12, 0));
                image.setClipToOutline(true);
                thumb.addView(image, new FrameLayout.LayoutParams(-1, -1));
                TextView count = label((position + 1) + " / " + shots.size(), 12, true);
                count.setTextColor(Color.WHITE);
                count.setPadding(dp(11), dp(5), dp(11), dp(5));
                count.setBackground(pill(0xcc102033, Color.TRANSPARENT, 100, 0));
                FrameLayout.LayoutParams badge = new FrameLayout.LayoutParams(-2, -2, Gravity.RIGHT | Gravity.BOTTOM);
                badge.setMargins(0, 0, dp(16), dp(16));
                thumb.addView(count, badge);
                thumb.setOnFocusChangeListener((v, focused) -> {
                    thumb.setBackground(pill(Color.WHITE, focused ? BLUE : 0xffdce3eb, 16, focused ? 4 : 2));
                    animateFocus(thumb, focused);
                });
                thumb.setOnClickListener(v -> showScreenshot(shots, position));
                thumb.setOnKeyListener((v, code, event) -> {
                    if (event.getAction() == KeyEvent.ACTION_DOWN && code == KeyEvent.KEYCODE_DPAD_UP) {
                        focusDetailView(2, "game_base_detail_controls");
                        return true;
                    }
                    return false;
                });
                frame.addView(thumb, new FrameLayout.LayoutParams(-1, -1));
            }
            @Override public int getItemCount() { return shots.size(); }
        });
        LinearLayout.LayoutParams galleryParams = new LinearLayout.LayoutParams(-1, dp(228));
        galleryParams.topMargin = dp(8);
        section.addView(gallery, galleryParams);
        return section;
    }

    private void focusDetailView(int row, String tag) {
        focusGridView(detailBody, row, tag);
    }

    private void focusGridView(VerticalGridView list, int row, String tag) {
        if (list == null) return;
        View visibleTarget = list.findViewWithTag(tag);
        if (visibleTarget != null && visibleTarget.requestFocus()) return;
        list.smoothScrollToPosition(row);
        list.postOnAnimation(new Runnable() {
            private int attempts;
            @Override public void run() {
                if (!list.isAttachedToWindow()) return;
                View target = list.findViewWithTag(tag);
                if (target != null && target.requestFocus()) return;
                if (++attempts < 45) list.postOnAnimation(this);
            }
        });
    }

    private void showScreenshot(List<Integer> shots, int initialPosition) {
        if (screenshotOverlay != null) return;
        FrameLayout overlay = new FrameLayout(host);
        overlay.setBackgroundColor(0xf20b1424);
        overlay.setFocusable(true);
        overlay.setFocusableInTouchMode(true);
        overlay.setClickable(true);
        ViewPager pager = new ViewPager(host);
        pager.setId(View.generateViewId());
        pager.setAdapter(new PagerAdapter() {
            @Override public int getCount() { return shots.size(); }
            @Override public boolean isViewFromObject(@NonNull View view, @NonNull Object object) {
                return view == object;
            }
            @NonNull @Override public Object instantiateItem(@NonNull android.view.ViewGroup container, int position) {
                ImageView image = new ImageView(host);
                image.setImageResource(shots.get(position));
                image.setScaleType(ImageView.ScaleType.FIT_CENTER);
                image.setPadding(dp(66), dp(74), dp(66), dp(68));
                container.addView(image, new android.view.ViewGroup.LayoutParams(-1, -1));
                return image;
            }
            @Override public void destroyItem(@NonNull android.view.ViewGroup container, int position,
                                              @NonNull Object object) {
                container.removeView((View) object);
            }
        });
        overlay.addView(pager, new FrameLayout.LayoutParams(-1, -1));
        TextView close = label(text("←  返回详情", "←  Back to details"), 15, true);
        close.setTextColor(Color.WHITE);
        close.setPadding(dp(12), dp(7), dp(12), dp(7));
        close.setBackground(pill(0x66405470, Color.TRANSPARENT, 12, 0));
        close.setOnClickListener(v -> closeScreenshot());
        FrameLayout.LayoutParams closeParams = new FrameLayout.LayoutParams(-2, -2, Gravity.TOP | Gravity.LEFT);
        closeParams.setMargins(dp(42), dp(28), 0, 0);
        overlay.addView(close, closeParams);
        LinearLayout dots = new LinearLayout(host);
        dots.setGravity(Gravity.CENTER);
        FrameLayout.LayoutParams dotsParams = new FrameLayout.LayoutParams(-2, -2,
                Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
        dotsParams.bottomMargin = dp(27);
        overlay.addView(dots, dotsParams);
        screenshotReturnPosition = initialPosition;
        pager.addOnPageChangeListener(new ViewPager.SimpleOnPageChangeListener() {
            @Override public void onPageSelected(int position) {
                screenshotReturnPosition = position;
                updatePagerDots(dots, shots.size(), position);
            }
        });
        pager.setCurrentItem(initialPosition, false);
        updatePagerDots(dots, shots.size(), initialPosition);
        screenshotOverlay = overlay;
        screenshotPager = pager;
        root.addView(overlay, new FrameLayout.LayoutParams(-1, -1));
        overlay.requestFocus();
    }

    private void updatePagerDots(LinearLayout dots, int count, int selectedPage) {
        dots.removeAllViews();
        for (int i = 0; i < count; i++) {
            View dot = new View(host);
            GradientDrawable circle = new GradientDrawable();
            circle.setShape(GradientDrawable.OVAL);
            circle.setColor(i == selectedPage ? Color.WHITE : Color.TRANSPARENT);
            circle.setStroke(dp(2), Color.WHITE);
            dot.setBackground(circle);
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(dp(10), dp(10));
            params.leftMargin = dp(6);
            params.rightMargin = dp(6);
            dots.addView(dot, params);
        }
        dots.setContentDescription(text("第 " + (selectedPage + 1) + " 张，共 " + count + " 张",
                "Screenshot " + (selectedPage + 1) + " of " + count));
    }

    private void closeScreenshot() {
        if (screenshotOverlay == null) return;
        root.removeView(screenshotOverlay);
        screenshotOverlay = null;
        screenshotPager = null;
        focusDetailView(3, "game_base_shot_" + screenshotReturnPosition);
    }

    private void showCatalog() {
        currentDetail = null;
        detailBody = null;
        detailStatus = null;
        screenshotOverlay = null;
        screenshotPager = null;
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
            // A direct game link should return to that game's detail page.
            if (directLaunch) showDetail(game);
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
                        activeGameId = game.id;
                        browser = browserFactory.create(loaded.entry, loaded.loader, this::requestGameExit);
                        browser.create(host);
                        if (visible) browser.start();
                    } catch (Throwable failed) {
                        Log.e("GameOnTVGame", "Unable to start game", failed);
                        closeBrowser();
                        if (directLaunch) {
                            host.finish();
                            return;
                        }
                        restorePage();
                        setStatus(text("游戏启动失败，请重试", "Unable to start game. Please try again."));
                    }
                });
            } catch (Exception failed) {
                Log.w("GameOnTVGame", "Game download or validation failed", failed);
                post(() -> {
                    busy = false;
                    if (directLaunch) host.finish();
                    else setStatus(text("游戏组件暂不可用，按确定重试",
                            "Game plugin unavailable. Press OK to retry."));
                });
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

    private void requestGameExit() {
        if (destroyed || browser == null || host.isFinishing()) return;
        // Kart already handles its own page-by-page Back and root confirmation.
        if ("kart".equals(activeGameId)) {
            returnToCenter();
            return;
        }
        if (exitPrompt != null && exitPrompt.isShowing()) return;
        Dialog prompt = ExitPrompt.show(host, text("退出游戏？", "Leave game?"),
                text("退出后返回游戏详情", "Return to the game details"),
                text("继续游戏", "Keep playing"), text("退出游戏", "Leave game"), this::returnToCenter);
        exitPrompt = prompt;
        prompt.setOnDismissListener(dialog -> { if (exitPrompt == prompt) exitPrompt = null; });
    }

    private void requestAppExit() {
        if (exitPrompt != null && exitPrompt.isShowing()) return;
        Dialog prompt = ExitPrompt.show(host, text("退出 Game on TV？", "Leave Game on TV?"),
                text("返回电视桌面", "Return to the TV home screen"),
                text("继续浏览", "Keep browsing"), text("退出应用", "Leave app"), host::finish);
        exitPrompt = prompt;
        prompt.setOnDismissListener(dialog -> { if (exitPrompt == prompt) exitPrompt = null; });
    }

    private void restorePage() {
        if (currentDetail != null) showDetail(currentDetail);
        else showCatalog();
    }

    @Override public void start() { visible = true; if (browser != null) browser.start(); }
    @Override public void stop() { visible = false; if (browser != null) browser.stop(); }
    @Override public boolean dispatchKeyEvent(KeyEvent event) {
        if (screenshotOverlay != null) {
            int code = event.getKeyCode();
            if (event.getAction() == KeyEvent.ACTION_UP && (code == KeyEvent.KEYCODE_BACK
                    || code == KeyEvent.KEYCODE_DPAD_CENTER || code == KeyEvent.KEYCODE_ENTER)) closeScreenshot();
            if (event.getAction() == KeyEvent.ACTION_DOWN && screenshotPager != null) {
                if (code == KeyEvent.KEYCODE_DPAD_LEFT)
                    screenshotPager.setCurrentItem(Math.max(0, screenshotPager.getCurrentItem() - 1), true);
                else if (code == KeyEvent.KEYCODE_DPAD_RIGHT)
                    screenshotPager.setCurrentItem(Math.min(screenshotPager.getAdapter().getCount() - 1,
                            screenshotPager.getCurrentItem() + 1), true);
            }
            return true;
        }
        if (browser != null && event.getKeyCode() == KeyEvent.KEYCODE_BACK
                && !"kart".equals(activeGameId)) {
            if (event.getAction() == KeyEvent.ACTION_UP) requestGameExit();
            return true;
        }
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
                else if (directLaunch) host.finish();
                else requestAppExit();
            }
            return true;
        }
        return false;
    }
    @Override public void destroy() {
        destroyed = true;
        if (exitPrompt != null) { exitPrompt.dismiss(); exitPrompt = null; }
        worker.shutdownNow();
        closeBrowser();
    }
    private void closeBrowser() {
        GameRuntimeEntry previous = browser;
        browser = null;
        activeGameId = null;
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
    private int cardWidth() { return Math.min(dp(230), 480); }
    private int cardSize(int value) { return Math.round(cardWidth() * value / 230f); }
    private void animateFocus(View view, boolean focused) {
        view.animate().cancel();
        view.animate().scaleX(focused ? 1.04f : 1f).scaleY(focused ? 1.04f : 1f)
                .setDuration(160).setInterpolator(new DecelerateInterpolator()).start();
    }
    private TextView label(String value, int size, boolean bold) {
        TextView view = new TextView(host);
        view.setText(value);
        view.setTextSize(size);
        view.setTextColor(INK);
        if (bold) view.setTypeface(null, Typeface.BOLD);
        return view;
    }
}
