package com.example.muyu;

import android.app.*;
import android.os.*;
import android.media.*;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.*;

import org.json.JSONArray;
import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.*;

public class MainActivity extends Activity {

    private final Handler handler =
            new Handler(Looper.getMainLooper());

    private Random random = new Random();

    private android.content.SharedPreferences prefs;

    private TextView countView;
    private TextView sessionView;
    private TextView effectView;
    private TextView statusView;

    private Button autoButton;

    private long totalCount = 0;
    private long sessionScore = 0;
    private long sessionClicks = 0;

    private boolean autoRunning = false;
    private boolean sessionSaved = false;

    private AudioTrack audioTrack;

    private final int BG = Color.rgb(25, 23, 20);
    private final int GOLD = Color.rgb(218, 175, 79);
    private final int WHITE = Color.WHITE;

    private final Runnable autoTask = new Runnable() {
        @Override
        public void run() {
            if (!autoRunning) return;

            registerHit();

            handler.postDelayed(this, 1000);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        getWindow().setStatusBarColor(BG);
        getWindow().setNavigationBarColor(BG);

        prefs = getSharedPreferences(
                "muyu_data",
                MODE_PRIVATE
        );

        totalCount = prefs.getLong("total", 0);

        buildUI();
        updateUI();
    }

    private int dp(int value) {
        return (int) (
                value * getResources()
                .getDisplayMetrics().density
        );
    }

    private TextView makeText(
            String value,
            int size,
            int color,
            boolean bold
    ) {
        TextView text = new TextView(this);

        text.setText(value);
        text.setTextSize(size);
        text.setTextColor(color);
        text.setGravity(Gravity.CENTER);

        if (bold) {
            text.setTypeface(
                    null,
                    android.graphics.Typeface.BOLD
            );
        }

        return text;
    }

    private Button makeButton(
            String value,
            int color
    ) {
        Button button = new Button(this);

        button.setText(value);
        button.setTextSize(17);
        button.setAllCaps(false);
        button.setTextColor(Color.BLACK);

        GradientDrawable shape =
                new GradientDrawable();

        shape.setColor(color);
        shape.setCornerRadius(dp(16));

        button.setBackground(shape);

        return button;
    }

    private void addSpace(
            LinearLayout parent,
            int height
    ) {
        View space = new View(this);

        parent.addView(
                space,
                new LinearLayout.LayoutParams(
                        1,
                        dp(height)
                )
        );
    }

    private void buildUI() {

        ScrollView scroll = new ScrollView(this);

        LinearLayout root = new LinearLayout(this);

        root.setOrientation(
                LinearLayout.VERTICAL
        );

        root.setGravity(Gravity.CENTER);
        root.setPadding(
                dp(22),
                dp(25),
                dp(22),
                dp(25)
        );

        root.setBackgroundColor(BG);

        scroll.setFillViewport(true);
        scroll.addView(root);

        setContentView(scroll);

        TextView title = makeText(
                "电子刘菲",
                30,
                GOLD,
                true
        );

        root.addView(title);

        addSpace(root, 25);

        countView = makeText(
                "0",
                58,
                GOLD,
                true
        );

        root.addView(countView);

        TextView label = makeText(
                "累计死菲次数",
                15,
                WHITE,
                false
        );

        root.addView(label);

        addSpace(root, 12);

        sessionView = makeText(
                "本次死菲：0",
                15,
                Color.LTGRAY,
                false
        );

        root.addView(sessionView);

        effectView = makeText(
                "",
                22,
                GOLD,
                true
        );

        root.addView(effectView);

        addSpace(root, 25);

        Button hitButton = makeButton(
                "死菲数量  +1",
                GOLD
        );

        LinearLayout.LayoutParams hitParams =
                new LinearLayout.LayoutParams(
                        -1,
                        dp(75)
                );

        root.addView(hitButton, hitParams);

        hitButton.setOnClickListener(v -> {
            registerHit();
        });

        addSpace(root, 15);

        autoButton = makeButton(
                "开始自动死菲",
                Color.rgb(100, 190, 110)
        );

        root.addView(
                autoButton,
                new LinearLayout.LayoutParams(
                        -1,
                        dp(58)
                )
        );

        autoButton.setOnClickListener(v -> {
            if (autoRunning) {
                stopAuto();
            } else {
                startAuto();
            }
        });

        addSpace(root, 12);

        statusView = makeText(
                "自动死菲：未启动",
                13,
                Color.LTGRAY,
                false
        );

        root.addView(statusView);

        addSpace(root, 20);

        LinearLayout row = new LinearLayout(this);

        row.setOrientation(
                LinearLayout.HORIZONTAL
        );

        Button historyButton = makeButton(
                "死菲记录",
                Color.rgb(210, 210, 210)
        );

        Button rankingButton = makeButton(
                "死菲榜",
                Color.rgb(210, 210, 210)
        );

        row.addView(
                historyButton,
                new LinearLayout.LayoutParams(
                        0,
                        dp(55),
                        1
                )
        );

        row.addView(
                rankingButton,
                new LinearLayout.LayoutParams(
                        0,
                        dp(55),
                        1
                )
        );

        root.addView(row);

        historyButton.setOnClickListener(v -> {
            showRecords(false);
        });

        rankingButton.setOnClickListener(v -> {
            showRecords(true);
        });

        addSpace(root, 15);

        Button resetButton = makeButton(
                "清零累计死菲",
                Color.rgb(180, 95, 85)
        );

        root.addView(
                resetButton,
                new LinearLayout.LayoutParams(
                        -1,
                        dp(52)
                )
        );

        resetButton.setOnClickListener(v -> {
            confirmReset();
        });
    }

    private void registerHit() {

        long gained = 1;

        sessionClicks++;

        // 5% 概率触发暴击，额外增加 10
        boolean critical =
                random.nextInt(100) < 5;

        if (critical) {
            gained += 10;
        }

        totalCount += gained;
        sessionScore += gained;

        sessionSaved = false;

        prefs.edit()
                .putLong("total", totalCount)
                .apply();

        updateUI();

        playWoodSound();
        animateCount();

        if (critical) {
            showCritical();
        }
    }

    private void updateUI() {

        countView.setText(
                String.format(
                        Locale.getDefault(),
                        "%,d",
                        totalCount
                )
        );

        sessionView.setText(
                "本次死菲：" + sessionClicks
                + "    本次死全：" + sessionScore
        );
    }

    private void startAuto() {

        if (autoRunning) return;

        autoRunning = true;

        autoButton.setText(
                "暂停自动死菲"
        );

        statusView.setText(
                "自动死菲：运行中，每秒一次"
        );

        handler.postDelayed(
                autoTask,
                1000
        );
    }

    private void stopAuto() {

        autoRunning = false;

        handler.removeCallbacks(autoTask);

        autoButton.setText(
                "开始自动死菲"
        );

        statusView.setText(
                "自动死菲：已暂停"
        );
    }

    private void playWoodSound() {

        try {
            final int sampleRate = 22050;
            final int length = 2800;

            short[] samples = new short[length];

            for (int i = 0; i < length; i++) {

                double t = i / (double) sampleRate;

                double decay = Math.exp(-25 * t);

                double wave =
                        0.65 * Math.sin(2 * Math.PI * 330 * t)
                        + 0.25 * Math.sin(2 * Math.PI * 660 * t)
                        + 0.10 * Math.sin(2 * Math.PI * 990 * t);

                double noise = 0;

                if (i < 150) {
                    noise =
                            (random.nextDouble() * 2 - 1)
                            * 0.10
                            * Math.exp(-i / 25.0);
                }

                double value =
                        (wave * decay + noise) * 0.8;

                samples[i] = (short) (
                        Math.max(-1, Math.min(1, value))
                        * Short.MAX_VALUE
                );
            }

            if (audioTrack != null) {
                audioTrack.stop();
                audioTrack.release();
                audioTrack = null;
            }

            audioTrack = new AudioTrack(
                    AudioManager.STREAM_MUSIC,
                    sampleRate,
                    AudioFormat.CHANNEL_OUT_MONO,
                    AudioFormat.ENCODING_PCM_16BIT,
                    samples.length * 2,
                    AudioTrack.MODE_STATIC
            );

            audioTrack.write(
                    samples,
                    0,
                    samples.length
            );

            audioTrack.play();

            AudioTrack current = audioTrack;

            handler.postDelayed(() -> {
                if (audioTrack == current) {
                    current.release();
                    audioTrack = null;
                }
            }, 200);

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void animateCount() {

        countView.animate().cancel();

        countView.setScaleX(1f);
        countView.setScaleY(1f);

        countView.animate()
                .scaleX(1.15f)
                .scaleY(1.15f)
                .setDuration(90)
                .withEndAction(() -> {
                    countView.animate()
                            .scaleX(1f)
                            .scaleY(1f)
                            .setDuration(90)
                            .start();
                })
                .start();
    }

    private void showCritical() {

        effectView.setText("暴力死菲！+10");

        effectView.setAlpha(1f);
        effectView.setTranslationY(0);

        effectView.animate().cancel();

        effectView.animate()
                .translationY(-dp(25))
                .alpha(0f)
                .setDuration(800)
                .withEndAction(() -> {
                    effectView.setText("");
                    effectView.setAlpha(1f);
                    effectView.setTranslationY(0);
                })
                .start();
    }

    private JSONArray readArray(String key) {

        try {
            return new JSONArray(
                    prefs.getString(key, "[]")
            );
        } catch (Exception e) {
            return new JSONArray();
        }
    }

    private void saveSession() {

        if (sessionClicks == 0 || sessionSaved) {
            return;
        }

        try {

            JSONObject record = new JSONObject();

            String time = new SimpleDateFormat(
                    "yyyy-MM-dd HH:mm",
                    Locale.getDefault()
            ).format(new Date());

            record.put("time", time);
            record.put("score", sessionScore);
            record.put("clicks", sessionClicks);

            JSONArray history = readArray("history");

            history.put(record);

            while (history.length() > 30) {
                history.remove(0);
            }

            JSONArray oldRanking =
                    readArray("ranking");

            ArrayList<JSONObject> list =
                    new ArrayList<>();

            for (int i = 0;
                 i < oldRanking.length();
                 i++) {

                JSONObject obj =
                        oldRanking.optJSONObject(i);

                if (obj != null) {
                    list.add(obj);
                }
            }

            list.add(record);

            list.sort((a, b) ->
                    Long.compare(
                            b.optLong("score"),
                            a.optLong("score")
                    )
            );

            JSONArray ranking = new JSONArray();

            for (int i = 0;
                 i < Math.min(10, list.size());
                 i++) {

                ranking.put(list.get(i));
            }

            prefs.edit()
                    .putString("history", history.toString())
                    .putString("ranking", ranking.toString())
                    .apply();

            sessionSaved = true;

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void showRecords(boolean rankingMode) {

        String key = rankingMode
                ? "ranking"
                : "history";

        JSONArray records = readArray(key);

        StringBuilder message = new StringBuilder();

        if (records.length() == 0) {

            message.append("暂时没有记录。");

        } else {

            for (int n = 0;
                 n < records.length();
                 n++) {

                int i = rankingMode
                        ? n
                        : records.length() - 1 - n;

                JSONObject item =
                        records.optJSONObject(i);

                if (item == null) continue;

                message.append(n + 1)
                        .append(". ")
                        .append(item.optString("time"))
                        .append("\n死菲：")
                        .append(item.optLong("clicks"))
                        .append(" 次")
                        .append("    死全：")
                        .append(item.optLong("score"))
                        .append("\n\n");
            }
        }

        new AlertDialog.Builder(this)
                .setTitle(
                        rankingMode
                                ? "本地死菲榜 TOP 10"
                                : "历史死菲记录"
                )
                .setMessage(message.toString())
                .setPositiveButton("关闭", null)
                .show();
    }

    private void confirmReset() {

        new AlertDialog.Builder(this)
                .setTitle("清零死菲数据")
                .setMessage(
                        "确定清零死菲次数和本次死全吗？"
                        + "\n死菲记录及死菲榜会保留。"
                )
                .setNegativeButton("取消", null)
                .setPositiveButton("确定", (d, w) -> {

                    totalCount = 0;
                    sessionScore = 0;
                    sessionClicks = 0;

                    prefs.edit()
                            .putLong("total", 0)
                            .apply();

                    updateUI();

                })
                .show();
    }

    @Override
    protected void onDestroy() {

        stopAuto();
        saveSession();

        if (audioTrack != null) {

            try {
                audioTrack.stop();
                audioTrack.release();
            } catch (Exception ignored) {
            }

            audioTrack = null;
        }

        super.onDestroy();
    }
}