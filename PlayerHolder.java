package id.khavayz;

import android.content.Context;
import android.media.AudioManager;
import android.net.Uri;
import androidx.media3.common.AudioAttributes;
import androidx.media3.common.C;
import androidx.media3.database.StandaloneDatabaseProvider;
import androidx.media3.datasource.DataSource;
import androidx.media3.datasource.DataSpec;
import androidx.media3.datasource.DefaultDataSource;
import androidx.media3.datasource.DefaultHttpDataSource;
import androidx.media3.datasource.FileDataSource;
import androidx.media3.datasource.ResolvingDataSource;
import androidx.media3.datasource.TransferListener;
import androidx.media3.datasource.cache.CacheDataSource;
import androidx.media3.datasource.cache.LeastRecentlyUsedCacheEvictor;
import androidx.media3.datasource.cache.SimpleCache;
import androidx.media3.exoplayer.DefaultLoadControl;
import androidx.media3.exoplayer.ExoPlayer;
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * Satu ExoPlayer bersama untuk Activity dan Service. Audio YouTube di-resolve saat dibaca dan
 * otomatis disimpan di cache (maks 512 MB) sehingga putar ulang langsung berbunyi.
 */
public final class PlayerHolder {
  private PlayerHolder() {}
  public static final long CACHE_MB = 512;
  private static ExoPlayer player;
  private static SimpleCache cache;
  private static int sid;

  public static synchronized SimpleCache cache(Context c) {
    if (cache == null) {
      Context app = c.getApplicationContext();
      cache = new SimpleCache(new File(app.getCacheDir(), "audio"), new LeastRecentlyUsedCacheEvictor(CACHE_MB * 1024L * 1024L),
          new StandaloneDatabaseProvider(app));
    }
    return cache;
  }

  public static long cacheBytes(Context c) { try { return cache(c).getCacheSpace(); } catch (Throwable t) { return 0; } }

  public static void clearCache(Context c) {
    try {
      SimpleCache sc = cache(c);
      for (String k : new ArrayList<>(sc.getKeys())) sc.removeResource(k);
    } catch (Throwable ignored) { }
  }

  public static int session() { return sid; }

  /** Pilih sumber data per permintaan: berkas lokal langsung, selain itu lewat cache. */
  private static final class Router implements DataSource {
    private final DataSource file, net;
    private DataSource cur;
    Router(DataSource file, DataSource net) { this.file = file; this.net = net; }
    @Override public void addTransferListener(TransferListener l) { file.addTransferListener(l); net.addTransferListener(l); }
    @Override public long open(DataSpec spec) throws IOException {
      cur = "file".equals(spec.uri.getScheme()) ? file : net;
      return cur.open(spec);
    }
    @Override public int read(byte[] b, int o, int n) throws IOException { return cur.read(b, o, n); }
    @Override public Uri getUri() { return cur == null ? null : cur.getUri(); }
    @Override public Map<String, List<String>> getResponseHeaders() {
      return cur == null ? Collections.<String, List<String>>emptyMap() : cur.getResponseHeaders();
    }
    @Override public void close() throws IOException {
      if (cur != null) { try { cur.close(); } finally { cur = null; } }
    }
  }

  public static synchronized ExoPlayer get(Context ctx) {
    if (player == null) {
      final Context app = ctx.getApplicationContext();
      DefaultHttpDataSource.Factory http = new DefaultHttpDataSource.Factory()
          .setUserAgent(YT.UA).setConnectTimeoutMs(15000).setReadTimeoutMs(25000).setAllowCrossProtocolRedirects(true);
      DataSource.Factory upstream = new DefaultDataSource.Factory(app, http);
      final ResolvingDataSource.Factory resolving = new ResolvingDataSource.Factory(upstream, spec -> {
        String host = spec.uri.getHost();
        if (host != null && host.contains("youtube")) {
          try {
            return spec.withUri(Uri.parse(YT.resolve(spec.uri.toString()).url));
          } catch (IOException e) {
            throw e;
          } catch (Exception e) {
            throw new IOException(String.valueOf(e.getMessage()), e);
          }
        }
        return spec;
      });
      final SimpleCache sc = cache(app);
      DataSource.Factory routed = () -> new Router(new FileDataSource(),
          new CacheDataSource.Factory().setCache(sc).setUpstreamDataSourceFactory(resolving)
              .setFlags(CacheDataSource.FLAG_IGNORE_CACHE_ON_ERROR).createDataSource());
      DefaultLoadControl lc = new DefaultLoadControl.Builder().setBufferDurationsMs(20000, 60000, 1000, 2500).build();
      player = new ExoPlayer.Builder(app)
          .setMediaSourceFactory(new DefaultMediaSourceFactory(routed))
          .setLoadControl(lc)
          .setAudioAttributes(new AudioAttributes.Builder().setUsage(C.USAGE_MEDIA).setContentType(C.AUDIO_CONTENT_TYPE_MUSIC).build(), true)
          .setHandleAudioBecomingNoisy(true)
          .setWakeMode(C.WAKE_MODE_NETWORK)
          .build();
      sid = ((AudioManager) app.getSystemService(Context.AUDIO_SERVICE)).generateAudioSessionId();
      player.setAudioSessionId(sid);
      Fx.init(app, sid);
    }
    return player;
  }
}
