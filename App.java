package id.khavayz;

import android.app.Application;
import okhttp3.RequestBody;
import org.schabi.newpipe.extractor.NewPipe;
import org.schabi.newpipe.extractor.downloader.Downloader;
import org.schabi.newpipe.extractor.downloader.Request;
import org.schabi.newpipe.extractor.downloader.Response;
import org.schabi.newpipe.extractor.exceptions.ReCaptchaException;

import java.io.IOException;
import java.util.List;
import java.util.Map;

public class App extends Application {
  @Override public void onCreate() {
    super.onCreate();
    NewPipe.init(new Dl());
    YT.warmup();
  }

  static class Dl extends Downloader {
    @Override public Response execute(Request r) throws IOException, ReCaptchaException {
      String m = r.httpMethod();
      byte[] data = r.dataToSend();
      RequestBody body = null;
      if (!m.equals("GET") && !m.equals("HEAD")) body = RequestBody.create(data == null ? new byte[0] : data, null);
      okhttp3.Request.Builder b = new okhttp3.Request.Builder().url(r.url()).method(m, body).header("User-Agent", YT.UA);
      for (Map.Entry<String, List<String>> h : r.headers().entrySet()) {
        b.removeHeader(h.getKey());
        for (String v : h.getValue()) b.addHeader(h.getKey(), v);
      }
      try (okhttp3.Response rs = YT.HTTP.newCall(b.build()).execute()) {
        if (rs.code() == 429) throw new ReCaptchaException("reCaptcha diminta", r.url());
        String text = rs.body() == null ? "" : rs.body().string();
        return new Response(rs.code(), rs.message(), rs.headers().toMultimap(), text, rs.request().url().toString());
      }
    }
  }
}
