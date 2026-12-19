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
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.TextUtils;
import android.text.style.ForegroundColorSpan;
import android.util.DisplayMetrics;
import android.view.Gravity;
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
import java.io.File;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.Future;

public class MainActivity extends ComponentActivity {
  private static final String[] TABS = {"home", "search", "lib", "me"};
  private static final int NAV_H = Ui.Nav.H, MINI_H = 60, GAP = 10;

  private Store store;
  private ExoPlayer player;
  private AudioManager audio;
  private final Handler ui = new Handler(Looper.getMainLooper());
  private FrameLayout root, content, panel;
  private final HashMap<String, ScrollView> sv = new HashMap<>();
  private final HashMap<String, LinearLayout> col = new HashMap<>();
  private Ui.Nav nav;
  private Ui.Glass mini;
  private Ui.DragLayer pv;
  private LinearLayout resBox, panelBody;
  private EditText searchEt;
  private int sw, sh, insetT, insetB;
  private boolean kb, gp, lastPlaying, lastBuf, panelOpen, lyricsMode;
  private String tab = "home", libOpen = null;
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

  private void refreshGlass() {
    if (nav != null) { nav.invalidateGlass(); mini.invalidateGlass(); }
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
    audio = (AudioManager) getSystemService(Context.AUDIO_SERVICE);
    player = PlayerHolder.get(this);
    scanDownloads();
    if (Build.VERSION.SDK_INT >= 33) requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, 1);
    buildUi();
    setContentView(root);
    bars(Ui.DARK);
    new MediaController.Builder(this, new SessionToken(this, new ComponentName(this, PlayerService.class))).buildAsync();
    player.addListener(new Player.Listener() {
      @Override public void onPlayerError(PlaybackException e) {
        MediaItem m = player.getCurrentMediaItem();
        if (m != null && retry < 2) { retry++; YT.invalidate(m.mediaId); player.prepare(); player.play(); }
        else { retry = 0; toast("Gagal memutar (" + e.getErrorCodeName() + "). Coba lagi."); }
      }
      @Override public void onMediaItemTransition(MediaItem m, int reason) { retry = 0; }
      @Override public void onIsPlayingChanged(boolean p) { if (p) retry = 0; }
    });
    getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
      @Override public void handleOnBackPressed() {
        if (panelOpen) closePanel();
        else if (pv.getVisibility() == View.VISIBLE) closePlayer();
        else if (libOpen != null) { libOpen = null; renderLib(); }
        else if (!tab.equals("home")) { showTab("home"); nav.select(0, false); }
        else moveTaskToBack(true);
      }
    });
    YT.onHome = () -> runOnUiThread(() -> { if (tab.equals("home")) renderHome(); });
    showTab("home");
    ui.post(tick);
    if (player.getCurrentMediaItem() != null) syncSong();
  }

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
    for (String t : TABS) {
      ScrollView s = new ScrollView(this);
      s.setVerticalScrollBarEnabled(false);
      s.setOverScrollMode(View.OVER_SCROLL_NEVER);
      s.setClipToPadding(false);
      LinearLayout c = new LinearLayout(this);
      c.setOrientation(LinearLayout.VERTICAL);
      s.addView(c, new FrameLayout.LayoutParams(Ui.MATCH, Ui.WRAP));
      s.setOnScrollChangeListener((v, x, y, ox, oy) -> refreshGlass());
      content.addView(s, new FrameLayout.LayoutParams(Ui.MATCH, Ui.MATCH));
      sv.put(t, s);
      col.put(t, c);
    }
    buildSearch();

    nav = new Ui.Nav(this, content, i -> { libOpen = null; showTab(TABS[i]); });
    root.addView(nav, new FrameLayout.LayoutParams(sw - dp(72), dp(NAV_H), Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL));
    buildMini();
    root.addView(mini, new FrameLayout.LayoutParams(sw - dp(72), dp(MINI_H), Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL));
    mini.setVisibility(View.GONE);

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
    FrameLayout.LayoutParams n = (FrameLayout.LayoutParams) nav.getLayoutParams();
    n.bottomMargin = navBottom; n.width = sw - dp(72);
    nav.setLayoutParams(n);
    FrameLayout.LayoutParams m = (FrameLayout.LayoutParams) mini.getLayoutParams();
    m.bottomMargin = navBottom + dp(NAV_H + GAP); m.width = sw - dp(72);
    mini.setLayoutParams(m);
    nav.setVisibility(kb ? View.GONE : View.VISIBLE);
    for (ScrollView s : sv.values()) s.setPadding(0, insetT + dp(8), 0, navBottom + dp(NAV_H + GAP + MINI_H + 30));
    layoutPlayer();
    panel.setPadding(dp(20), insetT + dp(8), dp(20), insetB + dp(12));
  }

  private void showTab(String t) {
    tab = t;
    for (String k : TABS) sv.get(k).setVisibility(k.equals(t) ? View.VISIBLE : View.GONE);
    if (t.equals("home")) renderHome();
    else if (t.equals("lib")) renderLib();
    else if (t.equals("me")) renderMe();
    refreshGlass();
  }

  private TextView title(String s) {
    TextView t = Ui.tv(this, s, 30, Ui.INK, true);
    t.setPadding(dp(24), dp(20), dp(24), dp(16));
    return t;
  }

  private GradientDrawable card() { return Ui.round(Ui.CARD, 18, 0, 0); }

  /* ================= beranda ================= */

  private void renderHome() {
    LinearLayout c = col.get("home");
    c.removeAllViews();
    int h = Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
    c.addView(title(h < 11 ? "Selamat pagi" : h < 15 ? "Selamat siang" : h < 18 ? "Selamat sore" : "Selamat malam"));
    List<Song> hist = store.get("Riwayat");
    final List<Song> src = !hist.isEmpty() ? hist : YT.homeRecs;
    if (src.isEmpty()) {
      TextView t = Ui.tv(this, "Memuat rekomendasi…", 14, Ui.SUB, false);
      t.setPadding(dp(24), dp(8), dp(24), 0);
      c.addView(t);
      return;
    }
    int n = Math.min(4, src.size());
    for (int r = 0; r < (n + 1) / 2; r++) {
      LinearLayout row = new LinearLayout(this);
      row.setPadding(dp(18), 0, dp(18), 0);
      for (int k = 0; k < 2; k++) {
        int i = r * 2 + k;
        LinearLayout.LayoutParams l = lp(0, dp(60), 1);
        l.setMargins(dp(6), dp(6), dp(6), dp(6));
        row.addView(i < n ? quick(src.get(i), src, i) : new View(this), l);
      }
      c.addView(row);
    }
    HorizontalScrollView hs = new HorizontalScrollView(this);
    hs.setHorizontalScrollBarEnabled(false);
    hs.setOnScrollChangeListener((v, x, y, ox, oy) -> refreshGlass());
    LinearLayout chips = new LinearLayout(this);
    chips.setPadding(dp(24), dp(14), dp(24), dp(4));
    for (String m : new String[]{"Senang", "Bersantai", "Olahraga", "Perjalanan", "Fokus", "Galau"}) {
      TextView t = Ui.tv(this, m, 13, Ui.INK, true);
      t.setPadding(dp(18), dp(10), dp(18), dp(10));
      t.setBackground(Ui.round(Ui.CARD, 18, 0, 0));
      t.setOnClickListener(v -> { nav.select(1, false); showTab("search"); searchEt.setText("lagu " + m); runSearch("lagu " + m); });
      Ui.press(t);
      LinearLayout.LayoutParams l = lp(Ui.WRAP, Ui.WRAP);
      l.rightMargin = dp(8);
      chips.addView(t, l);
    }
    hs.addView(chips);
    c.addView(hs);
    TextView h2 = Ui.tv(this, "Lanjutkan", 19, Ui.INK, true);
    h2.setPadding(dp(24), dp(22), dp(24), dp(12));
    c.addView(h2);
    HorizontalScrollView cards = new HorizontalScrollView(this);
    cards.setHorizontalScrollBarEnabled(false);
    cards.setOnScrollChangeListener((v, x, y, ox, oy) -> refreshGlass());
    LinearLayout cl = new LinearLayout(this);
    cl.setPadding(dp(24), 0, dp(12), 0);
    for (int i = 0; i < src.size(); i++) {
      final int idx = i;
      Song s = src.get(i);
      LinearLayout cd = new LinearLayout(this);
      cd.setOrientation(LinearLayout.VERTICAL);
      cd.addView(cover(s.art, 20), lp(dp(146), dp(146)));
      TextView t = Ui.tv(this, s.title, 13.5f, Ui.INK, true);
      t.setSingleLine(); t.setEllipsize(TextUtils.TruncateAt.END);
      t.setPadding(dp(2), dp(8), dp(2), 0);
      cd.addView(t);
      TextView a = Ui.tv(this, s.artistClean(), 12, Ui.SUB, false);
      a.setSingleLine(); a.setEllipsize(TextUtils.TruncateAt.END);
      a.setPadding(dp(2), dp(2), dp(2), 0);
      cd.addView(a);
      cd.setOnClickListener(v -> playList(src, idx));
      Ui.press(cd);
      LinearLayout.LayoutParams l = lp(dp(146), Ui.WRAP);
      l.rightMargin = dp(12);
      cl.addView(cd, l);
    }
    cards.addView(cl);
    c.addView(cards);
  }

  private View quick(Song s, List<Song> list, int i) {
    LinearLayout c = new LinearLayout(this);
    c.setGravity(Gravity.CENTER_VERTICAL);
    c.setBackground(card());
    Ui.clip(c, 18);
    c.addView(cover(s.art, 0), lp(dp(60), dp(60)));
    TextView t = Ui.tv(this, s.title, 12.5f, Ui.INK, true);
    t.setMaxLines(2); t.setEllipsize(TextUtils.TruncateAt.END);
    t.setPadding(dp(10), 0, dp(8), 0);
    c.addView(t, lp(0, Ui.WRAP, 1));
    c.setOnClickListener(v -> playList(list, i));
    Ui.press(c);
    return c;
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
    searchEt.setBackground(Ui.round(Ui.CARD, 26, 0, 0));
    searchEt.setPadding(dp(22), dp(14), dp(22), dp(14));
    searchEt.setOnEditorActionListener((v, a, e) -> { runSearch(v.getText().toString()); return true; });
    LinearLayout.LayoutParams l = lp(Ui.MATCH, Ui.WRAP);
    l.setMargins(dp(20), 0, dp(20), dp(10));
    c.addView(searchEt, l);
    resBox = new LinearLayout(this);
    resBox.setOrientation(LinearLayout.VERTICAL);
    c.addView(resBox, lp(Ui.MATCH, Ui.WRAP));
  }

  private void runSearch(String q) {
    if (q.trim().isEmpty()) return;
    InputMethodManager im = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
    im.hideSoftInputFromWindow(searchEt.getWindowToken(), 0);
    resBox.removeAllViews();
    resBox.addView(info("Mencari…"));
    YT.POOL.execute(() -> {
      try {
        List<Song> r = YT.search(q);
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

  private View songRow(Song s, List<Song> list, int i) {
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
    Ui.Icon fav = icon(Ui.HEART, f, 9, f ? Ui.ACT : Ui.SUB);
    fav.setOnClickListener(v -> { store.toggleFav(s); boolean n = store.fav(s); fav.set(Ui.HEART, n); fav.setColor(n ? Ui.ACT : Ui.SUB); });
    r.addView(fav, lp(dp(40), dp(40)));
    boolean d = dls.contains(s.id());
    Ui.Icon dl = icon(d ? Ui.CHECK : Ui.DL, false, 9, d ? Ui.ACT : Ui.SUB);
    dl.setOnClickListener(v -> download(s));
    r.addView(dl, lp(dp(40), dp(40)));
    r.setOnClickListener(v -> playList(list, i));
    return r;
  }

  /* ================= pustaka & kamu ================= */

  private void renderLib() {
    LinearLayout c = col.get("lib");
    c.removeAllViews();
    if (libOpen != null) {
      LinearLayout hd = new LinearLayout(this);
      hd.setGravity(Gravity.CENTER_VERTICAL);
      hd.setPadding(dp(12), dp(14), dp(20), dp(6));
      Ui.Icon back = icon(Ui.DOWN, false, 10, Ui.INK);
      back.setRotation(90);
      back.setOnClickListener(v -> { libOpen = null; renderLib(); });
      hd.addView(back, lp(dp(44), dp(44)));
      hd.addView(Ui.tv(this, libOpen, 22, Ui.INK, true));
      c.addView(hd);
      List<Song> l = store.get(libOpen);
      if (l.isEmpty()) c.addView(info("Belum ada lagu"));
      for (int i = 0; i < l.size(); i++) c.addView(songRow(l.get(i), l, i));
      return;
    }
    c.addView(title("Pustaka"));
    TextView imp = Ui.tv(this, "+  Impor playlist Spotify (CSV)", 13.5f, Ui.ACT, true);
    imp.setPadding(dp(20), dp(12), dp(20), dp(12));
    imp.setBackground(Ui.round(Ui.CARD, 22, 0, 0));
    imp.setOnClickListener(v -> picker.launch(new String[]{"text/*"}));
    Ui.press(imp);
    LinearLayout.LayoutParams il = lp(Ui.WRAP, Ui.WRAP);
    il.setMargins(dp(24), 0, dp(24), dp(12));
    c.addView(imp, il);
    List<String> names = new ArrayList<>();
    names.add("Favorit"); names.add("Unduhan"); names.add("Riwayat");
    for (String k : store.m.keySet()) if (!names.contains(k)) names.add(k);
    for (String n : names) {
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

  private void renderMe() {
    LinearLayout c = col.get("me");
    c.removeAllViews();
    c.addView(title("Kamu"));
    LinearLayout st = new LinearLayout(this);
    st.setPadding(dp(16), 0, dp(16), 0);
    String[][] s = {{"" + store.get("Favorit").size(), "Favorit"}, {"" + dls.size(), "Unduhan"}, {"" + store.get("Riwayat").size(), "Riwayat"}};
    for (String[] x : s) {
      LinearLayout b = new LinearLayout(this);
      b.setOrientation(LinearLayout.VERTICAL);
      b.setGravity(Gravity.CENTER);
      b.setBackground(card());
      b.addView(Ui.tv(this, x[0], 24, Ui.ACT, true));
      TextView l = Ui.tv(this, x[1], 12, Ui.SUB, false);
      l.setPadding(0, dp(4), 0, 0);
      b.addView(l);
      LinearLayout.LayoutParams lay = lp(0, dp(84), 1);
      lay.setMargins(dp(6), 0, dp(6), 0);
      st.addView(b, lay);
    }
    c.addView(st);
    c.addView(label("Tampilan"));
    c.addView(themeRow());
    c.addView(label("Penyimpanan"));
    long bytes = 0;
    File[] fs = getFilesDir().listFiles();
    if (fs != null) for (File f : fs) bytes += f.length();
    c.addView(info("Unduhan offline: " + (bytes / 1024 / 1024) + " MB"));
    c.addView(action("Hapus riwayat", () -> { store.put("Riwayat", new ArrayList<Song>()); toast("Riwayat dihapus"); renderMe(); }));
    c.addView(action("Hapus semua unduhan", () -> {
      File[] f2 = getFilesDir().listFiles();
      if (f2 != null) for (File f : f2) if (f.getName().endsWith(".audio") || f.getName().endsWith(".part")) f.delete();
      store.remove("Unduhan"); scanDownloads(); toast("Unduhan dihapus"); renderMe();
    }));
    c.addView(label("Tentang"));
    c.addView(action("Info developer", () -> sheet("Khadama",
        "Developer Khavaly.\n\nKhavaly 0.5 adalah pemutar musik minimalis dengan lirik tersinkron, unduhan offline, dan tampilan kaca buram.\n\nDibangun dengan Java, Media3 ExoPlayer, NewPipeExtractor, dan Glide. Lirik dari LRCLIB.",
        new String[]{"Tutup"}, new Runnable[]{() -> { }})));
    c.addView(info("Khavaly 0.5 · oleh Khadama"));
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
    mini = new Ui.Glass(this, content, MINI_H / 2f);
    LinearLayout in = new LinearLayout(this);
    in.setGravity(Gravity.CENTER_VERTICAL);
    in.setPadding(dp(11), 0, dp(14), 0);
    mImg = cover("", 8);
    in.addView(mImg, lp(dp(38), dp(38)));
    LinearLayout t = new LinearLayout(this);
    t.setOrientation(LinearLayout.VERTICAL);
    mT = Ui.tv(this, "", 16, Ui.INK, true);
    mT.setSingleLine(); mT.setEllipsize(TextUtils.TruncateAt.END);
    mA = Ui.tv(this, "", 13.5f, Ui.SUB, false);
    mA.setSingleLine(); mA.setEllipsize(TextUtils.TruncateAt.END);
    mA.setPadding(0, dp(2), 0, 0);
    t.addView(mT); t.addView(mA);
    LinearLayout.LayoutParams tl = lp(0, Ui.WRAP, 1);
    tl.setMargins(dp(12), 0, dp(6), 0);
    in.addView(t, tl);
    mPlay = icon(Ui.PLAY, true, 8, Ui.INK);
    mPlay.setOnClickListener(v -> togglePlay());
    Ui.Icon nx = icon(Ui.FF, true, 8, Ui.INK);
    nx.setOnClickListener(v -> player.seekToNext());
    in.addView(mPlay, lp(dp(44), dp(44)));
    in.addView(nx, lp(dp(46), dp(44)));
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

    pT = Ui.tv(this, "", 18, Ui.INK, true);
    pT.setSingleLine(); pT.setEllipsize(TextUtils.TruncateAt.END);
    pA = Ui.tv(this, "", 17, 0xA6FFFFFF, false);
    pA.setSingleLine(); pA.setEllipsize(TextUtils.TruncateAt.END);
    pMore = more(v -> menu());
    d.addView(pT, new FrameLayout.LayoutParams(Ui.WRAP, Ui.WRAP));
    d.addView(pA, new FrameLayout.LayoutParams(Ui.WRAP, Ui.WRAP));
    d.addView(pMore, new FrameLayout.LayoutParams(dp(29), dp(29)));

    hCover = cover("", 9);
    hT = Ui.tv(this, "", 16, Ui.INK, true);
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

    rwIc = icon(Ui.REW, true, 8, Ui.INK);
    rwIc.setOnClickListener(v -> player.seekToPrevious());
    ffIc = icon(Ui.FF, true, 8, Ui.INK);
    ffIc.setOnClickListener(v -> player.seekToNext());
    pPlayIc = icon(Ui.PLAY, true, 8, Ui.INK);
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
    for (View v : new View[]{hCover, hT, hA, hMore, hSync, lyScroll}) { v.setAlpha(0f); v.setVisibility(View.INVISIBLE); }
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
    int hw = W - m - dp(60) - dp(12) - m - dp(84);
    box(hT, m + dp(72), (int) (H * 0.128f) - dp(10), hw, dp(22));
    box(hA, m + dp(72), (int) (H * 0.152f) - dp(10), hw, dp(22));
    box(hMore, W - m - dp(29), (int) (H * 0.14f) - dp(15), dp(29), dp(29));
    box(hSync, W - m - dp(29) - dp(42), (int) (H * 0.14f) - dp(18), dp(36), dp(36));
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
    View[] lyr2 = {hCover, hT, hA, hMore, hSync, lyScroll};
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
    nav.animate().alpha(0).setDuration(200).start();
    mini.animate().alpha(0).setDuration(200).start();
  }

  private void closePlayer() {
    if (panelOpen) closePanel();
    bars(Ui.DARK);
    pv.animate().translationY(sh).setDuration(300).withEndAction(() -> pv.setVisibility(View.GONE)).start();
    nav.animate().alpha(1).setDuration(260).start();
    mini.animate().alpha(1).setDuration(260).start();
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
    int pad = (int) (sw * 0.084f);
    lyBody.setPadding(pad, dp(8), pad, (int) (sh * 0.4f));
    if (lyr == null) { lyBody.addView(lyMsg("Memuat lirik…")); return; }
    if (lyr.isEmpty()) { lyBody.addView(lyMsg("Lirik tidak ditemukan")); return; }
    for (YT.Line l : lyr) {
      TextView t = Ui.tv(this, l.s, 24, Ui.INK, true);
      t.setLineSpacing(0, 1.05f);
      t.setPadding(0, dp(11), 0, dp(11));
      t.setAlpha(l.t < 0 ? 1f : .3f);
      lyBody.addView(t, lp(Ui.MATCH, Ui.WRAP));
      lyViews.add(t);
    }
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
        if (dist != 0) t.setText(lyr.get(i).s);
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
      SpannableString sp = new SpannableString(full);
      sp.setSpan(new ForegroundColorSpan(0xFFFFFFFF), 0, split, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
      sp.setSpan(new ForegroundColorSpan(0x99FFFFFF), split, full.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
      lyViews.get(a).setText(sp);
    }
  }

  /* ================= menu & sheet ================= */

  private void menu() {
    if (cur == null) return;
    final Song s = cur;
    List<String> labels = new ArrayList<>();
    List<Runnable> acts = new ArrayList<>();
    boolean fav = store.fav(s);
    labels.add(fav ? "Hapus dari Favorit" : "Tambah ke Favorit"); acts.add(() -> store.toggleFav(s));
    labels.add(dls.contains(s.id()) ? "Sudah diunduh" : "Unduh"); acts.add(() -> download(s));
    labels.add("Bagikan"); acts.add(() -> startActivity(Intent.createChooser(new Intent(Intent.ACTION_SEND).setType("text/plain")
        .putExtra(Intent.EXTRA_TEXT, s.title + " - " + s.artistClean() + "\n" + s.url), null)));
    labels.add("Sinkronkan lirik…"); acts.add(this::syncSheet);
    labels.add("Timer tidur…"); acts.add(this::sleepSheet);
    for (String k : store.m.keySet()) {
      if (k.equals("Riwayat") || k.equals("Unduhan") || k.equals("Favorit")) continue;
      labels.add("Tambah ke " + k);
      acts.add(() -> { List<Song> l = new ArrayList<>(store.get(k)); if (!l.contains(s)) l.add(s); store.put(k, l); toast("Ditambahkan"); });
    }
    String note = YT.label(s.url);
    sheet(s.title, note.isEmpty() ? null : note, labels.toArray(new String[0]), acts.toArray(new Runnable[0]));
  }

  private void sleepSheet() {
    sheet("Timer tidur", null, new String[]{"15 menit", "30 menit", "60 menit", "Matikan timer"},
        new Runnable[]{() -> sleep(15), () -> sleep(30), () -> sleep(60), () -> sleep(0)});
  }

  private void sleep(int min) {
    if (sleepR != null) ui.removeCallbacks(sleepR);
    sleepR = null;
    if (min > 0) { sleepR = () -> player.pause(); ui.postDelayed(sleepR, min * 60_000L); toast("Berhenti dalam " + min + " menit"); }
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

  private void playList(List<Song> list, int idx) {
    if (list.isEmpty()) return;
    queue = new ArrayList<>(list);
    List<MediaItem> items = new ArrayList<>();
    for (Song s : queue) {
      Uri uri = s.offline(this) ? Uri.fromFile(s.file(this)) : Uri.parse(s.url);
      items.add(new MediaItem.Builder().setMediaId(s.url).setUri(uri)
          .setMediaMetadata(new MediaMetadata.Builder().setTitle(s.title).setArtist(s.artistClean()).setArtworkUri(Uri.parse(s.art)).build()).build());
    }
    retry = 0;
    player.setMediaItems(items, idx, 0);
    player.prepare();
    player.play();
    for (int i = idx; i < Math.min(queue.size(), idx + 3); i++) if (!queue.get(i).offline(this)) YT.prefetch(queue.get(i).url);
    syncSong();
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
    store.hist(s);
    mini.setVisibility(View.VISIBLE);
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
      runOnUiThread(() -> { if (cur != null && cur.url.equals(s.url)) { lyr = fl; renderLyrics(); } });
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
  }

  private static String fmt(long ms) {
    ms = Math.max(0, ms);
    return (ms / 60000) + ":" + String.format("%02d", (ms / 1000) % 60);
  }

  private final Runnable tick = new Runnable() {
    @Override public void run() { update(); ui.postDelayed(this, 250); }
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

  private void download(Song s) {
    if (dls.contains(s.id())) { toast("Sudah tersimpan offline"); return; }
    if (!busy.add(s.id())) { toast("Sedang mengunduh…"); return; }
    toast("Mengunduh…");
    YT.POOL.execute(() -> {
      try {
        YT.download(this, s, null);
        runOnUiThread(() -> {
          dls.add(s.id());
          List<Song> l = new ArrayList<>(store.get("Unduhan"));
          if (!l.contains(s)) l.add(0, s);
          store.put("Unduhan", l);
          toast("Tersimpan offline");
          if (tab.equals("search")) renderResults(); else if (tab.equals("lib")) renderLib();
        });
      } catch (Exception e) {
        toast("Unduhan gagal: " + e.getMessage());
      } finally {
        busy.remove(s.id());
      }
    });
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
