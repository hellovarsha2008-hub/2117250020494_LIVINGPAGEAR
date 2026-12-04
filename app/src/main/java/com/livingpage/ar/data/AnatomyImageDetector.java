package com.livingpage.ar.data;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.util.Log;

import androidx.camera.core.ImageProxy;

import com.livingpage.ar.data.model.AnatomyTopic;

import java.io.InputStream;
import java.nio.ByteBuffer;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Hybrid Real-Time 2D Anatomy Diagram Classifier.
 * Combines:
 * 1. 4x4 Spatial Normalized Color & Luminance Grid matching against all 7 reference diagrams.
 * 2. Anatomical Color-Spectrum & Bilateral Symmetry rules (Heart red+blue, Skeleton low-sat,
 *    Kidneys dark brown+yellow, Lungs symmetric pink, Brain convoluted, Stomach J-pouch, Intestines coiled).
 */
public class AnatomyImageDetector {
    private static final String TAG = "AnatomyImageDetector";
    private static final int GRID_DIM = 4; // 4x4 spatial cells = 16 cells

    private final AnatomyRepository repository;
    private final List<AnatomyTopic> allTopics;
    private final Map<String, float[]> referenceSpatialGrids = new HashMap<>();
    private volatile float lastTargetOffsetX = 0f;
    private volatile float lastTargetOffsetY = 0f;

    public float getLastTargetOffsetX() { return lastTargetOffsetX; }
    public float getLastTargetOffsetY() { return lastTargetOffsetY; }

    public AnatomyImageDetector(Context context, List<AnatomyTopic> topics) {
        this.repository = AnatomyRepository.getInstance(context);
        this.allTopics = topics;

        for (AnatomyTopic topic : topics) {
            String path = "sample_targets/" + topic.getImageFileName();
            try (InputStream is = context.getAssets().open(path)) {
                Bitmap bmp = BitmapFactory.decodeStream(is);
                if (bmp != null) {
                    referenceSpatialGrids.put(topic.getId(), computeSpatialGrid(bmp));
                    bmp.recycle();
                }
            } catch (Exception e) {
                Log.e(TAG, "Error indexing target: " + path, e);
            }
        }
    }

    public static class ImageProfile {
        public float redFraction;
        public float blueFraction;
        public float pinkSalmonFraction;
        public float darkBrownFraction;
        public float yellowOrangeFraction;
        public float whiteCreamFraction;
        public float avgSaturation;
        public float bilateralSymmetry;
        public float avgLuminance;
        public float edgeDensity;
        public float centroidOffsetX;
        public float centroidOffsetY;
        public float[] spatialGrid = new float[GRID_DIM * GRID_DIM * 3];
    }

    /**
     * Real-time YUV_420_888 frame analyzer for CameraX ImageAnalysis.
     * Returns null if no clear anatomy diagram is in the center tracking region.
     */
    public AnatomyTopic detectFromImageProxy(ImageProxy image) {
        if (image == null || image.getPlanes().length < 3) return null;

        int w = image.getWidth();
        int h = image.getHeight();
        ImageProxy.PlaneProxy yPlane = image.getPlanes()[0];
        ImageProxy.PlaneProxy uPlane = image.getPlanes()[1];
        ImageProxy.PlaneProxy vPlane = image.getPlanes()[2];

        ByteBuffer yBuf = yPlane.getBuffer();
        ByteBuffer uBuf = uPlane.getBuffer();
        ByteBuffer vBuf = vPlane.getBuffer();

        int yRowStride = yPlane.getRowStride();
        int uvRowStride = uPlane.getRowStride();
        int uvPixelStride = uPlane.getPixelStride();

        int cropSize = Math.min(w, h) * 3 / 4;
        int startX = (w - cropSize) / 2;
        int startY = (h - cropSize) / 2;
        int step = Math.max(4, cropSize / 48);

        ProfileAccumulator acc = new ProfileAccumulator(startX, startY, cropSize, cropSize);

        for (int y = startY; y < startY + cropSize; y += step) {
            for (int x = startX; x < startX + cropSize; x += step) {
                int yIdx = y * yRowStride + x;
                int uvIdx = (y / 2) * uvRowStride + (x / 2) * uvPixelStride;
                if (yIdx >= yBuf.limit() || uvIdx >= uBuf.limit() || uvIdx >= vBuf.limit()) continue;

                int Y = yBuf.get(yIdx) & 0xFF;
                int U = (uBuf.get(uvIdx) & 0xFF) - 128;
                int V = (vBuf.get(uvIdx) & 0xFF) - 128;

                int r = clamp((int) (Y + 1.402f * V));
                int g = clamp((int) (Y - 0.344136f * U - 0.714136f * V));
                int b = clamp((int) (Y + 1.772f * U));

                acc.addSample(x, y, r, g, b);
            }
        }

        ImageProfile p = acc.build();
        this.lastTargetOffsetX = p.centroidOffsetX;
        this.lastTargetOffsetY = p.centroidOffsetY;
        boolean hasDiagramSignal = p.whiteCreamFraction > 0.05f
                || p.redFraction > 0.015f
                || p.pinkSalmonFraction > 0.03f
                || p.darkBrownFraction > 0.03f
                || p.edgeDensity > 0.05f;
        if (!hasDiagramSignal || p.avgLuminance < 20f) {
            return null;
        }
        return classifyProfile(p);
    }

    public AnatomyTopic detect(Bitmap cameraFrame) {
        if (cameraFrame == null) return null;

        int width = cameraFrame.getWidth();
        int height = cameraFrame.getHeight();
        int cropSize = Math.min(width, height) * 4 / 5;
        int startX = (width - cropSize) / 2;
        int startY = (height - cropSize) / 2;

        Bitmap centerCrop = Bitmap.createBitmap(cameraFrame, startX, startY, cropSize, cropSize);
        ImageProfile p = extractProfile(centerCrop);
        if (centerCrop != cameraFrame) centerCrop.recycle();
        return classifyProfile(p);
    }

    public ImageProfile extractProfile(Bitmap bitmap) {
        if (bitmap == null) return new ImageProfile();
        int w = bitmap.getWidth();
        int h = bitmap.getHeight();
        int step = Math.max(1, Math.min(w, h) / 56);

        ProfileAccumulator acc = new ProfileAccumulator(0, 0, w, h);
        for (int y = 0; y < h; y += step) {
            for (int x = 0; x < w; x += step) {
                int p = bitmap.getPixel(x, y);
                acc.addSample(x, y, Color.red(p), Color.green(p), Color.blue(p));
            }
        }
        return acc.build();
    }

    private float[] computeSpatialGrid(Bitmap bmp) {
        return extractProfile(bmp).spatialGrid;
    }

    private AnatomyTopic classifyProfile(ImageProfile p) {
        Map<String, Float> scores = new HashMap<>();
        for (AnatomyTopic topic : allTopics) {
            scores.put(topic.getId(), 0.0f);
        }

        // A. Spatial Grid Similarity against reference diagrams (0..35 pts)
        for (Map.Entry<String, float[]> refEntry : referenceSpatialGrids.entrySet()) {
            float[] ref = refEntry.getValue();
            float distSq = 0f;
            for (int i = 0; i < ref.length; i++) {
                float d = p.spatialGrid[i] - ref[i];
                distSq += d * d;
            }
            float simScore = Math.max(0f, 35.0f - distSq * 18.0f);
            scores.put(refEntry.getKey(), simScore);
        }

        // B. Anatomical Spectrum & Symmetry Rules
        // 1. HEART: Vivid Red + Blue vessels
        float heartBonus = 0f;
        if (p.redFraction > 0.025f) heartBonus += p.redFraction * 90.0f;
        if (p.blueFraction > 0.004f) heartBonus += p.blueFraction * 160.0f;
        if (p.redFraction > 0.025f && p.blueFraction > 0.003f) heartBonus += 65.0f;
        scores.put("heart", scores.get("heart") + heartBonus);

        // 2. SKELETON: Very low saturation, almost zero red/blue, bone-white/gray
        float skelBonus = 0f;
        if (p.avgSaturation < 0.18f) skelBonus += (0.24f - p.avgSaturation) * 160.0f;
        if (p.redFraction < 0.015f && p.blueFraction < 0.005f) skelBonus += 40.0f;
        if (p.redFraction > 0.025f || p.blueFraction > 0.008f) skelBonus -= 110.0f;
        scores.put("skeleton", scores.get("skeleton") + skelBonus);

        // 3. LUNGS: Bilateral symmetric pink/salmon lobes, low blue, high white background
        float lungsBonus = 0f;
        if (p.pinkSalmonFraction > 0.06f && p.bilateralSymmetry > 0.72f) lungsBonus += 45.0f;
        if (p.whiteCreamFraction > 0.45f && p.pinkSalmonFraction > 0.05f && p.blueFraction < 0.01f) lungsBonus += 25.0f;
        if (p.blueFraction > 0.018f) lungsBonus -= 25.0f;
        scores.put("lungs", scores.get("lungs") + lungsBonus);

        // 4. BRAIN: Convoluted folds (high edge density), lower white background, moderate saturation
        float brainBonus = 0f;
        if (p.edgeDensity > 0.16f && p.avgSaturation < 0.36f && p.blueFraction < 0.008f) brainBonus += 42.0f;
        if (p.pinkSalmonFraction > 0.08f && p.whiteCreamFraction < 0.35f) brainBonus += 24.0f;
        scores.put("brain", scores.get("brain") + brainBonus);

        // 5. STOMACH: Asymmetric J-pouch (low bilateral symmetry), warm orange/pink, high white bg
        float stomachBonus = 0f;
        if (p.bilateralSymmetry < 0.68f && (p.pinkSalmonFraction > 0.06f || p.yellowOrangeFraction > 0.04f)) {
            stomachBonus += 44.0f;
        }
        if (p.whiteCreamFraction > 0.55f && p.blueFraction < 0.008f) stomachBonus += 20.0f;
        scores.put("stomach", scores.get("stomach") + stomachBonus);

        // 6. INTESTINES: Dense central pink/tan coils + high edge density + symmetric frame
        float intBonus = 0f;
        if (p.pinkSalmonFraction > 0.16f && p.edgeDensity > 0.14f && p.blueFraction < 0.008f) intBonus += 48.0f;
        if (p.yellowOrangeFraction > 0.05f && p.bilateralSymmetry >= 0.65f) intBonus += 20.0f;
        scores.put("intestines", scores.get("intestines") + intBonus);

        // 7. KIDNEYS: Dark reddish-brown beans + yellow adrenals/ureters
        float kidBonus = 0f;
        if (p.darkBrownFraction > 0.04f) kidBonus += p.darkBrownFraction * 120.0f + 40.0f;
        if (p.yellowOrangeFraction > 0.02f && p.darkBrownFraction > 0.02f) kidBonus += 25.0f;
        scores.put("kidneys", scores.get("kidneys") + kidBonus);

        String bestOrganId = "heart";
        float bestScore = -999f;
        for (Map.Entry<String, Float> entry : scores.entrySet()) {
            if (entry.getValue() > bestScore) {
                bestScore = entry.getValue();
                bestOrganId = entry.getKey();
            }
        }
        Log.d(TAG, "Winner: " + bestOrganId + " (" + bestScore + ") | Scores=" + scores);
        return repository.getById(bestOrganId);
    }

    private static int clamp(int val) {
        return Math.max(0, Math.min(255, val));
    }

    private static class ProfileAccumulator {
        final int startX, startY, width, height, midX;
        int totalPix = 0;
        int redCount = 0, blueCount = 0, pinkCount = 0, darkBrownCount = 0, yellowCount = 0, whiteCount = 0;
        int edgeCount = 0;
        float satSum = 0f, lumSum = 0f, prevLum = -1f;
        int leftWeight = 0, rightWeight = 0;
        double weightSum = 0.0, sumWX = 0.0, sumWY = 0.0;

        final float[] cellR = new float[GRID_DIM * GRID_DIM];
        final float[] cellG = new float[GRID_DIM * GRID_DIM];
        final float[] cellB = new float[GRID_DIM * GRID_DIM];
        final int[] cellCount = new int[GRID_DIM * GRID_DIM];

        ProfileAccumulator(int startX, int startY, int width, int height) {
            this.startX = startX;
            this.startY = startY;
            this.width = Math.max(1, width);
            this.height = Math.max(1, height);
            this.midX = startX + width / 2;
        }

        void addSample(int x, int y, int r, int g, int b) {
            totalPix++;
            int maxC = Math.max(r, Math.max(g, b));
            int minC = Math.min(r, Math.min(g, b));
            float sat = maxC > 0 ? (float) (maxC - minC) / maxC : 0f;
            float lum = 0.299f * r + 0.587f * g + 0.114f * b;
            satSum += sat;
            lumSum += lum;

            if (prevLum >= 0 && Math.abs(lum - prevLum) > 26f) {
                edgeCount++;
            }
            prevLum = lum;

            if (r > 90 && r > g * 1.22f && r > b * 1.22f) {
                redCount++;
                if (x < midX) leftWeight++; else rightWeight++;
            }
            if (b > 70 && b > r * 1.12f && b > g * 1.06f) {
                blueCount++;
                if (x < midX) leftWeight++; else rightWeight++;
            }
            if (r > 120 && g > 60 && b > 60 && r > b * 1.10f && r > g * 1.04f) {
                pinkCount++;
                if (x < midX) leftWeight++; else rightWeight++;
            }
            if (r > 50 && r < 140 && g < 80 && b < 70 && r > g * 1.25f) {
                darkBrownCount++;
            }
            if (r > 150 && g > 110 && b < 95 && r > b * 1.5f) {
                yellowCount++;
            }
            if (r > 165 && g > 165 && b > 165 && Math.abs(r - g) < 25 && Math.abs(g - b) < 25) {
                whiteCount++;
            }

            // Track anatomical foreground centroid for real-world AR anchoring
            if (sat > 0.14f || lum < 160f) {
                float w = 1.0f + sat * 2.0f;
                float nx = ((x - startX) / (float) width) * 2.0f - 1.0f;
                float ny = ((y - startY) / (float) height) * 2.0f - 1.0f;
                sumWX += nx * w;
                sumWY += ny * w;
                weightSum += w;
            }

            int cx = Math.min(GRID_DIM - 1, Math.max(0, (x - startX) * GRID_DIM / width));
            int cy = Math.min(GRID_DIM - 1, Math.max(0, (y - startY) * GRID_DIM / height));
            int idx = cy * GRID_DIM + cx;
            cellR[idx] += r / 255f;
            cellG[idx] += g / 255f;
            cellB[idx] += b / 255f;
            cellCount[idx]++;
        }

        ImageProfile build() {
            ImageProfile prof = new ImageProfile();
            if (totalPix > 0) {
                prof.redFraction = (float) redCount / totalPix;
                prof.blueFraction = (float) blueCount / totalPix;
                prof.pinkSalmonFraction = (float) pinkCount / totalPix;
                prof.darkBrownFraction = (float) darkBrownCount / totalPix;
                prof.yellowOrangeFraction = (float) yellowCount / totalPix;
                prof.whiteCreamFraction = (float) whiteCount / totalPix;
                prof.avgSaturation = satSum / totalPix;
                prof.avgLuminance = lumSum / totalPix;
                prof.edgeDensity = (float) edgeCount / totalPix;
                int sideSum = leftWeight + rightWeight;
                prof.bilateralSymmetry = sideSum > 0
                        ? 1.0f - (Math.abs(leftWeight - rightWeight) / (float) sideSum)
                        : 0.5f;
                if (weightSum > 0) {
                    prof.centroidOffsetX = (float) Math.max(-0.8f, Math.min(0.8f, sumWX / weightSum));
                    prof.centroidOffsetY = (float) Math.max(-0.8f, Math.min(0.8f, sumWY / weightSum));
                }
            }
            for (int i = 0; i < GRID_DIM * GRID_DIM; i++) {
                int c = Math.max(1, cellCount[i]);
                prof.spatialGrid[i * 3] = cellR[i] / c;
                prof.spatialGrid[i * 3 + 1] = cellG[i] / c;
                prof.spatialGrid[i * 3 + 2] = cellB[i] / c;
            }
            return prof;
        }
    }
}
