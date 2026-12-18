package id.khavayz;

import android.content.Context;
import org.json.JSONObject;
import java.io.File;

public class Song {
  public final String url, title, artist, art;

  public Song(String url, String title, String artist, String art) {
    this.url = url; this.title = title; this.artist = artist == null ? "" : artist; this.art = art == null ? "" : art;
  }

  public String id() {
    int i = url.indexOf("v=");
    String s = i >= 0 ? url.substring(i + 2) : url;
    int j = s.indexOf('&');
    return j >= 0 ? s.substring(0, j) : s;
  }

  public File file(Context c) { return new File(c.getFilesDir(), id() + ".audio"); }
  public boolean offline(Context c) { return file(c).exists(); }
  public String artistClean() { return artist.endsWith(" - Topic") ? artist.substring(0, artist.length() - 8) : artist; }

  public JSONObject json() {
    try { return new JSONObject().put("u", url).put("t", title).put("a", artist).put("i", art); }
    catch (Exception e) { throw new RuntimeException(e); }
  }

  public static Song from(JSONObject o) { return new Song(o.optString("u"), o.optString("t"), o.optString("a"), o.optString("i")); }

  @Override public boolean equals(Object o) { return o instanceof Song && ((Song) o).url.equals(url); }
  @Override public int hashCode() { return url.hashCode(); }
}
