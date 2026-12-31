
package com.example.muyu;

import android.app.Activity;
import android.app.AlertDialog;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.media.AudioManager;
import android.media.AudioTrack;
import android.media.AudioFormat;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.view.animation.ScaleAnimation;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Random;

public class MainActivity extends Activity {

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Random random = new Random();

    private android.content.SharedPreferences prefs;

    private TextView totalView;
    private TextView hitView;
    private TextView sessionView;
    private TextView scoreView;
    private TextView statusView;
    private TextView criticalView;
    private TextView woodButton;

    private long totalPoints = 0;
    private long totalHits = 0;
    private long sessionHits = 0;
    private long sessionPoints = 0;
    private long sessionCriticals = 0;

    private boolean autoRunning = false;
    private boolean sessionSaved = true;

    private JSONArray records = new JSONArray();

    private static final int GOLD = Color.rgb(255, 204, 90);
    private static final int DARK = Color.rgb(15, 15, 19);
    private static final int CARD = Color.rgb(31, 29, 34);

    private final Runnable autoTask = new Runnable() {
        @Override
        public void run() {
            if (!autoRunning) return;

            registerHits(10000000
                            );

            handler.postDelayed(this, 1000);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        prefs = getSharedPreferences("muyu_data", MODE_PRIVATE);

        totalPoints = prefs.getLong("total_points", 0);
        totalHits = prefs.getLong("total_hits", 0);

        try {
            records = new JSONArray(
                    prefs.getString("records", "[]")
            );
        } catch (Exception e) {
            records = new JSONArray();
        }

        buildInterface();
        updateUI();
    }

    private void buildInterface() {

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(DARK);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER_HORIZONTAL);
        root.setPadding(dp(20), dp(25), dp(20), dp(25));

        scroll.addView(root);
        setContentView(scroll);

        TextView title = new TextView(this);
        title.setText("死菲大师");
        title.setTextColor(GOLD);
        title.setTextSize(29);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setGravity(Gravity.CENTER);
        root.addView(title, matchWrap());

        TextView subtitle = new TextView(this);
        subtitle.setText("操你妈逼· 刘菲死了");
        subtitle.setTextColor(Color.LTGRAY);
        subtitle.setTextSize(14);
        subtitle.setGravity(Gravity.CENTER);
        subtitle.setPadding(0, dp(8), 0, dp(25));
        root.addView(subtitle, matchWrap());

        LinearLayout stats = new LinearLayout(this);
        stats.setOrientation(LinearLayout.VERTICAL);
        stats.setPadding(dp(15), dp(15), dp(15), dp(15));
        stats.setBackground(roundBackground(CARD, 18));

        root.addView(stats, matchWrap());

        totalView = makeText("累计死菲：0", 25, GOLD, true);
        hitView = makeText("累计操菲：0 次", 17, Color.WHITE, false);
        sessionView = makeText("本次死全：0 次", 17, Color.WHITE, false);
        scoreView = makeText("本次操全：0", 17, Color.WHITE, false);
        criticalView = makeText("本次死崔经纬：0 次", 15, GOLD, false);

        stats.addView(totalView);
        stats.addView(hitView);
        stats.addView(sessionView);
        stats.addView(scoreView);
        stats.addView(criticalView);

        statusView = makeText("自动死菲：未开启", 15, Color.LTGRAY, false);
        statusView.setGravity(Gravity.CENTER);
        statusView.setPadding(0, dp(20), 0, dp(12));
        root.addView(statusView, matchWrap());

        woodButton = new TextView(this);
        woodButton.setText("杀");
        woodButton.setTextColor(Color.rgb(255, 230, 170));
        woodButton.setTextSize(54);
        woodButton.setTypeface(Typeface.DEFAULT_BOLD);
        woodButton.setGravity(Gravity.CENTER);
        woodButton.setBackground(roundBackground(
                Color.rgb(112, 62, 35), 100
        ));

        LinearLayout.LayoutParams woodParams =
                new LinearLayout.LayoutParams(dp(190), dp(190));
        woodParams.gravity = Gravity.CENTER;
        woodParams.topMargin = dp(10);
        woodParams.bottomMargin = dp(25);

        root.addView(woodButton, woodParams);

        woodButton.setOnClickListener(v -> {
            registerHits(1);
            animateWood();
            playWoodSound();
        });

        Button autoButton = makeButton("开启自动死菲（500次/秒）");
        root.addView(autoButton, buttonParams());

        autoButton.setOnClickListener(v -> {
            if (autoRunning) {
                stopAuto();
                autoButton.setText("开启自动死菲（500次/秒）");
            } else {
                startAuto();
                autoButton.setText("暂停自动死菲");
            }
        });

        Button saveButton = makeButton("保存本次记录");
        root.addView(saveButton, buttonParams());
        saveButton.setOnClickListener(v -> saveSession());

        Button historyButton = makeButton("查看历史记录");
        root.addView(historyButton, buttonParams());
        historyButton.setOnClickListener(v -> showHistory());

        Button rankButton = makeButton("本地死菲排行榜");
        root.addView(rankButton, buttonParams());
        rankButton.setOnClickListener(v -> showRanking());

        Button clearButton = makeButton("清零累计死菲");
        root.addView(clearButton, buttonParams());
        clearButton.setOnClickListener(v -> confirmClear());

        TextView footer = new TextView(this);
        footer.setText("自动死菲每秒计算 500 次敲击");
        footer.setTextColor(Color.GRAY);
        footer.setTextSize(12);
        footer.setGravity(Gravity.CENTER);
        footer.setPadding(0, dp(20), 0, dp(5));
        root.addView(footer, matchWrap());
    }

    private TextView makeText(
            String text, int size, int color, boolean bold) {

        TextView view = new TextView(this);
        view.setText(text);
        view.setTextSize(size);
        view.setTextColor(color);
        view.setPadding(0, dp(7), 0, dp(7));

        if (bold) {
            view.setTypeface(Typeface.DEFAULT_BOLD);
        }

        return view;
    }

    private Button makeButton(String text) {

        Button button = new Button(this);
        button.setText(text);
        button.setTextSize(15);
        button.setTextColor(Color.WHITE);
        button.setAllCaps(false);
        button.setBackground(roundBackground(
                Color.rgb(116, 75, 43), 14
        ));

        return button;
    }

    private LinearLayout.LayoutParams buttonParams() {

        LinearLayout.LayoutParams params =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        dp(53)
                );

        params.topMargin = dp(7);
        params.bottomMargin = dp(7);

        return params;
    }

    private LinearLayout.LayoutParams matchWrap() {

        return new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
    }

    private GradientDrawable roundBackground(int color, int radius) {

        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(color);
        drawable.setCornerRadius(dp(radius));

        return drawable;
    }

    private int dp(float value) {
        return (int) (value * getResources()
                .getDisplayMetrics().density + 0.5f);
    }

    private void registerHits(int amount) {

        if (amount <= 0) return;

        long gained = amount;
        long criticals = 0;

        for (int i = 0; i < amount; i++) {
            if (random.nextInt(100) < 5) {
                gained += 10;
                criticals++;
            }
        }

        sessionHits += amount;
        totalHits += amount;

        sessionPoints += gained;
        totalPoints += gained;

        sessionCriticals += criticals;

        sessionSaved = false;

        prefs.edit()
                .putLong("total_points", totalPoints)
                .putLong("total_hits", totalHits)
                .apply();

        updateUI();

        if (criticals > 0) {
            criticalView.setText(
                    "本次操全：" + sessionCriticals + " 次"
            );
        }
    }

    private void updateUI() {

        if (totalView == null) return;

        totalView.setText("累计死菲：" + totalPoints);
        hitView.setText("累计死菲：" + totalHits + " 次");
        sessionView.setText("本次死菲：" + sessionHits + " 次");
        scoreView.setText("本次操全：" + sessionPoints);
        criticalView.setText("本次杀全：" + sessionCriticals + " 次");

        if (statusView != null) {
            statusView.setText(
                    autoRunning
                            ? "自动死菲：运行中，每秒500次"
                            : "自动死菲：未开启"
            );
        }
    }

    private void startAuto() {

        if (autoRunning) return;

        autoRunning = true;

        statusView.setText("自动死菲：运行中，每秒500次");

        handler.removeCallbacks(autoTask);
        handler.postDelayed(autoTask, 1000);
    }

    private void stopAuto() {

        autoRunning = false;
        handler.removeCallbacks(autoTask);

        statusView.setText("自动死菲：已暂停");

        saveSession();
    }

    private void animateWood() {

        if (woodButton == null) return;

        ScaleAnimation animation = new ScaleAnimation(
                1f, 0.90f,
                1f, 0.90f,
                ScaleAnimation.RELATIVE_TO_SELF, 0.5f,
                ScaleAnimation.RELATIVE_TO_SELF, 0.5f
        );

        animation.setDuration(80);
        animation.setRepeatCount(1);
        animation.setRepeatMode(ScaleAnimation.REVERSE);

        woodButton.startAnimation(animation);
    }

    private void playWoodSound() {

        try {
            final int sampleRate = 22050;
            final int length = 3000;
            short[] samples = new short[length];

            for (int i = 0; i < length; i++) {

                double t = i / (double) sampleRate;

                double envelope = Math.exp(-t * 35);

                double wave =
                        Math.sin(2 * Math.PI * 180 * t) * 0.65
                        + Math.sin(2 * Math.PI * 320 * t) * 0.25
                        + Math.sin(2 * Math.PI * 90 * t) * 0.10;

                samples[i] = (short) (
                        wave * envelope * 12000
                );
            }

            final AudioTrack track = new AudioTrack(
                    AudioManager.STREAM_MUSIC,
                    sampleRate,
                    AudioFormat.CHANNEL_OUT_MONO,
                    AudioFormat.ENCODING_PCM_16BIT,
                    samples.length * 2,
                    AudioTrack.MODE_STATIC
            );

            track.write(samples, 0, samples.length);
            track.play();

            handler.postDelayed(() -> {
                try {
                    track.stop();
                    track.release();
                } catch (Exception ignored) {
                }
            }, 250);

        } catch (Exception ignored) {
        }
    }

    private void saveSession() {

        if (sessionSaved || sessionHits == 0) {
            Toast.makeText(
                    this, "没有新的记录需要保存",
                    Toast.LENGTH_SHORT
            ).show();
            return;
        }

        try {
            JSONObject item = new JSONObject();

            item.put("hits", sessionHits);
            item.put("points", sessionPoints);
            item.put("criticals", sessionCriticals);
            item.put("time", System.currentTimeMillis());

            records.put(item);

            prefs.edit()
                    .putString("records", records.toString())
                    .apply();

            sessionSaved = true;

            Toast.makeText(
                    this, "本次记录已保存",
                    Toast.LENGTH_SHORT
            ).show();

        } catch (Exception e) {
            Toast.makeText(
                    this, "保存失败",
                    Toast.LENGTH_SHORT
            ).show();
        }
    }

    private void showHistory() {

        if (records.length() == 0) {
            new AlertDialog.Builder(this)
                    .setTitle("历史记录")
                    .setMessage("暂时没有历史记录")
                    .setPositiveButton("确定", null)
                    .show();
            return;
        }

        StringBuilder text = new StringBuilder();

        for (int i = records.length() - 1; i >= 0; i--) {

            JSONObject item = records.optJSONObject(i);

            if (item == null) continue;

            text.append("第 ")
                    .append(i + 1)
                    .append(" 次记录\n");

            text.append("死菲：")
                    .append(item.optLong("hits"))
                    .append(" 次\n");

            text.append("死全：")
                    .append(item.optLong("points"))
                    .append("\n");

            text.append("操菲：")
                    .append(item.optLong("criticals"))
                    .append(" 次\n\n");
        }

        new AlertDialog.Builder(this)
                .setTitle("死菲记录")
                .setMessage(text.toString())
                .setPositiveButton("关闭", null)
                .show();
    }

    private void showRanking() {

        ArrayList<JSONObject> list = new ArrayList<>();

        for (int i = 0; i < records.length(); i++) {
            JSONObject item = records.optJSONObject(i);
            if (item != null) list.add(item);
        }

        Collections.sort(list, new Comparator<JSONObject>() {
            @Override
            public int compare(JSONObject a, JSONObject b) {
                return Long.compare(
                        b.optLong("points"),
                        a.optLong("points")
                );
            }
        });

        StringBuilder text = new StringBuilder();

        int limit = Math.min(10, list.size());

        for (int i = 0; i < limit; i++) {

            JSONObject item = list.get(i);

            text.append("第 ")
                    .append(i + 1)
                    .append(" 名：")
                    .append(item.optLong("points"))
                    .append(" 死菲\n");
        }

        if (limit == 0) {
            text.append("还没有排行榜记录");
        }

        new AlertDialog.Builder(this)
                .setTitle("本地死菲排行榜")
                .setMessage(text.toString())
                .setPositiveButton("关闭", null)
                .show();
    }

    private void confirmClear() {

        new AlertDialog.Builder(this)
                .setTitle("清零累计死菲")
                .setMessage("确定清零累计死菲、累计死全和历史死菲吗？此操作无法撤销。")
                .setNegativeButton("取消", null)
                .setPositiveButton("确定清零", (dialog, which) -> {

                    stopAuto();

                    totalPoints = 0;
                    totalHits = 0;
                    sessionHits = 0;
                    sessionPoints = 0;
                    sessionCriticals = 0;

                    records = new JSONArray();
                    sessionSaved = true;

                    prefs.edit()
                            .clear()
                            .apply();

                    updateUI();

                    Toast.makeText(
                            this, "数据已清零",
                            Toast.LENGTH_SHORT
                    ).show();
                })
                .show();
    }

    @Override
    protected void onPause() {
        super.onPause();

        if (autoRunning) {
            stopAuto();
        }
    }

    @Override
    protected void onDestroy() {
        handler.removeCallbacksAndMessages(null);
        super.onDestroy();
    }
}

