package com.livingpage.ar;

import javafx.geometry.Point3D;
import javafx.scene.Group;
import javafx.scene.Node;
import javafx.scene.paint.Color;
import javafx.scene.paint.PhongMaterial;
import javafx.scene.shape.*;
import javafx.scene.transform.Rotate;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.List;

/**
 * Pure JavaFX 3D Composite Anatomical Mesh Builder.
 * Builds all 7 organs using Sphere, Cylinder, Box, and custom TriangleMesh + PhongMaterial,
 * with optional .obj model loading from /models/<id>.obj.
 */
public final class Anatomy3DMeshBuilder {

    public static Group buildOrganGroup(String organId) {
        Group optionalObj = tryLoadObj("/models/" + organId + ".obj");
        if (optionalObj != null) return optionalObj;

        Group group = new Group();
        switch (organId) {
            case "heart" -> buildHeart(group);
            case "lungs" -> buildLungs(group);
            case "kidney" -> buildKidney(group);
            case "intestines" -> buildIntestines(group);
            case "skeleton" -> buildSkeleton(group);
            case "stomach" -> buildStomach(group);
            case "brain" -> buildBrain(group);
            default -> buildHeart(group);
        }
        group.getChildren().add(buildArPedestal());
        return group;
    }

    private static Node buildArPedestal() {
        Cylinder ring = new Cylinder(95, 3, 48);
        ring.setMaterial(mat(Color.rgb(0, 229, 255, 0.35), Color.CYAN));
        ring.setTranslateY(108);
        return ring;
    }

    private static void buildHeart(Group g) {
        PhongMaterial crimson = mat(Color.rgb(212, 34, 44), Color.rgb(255, 140, 140));
        PhongMaterial darkRed = mat(Color.rgb(156, 22, 38), Color.rgb(220, 100, 100));
        PhongMaterial artRed = mat(Color.rgb(235, 45, 40), Color.rgb(255, 160, 160));
        PhongMaterial veinBlue = mat(Color.rgb(30, 118, 224), Color.rgb(140, 210, 255));

        // Left & Right Ventricles (sculpted tapered chambers)
        Sphere lv = ellipsoid(16, 16, 0, 38, 52, 34, crimson, 18);
        Sphere rv = ellipsoid(-20, 18, 12, 28, 42, 28, darkRed, -12);
        // Atria
        Sphere ra = ellipsoid(-38, -22, 4, 24, 26, 22, darkRed, 0);
        Sphere la = ellipsoid(34, -22, -4, 22, 22, 22, crimson, 0);
        // Aortic Arch + branches
        Node aorta = tube(new Point3D(4, -22, 2), new Point3D(10, -76, -4), 13, artRed);
        Node aortaDesc = tube(new Point3D(10, -76, -4), new Point3D(24, 20, -24), 11, artRed);
        Node br1 = tube(new Point3D(-2, -68, 0), new Point3D(-10, -96, 0), 4.5, artRed);
        Node br2 = tube(new Point3D(8, -74, -2), new Point3D(8, -98, -2), 4.2, artRed);
        Node br3 = tube(new Point3D(18, -72, -5), new Point3D(26, -94, -5), 4.2, artRed);
        // Vena Cava & Pulmonary Trunk (Blue)
        Node svc = tube(new Point3D(-38, -20, -2), new Point3D(-40, -82, -2), 10, veinBlue);
        Node ivc = tube(new Point3D(-36, 0, -6), new Point3D(-36, 62, -6), 9, veinBlue);
        Node pulm = tube(new Point3D(-6, -18, 18), new Point3D(12, -52, 6), 10, veinBlue);
        Node pulmL = tube(new Point3D(12, -52, 6), new Point3D(48, -48, 0), 7, veinBlue);
        // Coronary Arteries
        Node cor1 = tube(new Point3D(4, -18, 32), new Point3D(16, 38, 30), 2.8, artRed);
        Node cor2 = tube(new Point3D(10, 8, 34), new Point3D(-14, 42, 28), 2.2, artRed);

        g.getChildren().addAll(lv, rv, ra, la, aorta, aortaDesc, br1, br2, br3, svc, ivc, pulm, pulmL, cor1, cor2);
    }

    private static void buildLungs(Group g) {
        PhongMaterial tracheaMat = mat(Color.rgb(210, 224, 232), Color.WHITE);
        PhongMaterial lungPink = mat(Color.rgb(242, 138, 158), Color.rgb(255, 210, 220));
        PhongMaterial lobeDark = mat(Color.rgb(225, 118, 142), Color.rgb(255, 195, 208));

        Node trachea = tube(new Point3D(0, -92, 0), new Point3D(0, -24, 0), 9, tracheaMat);
        g.getChildren().add(trachea);
        for (int i = 0; i < 6; i++) {
            Cylinder ring = new Cylinder(10.5, 4, 20);
            ring.setMaterial(tracheaMat);
            ring.setTranslateY(-82 + i * 10);
            g.getChildren().add(ring);
        }
        Node brR = tube(new Point3D(0, -24, 0), new Point3D(-34, -2, 2), 7, tracheaMat);
        Node brL = tube(new Point3D(0, -24, 0), new Point3D(34, -2, 2), 7, tracheaMat);

        // Right Lung (3 lobes) & Left Lung (2 lobes)
        Sphere rSup = ellipsoid(-44, -26, 0, 30, 32, 26, lungPink, 10);
        Sphere rMid = ellipsoid(-48, 6, 2, 33, 28, 28, lobeDark, 4);
        Sphere rInf = ellipsoid(-50, 38, 0, 35, 28, 29, lungPink, -5);
        Sphere lSup = ellipsoid(44, -22, 0, 29, 34, 26, lungPink, -10);
        Sphere lInf = ellipsoid(50, 28, 0, 32, 36, 28, lobeDark, 5);

        g.getChildren().addAll(brR, brL, rSup, rMid, rInf, lSup, lInf);
    }

    private static void buildKidney(Group g) {
        PhongMaterial renal = mat(Color.rgb(152, 46, 52), Color.rgb(220, 130, 130));
        PhongMaterial adrenal = mat(Color.rgb(246, 198, 42), Color.rgb(255, 240, 160));
        PhongMaterial artRed = mat(Color.rgb(225, 42, 42), Color.rgb(255, 150, 150));
        PhongMaterial veinBlue = mat(Color.rgb(36, 126, 232), Color.rgb(150, 210, 255));
        PhongMaterial ureterMat = mat(Color.rgb(242, 212, 65), Color.WHITE);

        Sphere kR = ellipsoid(-44, -12, 0, 24, 42, 18, renal, -12);
        Sphere kL = ellipsoid(44, -18, 0, 24, 42, 18, renal, 12);
        Sphere adR = ellipsoid(-38, -58, 0, 14, 10, 12, adrenal, 0);
        Sphere adL = ellipsoid(38, -64, 0, 14, 10, 12, adrenal, 0);

        Node aorta = tube(new Point3D(-7, -68, -2), new Point3D(-7, 58, -2), 7, artRed);
        Node vc = tube(new Point3D(7, -68, -2), new Point3D(7, 58, -2), 7, veinBlue);
        Node rArt = tube(new Point3D(-7, -12, 0), new Point3D(-30, -12, 0), 4, artRed);
        Node lVein = tube(new Point3D(7, -18, 0), new Point3D(30, -18, 0), 4, veinBlue);
        Node uR = tube(new Point3D(-28, -4, 4), new Point3D(-12, 74, 6), 3.2, ureterMat);
        Node uL = tube(new Point3D(28, -10, 4), new Point3D(12, 74, 6), 3.2, ureterMat);
        Sphere bladder = ellipsoid(0, 78, 6, 22, 16, 16, mat(Color.rgb(232, 134, 124), Color.WHITE), 0);

        g.getChildren().addAll(kR, kL, adR, adL, aorta, vc, rArt, lVein, uR, uL, bladder);
    }

    private static void buildIntestines(Group g) {
        PhongMaterial colonMat = mat(Color.rgb(220, 122, 118), Color.rgb(255, 200, 195));
        PhongMaterial smallMat = mat(Color.rgb(246, 174, 152), Color.rgb(255, 225, 210));

        // Ascending, Transverse, Descending Colon haustra
        for (int i = 0; i < 6; i++) {
            g.getChildren().add(ellipsoid(-50, 48 - i * 18, 0, 14, 12, 14, colonMat, 0));
            g.getChildren().add(ellipsoid(50, 48 - i * 18, 0, 14, 12, 14, colonMat, 0));
        }
        for (int i = 0; i < 6; i++) {
            g.getChildren().add(ellipsoid(-40 + i * 16, -46, 4, 13, 14, 14, colonMat, 0));
        }
        // Coiled Small Intestine TriangleMesh torus loops
        for (int row = 0; row < 4; row++) {
            MeshView loop = createTorusMesh(26, 8, 28, 12, smallMat);
            loop.setTranslateY(-20 + row * 19);
            loop.setTranslateZ(6);
            g.getChildren().add(loop);
        }
    }

    private static void buildSkeleton(Group g) {
        PhongMaterial bone = mat(Color.rgb(236, 232, 218), Color.WHITE);
        PhongMaterial joint = mat(Color.rgb(206, 200, 186), Color.WHITE);

        Sphere cranium = ellipsoid(0, -86, 0, 22, 24, 25, bone, 0);
        Sphere jaw = ellipsoid(0, -66, 8, 14, 12, 14, joint, 0);
        g.getChildren().addAll(cranium, jaw);

        for (int i = 0; i < 12; i++) {
            g.getChildren().add(ellipsoid(0, -52 + i * 9, -8, 7, 3.5, 7, joint, 0));
        }
        Node sternum = tube(new Point3D(0, -48, 16), new Point3D(0, -10, 18), 4.5, bone);
        g.getChildren().add(sternum);

        for (int i = 0; i < 6; i++) {
            MeshView rib = createTorusMesh(22 + (i < 3 ? i * 4 : (5 - i) * 3), 2.5f, 28, 8, bone);
            rib.setTranslateY(-44 + i * 8);
            rib.setTranslateZ(4);
            g.getChildren().add(rib);
        }
        // Clavicles, Pelvis, Arms, Femurs
        g.getChildren().addAll(
                tube(new Point3D(-4, -50, 14), new Point3D(-36, -48, 2), 3, bone),
                tube(new Point3D(4, -50, 14), new Point3D(36, -48, 2), 3, bone),
                ellipsoid(-18, 28, 0, 18, 14, 11, bone, 25),
                ellipsoid(18, 28, 0, 18, 14, 11, bone, -25),
                tube(new Point3D(-36, -48, 2), new Point3D(-46, 12, 4), 4, bone),
                tube(new Point3D(36, -48, 2), new Point3D(46, 12, 4), 4, bone),
                tube(new Point3D(-20, 34, 0), new Point3D(-22, 86, 0), 5, bone),
                tube(new Point3D(20, 34, 0), new Point3D(22, 86, 0), 5, bone)
        );
    }

    private static void buildStomach(Group g) {
        PhongMaterial gastric = mat(Color.rgb(242, 126, 96), Color.rgb(255, 200, 185));
        Node esoph = tube(new Point3D(-22, -84, 0), new Point3D(-14, -36, 0), 9, gastric);
        Sphere fundus = ellipsoid(18, -36, 0, 28, 26, 25, gastric, 0);
        Sphere body = ellipsoid(12, 0, 4, 32, 38, 28, gastric, -22);
        Sphere pylorus = ellipsoid(-18, 32, 4, 26, 20, 21, gastric, 26);
        Node duo = tube(new Point3D(-28, 34, 4), new Point3D(-50, 62, -2), 10, gastric);
        g.getChildren().addAll(esoph, fundus, body, pylorus, duo);
    }

    private static void buildBrain(Group g) {
        PhongMaterial cortex = mat(Color.rgb(244, 182, 192), Color.rgb(255, 230, 235));
        PhongMaterial cerebMat = mat(Color.rgb(206, 148, 184), Color.rgb(245, 210, 230));
        PhongMaterial stemMat = mat(Color.rgb(228, 198, 208), Color.WHITE);

        Sphere leftH = ellipsoid(24, -18, 0, 32, 44, 58, cortex, -6);
        Sphere rightH = ellipsoid(-24, -18, 0, 32, 44, 58, cortex, 6);
        g.getChildren().addAll(leftH, rightH);

        for (int i = -2; i <= 2; i++) {
            MeshView gyrusL = createTorusMesh(18, 6, 20, 8, cortex);
            gyrusL.setTranslateX(24);
            gyrusL.setTranslateY(-34);
            gyrusL.setTranslateZ(i * 18);
            MeshView gyrusR = createTorusMesh(18, 6, 20, 8, cortex);
            gyrusR.setTranslateX(-24);
            gyrusR.setTranslateY(-34);
            gyrusR.setTranslateZ(i * 18);
            g.getChildren().addAll(gyrusL, gyrusR);
        }

        Sphere cerebL = ellipsoid(20, 26, -32, 22, 19, 22, cerebMat, 0);
        Sphere cerebR = ellipsoid(-20, 26, -32, 22, 19, 22, cerebMat, 0);
        Node stem = tube(new Point3D(0, 10, -8), new Point3D(0, 64, -14), 12, stemMat);
        g.getChildren().addAll(cerebL, cerebR, stem);
    }

    // ==================== PRIMITIVES & OPTIONAL OBJ LOADER ====================
    private static Sphere ellipsoid(double cx, double cy, double cz, double rx, double ry, double rz,
                                    PhongMaterial mat, double rotZDeg) {
        Sphere s = new Sphere(1.0, 28);
        s.setScaleX(rx);
        s.setScaleY(ry);
        s.setScaleZ(rz);
        s.setTranslateX(cx);
        s.setTranslateY(cy);
        s.setTranslateZ(cz);
        if (rotZDeg != 0) s.getTransforms().add(new Rotate(rotZDeg, Rotate.Z_AXIS));
        s.setMaterial(mat);
        return s;
    }

    private static Node tube(Point3D p1, Point3D p2, double radius, PhongMaterial mat) {
        Point3D diff = p2.subtract(p1);
        double height = diff.magnitude();
        Cylinder cyl = new Cylinder(radius, Math.max(1.0, height), 18);
        cyl.setMaterial(mat);
        Point3D mid = p1.midpoint(p2);
        cyl.setTranslateX(mid.getX());
        cyl.setTranslateY(mid.getY());
        cyl.setTranslateZ(mid.getZ());

        Point3D yAxis = new Point3D(0, 1, 0);
        Point3D axis = yAxis.crossProduct(diff);
        double angle = Math.toDegrees(Math.acos(Math.max(-1.0, Math.min(1.0, yAxis.dotProduct(diff.normalize())))));
        if (axis.magnitude() > 1e-4) {
            cyl.getTransforms().add(new Rotate(angle, axis));
        }
        return cyl;
    }

    private static MeshView createTorusMesh(float majorR, float minorR, int majorSegs, int minorSegs, PhongMaterial mat) {
        TriangleMesh mesh = new TriangleMesh();
        for (int i = 0; i <= majorSegs; i++) {
            double u = 2.0 * Math.PI * i / majorSegs;
            float cu = (float) Math.cos(u), su = (float) Math.sin(u);
            for (int j = 0; j <= minorSegs; j++) {
                double v = 2.0 * Math.PI * j / minorSegs;
                float cv = (float) Math.cos(v), sv = (float) Math.sin(v);
                mesh.getPoints().addAll((majorR + minorR * cv) * cu, minorR * sv, (majorR + minorR * cv) * su);
            }
        }
        mesh.getTexCoords().addAll(0f, 0f);
        for (int i = 0; i < majorSegs; i++) {
            for (int j = 0; j < minorSegs; j++) {
                int a = i * (minorSegs + 1) + j;
                int b = (i + 1) * (minorSegs + 1) + j;
                mesh.getFaces().addAll(a, 0, b, 0, a + 1, 0);
                mesh.getFaces().addAll(b, 0, b + 1, 0, a + 1, 0);
            }
        }
        MeshView mv = new MeshView(mesh);
        mv.setMaterial(mat);
        return mv;
    }

    private static PhongMaterial mat(Color diffuse, Color specular) {
        PhongMaterial m = new PhongMaterial(diffuse);
        m.setSpecularColor(specular);
        m.setSpecularPower(36.0);
        return m;
    }

    private static Group tryLoadObj(String resourcePath) {
        try (InputStream is = Anatomy3DMeshBuilder.class.getResourceAsStream(resourcePath)) {
            if (is == null) return null;
            BufferedReader br = new BufferedReader(new InputStreamReader(is));
            TriangleMesh mesh = new TriangleMesh();
            List<Integer> faceIndices = new ArrayList<>();
            String line;
            while ((line = br.readLine()) != null) {
                line = line.trim();
                if (line.startsWith("v ")) {
                    String[] p = line.split("\\s+");
                    mesh.getPoints().addAll(Float.parseFloat(p[1]) * 75f, -Float.parseFloat(p[2]) * 75f, Float.parseFloat(p[3]) * 75f);
                } else if (line.startsWith("f ")) {
                    String[] p = line.split("\\s+");
                    int v1 = Integer.parseInt(p[1].split("/")[0]) - 1;
                    int v2 = Integer.parseInt(p[2].split("/")[0]) - 1;
                    int v3 = Integer.parseInt(p[3].split("/")[0]) - 1;
                    faceIndices.add(v1); faceIndices.add(0);
                    faceIndices.add(v2); faceIndices.add(0);
                    faceIndices.add(v3); faceIndices.add(0);
                }
            }
            if (faceIndices.isEmpty()) return null;
            mesh.getTexCoords().addAll(0f, 0f);
            for (int idx : faceIndices) mesh.getFaces().addAll(idx);
            MeshView mv = new MeshView(mesh);
            mv.setMaterial(mat(Color.CORAL, Color.WHITE));
            return new Group(mv);
        } catch (Exception e) {
            return null;
        }
    }
}
