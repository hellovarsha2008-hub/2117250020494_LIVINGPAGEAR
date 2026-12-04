package com.livingpage.ar.gl;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;
import java.nio.ShortBuffer;
import java.util.ArrayList;
import java.util.List;

/**
 * Pure Java 3D Procedural & Multi-Part Anatomical Mesh Builder for OpenGL ES 2.0.
 * Generates smooth-shaded 3D geometry (ellipsoids, curved tubes, tori, rings)
 * with accurate anatomical colors and surface normals for all 7 Living Page AR systems.
 */
public class AnatomyMeshBuilder {

    public static class MeshData {
        public final FloatBuffer vertexBuffer; // x, y, z, nx, ny, nz, r, g, b, a (10 floats)
        public final ShortBuffer indexBuffer;
        public final int indexCount;

        public MeshData(float[] vertices, short[] indices) {
            ByteBuffer vb = ByteBuffer.allocateDirect(vertices.length * 4);
            vb.order(ByteOrder.nativeOrder());
            vertexBuffer = vb.asFloatBuffer();
            vertexBuffer.put(vertices);
            vertexBuffer.position(0);

            ByteBuffer ib = ByteBuffer.allocateDirect(indices.length * 2);
            ib.order(ByteOrder.nativeOrder());
            indexBuffer = ib.asShortBuffer();
            indexBuffer.put(indices);
            indexBuffer.position(0);

            indexCount = indices.length;
        }
    }

    private final List<Float> verts = new ArrayList<>();
    private final List<Short> inds = new ArrayList<>();

    public static MeshData buildOrgan(String organId) {
        AnatomyMeshBuilder b = new AnatomyMeshBuilder();
        if (organId == null) organId = "heart";
        switch (organId) {
            case "lungs":
                b.buildLungs();
                break;
            case "heart":
                b.buildHeart();
                break;
            case "stomach":
                b.buildStomach();
                break;
            case "brain":
                b.buildBrain();
                break;
            case "skeleton":
                b.buildSkeleton();
                break;
            case "intestines":
                b.buildIntestines();
                break;
            case "kidneys":
                b.buildKidneys();
                break;
            default:
                b.buildHeart();
                break;
        }
        return b.compile();
    }

    public static MeshData buildArPedestal() {
        AnatomyMeshBuilder b = new AnatomyMeshBuilder();
        // Outer glowing cyan ring
        b.addTorus(0f, -0.78f, 0f, 0.72f, 0.022f, 48, 12, 0.0f, 0.90f, 1.0f, 0.85f);
        // Inner dashed-feel ring
        b.addTorus(0f, -0.78f, 0f, 0.50f, 0.015f, 40, 10, 0.22f, 0.74f, 0.97f, 0.75f);
        // Center anchor disc
        b.addEllipsoid(0f, -0.78f, 0f, 0.14f, 0.008f, 0.14f, 20, 8, 0.0f, 0.90f, 1.0f, 0.65f, 0f, 0f, 0f);
        return b.compile();
    }

    // ==================== 1. LUNGS & RESPIRATORY TREE ====================
    private void buildLungs() {
        // Trachea (cartilage-ringed windpipe)
        addTube(0f, 0.85f, 0f, 0f, 0.28f, 0f, 0.075f, 0.075f, 16, 0.82f, 0.88f, 0.91f, 1f);
        for (int i = 0; i < 6; i++) {
            float y = 0.35f + i * 0.085f;
            addTorus(0f, y, 0f, 0.082f, 0.016f, 20, 8, 0.92f, 0.95f, 0.97f, 1f);
        }
        // Left & Right Main Bronchi
        addTube(0f, 0.28f, 0f, -0.26f, 0.06f, 0.02f, 0.065f, 0.05f, 14, 0.82f, 0.88f, 0.91f, 1f);
        addTube(0f, 0.28f, 0f, 0.26f, 0.06f, 0.02f, 0.065f, 0.05f, 14, 0.82f, 0.88f, 0.91f, 1f);

        // Right Lung (3 Lobes - slightly wider)
        addEllipsoid(-0.34f, 0.16f, 0f, 0.26f, 0.26f, 0.22f, 24, 18, 0.96f, 0.56f, 0.65f, 1f, 0f, 0f, 0.15f);
        addEllipsoid(-0.37f, -0.08f, 0.02f, 0.28f, 0.22f, 0.23f, 24, 18, 0.94f, 0.50f, 0.60f, 1f, 0f, 0f, 0.05f);
        addEllipsoid(-0.38f, -0.32f, 0f, 0.30f, 0.22f, 0.24f, 24, 18, 0.92f, 0.45f, 0.56f, 1f, 0f, 0f, -0.05f);

        // Left Lung (2 Lobes - cardiac notch indentation)
        addEllipsoid(0.33f, 0.15f, 0f, 0.24f, 0.27f, 0.22f, 24, 18, 0.96f, 0.56f, 0.65f, 1f, 0f, 0f, -0.15f);
        addEllipsoid(0.38f, -0.24f, 0f, 0.26f, 0.28f, 0.23f, 24, 18, 0.92f, 0.46f, 0.57f, 1f, 0f, 0f, 0.05f);
    }

    // ==================== 2. HUMAN HEART ====================
    private void buildHeart() {
        // Main Muscular Ventricles (tilted anatomical apex pointing bottom-right in viewer space)
        addEllipsoid(0.06f, -0.18f, 0.02f, 0.34f, 0.44f, 0.30f, 28, 22, 0.84f, 0.15f, 0.17f, 1f, 0.08f, 0.0f, -0.32f);
        // Right Ventricle bulge
        addEllipsoid(-0.14f, -0.12f, 0.10f, 0.24f, 0.32f, 0.24f, 22, 16, 0.78f, 0.13f, 0.16f, 1f, 0f, 0f, -0.15f);
        // Right Atrium (dark crimson-purple)
        addEllipsoid(-0.28f, 0.12f, 0.04f, 0.19f, 0.20f, 0.18f, 20, 14, 0.65f, 0.14f, 0.22f, 1f, 0f, 0f, 0f);
        // Left Atrium
        addEllipsoid(0.22f, 0.16f, -0.04f, 0.18f, 0.17f, 0.17f, 20, 14, 0.82f, 0.18f, 0.22f, 1f, 0f, 0f, 0f);

        // Aortic Arch (Bright Arterial Red)
        addTube(0.02f, 0.18f, 0.02f, 0.02f, 0.52f, 0.0f, 0.11f, 0.10f, 16, 0.92f, 0.18f, 0.16f, 1f);
        addTube(0.02f, 0.52f, 0.0f, 0.18f, 0.58f, -0.06f, 0.10f, 0.09f, 14, 0.92f, 0.18f, 0.16f, 1f);
        addTube(0.18f, 0.58f, -0.06f, 0.16f, 0.26f, -0.15f, 0.09f, 0.08f, 14, 0.90f, 0.17f, 0.15f, 1f);
        // 3 Superior Aortic Branches
        addTube(-0.04f, 0.52f, 0.0f, -0.08f, 0.74f, 0.0f, 0.038f, 0.032f, 10, 0.94f, 0.20f, 0.18f, 1f);
        addTube(0.05f, 0.56f, -0.02f, 0.06f, 0.76f, -0.02f, 0.035f, 0.030f, 10, 0.94f, 0.20f, 0.18f, 1f);
        addTube(0.14f, 0.57f, -0.05f, 0.18f, 0.74f, -0.05f, 0.035f, 0.030f, 10, 0.94f, 0.20f, 0.18f, 1f);

        // Superior & Inferior Vena Cava (Vivid Venous Blue)
        addTube(-0.28f, 0.22f, -0.02f, -0.28f, 0.68f, -0.02f, 0.085f, 0.080f, 16, 0.13f, 0.50f, 0.88f, 1f);
        addTube(-0.26f, -0.02f, -0.06f, -0.26f, -0.48f, -0.06f, 0.080f, 0.075f, 14, 0.12f, 0.46f, 0.84f, 1f);

        // Pulmonary Artery Trunk (Blue, crossing in front)
        addTube(-0.04f, 0.14f, 0.14f, 0.10f, 0.40f, 0.08f, 0.085f, 0.075f, 16, 0.18f, 0.56f, 0.92f, 1f);
        addTube(0.10f, 0.40f, 0.08f, 0.34f, 0.38f, 0.02f, 0.060f, 0.050f, 12, 0.18f, 0.56f, 0.92f, 1f);
        addTube(0.10f, 0.40f, 0.08f, -0.18f, 0.38f, 0.04f, 0.060f, 0.050f, 12, 0.18f, 0.56f, 0.92f, 1f);

        // Coronary Artery Branches on Front Surface
        addTube(0.02f, 0.14f, 0.24f, 0.10f, -0.20f, 0.26f, 0.022f, 0.014f, 10, 0.96f, 0.28f, 0.20f, 1f);
        addTube(0.06f, -0.02f, 0.27f, -0.12f, -0.24f, 0.22f, 0.018f, 0.010f, 10, 0.96f, 0.28f, 0.20f, 1f);
        addTube(0.08f, -0.10f, 0.26f, 0.22f, -0.32f, 0.16f, 0.016f, 0.010f, 10, 0.20f, 0.58f, 0.94f, 1f);
    }

    // ==================== 3. STOMACH & GASTRIC ANATOMY ====================
    private void buildStomach() {
        // Esophagus
        addTube(-0.14f, 0.78f, 0f, -0.10f, 0.36f, 0f, 0.065f, 0.070f, 16, 0.95f, 0.55f, 0.45f, 1f);
        // Fundus (upper dome)
        addEllipsoid(0.14f, 0.36f, 0f, 0.24f, 0.22f, 0.20f, 22, 16, 0.96f, 0.52f, 0.40f, 1f, 0f, 0f, 0f);
        // Main Gastric Body (curved J-pouch)
        addEllipsoid(0.10f, 0.06f, 0.02f, 0.26f, 0.30f, 0.22f, 24, 18, 0.94f, 0.46f, 0.35f, 1f, 0f, 0f, -0.35f);
        // Antrum & Pylorus curve
        addEllipsoid(-0.12f, -0.22f, 0.02f, 0.22f, 0.16f, 0.17f, 20, 14, 0.93f, 0.48f, 0.38f, 1f, 0f, 0f, 0.4f);
        // Duodenum exit
        addTube(-0.26f, -0.20f, 0.02f, -0.38f, -0.46f, -0.02f, 0.075f, 0.065f, 14, 0.92f, 0.58f, 0.46f, 1f);
    }

    // ==================== 4. HUMAN BRAIN ====================
    private void buildBrain() {
        // Left & Right Cerebral Hemispheres with subtle sulci color variation
        addEllipsoid(-0.18f, 0.16f, 0f, 0.24f, 0.34f, 0.44f, 26, 20, 0.96f, 0.72f, 0.76f, 1f, 0.1f, 0f, 0.05f);
        addEllipsoid(0.18f, 0.16f, 0f, 0.24f, 0.34f, 0.44f, 26, 20, 0.96f, 0.72f, 0.76f, 1f, 0.1f, 0f, -0.05f);
        // Frontal & Parietal Gyri ridges
        for (int i = -2; i <= 2; i++) {
            float z = i * 0.14f;
            addTorus(-0.18f, 0.32f, z, 0.14f, 0.045f, 16, 8, 0.92f, 0.64f, 0.69f, 1f);
            addTorus(0.18f, 0.32f, z, 0.14f, 0.045f, 16, 8, 0.92f, 0.64f, 0.69f, 1f);
        }
        // Cerebellum (posterior-inferior)
        addEllipsoid(-0.15f, -0.18f, -0.24f, 0.16f, 0.15f, 0.17f, 18, 14, 0.80f, 0.58f, 0.72f, 1f, 0f, 0f, 0f);
        addEllipsoid(0.15f, -0.18f, -0.24f, 0.16f, 0.15f, 0.17f, 18, 14, 0.80f, 0.58f, 0.72f, 1f, 0f, 0f, 0f);
        // Brainstem / Pons / Medulla
        addTube(0f, -0.06f, -0.04f, 0f, -0.48f, -0.10f, 0.085f, 0.055f, 14, 0.88f, 0.76f, 0.82f, 1f);
    }

    // ==================== 5. SKELETAL SYSTEM ====================
    private void buildSkeleton() {
        float boneR = 0.93f, boneG = 0.92f, boneB = 0.86f;
        // Cranium & Jaw
        addEllipsoid(0f, 0.62f, 0f, 0.15f, 0.17f, 0.17f, 20, 16, boneR, boneG, boneB, 1f, 0f, 0f, 0f);
        addEllipsoid(0f, 0.48f, 0.06f, 0.09f, 0.08f, 0.10f, 14, 10, boneR * 0.95f, boneG * 0.95f, boneB * 0.95f, 1f, 0f, 0f, 0f);
        // Vertebral Column (Spine)
        for (int i = 0; i < 12; i++) {
            float y = 0.36f - i * 0.068f;
            addEllipsoid(0f, y, -0.06f, 0.055f, 0.028f, 0.055f, 12, 8, boneR * 0.9f, boneG * 0.9f, boneB * 0.9f, 1f, 0f, 0f, 0f);
        }
        // Sternum & Thoracic Rib Cage
        addTube(0f, 0.34f, 0.11f, 0f, 0.06f, 0.12f, 0.032f, 0.026f, 10, boneR, boneG, boneB, 1f);
        for (int i = 0; i < 6; i++) {
            float y = 0.30f - i * 0.052f;
            float rx = 0.14f + (i < 3 ? i * 0.03f : (5 - i) * 0.02f);
            addTorus(0f, y, 0.02f, rx, 0.015f, 24, 8, boneR, boneG, boneB, 1f);
        }
        // Pelvic Girdle
        addEllipsoid(-0.12f, -0.38f, 0f, 0.13f, 0.10f, 0.08f, 16, 12, boneR, boneG, boneB, 1f, 0f, 0f, 0.4f);
        addEllipsoid(0.12f, -0.38f, 0f, 0.13f, 0.10f, 0.08f, 16, 12, boneR, boneG, boneB, 1f, 0f, 0f, -0.4f);
        // Arms (Humerus + Radius)
        addTube(-0.24f, 0.32f, 0f, -0.30f, -0.18f, 0.02f, 0.028f, 0.022f, 10, boneR, boneG, boneB, 1f);
        addTube(0.24f, 0.32f, 0f, 0.30f, -0.18f, 0.02f, 0.028f, 0.022f, 10, boneR, boneG, boneB, 1f);
        // Femurs
        addTube(-0.14f, -0.44f, 0f, -0.16f, -0.74f, 0f, 0.034f, 0.028f, 12, boneR, boneG, boneB, 1f);
        addTube(0.14f, -0.44f, 0f, 0.16f, -0.74f, 0f, 0.034f, 0.028f, 12, boneR, boneG, boneB, 1f);
    }

    // ==================== 6. LARGE & SMALL INTESTINES ====================
    private void buildIntestines() {
        // Outer Colon Frame (Ascending, Transverse, Descending)
        float colR = 0.88f, colG = 0.50f, colB = 0.48f;
        for (int i = 0; i < 6; i++) {
            float y = -0.36f + i * 0.12f;
            addEllipsoid(-0.34f, y, 0f, 0.095f, 0.085f, 0.095f, 14, 10, colR, colG, colB, 1f, 0f, 0f, 0f);
            addEllipsoid(0.34f, y, 0f, 0.095f, 0.085f, 0.095f, 14, 10, colR, colG, colB, 1f, 0f, 0f, 0f);
        }
        for (int i = 0; i < 6; i++) {
            float x = -0.28f + i * 0.11f;
            addEllipsoid(x, 0.28f, 0.03f, 0.085f, 0.095f, 0.095f, 14, 10, colR, colG, colB, 1f, 0f, 0f, 0f);
        }
        // Central Coiled Small Intestine Loops
        float smR = 0.97f, smG = 0.68f, smB = 0.60f;
        for (int row = 0; row < 4; row++) {
            float y = 0.12f - row * 0.13f;
            addTorus(0f, y, 0.04f, 0.19f, 0.055f, 24, 10, smR, smG, smB, 1f);
        }
        // Rectum descending
        addTube(0.28f, -0.36f, 0f, 0.06f, -0.58f, -0.02f, 0.075f, 0.055f, 12, colR, colG, colB, 1f);
    }

    // ==================== 7. KIDNEYS & EXCRETORY SYSTEM ====================
    private void buildKidneys() {
        // Left & Right Bean-Shaped Kidneys (dark reddish-brown)
        addEllipsoid(-0.32f, 0.12f, 0f, 0.17f, 0.28f, 0.14f, 22, 16, 0.58f, 0.18f, 0.20f, 1f, 0f, 0f, -0.18f);
        addEllipsoid(0.32f, 0.06f, 0f, 0.17f, 0.28f, 0.14f, 22, 16, 0.58f, 0.18f, 0.20f, 1f, 0f, 0f, 0.18f);
        // Yellow Adrenal Glands on top
        addEllipsoid(-0.28f, 0.42f, 0f, 0.10f, 0.07f, 0.08f, 14, 10, 0.98f, 0.78f, 0.18f, 1f, 0f, 0f, 0f);
        addEllipsoid(0.28f, 0.36f, 0f, 0.10f, 0.07f, 0.08f, 14, 10, 0.98f, 0.78f, 0.18f, 1f, 0f, 0f, 0f);
        // Central Abdominal Aorta (Red) & Inferior Vena Cava (Blue)
        addTube(-0.04f, 0.48f, -0.02f, -0.04f, -0.52f, -0.02f, 0.055f, 0.055f, 14, 0.90f, 0.16f, 0.16f, 1f);
        addTube(0.06f, 0.48f, -0.02f, 0.06f, -0.52f, -0.02f, 0.055f, 0.055f, 14, 0.15f, 0.50f, 0.90f, 1f);
        // Renal Arteries & Veins
        addTube(-0.04f, 0.12f, 0f, -0.22f, 0.12f, 0f, 0.032f, 0.028f, 10, 0.90f, 0.16f, 0.16f, 1f);
        addTube(0.06f, 0.06f, 0f, 0.22f, 0.06f, 0f, 0.032f, 0.028f, 10, 0.15f, 0.50f, 0.90f, 1f);
        // Ureters (Yellow tubes descending to bladder)
        addTube(-0.22f, 0.02f, 0.02f, -0.10f, -0.56f, 0.04f, 0.022f, 0.020f, 10, 0.98f, 0.85f, 0.24f, 1f);
        addTube(0.22f, -0.04f, 0.02f, 0.10f, -0.56f, 0.04f, 0.022f, 0.020f, 10, 0.98f, 0.85f, 0.24f, 1f);
        // Urinary Bladder
        addEllipsoid(0f, -0.60f, 0.04f, 0.16f, 0.13f, 0.13f, 18, 14, 0.92f, 0.55f, 0.52f, 1f, 0f, 0f, 0f);
    }

    // ==================== PRIMITIVE GEOMETRY GENERATORS ====================
    private void addEllipsoid(float cx, float cy, float cz,
                              float rx, float ry, float rz,
                              int slices, int stacks,
                              float r, float g, float b, float a,
                              float rotX, float rotY, float rotZ) {
        int baseIdx = verts.size() / 10;
        float cosZ = (float) Math.cos(rotZ), sinZ = (float) Math.sin(rotZ);
        float cosX = (float) Math.cos(rotX), sinX = (float) Math.sin(rotX);

        for (int i = 0; i <= stacks; i++) {
            double phi = Math.PI * i / stacks;
            double sinPhi = Math.sin(phi);
            double cosPhi = Math.cos(phi);

            for (int j = 0; j <= slices; j++) {
                double theta = 2.0 * Math.PI * j / slices;
                double sinTheta = Math.sin(theta);
                double cosTheta = Math.cos(theta);

                float lx = (float) (rx * sinPhi * cosTheta);
                float ly = (float) (ry * cosPhi);
                float lz = (float) (rz * sinPhi * sinTheta);

                float nx = (float) (sinPhi * cosTheta / rx);
                float ny = (float) (cosPhi / ry);
                float nz = (float) (sinPhi * sinTheta / rz);
                float nLen = (float) Math.sqrt(nx * nx + ny * ny + nz * nz);
                if (nLen > 0) { nx /= nLen; ny /= nLen; nz /= nLen; }

                // Apply rotX then rotZ
                float y1 = ly * cosX - lz * sinX;
                float z1 = ly * sinX + lz * cosX;
                float x2 = lx * cosZ - y1 * sinZ;
                float y2 = lx * sinZ + y1 * cosZ;

                float ny1 = ny * cosX - nz * sinX;
                float nz1 = ny * sinX + nz * cosX;
                float nx2 = nx * cosZ - ny1 * sinZ;
                float ny2 = nx * sinZ + ny1 * cosZ;

                addVertex(cx + x2, cy + y2, cz + z1, nx2, ny2, nz1, r, g, b, a);
            }
        }

        for (int i = 0; i < stacks; i++) {
            for (int j = 0; j < slices; j++) {
                int first = baseIdx + i * (slices + 1) + j;
                int second = first + slices + 1;
                addTri(first, second, first + 1);
                addTri(second, second + 1, first + 1);
            }
        }
    }

    private void addTube(float x1, float y1, float z1,
                         float x2, float y2, float z2,
                         float r1, float r2, int slices,
                         float r, float g, float b, float a) {
        float dx = x2 - x1, dy = y2 - y1, dz = z2 - z1;
        float len = (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (len < 1e-5f) return;
        float ux = dx / len, uy = dy / len, uz = dz / len;

        // Find orthonormal basis (vx,vy,vz) and (wx,wy,wz)
        float ax = Math.abs(ux) < 0.9f ? 1f : 0f;
        float ay = Math.abs(ux) < 0.9f ? 0f : 1f;
        float az = 0f;

        float vx = uy * az - uz * ay;
        float vy = uz * ax - ux * az;
        float vz = ux * ay - uy * ax;
        float vLen = (float) Math.sqrt(vx * vx + vy * vy + vz * vz);
        vx /= vLen; vy /= vLen; vz /= vLen;

        float wx = uy * vz - uz * vy;
        float wy = uz * vx - ux * vz;
        float wz = ux * vy - uy * vx;

        int baseIdx = verts.size() / 10;
        for (int ring = 0; ring <= 1; ring++) {
            float cx = ring == 0 ? x1 : x2;
            float cy = ring == 0 ? y1 : y2;
            float cz = ring == 0 ? z1 : z2;
            float rad = ring == 0 ? r1 : r2;

            for (int j = 0; j <= slices; j++) {
                double theta = 2.0 * Math.PI * j / slices;
                float c = (float) Math.cos(theta);
                float s = (float) Math.sin(theta);

                float nx = c * vx + s * wx;
                float ny = c * vy + s * wy;
                float nz = c * vz + s * wz;

                addVertex(cx + rad * nx, cy + rad * ny, cz + rad * nz, nx, ny, nz, r, g, b, a);
            }
        }

        for (int j = 0; j < slices; j++) {
            int first = baseIdx + j;
            int second = first + slices + 1;
            addTri(first, second, first + 1);
            addTri(second, second + 1, first + 1);
        }
    }

    private void addTorus(float cx, float cy, float cz,
                          float majorR, float minorR,
                          int majorSegs, int minorSegs,
                          float r, float g, float b, float a) {
        int baseIdx = verts.size() / 10;
        for (int i = 0; i <= majorSegs; i++) {
            double u = 2.0 * Math.PI * i / majorSegs;
            float cosU = (float) Math.cos(u);
            float sinU = (float) Math.sin(u);

            for (int j = 0; j <= minorSegs; j++) {
                double v = 2.0 * Math.PI * j / minorSegs;
                float cosV = (float) Math.cos(v);
                float sinV = (float) Math.sin(v);

                float x = (majorR + minorR * cosV) * cosU;
                float y = minorR * sinV;
                float z = (majorR + minorR * cosV) * sinU;

                float nx = cosV * cosU;
                float ny = sinV;
                float nz = cosV * sinU;

                addVertex(cx + x, cy + y, cz + z, nx, ny, nz, r, g, b, a);
            }
        }

        for (int i = 0; i < majorSegs; i++) {
            for (int j = 0; j < minorSegs; j++) {
                int first = baseIdx + i * (minorSegs + 1) + j;
                int second = first + minorSegs + 1;
                addTri(first, second, first + 1);
                addTri(second, second + 1, first + 1);
            }
        }
    }

    private void addVertex(float x, float y, float z, float nx, float ny, float nz,
                           float r, float g, float b, float a) {
        verts.add(x); verts.add(y); verts.add(z);
        verts.add(nx); verts.add(ny); verts.add(nz);
        verts.add(r); verts.add(g); verts.add(b); verts.add(a);
    }

    private void addTri(int a, int b, int c) {
        inds.add((short) a);
        inds.add((short) b);
        inds.add((short) c);
    }

    private MeshData compile() {
        float[] vArr = new float[verts.size()];
        for (int i = 0; i < verts.size(); i++) vArr[i] = verts.get(i);
        short[] iArr = new short[inds.size()];
        for (int i = 0; i < inds.size(); i++) iArr[i] = inds.get(i);
        return new MeshData(vArr, iArr);
    }
}
