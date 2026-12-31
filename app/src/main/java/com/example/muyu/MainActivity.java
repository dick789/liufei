
package com.example.muyu;

import android.app.Activity;
import android.app.AlertDialog;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.media.AudioFormat;
import android.media.AudioManager;
import android.media.AudioTrack;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.InputType;
import android.view.Gravity;
import android.view.animation.ScaleAnimation;
import android.widget.Button;
import android.widget.EditText;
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
    private TextView criticalView;
    private TextView statusView;
    private TextView woodButton;
    private EditText speedInput;
    private Button autoButton;

    private long totalPoints;
    private long totalHits;
    private long sessionHits;
    private long sessionPoints;
    private long sessionCriticals;

    private int autoSpeed = 500;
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

            registerHits(autoSpeed);

            handler.postDelayed(this, 1000);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        prefs = getSharedPreferences("muyu_data", MODE_PRIVATE);

        totalPoints = prefs.getLong("total_points", 0);
        totalHits = prefs.getLong("total_hits", 0);
        autoSpeed = prefs.getInt("auto_speed", 500);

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

        TextView title = makeText(
                "死菲大师", 29, GOLD, true
        );
        title.setGravity(Gravity.CENTER);
        root.addView(title, matchWrap());

        TextView subtitle = makeText(
                "死菲死全 · 杀崔敬畏", 14, Color.LTGRAY, false
        );
        subtitle.setGravity(Gravity.CENTER);
        subtitle.setPadding(0, dp(8), 0, dp(25));
        root.addView(subtitle, matchWrap());

        LinearLayout stats = new LinearLayout(this);
        stats.setOrientation(LinearLayout.VERTICAL);
        stats.setPadding(dp(15), dp(15), dp(15), dp(15));
        stats.setBackground(roundBackground(CARD, 18));
        root.addView(stats, matchWrap());

        totalView = makeText("累计死菲：0", 25, GOLD, true);
        hitView = makeText("累计死伟：0 次", 17, Color.WHITE, false);
        sessionView = makeText("本次死菲：0 次", 17, Color.WHITE, false);
        scoreView = makeText("本次死伟：0", 17, Color.WHITE, false);
        criticalView = makeText("本次死全：0 次", 15, GOLD, false);

        stats.addView(totalView);
        stats.addView(hitView);
        stats.addView(sessionView);
        stats.addView(scoreView);
        stats.addView(criticalView);

        statusView = makeText(
                "自动死菲：未开启", 15, Color.LTGRAY, false
        );
        statusView.setGravity(Gravity.CENTER);
        statusView.setPadding(0, dp(20), 0, dp(12));
        root.addView(statusView, matchWrap());

        TextView speedTitle = makeText(
                "自动死菲速度（次/秒）", 17, GOLD, true
        );
        speedTitle.setGravity(Gravity.CENTER);
        root.addView(speedTitle, matchWrap());

        speedInput = new EditText(this);
        speedInput.setSingleLine(true);
        speedInput.setInputType(InputType.TYPE_CLASS_NUMBER);
        speedInput.setText(String.valueOf(autoSpeed));
        speedInput.setTextColor(Color.WHITE);
        speedInput.setHintTextColor(Color.GRAY);
        speedInput.setHint("请输入死菲速度");
        speedInput.setGravity(Gravity.CENTER);
        speedInput.setBackground(roundBackground(CARD, 12));

        root.addView(speedInput, buttonParams());

        Button applyButton = makeButton("应用速度设置");
        root.addView(applyButton, buttonParams());

        applyButton.setOnClickListener(v -> applySpeed());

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
        woodParams.topMargin = dp(15);
        woodParams.bottomMargin = dp(20);

        root.addView(woodButton, woodParams);

        woodButton.setOnClickListener(v -> {
            registerHits(1);
            animateWood();
            playWoodSound();
        });

        autoButton = makeButton("开启自动死菲");
        root.addView(autoButton, buttonParams());

        autoButton.setOnClickListener(v -> {
            if (autoRunning) {
                stopAuto();
            } else {
                startAuto();
            }
        });

        Button saveButton = makeButton("保存本次死菲");
        root.addView(saveButton, buttonParams());
        saveButton.setOnClickListener(v -> saveSession());

        Button historyButton = makeButton("查看历史死菲");
        root.addView(historyButton, buttonParams());
        historyButton.setOnClickListener(v -> showHistory());

        Button rankButton = makeButton("本地死菲排行榜");
        root.addView(rankButton, buttonParams());
        rankButton.setOnClickListener(v -> showRanking());

        Button clearButton = makeButton("清零累计死菲");
        root.addView(clearButton, buttonParams());
        clearButton.setOnClickListener(v -> confirmClear());
    }

    private void applySpeed() {

        String value = speedInput.getText().toString().trim();

        try {
            long number = Long.parseLong(value);

            if (number < 1 || number > 1000000) {
                Toast.makeText(
                        this,
                        "速度必须在1～1000000之间",
                        Toast.LENGTH_SHORT
                ).show();
                return;
            }

            autoSpeed = (int) number;

            prefs.edit()
                    .putInt("auto_speed", autoSpeed)
                    .apply();

            updateUI();

            Toast.makeText(
                    this,
                    "速度已设置为每秒 " + autoSpeed + " 次",
                    Toast.LENGTH_SHORT
            ).show();

        } catch (Exception e) {
            Toast.makeText(
                    this,
                    "请输入有效数字",
                    Toast.LENGTH_SHORT
            ).show();
        }
    }

    private void startAuto() {

        if (autoRunning) return;

        applySpeed();

        autoRunning = true;
        autoButton.setText("暂停自动死菲");

        handler.removeCallbacks(autoTask);
        handler.postDelayed(autoTask, 1000);

        updateUI();
    }

    private void stopAuto() {

        autoRunning = false;
        handler.removeCallbacks(autoTask);

        autoButton.setText("开启自动死菲");

        saveSession();
        updateUI();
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
    }

    private void updateUI() {

        if (totalView == null) return;

        totalView.setText("累计死菲：" + totalPoints);
        hitView.setText("累计死伟：" + totalHits + " 次");
        sessionView.setText("本次死菲：" + sessionHits + " 次");
        scoreView.setText("本次死伟：" + sessionPoints);
        criticalView.setText("本次死全：" + sessionCriticals + " 次");

        statusView.setText(
                autoRunning
                        ? "自动死菲：运行中，每秒" + autoSpeed + "次"
                        : "自动死菲：未开启，当前速度" + autoSpeed + "次/秒"
        );
    }

    private void animateWood() {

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
            int sampleRate = 22050;
            int length = 3000;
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

            AudioTrack track = new AudioTrack(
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

        if (sessionSaved || sessionHits == 0) return;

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

        } catch (Exception ignored) {
        }
    }

    private void showHistory() {

        if (records.length() == 0) {
            new AlertDialog.Builder(this)
                    .setTitle("死菲记录")
                    .setMessage("暂时没有历史死菲")
                    .setPositiveButton("关闭", null)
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

            text.append("死：")
                    .append(item.optLong("hits"))
                    .append(" 个菲\n");

            text.append("死伟：")
                    .append(item.optLong("points"))
                    .append("\n");

            text.append("死全：")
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
            text.append("还没有死菲榜记录");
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
                .setMessage("确定清零所有累计死菲和历史死菲吗？")
                .setNegativeButton("取消", null)
                .setPositiveButton("确定", (dialog, which) -> {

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

                    prefs.edit()
                            .putInt("auto_speed", autoSpeed)
                            .apply();

                    speedInput.setText(String.valueOf(autoSpeed));

                    updateUI();

                })
                .show();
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

    private GradientDrawable roundBackground(
            int color, int radius) {

        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(color);
        drawable.setCornerRadius(dp(radius));

        return drawable;
    }

    private int dp(float value) {

        return (int) (
                value * getResources()
                        .getDisplayMetrics().density + 0.5f
        );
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

