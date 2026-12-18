package id.khavayz;

import android.content.Context;
import android.content.SharedPreferences;
import org.json.JSONArray;
import org.json.JSONObject;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class Store {
  private final SharedPreferences sp;
  public final LinkedHashMap<String, List<Song>> m = new LinkedHashMap<>();

  public Store(Context c) {
    sp = c.getSharedPreferences("khavayz", 0);
    try {
      JSONObject o = new JSONObject(sp.getString("lists", "{}"));
      Iterator<String> k = o.keys();
      while (k.hasNext()) {
        String n = k.next();
        JSONArray a = o.getJSONArray(n);
        List<Song> l = new ArrayList<>();
        for (int i = 0; i < a.length(); i++) l.add(Song.from(a.getJSONObject(i)));
        m.put(n, l);
      }
    } catch (Exception ignored) { }
  }

  public List<Song> get(String n) { List<Song> l = m.get(n); return l == null ? new ArrayList<Song>() : l; }
  public void put(String n, List<Song> l) { m.put(n, l); save(); }
  public void remove(String n) { m.remove(n); save(); }

  public void save() {
    JSONObject o = new JSONObject();
    try {
      for (Map.Entry<String, List<Song>> e : m.entrySet()) {
        JSONArray a = new JSONArray();
        for (Song s : e.getValue()) a.put(s.json());
        o.put(e.getKey(), a);
      }
    } catch (Exception ignored) { }
    sp.edit().putString("lists", o.toString()).apply();
  }

  public boolean fav(Song s) { return get("Favorit").contains(s); }

  public void toggleFav(Song s) {
    List<Song> l = new ArrayList<>(get("Favorit"));
    if (!l.remove(s)) l.add(0, s);
    put("Favorit", l);
  }

  public void hist(Song s) {
    List<Song> l = new ArrayList<>(get("Riwayat"));
    l.remove(s);
    l.add(0, s);
    while (l.size() > 40) l.remove(l.size() - 1);
    put("Riwayat", l);
  }
}
