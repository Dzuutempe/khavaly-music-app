package id.khavayz;

import android.content.Context;
import okhttp3.HttpUrl;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import okhttp3.ResponseBody;
import org.json.JSONArray;
import org.json.JSONObject;
import org.schabi.newpipe.extractor.Image;
import org.schabi.newpipe.extractor.InfoItem;
import org.schabi.newpipe.extractor.MediaFormat;
import org.schabi.newpipe.extractor.ServiceList;
import org.schabi.newpipe.extractor.search.SearchExtractor;
import org.schabi.newpipe.extractor.stream.AudioStream;
import org.schabi.newpipe.extractor.stream.DeliveryMethod;
import org.schabi.newpipe.extractor.stream.StreamExtractor;
import org.schabi.newpipe.extractor.stream.StreamInfoItem;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Pencarian, resolusi stream (dengan cache + prefetch), unduhan berpotong, dan lirik. */
public final class YT {
  private YT() {}

  public static final String UA = "Mozilla/5.0 (Windows NT 10.0; Win64; x64; rv:140.0) Gecko/20100101 Firefox/140.0";
  public static final OkHttpClient HTTP = new OkHttpClient.Builder()
      .connectTimeout(15, TimeUnit.SECONDS).readTimeout(25, TimeUnit.SECONDS)
      .retryOnConnectionFailure(true).build();
  public static final ExecutorService POOL = Executors.newFixedThreadPool(4);

  public static volatile List<Song> homeRecs = new ArrayList<>();
  public static volatile Runnable onHome;

  public static class Entry { public String url, label; public long exp; }
  public static class Line { public final long t; public final String s; public Line(long t, String s) { this.t = t; this.s = s; } }
  public interface Prog { void p(int pct); }

  private static final ConcurrentHashMap<String, Entry> cache = new ConcurrentHashMap<>();
  private static final ConcurrentHashMap<String, FutureTask<Entry>> inflight = new ConcurrentHashMap<>();

  private static String idOf(String url) {
    int i = url.indexOf("v=");
    String s = i >= 0 ? url.substring(i + 2) : url;
    int j = s.indexOf('&');
    return j >= 0 ? s.substring(0, j) : s;
  }

  private static String bigArt(String a) { return a == null ? "" : a.replaceAll("=w\\d+-h\\d+", "=w600-h600"); }

  public static List<Song> search(String q) throws Exception {
    List<Song> out = collect(q, "music_songs");
    if (out.isEmpty()) out = collect(q, null);
    return out;
  }

  private static List<Song> collect(String q, String filter) throws Exception {
    List<String> f = filter == null ? Collections.<String>emptyList() : Collections.singletonList(filter);
    SearchExtractor ex = ServiceList.YouTube.getSearchExtractor(q, f, "");
    ex.fetchPage();
    List<Song> out = new ArrayList<>();
    for (InfoItem it : ex.getInitialPage().getItems()) {
      if (!(it instanceof StreamInfoItem)) continue;
      StreamInfoItem s = (StreamInfoItem) it;
      List<Image> th = s.getThumbnails();
      String art = th.isEmpty() ? "" : th.get(th.size() - 1).getUrl();
      out.add(new Song(s.getUrl(), s.getName(), s.getUploaderName(), bigArt(art)));
    }
    return out;
  }

  /** Resolusi stream: cache -> permintaan yang sedang berjalan -> ambil baru. */
  public static Entry resolve(String url) throws Exception {
    String id = idOf(url);
    Entry e = cache.get(id);
    if (e != null && e.exp > System.currentTimeMillis()) return e;
    FutureTask<Entry> ft = new FutureTask<>(() -> fetch(url));
    FutureTask<Entry> ex = inflight.putIfAbsent(id, ft);
    if (ex == null) { ex = ft; ft.run(); }
    try {
      return ex.get();
    } catch (ExecutionException ee) {
      Throwable c = ee.getCause();
      throw c instanceof Exception ? (Exception) c : ee;
    } finally {
      inflight.remove(id, ex);
    }
  }

  private static Entry fetch(String url) throws Exception {
    StreamExtractor ex = ServiceList.YouTube.getStreamExtractor(url);
    ex.fetchPage();
    AudioStream best = null, m4a = null;
    for (AudioStream a : ex.getAudioStreams()) {
      if (a.getDeliveryMethod() != DeliveryMethod.PROGRESSIVE_HTTP) continue;
      if (best == null || a.getAverageBitrate() > best.getAverageBitrate()) best = a;
      if (a.getFormat() == MediaFormat.M4A && (m4a == null || a.getAverageBitrate() > m4a.getAverageBitrate())) m4a = a;
    }
    AudioStream pick = m4a != null ? m4a : best;
    if (pick == null) throw new IOException("Audio tidak tersedia");
    Entry e = new Entry();
    e.url = pick.getContent();
    e.label = (pick.getFormat() == MediaFormat.M4A ? "AAC" : "Opus") + " · " + pick.getAverageBitrate() + " kbps";
    e.exp = expiry(e.url);
    cache.put(idOf(url), e);
    return e;
  }

  private static long expiry(String u) {
    Matcher m = Pattern.compile("[?&]expire=(\\d+)").matcher(u);
    if (m.find()) return Long.parseLong(m.group(1)) * 1000L - 10 * 60 * 1000L;
    return System.currentTimeMillis() + 2 * 60 * 60 * 1000L;
  }

  public static void invalidate(String url) { cache.remove(idOf(url)); }
  public static String label(String url) { Entry e = cache.get(idOf(url)); return e == null ? "" : e.label; }

  public static void prefetch(String url) {
    POOL.execute(() -> { try { resolve(url); } catch (Exception ignored) { } });
  }

  /** Dipanggil saat aplikasi dibuka: memanaskan ekstraktor dan memuat rekomendasi beranda. */
  public static void warmup() {
    POOL.execute(() -> {
      try {
        List<Song> l = search("lagu populer indonesia");
        homeRecs = l;
        Runnable r = onHome;
        if (r != null) r.run();
        if (!l.isEmpty()) resolve(l.get(0).url);
      } catch (Exception ignored) { }
    });
  }

  private static long clen(String u) {
    Matcher m = Pattern.compile("[?&]clen=(\\d+)").matcher(u);
    return m.find() ? Long.parseLong(m.group(1)) : -1;
  }

  private static void copy(InputStream in, File f, boolean append) throws IOException {
    try (InputStream i = in; OutputStream o = new FileOutputStream(f, append)) {
      byte[] b = new byte[16384];
      int n;
      while ((n = i.read(b)) > 0) o.write(b, 0, n);
    }
  }

  /** Unduh berpotong 1,5 MB dengan lanjutkan otomatis, percobaan ulang, dan ambil ulang URL jika kedaluwarsa. */
  public static void download(Context c, Song s, Prog cb) throws Exception {
    File out = s.file(c);
    if (out.exists()) return;
    File part = new File(out.getPath() + ".part");
    Entry e = resolve(s.url);
    long total = clen(e.url);
    int fails = 0;
    final long CH = 1_500_000L;
    while (true) {
      long have = part.exists() ? part.length() : 0;
      if (total > 0 && have >= total) break;
      long end = have + CH - 1;
      if (total > 0) end = Math.min(end, total - 1);
      try {
        Request rq = new Request.Builder().url(e.url).header("User-Agent", UA).header("Range", "bytes=" + have + "-" + end).build();
        try (Response rs = HTTP.newCall(rq).execute()) {
          int code = rs.code();
          if (code == 403 || code == 410) throw new IOException("403");
          if (code != 200 && code != 206) throw new IOException("HTTP " + code);
          ResponseBody body = rs.body();
          if (body == null) throw new IOException("Respons kosong");
          if (code == 200) {
            part.delete();
            copy(body.byteStream(), part, false);
            total = part.length();
            if (cb != null) cb.p(100);
            break;
          }
          if (total <= 0) {
            String cr = rs.header("Content-Range");
            if (cr != null && cr.contains("/")) {
              try { total = Long.parseLong(cr.substring(cr.indexOf('/') + 1).trim()); } catch (Exception ignored) { }
            }
          }
          copy(body.byteStream(), part, true);
        }
        long got = part.length() - have;
        if (got <= 0) throw new IOException("Data kosong");
        if (total <= 0 && got < CH) total = part.length();
        fails = 0;
        if (cb != null && total > 0) cb.p((int) (Math.min(part.length(), total) * 100 / total));
      } catch (IOException ex) {
        if (++fails > 6) throw ex;
        if (String.valueOf(ex.getMessage()).contains("403")) {
          invalidate(s.url);
          e = resolve(s.url);
          long t2 = clen(e.url);
          if (t2 > 0) total = t2;
        }
        Thread.sleep(600L * fails);
      }
    }
    if (!part.renameTo(out)) throw new IOException("Gagal menyimpan berkas");
  }

  private static JSONArray lrcSearch(HttpUrl u) throws Exception {
    try (Response rs = HTTP.newCall(new Request.Builder().url(u).build()).execute()) {
      ResponseBody b = rs.body();
      return b == null ? new JSONArray() : new JSONArray(b.string());
    }
  }

  /** Cari lirik di LRCLIB dan pilih versi yang durasinya paling dekat dengan lagu (menghindari lirik yang tidak sinkron). */
  public static List<Line> lyrics(Song s, long durMs) throws Exception {
    List<Line> out = new ArrayList<>();
    JSONArray a = lrcSearch(new HttpUrl.Builder().scheme("https").host("lrclib.net").addPathSegments("api/search")
        .addQueryParameter("track_name", s.title).addQueryParameter("artist_name", s.artistClean()).build());
    if (a.length() == 0) {
      a = lrcSearch(new HttpUrl.Builder().scheme("https").host("lrclib.net").addPathSegments("api/search")
          .addQueryParameter("q", s.title + " " + s.artistClean()).build());
    }
    JSONObject best = null;
    double bestScore = Double.MAX_VALUE;
    for (int i = 0; i < a.length(); i++) {
      JSONObject o = a.getJSONObject(i);
      boolean synced = !o.isNull("syncedLyrics") && !o.optString("syncedLyrics").isEmpty();
      double d = o.optDouble("duration", 0) * 1000;
      double sc = (synced ? 0 : 1e7) + (durMs > 0 && d > 0 ? Math.abs(d - durMs) : 60000);
      if (sc < bestScore) { bestScore = sc; best = o; }
    }
    if (best == null) return out;
    String synced = best.isNull("syncedLyrics") ? "" : best.optString("syncedLyrics");
    if (synced.isEmpty()) {
      for (String l : best.optString("plainLyrics").split("\n")) out.add(new Line(-1, l));
      return out;
    }
    Pattern re = Pattern.compile("\\[(\\d+):(\\d+(?:\\.\\d+)?)]\\s*(.*)");
    for (String l : synced.split("\n")) {
      Matcher m = re.matcher(l);
      if (m.find()) out.add(new Line(Long.parseLong(m.group(1)) * 60000L + (long) (Double.parseDouble(m.group(2)) * 1000), m.group(3)));
    }
    return out;
  }

  /** CSV Exportify -> daftar "judul artis". */
  public static List<String> parseCsv(String text) {
    List<List<String>> rows = new ArrayList<>();
    Pattern cell = Pattern.compile("(\"(?:[^\"]|\"\")*\"|[^,]*)(?:,|$)");
    for (String line : text.split("\n")) {
      if (line.trim().isEmpty()) continue;
      List<String> r = new ArrayList<>();
      Matcher m = cell.matcher(line);
      int last = -1;
      while (m.find()) {
        if (m.end() == last && m.group(1).isEmpty()) break;
        last = m.end();
        String v = m.group(1);
        if (v.length() >= 2 && v.startsWith("\"") && v.endsWith("\"")) v = v.substring(1, v.length() - 1);
        r.add(v.replace("\"\"", "\""));
        if (m.end() >= line.length()) break;
      }
      rows.add(r);
    }
    List<String> out = new ArrayList<>();
    if (rows.isEmpty()) return out;
    int ti = -1, ai = -1;
    List<String> head = rows.get(0);
    for (int i = 0; i < head.size(); i++) {
      if (head.get(i).contains("Track Name")) ti = i;
      if (head.get(i).contains("Artist Name")) ai = i;
    }
    if (ti < 0 || ai < 0) throw new IllegalArgumentException("Kolom Track Name / Artist Name tidak ada");
    for (int k = 1; k < rows.size(); k++) {
      List<String> r = rows.get(k);
      if (ti < r.size()) out.add(r.get(ti) + " " + (ai < r.size() ? r.get(ai) : ""));
    }
    return out;
  }
}
