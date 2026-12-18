package id.khavayz;

import android.content.Context;
import android.net.Uri;
import androidx.media3.common.AudioAttributes;
import androidx.media3.common.C;
import androidx.media3.datasource.DataSource;
import androidx.media3.datasource.DefaultDataSource;
import androidx.media3.datasource.DefaultHttpDataSource;
import androidx.media3.datasource.ResolvingDataSource;
import androidx.media3.exoplayer.DefaultLoadControl;
import androidx.media3.exoplayer.ExoPlayer;
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory;

import java.io.IOException;

/** Satu ExoPlayer bersama untuk Activity dan Service; URL YouTube di-resolve (dengan cache) saat dibaca. */
public final class PlayerHolder {
  private PlayerHolder() {}
  private static ExoPlayer player;

  public static synchronized ExoPlayer get(Context ctx) {
    if (player == null) {
      Context app = ctx.getApplicationContext();
      DefaultHttpDataSource.Factory http = new DefaultHttpDataSource.Factory()
          .setUserAgent(YT.UA).setConnectTimeoutMs(15000).setReadTimeoutMs(25000).setAllowCrossProtocolRedirects(true);
      DataSource.Factory upstream = new DefaultDataSource.Factory(app, http);
      ResolvingDataSource.Factory resolving = new ResolvingDataSource.Factory(upstream, spec -> {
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
      DefaultLoadControl lc = new DefaultLoadControl.Builder().setBufferDurationsMs(20000, 60000, 1000, 2500).build();
      player = new ExoPlayer.Builder(app)
          .setMediaSourceFactory(new DefaultMediaSourceFactory(resolving))
          .setLoadControl(lc)
          .setAudioAttributes(new AudioAttributes.Builder().setUsage(C.USAGE_MEDIA).setContentType(C.AUDIO_CONTENT_TYPE_MUSIC).build(), true)
          .setHandleAudioBecomingNoisy(true)
          .setWakeMode(C.WAKE_MODE_NETWORK)
          .build();
    }
    return player;
  }
}
