
package com.omanush.livedrop;
import com.google.mlkit.vision.text.latin.TextRecognizerOptions;
import com.google.mlkit.vision.text.*;
import android.app.*;
import android.content.*;
import android.graphics.*;
import android.hardware.display.*;
import android.media.*;
import android.media.projection.*;
import android.os.*;
import android.util.DisplayMetrics;

import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.text.*;

import java.nio.ByteBuffer;
import java.text.SimpleDateFormat;
import java.util.*;

public class CaptureService extends Service {

    MediaProjection projection;
    VirtualDisplay display;
    ImageReader reader;
    Handler handler;
    TextRecognizer recognizer;

    String lastText = "";
    long lastSaved = 0;

    Runnable scan = new Runnable() {
        public void run() {
            capture();
            if (handler != null)
                handler.postDelayed(this, 1800);
        }
    };

    @Override
    public void onCreate() {
        super.onCreate();
        handler = new Handler(Looper.getMainLooper());
        recognizer = TextRecognition.getClient(
            TextRecognizerOptions.DEFAULT_OPTIONS);
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int id) {

        createChannel();

        startForeground(44,
            new Notification.Builder(this, "capture")
            .setContentTitle("Omanush Live Drop Tracker")
            .setContentText("স্ক্রিন থেকে Item শনাক্ত করছে")
            .setSmallIcon(android.R.drawable.ic_menu_view)
            .build());

        int code = intent.getIntExtra("code", 0);
        Intent data = intent.getParcelableExtra("data");

        MediaProjectionManager m =
            (MediaProjectionManager)getSystemService(
                MEDIA_PROJECTION_SERVICE);

        projection = m.getMediaProjection(code, data);

        DisplayMetrics dm = getResources().getDisplayMetrics();

        reader = ImageReader.newInstance(
            dm.widthPixels, dm.heightPixels,
            PixelFormat.RGBA_8888, 2);

        display = projection.createVirtualDisplay(
            "OmanushTracker",
            dm.widthPixels,
            dm.heightPixels,
            dm.densityDpi,
            DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
            reader.getSurface(),
            null,
            handler);

        handler.post(scan);

        return START_NOT_STICKY;
    }

    void capture() {

        if (reader == null) return;

        Image image = null;

        try {
            image = reader.acquireLatestImage();
            if (image == null) return;

            Image.Plane p = image.getPlanes()[0];
            ByteBuffer buf = p.getBuffer();

            int pixelStride = p.getPixelStride();
            int rowStride = p.getRowStride();

            Bitmap full = Bitmap.createBitmap(
                rowStride / pixelStride,
                image.getHeight(),
                Bitmap.Config.ARGB_8888);

            full.copyPixelsFromBuffer(buf);

            Bitmap cropped = Bitmap.createBitmap(
                full, 0, 0,
                Math.min(full.getWidth(),
                    getResources().getDisplayMetrics().widthPixels),
                full.getHeight());

            InputImage in = InputImage.fromBitmap(cropped, 0);

            recognizer.process(in)
                .addOnSuccessListener(result -> {

                    StringBuilder sb = new StringBuilder();

                    for (Text.TextBlock block :
                        result.getTextBlocks()) {
                        sb.append(block.getText()).append("\n");
                    }

                    String text = sb.toString().trim();

                    if (text.length() > 5 &&
                        !text.equals(lastText) &&
                        System.currentTimeMillis() - lastSaved > 2500) {

                        lastText = text;
                        lastSaved = System.currentTimeMillis();
                        save(text);
                    }
                });

            full.recycle();

        } catch (Exception ignored) {

        } finally {
            if (image != null) image.close();
        }
    }

    void save(String text) {

        String stamp = new SimpleDateFormat(
            "yyyy-MM-dd HH:mm:ss",
            Locale.getDefault()).format(new Date());

        String entry = "\n[" + stamp + "]\n"
            + text + "\n----------------------\n";

        android.content.SharedPreferences pref =
            getSharedPreferences("drops", 0);

        String old = pref.getString("history", "");

        String combined = entry + old;

        if (combined.length() > 45000)
            combined = combined.substring(0, 45000);

        pref.edit().putString("history", combined).apply();
    }

    void createChannel() {
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationChannel ch =
                new NotificationChannel(
                    "capture",
                    "Screen tracking",
                    NotificationManager.IMPORTANCE_LOW);

            ((NotificationManager)getSystemService(
                NOTIFICATION_SERVICE)).createNotificationChannel(ch);
        }
    }

    @Override
    public void onDestroy() {

        if (handler != null)
            handler.removeCallbacks(scan);

        if (display != null) display.release();
        if (reader != null) reader.close();
        if (projection != null) projection.stop();
        if (recognizer != null) recognizer.close();

        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent i) {
        return null;
    }
}
