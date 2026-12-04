package com.livingpage.ar;

import javafx.animation.AnimationTimer;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Point3D;
import javafx.geometry.Pos;
import javafx.scene.*;
import javafx.scene.control.*;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.input.MouseEvent;
import javafx.scene.input.ScrollEvent;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.paint.PhongMaterial;
import javafx.scene.shape.Sphere;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.transform.Rotate;
import javafx.stage.Stage;
import nu.pattern.OpenCV;
import org.opencv.core.Mat;
import org.opencv.core.MatOfByte;
import org.opencv.imgcodecs.Imgcodecs;
import org.opencv.videoio.VideoCapture;

import java.io.ByteArrayInputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * LivingPage AR - 100% Pure Java, JavaFX 3D & OpenCV Markerless AR Application.
 */
public class LivingPageArApp extends Application {

    static {
        OpenCV.loadLocally();
    }

    private MarkerlessArTracker tracker;
    private VideoCapture capture;
    private ExecutorService cameraExecutor;
    private final AtomicBoolean cameraRunning = new AtomicBoolean(false);
    private final Mat latestFrame = new Mat();

    private ImageView cameraImageView;
    private SubScene subScene3D;
    private Group world3DRoot;
    private Group activeOrganGroup;
    private Pane labelOverlayPane;

    private final Rotate rotX = new Rotate(10, Rotate.X_AXIS);
    private final Rotate rotY = new Rotate(-15, Rotate.Y_AXIS);
    private double userZoom = 1.0;
    private double anchorX, anchorY;

    private boolean showLabels = true;
    private boolean markerlessSurfaceMode = false;
    private String currentOrganId = "heart";
    private boolean modelVisible = false;

    private double smoothNormX = 0.5, smoothNormY = 0.5, smoothScale = 1.0;

    // UI Controls
    private TextField txtCameraSource;
    private Button btnStartStop;
    private ComboBox<String> cmbMode;
    private ComboBox<String> cmbOrgan;
    private Label lblStatusBadge;
    private Label lblOrganHeader;
    private Label lblOrganSummary;
    private Label lblPartName;
    private Label lblPartDesc;
    private VBox sideInfoPanel;

    private static class PinBinding {
        final Sphere pinNode;
        final Button labelBtn;
        final AnatomyCatalog.OrganPart part;

        PinBinding(Sphere pinNode, Button labelBtn, AnatomyCatalog.OrganPart part) {
            this.pinNode = pinNode;
            this.labelBtn = labelBtn;
            this.part = part;
        }
    }

    private final List<PinBinding> activePins = new ArrayList<>();

    @Override
    public void start(Stage stage) {
        tracker = new MarkerlessArTracker();

        BorderPane root = new BorderPane();
        root.setStyle("-fx-background-color: #090e1a;");

        root.setTop(buildTopToolbar());
        root.setCenter(buildArViewport());
        root.setRight(buildSideInfoPanel());

        Scene scene = new Scene(root, 1340, 840);
        stage.setTitle("LivingPage AR - JavaFX 3D + OpenCV Markerless AR");
        stage.setScene(scene);
        stage.setMinWidth(1060);
        stage.setMinHeight(680);
        stage.show();

        startProjectionLoop();
        startCamera();
    }

    private HBox buildTopToolbar() {
        HBox bar = new HBox(10);
        bar.setAlignment(Pos.CENTER_LEFT);
        bar.setPadding(new Insets(10, 16, 10, 16));
        bar.setStyle("-fx-background-color: #0f172a; -fx-border-color: #334155; -fx-border-width: 0 0 1 0;");

        Label title = new Label("LIVINGPAGE AR");
        title.setFont(Font.font("Segoe UI", FontWeight.BOLD, 18));
        title.setTextFill(Color.web("#38bdf8"));

        Label camLbl = new Label("Camera:");
        camLbl.setTextFill(Color.web("#cbd5e1"));
        txtCameraSource = new TextField("0");
        txtCameraSource.setPrefWidth(175);
        txtCameraSource.setPromptText("0 or http://192.168.1.x:8080/video");
        txtCameraSource.setStyle("-fx-background-color: #1e293b; -fx-text-fill: white; -fx-border-color: #475569; -fx-border-radius: 6; -fx-background-radius: 6;");

        btnStartStop = new Button("Stop Camera");
        btnStartStop.setStyle("-fx-background-color: #0284c7; -fx-text-fill: white; -fx-font-weight: bold; -fx-background-radius: 6;");
        btnStartStop.setOnAction(e -> {
            if (cameraRunning.get()) stopCamera();
            else startCamera();
        });

        cmbMode = new ComboBox<>();
        cmbMode.getItems().addAll("Markerless Page (ORB)", "Markerless Surface (Optical Flow)");
        cmbMode.getSelectionModel().select(0);
        cmbMode.setOnAction(e -> {
            markerlessSurfaceMode = cmbMode.getSelectionModel().getSelectedIndex() == 1;
            if (markerlessSurfaceMode) {
                loadOrgan3D(currentOrganId, true);
                lblStatusBadge.setText("Markerless Surface AR: " + AnatomyCatalog.get(currentOrganId).name);
                lblStatusBadge.setStyle("-fx-background-color: #0369a1; -fx-text-fill: white; -fx-padding: 5 12; -fx-background-radius: 14; -fx-font-weight: bold;");
            } else {
                modelVisible = false;
                if (activeOrganGroup != null) activeOrganGroup.setVisible(false);
                labelOverlayPane.getChildren().clear();
                lblStatusBadge.setText("Scanning for organ diagram...");
                lblStatusBadge.setStyle("-fx-background-color: #334155; -fx-text-fill: #38bdf8; -fx-padding: 5 12; -fx-background-radius: 14; -fx-font-weight: bold;");
            }
        });

        cmbOrgan = new ComboBox<>();
        for (AnatomyCatalog.OrganInfo info : AnatomyCatalog.getAll().values()) {
            cmbOrgan.getItems().add(info.id + " - " + info.name);
        }
        cmbOrgan.getSelectionModel().select(0);
        cmbOrgan.setOnAction(e -> {
            String sel = cmbOrgan.getValue();
            if (sel != null) {
                String id = sel.split(" - ")[0].trim();
                currentOrganId = id;
                if (markerlessSurfaceMode) {
                    loadOrgan3D(id, true);
                    lblStatusBadge.setText("Markerless Surface AR: " + AnatomyCatalog.get(id).name);
                }
            }
        });

        ToggleButton btnLabels = new ToggleButton("Labels: ON");
        btnLabels.setSelected(true);
        btnLabels.setStyle("-fx-background-color: #1e293b; -fx-text-fill: #f8fafc; -fx-border-color: #475569; -fx-background-radius: 6; -fx-border-radius: 6;");
        btnLabels.setOnAction(e -> {
            showLabels = btnLabels.isSelected();
            btnLabels.setText(showLabels ? "Labels: ON" : "Labels: OFF");
            labelOverlayPane.setVisible(showLabels);
        });

        Button btnReset = new Button("Reset 3D");
        btnReset.setStyle("-fx-background-color: #1e293b; -fx-text-fill: white; -fx-border-color: #475569; -fx-background-radius: 6; -fx-border-radius: 6;");
        btnReset.setOnAction(e -> {
            rotX.setAngle(10);
            rotY.setAngle(-15);
            userZoom = 1.0;
        });

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        lblStatusBadge = new Label("Scanning for organ diagram...");
        lblStatusBadge.setStyle("-fx-background-color: #334155; -fx-text-fill: #38bdf8; -fx-padding: 5 12; -fx-background-radius: 14; -fx-font-weight: bold;");

        bar.getChildren().addAll(title, camLbl, txtCameraSource, btnStartStop, cmbMode, cmbOrgan, btnLabels, btnReset, spacer, lblStatusBadge);
        return bar;
    }

    private StackPane buildArViewport() {
        StackPane stack = new StackPane();
        stack.setStyle("-fx-background-color: #020617;");

        cameraImageView = new ImageView();
        cameraImageView.setPreserveRatio(true);
        cameraImageView.fitWidthProperty().bind(stack.widthProperty());
        cameraImageView.fitHeightProperty().bind(stack.heightProperty());

        // Transparent JavaFX 3D SubScene layered directly over the live camera ImageView
        world3DRoot = new Group();
        AmbientLight ambient = new AmbientLight(Color.rgb(185, 195, 210));
        PointLight keyLight = new PointLight(Color.WHITE);
        keyLight.setTranslateX(260);
        keyLight.setTranslateY(-240);
        keyLight.setTranslateZ(-420);
        world3DRoot.getChildren().addAll(ambient, keyLight);

        subScene3D = new SubScene(world3DRoot, 960, 720, true, SceneAntialiasing.BALANCED);
        subScene3D.setFill(Color.TRANSPARENT);
        subScene3D.widthProperty().bind(stack.widthProperty());
        subScene3D.heightProperty().bind(stack.heightProperty());

        PerspectiveCamera cam = new PerspectiveCamera(true);
        cam.setNearClip(0.1);
        cam.setFarClip(4000.0);
        cam.setTranslateZ(-680);
        subScene3D.setCamera(cam);

        labelOverlayPane = new Pane();
        labelOverlayPane.setPickOnBounds(false);

        // Mouse drag to rotate 3D model, scroll to zoom, click in Surface mode to anchor
        stack.setOnMousePressed((MouseEvent e) -> {
            anchorX = e.getSceneX();
            anchorY = e.getSceneY();
            if (markerlessSurfaceMode && e.isPrimaryButtonDown() && e.getClickCount() == 2) {
                double nx = e.getX() / Math.max(1.0, stack.getWidth());
                double ny = e.getY() / Math.max(1.0, stack.getHeight());
                synchronized (latestFrame) {
                    tracker.anchorSurfacePoint(latestFrame, nx, ny, currentOrganId);
                }
            }
        });
        stack.setOnMouseDragged((MouseEvent e) -> {
            rotY.setAngle(rotY.getAngle() + (e.getSceneX() - anchorX) * 0.45);
            rotX.setAngle(Math.max(-75, Math.min(75, rotX.getAngle() - (e.getSceneY() - anchorY) * 0.45)));
            anchorX = e.getSceneX();
            anchorY = e.getSceneY();
        });
        stack.setOnScroll((ScrollEvent e) -> {
            userZoom = Math.max(0.45, Math.min(2.6, userZoom + (e.getDeltaY() > 0 ? 0.1 : -0.1)));
        });

        stack.getChildren().addAll(cameraImageView, subScene3D, labelOverlayPane);
        return stack;
    }

    private VBox buildSideInfoPanel() {
        sideInfoPanel = new VBox(12);
        sideInfoPanel.setPrefWidth(310);
        sideInfoPanel.setPadding(new Insets(16));
        sideInfoPanel.setStyle("-fx-background-color: #0f172a; -fx-border-color: #334155; -fx-border-width: 0 0 0 1;");

        lblOrganHeader = new Label("Waiting for AR Target");
        lblOrganHeader.setFont(Font.font("Segoe UI", FontWeight.BOLD, 18));
        lblOrganHeader.setTextFill(Color.WHITE);
        lblOrganHeader.setWrapText(true);

        lblOrganSummary = new Label("Point your camera at any of the 7 anatomy diagrams, or switch to Markerless Surface mode to anchor any 3D organ onto your desk.");
        lblOrganSummary.setTextFill(Color.web("#94a3b8"));
        lblOrganSummary.setWrapText(true);

        Separator sep = new Separator();

        Label partHeading = new Label("SELECTED ANATOMICAL PART");
        partHeading.setFont(Font.font("Segoe UI", FontWeight.BOLD, 11));
        partHeading.setTextFill(Color.web("#38bdf8"));

        lblPartName = new Label("Click any 3D pin/label");
        lblPartName.setFont(Font.font("Segoe UI", FontWeight.BOLD, 15));
        lblPartName.setTextFill(Color.web("#fde047"));
        lblPartName.setWrapText(true);

        lblPartDesc = new Label("Tap any floating label around the 3D organ to inspect its biological function.");
        lblPartDesc.setTextFill(Color.web("#e2e8f0"));
        lblPartDesc.setWrapText(true);

        sideInfoPanel.getChildren().addAll(lblOrganHeader, lblOrganSummary, sep, partHeading, lblPartName, lblPartDesc);
        return sideInfoPanel;
    }

    private void loadOrgan3D(String organId, boolean makeVisible) {
        if (activeOrganGroup != null && organId.equals(currentOrganId) && modelVisible == makeVisible) {
            return;
        }
        currentOrganId = organId;
        modelVisible = makeVisible;

        if (activeOrganGroup != null) {
            world3DRoot.getChildren().remove(activeOrganGroup);
        }
        labelOverlayPane.getChildren().clear();
        activePins.clear();

        AnatomyCatalog.OrganInfo info = AnatomyCatalog.get(organId);
        activeOrganGroup = Anatomy3DMeshBuilder.buildOrganGroup(organId);
        activeOrganGroup.getTransforms().addAll(rotX, rotY);
        activeOrganGroup.setVisible(makeVisible);

        PhongMaterial pinMat = new PhongMaterial(Color.web("#f59e0b"));
        pinMat.setSpecularColor(Color.WHITE);

        for (AnatomyCatalog.OrganPart part : info.parts) {
            Sphere pinSphere = new Sphere(5.5);
            pinSphere.setMaterial(pinMat);
            pinSphere.setTranslateX(part.x);
            pinSphere.setTranslateY(part.y);
            pinSphere.setTranslateZ(part.z);
            pinSphere.setOnMouseClicked(e -> showPartInfo(part));
            activeOrganGroup.getChildren().add(pinSphere);

            Button lblBtn = new Button(part.name);
            lblBtn.setStyle("-fx-background-color: rgba(15,23,42,0.88); -fx-text-fill: #f8fafc; -fx-border-color: #38bdf8; -fx-border-radius: 10; -fx-background-radius: 10; -fx-font-size: 11px; -fx-font-weight: bold; -fx-padding: 3 8;");
            lblBtn.setOnAction(e -> showPartInfo(part));
            labelOverlayPane.getChildren().add(lblBtn);

            activePins.add(new PinBinding(pinSphere, lblBtn, part));
        }

        world3DRoot.getChildren().add(activeOrganGroup);
        lblOrganHeader.setText(info.name + " (" + info.system + ")");
        lblOrganSummary.setText(info.summary);
        if (!info.parts.isEmpty()) {
            showPartInfo(info.parts.get(0));
        }
    }

    private void showPartInfo(AnatomyCatalog.OrganPart part) {
        lblPartName.setText(part.name);
        lblPartDesc.setText(part.description);
    }

    private void startCamera() {
        stopCamera();
        String src = txtCameraSource.getText().trim();
        capture = new VideoCapture();
        boolean opened;
        try {
            int idx = Integer.parseInt(src);
            opened = capture.open(idx);
        } catch (NumberFormatException nfe) {
            opened = capture.open(src);
        }

        if (!opened || !capture.isOpened()) {
            lblStatusBadge.setText("Camera unavailable — check index/URL");
            return;
        }

        cameraRunning.set(true);
        btnStartStop.setText("Stop Camera");
        cameraExecutor = Executors.newSingleThreadExecutor(r -> {
            Thread t = new Thread(r, "OpenCV-Camera-Thread");
            t.setDaemon(true);
            return t;
        });

        cameraExecutor.submit(() -> {
            Mat frame = new Mat();
            MatOfByte mob = new MatOfByte();
            long lastTrackMs = 0L;

            while (cameraRunning.get() && capture.read(frame)) {
                if (frame.empty()) continue;

                synchronized (latestFrame) {
                    frame.copyTo(latestFrame);
                }

                Imgcodecs.imencode(".bmp", frame, mob);
                Image fxImg = new Image(new ByteArrayInputStream(mob.toArray()));
                Platform.runLater(() -> cameraImageView.setImage(fxImg));

                long now = System.currentTimeMillis();
                if (now - lastTrackMs >= 90) {
                    lastTrackMs = now;
                    MarkerlessArTracker.TrackingResult res = markerlessSurfaceMode
                            ? tracker.trackSurfaceFlow(frame, currentOrganId)
                            : tracker.trackOrbPage(frame);

                    Platform.runLater(() -> applyTrackingResult(res));
                }
            }
            frame.release();
            mob.release();
        });
    }

    private void applyTrackingResult(MarkerlessArTracker.TrackingResult res) {
        if (res.tracked && res.organId != null) {
            if (!modelVisible || !res.organId.equals(currentOrganId)) {
                loadOrgan3D(res.organId, true);
            }
            smoothNormX += (res.normX - smoothNormX) * 0.25;
            smoothNormY += (res.normY - smoothNormY) * 0.25;
            smoothScale += (res.scale - smoothScale) * 0.25;

            AnatomyCatalog.OrganInfo info = AnatomyCatalog.get(res.organId);
            lblStatusBadge.setText(markerlessSurfaceMode
                    ? "Markerless AR Anchored: " + info.name
                    : "Detected: " + info.name + " (" + res.score + " pts)");
            lblStatusBadge.setStyle("-fx-background-color: #0369a1; -fx-text-fill: white; -fx-padding: 5 12; -fx-background-radius: 14; -fx-font-weight: bold;");
        } else if (!markerlessSurfaceMode) {
            modelVisible = false;
            if (activeOrganGroup != null) activeOrganGroup.setVisible(false);
            for (PinBinding pb : activePins) pb.labelBtn.setVisible(false);
            lblStatusBadge.setText("Scanning for organ diagram...");
            lblStatusBadge.setStyle("-fx-background-color: #334155; -fx-text-fill: #38bdf8; -fx-padding: 5 12; -fx-background-radius: 14; -fx-font-weight: bold;");
        }
    }

    private void startProjectionLoop() {
        new AnimationTimer() {
            @Override
            public void handle(long now) {
                if (activeOrganGroup == null || !modelVisible) return;

                double w = subScene3D.getWidth();
                double h = subScene3D.getHeight();
                activeOrganGroup.setTranslateX((smoothNormX - 0.5) * w * 0.72);
                activeOrganGroup.setTranslateY((smoothNormY - 0.5) * h * 0.72);
                double s = smoothScale * userZoom;
                activeOrganGroup.setScaleX(s);
                activeOrganGroup.setScaleY(s);
                activeOrganGroup.setScaleZ(s);

                // Project 3D pin coordinates to 2D overlay labels
                for (PinBinding pb : activePins) {
                    Point3D scenePt = pb.pinNode.localToScene(Point3D.ZERO, true);
                    if (scenePt != null && showLabels) {
                        pb.labelBtn.setVisible(true);
                        pb.labelBtn.setLayoutX(scenePt.getX() - pb.labelBtn.getWidth() * 0.5);
                        pb.labelBtn.setLayoutY(scenePt.getY() - 26);
                    } else {
                        pb.labelBtn.setVisible(false);
                    }
                }
            }
        }.start();
    }

    private void stopCamera() {
        cameraRunning.set(false);
        if (cameraExecutor != null) cameraExecutor.shutdownNow();
        if (capture != null && capture.isOpened()) capture.release();
        Platform.runLater(() -> btnStartStop.setText("Start Camera"));
    }

    @Override
    public void stop() {
        stopCamera();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
