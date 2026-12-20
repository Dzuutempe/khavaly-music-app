package id.khavayz;

import android.content.Context;
import android.content.SharedPreferences;
import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;

/** Statistik dengar: total waktu, lagu dan artis teratas (lagu dihitung setelah diputar 30 detik). */
public final class Stats {
  private Stats() {}
  private static SharedPreferences sp;
  private static JSONObject root = new JSONObject();

  public static void init(Context c) {
    sp = c.getSharedPreferences("khavayz", 0);
    try { root = new JSONObject(sp.getString("stats", "{}")); } catch (Exception e) { root = new JSONObject(); }
  }

  public static void addMs(long ms) {
    try { root.put("ms", root.optLong("ms") + ms); } catch (Exception ignored) { }
  }

  public static void played(Song s) {
    try {
      JSONObject songs = root.optJSONObject("songs");
      if (songs == null) { songs = new JSONObject(); root.put("songs", songs); }
      JSONObject e = songs.optJSONObject(s.url);
      if (e == null) e = s.json();
      e.put("c", e.optInt("c") + 1);
      songs.put(s.url, e);
      JSONObject ar = root.optJSONObject("artists");
      if (ar == null) { ar = new JSONObject(); root.put("artists", ar); }
      String a = s.artistClean();
      if (!a.isEmpty()) ar.put(a, ar.optInt(a) + 1);
    } catch (Exception ignored) { }
    save();
  }

  public static void save() { if (sp != null) sp.edit().putString("stats", root.toString()).apply(); }
  public static void reset() { root = new JSONObject(); save(); }
  public static long totalMs() { return root.optLong("ms"); }

  public static List<JSONObject> topSongs(int n) {
    List<JSONObject> l = new ArrayList<>();
    JSONObject songs = root.optJSONObject("songs");
    if (songs != null) { Iterator<String> k = songs.keys(); while (k.hasNext()) l.add(songs.optJSONObject(k.next())); }
    Collections.sort(l, (a, b) -> b.optInt("c") - a.optInt("c"));
    return l.size() > n ? l.subList(0, n) : l;
  }

  public static List<String[]> topArtists(int n) {
    List<String[]> l = new ArrayList<>();
    JSONObject ar = root.optJSONObject("artists");
    if (ar != null) { Iterator<String> k = ar.keys(); while (k.hasNext()) { String a = k.next(); l.add(new String[]{a, "" + ar.optInt(a)}); } }
    Collections.sort(l, (a, b) -> Integer.parseInt(b[1]) - Integer.parseInt(a[1]));
    return l.size() > n ? l.subList(0, n) : l;
  }
}
