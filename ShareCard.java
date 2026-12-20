package id.khavayz;

import android.content.ContentValues;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Build;
import android.provider.MediaStore;
import android.text.Layout;
import android.text.StaticLayout;
import android.text.TextPaint;
import android.text.TextUtils;

import java.io.IOException;
import java.io.OutputStream;

/** Membuat kartu gambar berisi lirik (1080x1350) dan menyimpannya ke galeri agar bisa dibagikan. */
public final class ShareCard {
  private ShareCard() {}

  public static Uri create(Context c, Bitmap art, String title, String artist, String lyric, int top, int bot) throws Exception {
    if (Build.VERSION.SDK_INT < 29) throw new IOException("Fitur ini butuh Android 10 atau lebih baru");
    final int W = 1080, H = 1350;
    Bitmap bm = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888);
    Canvas cv = new Canvas(bm);
    Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    p.setShader(new LinearGradient(0, 0, 0, H, top, bot, Shader.TileMode.CLAMP));
    cv.drawRect(0, 0, W, H, p);
    p.setShader(null);
    if (art != null) {
      RectF r = new RectF(80, 80, 250, 250);
      Path path = new Path();
      path.addRoundRect(r, 30, 30, Path.Direction.CW);
      cv.save();
      cv.clipPath(path);
      cv.drawBitmap(art, null, r, p);
      cv.restore();
    }
    TextPaint tp = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    tp.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
    tp.setColor(0xFFFFFFFF);
    tp.setTextSize(46);
    cv.drawText(TextUtils.ellipsize(title, tp, 700, TextUtils.TruncateAt.END).toString(), 280, 150, tp);
    tp.setTypeface(Typeface.create("sans-serif", Typeface.NORMAL));
    tp.setColor(0xB3FFFFFF);
    tp.setTextSize(36);
    cv.drawText(TextUtils.ellipsize(artist, tp, 700, TextUtils.TruncateAt.END).toString(), 280, 208, tp);

    tp.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
    tp.setColor(0xFFFFFFFF);
    tp.setTextSize(lyric.length() > 150 ? 56 : lyric.length() > 90 ? 64 : 76);
    StaticLayout sl = StaticLayout.Builder.obtain(lyric, 0, lyric.length(), tp, 920)
        .setAlignment(Layout.Alignment.ALIGN_NORMAL).setLineSpacing(0, 1.12f).setMaxLines(12).setEllipsize(TextUtils.TruncateAt.END).build();
    cv.save();
    cv.translate(80, 340);
    sl.draw(cv);
    cv.restore();

    tp.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
    tp.setColor(0x99FFFFFF);
    tp.setTextSize(34);
    cv.drawText("Khavaly", 80, 1262, tp);

    ContentValues v = new ContentValues();
    v.put(MediaStore.Images.Media.DISPLAY_NAME, "khavaly_lirik_" + System.currentTimeMillis() + ".png");
    v.put(MediaStore.Images.Media.MIME_TYPE, "image/png");
    v.put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/Khavaly");
    v.put(MediaStore.Images.Media.IS_PENDING, 1);
    Uri uri = c.getContentResolver().insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, v);
    if (uri == null) throw new IOException("Gagal membuat berkas gambar");
    try (OutputStream os = c.getContentResolver().openOutputStream(uri)) {
      bm.compress(Bitmap.CompressFormat.PNG, 100, os);
    }
    v.clear();
    v.put(MediaStore.Images.Media.IS_PENDING, 0);
    c.getContentResolver().update(uri, v, null, null);
    return uri;
  }
}
