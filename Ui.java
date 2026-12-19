package id.khavayz;

import android.animation.ValueAnimator;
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
import android.graphics.RuntimeShader;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewOutlineProvider;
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
  public static final int BG = 0xFF000000, CARD = 0xFF1C1C1E, CARD2 = 0xFF2C2C2E;
  public static final int INK = 0xFFFFFFFF, SUB = 0xFF9B9CA2;
  public static final int EGG = 0xFFA6DBC2, ACT = 0xFFA6DBC2;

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

    public Slider(Context c) { super(c); }
    public void setListener(L l) { this.l = l; }
    public boolean dragging() { return drag; }
    public void setValue(float x) { if (!drag) { v = Math.max(0, Math.min(1, x)); invalidate(); } }

    @Override protected void onDraw(Canvas c) {
      float cy = getHeight() / 2f, h = dp(drag ? 9 : 5), r = h / 2f, x1 = getWidth();
      p.setStyle(Paint.Style.FILL);
      p.setColor(0x4DFFFFFF);
      c.drawRoundRect(0, cy - r, x1, cy + r, r, r, p);
      p.setColor(0xF0FFFFFF);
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
   * Liquid glass: isi `source` di belakang diburamkan ringan lalu dibiaskan lewat shader AGSL
   * (bevel cembung, aberasi kromatik, fresnel, kilau tepi) — meniru parameter pustaka LiquidGlass.
   */
  public static class Glass extends FrameLayout {
    public View source;
    public int tint = 0x33FFFFFF, rim = 0xFFFFFFFF;
    public float blur = 4f, refr = 0.69f, chroma = 0.05f, edge = 0.28f, fresnel = 0.5f, spec = 0.35f;
    private final float r;
    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG), stroke = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rc = new RectF();
    private RenderNode node;
    private boolean dirty = true;
    private int lastRim;

    private static final String AGSL =
        "uniform shader content;\n"
        + "uniform float2 size;\n"
        + "uniform float radius;\n"
        + "uniform float bevel;\n"
        + "uniform float refr;\n"
        + "uniform float chroma;\n"
        + "uniform float edge;\n"
        + "uniform float fres;\n"
        + "uniform float spec;\n"
        + "uniform float sat;\n"
        + "float sdf(float2 p, float2 hb, float r) {\n"
        + "  float2 q = abs(p) - hb + float2(r);\n"
        + "  return min(max(q.x, q.y), 0.0) + length(max(q, float2(0.0))) - r;\n"
        + "}\n"
        + "half4 main(float2 fc) {\n"
        + "  float2 hb = size * 0.5;\n"
        + "  float2 p = fc - hb;\n"
        + "  float d = sdf(p, hb, radius);\n"
        + "  float2 g = float2(sdf(p + float2(1.0, 0.0), hb, radius) - sdf(p - float2(1.0, 0.0), hb, radius),\n"
        + "                    sdf(p + float2(0.0, 1.0), hb, radius) - sdf(p - float2(0.0, 1.0), hb, radius));\n"
        + "  float2 n = g / max(length(g), 0.0001);\n"
        + "  float depth = clamp(-d / bevel, 0.0, 1.0);\n"
        + "  float k = 1.0 - depth;\n"
        + "  float amt = refr * bevel * 0.6 * k * k;\n"
        + "  float2 off = -n * amt;\n"
        + "  float2 lo = float2(0.5);\n"
        + "  float2 hi = size - float2(0.5);\n"
        + "  half4 cr = content.eval(clamp(fc + off * (1.0 + chroma * 6.0), lo, hi));\n"
        + "  half4 cg = content.eval(clamp(fc + off, lo, hi));\n"
        + "  half4 cb = content.eval(clamp(fc + off * (1.0 - chroma * 6.0), lo, hi));\n"
        + "  float3 col = float3(cr.r, cg.g, cb.b);\n"
        + "  float lum = dot(col, float3(0.299, 0.587, 0.114));\n"
        + "  col = mix(float3(lum), col, sat);\n"
        + "  float rimk = pow(k, 5.0);\n"
        + "  float2 L = normalize(float2(-0.55, -0.75));\n"
        + "  float s1 = max(dot(n, L), 0.0);\n"
        + "  float s2 = max(dot(n, -L), 0.0);\n"
        + "  col += float3(rimk * edge);\n"
        + "  col += float3(pow(s1, 4.0) * rimk * spec * 1.6 + pow(s2, 4.0) * rimk * spec * 0.7);\n"
        + "  col += float3(fres * pow(k, 3.0) * 0.10);\n"
        + "  return half4(half3(clamp(col, 0.0, 1.0)), 1.0);\n"
        + "}\n";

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
      stroke.setStrokeWidth(dp(1.3f));
    }

    @Override protected void onSizeChanged(int w, int h, int ow, int oh) {
      super.onSizeChanged(w, h, ow, oh);
      dirty = true;
      lastRim = 0;
      invalidateOutline();
    }

    private void updateRim() {
      if (lastRim == rim) return;
      lastRim = rim;
      int low = (rim & 0x00FFFFFF) | 0x40000000;
      stroke.setShader(new LinearGradient(0, 0, getWidth() * 0.6f, getHeight(), rim, low, Shader.TileMode.CLAMP));
    }

    @Override protected void onDraw(Canvas c) {
      int w = getWidth(), h = getHeight();
      rc.set(0, 0, w, h);
      if (Build.VERSION.SDK_INT >= 31 && source != null && c.isHardwareAccelerated()) {
        blur(c, w, h);
      } else {
        fill.setColor(0xF0202022);
        c.drawRoundRect(rc, r, r, fill);
      }
      fill.setColor(tint);
      c.drawRoundRect(rc, r, r, fill);
      updateRim();
      float s = stroke.getStrokeWidth() / 2f;
      rc.inset(s, s);
      c.drawRoundRect(rc, r - s, r - s, stroke);
    }

    private RenderEffect effect(int w, int h) {
      RenderEffect b = RenderEffect.createBlurEffect(dp(blur), dp(blur), Shader.TileMode.CLAMP);
      if (Build.VERSION.SDK_INT >= 33) {
        try {
          RuntimeShader rs = new RuntimeShader(AGSL);
          float m = Math.min(w, h) / 2f;
          rs.setFloatUniform("size", (float) w, (float) h);
          rs.setFloatUniform("radius", Math.min(r, m));
          rs.setFloatUniform("bevel", Math.min(dp(18), m));
          rs.setFloatUniform("refr", refr);
          rs.setFloatUniform("chroma", chroma);
          rs.setFloatUniform("edge", edge);
          rs.setFloatUniform("fres", fresnel);
          rs.setFloatUniform("spec", spec);
          rs.setFloatUniform("sat", 1.3f);
          return RenderEffect.createChainEffect(RenderEffect.createRuntimeShaderEffect(rs, "content"), b);
        } catch (Throwable ignored) { }
      }
      return b;
    }

    private void blur(Canvas c, int w, int h) {
      if (node == null) node = new RenderNode("glass");
      if (dirty) { node.setRenderEffect(effect(w, h)); dirty = false; }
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

  /**
   * Bar bawah ala iOS 26: lingkaran Beranda + pil menu lain, masing-masing kaca cair.
   * Penanda hijau telur asin berpindah dengan efek cair (meregang lalu memantul).
   */
  public static class Nav extends FrameLayout {
    public interface OnTab { void tab(int i); }
    public static final int H = 61;
    private final Glass circle, pill;
    private final Icon homeIc;
    private final Icon[] ic = new Icon[3];
    private final TextView[] tx = new TextView[3];
    private final View hi;
    private final OnTab cb;
    private int sel = 0, hiW = 0;
    private float homeT = 1f, hiA = 0f, hiX = 0f;
    private ValueAnimator anim;

    public Nav(Context c, View source, OnTab cb) {
      super(c);
      this.cb = cb;
      setClipChildren(false);
      circle = new Glass(c, source, H / 2f);
      addView(circle, new FrameLayout.LayoutParams(dp(H), dp(H), Gravity.START | Gravity.TOP));
      homeIc = new Icon(c, HOME, true);
      circle.addView(homeIc, new FrameLayout.LayoutParams(dp(28), dp(28), Gravity.CENTER));
      circle.setOnClickListener(v -> select(0, true));
      press(circle);

      pill = new Glass(c, source, H / 2f);
      FrameLayout.LayoutParams pl = new FrameLayout.LayoutParams(MATCH, dp(H), Gravity.TOP | Gravity.END);
      pl.leftMargin = dp(H + 16);
      addView(pill, pl);
      hi = new View(c);
      pill.addView(hi, new FrameLayout.LayoutParams(0, 0));
      LinearLayout row = new LinearLayout(c);
      pill.addView(row, new FrameLayout.LayoutParams(MATCH, MATCH));
      String[] labels = {"Cari", "Pustaka", "Kamu"};
      String[] paths = {SEARCH, NOTE, ME};
      for (int i = 0; i < 3; i++) {
        final int idx = i + 1;
        LinearLayout t = new LinearLayout(c);
        t.setOrientation(LinearLayout.VERTICAL);
        t.setGravity(Gravity.CENTER);
        ic[i] = new Icon(c, paths[i], false);
        ic[i].stroke(2.1f);
        t.addView(ic[i], new LinearLayout.LayoutParams(dp(25), dp(25)));
        tx[i] = tv(c, labels[i], 10, 0xB3FFFFFF, true);
        tx[i].setPadding(0, dp(3), 0, 0);
        t.addView(tx[i], new LinearLayout.LayoutParams(WRAP, WRAP));
        row.addView(t, new LinearLayout.LayoutParams(0, MATCH, 1));
        t.setOnClickListener(v -> select(idx, true));
      }
      GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, new int[]{0x66C3EBD7, 0x4D8FD0B3});
      g.setCornerRadius(dp(H));
      g.setStroke(dp(1.2f), 0x99DDF5E9);
      hi.setBackground(g);
      hi.setAlpha(0f);
      style();
    }

    public void invalidateGlass() { circle.invalidate(); pill.invalidate(); }

    private void style() {
      homeIc.setColor(sel == 0 ? 0xFFEAFFF5 : 0xB3FFFFFF);
      for (int i = 0; i < 3; i++) {
        int col = sel == i + 1 ? 0xFFFFFFFF : 0xB3FFFFFF;
        ic[i].setColor(col);
        tx[i].setTextColor(col);
      }
    }

    public void select(int i, boolean notify) {
      if (i != sel) {
        int old = sel;
        sel = i;
        style();
        move(old);
      }
      if (notify && cb != null) cb.tab(i);
    }

    @Override protected void onLayout(boolean ch, int l, int t, int r, int b) {
      super.onLayout(ch, l, t, r, b);
      int seg = pill.getWidth() / 3;
      if (seg > 0 && seg != hiW) {
        hiW = seg;
        FrameLayout.LayoutParams lp = (FrameLayout.LayoutParams) hi.getLayoutParams();
        lp.width = seg - dp(8);
        lp.height = dp(H - 10);
        lp.leftMargin = dp(4);
        lp.topMargin = dp(5);
        hi.setLayoutParams(lp);
        hiX = Math.max(0, sel - 1) * seg;
        hi.setTranslationX(hiX);
        hiA = sel == 0 ? 0f : 1f;
        hi.setAlpha(hiA);
        applyHome();
      }
    }

    private void applyHome() {
      circle.tint = ColorUtils.blendARGB(0x33FFFFFF, 0x7AA6DBC2, homeT);
      circle.rim = ColorUtils.blendARGB(0xFFFFFFFF, 0xFFBFEAD6, homeT);
      circle.invalidate();
    }

    private void move(int old) {
      if (hiW == 0) return;
      final float fromX = hiX, toX = Math.max(0, sel - 1) * hiW;
      final float fromA = hiA, toA = sel == 0 ? 0f : 1f;
      final float fromH = homeT, toH = sel == 0 ? 1f : 0f;
      final boolean jump = old == 0;
      if (anim != null) anim.cancel();
      anim = ValueAnimator.ofFloat(0f, 1f);
      anim.setDuration(520);
      anim.setInterpolator(new OvershootInterpolator(1.1f));
      anim.addUpdateListener(a -> {
        float t = (Float) a.getAnimatedValue();
        float lin = Math.min(1f, a.getCurrentPlayTime() / 520f);
        float st = (float) Math.sin(Math.PI * lin);
        hiX = jump ? toX : fromX + (toX - fromX) * t;
        hiA = fromA + (toA - fromA) * Math.min(1f, lin * 1.6f);
        homeT = fromH + (toH - fromH) * Math.min(1f, lin * 1.4f);
        hi.setTranslationX(hiX);
        hi.setAlpha(hiA);
        hi.setScaleX(1f + 0.16f * st);
        hi.setScaleY(1f - 0.05f * st);
        applyHome();
        pill.invalidate();
      });
      anim.start();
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
