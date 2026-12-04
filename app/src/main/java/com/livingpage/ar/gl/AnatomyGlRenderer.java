package com.livingpage.ar.gl;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.opengl.GLES20;
import android.opengl.GLSurfaceView;
import android.opengl.GLUtils;
import android.opengl.Matrix;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;
import java.nio.ShortBuffer;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import javax.microedition.khronos.egl.EGLConfig;
import javax.microedition.khronos.opengles.GL10;

/**
 * Real-Time 3D AR Renderer in OpenGL ES 2.0.
 * Projects the USER'S EXACT SCANNED PHOTO as a smooth 96x96 3D depth-relief AR surface model
 * with mipmapped HD clarity, Blinn-Phong lighting, cyan AR rim glow, and holographic pedestal,
 * tracked in real-world camera space + Phone Gyroscope + 360° touch rotation + pinch zoom.
 */
public class AnatomyGlRenderer implements GLSurfaceView.Renderer {

    private static final int GRID_N = 96;

    private static final String VERTEX_SHADER =
            "uniform mat4 uMVPMatrix;" +
            "uniform mat4 uModelMatrix;" +
            "attribute vec4 aPosition;" +
            "attribute vec3 aNormal;" +
            "attribute vec2 aTexCoord;" +
            "attribute vec4 aColor;" +
            "varying vec3 vNormal;" +
            "varying vec3 vWorldPos;" +
            "varying vec2 vTexCoord;" +
            "varying vec4 vColor;" +
            "void main() {" +
            "  gl_Position = uMVPMatrix * aPosition;" +
            "  vWorldPos = vec3(uModelMatrix * aPosition);" +
            "  vNormal = normalize(vec3(uModelMatrix * vec4(aNormal, 0.0)));" +
            "  vTexCoord = aTexCoord;" +
            "  vColor = aColor;" +
            "}";

    private static final String FRAGMENT_SHADER =
            "precision mediump float;" +
            "varying vec3 vNormal;" +
            "varying vec3 vWorldPos;" +
            "varying vec2 vTexCoord;" +
            "varying vec4 vColor;" +
            "uniform sampler2D uTexture;" +
            "uniform vec3 uLightDir;" +
            "uniform float uUseTexture;" +
            "uniform float uIsPedestal;" +
            "void main() {" +
            "  if (uIsPedestal > 0.5) {" +
            "    gl_FragColor = vColor;" +
            "    return;" +
            "  }" +
            "  vec3 baseCol = (uUseTexture > 0.5) ? texture2D(uTexture, vTexCoord).rgb : vColor.rgb;" +
            "  float baseAlpha = (uUseTexture > 0.5) ? (texture2D(uTexture, vTexCoord).a * vColor.a) : vColor.a;" +
            "  vec3 N = normalize(vNormal);" +
            "  vec3 L = normalize(uLightDir);" +
            "  vec3 V = normalize(vec3(0.0, 0.2, 3.2) - vWorldPos);" +
            "  vec3 H = normalize(L + V);" +
            "  float diff = max(dot(N, L), 0.0);" +
            "  float spec = pow(max(dot(N, H), 0.0), 36.0) * 0.24;" +
            "  float rim = pow(1.0 - max(dot(N, V), 0.0), 3.2) * 0.24;" +
            "  vec3 lit = baseCol * (0.76 + 0.30 * diff) + vec3(spec) + vec3(0.0, 0.85, 1.0) * rim;" +
            "  gl_FragColor = vec4(clamp(lit, 0.0, 1.0), baseAlpha);" +
            "}";

    public interface PinProjectionListener {
        void onModelMatrixUpdated(float[] mvpMatrix, int viewWidth, int viewHeight);
    }

    private final Context appContext;
    private final Map<String, AnatomyMeshBuilder.MeshData> fallbackMeshCache = new HashMap<>();

    private int program;
    private int uMVPMatrixHandle, uModelMatrixHandle, uLightDirHandle, uUseTextureHandle, uIsPedestalHandle, uTextureHandle;
    private int aPositionHandle, aNormalHandle, aTexCoordHandle, aColorHandle;
    private int textureId = 0;

    private final float[] projectionMatrix = new float[16];
    private final float[] viewMatrix = new float[16];
    private final float[] modelMatrix = new float[16];
    private final float[] mvpMatrix = new float[16];
    private final float[] tempMatrix = new float[16];

    private int viewportWidth = 1;
    private int viewportHeight = 1;

    private volatile Bitmap pendingBitmap = null;
    private volatile boolean textureDirty = false;
    private volatile boolean hasUserPhoto = false;
    private volatile String activeOrganId = "heart";
    private volatile String loadedOrganId = "";
    private volatile boolean modelVisible = false;

    private FloatBuffer surfaceVertexBuffer;
    private ShortBuffer surfaceIndexBuffer;
    private int surfaceIndexCount = 0;
    private AnatomyMeshBuilder.MeshData fallbackMesh;
    private AnatomyMeshBuilder.MeshData pedestalMesh;

    private volatile float touchRotX = 12f;
    private volatile float touchRotY = -16f;
    private volatile float sensorTiltX = 0f;
    private volatile float sensorTiltY = 0f;
    private volatile float targetOffsetX = 0f;
    private volatile float targetOffsetY = 0f;
    private float currentOffsetX = 0f;
    private float currentOffsetY = 0f;
    private volatile float zoomScale = 1.0f;
    private volatile boolean autoAnimate = true;
    private final long startTimeMs = System.currentTimeMillis();

    private PinProjectionListener pinListener;
    private EasyArTrackerSession easyArSession;
    private EasyArTrackerSession.TrackingCallback easyArCallback;
    private volatile boolean easyArEnabled = false;
    private volatile int screenRotation = 0;

    public AnatomyGlRenderer(Context context) {
        this.appContext = context.getApplicationContext();
    }

    public void enableEasyAr(EasyArTrackerSession session, EasyArTrackerSession.TrackingCallback callback) {
        this.easyArSession = session;
        this.easyArCallback = callback;
        this.easyArEnabled = (session != null);
    }

    public void setScreenRotation(int rotation) {
        this.screenRotation = rotation;
    }

    public void setPinProjectionListener(PinProjectionListener listener) {
        this.pinListener = listener;
    }

    /**
     * Projects the user's EXACT scanned photo as a crisp 3D AR Hologram Slab (no pillow bulge).
     */
    public void setCapturedPhoto3D(Bitmap bitmap, String organId) {
        if (bitmap == null) return;
        this.activeOrganId = organId != null ? organId : "heart";
        this.pendingBitmap = bitmap;
        this.textureDirty = true;
        this.hasUserPhoto = true;
        this.modelVisible = true;
    }

    public void setActiveOrgan(String organId) {
        this.activeOrganId = organId != null ? organId : "heart";
        this.hasUserPhoto = false;
        this.modelVisible = true;
    }

    public void setModelVisible(boolean visible) {
        this.modelVisible = visible;
    }

    public boolean isModelVisible() {
        return modelVisible;
    }

    public void setAutoAnimate(boolean animate) {
        this.autoAnimate = animate;
    }

    public boolean isAutoAnimate() {
        return autoAnimate;
    }

    public void addTouchRotation(float dxDeg, float dyDeg) {
        this.touchRotY += dxDeg;
        this.touchRotX = Math.max(-70f, Math.min(70f, this.touchRotX + dyDeg));
    }

    public void setZoomScale(float scale) {
        this.zoomScale = Math.max(0.45f, Math.min(3.2f, scale));
    }

    public void scaleBy(float factor) {
        setZoomScale(this.zoomScale * factor);
    }

    public void clearPlacedModel() {
        this.modelVisible = false;
        this.targetOffsetX = 0f;
        this.targetOffsetY = 0f;
        this.currentOffsetX = 0f;
        this.currentOffsetY = 0f;
    }

    public float getZoomScale() {
        return zoomScale;
    }

    public void resetView() {
        this.touchRotX = 12f;
        this.touchRotY = -16f;
        this.zoomScale = 1.0f;
    }

    public void setSensorOrientation(float pitchDeg, float rollDeg) {
        this.sensorTiltX = Math.max(-22f, Math.min(22f, pitchDeg * 0.45f));
        this.sensorTiltY = Math.max(-32f, Math.min(32f, rollDeg * 0.45f));
    }

    public void setTargetOffset(float offsetX, float offsetY) {
        this.targetOffsetX = Math.max(-0.55f, Math.min(0.55f, offsetX));
        this.targetOffsetY = Math.max(-0.35f, Math.min(0.35f, offsetY));
    }

    @Override
    public void onSurfaceCreated(GL10 gl, EGLConfig config) {
        GLES20.glClearColor(0f, 0f, 0f, 0f);
        GLES20.glEnable(GLES20.GL_DEPTH_TEST);
        GLES20.glEnable(GLES20.GL_BLEND);
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA);

        int vShader = compileShader(GLES20.GL_VERTEX_SHADER, VERTEX_SHADER);
        int fShader = compileShader(GLES20.GL_FRAGMENT_SHADER, FRAGMENT_SHADER);

        program = GLES20.glCreateProgram();
        GLES20.glAttachShader(program, vShader);
        GLES20.glAttachShader(program, fShader);
        GLES20.glLinkProgram(program);

        uMVPMatrixHandle = GLES20.glGetUniformLocation(program, "uMVPMatrix");
        uModelMatrixHandle = GLES20.glGetUniformLocation(program, "uModelMatrix");
        uLightDirHandle = GLES20.glGetUniformLocation(program, "uLightDir");
        uUseTextureHandle = GLES20.glGetUniformLocation(program, "uUseTexture");
        uIsPedestalHandle = GLES20.glGetUniformLocation(program, "uIsPedestal");
        uTextureHandle = GLES20.glGetUniformLocation(program, "uTexture");

        aPositionHandle = GLES20.glGetAttribLocation(program, "aPosition");
        aNormalHandle = GLES20.glGetAttribLocation(program, "aNormal");
        aTexCoordHandle = GLES20.glGetAttribLocation(program, "aTexCoord");
        aColorHandle = GLES20.glGetAttribLocation(program, "aColor");

        int[] texIds = new int[1];
        GLES20.glGenTextures(1, texIds, 0);
        textureId = texIds[0];

        pedestalMesh = AnatomyMeshBuilder.buildArPedestal();

        if (easyArEnabled && easyArSession != null) {
            if (!easyArSession.isInitialized()) {
                easyArSession.initialize(appContext);
            } else {
                easyArSession.recreateContext();
            }
            easyArSession.start();
        }
    }

    private void ensureFallbackLoaded() {
        if (activeOrganId.equals(loadedOrganId) && fallbackMesh != null) return;
        AnatomyMeshBuilder.MeshData cached = fallbackMeshCache.get(activeOrganId);
        if (cached == null) {
            cached = GlbModelLoader.loadFromAssets(appContext, "models/" + activeOrganId + ".glb");
            if (cached == null) {
                cached = AnatomyMeshBuilder.buildOrgan(activeOrganId);
            }
            fallbackMeshCache.put(activeOrganId, cached);
        }
        fallbackMesh = cached;
        loadedOrganId = activeOrganId;
    }

    @Override
    public void onSurfaceChanged(GL10 gl, int width, int height) {
        viewportWidth = Math.max(1, width);
        viewportHeight = Math.max(1, height);
        GLES20.glViewport(0, 0, viewportWidth, viewportHeight);
        float ratio = (float) viewportWidth / viewportHeight;
        Matrix.perspectiveM(projectionMatrix, 0, 42f, ratio, 0.5f, 20f);
    }

    @Override
    public void onDrawFrame(GL10 gl) {
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT | GLES20.GL_DEPTH_BUFFER_BIT);

        EasyArTrackerSession.FrameResult easyRes = null;
        if (easyArEnabled && easyArSession != null) {
            easyRes = easyArSession.renderBackgroundAndTrack(viewportWidth, viewportHeight, screenRotation, easyArCallback);
        }

        if (!modelVisible && (easyRes == null || !easyRes.isTargetTracked)) return;

        if (textureDirty && pendingBitmap != null) {
            uploadTextureAndBuildReliefMesh(pendingBitmap);
            textureDirty = false;
        }

        GLES20.glEnable(GLES20.GL_DEPTH_TEST);
        GLES20.glEnable(GLES20.GL_BLEND);
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA);
        GLES20.glUseProgram(program);
        GLES20.glUniform3f(uLightDirHandle, 0.55f, 0.85f, 1.0f);

        float elapsedSec = (System.currentTimeMillis() - startTimeMs) / 1000.0f;
        float hoverY = (float) Math.sin(elapsedSec * 2.0) * 0.025f;

        float pulseScale = 1.0f;
        if ("heart".equals(activeOrganId)) {
            float beat = (elapsedSec % 0.95f) / 0.95f;
            if (beat < 0.14f) pulseScale = 1.0f + 0.045f * (float) Math.sin(beat / 0.14f * Math.PI);
            else if (beat > 0.22f && beat < 0.36f) pulseScale = 1.0f + 0.035f * (float) Math.sin((beat - 0.22f) / 0.14f * Math.PI);
        } else if ("lungs".equals(activeOrganId)) {
            pulseScale = 1.0f + 0.035f * (float) Math.sin(elapsedSec * 1.8);
        }

        if (easyRes != null && easyRes.isTargetTracked && easyRes.trackedOrganId != null) {
            activeOrganId = easyRes.trackedOrganId;
            hasUserPhoto = false;
            modelVisible = true;

            System.arraycopy(easyRes.poseMatrix, 0, modelMatrix, 0, 16);
            float baseScale = Math.max(0.2f, easyRes.targetScale) * 0.52f * zoomScale * pulseScale;
            Matrix.translateM(modelMatrix, 0, 0f, 0f, 0.22f * Math.max(0.2f, easyRes.targetScale));
            Matrix.scaleM(modelMatrix, 0, baseScale, baseScale, baseScale);
            Matrix.rotateM(modelMatrix, 0, 90f + touchRotX * 0.5f, 1f, 0f, 0f);
            Matrix.rotateM(modelMatrix, 0, touchRotY, 0f, 1f, 0f);

            Matrix.multiplyMM(mvpMatrix, 0, easyRes.projectionMatrix, 0, modelMatrix, 0);
            ensureFallbackLoaded();
            if (fallbackMesh != null) {
                drawColorMesh(fallbackMesh, 0.0f, true);
            }
        } else {
            Matrix.setLookAtM(viewMatrix, 0, 0f, 0.14f, 3.20f, 0f, -0.02f, 0f, 0f, 1f, 0f);

            currentOffsetX += (targetOffsetX - currentOffsetX) * 0.16f;
            currentOffsetY += (targetOffsetY - currentOffsetY) * 0.16f;

            // 1. Draw Holographic AR Ground Pedestal
            if (pedestalMesh != null) {
                Matrix.setIdentityM(modelMatrix, 0);
                Matrix.translateM(modelMatrix, 0, currentOffsetX, currentOffsetY, 0f);
                Matrix.scaleM(modelMatrix, 0, zoomScale, zoomScale, zoomScale);
                Matrix.rotateM(modelMatrix, 0, touchRotX * 0.35f + sensorTiltX, 1f, 0f, 0f);
                Matrix.rotateM(modelMatrix, 0, elapsedSec * 18f, 0f, 1f, 0f);
                drawColorMesh(pedestalMesh, 1.0f, false);
            }

            // 2. Draw Real 3D GLB Organ Model (or textured surface if explicitly set)
            float spinAngle = autoAnimate ? (float) Math.sin(elapsedSec * 1.1) * 14f : 0f;
            Matrix.setIdentityM(modelMatrix, 0);
            Matrix.translateM(modelMatrix, 0, currentOffsetX, currentOffsetY + hoverY, 0f);
            Matrix.scaleM(modelMatrix, 0, zoomScale * pulseScale, zoomScale * pulseScale, zoomScale * pulseScale);
            Matrix.rotateM(modelMatrix, 0, touchRotX + sensorTiltX, 1f, 0f, 0f);
            Matrix.rotateM(modelMatrix, 0, touchRotY + sensorTiltY + spinAngle, 0f, 1f, 0f);

            if (hasUserPhoto && surfaceVertexBuffer != null && surfaceIndexCount > 0) {
                drawTexturedSurface();
            } else {
                ensureFallbackLoaded();
                if (fallbackMesh != null) {
                    drawColorMesh(fallbackMesh, 0.0f, false);
                }
            }
        }

        if (pinListener != null) {
            float[] mvpCopy = new float[16];
            System.arraycopy(mvpMatrix, 0, mvpCopy, 0, 16);
            pinListener.onModelMatrixUpdated(mvpCopy, viewportWidth, viewportHeight);
        }
    }

    private void drawTexturedSurface() {
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0);
        GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, 0);
        GLES20.glDepthMask(true);
        GLES20.glDisable(GLES20.GL_CULL_FACE);

        Matrix.multiplyMM(tempMatrix, 0, viewMatrix, 0, modelMatrix, 0);
        Matrix.multiplyMM(mvpMatrix, 0, projectionMatrix, 0, tempMatrix, 0);

        GLES20.glUniformMatrix4fv(uMVPMatrixHandle, 1, false, mvpMatrix, 0);
        GLES20.glUniformMatrix4fv(uModelMatrixHandle, 1, false, modelMatrix, 0);
        GLES20.glUniform1f(uUseTextureHandle, 1.0f);
        GLES20.glUniform1f(uIsPedestalHandle, 0.0f);

        GLES20.glActiveTexture(GLES20.GL_TEXTURE0);
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, textureId);
        GLES20.glUniform1i(uTextureHandle, 0);

        int stride = 12 * 4;
        surfaceVertexBuffer.position(0);
        GLES20.glEnableVertexAttribArray(aPositionHandle);
        GLES20.glVertexAttribPointer(aPositionHandle, 3, GLES20.GL_FLOAT, false, stride, surfaceVertexBuffer);

        surfaceVertexBuffer.position(3);
        GLES20.glEnableVertexAttribArray(aNormalHandle);
        GLES20.glVertexAttribPointer(aNormalHandle, 3, GLES20.GL_FLOAT, false, stride, surfaceVertexBuffer);

        surfaceVertexBuffer.position(6);
        GLES20.glEnableVertexAttribArray(aTexCoordHandle);
        GLES20.glVertexAttribPointer(aTexCoordHandle, 2, GLES20.GL_FLOAT, false, stride, surfaceVertexBuffer);

        surfaceVertexBuffer.position(8);
        GLES20.glEnableVertexAttribArray(aColorHandle);
        GLES20.glVertexAttribPointer(aColorHandle, 4, GLES20.GL_FLOAT, false, stride, surfaceVertexBuffer);

        GLES20.glDrawElements(GLES20.GL_TRIANGLES, surfaceIndexCount, GLES20.GL_UNSIGNED_SHORT, surfaceIndexBuffer);

        GLES20.glDisableVertexAttribArray(aPositionHandle);
        GLES20.glDisableVertexAttribArray(aNormalHandle);
        GLES20.glDisableVertexAttribArray(aTexCoordHandle);
        GLES20.glDisableVertexAttribArray(aColorHandle);
    }

    private void drawColorMesh(AnatomyMeshBuilder.MeshData mesh, float isPedestal, boolean useCustomMvp) {
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0);
        GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, 0);
        GLES20.glDepthMask(true);
        GLES20.glDisable(GLES20.GL_CULL_FACE);

        if (!useCustomMvp) {
            Matrix.multiplyMM(tempMatrix, 0, viewMatrix, 0, modelMatrix, 0);
            Matrix.multiplyMM(mvpMatrix, 0, projectionMatrix, 0, tempMatrix, 0);
        }

        GLES20.glUniformMatrix4fv(uMVPMatrixHandle, 1, false, mvpMatrix, 0);
        GLES20.glUniformMatrix4fv(uModelMatrixHandle, 1, false, modelMatrix, 0);
        GLES20.glUniform1f(uUseTextureHandle, 0.0f);
        GLES20.glUniform1f(uIsPedestalHandle, isPedestal);

        int stride = 10 * 4;
        mesh.vertexBuffer.position(0);
        GLES20.glEnableVertexAttribArray(aPositionHandle);
        GLES20.glVertexAttribPointer(aPositionHandle, 3, GLES20.GL_FLOAT, false, stride, mesh.vertexBuffer);

        mesh.vertexBuffer.position(3);
        GLES20.glEnableVertexAttribArray(aNormalHandle);
        GLES20.glVertexAttribPointer(aNormalHandle, 3, GLES20.GL_FLOAT, false, stride, mesh.vertexBuffer);

        mesh.vertexBuffer.position(6);
        GLES20.glEnableVertexAttribArray(aColorHandle);
        GLES20.glVertexAttribPointer(aColorHandle, 4, GLES20.GL_FLOAT, false, stride, mesh.vertexBuffer);

        GLES20.glDrawElements(GLES20.GL_TRIANGLES, mesh.indexCount, GLES20.GL_UNSIGNED_SHORT, mesh.indexBuffer);

        GLES20.glDisableVertexAttribArray(aPositionHandle);
        GLES20.glDisableVertexAttribArray(aNormalHandle);
        GLES20.glDisableVertexAttribArray(aColorHandle);
    }

    /**
     * Builds a crisp, non-bulging 3D extruded hologram slab textured with the user's exact scanned photo
     * on front & back faces plus a glowing cyan 3D depth rim.
     */
    private void uploadTextureAndBuildReliefMesh(Bitmap srcBitmap) {
        Bitmap texBmp = srcBitmap;
        int maxDim = Math.max(srcBitmap.getWidth(), srcBitmap.getHeight());
        if (maxDim > 1024) {
            float s = 1024f / maxDim;
            texBmp = Bitmap.createScaledBitmap(srcBitmap,
                    Math.max(1, (int) (srcBitmap.getWidth() * s)),
                    Math.max(1, (int) (srcBitmap.getHeight() * s)), true);
        }

        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, textureId);
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR_MIPMAP_LINEAR);
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR);
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_CLAMP_TO_EDGE);
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_CLAMP_TO_EDGE);
        GLUtils.texImage2D(GLES20.GL_TEXTURE_2D, 0, texBmp, 0);
        GLES20.glGenerateMipmap(GLES20.GL_TEXTURE_2D);
        if (texBmp != srcBitmap) texBmp.recycle();

        float aspect = (float) srcBitmap.getWidth() / Math.max(1, srcBitmap.getHeight());
        float halfH = 0.72f;
        float halfW = Math.min(1.02f, halfH * aspect);
        float halfD = 0.045f; // Real 3D slab thickness without any pillow bulge

        // Front face (0..3), Back face (4..7), and 4 extruded 3D side faces (8..23)
        float[] vArr = new float[]{
                // Front face (+Z)
                -halfW,  halfH,  halfD,  0f, 0f, 1f,  0f, 0f,  1f, 1f, 1f, 1f,
                -halfW, -halfH,  halfD,  0f, 0f, 1f,  0f, 1f,  1f, 1f, 1f, 1f,
                 halfW, -halfH,  halfD,  0f, 0f, 1f,  1f, 1f,  1f, 1f, 1f, 1f,
                 halfW,  halfH,  halfD,  0f, 0f, 1f,  1f, 0f,  1f, 1f, 1f, 1f,
                // Back face (-Z)
                 halfW,  halfH, -halfD,  0f, 0f,-1f,  0f, 0f,  1f, 1f, 1f, 0.92f,
                 halfW, -halfH, -halfD,  0f, 0f,-1f,  0f, 1f,  1f, 1f, 1f, 0.92f,
                -halfW, -halfH, -halfD,  0f, 0f,-1f,  1f, 1f,  1f, 1f, 1f, 0.92f,
                -halfW,  halfH, -halfD,  0f, 0f,-1f,  1f, 0f,  1f, 1f, 1f, 0.92f,
                // Top edge (+Y)
                -halfW,  halfH, -halfD,  0f, 1f, 0f,  0f, 0f,  0.2f, 0.9f, 1f, 1f,
                -halfW,  halfH,  halfD,  0f, 1f, 0f,  0f, 0f,  0.2f, 0.9f, 1f, 1f,
                 halfW,  halfH,  halfD,  0f, 1f, 0f,  0f, 0f,  0.2f, 0.9f, 1f, 1f,
                 halfW,  halfH, -halfD,  0f, 1f, 0f,  0f, 0f,  0.2f, 0.9f, 1f, 1f,
                // Bottom edge (-Y)
                -halfW, -halfH,  halfD,  0f,-1f, 0f,  0f, 1f,  0.2f, 0.9f, 1f, 1f,
                -halfW, -halfH, -halfD,  0f,-1f, 0f,  0f, 1f,  0.2f, 0.9f, 1f, 1f,
                 halfW, -halfH, -halfD,  0f,-1f, 0f,  0f, 1f,  0.2f, 0.9f, 1f, 1f,
                 halfW, -halfH,  halfD,  0f,-1f, 0f,  0f, 1f,  0.2f, 0.9f, 1f, 1f,
                // Left edge (-X)
                -halfW,  halfH, -halfD, -1f, 0f, 0f,  0f, 0f,  0.2f, 0.9f, 1f, 1f,
                -halfW, -halfH, -halfD, -1f, 0f, 0f,  0f, 0f,  0.2f, 0.9f, 1f, 1f,
                -halfW, -halfH,  halfD, -1f, 0f, 0f,  0f, 0f,  0.2f, 0.9f, 1f, 1f,
                -halfW,  halfH,  halfD, -1f, 0f, 0f,  0f, 0f,  0.2f, 0.9f, 1f, 1f,
                // Right edge (+X)
                 halfW,  halfH,  halfD,  1f, 0f, 0f,  1f, 0f,  0.2f, 0.9f, 1f, 1f,
                 halfW, -halfH,  halfD,  1f, 0f, 0f,  1f, 0f,  0.2f, 0.9f, 1f, 1f,
                 halfW, -halfH, -halfD,  1f, 0f, 0f,  1f, 0f,  0.2f, 0.9f, 1f, 1f,
                 halfW,  halfH, -halfD,  1f, 0f, 0f,  1f, 0f,  0.2f, 0.9f, 1f, 1f
        };

        short[] iArr = new short[]{
                0, 1, 2, 0, 2, 3,
                4, 5, 6, 4, 6, 7,
                8, 9, 10, 8, 10, 11,
                12, 13, 14, 12, 14, 15,
                16, 17, 18, 16, 18, 19,
                20, 21, 22, 20, 22, 23
        };

        ByteBuffer vb = ByteBuffer.allocateDirect(vArr.length * 4);
        vb.order(ByteOrder.nativeOrder());
        surfaceVertexBuffer = vb.asFloatBuffer();
        surfaceVertexBuffer.put(vArr);
        surfaceVertexBuffer.position(0);

        ByteBuffer ib = ByteBuffer.allocateDirect(iArr.length * 2);
        ib.order(ByteOrder.nativeOrder());
        surfaceIndexBuffer = ib.asShortBuffer();
        surfaceIndexBuffer.put(iArr);
        surfaceIndexBuffer.position(0);
        surfaceIndexCount = iArr.length;
    }

    private int compileShader(int type, String src) {
        int shader = GLES20.glCreateShader(type);
        GLES20.glShaderSource(shader, src);
        GLES20.glCompileShader(shader);
        return shader;
    }
}
