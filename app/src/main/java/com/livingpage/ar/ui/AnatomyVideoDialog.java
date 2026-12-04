package com.livingpage.ar.ui;

import android.app.Dialog;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.view.Window;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;

import androidx.annotation.NonNull;

import com.livingpage.ar.data.model.AnatomyTopic;

/**
 * Built-in 100% Offline Educational Physiology Video & Animation Player.
 * Renders real-time 30fps animated physiological processes for all 7 anatomy systems
 * with Play/Pause, timeline SeekBar, synchronized captions, and voice narration trigger.
 */
public class AnatomyVideoDialog extends Dialog {

    public interface OnSpeakListener {
        void onSpeak(String text);
        void onStopSpeak();
    }

    private final AnatomyTopic topic;
    private final OnSpeakListener speakListener;

    private VideoCanvasView canvasView;
    private SeekBar seekBar;
    private TextView tvPlayPause;
    private TextView tvTimeCaption;
    private TextView tvSubtitle;

    private boolean isPlaying = true;
    private float progress = 0f; // 0.0 to 1.0 (15-second educational loop)
    private static final float DURATION_SEC = 15.0f;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private long lastTickMs = 0L;

    public AnatomyVideoDialog(@NonNull Context context, AnatomyTopic topic, OnSpeakListener speakListener) {
        super(context);
        this.topic = topic;
        this.speakListener = speakListener;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        requestWindowFeature(Window.FEATURE_NO_TITLE);

        LinearLayout root = new LinearLayout(getContext());
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.parseColor("#0F172A"));
        root.setPadding(28, 24, 28, 24);

        // Header
        LinearLayout header = new LinearLayout(getContext());
        header.setOrientation(LinearLayout.HORIZONTAL);
        TextView title = new TextView(getContext());
        title.setText("🎬 Educational Video: " + topic.getName());
        title.setTextColor(Color.WHITE);
        title.setTextSize(15);
        title.setTypeface(null, android.graphics.Typeface.BOLD);
        LinearLayout.LayoutParams tLp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        title.setLayoutParams(tLp);

        TextView btnClose = new TextView(getContext());
        btnClose.setText("✕ Close");
        btnClose.setTextColor(Color.parseColor("#38BDF8"));
        btnClose.setTextSize(13);
        btnClose.setPadding(16, 4, 8, 4);
        btnClose.setOnClickListener(v -> dismiss());

        header.addView(title);
        header.addView(btnClose);
        root.addView(header);

        // Video Canvas
        canvasView = new VideoCanvasView(getContext(), topic.getId());
        LinearLayout.LayoutParams cLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 340);
        cLp.setMargins(0, 14, 0, 10);
        canvasView.setLayoutParams(cLp);
        root.addView(canvasView);

        // Subtitle / Narration Caption
        tvSubtitle = new TextView(getContext());
        tvSubtitle.setTextColor(Color.parseColor("#FDE047"));
        tvSubtitle.setTextSize(12);
        tvSubtitle.setPadding(8, 6, 8, 10);
        root.addView(tvSubtitle);

        // Controls Row
        LinearLayout controls = new LinearLayout(getContext());
        controls.setOrientation(LinearLayout.HORIZONTAL);

        tvPlayPause = new TextView(getContext());
        tvPlayPause.setText("⏸ Pause");
        tvPlayPause.setTextColor(Color.WHITE);
        tvPlayPause.setTextSize(12);
        tvPlayPause.setPadding(16, 10, 16, 10);
        tvPlayPause.setBackgroundColor(Color.parseColor("#0284C7"));
        tvPlayPause.setOnClickListener(v -> {
            isPlaying = !isPlaying;
            tvPlayPause.setText(isPlaying ? "⏸ Pause" : "▶ Play");
            if (!isPlaying && speakListener != null) speakListener.onStopSpeak();
        });

        seekBar = new SeekBar(getContext());
        seekBar.setMax(1000);
        LinearLayout.LayoutParams sLp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        sLp.setMargins(14, 0, 14, 0);
        seekBar.setLayoutParams(sLp);
        seekBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar sb, int p, boolean fromUser) {
                if (fromUser) progress = p / 1000f;
            }
            @Override public void onStartTrackingTouch(SeekBar sb) {}
            @Override public void onStopTrackingTouch(SeekBar sb) {}
        });

        tvTimeCaption = new TextView(getContext());
        tvTimeCaption.setText("0:00 / 0:15");
        tvTimeCaption.setTextColor(Color.parseColor("#94A3B8"));
        tvTimeCaption.setTextSize(11);

        controls.addView(tvPlayPause);
        controls.addView(seekBar);
        controls.addView(tvTimeCaption);
        root.addView(controls);

        setContentView(root);
        if (getWindow() != null) {
            getWindow().setLayout((int) (getContext().getResources().getDisplayMetrics().widthPixels * 0.86),
                    LinearLayout.LayoutParams.WRAP_CONTENT);
        }

        if (speakListener != null) {
            speakListener.onSpeak(topic.getName() + ". " + topic.getPrimaryFunction());
        }

        lastTickMs = System.currentTimeMillis();
        handler.post(frameLoop);
    }

    private final Runnable frameLoop = new Runnable() {
        @Override
        public void run() {
            long now = System.currentTimeMillis();
            float dt = (now - lastTickMs) / 1000f;
            lastTickMs = now;

            if (isPlaying) {
                progress += dt / DURATION_SEC;
                if (progress > 1.0f) progress -= 1.0f;
                seekBar.setProgress((int) (progress * 1000));
            }

            int sec = (int) (progress * DURATION_SEC);
            tvTimeCaption.setText(String.format("0:%02d / 0:15", sec));
            updateSubtitle(progress);
            canvasView.setProgress(progress);
            canvasView.invalidate();

            if (isShowing()) {
                handler.postDelayed(this, 33);
            }
        }
    };

    private void updateSubtitle(float p) {
        if (p < 0.33f) {
            tvSubtitle.setText("1/3 • Overview: " + topic.getOverview());
        } else if (p < 0.66f) {
            tvSubtitle.setText("2/3 • Function: " + topic.getPrimaryFunction());
        } else if (topic.getVitalFacts() != null && !topic.getVitalFacts().isEmpty()) {
            tvSubtitle.setText("3/3 • Key Fact: " + topic.getVitalFacts().get(0));
        }
    }

    @Override
    public void dismiss() {
        handler.removeCallbacks(frameLoop);
        if (speakListener != null) speakListener.onStopSpeak();
        super.dismiss();
    }

    /**
     * Animated Physiological Simulation Canvas for all 7 organs.
     */
    private static class VideoCanvasView extends View {
        private final String organId;
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path path = new Path();
        private float progress = 0f;

        VideoCanvasView(Context context, String organId) {
            super(context);
            this.organId = organId != null ? organId : "heart";
        }

        void setProgress(float p) {
            this.progress = p;
        }

        @Override
        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            int w = getWidth(), h = getHeight();
            canvas.drawColor(Color.parseColor("#020617"));

            // Subtle grid
            paint.setColor(Color.parseColor("#1E293B"));
            paint.setStrokeWidth(1.5f);
            for (int x = 0; x < w; x += 48) canvas.drawLine(x, 0, x, h, paint);
            for (int y = 0; y < h; y += 48) canvas.drawLine(0, y, w, y, paint);

            float cx = w * 0.5f, cy = h * 0.5f;
            float phase = progress * 6.28318f * 4f;

            switch (organId) {
                case "heart":
                    drawHeartSim(canvas, cx, cy, phase);
                    break;
                case "lungs":
                    drawLungsSim(canvas, cx, cy, phase);
                    break;
                case "brain":
                    drawBrainSim(canvas, cx, cy, phase);
                    break;
                default:
                    drawOrganFlowSim(canvas, cx, cy, phase, organId);
                    break;
            }
        }

        private void drawHeartSim(Canvas c, float cx, float cy, float phase) {
            float beat = 1.0f + 0.09f * (float) Math.abs(Math.sin(phase));
            // Vessels
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(16f);
            paint.setColor(Color.parseColor("#EF4444"));
            c.drawLine(cx + 15, cy - 20, cx + 15, cy - 110, paint);
            paint.setColor(Color.parseColor("#3B82F6"));
            c.drawLine(cx - 45, cy - 20, cx - 45, cy - 105, paint);

            // Pulsing chambers
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(Color.parseColor("#DC2626"));
            c.drawOval(new RectF(cx - 70 * beat, cy - 50 * beat, cx + 70 * beat, cy + 85 * beat), paint);

            // Flowing blood cells
            for (int i = 0; i < 6; i++) {
                float t = ((progress * 4f + i / 6f) % 1f);
                paint.setColor(Color.parseColor("#FCA5A5"));
                c.drawCircle(cx + 15, cy - 20 - t * 90, 6f, paint);
                paint.setColor(Color.parseColor("#93C5FD"));
                c.drawCircle(cx - 45, cy - 105 + t * 90, 6f, paint);
            }
        }

        private void drawLungsSim(Canvas c, float cx, float cy, float phase) {
            float breath = 1.0f + 0.10f * (float) Math.sin(phase * 0.6f);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(14f);
            paint.setColor(Color.parseColor("#CBD5E1"));
            c.drawLine(cx, cy - 110, cx, cy - 30, paint);
            c.drawLine(cx, cy - 30, cx - 50, cy, paint);
            c.drawLine(cx, cy - 30, cx + 50, cy, paint);

            paint.setStyle(Paint.Style.FILL);
            paint.setColor(Color.parseColor("#F472B6"));
            c.drawOval(new RectF(cx - 125 * breath, cy - 60 * breath, cx - 18, cy + 95 * breath), paint);
            c.drawOval(new RectF(cx + 18, cy - 60 * breath, cx + 125 * breath, cy + 95 * breath), paint);

            // O2 molecules entering
            for (int i = 0; i < 4; i++) {
                float t = ((progress * 3f + i / 4f) % 1f);
                paint.setColor(Color.parseColor("#38BDF8"));
                c.drawCircle(cx, cy - 110 + t * 90, 5f, paint);
            }
        }

        private void drawBrainSim(Canvas c, float cx, float cy, float phase) {
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(Color.parseColor("#F9A8D4"));
            c.drawOval(new RectF(cx - 110, cy - 85, cx + 110, cy + 75), paint);

            // Synaptic neural impulses firing
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(3f);
            paint.setColor(Color.parseColor("#38BDF8"));
            for (int i = 0; i < 5; i++) {
                float r = ((progress * 5f + i * 0.2f) % 1f) * 95f;
                paint.setAlpha((int) (255 * (1f - r / 95f)));
                c.drawCircle(cx + (i - 2) * 32, cy - 10 + (i % 2) * 20, r * 0.45f, paint);
            }
            paint.setAlpha(255);
        }

        private void drawOrganFlowSim(Canvas c, float cx, float cy, float phase, String id) {
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(18f);
            int col = "kidneys".equals(id) ? Color.parseColor("#B91C1C")
                    : ("skeleton".equals(id) ? Color.parseColor("#E2E8F0")
                    : Color.parseColor("#FB923C"));
            paint.setColor(col);

            path.reset();
            path.moveTo(cx - 120, cy + (float) Math.sin(phase) * 14f);
            path.cubicTo(cx - 40, cy - 80, cx + 40, cy + 80, cx + 120, cy - (float) Math.sin(phase) * 14f);
            c.drawPath(path, paint);

            paint.setStyle(Paint.Style.FILL);
            paint.setColor(Color.parseColor("#38BDF8"));
            for (int i = 0; i < 6; i++) {
                float t = ((progress * 3f + i / 6f) % 1f);
                float px = (cx - 120) + t * 240;
                float py = cy + (float) Math.sin(t * Math.PI * 2f + phase) * 25f;
                c.drawCircle(px, py, 7f, paint);
            }
        }
    }
}
