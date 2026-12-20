package id.khavayz;

import android.animation.ValueAnimator;
import android.animation.ArgbEvaluator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Outline;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.RecordingCanvas;
import android.graphics.RectF;
import android.graphics.RenderEffect;
import android.graphics.RenderNode;
import android.graphics.ColorMatrix;
import android.graphics.ColorMatrixColorFilter;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewOutlineProvider;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.OvershootInterpolator;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.core.graphics.ColorUtils;
import androidx.core.graphics.PathParser;

/** Komponen visual: liquid glass (refraksi AGSL), bar navigasi, ikon, slider, dan latar mesh. */
public final class Ui {
  private Ui() {}

  public static float D = 3f;
  public static int dp(float v) { return Math.round(v * D); }

  public static final int MATCH = -1, WRAP = -2;
  public static boolean DARK = true;
  public static int BG, CARD, CARD2, INK, SUB, ACT, GLASS_TINT, GLASS_RIM, HI, HI_PRESS, HI_RIM;

  /** Atur palet: gelap = hitam pekat, terang = abu sangat muda dengan kartu putih. Tanpa aksen warna. */
  public static void theme(boolean dark) {
    DARK = dark;
    if (dark) {
      BG = 0xFF000000; CARD = 0xFF1C1C1E; CARD2 = 0xFF2C2C2E; INK = 0xFFFFFFFF; SUB = 0xFF9B9CA2;
      GLASS_TINT = 0x40202024; GLASS_RIM = 0x80FFFFFF; HI = 0x33FFFFFF; HI_PRESS = 0x4DFFFFFF; HI_RIM = 0x4DFFFFFF;
    } else {
      BG = 0xFFF2F2F7; CARD = 0xFFFFFFFF; CARD2 = 0xFFE5E5EA; INK = 0xFF111113; SUB = 0xFF6E6E73;
      GLASS_TINT = 0x66FFFFFF; GLASS_RIM = 0xCCFFFFFF; HI = 0x14000000; HI_PRESS = 0x24000000; HI_RIM = 0x1F000000;
    }
    ACT = INK;
  }

  static { theme(true); }

  public static final String HOME_O = "M 4 11 L 12 4 L 20 11 M 6 9.5 V 20 H 10 V 15 H 14 V 20 H 18 V 9.5";
  public static final String EXPLORE = "M 12 3 A 9 9 0 1 0 12 21 A 9 9 0 1 0 12 3 Z M 15.6 8.4 L 13.6 13.6 L 8.4 15.6 L 10.4 10.4 Z";
  public static final String LIB = "M 5 5 V 19 M 10 5 V 19 M 14.5 6 L 19.5 18.5";
  public static final String SKIP = "M 17.5 5 V 19 M 5 5.5 V 18.5 L 14.5 12 Z";
  public static final String HOME = "M 12 3.2 L 3 11 H 5.5 V 20 H 10 V 14.5 H 14 V 20 H 18.5 V 11 H 21 Z";
  public static final String SEARCH = "M 11 4 A 7 7 0 1 0 11 18 A 7 7 0 1 0 11 4 Z M 16 16 L 21 21";
  public static final String NOTE = "M 9 18 V 5 L 20 3 V 16 M 9 18 A 3 3 0 1 1 3 18 A 3 3 0 1 1 9 18 M 20 16 A 3 3 0 1 1 14 16 A 3 3 0 1 1 20 16";
  public static final String ME = "M 12 3.5 A 4 4 0 1 1 12 11.5 A 4 4 0 1 1 12 3.5 Z M 4 21 C 4 16.5 7.5 14.5 12 14.5 C 16.5 14.5 20 16.5 20 21";
  public static final String HEART = "M 12 20.5 C 12 20.5 3.5 15 3.5 8.9 C 3.5 6.4 5.5 4.5 8 4.5 C 9.7 4.5 11.2 5.4 12 6.8 C 12.8 5.4 14.3 4.5 16 4.5 C 18.5 4.5 20.5 6.4 20.5 8.9 C 20.5 15 12 20.5 12 20.5 Z";
  public static final String DOTS = "M 5 12 L 5.01 12 M 12 12 L 12.01 12 M 19 12 L 19.01 12";
  public static final String PLAY = "M 7 4.5 L 20 12 L 7 19.5 Z";
  public static final String PAUSE = "M 6 4 H 10 V 20 H 6 Z M 14 4 H 18 V 20 H 14 Z";
  public static final String REW = "M 11 6 V 18 L 3 12 Z M 21 6 V 18 L 13 12 Z";
  public static final String FF = "M 13 6 V 18 L 21 12 Z M 3 6 V 18 L 11 12 Z";
  public static final String SPK_D = "M 5 9.5 V 14.5 H 8.5 L 13 18.5 V 5.5 L 8.5 9.5 Z";
  public static final String SPK_U = SPK_D + " M 16 9 C 17.4 10.4 17.4 13.6 16 15 M 18.4 6.6 C 21 9.4 21 14.6 18.4 17.4";
  public static final String LYR = "M 4.5 3.5 H 19.5 A 1.5 1.5 0 0 1 21 5 V 14 A 1.5 1.5 0 0 1 19.5 15.5 H 10 L 5.5 20 V 15.5 H 4.5 A 1.5 1.5 0 0 1 3 14 V 5 A 1.5 1.5 0 0 1 4.5 3.5 Z M 9 8 L 9 9.5 M 14 8 L 14 9.5";
  public static final String OUT = "M 7 17 H 4.5 A 1.5 1.5 0 0 1 3 15.5 V 5.5 A 1.5 1.5 0 0 1 4.5 4 H 19.5 A 1.5 1.5 0 0 1 21 5.5 V 15.5 A 1.5 1.5 0 0 1 19.5 17 H 17 M 12 14 L 17 21 H 7 Z";
  public static final String QUEUE = "M 4 6 L 4.01 6 M 4 12 L 4.01 12 M 4 18 L 4.01 18 M 9 6 H 21 M 9 12 H 21 M 9 18 H 21";
  public static final String REP = "M 17 3 L 21 7 L 17 11 M 3 12 V 10 C 3 8.3 4.3 7 6 7 H 21 M 7 21 L 3 17 L 7 13 M 21 12 V 14 C 21 15.7 19.7 17 18 17 H 3";
  public static final String REP1 = REP + " M 11 10.5 L 12.5 9.5 V 15.5";
  public static final String SHUF = "M 16 3 H 21 V 8 M 4 20 L 21 3 M 21 16 V 21 H 16 M 15 15 L 21 21 M 4 4 L 9 9";
  public static final String DOWN = "M 6 9 L 12 15 L 18 9";
  public static final String DL = "M 12 4 V 15 M 7 11 L 12 16 L 17 11 M 5 20 H 19";
  public static final String CHECK = "M 5 13 L 9 17 L 19 7";
  public static final String CLOCK = "M 12 3 A 9 9 0 1 0 12 21 A 9 9 0 1 0 12 3 Z M 12 7 V 12 L 15.5 14";

  public static TextView tv(Context c, String s, float sp, int color, boolean bold) {
    TextView t = new TextView(c);
    t.setText(s);
    t.setTextSize(sp);
    t.setTextColor(color);
    t.setTypeface(Typeface.create(bold ? "sans-serif-medium" : "sans-serif", Typeface.NORMAL));
    t.setIncludeFontPadding(false);
    return t;
  }

  public static GradientDrawable round(int color, float rDp, int strokeColor, float strokeDp) {
    GradientDrawable g = new GradientDrawable();
    g.setColor(color);
    g.setCornerRadius(dp(rDp));
    if (strokeDp > 0) g.setStroke(dp(strokeDp), strokeColor);
    return g;
  }

  public static void clip(View v, float rDp) {
    final float r = dp(rDp);
    v.setOutlineProvider(new ViewOutlineProvider() {
      @Override public void getOutline(View view, Outline o) { o.setRoundRect(0, 0, view.getWidth(), view.getHeight(), r); }
    });
    v.setClipToOutline(true);
  }

  public static void press(final View v) {
    v.setOnTouchListener((view, e) -> {
      switch (e.getActionMasked()) {
        case MotionEvent.ACTION_DOWN: view.animate().scaleX(.92f).scaleY(.92f).setDuration(90).start(); break;
        case MotionEvent.ACTION_UP: case MotionEvent.ACTION_CANCEL: view.animate().scaleX(1f).scaleY(1f).setDuration(200).start(); break;
        default: break;
      }
      return false;
    });
  }

  /** Ikon dari path SVG 24x24. */
  public static class Icon extends View {
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private Path path;
    private boolean fill;
    private int color = INK;
    private float sw = 0;

    public Icon(Context c, String d, boolean fill) { super(c); set(d, fill); }

    public void set(String d, boolean fill) { path = PathParser.createPathFromPathData(d); this.fill = fill; invalidate(); }
    public void setColor(int c) { color = c; invalidate(); }
    public Icon stroke(float s) { sw = s; invalidate(); return this; }

    @Override protected void onDraw(Canvas cv) {
      if (path == null) return;
      float w = getWidth() - getPaddingLeft() - getPaddingRight();
      float h = getHeight() - getPaddingTop() - getPaddingBottom();
      float s = Math.min(w, h) / 24f;
      cv.save();
      cv.translate(getPaddingLeft() + (w - 24 * s) / 2f, getPaddingTop() + (h - 24 * s) / 2f);
      cv.scale(s, s);
      p.setColor(color);
      p.setStrokeJoin(Paint.Join.ROUND);
      p.setStrokeCap(Paint.Cap.ROUND);
      p.setStrokeWidth(sw > 0 ? sw : (fill ? 2.0f : 1.9f));
      p.setStyle(fill ? Paint.Style.FILL_AND_STROKE : Paint.Style.STROKE);
      cv.drawPath(path, p);
      cv.restore();
    }
  }

  /** Slider tipis ala Apple Music: tanpa thumb, menebal saat disentuh. */
  public static class Slider extends View {
    public interface L { void onChange(float v, boolean user); void onStop(float v); }
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private float v;
    private boolean drag;
    private L l;
    private int trackC = 0x4DFFFFFF, fillC = 0xF0FFFFFF;

    public Slider(Context c) { super(c); }
    public void setColors(int track, int fill) { trackC = track; fillC = fill; invalidate(); }
    public void setListener(L l) { this.l = l; }
    public boolean dragging() { return drag; }
    public void setValue(float x) { if (!drag) { v = Math.max(0, Math.min(1, x)); invalidate(); } }

    @Override protected void onDraw(Canvas c) {
      float cy = getHeight() / 2f, h = dp(drag ? 9 : 5), r = h / 2f, x1 = getWidth();
      p.setStyle(Paint.Style.FILL);
      p.setColor(trackC);
      c.drawRoundRect(0, cy - r, x1, cy + r, r, r, p);
      p.setColor(fillC);
      c.drawRoundRect(0, cy - r, Math.max(h, x1 * v), cy + r, r, r, p);
    }

    private void upd(MotionEvent e) {
      v = Math.max(0, Math.min(1, e.getX() / Math.max(1, getWidth())));
      invalidate();
      if (l != null) l.onChange(v, true);
    }

    @Override public boolean onTouchEvent(MotionEvent e) {
      switch (e.getActionMasked()) {
        case MotionEvent.ACTION_DOWN:
          if (getParent() != null) getParent().requestDisallowInterceptTouchEvent(true);
          drag = true; upd(e); return true;
        case MotionEvent.ACTION_MOVE: upd(e); return true;
        case MotionEvent.ACTION_UP: case MotionEvent.ACTION_CANCEL:
          drag = false; invalidate(); if (l != null) l.onStop(v); return true;
        default: return true;
      }
    }
  }

  /**
   * Panel kaca. Dua mode: (1) kaca buram real time — isi `source` di belakangnya diburamkan lalu diberi
   * tint, kilau, dan tepi terang; (2) gradasi solid (opaque) dengan kilau kaca di atasnya.
   */
  public static class Glass extends FrameLayout {
    public int tint = GLASS_TINT, rim = GLASS_RIM;
    public View source;
    public float blur = 0f;
    public boolean gloss = false;
    private final float r;
    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG), stroke = new Paint(Paint.ANTI_ALIAS_FLAG), glow = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rc = new RectF();
    private boolean grad;
    private int g1, g2, f1, f2, t1, t2;
    private LinearGradient gShader, rimShader;
    private int gW, gc1, gc2, rimC;
    private ValueAnimator gAnim;
    private RenderNode node;

    public Glass(Context c, View source, float radiusDp) {
      super(c);
      this.source = source;
      r = dp(radiusDp);
      setWillNotDraw(false);
      setClipToOutline(true);
      setOutlineProvider(new ViewOutlineProvider() {
        @Override public void getOutline(View v, Outline o) { o.setRoundRect(0, 0, v.getWidth(), v.getHeight(), r); }
      });
      stroke.setStyle(Paint.Style.STROKE);
      stroke.setStrokeWidth(dp(1.2f));
    }

    /** Warnanya gradasi kiri-kanan (mengikuti cover lagu); berpindah halus saat lagu berganti. */
    public void setGradient(int a, int b, boolean animate) {
      if (!grad || !animate) {
        grad = true; g1 = a; g2 = b; invalidate();
        return;
      }
      f1 = g1; f2 = g2; t1 = a; t2 = b;
      if (gAnim != null) gAnim.cancel();
      gAnim = ValueAnimator.ofFloat(0f, 1f);
      gAnim.setDuration(600);
      gAnim.addUpdateListener(x -> {
        float f = x.getAnimatedFraction();
        g1 = ColorUtils.blendARGB(f1, t1, f);
        g2 = ColorUtils.blendARGB(f2, t2, f);
        invalidate();
      });
      gAnim.start();
    }

    public void invalidateGlass() { invalidate(); }

    @Override protected void onSizeChanged(int w, int h, int ow, int oh) {
      super.onSizeChanged(w, h, ow, oh);
      node = null;
      glow.setShader(new LinearGradient(0, 0, 0, h * 0.62f, 0x4DFFFFFF, 0x00FFFFFF, Shader.TileMode.CLAMP));
      rimC = 0;
      invalidateOutline();
    }

    @Override protected void onDraw(Canvas c) {
      int w = getWidth(), h = getHeight();
      rc.set(0, 0, w, h);
      if (grad) {
        if (gShader == null || gW != w || gc1 != g1 || gc2 != g2) {
          gShader = new LinearGradient(0, 0, w, 0, g1, g2, Shader.TileMode.CLAMP);
          gW = w; gc1 = g1; gc2 = g2;
        }
        fill.setShader(gShader);
        fill.setColor(0xFFFFFFFF);
        c.drawRoundRect(rc, r, r, fill);
        fill.setShader(null);
      } else {
        if (blur > 0 && source != null && Build.VERSION.SDK_INT >= 31 && c.isHardwareAccelerated()) {
          blurDraw(c, w, h);
        } else if (blur > 0) {
          fill.setColor(DARK ? 0xF01E1E20 : 0xF0F2F2F7);
          c.drawRoundRect(rc, r, r, fill);
        }
        fill.setColor(tint);
        c.drawRoundRect(rc, r, r, fill);
      }
      if (gloss) c.drawRoundRect(rc, r, r, glow);
      if (gloss && rimC != rim) {
        rimC = rim;
        rimShader = new LinearGradient(0, 0, w * 0.5f, h, rim, (rim & 0x00FFFFFF) | 0x33000000, Shader.TileMode.CLAMP);
      }
      stroke.setShader(gloss ? rimShader : null);
      stroke.setColor(rim);
      float s = stroke.getStrokeWidth() / 2f;
      rc.inset(s, s);
      c.drawRoundRect(rc, r - s, r - s, stroke);
    }

    private void blurDraw(Canvas c, int w, int h) {
      if (node == null) {
        node = new RenderNode("glass");
        ColorMatrix cm = new ColorMatrix();
        cm.setSaturation(1.5f);
        RenderEffect sat = RenderEffect.createColorFilterEffect(new ColorMatrixColorFilter(cm));
        RenderEffect bl = RenderEffect.createBlurEffect(dp(blur), dp(blur), Shader.TileMode.CLAMP);
        node.setRenderEffect(RenderEffect.createChainEffect(sat, bl));
      }
      node.setPosition(0, 0, w, h);
      int[] a = new int[2], b = new int[2];
      getLocationInWindow(a);
      source.getLocationInWindow(b);
      RecordingCanvas rec = node.beginRecording(w, h);
      rec.translate(b[0] - a[0], b[1] - a[1]);
      source.draw(rec);
      node.endRecording();
      c.drawRenderNode(node);
    }
  }

  /** Bar 4 tab (ikon + label) dengan "lensa" di tab aktif yang bisa digeser dan membesar saat ditekan. */
  public static class Nav extends Glass {
    public interface OnTab { void tab(int i); }
    public static final int H = 62;
    private static final int N = 4;
    private final Icon[] ic = new Icon[N];
    private final TextView[] tx = new TextView[N];
    private final View hi;
    private final GradientDrawable hiBg;
    private final OnTab cb;
    private int sel = 0;
    private float seg = 0, hiX = 0;
    private ValueAnimator anim;

    public Nav(Context c, View source, OnTab cb) {
      super(c, source, H / 2f);
      blur = 22f;
      gloss = true;
      this.cb = cb;
      hi = new View(c);
      hiBg = new GradientDrawable();
      hiBg.setCornerRadius(dp(H));
      hiBg.setColor(HI);
      hiBg.setStroke(dp(1f), HI_RIM);
      hi.setBackground(hiBg);
      addView(hi, new FrameLayout.LayoutParams(0, 0));
      LinearLayout row = new LinearLayout(c);
      addView(row, new FrameLayout.LayoutParams(MATCH, MATCH));
      String[] paths = {HOME_O, EXPLORE, SEARCH, LIB};
      String[] labels = {"Beranda", "Jelajah", "Cari", "Pustaka"};
      for (int i = 0; i < N; i++) {
        LinearLayout cell = new LinearLayout(c);
        cell.setOrientation(LinearLayout.VERTICAL);
        cell.setGravity(Gravity.CENTER);
        ic[i] = new Icon(c, paths[i], false);
        ic[i].stroke(1.9f);
        cell.addView(ic[i], new LinearLayout.LayoutParams(dp(25), dp(25)));
        tx[i] = tv(c, labels[i], 10.5f, SUB, true);
        tx[i].setPadding(0, dp(3), 0, 0);
        cell.addView(tx[i], new LinearLayout.LayoutParams(WRAP, WRAP));
        row.addView(cell, new LinearLayout.LayoutParams(0, MATCH, 1));
      }
      style();
    }

    private void style() {
      for (int i = 0; i < N; i++) { int col = i == sel ? INK : SUB; ic[i].setColor(col); tx[i].setTextColor(col); }
    }

    private int pad() { return dp(4); }

    @Override protected void onLayout(boolean ch, int l, int t, int r, int b) {
      super.onLayout(ch, l, t, r, b);
      float s = (getWidth() - 2 * pad()) / (float) N;
      if (s > 0 && s != seg) {
        seg = s;
        FrameLayout.LayoutParams lp = (FrameLayout.LayoutParams) hi.getLayoutParams();
        lp.width = (int) seg;
        lp.height = dp(H - 7);
        lp.leftMargin = pad();
        lp.topMargin = dp(3.5f);
        hi.setLayoutParams(lp);
        hiX = Math.max(0, sel) * seg;
        hi.setTranslationX(hiX);
        hi.setAlpha(sel < 0 ? 0f : 1f);
      }
    }

    private int tabAt(float x) { return Math.max(0, Math.min(N - 1, (int) ((x - pad()) / Math.max(1f, seg)))); }

    private void glideTo(float target, int ms, boolean overshoot) {
      if (anim != null) anim.cancel();
      final float from = hiX;
      anim = ValueAnimator.ofFloat(0f, 1f);
      anim.setDuration(ms);
      anim.setInterpolator(overshoot ? new OvershootInterpolator(0.8f) : new DecelerateInterpolator(2f));
      anim.addUpdateListener(a -> { hiX = from + (target - from) * (Float) a.getAnimatedValue(); hi.setTranslationX(hiX); });
      anim.start();
    }

    private void grow(boolean on) {
      hiBg.setColor(on ? HI_PRESS : HI);
      hi.animate().scaleX(on ? 1.18f : 1f).scaleY(on ? 1.1f : 1f).setDuration(220).setInterpolator(new DecelerateInterpolator(2f)).start();
    }

    /** Pilih tab lewat kode; -1 = tidak ada tab yang aktif (mis. halaman Kamu). */
    public void select(int i, boolean notify) {
      sel = i;
      style();
      if (seg > 0) {
        if (i < 0) hi.animate().alpha(0f).setDuration(200).start();
        else { hi.animate().alpha(1f).setDuration(200).start(); glideTo(i * seg, 380, true); }
      }
      if (notify && cb != null && i >= 0) cb.tab(i);
    }

    @Override public boolean onTouchEvent(MotionEvent e) {
      if (seg <= 0) return super.onTouchEvent(e);
      float x = e.getX();
      float follow = Math.max(0, Math.min((N - 1) * seg, x - pad() - seg / 2f));
      switch (e.getActionMasked()) {
        case MotionEvent.ACTION_DOWN:
          if (getParent() != null) getParent().requestDisallowInterceptTouchEvent(true);
          hi.setAlpha(1f);
          grow(true);
          glideTo(follow, 170, false);
          return true;
        case MotionEvent.ACTION_MOVE:
          if (anim != null) anim.cancel();
          hiX = follow;
          hi.setTranslationX(hiX);
          return true;
        case MotionEvent.ACTION_UP: {
          int t = tabAt(x);
          grow(false);
          sel = t;
          style();
          glideTo(sel * seg, 420, true);
          if (cb != null) cb.tab(t);
          return true;
        }
        case MotionEvent.ACTION_CANCEL:
          grow(false);
          glideTo(Math.max(0, sel) * seg, 300, false);
          hi.setAlpha(sel < 0 ? 0f : 1f);
          return true;
        default: return true;
      }
    }
  }

  /**
   * Bar bawah: mini player (pil) di atas bar tab. Saat konten digulir ke bawah berubah menjadi
   * mode ringkas: lingkaran Beranda + mini player dalam satu baris. Tidak ada blur.
   */
  public static class BottomBar extends FrameLayout {
    public static final int NAV_H = Nav.H, MINI_H = 63, MINI_C = 57, GAP = 11, CIRCLE = 57;
    public final Nav nav;
    public final Glass mini, home;
    private View cover;
    private boolean compact, miniShown;
    private float t = 0f, accum = 0f;
    private ValueAnimator anim;

    public BottomBar(Context c, View source, Nav.OnTab cb) {
      super(c);
      setClipChildren(false);
      mini = new Glass(c, null, MINI_H / 2f);
      mini.gloss = true;
      addView(mini, new FrameLayout.LayoutParams(MATCH, dp(MINI_H), Gravity.TOP | Gravity.START));
      nav = new Nav(c, source, cb);
      addView(nav, new FrameLayout.LayoutParams(MATCH, dp(NAV_H), Gravity.BOTTOM));
      home = new Glass(c, source, CIRCLE / 2f);
      home.blur = 22f;
      home.gloss = true;
      Icon hi = new Icon(c, HOME_O, false);
      hi.stroke(1.9f);
      hi.setColor(INK);
      home.addView(hi, new FrameLayout.LayoutParams(dp(26), dp(26), Gravity.CENTER));
      addView(home, new FrameLayout.LayoutParams(dp(CIRCLE), dp(CIRCLE), Gravity.BOTTOM | Gravity.START));
      home.setVisibility(GONE);
      home.setOnClickListener(v -> setCompact(false));
      mini.setVisibility(GONE);
    }

    public void setCover(View v) { cover = v; apply(t); }

    public int totalHeight() { return dp(NAV_H + (miniShown ? GAP + MINI_H : 0)); }

    public void setMiniShown(boolean s) {
      if (s == miniShown) return;
      miniShown = s;
      if (!s) { compact = false; t = 0f; }
      mini.setVisibility(s ? VISIBLE : GONE);
      ViewGroup.LayoutParams lp = getLayoutParams();
      if (lp != null) { lp.height = totalHeight(); setLayoutParams(lp); }
      apply(t);
    }

    public boolean isCompact() { return compact; }

    public void setCompact(boolean c) {
      if (c == compact || (c && !miniShown)) return;
      compact = c;
      if (anim != null) anim.cancel();
      final float from = t, to = c ? 1f : 0f;
      anim = ValueAnimator.ofFloat(0f, 1f);
      anim.setDuration(320);
      anim.setInterpolator(new DecelerateInterpolator(2f));
      anim.addUpdateListener(a -> { t = from + (to - from) * (Float) a.getAnimatedValue(); apply(t); });
      anim.start();
    }

    /** Dipanggil saat konten digulir: gulir ke bawah = ringkas, ke atas = bentang. */
    public void onScroll(int y, int oy) {
      if (!miniShown) return;
      int dy = y - oy;
      if (dy == 0) return;
      if ((dy > 0) != (accum > 0)) accum = dy; else accum += dy;
      if (accum > dp(28)) { setCompact(true); accum = 0; }
      else if (accum < -dp(14) || y <= dp(8)) { setCompact(false); accum = 0; }
    }

    @Override protected void onSizeChanged(int w, int h, int ow, int oh) {
      super.onSizeChanged(w, h, ow, oh);
      apply(t);
    }

    private static float lerp(float a, float b, float f) { return a + (b - a) * f; }

    private void apply(float f) {
      int W = getWidth(), H = getHeight() > 0 ? getHeight() : totalHeight();
      if (W <= 0) return;
      FrameLayout.LayoutParams m = (FrameLayout.LayoutParams) mini.getLayoutParams();
      int ml = Math.round(lerp(0, dp(CIRCLE + 9), f));
      m.leftMargin = ml;
      m.width = W - ml;
      m.height = Math.round(lerp(dp(MINI_H), dp(MINI_C), f));
      m.topMargin = Math.round(lerp(0, H - dp(MINI_C), f));
      mini.setLayoutParams(m);
      if (cover != null && cover.getLayoutParams() != null) {
        ViewGroup.LayoutParams cp = cover.getLayoutParams();
        int cs = dp(lerp(51, 41, f));
        if (cp.width != cs) { cp.width = cs; cp.height = cs; cover.setLayoutParams(cp); }
      }
      nav.setAlpha(1f - f);
      nav.setTranslationY(dp(12) * f);
      nav.setVisibility(f >= 0.98f ? INVISIBLE : VISIBLE);
      home.setAlpha(f);
      home.setVisibility(f <= 0.02f ? GONE : VISIBLE);
    }
  }

  /** Latar mesh gradient dari beberapa warna cover; berubah halus saat lagu berganti. */
  public static class Mesh extends View {
    private int[] cur = {0xFF3A2A44, 0xFF5A3A24, 0xFF5A2438, 0xFF2A2036, 0xFF2A2A24};
    private int[] from, to;
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private ValueAnimator va;

    public Mesh(Context c) { super(c); }

    public void setColors(int[] c) {
      from = cur.clone();
      to = c;
      if (va != null) va.cancel();
      va = ValueAnimator.ofFloat(0f, 1f);
      va.setDuration(700);
      va.addUpdateListener(a -> {
        float t = a.getAnimatedFraction();
        for (int i = 0; i < cur.length; i++) cur[i] = ColorUtils.blendARGB(from[i], to[i], t);
        invalidate();
      });
      va.start();
    }

    private void blob(Canvas c, float x, float y, float r, int col) {
      p.setShader(new RadialGradient(x, y, r, col, col & 0x00FFFFFF, Shader.TileMode.CLAMP));
      c.drawCircle(x, y, r, p);
    }

    @Override protected void onDraw(Canvas c) {
      int w = getWidth(), h = getHeight();
      c.drawColor(ColorUtils.blendARGB(cur[4], Color.BLACK, 0.35f));
      float m = Math.max(w, h);
      blob(c, 0, 0, m * 0.85f, cur[0]);
      blob(c, w, h * 0.05f, m * 0.8f, cur[1]);
      blob(c, w * 0.35f, h * 0.45f, m * 0.7f, cur[2]);
      blob(c, 0, h, m * 0.8f, cur[3]);
      blob(c, w, h * 0.9f, m * 0.75f, cur[4]);
    }
  }

  /** Layar pemutar yang bisa ditutup dengan geser ke bawah (kecuali saat daftar lirik masih bisa digulir naik). */
  public static class DragLayer extends FrameLayout {
    public Runnable dismiss;
    public View guard;
    private float y0, x0, dy;
    private boolean drag;

    public DragLayer(Context c) { super(c); }

    private boolean inGuard(MotionEvent e) {
      if (guard == null || guard.getVisibility() != VISIBLE || guard.getAlpha() < 0.5f) return false;
      int[] loc = new int[2];
      guard.getLocationOnScreen(loc);
      float x = e.getRawX(), y = e.getRawY();
      return x >= loc[0] && x <= loc[0] + guard.getWidth() && y >= loc[1] && y <= loc[1] + guard.getHeight() && guard.canScrollVertically(-1);
    }

    @Override public boolean onInterceptTouchEvent(MotionEvent e) {
      switch (e.getActionMasked()) {
        case MotionEvent.ACTION_DOWN: y0 = e.getRawY(); x0 = e.getRawX(); drag = false; break;
        case MotionEvent.ACTION_MOVE:
          float d = e.getRawY() - y0;
          if (!drag && d > dp(16) && Math.abs(e.getRawX() - x0) < d * 0.7f && !inGuard(e)) drag = true;
          break;
        default: break;
      }
      return drag;
    }

    @Override public boolean onTouchEvent(MotionEvent e) {
      switch (e.getActionMasked()) {
        case MotionEvent.ACTION_DOWN: y0 = e.getRawY(); x0 = e.getRawX(); return true;
        case MotionEvent.ACTION_MOVE:
          dy = Math.max(0, e.getRawY() - y0);
          if (dy > 0) setTranslationY(dy);
          return true;
        case MotionEvent.ACTION_UP: case MotionEvent.ACTION_CANCEL:
          if (dy > dp(140) && dismiss != null) dismiss.run(); else animate().translationY(0).setDuration(220).start();
          dy = 0; drag = false;
          return true;
        default: return true;
      }
    }
  }
}
