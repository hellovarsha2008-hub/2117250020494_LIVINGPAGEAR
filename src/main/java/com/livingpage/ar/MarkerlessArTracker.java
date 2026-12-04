package com.livingpage.ar;

import nu.pattern.OpenCV;
import org.opencv.calib3d.Calib3d;
import org.opencv.core.*;
import org.opencv.features2d.DescriptorMatcher;
import org.opencv.features2d.ORB;
import org.opencv.imgcodecs.Imgcodecs;
import org.opencv.imgproc.Imgproc;
import org.opencv.video.Video;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.util.*;

/**
 * OpenCV Markerless AR Engine (100% Pure Java via org.openpnp:opencv).
 * Supports TWO Markerless AR tracking modes:
 * 1. Markerless Natural-Feature Page Recognition (ORB + BFMatcher + RANSAC Homography)
 *    against the 7 reference anatomy diagrams in /targets/*.png.
 * 2. Markerless Surface Optical-Flow Tracking (goodFeaturesToTrack + calcOpticalFlowPyrLK)
 *    allowing any 3D organ to anchor directly onto any real-world desk/surface without markers.
 */
public class MarkerlessArTracker {

    static {
        OpenCV.loadLocally();
    }

    public static class TrackingResult {
        public final boolean tracked;
        public final String organId;
        public final double normX; // 0..1 screen center
        public final double normY; // 0..1 screen center
        public final double scale; // relative size
        public final int score;

        public TrackingResult(boolean tracked, String organId, double normX, double normY, double scale, int score) {
            this.tracked = tracked;
            this.organId = organId;
            this.normX = normX;
            this.normY = normY;
            this.scale = scale;
            this.score = score;
        }
    }

    private static class TargetEntry {
        final String organId;
        final MatOfKeyPoint keypoints = new MatOfKeyPoint();
        final Mat descriptors = new Mat();
        final Size size;

        TargetEntry(String organId, Mat imgGray, ORB orb) {
            this.organId = organId;
            this.size = imgGray.size();
            orb.detectAndCompute(imgGray, new Mat(), keypoints, descriptors);
        }
    }

    private final ORB orb = ORB.create(900);
    private final DescriptorMatcher matcher = DescriptorMatcher.create(DescriptorMatcher.BRUTEFORCE_HAMMING);
    private final List<TargetEntry> targets = new ArrayList<>();

    // Optical-flow markerless surface anchor state
    private Mat prevGray = null;
    private MatOfPoint2f anchorPts = null;
    private double anchorNormX = 0.5;
    private double anchorNormY = 0.5;
    private String surfaceOrganId = "heart";

    public MarkerlessArTracker() {
        for (AnatomyCatalog.OrganInfo info : AnatomyCatalog.getAll().values()) {
            loadTarget(info.id, "/targets/" + info.targetFile);
        }
    }

    private void loadTarget(String organId, String resourcePath) {
        try (InputStream is = getClass().getResourceAsStream(resourcePath)) {
            if (is == null) return;
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            byte[] buf = new byte[8192];
            int r;
            while ((r = is.read(buf)) != -1) baos.write(buf, 0, r);
            MatOfByte mob = new MatOfByte(baos.toByteArray());
            Mat gray = Imgcodecs.imdecode(mob, Imgcodecs.IMREAD_GRAYSCALE);
            if (!gray.empty()) {
                Imgproc.resize(gray, gray, new Size(480, Math.max(240, (int) (480.0 * gray.rows() / gray.cols()))));
                targets.add(new TargetEntry(organId, gray, orb));
            }
            gray.release();
        } catch (Exception ignored) {
        }
    }

    /**
     * Recognizes any of the 7 2D anatomy diagrams using ORB + RANSAC Homography.
     */
    public TrackingResult trackOrbPage(Mat bgrFrame) {
        if (bgrFrame == null || bgrFrame.empty() || targets.isEmpty()) {
            return new TrackingResult(false, null, 0.5, 0.5, 1.0, 0);
        }

        Mat gray = new Mat();
        Imgproc.cvtColor(bgrFrame, gray, Imgproc.COLOR_BGR2GRAY);

        MatOfKeyPoint frameKp = new MatOfKeyPoint();
        Mat frameDesc = new Mat();
        orb.detectAndCompute(gray, new Mat(), frameKp, frameDesc);
        gray.release();

        if (frameDesc.empty() || frameKp.rows() < 12) {
            frameKp.release();
            frameDesc.release();
            return new TrackingResult(false, null, 0.5, 0.5, 1.0, 0);
        }

        KeyPoint[] fKpArr = frameKp.toArray();
        TargetEntry bestTarget = null;
        int bestInliers = 0;
        double bestCenterX = 0.5, bestCenterY = 0.5, bestScale = 1.0;

        for (TargetEntry target : targets) {
            if (target.descriptors.empty()) continue;
            List<MatOfDMatch> knn = new ArrayList<>();
            matcher.knnMatch(target.descriptors, frameDesc, knn, 2);

            List<DMatch> good = new ArrayList<>();
            for (MatOfDMatch pair : knn) {
                DMatch[] arr = pair.toArray();
                if (arr.length >= 2 && arr[0].distance < 0.76f * arr[1].distance) {
                    good.add(arr[0]);
                }
            }
            if (good.size() < 12) continue;

            KeyPoint[] tKpArr = target.keypoints.toArray();
            List<Point> srcPts = new ArrayList<>();
            List<Point> dstPts = new ArrayList<>();
            for (DMatch m : good) {
                srcPts.add(tKpArr[m.queryIdx].pt);
                dstPts.add(fKpArr[m.trainIdx].pt);
            }

            MatOfPoint2f srcMat = new MatOfPoint2f();
            srcMat.fromList(srcPts);
            MatOfPoint2f dstMat = new MatOfPoint2f();
            dstMat.fromList(dstPts);
            Mat mask = new Mat();

            Mat H = Calib3d.findHomography(srcMat, dstMat, Calib3d.RANSAC, 5.0, mask);
            if (!H.empty()) {
                int inliers = Core.countNonZero(mask);
                if (inliers > bestInliers && inliers >= 10) {
                    Mat corners = new Mat(4, 1, CvType.CV_32FC2);
                    corners.put(0, 0,
                            0, 0,
                            target.size.width, 0,
                            target.size.width, target.size.height,
                            0, target.size.height);
                    Mat projected = new Mat();
                    Core.perspectiveTransform(corners, projected, H);
                    double[] p0 = projected.get(0, 0);
                    double[] p1 = projected.get(1, 0);
                    double[] p2 = projected.get(2, 0);
                    double[] p3 = projected.get(3, 0);

                    double cx = (p0[0] + p1[0] + p2[0] + p3[0]) / (4.0 * bgrFrame.cols());
                    double cy = (p0[1] + p1[1] + p2[1] + p3[1]) / (4.0 * bgrFrame.rows());
                    double diag = Math.hypot(p2[0] - p0[0], p2[1] - p0[1]);
                    double frameDiag = Math.hypot(bgrFrame.cols(), bgrFrame.rows());
                    double scale = Math.max(0.55, Math.min(1.85, (diag / frameDiag) * 1.85));

                    if (cx > 0.05 && cx < 0.95 && cy > 0.05 && cy < 0.95) {
                        bestInliers = inliers;
                        bestTarget = target;
                        bestCenterX = cx;
                        bestCenterY = cy;
                        bestScale = scale;
                    }
                    corners.release();
                    projected.release();
                }
            }
            srcMat.release();
            dstMat.release();
            mask.release();
            H.release();
        }

        frameKp.release();
        frameDesc.release();

        if (bestTarget != null) {
            return new TrackingResult(true, bestTarget.organId, bestCenterX, bestCenterY, bestScale, bestInliers);
        }
        return new TrackingResult(false, null, 0.5, 0.5, 1.0, 0);
    }

    /**
     * Anchors a 3D organ onto any real-world surface without a printed marker using Optical Flow.
     */
    public void anchorSurfacePoint(Mat bgrFrame, double normX, double normY, String organId) {
        this.anchorNormX = Math.max(0.1, Math.min(0.9, normX));
        this.anchorNormY = Math.max(0.1, Math.min(0.9, normY));
        this.surfaceOrganId = organId;

        if (bgrFrame == null || bgrFrame.empty()) return;
        Mat gray = new Mat();
        Imgproc.cvtColor(bgrFrame, gray, Imgproc.COLOR_BGR2GRAY);
        MatOfPoint corners = new MatOfPoint();
        Imgproc.goodFeaturesToTrack(gray, corners, 60, 0.01, 15);

        if (prevGray != null) prevGray.release();
        prevGray = gray;
        if (anchorPts != null) anchorPts.release();
        anchorPts = new MatOfPoint2f(corners.toArray());
        corners.release();
    }

    public TrackingResult trackSurfaceFlow(Mat bgrFrame, String selectedOrganId) {
        this.surfaceOrganId = selectedOrganId;
        if (bgrFrame == null || bgrFrame.empty()) {
            return new TrackingResult(true, surfaceOrganId, anchorNormX, anchorNormY, 1.0, 0);
        }
        Mat gray = new Mat();
        Imgproc.cvtColor(bgrFrame, gray, Imgproc.COLOR_BGR2GRAY);

        if (prevGray == null || anchorPts == null || anchorPts.rows() < 12) {
            anchorSurfacePoint(bgrFrame, anchorNormX, anchorNormY, surfaceOrganId);
            gray.release();
            return new TrackingResult(true, surfaceOrganId, anchorNormX, anchorNormY, 1.0, 0);
        }

        MatOfPoint2f nextPts = new MatOfPoint2f();
        MatOfByte status = new MatOfByte();
        MatOfFloat err = new MatOfFloat();
        Video.calcOpticalFlowPyrLK(prevGray, gray, anchorPts, nextPts, status, err);

        Point[] pPrev = anchorPts.toArray();
        Point[] pNext = nextPts.toArray();
        byte[] st = status.toArray();

        double dxSum = 0, dySum = 0;
        int valid = 0;
        List<Point> kept = new ArrayList<>();
        for (int i = 0; i < st.length; i++) {
            if (st[i] == 1) {
                dxSum += (pNext[i].x - pPrev[i].x);
                dySum += (pNext[i].y - pPrev[i].y);
                kept.add(pNext[i]);
                valid++;
            }
        }

        if (valid >= 8) {
            anchorNormX = Math.max(0.15, Math.min(0.85, anchorNormX + (dxSum / valid) / bgrFrame.cols()));
            anchorNormY = Math.max(0.15, Math.min(0.85, anchorNormY + (dySum / valid) / bgrFrame.rows()));
            anchorPts.fromList(kept);
        } else {
            MatOfPoint fresh = new MatOfPoint();
            Imgproc.goodFeaturesToTrack(gray, fresh, 60, 0.01, 15);
            anchorPts.fromList(fresh.toList());
            fresh.release();
        }

        prevGray.release();
        prevGray = gray;
        nextPts.release();
        status.release();
        err.release();

        return new TrackingResult(true, surfaceOrganId, anchorNormX, anchorNormY, 1.0, valid);
    }
}
