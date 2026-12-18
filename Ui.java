package id.khavayz;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorMatrix;
import android.graphics.ColorMatrixColorFilter;
import android.graphics.LinearGradient;
import android.graphics.Outline;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RecordingCanvas;
import android.graphics.RectF;
import android.graphics.RenderEffect;
import android.graphics.RenderNode;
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
import androidx.core.graphics.PathParser;

/** Komponen visual: kaca cair (blur latar), bar navigasi dengan pil hijau, ikon vektor, dan slider. */
public final class Ui {
  private Ui() {}

  public static float D = 3f;
  public static int dp(float v) { return Math.round(v * D); }

  public static final int MATCH = -1, WRAP = -2;
  public static final int BG1 = 0xFFF9FBF9, BG2 = 0xFFE8EFEA;
  public static final int INK = 0xFF15201A, SUB = 0xFF6B766F;
  public static final int EGG = 0xFFA6DBC2, EGG_D = 0xFF2E9A76, ACT = 0xFF1B6B54;

  public static final String HOME = "M 4 11 L 12 4 L 20 11 M 6 9.5 V 20 H 10 V 15 H 14 V 20 H 18 V 9.5";
  public static final String SEARCH = "M 11 4 A 7 7 0 1 0 11 18 A 7 7 0 1 0 11 4 Z M 16 16 L 21 21";
  public static final String NOTE = "M 9 18 V 5 L 20 3 V 16 M 9 18 A 3 3 0 1 1 3 18 A 3 3 0 1 1 9 18 M 20 16 A 3 3 0 1 1 14 16 A 3 3 0 1 1 20 16";
  public static final String ME = "M 12 3.5 A 4 4 0 1 1 12 11.5 A 4 4 0 1 1 12 3.5 Z M 4 21 C 4 16.5 7.5 14.5 12 14.5 C 16.5 14.5 20 16.5 20 21";
  public static final String HEART = "M 12 20.5 C 12 20.5 3.5 15 3.5 8.9 C 3.5 6.4 5.5 4.5 8 4.5 C 9.7 4.5 11.2 5.4 12 6.8 C 12.8 5.4 14.3 4.5 16 4.5 C 18.5 4.5 20.5 6.4 20.5 8.9 C 20.5 15 12 20.5 12 20.5 Z";
  public static final String MORE = "M 12 5 A 1.7 1.7 0 1 0 12 8.4 A 1.7 1.7 0 1 0 12 5 Z M 12 10.3 A 1.7 1.7 0 1 0 12 13.7 A 1.7 1.7 0 1 0 12 10.3 Z M 12 15.6 A 1.7 1.7 0 1 0 12 19 A 1.7 1.7 0 1 0 12 15.6 Z";
  public static final String PLAY = "M 8 5 L 19 12 L 8 19 Z";
  public static final String PAUSE = "M 7 4 H 10 V 20 H 7 Z M 14 4 H 17 V 20 H 14 Z";
  public static final String PREV = "M 6 5 V 19 M 19 5.5 V 18.5 L 9 12 Z";
  public static final String NEXT = "M 18 5 V 19 M 5 5.5 V 18.5 L 15 12 Z";
  public static final String VOL_D = "M 4 9.5 V 14.5 H 8 L 13 19 V 5 L 8 9.5 Z";
  public static final String VOL_U = VOL_D + " M 16 9 C 17.6 10.6 17.6 13.4 16 15 M 18.5 6.5 C 21.2 9.5 21.2 14.5 18.5 17.5";
  public static final String LYR = "M 4 4 H 20 V 16 H 9 L 4 21 Z";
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

  /** Efek tekan halus (mengecil sedikit). */
  public static void press(final View v) {
    v.setOnTouchListener((view, e) -> {
      switch (e.getActionMasked()) {
        case MotionEvent.ACTION_DOWN: view.animate().scaleX(.9f).scaleY(.9f).setDuration(90).start(); break;
        case MotionEvent.ACTION_UP: case MotionEvent.ACTION_CANCEL: view.animate().scaleX(1f).scaleY(1f).setDuration(180).start(); break;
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

    public Icon(Context c, String d, boolean fill) { super(c); set(d, fill); }

    public void set(String d, boolean fill) { path = PathParser.createPathFromPathData(d); this.fill = fill; invalidate(); }
    public void setColor(int c) { color = c; invalidate(); }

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
      p.setStrokeWidth(fill ? 1.5f : 1.9f);
      p.setStyle(fill ? Paint.Style.FILL_AND_STROKE : Paint.Style.STROKE);
      cv.drawPath(path, p);
      cv.restore();
    }
  }

  /** Slider tipis dengan thumb bulat. */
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
      float pad = dp(10), cy = getHeight() / 2f, h = dp(4), r = h / 2f;
      float x0 = pad, x1 = getWidth() - pad, x = x0 + (x1 - x0) * v;
      p.setStyle(Paint.Style.FILL);
      p.setColor(0x24000000);
      c.drawRoundRect(x0, cy - r, x1, cy + r, r, r, p);
      p.setColor(EGG_D);
      c.drawRoundRect(x0, cy - r, x, cy + r, r, r, p);
      float tr = dp(drag ? 9 : 7);
      p.setColor(Color.WHITE);
      c.drawCircle(x, cy, tr, p);
      p.setStyle(Paint.Style.STROKE);
      p.setStrokeWidth(dp(2));
      p.setColor(EGG_D);
      c.drawCircle(x, cy, tr, p);
    }

    private void upd(MotionEvent e) {
      float pad = dp(10);
      v = Math.max(0, Math.min(1, (e.getX() - pad) / Math.max(1, getWidth() - 2 * pad)));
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

  /** Lapisan kaca cair: mengaburkan isi `source` di belakangnya, lalu menambah tint, kilau, dan tepi terang. */
  public static class Glass extends FrameLayout {
    public View source;
    public int tint = 0x59FFFFFF;
    private final float r;
    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG), glow = new Paint(Paint.ANTI_ALIAS_FLAG), stroke = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rc = new RectF();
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

    @Override protected void onSizeChanged(int w, int h, int ow, int oh) {
      super.onSizeChanged(w, h, ow, oh);
      glow.setShader(new LinearGradient(0, 0, 0, h * 0.7f, 0x80FFFFFF, 0x00FFFFFF, Shader.TileMode.CLAMP));
      stroke.setShader(new LinearGradient(0, 0, w * 0.7f, h, 0xFFFFFFFF, 0x66FFFFFF, Shader.TileMode.CLAMP));
      invalidateOutline();
    }

    @Override protected void onDraw(Canvas c) {
      int w = getWidth(), h = getHeight();
      rc.set(0, 0, w, h);
      if (Build.VERSION.SDK_INT >= 31 && source != null && c.isHardwareAccelerated()) {
        blur(c, w, h);
      } else {
        fill.setColor(0xE6FFFFFF);
        c.drawRoundRect(rc, r, r, fill);
      }
      fill.setColor(tint);
      c.drawRoundRect(rc, r, r, fill);
      c.drawRoundRect(rc, r, r, glow);
      float s = stroke.getStrokeWidth() / 2f;
      rc.inset(s, s);
      c.drawRoundRect(rc, r - s, r - s, stroke);
    }

    private void blur(Canvas c, int w, int h) {
      if (node == null) {
        node = new RenderNode("glass");
        ColorMatrix cm = new ColorMatrix();
        cm.setSaturation(1.5f);
        RenderEffect sat = RenderEffect.createColorFilterEffect(new ColorMatrixColorFilter(cm));
        RenderEffect blur = RenderEffect.createBlurEffect(dp(22), dp(22), Shader.TileMode.CLAMP);
        node.setRenderEffect(RenderEffect.createChainEffect(sat, blur));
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

  /** Pil hijau telur asin yang bergerak antar tab. */
  public static class Pill extends View {
    private final Paint f = new Paint(Paint.ANTI_ALIAS_FLAG), g = new Paint(Paint.ANTI_ALIAS_FLAG), s = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rc = new RectF();

    public Pill(Context c) { super(c); s.setStyle(Paint.Style.STROKE); s.setStrokeWidth(dp(1.2f)); }

    @Override protected void onSizeChanged(int w, int h, int ow, int oh) {
      f.setShader(new LinearGradient(0, 0, 0, h, 0xCCC3EBD7, 0xB38FD0B3, Shader.TileMode.CLAMP));
      g.setShader(new LinearGradient(0, 0, 0, h * 0.55f, 0xA0FFFFFF, 0x00FFFFFF, Shader.TileMode.CLAMP));
      s.setShader(new LinearGradient(0, 0, w, h, 0xFFFFFFFF, 0x66FFFFFF, Shader.TileMode.CLAMP));
    }

    @Override protected void onDraw(Canvas c) {
      float r = getHeight() / 2f;
      rc.set(0, 0, getWidth(), getHeight());
      c.drawRoundRect(rc, r, r, f);
      c.drawRoundRect(rc, r, r, g);
      float h = s.getStrokeWidth() / 2f;
      rc.inset(h, h);
      c.drawRoundRect(rc, r - h, r - h, s);
    }
  }

  /** Bar navigasi kaca dengan pil cair yang meregang saat berpindah tab. */
  public static class Nav extends Glass {
    public interface OnTab { void tab(int i); }
    private final Pill pill;
    private final Icon[] ic;
    private final TextView[] tx;
    private final int n;
    private final OnTab cb;
    private int sel = 0;
    private ValueAnimator anim;

    public Nav(Context c, View source, String[] labels, String[] paths, OnTab cb) {
      super(c, source, 33);
      n = labels.length;
      this.cb = cb;
      tint = 0x4DFFFFFF;
      ic = new Icon[n];
      tx = new TextView[n];
      pill = new Pill(c);
      addView(pill, new FrameLayout.LayoutParams(0, 0));
      LinearLayout row = new LinearLayout(c);
      row.setOrientation(LinearLayout.HORIZONTAL);
      addView(row, new FrameLayout.LayoutParams(MATCH, MATCH));
      for (int i = 0; i < n; i++) {
        final int idx = i;
        LinearLayout t = new LinearLayout(c);
        t.setOrientation(LinearLayout.VERTICAL);
        t.setGravity(Gravity.CENTER);
        ic[i] = new Icon(c, paths[i], false);
        t.addView(ic[i], new LinearLayout.LayoutParams(dp(24), dp(24)));
        tx[i] = tv(c, labels[i], 10.5f, SUB, true);
        tx[i].setPadding(0, dp(3), 0, 0);
        t.addView(tx[i], new LinearLayout.LayoutParams(WRAP, WRAP));
        row.addView(t, new LinearLayout.LayoutParams(0, MATCH, 1));
        t.setOnClickListener(v -> select(idx, true));
      }
      style();
    }

    private void style() {
      for (int k = 0; k < n; k++) { int col = k == sel ? ACT : SUB; ic[k].setColor(col); tx[k].setTextColor(col); }
    }

    public void select(int i, boolean notify) {
      if (i != sel) { sel = i; style(); move(); }
      if (notify && cb != null) cb.tab(i);
    }

    @Override protected void onLayout(boolean ch, int l, int t, int r, int b) {
      super.onLayout(ch, l, t, r, b);
      int w = r - l, h = b - t, pad = dp(6), tw = (w - 2 * pad) / n;
      pill.layout(pad, pad, pad + tw, h - pad);
      if (anim == null || !anim.isRunning()) pill.setTranslationX(sel * tw);
    }

    private void move() {
      int w = getWidth(), pad = dp(6);
      if (w == 0) return;
      final int tw = (w - 2 * pad) / n;
      final float s0 = pill.getTranslationX(), s1 = sel * tw;
      if (anim != null) anim.cancel();
      anim = ValueAnimator.ofFloat(0f, 1f);
      anim.setDuration(520);
      anim.setInterpolator(new OvershootInterpolator(1.1f));
      anim.addUpdateListener(a -> {
        float t = (Float) a.getAnimatedValue();
        float lin = Math.min(1f, a.getCurrentPlayTime() / 520f);
        float st = (float) Math.sin(Math.PI * lin);
        pill.setTranslationX(s0 + (s1 - s0) * t);
        pill.setScaleX(1f + 0.18f * st);
        pill.setScaleY(1f - 0.05f * st);
        invalidate();
      });
      anim.start();
    }
  }

  /** Layar pemutar yang bisa ditutup dengan geser ke bawah. */
  public static class DragLayer extends FrameLayout {
    public Runnable dismiss;
    private float y0, x0, dy;
    private boolean drag;

    public DragLayer(Context c) { super(c); }

    @Override public boolean onInterceptTouchEvent(MotionEvent e) {
      switch (e.getActionMasked()) {
        case MotionEvent.ACTION_DOWN: y0 = e.getRawY(); x0 = e.getRawX(); drag = false; break;
        case MotionEvent.ACTION_MOVE:
          float d = e.getRawY() - y0;
          if (!drag && d > dp(16) && Math.abs(e.getRawX() - x0) < d * 0.7f) drag = true;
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
