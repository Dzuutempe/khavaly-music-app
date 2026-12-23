package id.khavayz;

import android.animation.ValueAnimator;
import android.app.Dialog;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.RenderEffect;
import android.graphics.Shader;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.media.AudioManager;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.text.Editable;
import android.text.SpannableString;
import android.text.SpannableStringBuilder;
import android.text.TextWatcher;
import android.text.Spanned;
import android.text.TextUtils;
import android.text.style.ForegroundColorSpan;
import android.text.style.RelativeSizeSpan;
import android.util.DisplayMetrics;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.animation.DecelerateInterpolator;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import androidx.activity.ComponentActivity;
import androidx.activity.EdgeToEdge;
import androidx.activity.OnBackPressedCallback;
import androidx.activity.SystemBarStyle;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.core.graphics.ColorUtils;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsControllerCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.media3.common.MediaItem;
import androidx.media3.common.MediaMetadata;
import androidx.media3.common.PlaybackException;
import androidx.media3.common.Player;
import androidx.media3.exoplayer.ExoPlayer;
import androidx.media3.session.MediaController;
import androidx.media3.session.SessionToken;
import androidx.palette.graphics.Palette;
import com.bumptech.glide.Glide;
import com.bumptech.glide.load.DataSource;
import com.bumptech.glide.load.engine.GlideException;
import com.bumptech.glide.request.RequestListener;
import com.bumptech.glide.request.target.CustomTarget;
import com.bumptech.glide.request.target.Target;
import com.bumptech.glide.request.transition.Transition;

import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.File;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Calendar;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.Future;
import org.json.JSONArray;
import org.json.JSONObject;

public class MainActivity extends ComponentActivity {
  private static final String[] TABS = {"home", "explore", "search", "lib"};
  private static final String[] ALL = {"home", "explore", "search", "lib", "me", "detail"};
  private static final int NAV_H = Ui.BottomBar.NAV_H, MINI_H = Ui.BottomBar.MINI_H, GAP = Ui.BottomBar.GAP;

  private Store store;
  private ExoPlayer player;
  private AudioManager audio;
  private final Handler ui = new Handler(Looper.getMainLooper());
  private FrameLayout root, content, panel;
  private final HashMap<String, ScrollView> sv = new HashMap<>();
  private final HashMap<String, LinearLayout> col = new HashMap<>();
  private Ui.BottomBar bar;
  private Ui.Nav nav;
  private Ui.Glass mini;
  private Ui.DragLayer pv;
  private LinearLayout resBox, panelBody;
  private EditText searchEt;
  private int sw, sh, insetT, insetB;
  private boolean kb, gp, lastPlaying, lastBuf, panelOpen, lyricsMode;
  private String tab = "home", libOpen = null, prevTab = "home";
  private List<Song> results = new ArrayList<>(), queue = new ArrayList<>();
  private Song cur;
  private final HashSet<String> dls = new HashSet<>(), busy = new HashSet<>();
  private List<YT.Line> lyr;
  private int retry = 0, lyrIdx = -2;
  private String lyrKey = "";
  private final List<TextView> lyViews = new ArrayList<>();
  private Runnable sleepR;
  private SharedPreferences sp;
  private long lyrOffset, lyrWaitUntil;
  private boolean lyrPending;
  private Ui.Icon hSync;
  private TextView hRom, hTr;
  private boolean sleepEnd, radioBusy, showRom, showTr, counted, suppressSug;
  private long playedMs;
  private int saveTick, hiSplit = -1;
  private LinearLayout sugBox;
  private Runnable sugR;
  private String detailKey = "";
  private final HashMap<String, View[]> dlUi = new HashMap<>();
  private final HashMap<String, Integer> prog = new HashMap<>();
  private final ArrayList<Runnable> dstack = new ArrayList<>();
  private final HashMap<String, List<Song>> artSongs = new HashMap<>(), albSongs = new HashMap<>();
  private final HashMap<String, List<YT.Album>> artAlbums = new HashMap<>();
  private final HashMap<String, List<Song>> secSongs = new HashMap<>();
  private final HashMap<String, List<YT.Album>> secAlb = new HashMap<>();
  private final HashMap<String, List<String>> trCache = new HashMap<>();
  private List<String> roms, trs;
  private int colMid = 0xFF6B6446, colBot = 0xFF3D3A2A;
  private GradientDrawable pbg, fadeD;

  private ImageView mImg, pArt, hCover;
  private TextView mT, mA, pT, pA, hT, hA, tNow, tMid, tDur;
  private Ui.Icon mPlay, pPlayIc, rwIc, ffIc, bLy, bOut, bQ, shufIc, repIc;
  private Ui.Slider seek, vol;
  private Ui.Mesh mesh;
  private View bgArt, fade, grab, lyHi;
  private FrameLayout pMore, hMore, playBtn;
  private ScrollView lyScroll;
  private LinearLayout lyBody;
  private Ui.Icon vd, vu;

  private final ActivityResultLauncher<String> backupOut =
      registerForActivityResult(new ActivityResultContracts.CreateDocument("application/json"), uri -> { if (uri != null) doBackup(uri); });
  private final ActivityResultLauncher<String[]> backupIn =
      registerForActivityResult(new ActivityResultContracts.OpenDocument(), uri -> { if (uri != null) doRestore(uri); });
  private final ActivityResultLauncher<String[]> picker =
      registerForActivityResult(new ActivityResultContracts.OpenDocument(), uri -> { if (uri != null) importCsv(uri); });

  private int dp(float v) { return Ui.dp(v); }
  private LinearLayout.LayoutParams lp(int w, int h, float wt) { return new LinearLayout.LayoutParams(w, h, wt); }
  private LinearLayout.LayoutParams lp(int w, int h) { return new LinearLayout.LayoutParams(w, h); }
  private void toast(String s) { runOnUiThread(() -> Toast.makeText(this, s, Toast.LENGTH_SHORT).show()); }

  private Ui.Icon icon(String path, boolean fill, int padDp, int color) {
    Ui.Icon i = new Ui.Icon(this, path, fill);
    i.setColor(color);
    i.setPadding(dp(padDp), dp(padDp), dp(padDp), dp(padDp));
    Ui.press(i);
    return i;
  }

  /** Perbarui blur bar bawah secara real time saat isi di belakangnya berubah. */
  private void refreshGlass() {
    if (bar != null) { bar.nav.invalidateGlass(); bar.home.invalidateGlass(); }
  }

  private void bars(boolean lightIcons) {
    WindowInsetsControllerCompat c = WindowCompat.getInsetsController(getWindow(), root);
    c.setAppearanceLightStatusBars(!lightIcons);
    c.setAppearanceLightNavigationBars(!lightIcons);
  }

  private void img(ImageView iv, String url) {
    if (url == null || url.isEmpty()) return;
    Glide.with(getApplicationContext()).load(url).centerCrop().listener(new RequestListener<Drawable>() {
      @Override public boolean onLoadFailed(GlideException e, Object model, Target<Drawable> t, boolean first) { return false; }
      @Override public boolean onResourceReady(Drawable r, Object model, Target<Drawable> t, DataSource ds, boolean first) { refreshGlass(); return false; }
    }).into(iv);
  }

  private ImageView cover(String url, float rDp) {
    ImageView iv = new ImageView(this);
    iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
    iv.setBackgroundColor(Ui.CARD2);
    if (rDp > 0) Ui.clip(iv, rDp);
    img(iv, url);
    return iv;
  }

  @Override protected void onCreate(Bundle b) {
    super.onCreate(b);
    Ui.D = getResources().getDisplayMetrics().density;
    DisplayMetrics dm = getResources().getDisplayMetrics();
    sw = dm.widthPixels; sh = dm.heightPixels;
    sp = getSharedPreferences("khavayz", 0);
    int mode = sp.getInt("theme", 2);
    boolean night = (getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;
    Ui.theme(mode == 2 || (mode == 0 && night));
    SystemBarStyle sbs = Ui.DARK ? SystemBarStyle.dark(Color.TRANSPARENT) : SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT);
    EdgeToEdge.enable(this, sbs, sbs);
    store = new Store(this);
    Stats.init(this);
    showRom = sp.getBoolean("rom", false);
    showTr = sp.getBoolean("tr", false);
    audio = (AudioManager) getSystemService(Context.AUDIO_SERVICE);
    player = PlayerHolder.get(this);
    scanDownloads();
    if (Build.VERSION.SDK_INT >= 33) requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, 1);
    buildUi();
    setContentView(root);
    showLaunchAnimation();
    bars(Ui.DARK);
    new MediaController.Builder(this, new SessionToken(this, new ComponentName(this, PlayerService.class))).buildAsync();
    player.addListener(new Player.Listener() {
      @Override public void onPlayerError(PlaybackException e) {
        MediaItem m = player.getCurrentMediaItem();
        if (m != null && retry < 2) { retry++; YT.invalidate(m.mediaId); player.prepare(); player.play(); }
        else { retry = 0; toast("Gagal memutar (" + e.getErrorCodeName() + "). Coba lagi."); }
      }
      @Override public void onMediaItemTransition(MediaItem m, int reason) { retry = 0; maybeRadio(); saveState(); }
      @Override public void onIsPlayingChanged(boolean p) { if (p) retry = 0; }
      @Override public void onPlayWhenReadyChanged(boolean pw, int reason) {
        if (sleepEnd && !pw && reason == Player.PLAY_WHEN_READY_CHANGE_REASON_END_OF_MEDIA_ITEM) {
          sleepEnd = false;
          player.setPauseAtEndOfMediaItems(false);
        }
      }
    });
    getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
      @Override public void handleOnBackPressed() {
        if (panelOpen) closePanel();
        else if (pv.getVisibility() == View.VISIBLE) closePlayer();
        else if (detailOpen()) popDetail();
        else if (libOpen != null) { libOpen = null; renderLib(); }
        else if (tab.equals("me")) closeMe();
        else if (!tab.equals("home")) { showTab("home"); nav.select(0, false); }
        else moveTaskToBack(true);
      }
    });
    YT.onHome = () -> runOnUiThread(() -> { if (tab.equals("home")) renderHome(); });
    restoreState();
    showTab("home");
    ui.post(tick);
    if (player.getCurrentMediaItem() != null) syncSong();
  }

  /** Intro singkat berlatar hitam dengan animasi simbol musik, tanpa mengubah layout halaman. */
  private void showLaunchAnimation() {
    final FrameLayout splash = new FrameLayout(this);
    splash.setBackgroundColor(Color.BLACK);
    FrameLayout halo = new FrameLayout(this);
    GradientDrawable ring = new GradientDrawable();
    ring.setShape(GradientDrawable.OVAL);
    ring.setColor(0xFF171719);
    ring.setStroke(dp(1), 0x55FFFFFF);
    halo.setBackground(ring);
    FrameLayout.LayoutParams hp = new FrameLayout.LayoutParams(dp(112), dp(112), Gravity.CENTER);
    splash.addView(halo, hp);
    Ui.Icon mark = new Ui.Icon(this, Ui.NOTE, true);
    mark.setColor(Color.WHITE);
    halo.addView(mark, new FrameLayout.LayoutParams(dp(54), dp(54), Gravity.CENTER));
    TextView name = Ui.tv(this, "KHAVALY", 12, 0xCCFFFFFF, true);
    name.setLetterSpacing(0.24f);
    name.setGravity(Gravity.CENTER);
    FrameLayout.LayoutParams np = new FrameLayout.LayoutParams(Ui.MATCH, Ui.WRAP, Gravity.CENTER);
    np.topMargin = dp(170);
    splash.addView(name, np);
    root.addView(splash, new FrameLayout.LayoutParams(Ui.MATCH, Ui.MATCH));
    halo.setScaleX(0.62f); halo.setScaleY(0.62f); halo.setAlpha(0f);
    mark.setRotation(-18f);
    halo.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(520)
        .setInterpolator(new android.view.animation.OvershootInterpolator(0.8f)).start();
    mark.animate().rotation(0f).setDuration(520).start();
    name.setAlpha(0f);
    name.animate().alpha(1f).setStartDelay(180).setDuration(380).start();
    splash.animate().alpha(0f).setStartDelay(850).setDuration(360).withEndAction(() -> {
      root.removeView(splash);
      refreshGlass();
    }).start();
  }

  @Override protected void onStop() { saveState(); Stats.save(); super.onStop(); }

  @Override protected void onDestroy() { ui.removeCallbacks(tick); YT.onHome = null; super.onDestroy(); }

  private void scanDownloads() {
    dls.clear();
    String[] f = getFilesDir().list();
    if (f != null) for (String n : f) if (n.endsWith(".audio")) dls.add(n.substring(0, n.length() - 6));
  }

  /* ================= kerangka UI ================= */

  private void buildUi() {
    root = new FrameLayout(this);
    root.setBackgroundColor(Ui.BG);
    content = new FrameLayout(this);
    content.setBackgroundColor(Ui.BG);
    root.addView(content, new FrameLayout.LayoutParams(Ui.MATCH, Ui.MATCH));
    for (String t : ALL) {
      ScrollView s = new ScrollView(this);
      s.setVerticalScrollBarEnabled(false);
      s.setOverScrollMode(View.OVER_SCROLL_NEVER);
      s.setClipToPadding(false);
      LinearLayout c = new LinearLayout(this);
      c.setOrientation(LinearLayout.VERTICAL);
      s.addView(c, new FrameLayout.LayoutParams(Ui.MATCH, Ui.WRAP));
      s.setOnScrollChangeListener((v, x, y, ox, oy) -> { if (bar != null) { bar.onScroll(y, oy); refreshGlass(); } });
      content.addView(s, new FrameLayout.LayoutParams(Ui.MATCH, Ui.MATCH));
      sv.put(t, s);
      col.put(t, c);
    }
    buildSearch();
    sv.get("detail").setVisibility(View.GONE);

    bar = new Ui.BottomBar(this, content, i -> { libOpen = null; showTab(TABS[i]); });
    nav = bar.nav;
    mini = bar.mini;
    root.addView(bar, new FrameLayout.LayoutParams(sw - dp(16), bar.totalHeight(), Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL));
    buildMini();

    pv = buildPlayer();
    root.addView(pv, new FrameLayout.LayoutParams(Ui.MATCH, Ui.MATCH));
    pv.setVisibility(View.GONE);
    buildPanel();
    root.addView(panel, new FrameLayout.LayoutParams(Ui.MATCH, Ui.MATCH));
    panel.setVisibility(View.GONE);

    root.addOnLayoutChangeListener((v, l, t, r, b, ol, ot, or, ob) -> {
      int nw = r - l, nh = b - t;
      if (nw > 0 && nh > 0 && (nw != sw || nh != sh)) { sw = nw; sh = nh; applyInsets(); }
    });
    ViewCompat.setOnApplyWindowInsetsListener(root, (v, ins) -> {
      Insets sb = ins.getInsets(WindowInsetsCompat.Type.systemBars());
      Insets ime = ins.getInsets(WindowInsetsCompat.Type.ime());
      insetT = sb.top; insetB = sb.bottom; kb = ime.bottom > 0;
      applyInsets();
      return ins;
    });
  }

  private void applyInsets() {
    int navBottom = Math.max(insetB, dp(10));
    FrameLayout.LayoutParams n = (FrameLayout.LayoutParams) bar.getLayoutParams();
    n.bottomMargin = navBottom;
    n.width = sw - dp(16);
    n.height = bar.totalHeight();
    bar.setLayoutParams(n);
    bar.setVisibility(kb ? View.GONE : View.VISIBLE);
    for (ScrollView s : sv.values()) s.setPadding(0, insetT + dp(8), 0, navBottom + dp(NAV_H + GAP + MINI_H + 30));
    layoutPlayer();
    panel.setPadding(dp(20), insetT + dp(8), dp(20), insetB + dp(12));
  }

  private int tabIndex(String t) {
    for (int i = 0; i < TABS.length; i++) if (TABS[i].equals(t)) return i;
    return -1;
  }

  private void showTab(String t) {
    tab = t;
    dstack.clear();
    sv.get("detail").setVisibility(View.GONE);
    for (String k : ALL) if (!k.equals("detail")) sv.get(k).setVisibility(k.equals(t) ? View.VISIBLE : View.GONE);
    if (t.equals("home")) renderHome();
    else if (t.equals("explore")) renderExplore();
    else if (t.equals("lib")) renderLib();
    else if (t.equals("me")) renderMe();
    ScrollView page = sv.get(t);
    if (page != null) {
      page.setAlpha(0f);
      page.setTranslationY(dp(10));
      page.animate().alpha(1f).translationY(0f).setDuration(280)
          .setInterpolator(new DecelerateInterpolator(1.8f)).start();
    }
    bar.setCompact(false);
    refreshGlass();
  }

  /** Halaman Kamu dibuka dari tombol profil di pojok kanan atas. */
  private void openMe() {
    if (!tab.equals("me")) prevTab = tab;
    showTab("me");
    nav.select(-1, false);
  }

  private void closeMe() {
    showTab(prevTab);
    nav.select(tabIndex(prevTab), false);
  }

  private TextView title(String s) {
    TextView t = Ui.tv(this, s, 30, Ui.INK, true);
    t.setPadding(dp(24), dp(20), dp(24), dp(16));
    return t;
  }

  private GradientDrawable card() { return Ui.round(Ui.CARD, 18, 0, 0); }

  /* ================= beranda ================= */

  private static final class Sec {
    final String title, query, kind;
    Sec(String t, String q, String k) { title = t; query = q; kind = k; }
  }

  private static final Sec[] HOME_SECS = {
      new Sec("Populer di Indonesia", "lagu populer indonesia", "songs"),
      new Sec("Baru dirilis", "lagu baru rilis", "songs"),
      new Sec("Suasana hati", "playlist santai galau semangat", "playlists"),
      new Sec("Hits global", "global top hits", "songs"),
      new Sec("Album terbaru", "album baru", "albums"),
      new Sec("Pop Indonesia", "pop indonesia terbaik", "songs"),
      new Sec("K-Pop", "kpop hits", "songs"),
      new Sec("Lo-fi untuk fokus", "lofi hip hop", "songs"),
      new Sec("Playlist olahraga", "playlist workout", "playlists"),
      new Sec("Akustik", "akustik indonesia", "songs"),
      new Sec("Dangdut & koplo", "dangdut koplo hits", "songs"),
      new Sec("Nostalgia", "lagu nostalgia 2000an", "songs")
  };

  private static final Sec[] EXPLORE_SECS = {
      new Sec("Trending sekarang", "trending music", "songs"),
      new Sec("Playlist populer", "playlist terbaik", "playlists"),
      new Sec("Rilis album baru", "new album release", "albums"),
      new Sec("Hits 90-an", "90s hits", "songs"),
      new Sec("Jazz & santai", "jazz santai", "songs")
  };

  private static final int[][] TILE = {
      {0xFFFF5F6D, 0xFFFFC371}, {0xFF11998E, 0xFF38EF7D}, {0xFF4776E6, 0xFF8E54E9}, {0xFFF7971E, 0xFFFFD200},
      {0xFFEE0979, 0xFFFF6A00}, {0xFF00B4DB, 0xFF0083B0}, {0xFF834D9B, 0xFFD04ED6}, {0xFF1D976C, 0xFF93F9B9}
  };

  private static final String[][] TILES = {
      {"Pop", "lagu pop terbaik"}, {"Hip-Hop", "hip hop hits"}, {"Rock", "rock terbaik"}, {"R&B", "rnb hits"},
      {"Dangdut", "dangdut hits"}, {"K-Pop", "kpop hits"}, {"Jazz", "jazz klasik"}, {"Lo-fi", "lofi hip hop"},
      {"Akustik", "akustik indonesia"}, {"Elektronik", "electronic dance hits"}, {"Indie", "indie indonesia"}, {"Reggae", "reggae hits"},
      {"Santai", "lagu santai"}, {"Semangat", "lagu semangat olahraga"}, {"Galau", "lagu galau"}, {"Romantis", "lagu romantis"},
      {"Fokus", "musik fokus belajar"}, {"Tidur", "musik tidur"}, {"Pesta", "party hits"}, {"Perjalanan", "lagu perjalanan"}
  };

  private View titleBar(String text, boolean profile) {
    LinearLayout r = new LinearLayout(this);
    r.setGravity(Gravity.CENTER_VERTICAL);
    r.setPadding(dp(22), dp(20), dp(22), dp(10));
    TextView heading = Ui.tv(this, text, 32, Ui.INK, true);
    heading.setLetterSpacing(-0.035f);
    r.addView(heading, lp(0, Ui.WRAP, 1));
    if (profile) {
      FrameLayout p = new FrameLayout(this);
      p.setBackground(Ui.round(Ui.CARD2, 20, 0, 0));
      Ui.Icon ic = new Ui.Icon(this, Ui.ME, false);
      ic.setColor(Ui.INK);
      ic.stroke(1.9f);
      p.addView(ic, new FrameLayout.LayoutParams(dp(22), dp(22), Gravity.CENTER));
      p.setContentDescription("Kamu");
      p.setOnClickListener(v -> openMe());
      Ui.press(p);
      r.addView(p, lp(dp(40), dp(40)));
    }
    return r;
  }

  private TextView secHeader(String text) {
    TextView h = Ui.tv(this, text, 21, Ui.INK, true);
    h.setPadding(dp(22), dp(24), dp(22), dp(13));
    h.setLetterSpacing(-0.015f);
    return h;
  }

  private View skeleton(String kind) {
    LinearLayout row = new LinearLayout(this);
    row.setPadding(dp(20), 0, dp(20), 0);
    boolean hero = kind.equals("hero");
    for (int i = 0; i < 3; i++) {
      View v = new View(this);
      v.setBackground(Ui.round(Ui.CARD, hero ? 22 : 14, 0, 0));
      LinearLayout.LayoutParams p = lp(dp(hero ? 290 : 146), dp(hero ? 190 : 146));
      p.rightMargin = dp(12);
      row.addView(v, p);
    }
    return row;
  }

  private HorizontalScrollView hscroll(LinearLayout row) {
    HorizontalScrollView hs = new HorizontalScrollView(this);
    hs.setHorizontalScrollBarEnabled(false);
    hs.setOverScrollMode(View.OVER_SCROLL_NEVER);
    hs.setOnScrollChangeListener((v, x, y, ox, oy) -> refreshGlass());
    hs.addView(row);
    return hs;
  }

  private View card(String art, String title, String sub, View.OnClickListener l) {
    LinearLayout cd = new LinearLayout(this);
    cd.setOrientation(LinearLayout.VERTICAL);
    cd.addView(cover(art, 18), lp(dp(150), dp(150)));
    TextView t = Ui.tv(this, title, 14, Ui.INK, true);
    t.setMaxLines(2); t.setEllipsize(TextUtils.TruncateAt.END);
    t.setPadding(dp(2), dp(8), dp(2), 0);
    cd.addView(t);
    if (sub != null && !sub.isEmpty()) {
      TextView a = Ui.tv(this, sub, 12, Ui.SUB, false);
      a.setSingleLine(); a.setEllipsize(TextUtils.TruncateAt.END);
      a.setPadding(dp(2), dp(2), dp(2), 0);
      cd.addView(a);
    }
    cd.setOnClickListener(l);
    Ui.press(cd);
    return cd;
  }

  private View songCarousel(final List<Song> list) {
    LinearLayout row = new LinearLayout(this);
    row.setPadding(dp(20), 0, dp(8), 0);
    for (int i = 0; i < list.size(); i++) {
      final int idx = i;
      Song s = list.get(i);
      LinearLayout.LayoutParams p = lp(dp(150), Ui.WRAP);
      p.rightMargin = dp(12);
      row.addView(card(s.art, s.title, s.artistClean(), v -> playList(list, idx)), p);
    }
    return hscroll(row);
  }

  private View albumCarousel(List<YT.Album> list, boolean hero) {
    LinearLayout row = new LinearLayout(this);
    row.setPadding(dp(20), 0, dp(8), 0);
    for (final YT.Album a : list) {
      View v;
      if (hero) {
        FrameLayout f = new FrameLayout(this);
        Ui.clip(f, 22);
        f.addView(cover(a.art, 0), new FrameLayout.LayoutParams(Ui.MATCH, Ui.MATCH));
        View scrim = new View(this);
        scrim.setBackground(new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, new int[]{0x00000000, 0xCC000000}));
        f.addView(scrim, new FrameLayout.LayoutParams(Ui.MATCH, dp(120), Gravity.BOTTOM));
        LinearLayout tx = new LinearLayout(this);
        tx.setOrientation(LinearLayout.VERTICAL);
        tx.setPadding(dp(16), 0, dp(16), dp(14));
        TextView tag = Ui.tv(this, "PLAYLIST", 10, 0xB3FFFFFF, true);
        tag.setLetterSpacing(0.1f);
        TextView t = Ui.tv(this, a.name, 18, Color.WHITE, true);
        t.setMaxLines(2); t.setEllipsize(TextUtils.TruncateAt.END);
        t.setPadding(0, dp(3), 0, 0);
        tx.addView(tag); tx.addView(t);
        if (!a.artist.isEmpty()) {
          TextView sub = Ui.tv(this, a.artist, 12, 0xBFFFFFFF, false);
          sub.setSingleLine(); sub.setEllipsize(TextUtils.TruncateAt.END);
          sub.setPadding(0, dp(2), 0, 0);
          tx.addView(sub);
        }
        f.addView(tx, new FrameLayout.LayoutParams(Ui.MATCH, Ui.WRAP, Gravity.BOTTOM));
        f.setOnClickListener(x -> pushDetail(() -> renderAlbum(a)));
        Ui.press(f);
        v = f;
      } else {
        v = card(a.art, a.name, a.artist, x -> pushDetail(() -> renderAlbum(a)));
      }
      LinearLayout.LayoutParams p = hero ? lp(dp(290), dp(190)) : lp(dp(150), Ui.WRAP);
      p.rightMargin = dp(12);
      row.addView(v, p);
    }
    return hscroll(row);
  }

  /** Satu bagian beranda: judul + carousel yang dimuat di latar belakang (dengan cache). */
  private View sectionView(final Sec s) {
    final LinearLayout box = new LinearLayout(this);
    box.setOrientation(LinearLayout.VERTICAL);
    box.addView(secHeader(s.title));
    final FrameLayout holder = new FrameLayout(this);
    box.addView(holder, lp(Ui.MATCH, Ui.WRAP));
    holder.addView(skeleton(s.kind));
    if (s.kind.equals("songs")) {
      List<Song> c = secSongs.get(s.query);
      if (c != null) { fillSongs(box, holder, c); return box; }
      YT.POOL.execute(() -> {
        List<Song> r;
        try { r = YT.search(s.query); } catch (Exception e) { r = new ArrayList<>(); }
        final List<Song> fr = r;
        runOnUiThread(() -> { secSongs.put(s.query, fr); fillSongs(box, holder, fr); });
      });
    } else {
      final String key = s.kind + ":" + s.query;
      List<YT.Album> c = secAlb.get(key);
      if (c != null) { fillAlbums(box, holder, c, s.kind.equals("hero")); return box; }
      YT.POOL.execute(() -> {
        List<YT.Album> r;
        try { r = s.kind.equals("albums") ? YT.newAlbums(s.query) : YT.playlists(s.query); } catch (Exception e) { r = new ArrayList<>(); }
        final List<YT.Album> fr = r;
        runOnUiThread(() -> { secAlb.put(key, fr); fillAlbums(box, holder, fr, s.kind.equals("hero")); });
      });
    }
    return box;
  }

  private void fillSongs(View box, FrameLayout holder, List<Song> l) {
    holder.removeAllViews();
    if (l.isEmpty()) { box.setVisibility(View.GONE); return; }
    holder.addView(songCarousel(l));
  }

  private void fillAlbums(View box, FrameLayout holder, List<YT.Album> l, boolean hero) {
    holder.removeAllViews();
    if (l.isEmpty()) { box.setVisibility(View.GONE); return; }
    holder.addView(albumCarousel(l, hero));
  }

  private View artistsRow() {
    java.util.LinkedHashMap<String, String> m = new java.util.LinkedHashMap<>();
    List<Song> all = new ArrayList<>(store.get("Favorit"));
    all.addAll(store.get("Riwayat"));
    for (Song s : all) { String a = s.artistClean(); if (!a.isEmpty() && !m.containsKey(a)) m.put(a, s.art); if (m.size() >= 10) break; }
    if (m.size() < 3) return null;
    LinearLayout box = new LinearLayout(this);
    box.setOrientation(LinearLayout.VERTICAL);
    box.addView(secHeader("Artis untukmu"));
    LinearLayout row = new LinearLayout(this);
    row.setPadding(dp(20), 0, dp(8), 0);
    for (final java.util.Map.Entry<String, String> e : m.entrySet()) {
      LinearLayout it = new LinearLayout(this);
      it.setOrientation(LinearLayout.VERTICAL);
      it.setGravity(Gravity.CENTER_HORIZONTAL);
      it.addView(cover(e.getValue(), 48), lp(dp(96), dp(96)));
      TextView t = Ui.tv(this, e.getKey(), 13, Ui.INK, true);
      t.setSingleLine(); t.setEllipsize(TextUtils.TruncateAt.END);
      t.setGravity(Gravity.CENTER);
      t.setPadding(0, dp(8), 0, 0);
      it.addView(t, lp(dp(96), Ui.WRAP));
      it.setOnClickListener(v -> openArtist(e.getKey()));
      Ui.press(it);
      LinearLayout.LayoutParams p = lp(dp(96), Ui.WRAP);
      p.rightMargin = dp(14);
      row.addView(it, p);
    }
    box.addView(hscroll(row));
    return box;
  }

  private void renderHome() {
    LinearLayout c = col.get("home");
    c.removeAllViews();
    c.addView(titleBar("Beranda", true));
    c.addView(sectionView(new Sec("Playlist pilihan", "playlist lagu populer indonesia", "hero")));
    List<Song> hist = store.get("Riwayat");
    if (!hist.isEmpty()) {
      c.addView(secHeader("Dengarkan lagi"));
      c.addView(songCarousel(new ArrayList<>(hist.size() > 15 ? hist.subList(0, 15) : hist)));
    }
    View ar = artistsRow();
    if (ar != null) c.addView(ar);
    for (Sec s : HOME_SECS) c.addView(sectionView(s));
  }

  private void renderExplore() {
    LinearLayout c = col.get("explore");
    c.removeAllViews();
    c.addView(titleBar("Jelajah", true));
    c.addView(secHeader("Genre & suasana"));
    for (int r = 0; r < TILES.length; r += 2) {
      LinearLayout row = new LinearLayout(this);
      row.setPadding(dp(14), 0, dp(14), 0);
      for (int k = 0; k < 2; k++) {
        final String[] t = TILES[r + k];
        int[] col2 = TILE[(r + k) % TILE.length];
        FrameLayout f = new FrameLayout(this);
        GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.TL_BR, col2);
        g.setCornerRadius(dp(16));
        f.setBackground(g);
        TextView tx = Ui.tv(this, t[0], 16, Color.WHITE, true);
        tx.setPadding(dp(14), 0, dp(10), dp(12));
        f.addView(tx, new FrameLayout.LayoutParams(Ui.WRAP, Ui.WRAP, Gravity.BOTTOM | Gravity.START));
        f.setOnClickListener(v -> openQuery(t[0], t[1]));
        Ui.press(f);
        LinearLayout.LayoutParams p = lp(0, dp(78), 1);
        p.setMargins(dp(6), dp(6), dp(6), dp(6));
        row.addView(f, p);
      }
      c.addView(row);
    }
    for (Sec s : EXPLORE_SECS) c.addView(sectionView(s));
  }

  public void openQuery(final String title, final String query) {
    pushDetail(() -> renderQuery(title, query));
  }

  private void renderQuery(final String title, final String query) {
    LinearLayout c = dcol("q:" + query);
    c.addView(dheader(title));
    List<Song> l = secSongs.get(query);
    if (l == null) {
      c.addView(info("Memuat…"));
      YT.POOL.execute(() -> {
        List<Song> r;
        try { r = YT.search(query); } catch (Exception e) { r = new ArrayList<>(); }
        final List<Song> fr = r;
        runOnUiThread(() -> { secSongs.put(query, fr); if (detailKey.equals("q:" + query) && detailOpen()) renderQuery(title, query); });
      });
      return;
    }
    if (l.isEmpty()) { c.addView(info("Tidak ada hasil")); return; }
    c.addView(actionRow(l, null, null));
    for (int i = 0; i < l.size(); i++) c.addView(songRow(l.get(i), l, i));
  }

  /* ================= cari ================= */

  private void buildSearch() {
    LinearLayout c = col.get("search");
    c.addView(title("Cari"));
    searchEt = new EditText(this);
    searchEt.setHint("Cari lagu, artis…");
    searchEt.setHintTextColor(Ui.SUB);
    searchEt.setTextColor(Ui.INK);
    searchEt.setTextSize(15);
    searchEt.setSingleLine();
    searchEt.setImeOptions(EditorInfo.IME_ACTION_SEARCH);
    searchEt.setBackground(Ui.round(Ui.CARD2, 24, Ui.DARK ? 0x22FFFFFF : 0x18000000, 1));
    searchEt.setPadding(dp(20), dp(15), dp(20), dp(15));
    searchEt.setElevation(dp(2));
    searchEt.setOnEditorActionListener((v, a, e) -> { runSearch(v.getText().toString()); return true; });
    searchEt.addTextChangedListener(new TextWatcher() {
      @Override public void beforeTextChanged(CharSequence x, int a, int b, int c2) { }
      @Override public void onTextChanged(CharSequence x, int a, int b, int c2) { }
      @Override public void afterTextChanged(Editable e) {
        if (suppressSug) return;
        ui.removeCallbacks(sugR);
        final String q = e.toString().trim();
        sugR = () -> loadSug(q);
        ui.postDelayed(sugR, q.isEmpty() ? 0 : 250);
      }
    });
    searchEt.setOnFocusChangeListener((v, f) -> { if (f) loadSug(searchEt.getText().toString().trim()); });
    LinearLayout.LayoutParams l = lp(Ui.MATCH, Ui.WRAP);
    l.setMargins(dp(22), dp(4), dp(22), dp(10));
    c.addView(searchEt, l);
    sugBox = new LinearLayout(this);
    sugBox.setOrientation(LinearLayout.VERTICAL);
    sugBox.setVisibility(View.GONE);
    c.addView(sugBox, lp(Ui.MATCH, Ui.WRAP));
    resBox = new LinearLayout(this);
    resBox.setOrientation(LinearLayout.VERTICAL);
    c.addView(resBox, lp(Ui.MATCH, Ui.WRAP));
  }

  private void setQuery(String q) {
    suppressSug = true;
    searchEt.setText(q);
    searchEt.setSelection(q.length());
    suppressSug = false;
  }

  private List<String> history() {
    List<String> l = new ArrayList<>();
    try {
      JSONArray a = new JSONArray(sp.getString("sh", "[]"));
      for (int i = 0; i < a.length(); i++) l.add(a.getString(i));
    } catch (Exception ignored) { }
    return l;
  }

  private void saveHistory(List<String> l) { sp.edit().putString("sh", new JSONArray(l).toString()).apply(); }

  private void addHistory(String q) {
    List<String> l = history();
    l.remove(q);
    l.add(0, q);
    while (l.size() > 15) l.remove(l.size() - 1);
    saveHistory(l);
  }

  private void loadSug(final String q) {
    if (q.isEmpty()) { showSug(history(), true); return; }
    YT.POOL.execute(() -> {
      try {
        final List<String> r = YT.suggest(q);
        runOnUiThread(() -> { if (searchEt.getText().toString().trim().equals(q)) showSug(r, false); });
      } catch (Exception ignored) { }
    });
  }

  private void showSug(List<String> items, boolean hist) {
    sugBox.removeAllViews();
    if (items.isEmpty()) { sugBox.setVisibility(View.GONE); return; }
    sugBox.setVisibility(View.VISIBLE);
    if (hist) {
      LinearLayout hd = new LinearLayout(this);
      hd.setGravity(Gravity.CENTER_VERTICAL);
      hd.setPadding(dp(24), dp(8), dp(24), dp(2));
      hd.addView(Ui.tv(this, "TERAKHIR DICARI", 11, Ui.SUB, true), lp(0, Ui.WRAP, 1));
      TextView clr = Ui.tv(this, "Hapus", 12.5f, Ui.SUB, true);
      clr.setPadding(dp(8), dp(6), 0, dp(6));
      clr.setOnClickListener(v -> { saveHistory(new ArrayList<String>()); showSug(new ArrayList<String>(), true); });
      hd.addView(clr);
      sugBox.addView(hd);
    }
    for (int i = 0; i < Math.min(8, items.size()); i++) {
      final String q = items.get(i);
      LinearLayout r = new LinearLayout(this);
      r.setGravity(Gravity.CENTER_VERTICAL);
      r.setPadding(dp(24), dp(11), dp(24), dp(11));
      Ui.Icon ic = new Ui.Icon(this, hist ? Ui.CLOCK : Ui.SEARCH, false);
      ic.setColor(Ui.SUB);
      r.addView(ic, lp(dp(18), dp(18)));
      TextView t = Ui.tv(this, q, 15, Ui.INK, false);
      t.setSingleLine(); t.setEllipsize(TextUtils.TruncateAt.END);
      t.setPadding(dp(14), 0, 0, 0);
      r.addView(t, lp(0, Ui.WRAP, 1));
      r.setOnClickListener(v -> { setQuery(q); runSearch(q); });
      sugBox.addView(r);
    }
  }

  private void runSearch(String q) {
    if (q.trim().isEmpty()) return;
    q = q.trim();
    addHistory(q);
    ui.removeCallbacks(sugR);
    sugBox.setVisibility(View.GONE);
    searchEt.clearFocus();
    final String query = q;
    InputMethodManager im = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
    im.hideSoftInputFromWindow(searchEt.getWindowToken(), 0);
    resBox.removeAllViews();
    resBox.addView(info("Mencari…"));
    YT.POOL.execute(() -> {
      try {
        List<Song> r = YT.search(query);
        for (int i = 0; i < Math.min(2, r.size()); i++) YT.prefetch(r.get(i).url);
        runOnUiThread(() -> { results = r; renderResults(); });
      } catch (Exception e) {
        runOnUiThread(() -> { resBox.removeAllViews(); resBox.addView(info("Pencarian gagal: " + e.getMessage())); });
      }
    });
  }

  private void renderResults() {
    resBox.removeAllViews();
    if (results.isEmpty()) { resBox.addView(info("Tidak ada hasil")); return; }
    for (int i = 0; i < results.size(); i++) resBox.addView(songRow(results.get(i), results, i));
    refreshGlass();
  }

  private TextView info(String s) {
    TextView t = Ui.tv(this, s, 14, Ui.SUB, false);
    t.setPadding(dp(24), dp(14), dp(24), dp(14));
    return t;
  }

  private View songRow(Song s, List<Song> list, int i) { return songRow(s, list, i, null); }

  private View songRow(final Song s, final List<Song> list, final int i, final String owner) {
    LinearLayout r = new LinearLayout(this);
    r.setGravity(Gravity.CENTER_VERTICAL);
    r.setPadding(dp(20), dp(7), dp(10), dp(7));
    r.addView(cover(s.art, 12), lp(dp(52), dp(52)));
    LinearLayout t = new LinearLayout(this);
    t.setOrientation(LinearLayout.VERTICAL);
    TextView a = Ui.tv(this, s.title, 15, Ui.INK, true);
    a.setSingleLine(); a.setEllipsize(TextUtils.TruncateAt.END);
    TextView b = Ui.tv(this, s.artistClean(), 12.5f, Ui.SUB, false);
    b.setSingleLine(); b.setEllipsize(TextUtils.TruncateAt.END);
    b.setPadding(0, dp(3), 0, 0);
    t.addView(a); t.addView(b);
    LinearLayout.LayoutParams tl = lp(0, Ui.WRAP, 1);
    tl.setMargins(dp(12), 0, dp(4), 0);
    r.addView(t, tl);
    boolean f = store.fav(s);
    final Ui.Icon fav = icon(Ui.HEART, f, 9, f ? Ui.ACT : Ui.SUB);
    fav.setOnClickListener(v -> { store.toggleFav(s); boolean n = store.fav(s); fav.set(Ui.HEART, n); fav.setColor(n ? Ui.ACT : Ui.SUB); });
    r.addView(fav, lp(dp(40), dp(40)));
    boolean d = dls.contains(s.id());
    FrameLayout dc = new FrameLayout(this);
    final Ui.Icon dl = icon(d ? Ui.CHECK : Ui.DL, false, 9, d ? Ui.ACT : Ui.SUB);
    final TextView pct = Ui.tv(this, "", 11, Ui.SUB, true);
    pct.setGravity(Gravity.CENTER);
    pct.setVisibility(View.GONE);
    dc.addView(dl, new FrameLayout.LayoutParams(Ui.MATCH, Ui.MATCH));
    dc.addView(pct, new FrameLayout.LayoutParams(Ui.MATCH, Ui.MATCH));
    dlUi.put(s.id(), new View[]{dl, pct});
    if (busy.contains(s.id())) { dl.setVisibility(View.INVISIBLE); pct.setVisibility(View.VISIBLE); Integer pr = prog.get(s.id()); pct.setText((pr == null ? 0 : pr) + "%"); }
    dl.setOnClickListener(v -> download(s));
    r.addView(dc, lp(dp(40), dp(40)));
    r.setOnClickListener(v -> playList(list, i));
    r.setOnLongClickListener(v -> { songMenu(s, false); return true; });
    if (owner != null) attachSwipe(r, () -> removeFrom(owner, s));
    return r;
  }

  /** Geser ke kiri untuk menghapus baris dari daftar. */
  private void attachSwipe(final View r, final Runnable onRemove) {
    r.setOnTouchListener(new View.OnTouchListener() {
      float x0, y0;
      boolean swiping;
      @Override public boolean onTouch(View v, MotionEvent e) {
        float dx = e.getRawX() - x0, dy = e.getRawY() - y0;
        switch (e.getActionMasked()) {
          case MotionEvent.ACTION_DOWN: x0 = e.getRawX(); y0 = e.getRawY(); swiping = false; return false;
          case MotionEvent.ACTION_MOVE:
            if (!swiping && dx < -dp(14) && Math.abs(dx) > Math.abs(dy) * 1.6f) {
              swiping = true;
              if (v.getParent() != null) v.getParent().requestDisallowInterceptTouchEvent(true);
              v.setPressed(false);
            }
            if (swiping) { v.setTranslationX(Math.min(0, dx)); v.setAlpha(1f - Math.min(1f, -dx / (v.getWidth() * 0.8f))); return true; }
            return false;
          case MotionEvent.ACTION_UP: case MotionEvent.ACTION_CANCEL:
            if (swiping) {
              swiping = false;
              if (e.getActionMasked() == MotionEvent.ACTION_UP && v.getTranslationX() < -v.getWidth() * 0.35f) {
                v.animate().translationX(-v.getWidth()).alpha(0f).setDuration(160).withEndAction(onRemove).start();
              } else {
                v.animate().translationX(0f).alpha(1f).setDuration(180).start();
              }
              return true;
            }
            return false;
          default: return false;
        }
      }
    });
  }

  private void removeFrom(String owner, Song s) {
    List<Song> l = new ArrayList<>(store.get(owner));
    l.remove(s);
    store.put(owner, l);
    if (owner.equals("Unduhan")) { s.file(this).delete(); dls.remove(s.id()); }
    toast("Dihapus dari " + owner);
    if (libOpen != null) renderLib();
  }

  /* ================= pustaka & kamu ================= */

  private boolean isReserved(String n) { return n.equals("Favorit") || n.equals("Unduhan") || n.equals("Riwayat"); }

  private TextView pillBtn(String text, Runnable r) {
    TextView t = Ui.tv(this, text, 13.5f, Ui.INK, true);
    t.setPadding(dp(18), dp(11), dp(18), dp(11));
    t.setBackground(Ui.round(Ui.CARD, 22, 0, 0));
    t.setOnClickListener(v -> r.run());
    Ui.press(t);
    return t;
  }

  private void renderLib() {
    LinearLayout c = col.get("lib");
    c.removeAllViews();
    if (libOpen != null) {
      final String name = libOpen;
      LinearLayout hd = new LinearLayout(this);
      hd.setGravity(Gravity.CENTER_VERTICAL);
      hd.setPadding(dp(12), dp(14), dp(12), dp(6));
      Ui.Icon back = icon(Ui.DOWN, false, 10, Ui.INK);
      back.setRotation(90);
      back.setOnClickListener(v -> { libOpen = null; renderLib(); });
      hd.addView(back, lp(dp(44), dp(44)));
      hd.addView(Ui.tv(this, name, 22, Ui.INK, true), lp(0, Ui.WRAP, 1));
      Ui.Icon mn = icon(Ui.DOTS, false, 9, Ui.INK);
      mn.stroke(3.2f);
      mn.setOnClickListener(v -> libMenu(name));
      hd.addView(mn, lp(dp(44), dp(44)));
      c.addView(hd);
      List<Song> l = store.get(name);
      if (l.isEmpty()) c.addView(info("Belum ada lagu. Tahan lama sebuah lagu untuk menambahkannya ke playlist."));
      else c.addView(info("Geser ke kiri untuk menghapus lagu dari daftar ini."));
      for (int i = 0; i < l.size(); i++) c.addView(songRow(l.get(i), l, i, name));
      return;
    }
    c.addView(titleBar("Pustaka", true));
    LinearLayout act = new LinearLayout(this);
    act.setPadding(dp(24), 0, dp(24), dp(10));
    TextView np = pillBtn("+  Playlist baru", () -> newPlaylist(null));
    TextView imp = pillBtn("Impor Spotify (CSV)", () -> picker.launch(new String[]{"text/*"}));
    LinearLayout.LayoutParams pl = lp(Ui.WRAP, Ui.WRAP);
    pl.rightMargin = dp(8);
    act.addView(np, pl);
    act.addView(imp);
    c.addView(act);
    List<String> names = new ArrayList<>();
    names.add("Favorit"); names.add("Unduhan"); names.add("Riwayat");
    for (String k : store.m.keySet()) if (!names.contains(k)) names.add(k);
    for (final String n : names) {
      LinearLayout r = new LinearLayout(this);
      r.setGravity(Gravity.CENTER_VERTICAL);
      r.setBackground(card());
      r.setPadding(dp(18), 0, dp(18), 0);
      Ui.Icon ic = new Ui.Icon(this, Ui.NOTE, false);
      ic.setColor(Ui.ACT);
      r.addView(ic, lp(dp(24), dp(24)));
      TextView t = Ui.tv(this, n, 15.5f, Ui.INK, true);
      t.setPadding(dp(14), 0, 0, 0);
      r.addView(t, lp(0, Ui.WRAP, 1));
      r.addView(Ui.tv(this, "" + store.get(n).size(), 13, Ui.SUB, false));
      r.setOnClickListener(v -> { libOpen = n; renderLib(); });
      Ui.press(r);
      LinearLayout.LayoutParams l = lp(Ui.MATCH, dp(58));
      l.setMargins(dp(20), dp(5), dp(20), dp(5));
      c.addView(r, l);
    }
    refreshGlass();
  }

  private void libMenu(final String name) {
    final List<Song> l = store.get(name);
    List<String> lb = new ArrayList<>();
    List<Runnable> ac = new ArrayList<>();
    lb.add("Putar semua"); ac.add(() -> playAll(l, false));
    lb.add("Putar acak"); ac.add(() -> playAll(l, true));
    lb.add("Unduh semua"); ac.add(() -> downloadAll(l));
    if (!isReserved(name)) {
      lb.add("Ganti nama"); ac.add(() -> Dialogs.input(this, "Ganti nama", "Nama playlist", name, insetB, n -> renamePlaylist(name, n)));
      lb.add("Hapus playlist"); ac.add(() -> { store.remove(name); libOpen = null; renderLib(); toast("Playlist dihapus"); });
    } else if (name.equals("Unduhan")) {
      lb.add("Hapus semua unduhan"); ac.add(this::clearDownloads);
    } else {
      lb.add("Kosongkan"); ac.add(() -> { store.put(name, new ArrayList<Song>()); renderLib(); });
    }
    sheet(name, l.size() + " lagu", lb.toArray(new String[0]), ac.toArray(new Runnable[0]));
  }

  private void renamePlaylist(String old, String neu) {
    if (isReserved(neu) || (store.m.containsKey(neu) && !neu.equals(old))) { toast("Nama sudah dipakai"); return; }
    java.util.LinkedHashMap<String, List<Song>> n = new java.util.LinkedHashMap<>();
    for (java.util.Map.Entry<String, List<Song>> e : store.m.entrySet()) n.put(e.getKey().equals(old) ? neu : e.getKey(), e.getValue());
    store.m.clear();
    store.m.putAll(n);
    store.save();
    libOpen = neu;
    renderLib();
  }

  private void newPlaylist(final java.util.function.Consumer<String> after) {
    Dialogs.input(this, "Playlist baru", "Nama playlist", "", insetB, n -> {
      if (isReserved(n) || store.m.containsKey(n)) { toast("Nama sudah dipakai"); return; }
      store.put(n, new ArrayList<Song>());
      if (after != null) after.accept(n);
      else if (tab.equals("lib")) renderLib();
    });
  }

  private void addToPlaylist(final Song s) {
    List<String> lb = new ArrayList<>();
    List<Runnable> ac = new ArrayList<>();
    for (final String k : new ArrayList<>(store.m.keySet())) {
      if (isReserved(k)) continue;
      lb.add(k);
      ac.add(() -> { List<Song> l = new ArrayList<>(store.get(k)); if (!l.contains(s)) l.add(s); store.put(k, l); toast("Ditambahkan ke " + k); });
    }
    lb.add("Playlist baru…");
    ac.add(() -> newPlaylist(n -> { List<Song> l = new ArrayList<>(); l.add(s); store.put(n, l); toast("Disimpan di " + n); }));
    sheet("Tambah ke playlist", null, lb.toArray(new String[0]), ac.toArray(new Runnable[0]));
  }

  private void playAll(List<Song> l, boolean shuffle) {
    if (l.isEmpty()) { toast("Daftar kosong"); return; }
    List<Song> c = new ArrayList<>(l);
    if (shuffle) Collections.shuffle(c);
    playList(c, 0);
  }

  private void clearDownloads() {
    File[] f2 = getFilesDir().listFiles();
    if (f2 != null) for (File f : f2) if (f.getName().endsWith(".audio") || f.getName().endsWith(".part")) f.delete();
    store.remove("Unduhan");
    scanDownloads();
    toast("Unduhan dihapus");
    if (tab.equals("me")) renderMe(); else if (tab.equals("lib")) renderLib();
  }

  /* ================= layar detail: artis & album ================= */

  private boolean detailOpen() { return sv.get("detail").getVisibility() == View.VISIBLE; }

  private void pushDetail(Runnable r) {
    dstack.add(r);
    sv.get("detail").setVisibility(View.VISIBLE);
    for (String k : ALL) if (!k.equals("detail")) sv.get(k).setVisibility(View.GONE);
    r.run();
    sv.get("detail").scrollTo(0, 0);
    refreshGlass();
  }

  private void popDetail() {
    if (!dstack.isEmpty()) dstack.remove(dstack.size() - 1);
    if (dstack.isEmpty()) { showTab(tab); if (tab.equals("me")) nav.select(-1, false); } else dstack.get(dstack.size() - 1).run();
  }

  private LinearLayout dcol(String key) {
    detailKey = key;
    LinearLayout c = col.get("detail");
    c.removeAllViews();
    return c;
  }

  private View dheader(String text) {
    LinearLayout hd = new LinearLayout(this);
    hd.setGravity(Gravity.CENTER_VERTICAL);
    hd.setPadding(dp(12), dp(14), dp(20), dp(8));
    Ui.Icon back = icon(Ui.DOWN, false, 10, Ui.INK);
    back.setRotation(90);
    back.setOnClickListener(v -> popDetail());
    hd.addView(back, lp(dp(44), dp(44)));
    TextView t = Ui.tv(this, text, 22, Ui.INK, true);
    t.setSingleLine(); t.setEllipsize(TextUtils.TruncateAt.END);
    hd.addView(t, lp(0, Ui.WRAP, 1));
    return hd;
  }

  private View actionRow(final List<Song> l, Runnable extra, String extraLabel) {
    LinearLayout r = new LinearLayout(this);
    r.setPadding(dp(24), dp(4), dp(24), dp(8));
    String[] lab = {"Putar", "Acak"};
    for (int i = 0; i < 2; i++) {
      final boolean sh2 = i == 1;
      TextView b = pillBtn(lab[i], () -> playAll(l, sh2));
      LinearLayout.LayoutParams p = lp(Ui.WRAP, Ui.WRAP);
      p.rightMargin = dp(8);
      r.addView(b, p);
    }
    if (extra != null) r.addView(pillBtn(extraLabel, extra));
    return r;
  }

  public void openArtist(final String name) {
    if (name == null || name.trim().isEmpty()) return;
    if (pv.getVisibility() == View.VISIBLE) closePlayer();
    pushDetail(() -> renderArtist(name));
  }

  private void renderArtist(final String name) {
    LinearLayout c = dcol("a:" + name);
    c.addView(dheader(name));
    List<Song> ss = artSongs.get(name);
    List<YT.Album> al = artAlbums.get(name);
    if (ss == null) {
      c.addView(info("Memuat…"));
      YT.POOL.execute(() -> {
        List<Song> s2;
        List<YT.Album> a2;
        try { s2 = YT.search(name); } catch (Exception e) { s2 = new ArrayList<>(); }
        try { a2 = YT.albums(name); } catch (Exception e) { a2 = new ArrayList<>(); }
        final List<Song> fs = s2;
        final List<YT.Album> fa = a2;
        runOnUiThread(() -> { artSongs.put(name, fs); artAlbums.put(name, fa); if (detailKey.equals("a:" + name) && detailOpen()) renderArtist(name); });
      });
      return;
    }
    if (ss.isEmpty() && (al == null || al.isEmpty())) { c.addView(info("Tidak ada hasil untuk artis ini")); return; }
    if (!ss.isEmpty()) {
      List<Song> top = ss.size() > 10 ? new ArrayList<>(ss.subList(0, 10)) : ss;
      c.addView(actionRow(top, null, null));
      c.addView(label("Lagu"));
      for (int i = 0; i < top.size(); i++) c.addView(songRow(top.get(i), top, i));
    }
    if (al != null && !al.isEmpty()) {
      c.addView(label("Album"));
      HorizontalScrollView hs = new HorizontalScrollView(this);
      hs.setHorizontalScrollBarEnabled(false);
      LinearLayout row = new LinearLayout(this);
      row.setPadding(dp(24), dp(4), dp(12), dp(8));
      for (final YT.Album a : al) {
        LinearLayout cd = new LinearLayout(this);
        cd.setOrientation(LinearLayout.VERTICAL);
        cd.addView(cover(a.art, 16), lp(dp(130), dp(130)));
        TextView t = Ui.tv(this, a.name, 13, Ui.INK, true);
        t.setMaxLines(2); t.setEllipsize(TextUtils.TruncateAt.END);
        t.setPadding(dp(2), dp(8), dp(2), 0);
        cd.addView(t);
        cd.setOnClickListener(v -> pushDetail(() -> renderAlbum(a)));
        Ui.press(cd);
        LinearLayout.LayoutParams p = lp(dp(130), Ui.WRAP);
        p.rightMargin = dp(12);
        row.addView(cd, p);
      }
      hs.addView(row);
      c.addView(hs);
    }
  }

  private void renderAlbum(final YT.Album a) {
    LinearLayout c = dcol("b:" + a.url);
    c.addView(dheader(a.name));
    TextView by = Ui.tv(this, a.artist, 14, Ui.SUB, false);
    by.setPadding(dp(24), 0, dp(24), dp(8));
    c.addView(by);
    List<Song> l = albSongs.get(a.url);
    if (l == null) {
      c.addView(info("Memuat lagu…"));
      YT.POOL.execute(() -> {
        List<Song> r;
        try { r = YT.playlistSongs(a.url, a.art); } catch (Exception e) { r = new ArrayList<>(); }
        final List<Song> fr = r;
        runOnUiThread(() -> { albSongs.put(a.url, fr); if (detailKey.equals("b:" + a.url) && detailOpen()) renderAlbum(a); });
      });
      return;
    }
    if (l.isEmpty()) { c.addView(info("Album ini tidak punya lagu yang bisa dimuat")); return; }
    c.addView(actionRow(l, () -> {
      String n = a.name;
      if (store.m.containsKey(n) || isReserved(n)) n = n + " (album)";
      store.put(n, new ArrayList<>(l));
      toast("Disimpan ke Pustaka: " + n);
    }, "Simpan ke Pustaka"));
    for (int i = 0; i < l.size(); i++) c.addView(songRow(l.get(i), l, i));
  }

  private View backHeader(String text, final Runnable onBack) {
    LinearLayout hd = new LinearLayout(this);
    hd.setGravity(Gravity.CENTER_VERTICAL);
    hd.setPadding(dp(12), dp(14), dp(20), dp(8));
    Ui.Icon back = icon(Ui.DOWN, false, 10, Ui.INK);
    back.setRotation(90);
    back.setOnClickListener(v -> onBack.run());
    hd.addView(back, lp(dp(44), dp(44)));
    TextView t = Ui.tv(this, text, 24, Ui.INK, true);
    t.setSingleLine(); t.setEllipsize(TextUtils.TruncateAt.END);
    hd.addView(t, lp(0, Ui.WRAP, 1));
    return hd;
  }

  private View statRow(int rank, String title, String sub, int count, final Runnable click) {
    LinearLayout r = new LinearLayout(this);
    r.setGravity(Gravity.CENTER_VERTICAL);
    r.setPadding(dp(24), dp(10), dp(24), dp(10));
    TextView n = Ui.tv(this, "" + rank, 15, Ui.SUB, true);
    r.addView(n, lp(dp(30), Ui.WRAP));
    LinearLayout t = new LinearLayout(this);
    t.setOrientation(LinearLayout.VERTICAL);
    TextView a = Ui.tv(this, title, 15, Ui.INK, true);
    a.setSingleLine(); a.setEllipsize(TextUtils.TruncateAt.END);
    t.addView(a);
    if (sub != null) {
      TextView b = Ui.tv(this, sub, 12.5f, Ui.SUB, false);
      b.setSingleLine(); b.setEllipsize(TextUtils.TruncateAt.END);
      t.addView(b);
    }
    r.addView(t, lp(0, Ui.WRAP, 1));
    r.addView(Ui.tv(this, count + "×", 13, Ui.SUB, true));
    r.setOnClickListener(v -> click.run());
    return r;
  }

  private void renderMe() {
    LinearLayout c = col.get("me");
    c.removeAllViews();
    c.addView(backHeader("Kamu", this::closeMe));
    LinearLayout st = new LinearLayout(this);
    st.setPadding(dp(16), dp(4), dp(16), 0);
    String[][] cnt = {{"" + store.get("Favorit").size(), "Favorit"}, {"" + dls.size(), "Unduhan"}, {"" + store.get("Riwayat").size(), "Riwayat"}};
    for (String[] x : cnt) {
      LinearLayout b = new LinearLayout(this);
      b.setOrientation(LinearLayout.VERTICAL);
      b.setGravity(Gravity.CENTER);
      b.setBackground(card());
      b.addView(Ui.tv(this, x[0], 24, Ui.INK, true));
      TextView l = Ui.tv(this, x[1], 12, Ui.SUB, false);
      l.setPadding(0, dp(4), 0, 0);
      b.addView(l);
      LinearLayout.LayoutParams lay = lp(0, dp(84), 1);
      lay.setMargins(dp(6), 0, dp(6), 0);
      st.addView(b, lay);
    }
    c.addView(st);

    c.addView(label("Statistik dengar"));
    long min = Stats.totalMs() / 60000;
    c.addView(info("Total waktu dengar: " + (min / 60) + " jam " + (min % 60) + " menit"));
    final List<JSONObject> ts = Stats.topSongs(5);
    if (ts.isEmpty()) {
      c.addView(info("Belum ada data. Lagu dihitung setelah diputar 30 detik."));
    } else {
      final List<Song> top = new ArrayList<>();
      for (JSONObject o : ts) top.add(Song.from(o));
      c.addView(info("Lagu teratas"));
      for (int i = 0; i < ts.size(); i++) {
        final int idx = i;
        c.addView(statRow(i + 1, top.get(i).title, top.get(i).artistClean(), ts.get(i).optInt("c"), () -> playList(top, idx)));
      }
      List<String[]> ta = Stats.topArtists(5);
      c.addView(info("Artis teratas"));
      for (int i = 0; i < ta.size(); i++) {
        final String nm = ta.get(i)[0];
        c.addView(statRow(i + 1, nm, null, Integer.parseInt(ta.get(i)[1]), () -> openArtist(nm)));
      }
      c.addView(action("Setel ulang statistik", () -> { Stats.reset(); renderMe(); }));
    }

    c.addView(label("Tampilan"));
    c.addView(themeRow());

    c.addView(label("Pemutaran"));
    LinearLayout tc = new LinearLayout(this);
    tc.setOrientation(LinearLayout.VERTICAL);
    tc.setBackground(card());
    tc.setPadding(dp(18), dp(6), dp(18), dp(6));
    tc.addView(Dialogs.toggle(this, "Radio otomatis", "Menambah lagu mirip saat antrean hampir habis", sp.getBoolean("radio", true),
        (b, on) -> sp.edit().putBoolean("radio", on).apply()));
    tc.addView(Dialogs.toggle(this, "Unduh hanya lewat Wi-Fi", null, sp.getBoolean("wifi", false),
        (b, on) -> sp.edit().putBoolean("wifi", on).apply()));
    LinearLayout.LayoutParams tl = lp(Ui.MATCH, Ui.WRAP);
    tl.setMargins(dp(20), dp(6), dp(20), 0);
    c.addView(tc, tl);
    c.addView(action("Suara & equalizer", () -> Dialogs.sound(this, player, insetB)));

    c.addView(label("Penyimpanan"));
    long bytes = 0;
    File[] fs = getFilesDir().listFiles();
    if (fs != null) for (File f : fs) bytes += f.length();
    c.addView(info("Unduhan offline: " + (bytes / 1024 / 1024) + " MB"));
    c.addView(info("Cache audio otomatis: " + (PlayerHolder.cacheBytes(this) / 1024 / 1024) + " MB (maks " + PlayerHolder.CACHE_MB + " MB)"));
    c.addView(action("Hapus cache audio", () -> { PlayerHolder.clearCache(this); toast("Cache dihapus"); renderMe(); }));
    c.addView(action("Hapus riwayat", () -> { store.put("Riwayat", new ArrayList<Song>()); toast("Riwayat dihapus"); renderMe(); }));
    c.addView(action("Hapus semua unduhan", this::clearDownloads));

    c.addView(label("Cadangan"));
    c.addView(info("Simpan favorit, playlist, riwayat, dan pengaturan ke satu berkas. Berguna sebelum menghapus aplikasi."));
    c.addView(action("Cadangkan data", () -> backupOut.launch("khavaly-cadangan.json")));
    c.addView(action("Pulihkan data", () -> backupIn.launch(new String[]{"application/json", "*/*"})));

    c.addView(label("Tentang"));
    c.addView(action("Info developer", () -> sheet("Khadama",
        "Developer Khavaly.\n\nKhavaly 0.6 adalah pemutar musik minimalis dengan lirik tersinkron, unduhan offline, radio otomatis, dan equalizer.\n\nDibangun dengan Java, Media3 ExoPlayer, NewPipeExtractor, dan Glide. Lirik dari LRCLIB.",
        new String[]{"Tutup"}, new Runnable[]{() -> { }})));
    c.addView(info("Khavaly 0.6 · oleh Khadama"));
  }

  private void doBackup(Uri uri) {
    try (OutputStream os = getContentResolver().openOutputStream(uri)) {
      os.write(Backup.export(sp).getBytes("UTF-8"));
      toast("Cadangan tersimpan");
    } catch (Exception e) {
      toast("Gagal mencadangkan: " + e.getMessage());
    }
  }

  private void doRestore(Uri uri) {
    try (InputStream is = getContentResolver().openInputStream(uri)) {
      ByteArrayOutputStream bo = new ByteArrayOutputStream();
      byte[] buf = new byte[8192];
      int n;
      while ((n = is.read(buf)) > 0) bo.write(buf, 0, n);
      int cnt = Backup.restore(sp, bo.toString("UTF-8"));
      toast("Dipulihkan (" + cnt + " data)");
      recreate();
    } catch (Exception e) {
      toast("Gagal memulihkan: " + e.getMessage());
    }
  }

  private TextView label(String s) {
    TextView t = Ui.tv(this, s.toUpperCase(Locale.ROOT), 11, Ui.SUB, true);
    t.setLetterSpacing(0.1f);
    t.setPadding(dp(24), dp(22), dp(24), dp(4));
    return t;
  }

  private View themeRow() {
    LinearLayout r = new LinearLayout(this);
    r.setBackground(card());
    r.setPadding(dp(4), dp(4), dp(4), dp(4));
    String[] n = {"Sistem", "Terang", "Gelap"};
    int curMode = sp.getInt("theme", 2);
    for (int i = 0; i < 3; i++) {
      final int idx = i;
      boolean on = i == curMode;
      TextView t = Ui.tv(this, n[i], 13.5f, on ? Ui.BG : Ui.INK, true);
      t.setGravity(Gravity.CENTER);
      t.setPadding(0, dp(11), 0, dp(11));
      if (on) t.setBackground(Ui.round(Ui.INK, 14, 0, 0));
      t.setOnClickListener(v -> { sp.edit().putInt("theme", idx).apply(); recreate(); });
      r.addView(t, lp(0, Ui.WRAP, 1));
    }
    LinearLayout.LayoutParams l = lp(Ui.MATCH, Ui.WRAP);
    l.setMargins(dp(20), dp(6), dp(20), 0);
    r.setLayoutParams(l);
    return r;
  }

  private View action(String label, Runnable r) {
    TextView t = Ui.tv(this, label, 14, Ui.INK, true);
    t.setPadding(dp(20), dp(13), dp(20), dp(13));
    t.setBackground(card());
    t.setOnClickListener(v -> r.run());
    Ui.press(t);
    LinearLayout.LayoutParams l = lp(Ui.WRAP, Ui.WRAP);
    l.setMargins(dp(22), dp(8), dp(22), 0);
    t.setLayoutParams(l);
    return t;
  }

  /* ================= mini player (pil kaca) ================= */

  private void buildMini() {
    LinearLayout in = new LinearLayout(this);
    in.setGravity(Gravity.CENTER_VERTICAL);
    in.setPadding(dp(6), 0, dp(10), 0);
    mImg = cover("", 40);
    in.addView(mImg, lp(dp(51), dp(51)));
    bar.setCover(mImg);
    mini.setGradient(0xFF6A6A74, 0xFF4E4E58, false);
    mini.rim = 0x99FFFFFF;
    LinearLayout t = new LinearLayout(this);
    t.setOrientation(LinearLayout.VERTICAL);
    mT = Ui.tv(this, "", 16, Color.WHITE, true);
    mT.setSingleLine(); mT.setEllipsize(TextUtils.TruncateAt.END);
    mA = Ui.tv(this, "", 14, 0xCCFFFFFF, false);
    mA.setSingleLine(); mA.setEllipsize(TextUtils.TruncateAt.END);
    mA.setPadding(0, dp(2), 0, 0);
    t.addView(mT); t.addView(mA);
    LinearLayout.LayoutParams tl = lp(0, Ui.WRAP, 1);
    tl.setMargins(dp(12), 0, dp(6), 0);
    in.addView(t, tl);
    mPlay = icon(Ui.PLAY, true, 8, Color.WHITE);
    mPlay.setOnClickListener(v -> togglePlay());
    Ui.Icon nx = icon(Ui.SKIP, true, 8, Color.WHITE);
    nx.setOnClickListener(v -> player.seekToNext());
    in.addView(mPlay, lp(dp(44), dp(44)));
    in.addView(nx, lp(dp(44), dp(44)));
    mini.addView(in, new FrameLayout.LayoutParams(Ui.MATCH, Ui.MATCH));
    mini.setOnClickListener(v -> openPlayer());
  }

  private void togglePlay() {
    if (player.isPlaying()) player.pause();
    else { if (player.getPlaybackState() == Player.STATE_IDLE) player.prepare(); player.play(); }
  }

  /* ================= layar pemutar (ala Apple Music) ================= */

  private FrameLayout more(View.OnClickListener l) {
    FrameLayout f = new FrameLayout(this);
    f.setBackground(Ui.round(0x38FFFFFF, 20, 0, 0));
    Ui.Icon i = new Ui.Icon(this, Ui.DOTS, false);
    i.stroke(3.2f);
    f.addView(i, new FrameLayout.LayoutParams(dp(22), dp(22), Gravity.CENTER));
    f.setOnClickListener(l);
    Ui.press(f);
    return f;
  }

  private Ui.DragLayer buildPlayer() {
    Ui.DragLayer d = new Ui.DragLayer(this);
    d.setBackgroundColor(Color.BLACK);
    d.dismiss = this::closePlayer;
    bgArt = new View(this);
    pbg = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, new int[]{colMid, colBot});
    bgArt.setBackground(pbg);
    d.addView(bgArt, new FrameLayout.LayoutParams(Ui.MATCH, Ui.MATCH));
    mesh = new Ui.Mesh(this);
    mesh.setAlpha(0f);
    d.addView(mesh, new FrameLayout.LayoutParams(Ui.MATCH, Ui.MATCH));
    pArt = new ImageView(this);
    pArt.setScaleType(ImageView.ScaleType.CENTER_CROP);
    pArt.setBackgroundColor(0xFF1C1C1E);
    d.addView(pArt, new FrameLayout.LayoutParams(Ui.MATCH, dp(300)));
    fade = new View(this);
    fadeD = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, new int[]{colMid & 0x00FFFFFF, colMid});
    fade.setBackground(fadeD);
    d.addView(fade, new FrameLayout.LayoutParams(Ui.MATCH, dp(100)));
    grab = new View(this);
    grab.setBackground(Ui.round(0x99FFFFFF, 2, 0, 0));
    d.addView(grab, new FrameLayout.LayoutParams(dp(36), dp(4)));

    pT = Ui.tv(this, "", 18, Color.WHITE, true);
    pT.setSingleLine(); pT.setEllipsize(TextUtils.TruncateAt.END);
    pA = Ui.tv(this, "", 17, 0xA6FFFFFF, false);
    pA.setSingleLine(); pA.setEllipsize(TextUtils.TruncateAt.END);
    pMore = more(v -> menu());
    d.addView(pT, new FrameLayout.LayoutParams(Ui.WRAP, Ui.WRAP));
    d.addView(pA, new FrameLayout.LayoutParams(Ui.WRAP, Ui.WRAP));
    d.addView(pMore, new FrameLayout.LayoutParams(dp(29), dp(29)));

    hCover = cover("", 9);
    hT = Ui.tv(this, "", 16, Color.WHITE, true);
    hT.setSingleLine(); hT.setEllipsize(TextUtils.TruncateAt.END);
    hA = Ui.tv(this, "", 15, 0xA6FFFFFF, false);
    hA.setSingleLine(); hA.setEllipsize(TextUtils.TruncateAt.END);
    hMore = more(v -> menu());
    hSync = icon(Ui.CLOCK, false, 8, 0xCCFFFFFF);
    hSync.setOnClickListener(v -> syncSheet());
    d.addView(hCover, new FrameLayout.LayoutParams(dp(60), dp(60)));
    d.addView(hT, new FrameLayout.LayoutParams(Ui.WRAP, Ui.WRAP));
    d.addView(hA, new FrameLayout.LayoutParams(Ui.WRAP, Ui.WRAP));
    d.addView(hMore, new FrameLayout.LayoutParams(dp(29), dp(29)));
    d.addView(hSync, new FrameLayout.LayoutParams(dp(36), dp(36)));
    hRom = toggleBtn("Aa", v -> {
      showRom = !showRom;
      sp.edit().putBoolean("rom", showRom).apply();
      styleToggle(hRom, showRom);
      prepareExtras();
      renderLyrics();
    });
    hTr = toggleBtn("Tr", v -> {
      showTr = !showTr;
      sp.edit().putBoolean("tr", showTr).apply();
      styleToggle(hTr, showTr);
      if (showTr) toast("Menerjemahkan ke Indonesia…");
      prepareExtras();
      renderLyrics();
    });
    styleToggle(hRom, showRom);
    styleToggle(hTr, showTr);
    d.addView(hRom, new FrameLayout.LayoutParams(dp(34), dp(30)));
    d.addView(hTr, new FrameLayout.LayoutParams(dp(34), dp(30)));

    lyScroll = new ScrollView(this);
    lyScroll.setVerticalScrollBarEnabled(false);
    lyScroll.setOverScrollMode(View.OVER_SCROLL_NEVER);
    lyScroll.setVerticalFadingEdgeEnabled(true);
    lyScroll.setFadingEdgeLength(dp(44));
    lyBody = new LinearLayout(this);
    lyBody.setOrientation(LinearLayout.VERTICAL);
    lyScroll.addView(lyBody, new FrameLayout.LayoutParams(Ui.MATCH, Ui.WRAP));
    d.addView(lyScroll, new FrameLayout.LayoutParams(Ui.MATCH, dp(300)));
    d.guard = lyScroll;

    seek = new Ui.Slider(this);
    seek.setListener(new Ui.Slider.L() {
      @Override public void onChange(float v, boolean user) { tNow.setText(fmt((long) (v * Math.max(0, player.getDuration())))); }
      @Override public void onStop(float v) { long du = player.getDuration(); if (du > 0) player.seekTo((long) (v * du)); }
    });
    d.addView(seek, new FrameLayout.LayoutParams(Ui.MATCH, dp(28)));
    tNow = Ui.tv(this, "0:00", 11, 0x80FFFFFF, false);
    tMid = Ui.tv(this, "", 11, 0x80FFFFFF, false);
    tMid.setGravity(Gravity.CENTER);
    tDur = Ui.tv(this, "-0:00", 11, 0x80FFFFFF, false);
    tDur.setGravity(Gravity.END);
    d.addView(tNow, new FrameLayout.LayoutParams(Ui.WRAP, Ui.WRAP));
    d.addView(tMid, new FrameLayout.LayoutParams(Ui.WRAP, Ui.WRAP));
    d.addView(tDur, new FrameLayout.LayoutParams(Ui.WRAP, Ui.WRAP));

    rwIc = icon(Ui.REW, true, 8, Color.WHITE);
    rwIc.setOnClickListener(v -> player.seekToPrevious());
    ffIc = icon(Ui.FF, true, 8, Color.WHITE);
    ffIc.setOnClickListener(v -> player.seekToNext());
    pPlayIc = icon(Ui.PLAY, true, 8, Color.WHITE);
    pPlayIc.setOnClickListener(v -> togglePlay());
    d.addView(rwIc, new FrameLayout.LayoutParams(dp(60), dp(60)));
    d.addView(pPlayIc, new FrameLayout.LayoutParams(dp(60), dp(60)));
    d.addView(ffIc, new FrameLayout.LayoutParams(dp(60), dp(60)));

    vd = new Ui.Icon(this, Ui.SPK_D, true);
    vd.setColor(0x99FFFFFF);
    vu = new Ui.Icon(this, Ui.SPK_U, true);
    vu.setColor(0x99FFFFFF);
    vol = new Ui.Slider(this);
    vol.setListener(new Ui.Slider.L() {
      @Override public void onChange(float v, boolean user) {
        if (user) { int mx = audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC); audio.setStreamVolume(AudioManager.STREAM_MUSIC, Math.round(v * mx), 0); }
      }
      @Override public void onStop(float v) { }
    });
    d.addView(vd, new FrameLayout.LayoutParams(dp(20), dp(20)));
    d.addView(vol, new FrameLayout.LayoutParams(Ui.MATCH, dp(28)));
    d.addView(vu, new FrameLayout.LayoutParams(dp(20), dp(20)));

    lyHi = new View(this);
    lyHi.setBackground(Ui.round(0x8CFFFFFF, 12, 0, 0));
    lyHi.setAlpha(0f);
    d.addView(lyHi, new FrameLayout.LayoutParams(dp(46), dp(46)));
    bLy = icon(Ui.LYR, false, 11, 0x99FFFFFF);
    bLy.setOnClickListener(v -> setLyricsMode(!lyricsMode));
    bOut = icon(Ui.OUT, false, 11, 0x99FFFFFF);
    bOut.setOnClickListener(v -> startActivity(new Intent(Settings.Panel.ACTION_VOLUME)));
    bQ = icon(Ui.QUEUE, false, 11, 0x99FFFFFF);
    bQ.setOnClickListener(v -> openPanel());
    d.addView(bLy, new FrameLayout.LayoutParams(dp(46), dp(46)));
    d.addView(bOut, new FrameLayout.LayoutParams(dp(46), dp(46)));
    d.addView(bQ, new FrameLayout.LayoutParams(dp(46), dp(46)));
    for (View v : new View[]{hCover, hT, hA, hMore, hSync, hRom, hTr, lyScroll}) { v.setAlpha(0f); v.setVisibility(View.INVISIBLE); }
    return d;
  }

  private void box(View v, int left, int top, int w, int h) {
    FrameLayout.LayoutParams p = new FrameLayout.LayoutParams(w, h);
    p.gravity = Gravity.TOP | Gravity.START;
    p.leftMargin = left; p.topMargin = top;
    v.setLayoutParams(p);
  }

  private void boxC(View v, float xPct, float yPct, int w, int h) {
    box(v, (int) (sw * xPct) - w / 2, (int) (sh * yPct) - h / 2, w, h);
  }

  private void layoutPlayer() {
    if (pv == null) return;
    int W = sw, H = sh, m = (int) (W * 0.084f);
    int artH = (int) (W * 1.12f);
    box(pArt, 0, 0, W, artH);
    int fh = (int) (artH * 0.32f);
    box(fade, 0, artH - fh, W, fh + dp(1));
    box(grab, (W - dp(36)) / 2, (int) (H * 0.065f), dp(36), dp(4));
    // mode cover
    int tw = W - 2 * m - dp(40);
    box(pT, m, (int) (H * 0.577f) - dp(13), tw, dp(26));
    box(pA, m, (int) (H * 0.605f) - dp(12), tw, dp(24));
    box(pMore, W - m - dp(29), (int) (H * 0.592f) - dp(15), dp(29), dp(29));
    // mode lirik
    box(hCover, m, (int) (H * 0.105f), dp(60), dp(60));
    int hw = W - m - dp(60) - dp(12) - m - dp(160);
    box(hT, m + dp(72), (int) (H * 0.128f) - dp(10), hw, dp(22));
    box(hA, m + dp(72), (int) (H * 0.152f) - dp(10), hw, dp(22));
    box(hMore, W - m - dp(29), (int) (H * 0.14f) - dp(15), dp(29), dp(29));
    box(hSync, W - m - dp(29) - dp(42), (int) (H * 0.14f) - dp(18), dp(36), dp(36));
    box(hTr, W - m - dp(29) - dp(42) - dp(38), (int) (H * 0.14f) - dp(15), dp(34), dp(30));
    box(hRom, W - m - dp(29) - dp(42) - dp(76), (int) (H * 0.14f) - dp(15), dp(34), dp(30));
    int lt = (int) (H * 0.215f), lb = (int) (H * 0.64f);
    box(lyScroll, 0, lt, W, lb - lt);
    // bagian bawah (sama untuk kedua mode)
    box(seek, m, (int) (H * 0.66f) - dp(14), W - 2 * m, dp(28));
    int ty = (int) (H * 0.687f) - dp(8);
    box(tNow, m, ty, (W - 2 * m) / 3, dp(16));
    box(tMid, W / 2 - (W - 2 * m) / 6, ty, (W - 2 * m) / 3, dp(16));
    box(tDur, W - m - (W - 2 * m) / 3, ty, (W - 2 * m) / 3, dp(16));
    boxC(rwIc, 0.229f, 0.77f, dp(60), dp(60));
    boxC(pPlayIc, 0.5f, 0.77f, dp(60), dp(60));
    boxC(ffIc, 0.771f, 0.77f, dp(60), dp(60));
    boxC(vd, 0.14f, 0.87f, dp(20), dp(20));
    box(vol, (int) (W * 0.17f), (int) (H * 0.87f) - dp(14), (int) (W * 0.64f), dp(28));
    boxC(vu, 0.887f, 0.87f, dp(20), dp(20));
    float yb = Math.min(0.925f, (H - Math.max(insetB, dp(8)) - dp(26)) / (float) H);
    boxC(lyHi, 0.20f, yb, dp(46), dp(46));
    boxC(bLy, 0.20f, yb, dp(46), dp(46));
    boxC(bOut, 0.50f, yb, dp(46), dp(46));
    boxC(bQ, 0.795f, yb, dp(46), dp(46));
  }

  private void setLyricsMode(boolean on) {
    lyricsMode = on;
    long dur = 380;
    View[] art = {pArt, fade, pT, pA, pMore};
    View[] lyr2 = {hCover, hT, hA, hMore, hSync, hRom, hTr, lyScroll};
    for (View v : art) { v.setVisibility(View.VISIBLE); v.animate().alpha(on ? 0f : 1f).setDuration(dur).withEndAction(() -> { for (View x : art) x.setVisibility(lyricsMode ? View.INVISIBLE : View.VISIBLE); }).start(); }
    for (View v : lyr2) { v.setVisibility(View.VISIBLE); v.animate().alpha(on ? 1f : 0f).setDuration(dur).withEndAction(() -> { for (View x : lyr2) x.setVisibility(lyricsMode ? View.VISIBLE : View.INVISIBLE); }).start(); }
    mesh.animate().alpha(on ? 1f : 0f).setDuration(dur).start();
    lyHi.animate().alpha(on ? 1f : 0f).setDuration(dur).start();
    bLy.setColor(on ? 0xFF2A2A2E : 0x99FFFFFF);
    lyrIdx = -2;
  }

  private void openPlayer() {
    if (cur == null) return;
    bars(true);
    pv.setVisibility(View.VISIBLE);
    pv.setTranslationY(sh);
    pv.animate().translationY(0).setDuration(380).setInterpolator(new DecelerateInterpolator(2f)).start();
    bar.animate().alpha(0).setDuration(200).start();
  }

  private void closePlayer() {
    if (panelOpen) closePanel();
    bars(Ui.DARK);
    pv.animate().translationY(sh).setDuration(300).withEndAction(() -> pv.setVisibility(View.GONE)).start();
    bar.animate().alpha(1).setDuration(260).start();
    refreshGlass();
  }

  /* ================= antrean ================= */

  private void buildPanel() {
    panel = new FrameLayout(this);
    panel.setBackgroundColor(Ui.BG);
    LinearLayout l = new LinearLayout(this);
    l.setOrientation(LinearLayout.VERTICAL);
    LinearLayout hd = new LinearLayout(this);
    hd.setGravity(Gravity.CENTER_VERTICAL);
    Ui.Icon down = icon(Ui.DOWN, false, 10, Ui.INK);
    down.setOnClickListener(v -> closePanel());
    hd.addView(down, lp(dp(44), dp(44)));
    hd.addView(Ui.tv(this, "Berikutnya", 18, Ui.INK, true), lp(0, Ui.WRAP, 1));
    shufIc = icon(Ui.SHUF, false, 10, Ui.SUB);
    shufIc.setOnClickListener(v -> player.setShuffleModeEnabled(!player.getShuffleModeEnabled()));
    repIc = icon(Ui.REP, false, 10, Ui.SUB);
    repIc.setOnClickListener(v -> player.setRepeatMode(player.getRepeatMode() == Player.REPEAT_MODE_OFF ? Player.REPEAT_MODE_ALL
        : player.getRepeatMode() == Player.REPEAT_MODE_ALL ? Player.REPEAT_MODE_ONE : Player.REPEAT_MODE_OFF));
    hd.addView(shufIc, lp(dp(44), dp(44)));
    hd.addView(repIc, lp(dp(44), dp(44)));
    l.addView(hd, lp(Ui.MATCH, dp(48)));
    ScrollView s = new ScrollView(this);
    s.setVerticalScrollBarEnabled(false);
    panelBody = new LinearLayout(this);
    panelBody.setOrientation(LinearLayout.VERTICAL);
    s.addView(panelBody, new FrameLayout.LayoutParams(Ui.MATCH, Ui.WRAP));
    l.addView(s, lp(Ui.MATCH, 0, 1));
    panel.addView(l, new FrameLayout.LayoutParams(Ui.MATCH, Ui.MATCH));
  }

  private void openPanel() {
    panelOpen = true;
    panel.setVisibility(View.VISIBLE);
    panel.setTranslationY(sh);
    panel.animate().translationY(0).setDuration(320).setInterpolator(new DecelerateInterpolator(2f)).start();
    renderQueue();
  }

  private void closePanel() {
    panelOpen = false;
    panel.animate().translationY(sh).setDuration(260).withEndAction(() -> panel.setVisibility(View.GONE)).start();
  }

  private void renderQueue() {
    panelBody.removeAllViews();
    for (int i = 0; i < queue.size(); i++) {
      final int idx = i;
      Song s = queue.get(i);
      LinearLayout r = new LinearLayout(this);
      r.setGravity(Gravity.CENTER_VERTICAL);
      r.setPadding(0, dp(7), 0, dp(7));
      r.addView(cover(s.art, 10), lp(dp(46), dp(46)));
      LinearLayout t = new LinearLayout(this);
      t.setOrientation(LinearLayout.VERTICAL);
      boolean now = cur != null && s.equals(cur);
      TextView a = Ui.tv(this, s.title, 14.5f, now ? Ui.ACT : Ui.INK, true);
      a.setSingleLine(); a.setEllipsize(TextUtils.TruncateAt.END);
      TextView b = Ui.tv(this, s.artistClean(), 12, Ui.SUB, false);
      b.setSingleLine();
      t.addView(a); t.addView(b);
      LinearLayout.LayoutParams tl = lp(0, Ui.WRAP, 1);
      tl.leftMargin = dp(12);
      r.addView(t, tl);
      r.setOnClickListener(v -> { player.seekTo(idx, 0); closePanel(); });
      panelBody.addView(r);
    }
  }

  /* ================= lirik (mode lirik) ================= */

  private void renderLyrics() {
    lyBody.removeAllViews();
    lyViews.clear();
    lyrIdx = -2;
    hiSplit = -1;
    int pad = (int) (sw * 0.084f);
    lyBody.setPadding(pad, dp(8), pad, (int) (sh * 0.4f));
    if (lyr == null) { lyBody.addView(lyMsg("Memuat lirik…")); return; }
    if (lyr.isEmpty()) { lyBody.addView(lyMsg("Lirik tidak ditemukan")); return; }
    for (int i = 0; i < lyr.size(); i++) {
      final int idx = i;
      YT.Line l = lyr.get(i);
      TextView t = Ui.tv(this, "", 24, Color.WHITE, true);
      t.setLineSpacing(0, 1.05f);
      t.setPadding(0, dp(11), 0, dp(11));
      t.setAlpha(l.t < 0 ? 1f : .3f);
      t.setText(lineText(i, -1));
      if (l.t >= 0) t.setOnClickListener(v -> player.seekTo(Math.max(0, lyr.get(idx).t + lyrOffset)));
      t.setOnLongClickListener(v -> { shareLyric(idx); return true; });
      lyBody.addView(t, lp(Ui.MATCH, Ui.WRAP));
      lyViews.add(t);
    }
  }

  private CharSequence lineText(int i, int split) {
    String s = lyr.get(i).s;
    SpannableStringBuilder b = new SpannableStringBuilder(s);
    if (split >= 0) {
      int sp2 = Math.min(split, s.length());
      b.setSpan(new ForegroundColorSpan(0xFFFFFFFF), 0, sp2, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
      b.setSpan(new ForegroundColorSpan(0x99FFFFFF), sp2, s.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
    }
    if (showRom && roms != null && i < roms.size() && !roms.get(i).isEmpty()) appendExtra(b, roms.get(i), 0xB3FFFFFF);
    if (showTr && trs != null && i < trs.size() && !trs.get(i).isEmpty()) appendExtra(b, trs.get(i), 0x99FFFFFF);
    return b;
  }

  private void appendExtra(SpannableStringBuilder b, String x, int color) {
    int st = b.length();
    b.append('\n').append(x);
    b.setSpan(new RelativeSizeSpan(0.62f), st + 1, b.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
    b.setSpan(new ForegroundColorSpan(color), st + 1, b.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
  }

  private void refreshLine(int i) {
    if (i >= 0 && i < lyViews.size() && lyr != null) lyViews.get(i).setText(lineText(i, i == lyrIdx ? hiSplit : -1));
  }

  /** Siapkan romanisasi (lokal) dan terjemahan Indonesia (online, bertahap) untuk lirik saat ini. */
  private void prepareExtras() {
    roms = null;
    trs = null;
    if (lyr == null || lyr.isEmpty()) return;
    final List<YT.Line> l = lyr;
    if (showRom) {
      List<String> r = new ArrayList<>();
      for (YT.Line x : l) {
        String t = YT.roman(x.s).trim();
        r.add(t.equalsIgnoreCase(x.s.trim()) ? "" : t);
      }
      roms = r;
    }
    if (showTr) {
      final String key = cur == null ? "" : cur.url;
      List<String> cached = trCache.get(key);
      if (cached != null && cached.size() == l.size()) { trs = cached; return; }
      final List<String> out = new ArrayList<>(Collections.nCopies(l.size(), ""));
      trs = out;
      trCache.put(key, out);
      for (int i = 0; i < l.size(); i++) {
        final int idx = i;
        final String src = l.get(i).s.trim();
        if (src.length() < 2) continue;
        YT.TR.execute(() -> {
          try {
            final String tr = YT.translate(src, "id");
            runOnUiThread(() -> {
              if (lyr == l && showTr) { out.set(idx, tr.equalsIgnoreCase(src) ? "" : tr); refreshLine(idx); }
            });
          } catch (Exception ignored) { }
        });
      }
    }
  }

  private void styleToggle(TextView t, boolean on) {
    t.setTextColor(on ? 0xFF2A2A2E : Color.WHITE);
    t.setBackground(Ui.round(on ? 0xCCFFFFFF : 0x38FFFFFF, 18, 0, 0));
  }

  private TextView toggleBtn(String text, View.OnClickListener l) {
    TextView v = Ui.tv(this, text, 12.5f, Color.WHITE, true);
    v.setGravity(Gravity.CENTER);
    v.setOnClickListener(l);
    Ui.press(v);
    return v;
  }

  private void shareLyric(final int i) {
    if (cur == null || lyr == null) return;
    final Song s = cur;
    StringBuilder sb = new StringBuilder();
    for (int k = i; k < Math.min(lyr.size(), i + 4); k++) { if (k > i) sb.append('\n'); sb.append(lyr.get(k).s); }
    final String text = sb.toString().trim();
    final int top = colMid, bot = colBot;
    toast("Membuat kartu lirik…");
    YT.POOL.execute(() -> {
      try {
        Bitmap art = null;
        try { art = Glide.with(getApplicationContext()).asBitmap().load(s.art).submit(300, 300).get(); } catch (Exception ignored) { }
        final Uri u = ShareCard.create(this, art, s.title, s.artistClean(), text, top, bot);
        runOnUiThread(() -> startActivity(Intent.createChooser(new Intent(Intent.ACTION_SEND).setType("image/png")
            .putExtra(Intent.EXTRA_STREAM, u).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION), null)));
      } catch (Exception e) {
        toast("Gagal membuat kartu: " + e.getMessage());
      }
    });
  }

  private TextView lyMsg(String s) {
    TextView t = Ui.tv(this, s, 16, 0xB3FFFFFF, false);
    t.setPadding(0, dp(12), 0, 0);
    return t;
  }

  private int activeLine(long pos) {
    if (lyr == null || lyr.isEmpty() || lyr.get(0).t < 0) return -1;
    int a = -1;
    for (int i = 0; i < lyr.size(); i++) { if (lyr.get(i).t <= pos) a = i; else break; }
    return a;
  }

  private void updateLyrics(long pos) {
    if (lyViews.isEmpty() || lyr == null || lyr.get(0).t < 0) return;
    int a = activeLine(pos);
    if (a != lyrIdx) {
      lyrIdx = a;
      lyrKey = "";
      for (int i = 0; i < lyViews.size(); i++) {
        TextView t = lyViews.get(i);
        int dist = a < 0 ? i + 1 : Math.abs(i - a);
        t.animate().alpha(dist == 0 ? 1f : dist == 1 ? .4f : .28f).setDuration(260).start();
        if (Build.VERSION.SDK_INT >= 31) {
          if (dist == 0) t.setRenderEffect(null);
          else { float r = dp(Math.min(5f, 1.4f * dist + 1.2f)); t.setRenderEffect(RenderEffect.createBlurEffect(r, r, Shader.TileMode.CLAMP)); }
        }
        if (dist != 0) t.setText(lineText(i, -1));
      }
      if (a >= 0) {
        TextView t = lyViews.get(a);
        lyScroll.smoothScrollTo(0, Math.max(0, t.getTop() - (int) (lyScroll.getHeight() * 0.12f)));
      }
    }
    if (a >= 0) {
      long t0 = lyr.get(a).t, t1 = a + 1 < lyr.size() ? lyr.get(a + 1).t : t0 + 4000;
      String full = lyr.get(a).s;
      String[] w = full.split(" ");
      float f = Math.min(1f, (pos - t0) / (float) Math.max(600, Math.min(t1 - t0, 6000)));
      int n = Math.min(w.length, (int) Math.ceil(f * w.length * 1.1f));
      String key = a + ":" + n;
      if (key.equals(lyrKey)) return;
      lyrKey = key;
      int split = 0;
      for (int i = 0; i < n; i++) split += w[i].length() + (i < w.length - 1 ? 1 : 0);
      split = Math.min(split, full.length());
      hiSplit = split;
      lyViews.get(a).setText(lineText(a, split));
    }
  }

  /* ================= menu & sheet ================= */

  private void menu() { if (cur != null) songMenu(cur, true); }

  private void songMenu(final Song s, boolean inPlayer) {
    List<String> lb = new ArrayList<>();
    List<Runnable> ac = new ArrayList<>();
    lb.add(store.fav(s) ? "Hapus dari Favorit" : "Tambah ke Favorit"); ac.add(() -> store.toggleFav(s));
    lb.add(dls.contains(s.id()) ? "Sudah diunduh" : "Unduh"); ac.add(() -> download(s));
    lb.add("Putar berikutnya"); ac.add(() -> playNext(s));
    lb.add("Tambah ke antrean"); ac.add(() -> addToQueue(s));
    lb.add("Tambah ke playlist…"); ac.add(() -> addToPlaylist(s));
    lb.add("Lihat artis"); ac.add(() -> openArtist(s.artistClean()));
    lb.add("Bagikan"); ac.add(() -> startActivity(Intent.createChooser(new Intent(Intent.ACTION_SEND).setType("text/plain")
        .putExtra(Intent.EXTRA_TEXT, s.title + " - " + s.artistClean() + "\n" + s.url), null)));
    if (inPlayer) {
      lb.add("Sinkronkan lirik…"); ac.add(this::syncSheet);
      lb.add("Suara & equalizer…"); ac.add(() -> Dialogs.sound(this, player, insetB));
      lb.add("Timer tidur…"); ac.add(this::sleepSheet);
    }
    String note = inPlayer ? YT.label(s.url) : "";
    sheet(s.title, note.isEmpty() ? s.artistClean() : s.artistClean() + " · " + note, lb.toArray(new String[0]), ac.toArray(new Runnable[0]));
  }

  private void playNext(Song s) {
    if (player.getMediaItemCount() == 0) { playList(Collections.singletonList(s), 0); return; }
    player.addMediaItem(player.getCurrentMediaItemIndex() + 1, mediaItem(s));
    syncQueue();
    toast("Diputar berikutnya");
  }

  private void addToQueue(Song s) {
    if (player.getMediaItemCount() == 0) { playList(Collections.singletonList(s), 0); return; }
    player.addMediaItem(mediaItem(s));
    syncQueue();
    toast("Ditambahkan ke antrean");
  }

  private void sleepSheet() {
    sheet("Timer tidur", null, new String[]{"15 menit", "30 menit", "60 menit", "Sampai lagu ini selesai", "Matikan timer"},
        new Runnable[]{() -> sleep(15), () -> sleep(30), () -> sleep(60), () -> sleep(-1), () -> sleep(0)});
  }

  private void sleep(int min) {
    if (sleepR != null) ui.removeCallbacks(sleepR);
    sleepR = null;
    sleepEnd = false;
    player.setPauseAtEndOfMediaItems(false);
    if (min > 0) { sleepR = () -> player.pause(); ui.postDelayed(sleepR, min * 60_000L); toast("Berhenti dalam " + min + " menit"); }
    else if (min < 0) { sleepEnd = true; player.setPauseAtEndOfMediaItems(true); toast("Berhenti setelah lagu ini selesai"); }
    else toast("Timer dimatikan");
  }

  private void sheet(String title, String note, String[] labels, Runnable[] acts) {
    Dialog d = new Dialog(this, android.R.style.Theme_DeviceDefault_Dialog_NoActionBar);
    LinearLayout l = new LinearLayout(this);
    l.setOrientation(LinearLayout.VERTICAL);
    float r = dp(26);
    GradientDrawable bg = new GradientDrawable();
    bg.setColor((Ui.CARD & 0x00FFFFFF) | 0xFA000000);
    bg.setCornerRadii(new float[]{r, r, r, r, 0, 0, 0, 0});
    l.setBackground(bg);
    l.setPadding(dp(24), dp(22), dp(24), Math.max(insetB, dp(12)) + dp(10));
    TextView t = Ui.tv(this, title, 17, Ui.INK, true);
    t.setSingleLine(); t.setEllipsize(TextUtils.TruncateAt.END);
    l.addView(t);
    if (note != null) { TextView n = Ui.tv(this, note, 12.5f, Ui.SUB, false); n.setPadding(0, dp(4), 0, 0); l.addView(n); }
    l.addView(new View(this), lp(1, dp(8)));
    for (int i = 0; i < labels.length; i++) {
      final int idx = i;
      TextView it = Ui.tv(this, labels[i], 15, Ui.INK, false);
      it.setPadding(0, dp(14), 0, dp(14));
      it.setOnClickListener(v -> { d.dismiss(); acts[idx].run(); });
      l.addView(it);
    }
    d.setContentView(l);
    Window w = d.getWindow();
    if (w != null) {
      w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
      w.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
      w.setGravity(Gravity.BOTTOM);
      w.setDimAmount(.5f);
    }
    d.show();
  }

  /* ================= pemutaran ================= */

  private MediaItem mediaItem(Song s) {
    Uri uri = s.offline(this) ? Uri.fromFile(s.file(this)) : Uri.parse(s.url);
    return new MediaItem.Builder().setMediaId(s.url).setUri(uri)
        .setMediaMetadata(new MediaMetadata.Builder().setTitle(s.title).setArtist(s.artistClean()).setArtworkUri(Uri.parse(s.art)).build()).build();
  }

  private Song fromItem(MediaItem m) {
    return new Song(m.mediaId, String.valueOf(m.mediaMetadata.title), String.valueOf(m.mediaMetadata.artist), String.valueOf(m.mediaMetadata.artworkUri));
  }

  private void syncQueue() {
    List<Song> q = new ArrayList<>();
    for (int i = 0; i < player.getMediaItemCount(); i++) q.add(fromItem(player.getMediaItemAt(i)));
    queue = q;
    if (panelOpen) renderQueue();
  }

  private void playList(List<Song> list, int idx) {
    if (list.isEmpty()) return;
    queue = new ArrayList<>(list);
    List<MediaItem> items = new ArrayList<>();
    for (Song s : queue) items.add(mediaItem(s));
    retry = 0;
    player.setMediaItems(items, idx, 0);
    player.prepare();
    player.play();
    for (int i = idx; i < Math.min(queue.size(), idx + 3); i++) if (!queue.get(i).offline(this)) YT.prefetch(queue.get(i).url);
    syncSong();
    saveState();
  }

  /** Simpan antrean, lagu, dan posisi supaya bisa dilanjutkan saat aplikasi dibuka lagi. */
  private void saveState() {
    try {
      int cnt = player.getMediaItemCount();
      if (cnt == 0) return;
      int n = Math.min(cnt, 300);
      JSONArray a = new JSONArray();
      for (int i = 0; i < n; i++) a.put(fromItem(player.getMediaItemAt(i)).json());
      int qi = player.getCurrentMediaItemIndex();
      sp.edit().putString("q", a.toString()).putInt("qi", qi < n ? qi : 0).putLong("qp", qi < n ? player.getCurrentPosition() : 0).apply();
    } catch (Exception ignored) { }
  }

  private void restoreState() {
    if (player.getMediaItemCount() > 0) return;
    try {
      String q = sp.getString("q", null);
      if (q == null) return;
      JSONArray a = new JSONArray(q);
      List<MediaItem> items = new ArrayList<>();
      List<Song> songs = new ArrayList<>();
      for (int i = 0; i < a.length(); i++) { Song s = Song.from(a.getJSONObject(i)); songs.add(s); items.add(mediaItem(s)); }
      if (items.isEmpty()) return;
      queue = songs;
      int qi = Math.max(0, Math.min(sp.getInt("qi", 0), items.size() - 1));
      player.setMediaItems(items, qi, sp.getLong("qp", 0));
    } catch (Exception ignored) { }
  }

  /** Radio otomatis: saat antrean hampir habis, tambahkan lagu yang mirip dengan lagu yang sedang diputar. */
  private void maybeRadio() {
    if (!sp.getBoolean("radio", true) || radioBusy || cur == null) return;
    if (player.getRepeatMode() != Player.REPEAT_MODE_OFF) return;
    int n = player.getMediaItemCount();
    if (n == 0 || player.getCurrentMediaItemIndex() < n - 2) return;
    radioBusy = true;
    final Song seed = cur;
    YT.POOL.execute(() -> {
      List<Song> r;
      try { r = YT.radio(seed); } catch (Exception e) { r = new ArrayList<>(); }
      final List<Song> fr = r;
      runOnUiThread(() -> {
        try {
          syncQueue();
          HashSet<String> have = new HashSet<>();
          for (Song q : queue) have.add(q.id());
          List<MediaItem> add = new ArrayList<>();
          for (Song s : fr) { if (have.add(s.id())) { add.add(mediaItem(s)); if (add.size() >= 12) break; } }
          if (!add.isEmpty()) { player.addMediaItems(add); syncQueue(); }
        } finally {
          radioBusy = false;
        }
      });
    });
  }

  private void syncSong() {
    MediaItem m = player.getCurrentMediaItem();
    if (m == null) return;
    if (cur != null && cur.url.equals(m.mediaId)) return;
    if (queue.isEmpty() && player.getMediaItemCount() > 0) {
      for (int i = 0; i < player.getMediaItemCount(); i++) {
        MediaItem mi = player.getMediaItemAt(i);
        queue.add(new Song(mi.mediaId, String.valueOf(mi.mediaMetadata.title), String.valueOf(mi.mediaMetadata.artist), String.valueOf(mi.mediaMetadata.artworkUri)));
      }
    }
    Song s = null;
    for (Song q : queue) if (q.url.equals(m.mediaId)) { s = q; break; }
    if (s == null) s = new Song(m.mediaId, String.valueOf(m.mediaMetadata.title), String.valueOf(m.mediaMetadata.artist), String.valueOf(m.mediaMetadata.artworkUri));
    onSong(s);
  }

  private void onSong(final Song s) {
    cur = s;
    playedMs = 0;
    counted = false;
    store.hist(s);
    bar.setMiniShown(true);
    applyInsets();
    img(mImg, s.art); img(pArt, s.art); img(hCover, s.art);
    mT.setText(s.title); mA.setText(s.artistClean());
    pT.setText(s.title); pA.setText(s.artistClean());
    hT.setText(s.title); hA.setText(s.artistClean());
    lyrKey = ""; lastBuf = false;
    lyr = null;
    renderLyrics();
    if (panelOpen) renderQueue();
    lyrOffset = sp.getLong("off_" + s.id(), 0);
    lyrPending = true;
    lyrWaitUntil = System.currentTimeMillis() + 6000;
    Glide.with(getApplicationContext()).asBitmap().load(s.art).override(200, 200).into(new CustomTarget<Bitmap>() {
      @Override public void onResourceReady(Bitmap b, Transition<? super Bitmap> t) { colorsFrom(b); }
      @Override public void onLoadCleared(Drawable d) { }
    });
    int i = queue.indexOf(s);
    if (i >= 0) for (int k = i + 1; k < Math.min(queue.size(), i + 3); k++) if (!queue.get(k).offline(this)) YT.prefetch(queue.get(k).url);
    refreshGlass();
  }

  private void fetchLyrics(final Song s, final long durMs) {
    YT.POOL.execute(() -> {
      List<YT.Line> l;
      try { l = YT.lyrics(s, durMs); } catch (Exception e) { l = new ArrayList<>(); }
      final List<YT.Line> fl = l;
      runOnUiThread(() -> { if (cur != null && cur.url.equals(s.url)) { lyr = fl; prepareExtras(); renderLyrics(); } });
    });
  }

  private void setOffset(long ms) {
    lyrOffset = Math.max(-15000, Math.min(15000, ms));
    if (cur != null) sp.edit().putLong("off_" + cur.id(), lyrOffset).apply();
    lyrIdx = -2; lyrKey = "";
  }

  private String offText() { return String.format(Locale.US, "%+.1f dtk", lyrOffset / 1000f).replace('.', ','); }

  private void syncSheet() {
    if (cur == null) return;
    final Dialog d = new Dialog(this, android.R.style.Theme_DeviceDefault_Dialog_NoActionBar);
    LinearLayout l = new LinearLayout(this);
    l.setOrientation(LinearLayout.VERTICAL);
    float r = dp(26);
    GradientDrawable bg = new GradientDrawable();
    bg.setColor((Ui.CARD & 0x00FFFFFF) | 0xF5000000);
    bg.setCornerRadii(new float[]{r, r, r, r, 0, 0, 0, 0});
    l.setBackground(bg);
    l.setPadding(dp(24), dp(22), dp(24), Math.max(insetB, dp(12)) + dp(14));
    l.addView(Ui.tv(this, "Sinkronkan lirik", 17, Ui.INK, true));
    TextView hint = Ui.tv(this, "Lirik muncul terlalu cepat? Tekan +. Terlalu lambat? Tekan −.", 12.5f, Ui.SUB, false);
    hint.setPadding(0, dp(4), 0, dp(14));
    l.addView(hint);
    final TextView val = Ui.tv(this, offText(), 30, Ui.INK, true);
    val.setGravity(Gravity.CENTER);
    l.addView(val, lp(Ui.MATCH, Ui.WRAP));
    LinearLayout row = new LinearLayout(this);
    row.setPadding(0, dp(14), 0, dp(6));
    String[] lab = {"−0,5", "−0,1", "+0,1", "+0,5"};
    final long[] dl = {-500, -100, 100, 500};
    for (int i = 0; i < 4; i++) {
      final int idx = i;
      TextView b = Ui.tv(this, lab[i], 15, Ui.INK, true);
      b.setGravity(Gravity.CENTER);
      b.setBackground(Ui.round(Ui.CARD2, 16, 0, 0));
      b.setOnClickListener(v -> { setOffset(lyrOffset + dl[idx]); val.setText(offText()); });
      Ui.press(b);
      LinearLayout.LayoutParams p = lp(0, dp(48), 1);
      p.setMargins(dp(4), 0, dp(4), 0);
      row.addView(b, p);
    }
    l.addView(row);
    TextView reset = Ui.tv(this, "Setel ulang", 14, Ui.SUB, true);
    reset.setPadding(0, dp(12), 0, dp(4));
    reset.setGravity(Gravity.CENTER);
    reset.setOnClickListener(v -> { setOffset(0); val.setText(offText()); });
    l.addView(reset, lp(Ui.MATCH, Ui.WRAP));
    d.setContentView(l);
    Window w = d.getWindow();
    if (w != null) {
      w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
      w.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
      w.setGravity(Gravity.BOTTOM);
      w.setDimAmount(0.05f);
    }
    d.show();
  }

  private static int tone(int c, float minV, float maxV) {
    float[] hsv = new float[3];
    Color.colorToHSV(c, hsv);
    hsv[1] = Math.max(0.12f, Math.min(0.78f, hsv[1]));
    hsv[2] = Math.max(minV, Math.min(maxV, hsv[2]));
    return Color.HSVToColor(hsv);
  }

  private void colorsFrom(Bitmap b) {
    int w = b.getWidth(), h = b.getHeight();
    long r = 0, g = 0, bl = 0;
    int n = 0;
    for (int y = (int) (h * 0.76f); y < h; y += 2) for (int x = 0; x < w; x += 2) {
      int px = b.getPixel(x, y);
      r += Color.red(px); g += Color.green(px); bl += Color.blue(px); n++;
    }
    final int mid = tone(n == 0 ? 0xFF6B6446 : Color.rgb((int) (r / n), (int) (g / n), (int) (bl / n)), 0.40f, 0.62f);
    Palette.from(b).generate(p -> {
      int[] m = new int[5];
      if (p != null) {
        m[0] = tone(p.getVibrantColor(mid), 0.32f, 0.66f);
        m[1] = tone(p.getDarkVibrantColor(mid), 0.30f, 0.60f);
        m[2] = tone(p.getMutedColor(mid), 0.32f, 0.62f);
        m[3] = tone(p.getDarkMutedColor(mid), 0.24f, 0.50f);
        m[4] = tone(p.getDominantColor(mid), 0.28f, 0.56f);
      } else { for (int i = 0; i < 5; i++) m[i] = mid; }
      applyColors(mid, m);
    });
  }

  private void applyColors(final int mid, int[] meshCols) {
    final int bot = tone(ColorUtils.blendARGB(mid, Color.BLACK, 0.42f), 0.18f, 0.40f);
    final int f0 = colMid, f1 = colBot;
    ValueAnimator va = ValueAnimator.ofFloat(0f, 1f);
    va.setDuration(600);
    va.addUpdateListener(a -> {
      float t = a.getAnimatedFraction();
      colMid = ColorUtils.blendARGB(f0, mid, t);
      colBot = ColorUtils.blendARGB(f1, bot, t);
      pbg.setColors(new int[]{colMid, colBot});
      fadeD.setColors(new int[]{colMid & 0x00FFFFFF, colMid});
    });
    va.start();
    mesh.setColors(meshCols);
    int c1 = tone(meshCols[0], 0.58f, 0.80f), c2 = tone(meshCols[1], 0.42f, 0.64f);
    int dist = Math.abs(Color.red(c1) - Color.red(c2)) + Math.abs(Color.green(c1) - Color.green(c2)) + Math.abs(Color.blue(c1) - Color.blue(c2));
    if (dist < 70) c2 = ColorUtils.blendARGB(c1, Color.BLACK, 0.28f);
    mini.setGradient(c1 | 0xFF000000, c2 | 0xFF000000, true);
  }

  private static String fmt(long ms) {
    ms = Math.max(0, ms);
    return (ms / 60000) + ":" + String.format("%02d", (ms / 1000) % 60);
  }

  private final Runnable tick = new Runnable() {
    @Override public void run() {
      update();
      // Re-capture the content behind translucent glass continuously, not only on touch.
      refreshGlass();
      ui.postDelayed(this, 250);
    }
  };

  private void update() {
    if (player == null) return;
    syncSong();
    if (cur == null) return;
    boolean playing = player.isPlaying();
    boolean buf = player.getPlayWhenReady() && player.getPlaybackState() == Player.STATE_BUFFERING;
    if (playing != lastPlaying) {
      lastPlaying = playing;
      mPlay.set(playing ? Ui.PAUSE : Ui.PLAY, true);
      pPlayIc.set(playing ? Ui.PAUSE : Ui.PLAY, true);
    }
    if (buf != lastBuf) { lastBuf = buf; mA.setText(buf ? "Memuat…" : cur.artistClean()); }
    long pos = player.getCurrentPosition(), du = Math.max(0, player.getDuration());
    if (lyrPending && (du > 0 || System.currentTimeMillis() > lyrWaitUntil)) { lyrPending = false; fetchLyrics(cur, du); }
    if (playing) {
      playedMs += 250;
      Stats.addMs(250);
      if (!counted && playedMs >= 30000) { counted = true; Stats.played(cur); }
    }
    if (++saveTick >= 20) { saveTick = 0; saveState(); Stats.save(); }
    if (player.getMediaItemCount() != queue.size()) syncQueue();
    if (pv.getVisibility() == View.VISIBLE) {
      float fr = du > 0 ? Math.min(1f, (float) pos / du) : 0f;
      seek.setValue(fr);
      if (!seek.dragging()) tNow.setText(fmt(pos));
      tDur.setText("-" + fmt(du - pos));
      String lab = YT.label(cur.url);
      if (!lab.equals(tMid.getText().toString())) tMid.setText(lab);
      int mx = Math.max(1, audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC));
      vol.setValue(audio.getStreamVolume(AudioManager.STREAM_MUSIC) / (float) mx);
      rwIc.setAlpha(player.hasPreviousMediaItem() || pos > 3000 ? 1f : .55f);
      if (lyricsMode) updateLyrics(pos - lyrOffset);
    }
    if (panelOpen) {
      int rm = player.getRepeatMode();
      repIc.set(rm == Player.REPEAT_MODE_ONE ? Ui.REP1 : Ui.REP, false);
      repIc.setColor(rm == Player.REPEAT_MODE_OFF ? Ui.SUB : Ui.ACT);
      shufIc.setColor(player.getShuffleModeEnabled() ? Ui.ACT : Ui.SUB);
    }
  }

  /* ================= unduh & impor ================= */

  private boolean netOk() {
    if (!sp.getBoolean("wifi", false)) return true;
    try {
      ConnectivityManager cm = (ConnectivityManager) getSystemService(Context.CONNECTIVITY_SERVICE);
      Network n = cm.getActiveNetwork();
      NetworkCapabilities nc = n == null ? null : cm.getNetworkCapabilities(n);
      return nc != null && (nc.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) || nc.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET));
    } catch (Exception e) {
      return true;
    }
  }

  private void download(Song s) { downloadOne(s, true); }

  private void downloadAll(List<Song> l) {
    int c = 0;
    for (Song s : l) if (!dls.contains(s.id()) && !busy.contains(s.id())) { downloadOne(s, false); c++; }
    toast(c == 0 ? "Semua lagu sudah diunduh" : "Mengunduh " + c + " lagu…");
  }

  private void downloadOne(final Song s, final boolean say) {
    if (dls.contains(s.id())) { if (say) toast("Sudah tersimpan offline"); return; }
    if (busy.contains(s.id())) { if (say) toast("Sedang mengunduh…"); return; }
    if (!netOk()) { toast("Unduhan dibatasi hanya lewat Wi-Fi (ubah di halaman Kamu)"); return; }
    busy.add(s.id());
    prog.put(s.id(), 0);
    setProg(s.id(), 0);
    if (say) toast("Mengunduh…");
    YT.DL.execute(() -> {
      try {
        YT.download(this, s, p -> runOnUiThread(() -> { prog.put(s.id(), p); setProg(s.id(), p); }));
        runOnUiThread(() -> {
          busy.remove(s.id());
          prog.remove(s.id());
          dls.add(s.id());
          List<Song> l = new ArrayList<>(store.get("Unduhan"));
          if (!l.contains(s)) l.add(0, s);
          store.put("Unduhan", l);
          markDone(s.id());
          if (say) toast("Tersimpan offline");
          if (tab.equals("lib") && libOpen == null) renderLib();
        });
      } catch (Exception e) {
        runOnUiThread(() -> { busy.remove(s.id()); prog.remove(s.id()); markFail(s.id()); toast("Unduhan gagal: " + e.getMessage()); });
      }
    });
  }

  private void setProg(String id, int p) {
    View[] v = dlUi.get(id);
    if (v == null) return;
    v[0].setVisibility(View.INVISIBLE);
    v[1].setVisibility(View.VISIBLE);
    ((TextView) v[1]).setText(p + "%");
  }

  private void markDone(String id) {
    View[] v = dlUi.get(id);
    if (v == null) return;
    Ui.Icon ic = (Ui.Icon) v[0];
    ic.set(Ui.CHECK, false);
    ic.setColor(Ui.ACT);
    ic.setVisibility(View.VISIBLE);
    v[1].setVisibility(View.GONE);
  }

  private void markFail(String id) {
    View[] v = dlUi.get(id);
    if (v == null) return;
    Ui.Icon ic = (Ui.Icon) v[0];
    ic.set(Ui.DL, false);
    ic.setColor(Ui.SUB);
    ic.setVisibility(View.VISIBLE);
    v[1].setVisibility(View.GONE);
  }

  private void importCsv(Uri uri) {
    new Thread(() -> {
      try {
        StringBuilder sb = new StringBuilder();
        try (BufferedReader br = new BufferedReader(new InputStreamReader(getContentResolver().openInputStream(uri)))) {
          String line;
          while ((line = br.readLine()) != null) sb.append(line).append('\n');
        }
        List<String> names = YT.parseCsv(sb.toString());
        toast("Mencari " + names.size() + " lagu…");
        List<Future<Song>> fs = new ArrayList<>();
        for (String n : names) fs.add(YT.POOL.submit(() -> {
          try { List<Song> r = YT.search(n); return r.isEmpty() ? null : r.get(0); } catch (Exception e) { return null; }
        }));
        List<Song> found = new ArrayList<>();
        for (Future<Song> f : fs) { Song s = f.get(); if (s != null) found.add(s); }
        store.put("Spotify " + (store.m.size() + 1), found);
        toast(found.size() + " dari " + names.size() + " lagu masuk");
        runOnUiThread(() -> { if (tab.equals("lib")) renderLib(); });
      } catch (Exception e) {
        toast("Impor gagal: " + e.getMessage());
      }
    }).start();
  }
}
