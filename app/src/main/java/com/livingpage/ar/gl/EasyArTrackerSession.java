package com.livingpage.ar.gl;

import android.content.Context;
import android.opengl.GLES20;
import android.util.Log;

import java.nio.ByteBuffer;
import java.util.ArrayList;

import cn.easyar.Buffer;
import cn.easyar.CameraDevice;
import cn.easyar.CameraDeviceFocusMode;
import cn.easyar.CameraDevicePreference;
import cn.easyar.CameraDeviceSelector;
import cn.easyar.CameraDeviceType;
import cn.easyar.CameraParameters;
import cn.easyar.DelayedCallbackScheduler;
import cn.easyar.FeedbackFrameFork;
import cn.easyar.FrameFilterResult;
import cn.easyar.FunctorOfVoidFromTargetAndBool;
import cn.easyar.Image;
import cn.easyar.ImageTarget;
import cn.easyar.ImageTracker;
import cn.easyar.ImageTrackerResult;
import cn.easyar.InputFrame;
import cn.easyar.InputFrameFork;
import cn.easyar.InputFrameThrottler;
import cn.easyar.InputFrameToFeedbackFrameAdapter;
import cn.easyar.InputFrameToOutputFrameAdapter;
import cn.easyar.Matrix44F;
import cn.easyar.OutputFrame;
import cn.easyar.OutputFrameBuffer;
import cn.easyar.OutputFrameFork;
import cn.easyar.OutputFrameJoin;
import cn.easyar.StorageType;
import cn.easyar.Target;
import cn.easyar.TargetInstance;
import cn.easyar.TargetStatus;
import cn.easyar.Vec2I;

/**
 * Manages EasyAR Sense CameraDevice, ImageTracker (for all 7 anatomy diagrams),
 * and EasyArBgRenderer on the OpenGL ES thread.
 */
public class EasyArTrackerSession {
    private static final String TAG = "EasyArTrackerSession";

    public interface TrackingCallback {
        void onEasyArTargetTracked(String organId);
        void onEasyArFrameAvailable(byte[] data, int pixelFormat, int width, int height);
    }

    public static class FrameResult {
        public boolean hasCameraFrame = false;
        public boolean isTargetTracked = false;
        public String trackedOrganId = null;
        public final float[] projectionMatrix = new float[16];
        public final float[] poseMatrix = new float[16];
        public float targetScale = 1.0f;
    }

    private DelayedCallbackScheduler scheduler;
    private CameraDevice camera;
    private final ArrayList<ImageTracker> trackers = new ArrayList<>();
    private EasyArBgRenderer bgRenderer;
    private InputFrameThrottler throttler;
    private FeedbackFrameFork feedbackFrameFork;
    private InputFrameToOutputFrameAdapter i2OAdapter;
    private InputFrameFork inputFrameFork;
    private OutputFrameJoin join;
    private OutputFrameBuffer oFrameBuffer;
    private InputFrameToFeedbackFrameAdapter i2FAdapter;
    private OutputFrameFork outputFrameFork;

    private int previousInputFrameIndex = -1;
    private byte[] imageBytes = null;
    private volatile byte[] latestSnapshotBytes = null;
    private volatile int latestFormat = 0;
    private volatile int latestWidth = 0;
    private volatile int latestHeight = 0;
    private long lastFallbackDispatchMs = 0L;
    private String lastNotifiedOrgan = null;

    private final FrameResult frameResult = new FrameResult();
    private boolean initialized = false;
    private boolean started = false;

    public boolean initialize(Context context) {
        if (initialized) return true;
        try {
            if (!CameraDevice.isAvailable() || !ImageTracker.isAvailable()) {
                Log.e(TAG, "EasyAR CameraDevice or ImageTracker not available.");
                return false;
            }
            scheduler = new DelayedCallbackScheduler();
            recreateContext();

            camera = CameraDeviceSelector.createCameraDevice(CameraDevicePreference.PreferObjectSensing);
            if (camera == null) return false;

            throttler = InputFrameThrottler.create();
            inputFrameFork = InputFrameFork.create(2);
            join = OutputFrameJoin.create(2);
            oFrameBuffer = OutputFrameBuffer.create();
            i2OAdapter = InputFrameToOutputFrameAdapter.create();
            i2FAdapter = InputFrameToFeedbackFrameAdapter.create();
            outputFrameFork = OutputFrameFork.create(2);

            boolean status = camera.openWithPreferredType(CameraDeviceType.Back);
            camera.setSize(new Vec2I(1280, 960));
            camera.setFocusMode(CameraDeviceFocusMode.Continousauto);
            if (!status) {
                Log.e(TAG, "Failed to open EasyAR back camera.");
                return false;
            }

            ImageTracker tracker = ImageTracker.create();
            trackers.add(tracker);

            feedbackFrameFork = FeedbackFrameFork.create(trackers.size());

            camera.inputFrameSource().connect(throttler.input());
            throttler.output().connect(inputFrameFork.input());
            inputFrameFork.output(0).connect(i2OAdapter.input());
            i2OAdapter.output().connect(join.input(0));

            inputFrameFork.output(1).connect(i2FAdapter.input());
            i2FAdapter.output().connect(feedbackFrameFork.input());

            int k = 0;
            int trackerBufferRequirement = 0;
            for (ImageTracker t : trackers) {
                feedbackFrameFork.output(k).connect(t.feedbackFrameSink());
                t.outputFrameSource().connect(join.input(k + 1));
                trackerBufferRequirement += t.bufferRequirement();
                k++;
            }

            join.output().connect(outputFrameFork.input());
            outputFrameFork.output(0).connect(oFrameBuffer.input());
            outputFrameFork.output(1).connect(i2FAdapter.sideInput());
            oFrameBuffer.signalOutput().connect(throttler.signalInput());

            camera.setBufferCapacity(
                    throttler.bufferRequirement()
                            + i2FAdapter.bufferRequirement()
                            + oFrameBuffer.bufferRequirement()
                            + trackerBufferRequirement + 2
            );

            initialized = true;
            return true;
        } catch (Throwable t) {
            Log.e(TAG, "EasyAR initialize error", t);
            return false;
        }
    }

    private void loadTarget(ImageTracker tracker, String assetPath, String name) {
        ImageTarget target = ImageTarget.createFromImageFile(assetPath, StorageType.Assets, name, "", "", 1.0f);
        if (target == null) {
            Log.e(TAG, "Failed to create ImageTarget for " + assetPath);
            return;
        }
        tracker.loadTarget(target, scheduler, new FunctorOfVoidFromTargetAndBool() {
            @Override
            public void invoke(Target t, boolean status) {
                Log.i(TAG, "EasyAR target loaded (" + status + "): " + t.name());
            }
        });
        target.dispose();
    }

    public void recreateContext() {
        if (bgRenderer != null) {
            bgRenderer.dispose();
            bgRenderer = null;
        }
        previousInputFrameIndex = -1;
        bgRenderer = new EasyArBgRenderer();
    }

    public boolean start() {
        if (!initialized) return false;
        boolean ok = true;
        if (camera != null) ok &= camera.start();
        for (ImageTracker t : trackers) ok &= t.start();
        started = ok;
        return ok;
    }

    public void stop() {
        started = false;
        if (camera != null) camera.stop();
        for (ImageTracker t : trackers) t.stop();
    }

    public void dispose() {
        started = false;
        initialized = false;
        for (ImageTracker t : trackers) t.dispose();
        trackers.clear();
        if (bgRenderer != null) {
            bgRenderer.dispose();
            bgRenderer = null;
        }
        if (camera != null) {
            camera.dispose();
            camera = null;
        }
        if (scheduler != null) {
            scheduler.dispose();
            scheduler = null;
        }
    }

    public boolean isInitialized() {
        return initialized;
    }

    public FrameResult renderBackgroundAndTrack(int width, int height, int screenRotation, TrackingCallback callback) {
        frameResult.hasCameraFrame = false;
        frameResult.isTargetTracked = false;
        frameResult.trackedOrganId = null;

        if (!initialized || !started || oFrameBuffer == null) return frameResult;

        while (scheduler != null && scheduler.runOne()) {
            // drain callbacks
        }

        OutputFrame oframe = oFrameBuffer.peek();
        if (oframe == null) return frameResult;
        InputFrame iframe = oframe.inputFrame();
        if (iframe == null) {
            oframe.dispose();
            return frameResult;
        }
        CameraParameters cameraParameters = iframe.cameraParameters();
        if (cameraParameters == null) {
            iframe.dispose();
            oframe.dispose();
            return frameResult;
        }

        Image image = iframe.image();
        try {
            float aspect = (float) width / (float) Math.max(1, height);
            Matrix44F imageProjection = cameraParameters.imageProjection(aspect, screenRotation, true, false);

            if (iframe.index() != previousInputFrameIndex && image != null) {
                Buffer buffer = image.buffer();
                try {
                    if (imageBytes == null || imageBytes.length != buffer.size()) {
                        imageBytes = new byte[buffer.size()];
                    }
                    buffer.copyToByteArray(imageBytes);
                    bgRenderer.upload(
                            image.format(),
                            image.width(),
                            image.height(),
                            image.pixelWidth(),
                            image.pixelHeight(),
                            ByteBuffer.wrap(imageBytes)
                    );
                    latestSnapshotBytes = imageBytes;
                    latestFormat = image.format();
                    latestWidth = image.width();
                    latestHeight = image.height();
                } finally {
                    buffer.dispose();
                }
                previousInputFrameIndex = iframe.index();
            }

            bgRenderer.render(imageProjection);
            GLES20.glClear(GLES20.GL_DEPTH_BUFFER_BIT);
            frameResult.hasCameraFrame = true;

            Matrix44F projMat = cameraParameters.projection(0.01f, 1000.f, aspect, screenRotation, true, false);
            toGLMatrix(projMat, frameResult.projectionMatrix);

            for (FrameFilterResult oResult : oframe.results()) {
                if (oResult instanceof ImageTrackerResult) {
                    ImageTrackerResult result = (ImageTrackerResult) oResult;
                    for (TargetInstance ti : result.targetInstances()) {
                        if (ti.status() == TargetStatus.Tracking) {
                            Target target = ti.target();
                            if (target instanceof ImageTarget) {
                                ImageTarget it = (ImageTarget) target;
                                frameResult.isTargetTracked = true;
                                frameResult.trackedOrganId = it.name();
                                frameResult.targetScale = it.scale();
                                toGLMatrix(ti.pose(), frameResult.poseMatrix);
                                if (callback != null && !it.name().equals(lastNotifiedOrgan)) {
                                    lastNotifiedOrgan = it.name();
                                    callback.onEasyArTargetTracked(it.name());
                                }
                                break;
                            }
                        }
                    }
                    result.dispose();
                } else if (oResult != null) {
                    oResult.dispose();
                }
            }

            if (!frameResult.isTargetTracked) {
                lastNotifiedOrgan = null;
                long now = System.currentTimeMillis();
                if (callback != null && latestSnapshotBytes != null && (now - lastFallbackDispatchMs) >= 500) {
                    lastFallbackDispatchMs = now;
                    callback.onEasyArFrameAvailable(latestSnapshotBytes, latestFormat, latestWidth, latestHeight);
                }
            }
        } finally {
            if (image != null) image.dispose();
            cameraParameters.dispose();
            iframe.dispose();
            oframe.dispose();
        }
        return frameResult;
    }

    public byte[] getLatestSnapshotBytes() {
        return latestSnapshotBytes;
    }

    public int getLatestFormat() {
        return latestFormat;
    }

    public int getLatestWidth() {
        return latestWidth;
    }

    public int getLatestHeight() {
        return latestHeight;
    }

    private static void toGLMatrix(Matrix44F m, float[] out) {
        float[] d = m.data;
        out[0] = d[0]; out[1] = d[4]; out[2] = d[8];  out[3] = d[12];
        out[4] = d[1]; out[5] = d[5]; out[6] = d[9];  out[7] = d[13];
        out[8] = d[2]; out[9] = d[6]; out[10] = d[10]; out[11] = d[14];
        out[12] = d[3]; out[13] = d[7]; out[14] = d[11]; out[15] = d[15];
    }
}
