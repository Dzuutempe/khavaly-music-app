package id.khavayz;

import android.content.SharedPreferences;
import org.json.JSONArray;
import org.json.JSONObject;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/** Cadangkan dan pulihkan semua data aplikasi (favorit, playlist, riwayat, pengaturan, statistik) dalam satu berkas JSON. */
public final class Backup {
  private Backup() {}
  private static final Set<String> SKIP = new HashSet<>(Arrays.asList("q", "qi", "qp"));

  public static String export(SharedPreferences sp) throws Exception {
    JSONObject o = new JSONObject();
    o.put("app", "khavaly");
    o.put("v", 1);
    JSONArray a = new JSONArray();
    for (Map.Entry<String, ?> e : sp.getAll().entrySet()) {
      if (SKIP.contains(e.getKey())) continue;
      Object v = e.getValue();
      String t = v instanceof String ? "s" : v instanceof Long ? "l" : v instanceof Integer ? "i" : v instanceof Boolean ? "b" : v instanceof Float ? "f" : null;
      if (t == null) continue;
      a.put(new JSONObject().put("k", e.getKey()).put("t", t).put("v", v));
    }
    o.put("data", a);
    return o.toString();
  }

  public static int restore(SharedPreferences sp, String json) throws Exception {
    JSONObject o = new JSONObject(json);
    if (!"khavaly".equals(o.optString("app"))) throw new IllegalArgumentException("Berkas ini bukan cadangan Khavaly");
    JSONArray a = o.getJSONArray("data");
    SharedPreferences.Editor ed = sp.edit();
    int n = 0;
    for (int i = 0; i < a.length(); i++) {
      JSONObject e = a.getJSONObject(i);
      String k = e.getString("k");
      switch (e.getString("t")) {
        case "s": ed.putString(k, e.getString("v")); break;
        case "l": ed.putLong(k, e.getLong("v")); break;
        case "i": ed.putInt(k, e.getInt("v")); break;
        case "b": ed.putBoolean(k, e.getBoolean("v")); break;
        case "f": ed.putFloat(k, (float) e.getDouble("v")); break;
        default: continue;
      }
      n++;
    }
    ed.commit();
    return n;
  }
}
