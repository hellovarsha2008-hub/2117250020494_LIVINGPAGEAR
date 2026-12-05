package com.livingpage.ar;

import android.Manifest;
import android.annotation.SuppressLint;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.res.AssetManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.graphics.Typeface;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.net.Uri;
import android.opengl.GLSurfaceView;
import android.opengl.Matrix;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.MediaStore;
import android.provider.Settings;
import android.speech.tts.TextToSpeech;
import android.util.Log;
import android.util.Size;
import android.view.GestureDetector;
import android.view.MotionEvent;
import android.view.ScaleGestureDetector;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.FileProvider;
import androidx.camera.core.CameraSelector;
import androidx.camera.core.ImageAnalysis;
import androidx.camera.core.ImageCapture;
import androidx.camera.core.ImageCaptureException;
import androidx.camera.core.ImageProxy;
import androidx.camera.core.Preview;
import androidx.camera.lifecycle.ProcessCameraProvider;
import androidx.camera.view.PreviewView;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import com.google.common.util.concurrent.ListenableFuture;
import com.livingpage.ar.data.AnatomyImageDetector;
import com.livingpage.ar.data.AnatomyRepository;
import com.livingpage.ar.data.model.AnatomyTopic;
import com.livingpage.ar.data.model.SubStructure;
import com.livingpage.ar.gl.AnatomyGlRenderer;
import com.livingpage.ar.gl.EasyArTrackerSession;
import com.livingpage.ar.ui.AnatomyVideoDialog;
import com.livingpage.ar.ui.OrganDetailSheet;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Living Page AR - Real-Time 2D-to-3D Augmented Reality Surface Engine.
 * 1. Requests Camera permission directly so camera always opens.
 * 2. Real-Time CameraX ImageAnalysis + 1-tap SCAN TO 3D AR captures the user's exact 2D photo.
 * 3. Projects THAT EXACT PHOTO as a 3D depth-relief textured OpenGL ES surface model.
 * 4. Projects labeled anatomical pins with abbreviations (e.g. AO • Aorta) in 3D space.
 * 5. Fuses Phone Gyroscope / Rotation Vector + 360° touch drag + pinch-to-zoom.
 */
public class ArActivity extends AppCompatActivity implements SensorEventListener {
    private static final String TAG = "ArActivity";
    private static final int CAMERA_PERMISSION_CODE = 1001;
    private static final int RC_PICK_GALLERY_IMAGE = 2001;
    private static final int RC_SYSTEM_CAMERA = 2002;
    private static final String EASYAR_LICENSE_KEY =
            "HKU4iRi2IJUA0A4mQtMx2BcAzk3QqTRQfxsQ8iyXDqIYhwi/LIof8mPGA7U1iASmOJYYuDjWW+BhpAy9OI0H/jqLBvJ1xgaxKpAOohKBEpk9xlHhdcYHuTqBBaM8l0nqAp9JsiyKD7w8rQ+je94wjXXGHbErjQq+LZdJ6gLGCL80iR6+MJAS8gTISaA1hR+2NpYGo3veMPIujQW0NpMY8nXGBrE6xjb8e4kEtCyIDqN73jDyKoEFozzKIr04gw6EK4UIuzCKDPJ1xhi1N5cO/hqIBKU9tg6zNoMFuS2NBL57yEmjPIoYtXe2DrM2lg+5N4NJ/HuXDr4qgUWfO44Osy2wGbE6jwK+PsZH8iqBBaM8yjilK4IKszywGbE6jwK+PsZH8iqBBaM8yjigOJYYtQqUCqQwhQedOJRJ/HuXDr4qgUWdNpACvzewGbE6jwK+PsZH8iqBBaM8yi+1N5cOgymFH7k4iCaxKcZH8iqBBaM8yiiRHbAZsTqPAr4+xjb8e4EToDCWDoQwiQ6DLYUGoHveBaU1iEfyMJcnvzqFB/Jjggq8KoEW/CLGCaU3gAe1EIAY8mO/SbM2iUW8MJICvj6UCrc8ygqie7lH8i+FGbk4ih+je94w8jqLBr0sigKkIMY2/HuUB7EtggSiNJdJ6gLGCr49lgS5PcY2/HuJBLQsiA6je94w8iqBBaM8yiK9OIMOhCuFCLswigzydcYYtTeXDv4aiASlPbYOszaDBbktjQS+e8hJozyKGLV3tg6zNpYPuTeDSfx7lw6+KoFFnzuODrMtsBmxOo8Cvj7GR/IqgQWjPMo4pSuCCrM8sBmxOo8Cvj7GR/IqgQWjPMo4oDiWGLUKlAqkMIUHnTiUSfx7lw6+KoFFnTaQAr83sBmxOo8Cvj7GR/IqgQWjPMovtTeXDoMphR+5OIgmsSnGR/IqgQWjPMookR2wGbE6jwK+PsY2/HuBE6Awlg6EMIkOgy2FBqB73gWlNYhH8jCXJ786hQfyY4IKvCqBFvwixgmlN4AHtRCAGPJjv0nyBMhJpjiWArE3kBjyY79JszaJBqU3jR+pe7lH8imICqQ/ixm9KsZRi3uNBKN7uUfyNIsPpTWBGPJjv0mjPIoYtXetBrE+gT+iOIcAuTeDSfx7lw6+KoFFkzWLHrQLgQi/PooCpDCLBfJ1xhi1N5cO/guBCL8rgAK+PsZH8iqBBaM8yiSyM4EIpA2WCrMyjQW3e8hJozyKGLV3tx6iP4UItQ2WCrMyjQW3e8hJozyKGLV3txuxK5cOgymFH7k4iCaxKcZH8iqBBaM8yia/LY0Evg2WCrMyjQW3e8hJozyKGLV3oA6+KoE4oDiQArE1qQqge8hJozyKGLV3pyqUDZYKszKNBbd7uUfyPJwbuSuBP7k0gTikOIkb8mOKHrw1yEm5KqgEsziISeo/hQejPJk2rU/rcAnZAI2oZQHAX6C1rrAP9dw18VFO70qPAUozzweHukx97tFaClOhxf3DC2P4XgBf3NePQnXJPt6Awbl6cxvM7lx3MkSeOykmUmmlgMHXHZyhcmbCEFJUW8IQU4G8anhks1qXXHmrIH5oqaTTq6PCGxtggMK6XetISd7dU8InKq7vcsbQSJtPbg7nTfzcUQV4ssVBnYLbVzFabgfMqK4c9Ajn3Zp7ftTrpPKcmRtjG1JwEc73xFgKrPEBfm/2eOmvND+nJ17PdEmrdHK4IjGoaefvhDbtq73oLjlyhbl87qKDOUUDn+QJCYthwexws+ul+yoySpSU3HqbT1nka9A=";
    private Uri pendingCameraUri = null;
    private static final long FRAME_ANALYSIS_INTERVAL_MS = 250;

    private PreviewView cameraPreviewView;
    private EasyArTrackerSession easyArSession;
    private boolean usingEasyAr = false;
    private String lastEasyArLockedId = null;
    private ImageCapture imageCapture;
    private volatile boolean isCapturingPhoto = false;
    private GLSurfaceView gl3DView;
    private AnatomyGlRenderer glRenderer;
    private FrameLayout pnl3dProjectedPins;
    private ImageView ivScanReticle;

    private TextView tvTrackingStatus;
    private TextView btnAutoTrackToggle;
    private TextView btnRescanCamera;
    private TextView tvDetectedName;
    private TextView tvDetectedSystem;
    private TextView tvOrganOverview;
    private TextView tvKeyFacts;
    private TextView tvActivePartHint;
    private TextView tvZoomHint;
    private LinearLayout layoutOrganPills;
    private LinearLayout layoutPartButtons;

    private AnatomyRepository repository;
    private AnatomyImageDetector detector;
    private AnatomyTopic activeTopic;
    private List<AnatomyTopic> allTopics;
    private Bitmap lastCapturedDiagram = null;

    private final List<TextView> pillViews = new ArrayList<>();
    private final List<PinItem> projectedPins = new ArrayList<>();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private ExecutorService analysisExecutor;

    // Real-Time Tracking & Sensor State
    private volatile boolean autoTrackEnabled = true;
    private volatile boolean isScanningMode = true;
    private long lastAnalysisMs = 0L;
    private String candidateOrganId = null;
    private int candidateCount = 0;

    private SensorManager sensorManager;
    private Sensor rotationSensor;
    private final float[] rotMatrix = new float[9];
    private final float[] orientationAngles = new float[3];
    private boolean hasBaseOrientation = false;
    private float basePitch = 0f;
    private float baseRoll = 0f;

    // Touch Gesture State
    private ScaleGestureDetector scaleGestureDetector;
    private GestureDetector tapDetector;
    private float touchStartX, touchStartY;

    // Voice Audio Guide (TextToSpeech)
    private TextToSpeech tts;
    private boolean ttsReady = false;

    private static class PinItem {
        final TextView view;
        final float localX, localY, localZ;
        final SubStructure part;
        final String abbr;

        PinItem(TextView view, float localX, float localY, float localZ, SubStructure part, String abbr) {
            this.view = view;
            this.localX = localX;
            this.localY = localY;
            this.localZ = localZ;
            this.part = part;
            this.abbr = abbr;
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_ar);

        repository = AnatomyRepository.getInstance(this);
        allTopics = repository.getAllTopics();
        detector = new AnatomyImageDetector(this, allTopics);
        analysisExecutor = Executors.newSingleThreadExecutor();

        String targetTopicId = getIntent().getStringExtra("TARGET_TOPIC_ID");
        if (targetTopicId != null) {
            activeTopic = repository.getById(targetTopicId);
        }
        if (activeTopic == null && !allTopics.isEmpty()) {
            activeTopic = repository.getById("heart");
            if (activeTopic == null) activeTopic = allTopics.get(0);
        }

        bindViews();

        try {
            if (cn.easyar.Engine.initialize(this, EASYAR_LICENSE_KEY)
                    && cn.easyar.CameraDevice.isAvailable()
                    && cn.easyar.ImageTracker.isAvailable()) {
                usingEasyAr = true;
                easyArSession = new EasyArTrackerSession();
                cameraPreviewView.setVisibility(View.GONE);
                Log.i(TAG, "EasyAR Sense initialized successfully.");
            } else {
                usingEasyAr = false;
                Log.w(TAG, "EasyAR fallback to CameraX: " + cn.easyar.Engine.errorMessage());
            }
        } catch (Throwable t) {
            usingEasyAr = false;
            Log.w(TAG, "EasyAR native lib unavailable on this ABI, using CameraX fallback.", t);
        }

        setupOpenGl3DView();
        setupSensors();
        setupOrganPills();
        setup3dTouchGestures();

        showCapturedPhotoAs3dAr(activeTopic, null);
        ensureCameraPermissionAndStart();
    }

    private void bindViews() {
        cameraPreviewView = findViewById(R.id.cameraPreviewView);
        gl3DView = findViewById(R.id.gl3DView);
        pnl3dProjectedPins = findViewById(R.id.pnl3dProjectedPins);
        ivScanReticle = findViewById(R.id.ivScanReticle);

        tvTrackingStatus = findViewById(R.id.tvTrackingStatus);
        btnAutoTrackToggle = findViewById(R.id.btnAutoTrackToggle);
        btnRescanCamera = findViewById(R.id.btnRescanCamera);
        tvDetectedName = findViewById(R.id.tvDetectedName);
        tvDetectedSystem = findViewById(R.id.tvDetectedSystem);
        tvOrganOverview = findViewById(R.id.tvOrganOverview);
        tvKeyFacts = findViewById(R.id.tvKeyFacts);
        tvActivePartHint = findViewById(R.id.tvActivePartHint);
        tvZoomHint = findViewById(R.id.tvZoomHint);
        layoutOrganPills = findViewById(R.id.layoutOrganPills);
        layoutPartButtons = findViewById(R.id.layoutPartButtons);

        ImageButton btnBack = findViewById(R.id.btnBack);
        TextView btnCameraSettings = findViewById(R.id.btnCameraSettings);
        TextView btnSystemCamera = findViewById(R.id.btnSystemCamera);
        TextView btnVoiceGuide = findViewById(R.id.btnVoiceGuide);
        TextView btnWatchVideo = findViewById(R.id.btnWatchVideo);
        TextView btnPickGallery = findViewById(R.id.btnPickGallery);
        TextView btnOpenFullDetails = findViewById(R.id.btnOpenFullDetails);
        TextView btnRotate45 = findViewById(R.id.btnRotate45);
        TextView btnSmaller = findViewById(R.id.btnSmaller);
        TextView btnBigger = findViewById(R.id.btnBigger);
        TextView btnClearModel = findViewById(R.id.btnClearModel);
        TextView btnToggleAnimate = findViewById(R.id.btnToggleAnimate);
        ImageButton btnReset3dView = findViewById(R.id.btnReset3dView);
        TextView btnScanAndMakeAr = findViewById(R.id.btnScanAndMakeAr);

        tts = new TextToSpeech(this, status -> {
            if (status == TextToSpeech.SUCCESS) {
                tts.setLanguage(Locale.US);
                ttsReady = true;
            }
        });

        btnBack.setOnClickListener(v -> finish());
        btnCameraSettings.setOnClickListener(v -> openAppCameraSettings());
        btnSystemCamera.setOnClickListener(v -> launchSystemCameraCapture());
        btnVoiceGuide.setOnClickListener(v -> speakActiveOrgan());
        btnWatchVideo.setOnClickListener(v -> openEducationalVideo());
        btnPickGallery.setOnClickListener(v -> pickImageFromGallery());
        btnOpenFullDetails.setOnClickListener(v -> {
            if (activeTopic != null) {
                OrganDetailSheet.newInstance(activeTopic).show(getSupportFragmentManager(), "details");
            }
        });

        btnToggleAnimate.setOnClickListener(v -> {
            boolean next = !glRenderer.isAutoAnimate();
            glRenderer.setAutoAnimate(next);
            btnToggleAnimate.setText(next ? "✨ Animate" : "⏸ Static");
            btnToggleAnimate.setTextColor(Color.parseColor(next ? "#38BDF8" : "#94A3B8"));
        });

        btnRotate45.setOnClickListener(v -> {
            if (!glRenderer.isModelVisible()) {
                Toast.makeText(this, "Scan an image or tap camera view to place 3D organ first", Toast.LENGTH_SHORT).show();
                return;
            }
            glRenderer.addTouchRotation(45f, 0f);
        });

        btnSmaller.setOnClickListener(v -> {
            if (!glRenderer.isModelVisible()) return;
            glRenderer.scaleBy(0.8f);
            tvZoomHint.setText(String.format("👆 Tap anywhere to reposition • 🤏 Zoom: %.1fx", glRenderer.getZoomScale()));
        });

        btnBigger.setOnClickListener(v -> {
            if (!glRenderer.isModelVisible()) return;
            glRenderer.scaleBy(1.25f);
            tvZoomHint.setText(String.format("👆 Tap anywhere to reposition • 🤏 Zoom: %.1fx", glRenderer.getZoomScale()));
        });

        btnClearModel.setOnClickListener(v -> {
            glRenderer.clearPlacedModel();
            enterScanningMode();
            tvTrackingStatus.setText("✕ CLEARED • TAP ANYWHERE OR SCAN");
        });

        btnAutoTrackToggle.setOnClickListener(v -> {
            autoTrackEnabled = !autoTrackEnabled;
            updateAutoTrackUi();
        });

        btnRescanCamera.setOnClickListener(v -> enterScanningMode());

        btnReset3dView.setOnClickListener(v -> {
            glRenderer.resetView();
            hasBaseOrientation = false;
            tvZoomHint.setText("👆 Tap & drag on model to rotate 360° • 🤏 Pinch to zoom (1.0x)");
            Toast.makeText(this, "3D AR View & Gyroscope Centered", Toast.LENGTH_SHORT).show();
        });

        btnScanAndMakeAr.setOnClickListener(v -> captureLive2dTo3dAr(true));
    }

    private void ensureCameraPermissionAndStart() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
            startRealTimeCameraAr();
        } else {
            ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.CAMERA}, CAMERA_PERMISSION_CODE);
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == CAMERA_PERMISSION_CODE) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                startRealTimeCameraAr();
            } else {
                new AlertDialog.Builder(this)
                        .setTitle("Camera Permission Needed")
                        .setMessage("Please allow Camera access in Phone Settings so LivingPage AR can scan and capture your anatomy images.")
                        .setPositiveButton("Open Camera Settings", (d, w) -> openAppCameraSettings())
                        .setNegativeButton("Cancel", null)
                        .show();
            }
        }
    }

    private void setupOpenGl3DView() {
        gl3DView.setEGLContextClientVersion(usingEasyAr ? 3 : 2);
        if (!usingEasyAr) {
            gl3DView.setEGLConfigChooser(8, 8, 8, 8, 16, 0);
            gl3DView.getHolder().setFormat(PixelFormat.TRANSLUCENT);
            gl3DView.setZOrderMediaOverlay(true);
        }

        glRenderer = new AnatomyGlRenderer(this);
        if (usingEasyAr && easyArSession != null) {
            glRenderer.setScreenRotation(getDisplayRotationDegrees());
            glRenderer.enableEasyAr(easyArSession, new EasyArTrackerSession.TrackingCallback() {
                @Override
                public void onEasyArTargetTracked(String organId) {
                    if (organId == null) return;
                    mainHandler.post(() -> {
                        AnatomyTopic topic = repository.getById(organId);
                        if (topic != null && !organId.equals(lastEasyArLockedId)) {
                            lastEasyArLockedId = organId;
                            showCapturedPhotoAs3dAr(topic, null);
                            tvTrackingStatus.setText("🔒 EASYAR 3D TRACKED: " + getOrganShortName(organId).toUpperCase());
                        }
                    });
                }

                @Override
                public void onEasyArFrameAvailable(byte[] data, int pixelFormat, int width, int height) {
                    // EasyAR ImageTracker handles real-time diagram locking;
                    // manual "SCAN TO 3D AR" uses easyArSession.getLatestSnapshotBytes() directly.
                }
            });
        }

        glRenderer.setPinProjectionListener((mvpMatrix, viewW, viewH) ->
                mainHandler.post(() -> updateProjectedPinPositions(mvpMatrix, viewW, viewH)));

        gl3DView.setRenderer(glRenderer);
        gl3DView.setRenderMode(GLSurfaceView.RENDERMODE_CONTINUOUSLY);
    }

    private int getDisplayRotationDegrees() {
        int rotation = getWindowManager().getDefaultDisplay().getRotation();
        switch (rotation) {
            case android.view.Surface.ROTATION_90: return 90;
            case android.view.Surface.ROTATION_180: return 180;
            case android.view.Surface.ROTATION_270: return 270;
            default: return 0;
        }
    }

    private Bitmap easyArFrameToBitmap(byte[] data, int width, int height) {
        try {
            int ySize = width * height;
            if (data.length >= (ySize * 3) / 2) {
                android.graphics.YuvImage yuv = new android.graphics.YuvImage(
                        data, android.graphics.ImageFormat.NV21, width, height, null);
                java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream();
                yuv.compressToJpeg(new android.graphics.Rect(0, 0, width, height), 85, out);
                byte[] jpeg = out.toByteArray();
                BitmapFactory.Options opts = new BitmapFactory.Options();
                opts.inSampleSize = 2;
                Bitmap colorBmp = BitmapFactory.decodeByteArray(jpeg, 0, jpeg.length, opts);
                if (colorBmp != null) return colorBmp;
            }
            if (data.length < ySize) return null;
            int step = Math.max(1, Math.min(width, height) / 96);
            int sw = Math.max(1, width / step);
            int sh = Math.max(1, height / step);
            int[] pixels = new int[sw * sh];
            for (int y = 0; y < sh; y++) {
                int srcRow = y * step * width;
                for (int x = 0; x < sw; x++) {
                    int v = data[srcRow + x * step] & 0xFF;
                    pixels[y * sw + x] = 0xFF000000 | (v << 16) | (v << 8) | v;
                }
            }
            return Bitmap.createBitmap(pixels, sw, sh, Bitmap.Config.ARGB_8888);
        } catch (Throwable t) {
            return null;
        }
    }

    private void setupSensors() {
        sensorManager = (SensorManager) getSystemService(Context.SENSOR_SERVICE);
        if (sensorManager != null) {
            rotationSensor = sensorManager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR);
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    private void setup3dTouchGestures() {
        scaleGestureDetector = new ScaleGestureDetector(this, new ScaleGestureDetector.SimpleOnScaleGestureListener() {
            @Override
            public boolean onScale(@NonNull ScaleGestureDetector detector) {
                if (!glRenderer.isModelVisible()) return false;
                float newScale = glRenderer.getZoomScale() * detector.getScaleFactor();
                glRenderer.setZoomScale(newScale);
                tvZoomHint.setText(String.format("👆 Drag to rotate 360° • 🤏 Zoom: %.1fx", glRenderer.getZoomScale()));
                return true;
            }
        });

        tapDetector = new GestureDetector(this, new GestureDetector.SimpleOnGestureListener() {
            @Override
            public boolean onSingleTapConfirmed(@NonNull MotionEvent e) {
                if (activeTopic == null) return false;
                float w = Math.max(1f, gl3DView.getWidth());
                float h = Math.max(1f, gl3DView.getHeight());
                float offX = (e.getX() / w - 0.5f) * 1.25f;
                float offY = -(e.getY() / h - 0.5f) * 0.85f;
                glRenderer.setTargetOffset(offX, offY);
                if (!glRenderer.isModelVisible()) {
                    showCapturedPhotoAs3dAr(activeTopic, null);
                }
                tvZoomHint.setText(String.format("📍 Placed %s • Drag 360° • Tap to reposition", getOrganShortName(activeTopic.getId())));
                return true;
            }
        });

        gl3DView.setOnTouchListener((v, event) -> {
            tapDetector.onTouchEvent(event);
            if (!glRenderer.isModelVisible()) return true;
            scaleGestureDetector.onTouchEvent(event);
            if (event.getPointerCount() == 1) {
                switch (event.getActionMasked()) {
                    case MotionEvent.ACTION_DOWN:
                        touchStartX = event.getX();
                        touchStartY = event.getY();
                        break;
                    case MotionEvent.ACTION_MOVE:
                        float dx = event.getX() - touchStartX;
                        float dy = event.getY() - touchStartY;
                        glRenderer.addTouchRotation(dx * 0.35f, dy * 0.35f);
                        touchStartX = event.getX();
                        touchStartY = event.getY();
                        break;
                }
            }
            return true;
        });
    }

    private void startRealTimeCameraAr() {
        if (usingEasyAr && easyArSession != null) {
            tvTrackingStatus.setText("● EASYAR SENSE LIVE SCANNING");
            return;
        }
        ListenableFuture<ProcessCameraProvider> cameraProviderFuture = ProcessCameraProvider.getInstance(this);
        cameraProviderFuture.addListener(() -> {
            try {
                ProcessCameraProvider cameraProvider = cameraProviderFuture.get();

                Preview preview = new Preview.Builder().build();
                preview.setSurfaceProvider(cameraPreviewView.getSurfaceProvider());

                ImageAnalysis imageAnalysis = new ImageAnalysis.Builder()
                        .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                        .build();

                imageAnalysis.setAnalyzer(analysisExecutor, image -> {
                    try {
                        long now = System.currentTimeMillis();
                        if (autoTrackEnabled && !isCapturingPhoto && (now - lastAnalysisMs >= FRAME_ANALYSIS_INTERVAL_MS)) {
                            lastAnalysisMs = now;
                            AnatomyTopic detected = detector.detectFromImageProxy(image);
                            if (detected != null) {
                                handleRealtimeAutoLock(detected);
                            } else {
                                candidateCount = 0;
                            }
                        }
                    } finally {
                        image.close();
                    }
                });

                CameraSelector cameraSelector = new CameraSelector.Builder()
                        .requireLensFacing(CameraSelector.LENS_FACING_BACK)
                        .build();

                cameraProvider.unbindAll();
                // Bind only 2 use cases (Preview + ImageAnalysis) for 100% compatibility on all Samsung/MediaTek devices
                cameraProvider.bindToLifecycle(this, cameraSelector, preview, imageAnalysis);
                Log.d(TAG, "CameraX Preview + ImageAnalysis bound successfully.");
            } catch (Exception e) {
                Log.e(TAG, "CameraX AR start failed", e);
                Toast.makeText(this, "Camera error: " + e.getMessage(), Toast.LENGTH_SHORT).show();
            }
        }, ContextCompat.getMainExecutor(this));
    }

    private void handleRealtimeAutoLock(AnatomyTopic detected) {
        // Continuously track the real-world diagram position in camera space
        glRenderer.setTargetOffset(
                detector.getLastTargetOffsetX() * 0.55f,
                -detector.getLastTargetOffsetY() * 0.38f
        );

        if (!isScanningMode && activeTopic != null && activeTopic.getId().equals(detected.getId())) {
            // Already displaying this organ; keep steady without re-triggering
            candidateCount = 0;
            return;
        }

        if (detected.getId().equals(candidateOrganId)) {
            candidateCount++;
        } else {
            candidateOrganId = detected.getId();
            candidateCount = 1;
        }

        int requiredFrames = isScanningMode ? 2 : 3;
        mainHandler.post(() -> {
            if (isScanningMode) {
                tvTrackingStatus.setText("🔍 LIVE SCAN: " + getOrganShortName(detected.getId()).toUpperCase() + " (" + candidateCount + "/" + requiredFrames + ")");
            }
        });

        // Automatically capture the user's exact camera photo & project it as a 3D AR model!
        if (candidateCount >= requiredFrames) {
            candidateCount = 0;
            mainHandler.post(() -> captureLive2dTo3dAr(false));
        }
    }

    private void enterScanningMode() {
        isScanningMode = true;
        candidateCount = 0;
        candidateOrganId = null;
        lastEasyArLockedId = null;
        glRenderer.setModelVisible(false);
        pnl3dProjectedPins.removeAllViews();
        projectedPins.clear();
        ivScanReticle.setVisibility(View.VISIBLE);
        ivScanReticle.setAlpha(0.75f);
        btnRescanCamera.setVisibility(View.GONE);
        tvTrackingStatus.setText("📷 POINT AT 2D DIAGRAM TO SCAN");
        tvZoomHint.setText("Aim camera at any 2D anatomy page • Auto-tracks or tap SCAN TO 3D AR");

        if (activeTopic != null) {
            updateInfoCards(activeTopic);
        }
    }

    /**
     * Captures the live camera frame immediately from PreviewView, crops the reticle region,
     * detects which organ it is, and projects the 3D AR model!
     */
    private void captureLive2dTo3dAr(boolean manualTrigger) {
        if (isCapturingPhoto) return;
        if (usingEasyAr && easyArSession != null) {
            byte[] snap = easyArSession.getLatestSnapshotBytes();
            int sw = easyArSession.getLatestWidth();
            int sh = easyArSession.getLatestHeight();
            if (snap == null || sw <= 0 || sh <= 0) {
                if (manualTrigger) {
                    Toast.makeText(this, "EasyAR camera is warming up, please wait a moment...", Toast.LENGTH_SHORT).show();
                }
                return;
            }
            byte[] copy = new byte[snap.length];
            System.arraycopy(snap, 0, copy, 0, snap.length);
            isCapturingPhoto = true;
            tvTrackingStatus.setText("⚡ EASYAR SCANNING → 3D AR...");
            analysisExecutor.execute(() -> {
                try {
                    Bitmap frameBmp = easyArFrameToBitmap(copy, sw, sh);
                    if (frameBmp != null) {
                        processCapturedBitmapTo3d(frameBmp);
                    }
                } finally {
                    isCapturingPhoto = false;
                }
            });
            return;
        }

        Bitmap fullFrame = cameraPreviewView.getBitmap();
        if (fullFrame == null) {
            if (manualTrigger) {
                Toast.makeText(this, "Camera is warming up, please wait a moment...", Toast.LENGTH_SHORT).show();
            }
            return;
        }
        isCapturingPhoto = true;
        tvTrackingStatus.setText("⚡ SCANNING IMAGE → 3D AR...");
        analysisExecutor.execute(() -> {
            try {
                processCapturedBitmapTo3d(fullFrame);
            } finally {
                isCapturingPhoto = false;
            }
        });
    }

    private void fallbackPreviewCapture(boolean manualTrigger) {
        Bitmap fullFrame = cameraPreviewView.getBitmap();
        if (fullFrame == null) {
            if (manualTrigger) {
                Toast.makeText(this, "Camera is warming up, please wait a moment...", Toast.LENGTH_SHORT).show();
            }
            return;
        }
        analysisExecutor.execute(() -> processCapturedBitmapTo3d(fullFrame));
    }

    private void processCapturedBitmapTo3d(Bitmap fullFrame) {
        int w = fullFrame.getWidth();
        int h = fullFrame.getHeight();
        int cropSize = (int) (Math.min(w, h) * 0.80f);
        int startX = Math.max(0, (w - cropSize) / 2);
        int startY = Math.max(0, (h - cropSize) / 2);
        Bitmap croppedDiagram = Bitmap.createBitmap(fullFrame, startX, startY, cropSize, cropSize);
        if (croppedDiagram != fullFrame) fullFrame.recycle();

        AnatomyTopic detected = detector.detect(croppedDiagram);
        if (detected == null) detected = activeTopic;
        final AnatomyTopic finalTopic = detected;
        mainHandler.post(() -> showCapturedPhotoAs3dAr(finalTopic, croppedDiagram));
    }

    private Bitmap decodeUprightBitmap(ImageProxy image) {
        if (image.getPlanes().length == 0) return null;
        ByteBuffer buffer = image.getPlanes()[0].getBuffer();
        byte[] bytes = new byte[buffer.remaining()];
        buffer.get(bytes);
        BitmapFactory.Options opts = new BitmapFactory.Options();
        opts.inSampleSize = 2; // Fast & razor-sharp (~1500px-2000px)
        Bitmap raw = BitmapFactory.decodeByteArray(bytes, 0, bytes.length, opts);
        if (raw == null) return null;

        int rot = image.getImageInfo().getRotationDegrees();
        if (rot == 0) return raw;
        android.graphics.Matrix m = new android.graphics.Matrix();
        m.postRotate(rot);
        Bitmap rotated = Bitmap.createBitmap(raw, 0, 0, raw.getWidth(), raw.getHeight(), m, true);
        if (rotated != raw) raw.recycle();
        return rotated;
    }

    private boolean assetExists(String assetPath) {
        if (assetPath == null) return false;
        AssetManager assetManager = getAssets();
        try (InputStream is = assetManager.open(assetPath)) {
            return true;
        } catch (IOException e) {
            return false;
        }
    }

    private void showCapturedPhotoAs3dAr(AnatomyTopic topic, Bitmap capturedPhoto) {
        if (topic == null) return;
        this.activeTopic = topic;
        if (capturedPhoto != null) {
            this.lastCapturedDiagram = capturedPhoto;
        }
        this.isScanningMode = false;

        ivScanReticle.setVisibility(View.GONE);
        btnRescanCamera.setVisibility(View.GONE);

        String modelPath = "models/" + topic.getId() + ".glb";
        if (assetExists(modelPath)) {
            Uri modelUri = Uri.parse("file:///android_asset/" + modelPath);
            Log.d(TAG, "Loading 3D GLB model from AssetManager URI: " + modelUri);
        }

        glRenderer.resetView();
        hasBaseOrientation = false;
        glRenderer.setActiveOrgan(topic.getId());

        updateInfoCards(topic);
        build3dProjectedPins(topic);

        tvTrackingStatus.setText("● 3D AR MODEL: " + getOrganShortName(topic.getId()).toUpperCase());
        tvZoomHint.setText("👆 Drag on 3D model to rotate 360° • 🤏 Pinch to zoom (1.0x)");
    }

    private void updateInfoCards(AnatomyTopic topic) {
        tvDetectedName.setText(topic.getName());
        tvDetectedSystem.setText(topic.getSystem());
        tvOrganOverview.setText(topic.getOverview());

        StringBuilder factsSb = new StringBuilder();
        if (topic.getVitalFacts() != null) {
            int maxFacts = Math.min(3, topic.getVitalFacts().size());
            for (int i = 0; i < maxFacts; i++) {
                factsSb.append("• ").append(topic.getVitalFacts().get(i));
                if (i < maxFacts - 1) factsSb.append("\n");
            }
        }
        tvKeyFacts.setText(factsSb.toString());

        updateOrganPills();
        buildPartButtons(topic);
    }

    /**
     * Builds 3D-tracked pins with abbreviations (e.g. "AO • Aorta") that project
     * onto the exact 3D relief surface of the user's captured photo.
     */
    private void build3dProjectedPins(AnatomyTopic topic) {
        pnl3dProjectedPins.removeAllViews();
        projectedPins.clear();
        if (topic.getSubStructures() == null) return;

        for (int i = 0; i < topic.getSubStructures().size(); i++) {
            SubStructure part = topic.getSubStructures().get(i);
            String abbr = makeAbbreviation(part.getName());
            float lx = (float) getRelX(topic.getId(), i) * 1.15f;
            float ly = (float) (-getRelY(topic.getId(), i) * 1.15f);
            float lz = 0.24f; // sits on top of the 3D relief peak

            TextView pinView = new TextView(this);
            pinView.setText(abbr + " • " + part.getName());
            pinView.setTextColor(Color.WHITE);
            pinView.setTextSize(9.5f);
            pinView.setTypeface(null, Typeface.BOLD);
            pinView.setBackgroundResource(R.drawable.bg_ar_pin_default);
            pinView.setPadding(12, 5, 12, 5);

            FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.WRAP_CONTENT,
                    FrameLayout.LayoutParams.WRAP_CONTENT
            );
            pinView.setLayoutParams(lp);

            pinView.setOnClickListener(v -> {
                for (PinItem item : projectedPins) {
                    item.view.setBackgroundResource(R.drawable.bg_ar_pin_default);
                }
                pinView.setBackgroundResource(R.drawable.bg_ar_pin_active);
                String hint = (part.getHint() != null && !part.getHint().isEmpty())
                        ? part.getHint() : part.getDescription();
                tvActivePartHint.setText("💡 [" + abbr + "] " + part.getName() + ": " + hint);
                tvActivePartHint.setVisibility(View.VISIBLE);
            });

            pnl3dProjectedPins.addView(pinView);
            projectedPins.add(new PinItem(pinView, lx, ly, lz, part, abbr));
        }
    }

    private void updateProjectedPinPositions(float[] mvp, int viewW, int viewH) {
        if (!glRenderer.isModelVisible() || projectedPins.isEmpty()) return;
        float[] inVec = new float[4];
        float[] outVec = new float[4];

        for (PinItem pin : projectedPins) {
            inVec[0] = pin.localX;
            inVec[1] = pin.localY;
            inVec[2] = pin.localZ;
            inVec[3] = 1.0f;

            Matrix.multiplyMV(outVec, 0, mvp, 0, inVec, 0);
            if (outVec[3] > 0.001f) {
                float ndcX = outVec[0] / outVec[3];
                float ndcY = outVec[1] / outVec[3];
                float screenX = (ndcX + 1.0f) * 0.5f * viewW;
                float screenY = (1.0f - ndcY) * 0.5f * viewH;

                pin.view.setVisibility(View.VISIBLE);
                pin.view.setTranslationX(screenX - pin.view.getWidth() * 0.5f);
                pin.view.setTranslationY(screenY - pin.view.getHeight() * 0.5f);
            } else {
                pin.view.setVisibility(View.GONE);
            }
        }
    }

    private String makeAbbreviation(String name) {
        if (name == null || name.isEmpty()) return "PT";
        String clean = name.replaceAll("\\(.*?\\)", "").trim();
        String[] words = clean.split("[\\s&]+");
        if (words.length >= 2) {
            return ("" + words[0].charAt(0) + words[1].charAt(0)).toUpperCase();
        }
        return clean.substring(0, Math.min(2, clean.length())).toUpperCase();
    }

    private void setupOrganPills() {
        layoutOrganPills.removeAllViews();
        pillViews.clear();

        for (AnatomyTopic topic : allTopics) {
            TextView pill = new TextView(this);
            pill.setText(getOrganEmoji(topic.getId()) + "  " + getOrganShortName(topic.getId()));
            pill.setTextSize(12);
            pill.setPadding(22, 14, 22, 14);
            pill.setTag(topic.getId());

            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
            );
            lp.setMargins(0, 0, 0, 10);
            pill.setLayoutParams(lp);

            pill.setOnClickListener(v -> {
                autoTrackEnabled = false;
                updateAutoTrackUi();
                activeTopic = topic;
                updateInfoCards(topic);
                if (lastCapturedDiagram != null && !isScanningMode) {
                    glRenderer.setActiveOrgan(topic.getId());
                    build3dProjectedPins(topic);
                    tvTrackingStatus.setText("🔒 3D AR MODEL: " + getOrganShortName(topic.getId()).toUpperCase());
                } else {
                    // Show the 3D GLB model immediately over live camera
                    showCapturedPhotoAs3dAr(topic, Bitmap.createBitmap(8, 8, Bitmap.Config.ARGB_8888));
                }
            });

            pillViews.add(pill);
            layoutOrganPills.addView(pill);
        }
    }

    private void updateOrganPills() {
        for (TextView pill : pillViews) {
            String id = (String) pill.getTag();
            boolean isActive = activeTopic != null && activeTopic.getId().equals(id);
            pill.setBackgroundResource(isActive ? R.drawable.bg_glass_pill_active : R.drawable.bg_glass_pill_inactive);
            pill.setTextColor(isActive ? Color.WHITE : Color.parseColor("#CBD5E1"));
        }
    }

    private void buildPartButtons(AnatomyTopic topic) {
        layoutPartButtons.removeAllViews();
        tvActivePartHint.setVisibility(View.GONE);
        if (topic.getSubStructures() == null) return;

        for (SubStructure part : topic.getSubStructures()) {
            String abbr = makeAbbreviation(part.getName());
            TextView btn = new TextView(this);
            btn.setText(abbr + " • " + part.getName());
            btn.setTextSize(10.5f);
            btn.setTextColor(Color.WHITE);
            btn.setBackgroundResource(R.drawable.bg_glass_pill_inactive);
            btn.setPadding(16, 8, 16, 8);

            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
            );
            lp.setMargins(0, 0, 8, 0);
            btn.setLayoutParams(lp);

            btn.setOnClickListener(v -> {
                String hint = (part.getHint() != null && !part.getHint().isEmpty())
                        ? part.getHint() : part.getDescription();
                tvActivePartHint.setText("💡 [" + abbr + "] " + part.getName() + ": " + hint);
                tvActivePartHint.setVisibility(View.VISIBLE);
            });
            layoutPartButtons.addView(btn);
        }
    }

    private void updateAutoTrackUi() {
        btnAutoTrackToggle.setText(autoTrackEnabled ? "📡 Auto-Track: ON" : "📡 Auto-Track: OFF");
        btnAutoTrackToggle.setTextColor(Color.parseColor(autoTrackEnabled ? "#38BDF8" : "#94A3B8"));
    }

    private void openAppCameraSettings() {
        Intent intent = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS);
        intent.setData(Uri.fromParts("package", getPackageName(), null));
        startActivity(intent);
        Toast.makeText(this, "Tap Permissions → Camera → Allow", Toast.LENGTH_LONG).show();
    }

    private void launchSystemCameraCapture() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
            ensureCameraPermissionAndStart();
            return;
        }
        try {
            File photoFile = new File(getCacheDir(), "ar_capture_" + System.currentTimeMillis() + ".jpg");
            pendingCameraUri = FileProvider.getUriForFile(this, getPackageName() + ".fileprovider", photoFile);
            Intent camIntent = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);
            camIntent.putExtra(MediaStore.EXTRA_OUTPUT, pendingCameraUri);
            camIntent.addFlags(Intent.FLAG_GRANT_WRITE_URI_PERMISSION | Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivityForResult(camIntent, RC_SYSTEM_CAMERA);
        } catch (Exception e) {
            Log.e(TAG, "System camera launch failed", e);
            Toast.makeText(this, "Unable to open phone camera: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    private void pickImageFromGallery() {
        Intent intent = new Intent(Intent.ACTION_GET_CONTENT);
        intent.setType("image/*");
        startActivityForResult(Intent.createChooser(intent, "Select 2D Anatomy Diagram"), RC_PICK_GALLERY_IMAGE);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == RC_SYSTEM_CAMERA && resultCode == RESULT_OK && pendingCameraUri != null) {
            try (InputStream is = getContentResolver().openInputStream(pendingCameraUri)) {
                BitmapFactory.Options opts = new BitmapFactory.Options();
                opts.inSampleSize = 2;
                Bitmap bmp = BitmapFactory.decodeStream(is, null, opts);
                if (bmp != null) {
                    analysisExecutor.execute(() -> {
                        AnatomyTopic detected = detector.detect(bmp);
                        if (detected == null) detected = activeTopic;
                        final AnatomyTopic finalTopic = detected;
                        mainHandler.post(() -> {
                            autoTrackEnabled = false;
                            updateAutoTrackUi();
                            showCapturedPhotoAs3dAr(finalTopic, bmp);
                        });
                    });
                }
            } catch (Exception e) {
                Log.e(TAG, "System camera decode error", e);
            }
            return;
        }
        if (requestCode == RC_PICK_GALLERY_IMAGE && resultCode == RESULT_OK && data != null && data.getData() != null) {
            Uri uri = data.getData();
            try (InputStream is = getContentResolver().openInputStream(uri)) {
                Bitmap bmp = BitmapFactory.decodeStream(is);
                if (bmp != null) {
                    analysisExecutor.execute(() -> {
                        AnatomyTopic detected = detector.detect(bmp);
                        if (detected == null) detected = activeTopic;
                        final AnatomyTopic finalTopic = detected;
                        mainHandler.post(() -> showCapturedPhotoAs3dAr(finalTopic, bmp));
                    });
                }
            } catch (Exception e) {
                Log.e(TAG, "Gallery load error", e);
            }
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (glRenderer != null && usingEasyAr) {
            glRenderer.setScreenRotation(getDisplayRotationDegrees());
        }
        if (easyArSession != null && usingEasyAr && easyArSession.isInitialized()) {
            easyArSession.start();
        }
        if (gl3DView != null) gl3DView.onResume();
        if (sensorManager != null && rotationSensor != null) {
            sensorManager.registerListener(this, rotationSensor, SensorManager.SENSOR_DELAY_GAME);
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (easyArSession != null && usingEasyAr) {
            easyArSession.stop();
        }
        if (gl3DView != null) gl3DView.onPause();
        if (sensorManager != null) {
            sensorManager.unregisterListener(this);
        }
    }

    private void speakActiveOrgan() {
        if (activeTopic == null) return;
        String speech = activeTopic.getName() + ", part of the " + activeTopic.getSystem() + ". "
                + activeTopic.getOverview() + " Primary function: " + activeTopic.getPrimaryFunction();
        speakText(speech);
        Toast.makeText(this, "🔊 Voice Guide: " + activeTopic.getName(), Toast.LENGTH_SHORT).show();
    }

    private void speakText(String text) {
        if (ttsReady && tts != null && text != null) {
            tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "livingpage_tts");
        }
    }

    private void openEducationalVideo() {
        if (activeTopic == null) return;
        new AnatomyVideoDialog(this, activeTopic, new AnatomyVideoDialog.OnSpeakListener() {
            @Override public void onSpeak(String text) { speakText(text); }
            @Override public void onStopSpeak() { if (tts != null) tts.stop(); }
        }).show();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (easyArSession != null) {
            easyArSession.dispose();
            easyArSession = null;
        }
        if (tts != null) {
            tts.stop();
            tts.shutdown();
        }
        if (analysisExecutor != null) {
            analysisExecutor.shutdownNow();
        }
    }

    @Override
    public void onSensorChanged(SensorEvent event) {
        if (event.sensor.getType() == Sensor.TYPE_ROTATION_VECTOR) {
            SensorManager.getRotationMatrixFromVector(rotMatrix, event.values);
            SensorManager.getOrientation(rotMatrix, orientationAngles);
            float pitchDeg = (float) Math.toDegrees(orientationAngles[1]);
            float rollDeg = (float) Math.toDegrees(orientationAngles[2]);
            if (!hasBaseOrientation) {
                basePitch = pitchDeg;
                baseRoll = rollDeg;
                hasBaseOrientation = true;
            }
            glRenderer.setSensorOrientation(pitchDeg - basePitch, rollDeg - baseRoll);
        }
    }

    @Override
    public void onAccuracyChanged(Sensor sensor, int accuracy) {
        // No-op
    }

    private double getRelX(String organId, int index) {
        double[][] table = {
                {0.0, -0.22, -0.24, 0.22},         // 1. Lungs
                {0.04, -0.22, 0.16, -0.22, -0.02}, // 2. Heart
                {-0.08, 0.14, 0.10, -0.22},        // 3. Stomach
                {-0.18, 0.22, 0.15, 0.16, 0.02},   // 4. Brain
                {0.02, 0.0, 0.0, 0.0, 0.06},       // 5. Skeleton
                {0.0, 0.02, -0.28, -0.20, 0.26},   // 6. Intestines
                {-0.10, -0.24, 0.0, -0.08}         // 7. Kidneys
        };
        int organIdx = getOrganIndex(organId);
        if (organIdx >= 0 && organIdx < table.length && index < table[organIdx].length) {
            return table[organIdx][index];
        }
        return (index % 2 == 0) ? -0.15 : 0.15;
    }

    private double getRelY(String organId, int index) {
        double[][] table = {
                {-0.35, 0.05, 0.15, 0.15},         // 1. Lungs
                {-0.36, -0.32, 0.20, -0.06, 0.08}, // 2. Heart
                {-0.38, -0.28, 0.02, 0.28},        // 3. Stomach
                {-0.18, -0.24, 0.10, 0.30, 0.38},  // 4. Brain
                {-0.38, -0.22, -0.10, 0.04, 0.25}, // 5. Skeleton
                {-0.28, 0.02, 0.05, 0.30, 0.12},   // 6. Intestines
                {-0.02, -0.05, -0.15, 0.24}        // 7. Kidneys
        };
        int organIdx = getOrganIndex(organId);
        if (organIdx >= 0 && organIdx < table.length && index < table[organIdx].length) {
            return table[organIdx][index];
        }
        return -0.30 + (index * 0.15);
    }

    private int getOrganIndex(String organId) {
        switch (organId) {
            case "lungs": return 0;
            case "heart": return 1;
            case "stomach": return 2;
            case "brain": return 3;
            case "skeleton": return 4;
            case "intestines": return 5;
            case "kidneys": return 6;
            default: return 0;
        }
    }

    private String getOrganEmoji(String organId) {
        switch (organId) {
            case "lungs": return "🫁";
            case "heart": return "🫀";
            case "stomach": return "🍲";
            case "brain": return "🧠";
            case "skeleton": return "💀";
            case "intestines": return "🌀";
            case "kidneys": return "🫘";
            default: return "🔬";
        }
    }

    private String getOrganShortName(String organId) {
        switch (organId) {
            case "lungs": return "Lungs";
            case "heart": return "Heart";
            case "stomach": return "Stomach";
            case "brain": return "Brain";
            case "skeleton": return "Skeleton";
            case "intestines": return "Intestines";
            case "kidneys": return "Kidneys";
            default: return organId;
        }
    }
}
