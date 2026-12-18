package id.khavayz;

import android.animation.ValueAnimator;
import android.app.Dialog;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.media.AudioManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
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
import androidx.core.content.ContextCompat;
import androidx.core.graphics.ColorUtils;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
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
import java.util.concurrent.Future;

public class MainActivity extends ComponentActivity {
  private static final String[] TABS = {"home", "search", "lib", "me"};
  private static final int NAV_H = 66, MINI_H = 64;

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
  private LinearLayout pc, resBox, panelBody;
  private ScrollView panelScroll;
  private EditText searchEt;
  private int sw, sh, insetT, insetB;
  private boolean kb, gp, lastPlaying, panelOpen, lastBuf;
  private String tab = "home", libOpen = null, panelKind = "";
  private List<Song> results = new ArrayList<>(), queue = new ArrayList<>();
  private boolean searched;
  private Song cur;
  private final HashSet<String> dls = new HashSet<>(), busy = new HashSet<>();
  private List<YT.Line> lyr;
  private int retry = 0, lyrIdx = -2;
  private String lyrKey = "";
  private final List<TextView> lyViews = new ArrayList<>();
  private Runnable sleepR;
  private int bgTop = 0xFFDDEFE6, bgBot = 0xFFF1F8F4;
  private GradientDrawable pbg, panelBg;

  private ImageView mImg, pArt;
  private TextView mT, mA, pT, pA, pLy, tNow, tDur;
  private Ui.Icon mFav, mPlay, pFav, pPlayIc, bRep, bShuf, bLy, bQ;
  private View mProg;
  private Ui.Slider seek, vol;
  private FrameLayout playBtn;

  private final ActivityResultLauncher<String[]> picker =
      registerForActivityResult(new ActivityResultContracts.OpenDocument(), uri -> { if (uri != null) importCsv(uri); });

  private int dp(float v) { return Ui.dp(v); }
  private LinearLayout.LayoutParams lp(int w, int h, float wt) { return new LinearLayout.LayoutParams(w, h, wt); }
  private LinearLayout.LayoutParams lp(int w, int h) { return new LinearLayout.LayoutParams(w, h); }
  private View space(float wt) { View v = new View(this); v.setLayoutParams(new LinearLayout.LayoutParams(0, 0, wt)); return v; }
  private void toast(String s) { runOnUiThread(() -> Toast.makeText(this, s, Toast.LENGTH_SHORT).show()); }

  private Ui.Icon icon(String path, boolean fill, int padDp, int color) {
    Ui.Icon i = new Ui.Icon(this, path, fill);
    i.setColor(color);
    i.setPadding(dp(padDp), dp(padDp), dp(padDp), dp(padDp));
    Ui.press(i);
    return i;
  }

  private void refreshGlass() {
    if (gp) return;
    gp = true;
    ui.postDelayed(() -> { gp = false; if (nav != null) { nav.invalidate(); mini.invalidate(); } }, 40);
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
    iv.setBackgroundColor(0x14000000);
    if (rDp > 0) Ui.clip(iv, rDp);
    img(iv, url);
    return iv;
  }

  @Override protected void onCreate(Bundle b) {
    super.onCreate(b);
    Ui.D = getResources().getDisplayMetrics().density;
    DisplayMetrics dm = getResources().getDisplayMetrics();
    sw = dm.widthPixels; sh = dm.heightPixels;
    EdgeToEdge.enable(this, SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT), SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT));
    store = new Store(this);
    audio = (AudioManager) getSystemService(Context.AUDIO_SERVICE);
    player = PlayerHolder.get(this);
    scanDownloads();
    if (Build.VERSION.SDK_INT >= 33) requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, 1);
    buildUi();
    setContentView(root);
    MediaController.Builder mc = new MediaController.Builder(this, new SessionToken(this, new ComponentName(this, PlayerService.class)));
    mc.buildAsync();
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
    root.setBackground(new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, new int[]{Ui.BG1, Ui.BG2}));
    content = new FrameLayout(this);
    content.setBackground(new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, new int[]{Ui.BG1, Ui.BG2}));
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

    nav = new Ui.Nav(this, content, new String[]{"Beranda", "Cari", "Pustaka", "Kamu"},
        new String[]{Ui.HOME, Ui.SEARCH, Ui.NOTE, Ui.ME}, i -> { libOpen = null; showTab(TABS[i]); });
    root.addView(nav, new FrameLayout.LayoutParams(sw - dp(40), dp(NAV_H), Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL));

    buildMini();
    root.addView(mini, new FrameLayout.LayoutParams(sw - dp(24), dp(MINI_H), Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL));
    mini.setVisibility(View.GONE);

    pv = buildPlayer();
    root.addView(pv, new FrameLayout.LayoutParams(Ui.MATCH, Ui.MATCH));
    pv.setVisibility(View.GONE);
    buildPanel();
    root.addView(panel, new FrameLayout.LayoutParams(Ui.MATCH, Ui.MATCH));
    panel.setVisibility(View.GONE);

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
    n.bottomMargin = navBottom;
    nav.setLayoutParams(n);
    FrameLayout.LayoutParams m = (FrameLayout.LayoutParams) mini.getLayoutParams();
    m.bottomMargin = navBottom + dp(NAV_H + 10);
    mini.setLayoutParams(m);
    nav.setVisibility(kb ? View.GONE : View.VISIBLE);
    for (ScrollView s : sv.values()) s.setPadding(0, insetT + dp(8), 0, navBottom + dp(NAV_H + 10 + MINI_H + 30));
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

  private GradientDrawable card() { return Ui.round(0xB8FFFFFF, 18, 0xCCFFFFFF, 1); }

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
      t.setBackground(card());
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
      cd.addView(cover(s.art, 22), lp(dp(146), dp(146)));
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
    searchEt.setBackground(card());
    searchEt.setPadding(dp(20), dp(14), dp(20), dp(14));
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
        runOnUiThread(() -> { results = r; searched = true; renderResults(); });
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
    r.addView(cover(s.art, 14), lp(dp(52), dp(52)));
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
    Ui.Icon fav = icon(Ui.HEART, f, 9, f ? Ui.EGG_D : Ui.SUB);
    fav.setOnClickListener(v -> { store.toggleFav(s); boolean n = store.fav(s); fav.set(Ui.HEART, n); fav.setColor(n ? Ui.EGG_D : Ui.SUB); favUi(); });
    r.addView(fav, lp(dp(40), dp(40)));
    boolean d = dls.contains(s.id());
    Ui.Icon dl = icon(d ? Ui.CHECK : Ui.DL, false, 9, d ? Ui.EGG_D : Ui.SUB);
    dl.setOnClickListener(v -> { download(s); });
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
    imp.setBackground(Ui.round(0x66A6DBC2, 22, 0xAAFFFFFF, 1));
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
      TextView n = Ui.tv(this, x[0], 24, Ui.ACT, true);
      b.addView(n);
      TextView l = Ui.tv(this, x[1], 12, Ui.SUB, false);
      l.setPadding(0, dp(4), 0, 0);
      b.addView(l);
      LinearLayout.LayoutParams lp = lp(0, dp(84), 1);
      lp.setMargins(dp(6), 0, dp(6), 0);
      st.addView(b, lp);
    }
    c.addView(st);
    long bytes = 0;
    File[] fs = getFilesDir().listFiles();
    if (fs != null) for (File f : fs) bytes += f.length();
    TextView use = info("Penyimpanan unduhan: " + (bytes / 1024 / 1024) + " MB");
    c.addView(use);
    c.addView(action("Hapus riwayat", () -> { store.put("Riwayat", new ArrayList<Song>()); toast("Riwayat dihapus"); renderMe(); }));
    c.addView(action("Hapus semua unduhan", () -> {
      File[] f2 = getFilesDir().listFiles();
      if (f2 != null) for (File f : f2) if (f.getName().endsWith(".audio") || f.getName().endsWith(".part")) f.delete();
      store.remove("Unduhan"); scanDownloads(); toast("Unduhan dihapus"); renderMe();
    }));
    c.addView(info("Khavaly 0.3"));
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

  /* ================= mini player ================= */

  private void buildMini() {
    mini = new Ui.Glass(this, content, 24);
    mini.tint = 0x59FFFFFF;
    LinearLayout in = new LinearLayout(this);
    in.setGravity(Gravity.CENTER_VERTICAL);
    in.setPadding(dp(10), 0, dp(6), dp(2));
    mImg = cover("", 14);
    in.addView(mImg, lp(dp(46), dp(46)));
    LinearLayout t = new LinearLayout(this);
    t.setOrientation(LinearLayout.VERTICAL);
    mT = Ui.tv(this, "", 14.5f, Ui.INK, true);
    mT.setSingleLine(); mT.setEllipsize(TextUtils.TruncateAt.END);
    mA = Ui.tv(this, "", 12, Ui.SUB, false);
    mA.setSingleLine(); mA.setEllipsize(TextUtils.TruncateAt.END);
    mA.setPadding(0, dp(2), 0, 0);
    t.addView(mT); t.addView(mA);
    LinearLayout.LayoutParams tl = lp(0, Ui.WRAP, 1);
    tl.setMargins(dp(12), 0, dp(4), 0);
    in.addView(t, tl);
    mFav = icon(Ui.HEART, false, 9, Ui.SUB);
    mFav.setOnClickListener(v -> { if (cur != null) { store.toggleFav(cur); favUi(); } });
    mPlay = icon(Ui.PLAY, true, 8, Ui.ACT);
    mPlay.setOnClickListener(v -> togglePlay());
    Ui.Icon nx = icon(Ui.NEXT, true, 9, Ui.INK);
    nx.setOnClickListener(v -> player.seekToNext());
    in.addView(mFav, lp(dp(40), dp(40)));
    in.addView(mPlay, lp(dp(44), dp(44)));
    in.addView(nx, lp(dp(40), dp(40)));
    mini.addView(in, new FrameLayout.LayoutParams(Ui.MATCH, Ui.MATCH));
    mProg = new View(this);
    mProg.setBackgroundColor(Ui.EGG_D);
    FrameLayout.LayoutParams pl = new FrameLayout.LayoutParams(0, dp(2.5f), Gravity.BOTTOM | Gravity.START);
    mini.addView(mProg, pl);
    mini.setOnClickListener(v -> openPlayer());
  }

  private void togglePlay() {
    if (player.isPlaying()) player.pause();
    else { if (player.getPlaybackState() == Player.STATE_IDLE) player.prepare(); player.play(); }
  }

  /* ================= layar pemutar ================= */

  private Ui.DragLayer buildPlayer() {
    Ui.DragLayer d = new Ui.DragLayer(this);
    pbg = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, new int[]{bgTop, bgBot});
    d.setBackground(pbg);
    d.dismiss = this::closePlayer;
    pc = new LinearLayout(this);
    pc.setOrientation(LinearLayout.VERTICAL);
    pc.setClipChildren(false);
    pc.setClipToPadding(false);
    d.addView(pc, new FrameLayout.LayoutParams(Ui.MATCH, Ui.MATCH));

    LinearLayout top = new LinearLayout(this);
    top.setGravity(Gravity.CENTER_VERTICAL);
    Ui.Icon down = icon(Ui.DOWN, false, 10, Ui.INK);
    down.setOnClickListener(v -> closePlayer());
    TextView lab = Ui.tv(this, "SEDANG DIPUTAR", 11, Ui.SUB, true);
    lab.setLetterSpacing(.14f);
    lab.setGravity(Gravity.CENTER);
    top.addView(down, lp(dp(44), dp(44)));
    top.addView(lab, lp(0, Ui.WRAP, 1));
    top.addView(new View(this), lp(dp(44), dp(44)));
    pc.addView(top, lp(Ui.MATCH, dp(44)));
    pc.addView(space(1f));

    pArt = new ImageView(this);
    pArt.setScaleType(ImageView.ScaleType.CENTER_CROP);
    pArt.setBackgroundColor(0x14000000);
    Ui.clip(pArt, 28);
    pArt.setElevation(dp(16));
    if (Build.VERSION.SDK_INT >= 28) { pArt.setOutlineSpotShadowColor(0xFF2E5E4A); pArt.setOutlineAmbientShadowColor(0x55000000); }
    LinearLayout.LayoutParams al = lp(dp(300), dp(300));
    al.gravity = Gravity.CENTER_HORIZONTAL;
    pc.addView(pArt, al);
    pc.addView(space(.7f));

    LinearLayout tr = new LinearLayout(this);
    tr.setGravity(Gravity.CENTER_VERTICAL);
    LinearLayout tc = new LinearLayout(this);
    tc.setOrientation(LinearLayout.VERTICAL);
    pT = Ui.tv(this, "", 22, Ui.INK, true);
    pT.setSingleLine(); pT.setEllipsize(TextUtils.TruncateAt.END);
    pA = Ui.tv(this, "", 15, Ui.SUB, false);
    pA.setSingleLine(); pA.setEllipsize(TextUtils.TruncateAt.END);
    pA.setPadding(0, dp(4), 0, 0);
    tc.addView(pT); tc.addView(pA);
    pFav = icon(Ui.HEART, false, 9, Ui.SUB);
    pFav.setOnClickListener(v -> { if (cur != null) { store.toggleFav(cur); favUi(); } });
    Ui.Icon more = icon(Ui.MORE, true, 9, Ui.INK);
    more.setOnClickListener(v -> menu());
    tr.addView(tc, lp(0, Ui.WRAP, 1));
    tr.addView(pFav, lp(dp(42), dp(42)));
    tr.addView(more, lp(dp(42), dp(42)));
    pc.addView(tr, lp(Ui.MATCH, Ui.WRAP));

    pLy = Ui.tv(this, "", 15, 0xFF8A948E, true);
    pLy.setSingleLine(); pLy.setEllipsize(TextUtils.TruncateAt.END);
    pLy.setMinHeight(dp(24));
    pLy.setPadding(0, dp(10), 0, 0);
    pc.addView(pLy, lp(Ui.MATCH, Ui.WRAP));
    pc.addView(space(.5f));

    seek = new Ui.Slider(this);
    seek.setListener(new Ui.Slider.L() {
      @Override public void onChange(float v, boolean user) { tNow.setText(fmt((long) (v * Math.max(0, player.getDuration())))); }
      @Override public void onStop(float v) { long du = player.getDuration(); if (du > 0) player.seekTo((long) (v * du)); }
    });
    LinearLayout.LayoutParams sl = lp(Ui.MATCH, dp(32));
    sl.setMargins(-dp(10), 0, -dp(10), 0);
    pc.addView(seek, sl);
    LinearLayout tm = new LinearLayout(this);
    tNow = Ui.tv(this, "0:00", 12, Ui.SUB, false);
    tDur = Ui.tv(this, "0:00", 12, Ui.SUB, false);
    tDur.setGravity(Gravity.END);
    tm.addView(tNow, lp(0, Ui.WRAP, 1));
    tm.addView(tDur, lp(0, Ui.WRAP, 1));
    pc.addView(tm, lp(Ui.MATCH, Ui.WRAP));
    pc.addView(space(.6f));

    LinearLayout ct = new LinearLayout(this);
    ct.setGravity(Gravity.CENTER);
    Ui.Icon prev = icon(Ui.PREV, true, 12, Ui.INK);
    prev.setOnClickListener(v -> player.seekToPrevious());
    Ui.Icon next = icon(Ui.NEXT, true, 12, Ui.INK);
    next.setOnClickListener(v -> player.seekToNext());
    playBtn = new FrameLayout(this);
    GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, new int[]{0xFFD2F0E2, 0xFF93D3B7});
    g.setShape(GradientDrawable.OVAL);
    g.setStroke(dp(1.5f), 0xCCFFFFFF);
    playBtn.setBackground(g);
    playBtn.setElevation(dp(10));
    if (Build.VERSION.SDK_INT >= 28) playBtn.setOutlineSpotShadowColor(Ui.EGG_D);
    pPlayIc = new Ui.Icon(this, Ui.PLAY, true);
    pPlayIc.setColor(Ui.ACT);
    playBtn.addView(pPlayIc, new FrameLayout.LayoutParams(dp(34), dp(34), Gravity.CENTER));
    playBtn.setOnClickListener(v -> togglePlay());
    Ui.press(playBtn);
    ct.addView(prev, lp(dp(56), dp(56)));
    LinearLayout.LayoutParams pl = lp(dp(72), dp(72));
    pl.setMargins(dp(22), 0, dp(22), 0);
    ct.addView(playBtn, pl);
    ct.addView(next, lp(dp(56), dp(56)));
    pc.addView(ct, lp(Ui.MATCH, dp(76)));
    pc.addView(space(.6f));

    LinearLayout vr = new LinearLayout(this);
    vr.setGravity(Gravity.CENTER_VERTICAL);
    Ui.Icon vd = new Ui.Icon(this, Ui.VOL_D, false);
    vd.setColor(Ui.SUB);
    Ui.Icon vu = new Ui.Icon(this, Ui.VOL_U, false);
    vu.setColor(Ui.SUB);
    vol = new Ui.Slider(this);
    vol.setListener(new Ui.Slider.L() {
      @Override public void onChange(float v, boolean user) {
        if (user) { int mx = audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC); audio.setStreamVolume(AudioManager.STREAM_MUSIC, Math.round(v * mx), 0); }
      }
      @Override public void onStop(float v) { }
    });
    vr.addView(vd, lp(dp(22), dp(22)));
    vr.addView(vol, lp(0, dp(32), 1));
    vr.addView(vu, lp(dp(22), dp(22)));
    pc.addView(vr, lp(Ui.MATCH, dp(34)));
    pc.addView(space(.6f));

    LinearLayout bt = new LinearLayout(this);
    bt.setGravity(Gravity.CENTER_VERTICAL);
    bLy = icon(Ui.LYR, false, 10, Ui.SUB);
    bLy.setOnClickListener(v -> openPanel("lyrics"));
    bQ = icon(Ui.QUEUE, false, 10, Ui.SUB);
    bQ.setOnClickListener(v -> openPanel("queue"));
    bRep = icon(Ui.REP, false, 10, Ui.SUB);
    bRep.setOnClickListener(v -> player.setRepeatMode(player.getRepeatMode() == Player.REPEAT_MODE_OFF ? Player.REPEAT_MODE_ALL : player.getRepeatMode() == Player.REPEAT_MODE_ALL ? Player.REPEAT_MODE_ONE : Player.REPEAT_MODE_OFF));
    bShuf = icon(Ui.SHUF, false, 10, Ui.SUB);
    bShuf.setOnClickListener(v -> player.setShuffleModeEnabled(!player.getShuffleModeEnabled()));
    for (Ui.Icon i : new Ui.Icon[]{bLy, bQ, bRep, bShuf}) {
      FrameLayout f = new FrameLayout(this);
      f.addView(i, new FrameLayout.LayoutParams(dp(44), dp(44), Gravity.CENTER));
      bt.addView(f, lp(0, dp(44), 1));
    }
    pc.addView(bt, lp(Ui.MATCH, dp(44)));
    return d;
  }

  private void layoutPlayer() {
    if (pc == null) return;
    pc.setPadding(dp(28), insetT + dp(6), dp(28), Math.max(insetB, dp(12)) + dp(10));
    int fixed = dp(44 + 52 + 36 + 54 + 76 + 34 + 44 + 90);
    int avail = sh - insetT - Math.max(insetB, dp(12)) - dp(16) - fixed;
    int art = Math.max(dp(170), Math.min(sw - dp(56), avail));
    LinearLayout.LayoutParams l = (LinearLayout.LayoutParams) pArt.getLayoutParams();
    l.width = art; l.height = art;
    pArt.setLayoutParams(l);
  }

  private void openPlayer() {
    if (cur == null) return;
    pv.setVisibility(View.VISIBLE);
    pv.setTranslationY(sh);
    pv.animate().translationY(0).setDuration(380).setInterpolator(new DecelerateInterpolator(2f)).start();
    nav.animate().alpha(0).setDuration(200).start();
    mini.animate().alpha(0).setDuration(200).start();
  }

  private void closePlayer() {
    if (panelOpen) closePanel();
    pv.animate().translationY(sh).setDuration(300).withEndAction(() -> pv.setVisibility(View.GONE)).start();
    nav.animate().alpha(1).setDuration(260).start();
    mini.animate().alpha(1).setDuration(260).start();
    refreshGlass();
  }

  /* ================= panel lirik / antrean ================= */

  private void buildPanel() {
    panel = new FrameLayout(this);
    panelBg = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, new int[]{bgTop, bgBot});
    panel.setBackground(panelBg);
    LinearLayout l = new LinearLayout(this);
    l.setOrientation(LinearLayout.VERTICAL);
    LinearLayout hd = new LinearLayout(this);
    hd.setGravity(Gravity.CENTER_VERTICAL);
    Ui.Icon down = icon(Ui.DOWN, false, 10, Ui.INK);
    down.setOnClickListener(v -> closePanel());
    hd.addView(down, lp(dp(44), dp(44)));
    TextView t = Ui.tv(this, "", 17, Ui.INK, true);
    t.setTag("pt");
    hd.addView(t);
    l.addView(hd, lp(Ui.MATCH, dp(48)));
    panelScroll = new ScrollView(this);
    panelScroll.setVerticalScrollBarEnabled(false);
    panelBody = new LinearLayout(this);
    panelBody.setOrientation(LinearLayout.VERTICAL);
    panelScroll.addView(panelBody, new FrameLayout.LayoutParams(Ui.MATCH, Ui.WRAP));
    l.addView(panelScroll, lp(Ui.MATCH, 0, 1));
    panel.addView(l, new FrameLayout.LayoutParams(Ui.MATCH, Ui.MATCH));
  }

  private void openPanel(String kind) {
    panelKind = kind;
    panelOpen = true;
    ((TextView) panel.findViewWithTag("pt")).setText(kind.equals("lyrics") ? "Lirik" : "Antrean");
    panel.setVisibility(View.VISIBLE);
    panel.setTranslationY(sh);
    panel.animate().translationY(0).setDuration(320).setInterpolator(new DecelerateInterpolator(2f)).start();
    renderPanel();
  }

  private void closePanel() {
    panelOpen = false;
    panel.animate().translationY(sh).setDuration(260).withEndAction(() -> panel.setVisibility(View.GONE)).start();
  }

  private void renderPanel() {
    if (!panelOpen) return;
    panelBody.removeAllViews();
    lyViews.clear();
    lyrIdx = -2;
    if (panelKind.equals("lyrics")) {
      if (lyr == null) { panelBody.addView(info("Memuat lirik…")); return; }
      if (lyr.isEmpty()) { panelBody.addView(info("Lirik tidak ditemukan")); return; }
      for (YT.Line l : lyr) {
        TextView t = Ui.tv(this, l.s, 24, Ui.INK, true);
        t.setPadding(dp(4), dp(9), dp(4), dp(9));
        t.setAlpha(l.t < 0 ? 1f : .3f);
        panelBody.addView(t);
        lyViews.add(t);
      }
    } else {
      for (int i = 0; i < queue.size(); i++) {
        final int idx = i;
        Song s = queue.get(i);
        LinearLayout r = new LinearLayout(this);
        r.setGravity(Gravity.CENTER_VERTICAL);
        r.setPadding(0, dp(7), 0, dp(7));
        r.addView(cover(s.art, 12), lp(dp(46), dp(46)));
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
  }

  /* ================= menu & sheet ================= */

  private void menu() {
    if (cur == null) return;
    final Song s = cur;
    List<String> labels = new ArrayList<>();
    List<Runnable> acts = new ArrayList<>();
    labels.add(dls.contains(s.id()) ? "Sudah diunduh" : "Unduh"); acts.add(() -> download(s));
    labels.add("Bagikan"); acts.add(() -> startActivity(Intent.createChooser(new Intent(Intent.ACTION_SEND).setType("text/plain")
        .putExtra(Intent.EXTRA_TEXT, s.title + " - " + s.artistClean() + "\n" + s.url), null)));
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
    Dialog d = new Dialog(this, android.R.style.Theme_DeviceDefault_Light_Dialog_NoActionBar);
    LinearLayout l = new LinearLayout(this);
    l.setOrientation(LinearLayout.VERTICAL);
    float r = dp(26);
    GradientDrawable bg = new GradientDrawable();
    bg.setColor(0xFAFFFFFF);
    bg.setCornerRadii(new float[]{r, r, r, r, 0, 0, 0, 0});
    l.setBackground(bg);
    l.setPadding(dp(24), dp(22), dp(24), Math.max(insetB, dp(12)) + dp(10));
    TextView t = Ui.tv(this, title, 17, Ui.INK, true);
    t.setSingleLine(); t.setEllipsize(TextUtils.TruncateAt.END);
    l.addView(t);
    if (note != null) { TextView n = Ui.tv(this, note, 12.5f, Ui.SUB, false); n.setPadding(0, dp(4), 0, 0); l.addView(n); }
    View gap = new View(this);
    l.addView(gap, lp(1, dp(8)));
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
      w.setDimAmount(.35f);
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
    Song s = null;
    for (Song q : queue) if (q.url.equals(m.mediaId)) { s = q; break; }
    if (s == null) s = new Song(m.mediaId, String.valueOf(m.mediaMetadata.title), String.valueOf(m.mediaMetadata.artist), String.valueOf(m.mediaMetadata.artworkUri));
    onSong(s);
  }

  private void onSong(final Song s) {
    cur = s;
    store.hist(s);
    mini.setVisibility(View.VISIBLE);
    img(mImg, s.art);
    img(pArt, s.art);
    mT.setText(s.title); mA.setText(s.artistClean());
    pT.setText(s.title); pA.setText(s.artistClean());
    pLy.setText(""); lyrKey = ""; lastBuf = false;
    favUi();
    lyr = null;
    renderPanel();
    YT.POOL.execute(() -> {
      List<YT.Line> l;
      try { l = YT.lyrics(s); } catch (Exception e) { l = new ArrayList<>(); }
      final List<YT.Line> fl = l;
      runOnUiThread(() -> { if (cur != null && cur.url.equals(s.url)) { lyr = fl; renderPanel(); } });
    });
    Glide.with(getApplicationContext()).asBitmap().load(s.art).override(160, 160).into(new CustomTarget<Bitmap>() {
      @Override public void onResourceReady(Bitmap b, Transition<? super Bitmap> t) {
        Palette.from(b).generate(p -> {
          if (p == null) return;
          int c = p.getVibrantColor(p.getDominantColor(p.getMutedColor(Ui.EGG)));
          applyCover(c);
        });
      }
      @Override public void onLoadCleared(Drawable d) { }
    });
    int i = queue.indexOf(s);
    if (i >= 0) for (int k = i + 1; k < Math.min(queue.size(), i + 3); k++) if (!queue.get(k).offline(this)) YT.prefetch(queue.get(k).url);
    refreshGlass();
  }

  private void applyCover(int c) {
    final int top = ColorUtils.blendARGB(c, Color.WHITE, .62f), bot = ColorUtils.blendARGB(c, Color.WHITE, .90f);
    final int f0 = bgTop, f1 = bgBot;
    ValueAnimator va = ValueAnimator.ofFloat(0f, 1f);
    va.setDuration(600);
    va.addUpdateListener(a -> {
      float t = a.getAnimatedFraction();
      bgTop = ColorUtils.blendARGB(f0, top, t);
      bgBot = ColorUtils.blendARGB(f1, bot, t);
      pbg.setColors(new int[]{bgTop, bgBot});
      panelBg.setColors(new int[]{bgTop, bgBot});
    });
    va.start();
  }

  private void favUi() {
    if (cur == null) return;
    boolean f = store.fav(cur);
    pFav.set(Ui.HEART, f); pFav.setColor(f ? Ui.EGG_D : Ui.SUB);
    mFav.set(Ui.HEART, f); mFav.setColor(f ? Ui.EGG_D : Ui.SUB);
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
    if (buf != lastBuf) { lastBuf = buf; String a = buf ? "Memuat…" : cur.artistClean(); mA.setText(a); pA.setText(a); }
    long pos = player.getCurrentPosition(), du = Math.max(0, player.getDuration());
    float fr = du > 0 ? Math.min(1f, (float) pos / du) : 0f;
    ViewGroup.LayoutParams pl = mProg.getLayoutParams();
    int w = (int) ((mini.getWidth()) * fr);
    if (pl.width != w) { pl.width = w; mProg.setLayoutParams(pl); }
    if (pv.getVisibility() == View.VISIBLE) {
      seek.setValue(fr);
      if (!seek.dragging()) tNow.setText(fmt(pos));
      tDur.setText(fmt(du));
      int mx = Math.max(1, audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC));
      vol.setValue(audio.getStreamVolume(AudioManager.STREAM_MUSIC) / (float) mx);
      int rm = player.getRepeatMode();
      bRep.set(rm == Player.REPEAT_MODE_ONE ? Ui.REP1 : Ui.REP, false);
      bRep.setColor(rm == Player.REPEAT_MODE_OFF ? Ui.SUB : Ui.EGG_D);
      bShuf.setColor(player.getShuffleModeEnabled() ? Ui.EGG_D : Ui.SUB);
      inlineLyric(pos);
    }
    if (panelOpen && panelKind.equals("lyrics")) highlightPanel(pos);
  }

  private int activeLine(long pos) {
    if (lyr == null || lyr.isEmpty() || lyr.get(0).t < 0) return -1;
    int a = -1;
    for (int i = 0; i < lyr.size(); i++) { if (lyr.get(i).t <= pos) a = i; else break; }
    return a;
  }

  private void inlineLyric(long pos) {
    int a = activeLine(pos);
    if (a < 0) { if (!lyrKey.equals("x")) { lyrKey = "x"; pLy.setText(""); } return; }
    long t0 = lyr.get(a).t, t1 = a + 1 < lyr.size() ? lyr.get(a + 1).t : t0 + 4000;
    String[] w = lyr.get(a).s.split(" ");
    float f = Math.min(1f, (pos - t0) / (float) Math.max(600, Math.min(t1 - t0, 6000)));
    int n = Math.min(w.length, (int) Math.ceil(f * w.length * 1.1f));
    String key = a + ":" + n;
    if (key.equals(lyrKey)) return;
    lyrKey = key;
    String full = lyr.get(a).s;
    int split = 0;
    for (int i = 0; i < n; i++) split += w[i].length() + (i < w.length - 1 ? 1 : 0);
    split = Math.min(split, full.length());
    SpannableString sp = new SpannableString(full);
    sp.setSpan(new ForegroundColorSpan(Ui.INK), 0, split, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
    pLy.setText(sp);
  }

  private void highlightPanel(long pos) {
    int a = activeLine(pos);
    if (a == lyrIdx || lyViews.isEmpty()) return;
    lyrIdx = a;
    for (int i = 0; i < lyViews.size(); i++) lyViews.get(i).animate().alpha(i == a ? 1f : .3f).setDuration(200).start();
    if (a >= 0) {
      TextView t = lyViews.get(a);
      panelScroll.smoothScrollTo(0, Math.max(0, t.getTop() - panelScroll.getHeight() / 2 + t.getHeight() / 2));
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
