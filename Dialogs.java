package id.khavayz;

import android.app.Activity;
import android.app.Dialog;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.CompoundButton;
import android.widget.EditText;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import androidx.media3.common.PlaybackParameters;
import androidx.media3.exoplayer.ExoPlayer;

import java.util.Locale;
import java.util.function.Consumer;

/** Dialog bertema: input nama, pengaturan suara (kecepatan, normalisasi, equalizer), dan baris saklar. */
public final class Dialogs {
  private Dialogs() {}

  private static LinearLayout.LayoutParams lp(int w, int h, float wt) { return new LinearLayout.LayoutParams(w, h, wt); }

  public static Dialog sheet(Activity a, View content, float dim, int insetB) {
    Dialog d = new Dialog(a, android.R.style.Theme_DeviceDefault_Dialog_NoActionBar);
    LinearLayout l = new LinearLayout(a);
    l.setOrientation(LinearLayout.VERTICAL);
    float r = Ui.dp(26);
    GradientDrawable bg = new GradientDrawable();
    // Floating frosted-glass window; the OS blurs the live app content behind it.
    bg.setColor(Ui.DARK ? 0xD91B1B1E : 0xDDF7F7FA);
    bg.setCornerRadius(Ui.dp(28));
    bg.setStroke(Ui.dp(1), Ui.DARK ? 0x35FFFFFF : 0x55FFFFFF);
    l.setBackground(bg);
    l.setPadding(Ui.dp(24), Ui.dp(22), Ui.dp(24), Math.max(insetB, Ui.dp(12)) + Ui.dp(10));
    l.addView(content, new LinearLayout.LayoutParams(Ui.MATCH, Ui.WRAP));
    ScrollView sv = new ScrollView(a);
    sv.setVerticalScrollBarEnabled(false);
    sv.addView(l, new ViewGroup.LayoutParams(Ui.MATCH, Ui.WRAP));
    d.setContentView(sv);
    sv.setAlpha(0f);
    sv.setScaleX(0.94f);
    sv.setScaleY(0.94f);
    Window w = d.getWindow();
    if (w != null) {
      w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
      w.setLayout((int) (a.getResources().getDisplayMetrics().widthPixels * 0.90f), ViewGroup.LayoutParams.WRAP_CONTENT);
      w.setGravity(Gravity.CENTER);
      w.setDimAmount(Math.max(dim, 0.28f));
      w.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
      if (android.os.Build.VERSION.SDK_INT >= 31) {
        w.addFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND);
        WindowManager.LayoutParams attrs = w.getAttributes();
        attrs.setBlurBehindRadius(Ui.dp(34));
        w.setAttributes(attrs);
      }
    }
    d.setOnShowListener(v -> sv.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(260).setInterpolator(new android.view.animation.DecelerateInterpolator(2f)).start());
    return d;
  }

  public static void input(Activity a, String title, String hint, String initial, int insetB, Consumer<String> ok) {
    LinearLayout c = new LinearLayout(a);
    c.setOrientation(LinearLayout.VERTICAL);
    c.addView(Ui.tv(a, title, 17, Ui.INK, true));
    final EditText et = new EditText(a);
    et.setHint(hint);
    et.setHintTextColor(Ui.SUB);
    et.setTextColor(Ui.INK);
    et.setTextSize(16);
    et.setSingleLine();
    et.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
    et.setText(initial);
    et.setSelection(et.getText().length());
    et.setBackground(Ui.round(Ui.CARD2, 14, 0, 0));
    et.setPadding(Ui.dp(16), Ui.dp(13), Ui.dp(16), Ui.dp(13));
    LinearLayout.LayoutParams ep = lp(Ui.MATCH, Ui.WRAP, 0);
    ep.setMargins(0, Ui.dp(14), 0, Ui.dp(14));
    c.addView(et, ep);
    LinearLayout row = new LinearLayout(a);
    final Dialog d = sheet(a, c, 0.5f, insetB);
    TextView no = Ui.tv(a, "Batal", 15, Ui.SUB, true);
    no.setGravity(Gravity.CENTER);
    no.setPadding(0, Ui.dp(12), 0, Ui.dp(12));
    no.setOnClickListener(v -> d.dismiss());
    TextView yes = Ui.tv(a, "Simpan", 15, Ui.INK, true);
    yes.setGravity(Gravity.CENTER);
    yes.setPadding(0, Ui.dp(12), 0, Ui.dp(12));
    yes.setOnClickListener(v -> {
      String t = et.getText().toString().trim();
      if (t.isEmpty()) return;
      d.dismiss();
      ok.accept(t);
    });
    row.addView(no, lp(0, Ui.WRAP, 1));
    row.addView(yes, lp(0, Ui.WRAP, 1));
    c.addView(row);
    Window w = d.getWindow();
    if (w != null) w.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_VISIBLE | WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
    d.show();
  }

  /** Baris saklar (Switch) dengan warna netral sesuai tema. */
  public static View toggle(Activity a, String label, String sub, boolean on, CompoundButton.OnCheckedChangeListener l) {
    LinearLayout r = new LinearLayout(a);
    r.setGravity(Gravity.CENTER_VERTICAL);
    r.setPadding(0, Ui.dp(8), 0, Ui.dp(8));
    LinearLayout t = new LinearLayout(a);
    t.setOrientation(LinearLayout.VERTICAL);
    t.addView(Ui.tv(a, label, 15, Ui.INK, true));
    if (sub != null) {
      TextView s = Ui.tv(a, sub, 12, Ui.SUB, false);
      s.setPadding(0, Ui.dp(2), 0, 0);
      t.addView(s);
    }
    r.addView(t, lp(0, Ui.WRAP, 1));
    Switch sw = new Switch(a);
    int[][] st = {{android.R.attr.state_checked}, {}};
    sw.setThumbTintList(new ColorStateList(st, new int[]{Ui.INK, Ui.SUB}));
    sw.setTrackTintList(new ColorStateList(st, new int[]{(Ui.INK & 0x00FFFFFF) | 0x66000000, (Ui.SUB & 0x00FFFFFF) | 0x44000000}));
    sw.setChecked(on);
    sw.setOnCheckedChangeListener(l);
    r.addView(sw);
    return r;
  }

  private static TextView chip(Activity a, String text, boolean on) {
    TextView t = Ui.tv(a, text, 13, on ? Ui.BG : Ui.INK, true);
    t.setGravity(Gravity.CENTER);
    t.setPadding(Ui.dp(14), Ui.dp(9), Ui.dp(14), Ui.dp(9));
    t.setBackground(Ui.round(on ? Ui.INK : Ui.CARD2, 16, 0, 0));
    return t;
  }

  private static TextView head(Activity a, String s) {
    TextView t = Ui.tv(a, s.toUpperCase(Locale.ROOT), 11, Ui.SUB, true);
    t.setLetterSpacing(0.1f);
    t.setPadding(0, Ui.dp(18), 0, Ui.dp(8));
    return t;
  }

  private static String db(int mB) { return String.format(Locale.US, "%+.0f dB", mB / 100f); }

  /** Pengaturan suara: kecepatan putar, penyeimbang volume, dan equalizer. */
  public static void sound(Activity a, ExoPlayer pl, int insetB) {
    LinearLayout c = new LinearLayout(a);
    c.setOrientation(LinearLayout.VERTICAL);
    c.addView(Ui.tv(a, "Suara", 17, Ui.INK, true));

    c.addView(head(a, "Kecepatan"));
    HorizontalScrollView hs = new HorizontalScrollView(a);
    hs.setHorizontalScrollBarEnabled(false);
    final LinearLayout sr = new LinearLayout(a);
    hs.addView(sr);
    final float[] speeds = {0.75f, 1f, 1.25f, 1.5f, 2f};
    final TextView[] sc = new TextView[speeds.length];
    float curSpeed = pl.getPlaybackParameters().speed;
    for (int i = 0; i < speeds.length; i++) {
      final int idx = i;
      sc[i] = chip(a, String.format(new Locale("id"), "%s×", speeds[i] == (int) speeds[i] ? String.valueOf((int) speeds[i]) : String.valueOf(speeds[i]).replace('.', ',')), Math.abs(speeds[i] - curSpeed) < 0.01f);
      sc[i].setOnClickListener(v -> {
        pl.setPlaybackParameters(new PlaybackParameters(speeds[idx]));
        for (int k = 0; k < sc.length; k++) {
          boolean on = k == idx;
          sc[k].setTextColor(on ? Ui.BG : Ui.INK);
          sc[k].setBackground(Ui.round(on ? Ui.INK : Ui.CARD2, 16, 0, 0));
        }
      });
      LinearLayout.LayoutParams p = lp(Ui.WRAP, Ui.WRAP, 0);
      p.rightMargin = Ui.dp(8);
      sr.addView(sc[i], p);
    }
    c.addView(hs);

    c.addView(head(a, "Volume"));
    if (Fx.loudOk()) {
      c.addView(toggle(a, "Penyeimbang volume", "Menaikkan lagu yang terlalu pelan", Fx.normOn(), (b, on) -> Fx.setNorm(on)));
    } else {
      c.addView(Ui.tv(a, "Tidak didukung di perangkat ini", 13, Ui.SUB, false));
    }

    c.addView(head(a, "Equalizer"));
    if (!Fx.eqOk()) {
      c.addView(Ui.tv(a, "Equalizer tidak didukung di perangkat ini", 13, Ui.SUB, false));
    } else {
      c.addView(toggle(a, "Aktifkan equalizer", null, Fx.eqOn(), (b, on) -> Fx.setEqOn(on)));
      final int n = Fx.bands(), min = Fx.minLevel(), max = Fx.maxLevel();
      final Ui.Slider[] sl = new Ui.Slider[n];
      final TextView[] vals = new TextView[n];
      String[] pr = Fx.presets();
      if (pr.length > 0) {
        HorizontalScrollView ph = new HorizontalScrollView(a);
        ph.setHorizontalScrollBarEnabled(false);
        LinearLayout prow = new LinearLayout(a);
        ph.addView(prow);
        for (int i = 0; i < pr.length; i++) {
          final int idx = i;
          TextView ch = chip(a, pr[i], false);
          ch.setOnClickListener(v -> {
            Fx.usePreset(idx);
            for (int b = 0; b < n; b++) { sl[b].setValue((Fx.level(b) - min) / (float) (max - min)); vals[b].setText(db(Fx.level(b))); }
          });
          LinearLayout.LayoutParams p = lp(Ui.WRAP, Ui.WRAP, 0);
          p.rightMargin = Ui.dp(8);
          prow.addView(ch, p);
        }
        LinearLayout.LayoutParams pp = lp(Ui.MATCH, Ui.WRAP, 0);
        pp.setMargins(0, Ui.dp(4), 0, Ui.dp(8));
        c.addView(ph, pp);
      }
      for (int b = 0; b < n; b++) {
        final int band = b;
        LinearLayout row = new LinearLayout(a);
        row.setGravity(Gravity.CENTER_VERTICAL);
        int hz = Fx.centerHz(b);
        TextView lab = Ui.tv(a, hz >= 1000 ? (hz / 1000) + " kHz" : hz + " Hz", 12.5f, Ui.SUB, false);
        row.addView(lab, lp(Ui.dp(62), Ui.WRAP, 0));
        sl[b] = new Ui.Slider(a);
        sl[b].setColors((Ui.INK & 0x00FFFFFF) | 0x26000000, Ui.INK);
        sl[b].setValue((Fx.level(b) - min) / (float) (max - min));
        vals[b] = Ui.tv(a, db(Fx.level(b)), 12.5f, Ui.INK, true);
        vals[b].setGravity(Gravity.END);
        sl[b].setListener(new Ui.Slider.L() {
          @Override public void onChange(float v, boolean user) {
            int mb = Math.round(min + v * (max - min));
            Fx.setLevel(band, mb);
            vals[band].setText(db(mb));
          }
          @Override public void onStop(float v) { }
        });
        row.addView(sl[b], lp(0, Ui.dp(30), 1));
        row.addView(vals[b], lp(Ui.dp(56), Ui.WRAP, 0));
        c.addView(row, lp(Ui.MATCH, Ui.dp(34), 0));
      }
    }
    sheet(a, c, 0.5f, insetB).show();
  }
}
