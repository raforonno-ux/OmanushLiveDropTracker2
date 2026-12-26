
package com.omanush.livedrop;

import android.app.*;
import android.content.*;
import android.media.projection.MediaProjectionManager;
import android.os.*;
import android.graphics.Color;
import android.view.*;
import android.widget.*;

public class MainActivity extends Activity {

    static final int REQ_CAPTURE = 701;
    TextView status, log;

    @Override
    public void onCreate(Bundle b) {
        super.onCreate(b);

        LinearLayout page = new LinearLayout(this);
        page.setOrientation(1);
        page.setPadding(24, 28, 24, 24);
        page.setBackgroundColor(Color.rgb(20,25,35));

        TextView title = new TextView(this);
        title.setText("Omanush Live Drop Tracker");
        title.setTextSize(23);
        title.setTextColor(Color.WHITE);
        page.addView(title);

        status = new TextView(this);
        status.setText("Status: Tracking বন্ধ");
        status.setTextColor(Color.YELLOW);
        status.setTextSize(17);
        status.setPadding(0,22,0,16);
        page.addView(status);

        Button start = new Button(this);
        start.setText("START AUTO DETECT");
        page.addView(start);

        Button stop = new Button(this);
        stop.setText("STOP TRACKING");
        page.addView(stop);

        Button refresh = new Button(this);
        refresh.setText("REFRESH HISTORY");
        page.addView(refresh);

        TextView heading = new TextView(this);
        heading.setText("Detected screen text");
        heading.setTextColor(Color.WHITE);
        heading.setTextSize(18);
        heading.setPadding(0,22,0,8);
        page.addView(heading);

        ScrollView sv = new ScrollView(this);
        log = new TextView(this);
        log.setTextColor(Color.WHITE);
        log.setTextSize(14);
        log.setText("এখনো কিছু শনাক্ত হয়নি।");
        sv.addView(log);
        page.addView(sv, new LinearLayout.LayoutParams(-1,0,1));

        setContentView(page);

        start.setOnClickListener(v -> {
            MediaProjectionManager m =
                (MediaProjectionManager)getSystemService(
                    MEDIA_PROJECTION_SERVICE);
            startActivityForResult(
                m.createScreenCaptureIntent(), REQ_CAPTURE);
        });

        stop.setOnClickListener(v -> {
            stopService(new Intent(this, CaptureService.class));
            status.setText("Status: Tracking বন্ধ");
        });

        refresh.setOnClickListener(v -> loadHistory());

        loadHistory();
    }

    @Override
    protected void onActivityResult(int r, int c, Intent d) {
        super.onActivityResult(r,c,d);

        if (r == REQ_CAPTURE && c == RESULT_OK && d != null) {
            Intent i = new Intent(this, CaptureService.class);
            i.putExtra("code",c);
            i.putExtra("data",d);

            if (Build.VERSION.SDK_INT >= 26)
                startForegroundService(i);
            else
                startService(i);

            status.setText("Status: Auto Detect চলছে");
        }
    }

    void loadHistory() {
        String s = getSharedPreferences("drops",0)
            .getString("history","");

        log.setText(s.isEmpty()
            ? "এখনো কিছু শনাক্ত হয়নি।"
            : s);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (log != null) loadHistory();
    }
}
