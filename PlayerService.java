package id.khavayz;

import android.content.Intent;
import androidx.annotation.Nullable;
import androidx.media3.common.Player;
import androidx.media3.session.MediaSession;
import androidx.media3.session.MediaSessionService;

public class PlayerService extends MediaSessionService {
  private MediaSession session;

  @Override public void onCreate() {
    super.onCreate();
    session = new MediaSession.Builder(this, PlayerHolder.get(this)).build();
  }

  @Nullable @Override public MediaSession onGetSession(MediaSession.ControllerInfo info) { return session; }

  @Override public void onTaskRemoved(@Nullable Intent rootIntent) {
    Player p = PlayerHolder.get(this);
    if (!p.getPlayWhenReady() || p.getMediaItemCount() == 0) stopSelf();
  }

  @Override public void onDestroy() {
    if (session != null) { session.release(); session = null; }
    super.onDestroy();
  }
}
