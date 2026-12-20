package id.khavayz;

import android.content.Context;
import android.content.SharedPreferences;
import android.media.audiofx.Equalizer;
import android.media.audiofx.LoudnessEnhancer;

/** Equalizer dan penyeimbang volume (menaikkan lagu yang pelan) pada sesi audio pemutar. */
public final class Fx {
  private Fx() {}
  private static Equalizer eq;
  private static LoudnessEnhancer le;
  private static SharedPreferences sp;

  public static void init(Context c, int sid) {
    sp = c.getSharedPreferences("khavayz", 0);
    try {
      eq = new Equalizer(0, sid);
      String[] lv = sp.getString("eq_lv", "").split(",");
      for (short i = 0; i < eq.getNumberOfBands() && i < lv.length; i++) {
        try { eq.setBandLevel(i, Short.parseShort(lv[i].trim())); } catch (Exception ignored) { }
      }
      eq.setEnabled(sp.getBoolean("eq_on", false));
    } catch (Throwable t) { eq = null; }
    try {
      le = new LoudnessEnhancer(sid);
      le.setTargetGain(650);
      le.setEnabled(sp.getBoolean("norm", false));
    } catch (Throwable t) { le = null; }
  }

  public static boolean eqOk() { return eq != null; }
  public static boolean loudOk() { return le != null; }
  public static boolean eqOn() { return sp != null && sp.getBoolean("eq_on", false); }
  public static boolean normOn() { return sp != null && sp.getBoolean("norm", false); }

  public static void setEqOn(boolean on) {
    if (eq != null) { try { eq.setEnabled(on); } catch (Throwable ignored) { } }
    if (sp != null) sp.edit().putBoolean("eq_on", on).apply();
  }

  public static void setNorm(boolean on) {
    if (le != null) { try { le.setEnabled(on); } catch (Throwable ignored) { } }
    if (sp != null) sp.edit().putBoolean("norm", on).apply();
  }

  public static int bands() { return eq == null ? 0 : eq.getNumberOfBands(); }
  public static int minLevel() { return eq.getBandLevelRange()[0]; }
  public static int maxLevel() { return eq.getBandLevelRange()[1]; }
  public static int centerHz(int b) { return eq.getCenterFreq((short) b) / 1000; }
  public static int level(int b) { return eq.getBandLevel((short) b); }

  public static void setLevel(int b, int mB) {
    try { eq.setBandLevel((short) b, (short) mB); } catch (Throwable ignored) { }
    save();
  }

  public static String[] presets() {
    if (eq == null) return new String[0];
    String[] p = new String[eq.getNumberOfPresets()];
    for (short i = 0; i < p.length; i++) p[i] = eq.getPresetName(i);
    return p;
  }

  public static void usePreset(int p) {
    try { eq.usePreset((short) p); } catch (Throwable ignored) { }
    save();
  }

  private static void save() {
    if (eq == null || sp == null) return;
    StringBuilder sb = new StringBuilder();
    for (short i = 0; i < eq.getNumberOfBands(); i++) { if (i > 0) sb.append(','); sb.append(eq.getBandLevel(i)); }
    sp.edit().putString("eq_lv", sb.toString()).apply();
  }
}
