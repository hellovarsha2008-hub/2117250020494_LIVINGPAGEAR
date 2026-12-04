package desktop;

import javafx.application.Application;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Cursor;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Line;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.text.Text;
import javafx.scene.transform.Rotate;
import javafx.scene.transform.Scale;
import javafx.stage.FileChooser;
import javafx.stage.Stage;

import java.io.File;
import java.io.FileInputStream;
import java.util.*;

/**
 * Living Page AR - JavaFX 3D Interactive Anatomy Learning Platform
 * 100% Pure Java Application utilizing OpenJFX.
 * 
 * Configured with the exact 7 anatomy systems in order:
 * 1. Lungs & Respiratory Tree
 * 2. Human Heart
 * 3. Stomach & Gastric Anatomy
 * 4. Human Brain
 * 5. Skeletal System
 * 6. Large & Small Intestines
 * 7. Kidneys & Excretory System
 */
public class LivingPageFX extends Application {

    public static class SubPart3D {
        public final String name;
        public final String hint;
        public final String detailedDescription;
        public final double relX, relY; // Coordinates on model (-0.5 to 0.5)

        public SubPart3D(String name, String hint, String detailedDescription, double relX, double relY) {
            this.name = name;
            this.hint = hint;
            this.detailedDescription = detailedDescription;
            this.relX = relX;
            this.relY = relY;
        }
    }

    public static class OrganData {
        public final String id;
        public final String name;
        public final String system;
        public final String imageFile;
        public final String overview;
        public final String primaryFunction;
        public final String hexColor;
        public final List<String> facts = new ArrayList<>();
        public final List<SubPart3D> parts = new ArrayList<>();

        public OrganData(String id, String name, String system, String imageFile, String hexColor, String overview, String primaryFunction) {
            this.id = id;
            this.name = name;
            this.system = system;
            this.imageFile = imageFile;
            this.hexColor = hexColor;
            this.overview = overview;
            this.primaryFunction = primaryFunction;
        }
    }

    private final Map<String, OrganData> organMap = new LinkedHashMap<>();

    // UI Controls
    private ComboBox<String> organSelector;
    private Label lblScanStatus;
    private Label lblZoomInfo;
    private Label lblOrganTitle;
    private Label lblSystemBadge;
    private Label lblSelectedPartTitle;
    private Label lblSelectedPartHint;
    private Text txtSelectedPartBrief;
    private Text txtOverview;
    private Text txtFunction;
    private VBox pnlSubStructures;
    private VBox pnlFacts;
    private ImageView imgTargetPreview;

    // 3D Viewport Controls
    private StackPane viewport3D;
    private Pane modelContainer;
    private ImageView modelImageView;
    private Pane pinOverlayPane;

    private Rotate rotateX = new Rotate(10, Rotate.X_AXIS);
    private Rotate rotateY = new Rotate(-12, Rotate.Y_AXIS);
    private Scale zoomScale = new Scale(1.0, 1.0);

    private double mouseAnchorX, mouseAnchorY;
    private OrganData currentOrgan;
    private SubPart3D activePart;
    private Stage primaryStage;

    @Override
    public void start(Stage stage) {
        this.primaryStage = stage;
        initOrganData();

        BorderPane root = new BorderPane();
        root.setStyle("-fx-background-color: #0b1120;");

        // Top Navigation Bar
        HBox topBar = createTopBar();
        root.setTop(topBar);

        // Center 3D Viewport
        viewport3D = create3DViewport();
        root.setCenter(viewport3D);

        // Right Medical Sidebar
        VBox sidebar = createSidebar();
        ScrollPane sideScroll = new ScrollPane(sidebar);
        sideScroll.setFitToWidth(true);
        sideScroll.setStyle("-fx-background: #1e293b; -fx-background-color: #1e293b; -fx-border-color: #334155; -fx-border-width: 0 0 0 1;");
        sideScroll.setPrefWidth(440);
        sideScroll.setMinWidth(380);
        root.setRight(sideScroll);

        Scene scene = new Scene(root, 1380, 900);
        stage.setTitle("Living Page AR - Interactive 3D Anatomy (JavaFX Edition)");
        stage.setScene(scene);
        stage.setMinWidth(1100);
        stage.setMinHeight(720);
        stage.show();

        // Default to 1. Lungs
        organSelector.getSelectionModel().select(0);
    }

    private HBox createTopBar() {
        HBox bar = new HBox(16);
        bar.setAlignment(Pos.CENTER_LEFT);
        bar.setPadding(new Insets(12, 20, 12, 20));
        bar.setStyle("-fx-background-color: #0f172a; -fx-border-color: #334155; -fx-border-width: 0 0 1 0;");

        Label appTitle = new Label("LIVING PAGE AR");
        appTitle.setFont(Font.font("Segoe UI", FontWeight.BOLD, 22));
        appTitle.setTextFill(Color.WHITE);

        Label badge = new Label(" JAVAFX 3D EDITION ");
        badge.setFont(Font.font("Segoe UI", FontWeight.BOLD, 11));
        badge.setTextFill(Color.web("#38bdf8"));
        badge.setStyle("-fx-background-color: #0369a1; -fx-padding: 3 8 3 8; -fx-background-radius: 4;");

        lblScanStatus = new Label("⚡ AR Engine Ready");
        lblScanStatus.setFont(Font.font("Segoe UI", FontWeight.BOLD, 12));
        lblScanStatus.setTextFill(Color.web("#4ade80"));

        lblZoomInfo = new Label("🔍 Zoom: 1.0x (Hover pins to reveal hints)");
        lblZoomInfo.setFont(Font.font("Segoe UI", FontWeight.NORMAL, 12));
        lblZoomInfo.setTextFill(Color.web("#94a3b8"));

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Button btnScan = new Button("📷 Scan / Identify Any Image");
        btnScan.setFont(Font.font("Segoe UI", FontWeight.BOLD, 12));
        btnScan.setTextFill(Color.WHITE);
        btnScan.setStyle("-fx-background-color: #0284c7; -fx-border-color: #38bdf8; -fx-border-radius: 6; -fx-background-radius: 6; -fx-padding: 6 14 6 14; -fx-cursor: hand;");
        btnScan.setOnAction(e -> promptScanImage());

        Label seqLabel = new Label("Anatomy Sequence:");
        seqLabel.setFont(Font.font("Segoe UI", FontWeight.NORMAL, 13));
        seqLabel.setTextFill(Color.web("#cbd5e1"));

        organSelector = new ComboBox<>();
        organSelector.getItems().addAll(organMap.keySet());
        organSelector.setStyle("-fx-background-color: #1e293b; -fx-text-fill: white; -fx-font-size: 13px; -fx-border-color: #475569; -fx-border-radius: 6;");
        organSelector.setPrefWidth(260);
        organSelector.setOnAction(e -> {
            String selected = organSelector.getValue();
            if (selected != null) {
                selectOrgan(selected);
            }
        });

        bar.getChildren().addAll(appTitle, badge, lblScanStatus, lblZoomInfo, spacer, btnScan, seqLabel, organSelector);
        return bar;
    }

    private StackPane create3DViewport() {
        StackPane viewport = new StackPane();
        viewport.setStyle("-fx-background-color: #0b1120;");

        // Helper instruction banner
        Label instruction = new Label("🖱 Drag: Rotate 360° in 3D Perspective  |  🔍 Mouse Scroll: Zoom In/Out  |  📍 Hover / Click Pins: View Anatomy & Hint");
        instruction.setFont(Font.font("Segoe UI", FontWeight.BOLD, 12));
        instruction.setTextFill(Color.web("#64748b"));
        StackPane.setAlignment(instruction, Pos.TOP_LEFT);
        StackPane.setMargin(instruction, new Insets(16, 0, 0, 20));

        // 3D Model Container
        modelContainer = new Pane();
        modelContainer.setMaxSize(550, 550);
        modelContainer.setMinSize(550, 550);
        modelContainer.setStyle("-fx-background-color: rgba(15, 23, 42, 0.75); -fx-background-radius: 24; -fx-border-color: rgba(56, 189, 248, 0.4); -fx-border-width: 2; -fx-border-radius: 24; -fx-effect: dropshadow(three-pass-box, rgba(56, 189, 248, 0.25), 30, 0.3, 0, 0);");

        modelImageView = new ImageView();
        modelImageView.setFitWidth(530);
        modelImageView.setFitHeight(530);
        modelImageView.setPreserveRatio(true);
        modelImageView.setSmooth(true);
        modelImageView.setLayoutX(10);
        modelImageView.setLayoutY(10);

        pinOverlayPane = new Pane();
        pinOverlayPane.setPrefSize(550, 550);
        pinOverlayPane.setMaxSize(550, 550);

        modelContainer.getChildren().addAll(modelImageView, pinOverlayPane);

        // Apply 3D Transforms
        modelContainer.getTransforms().addAll(rotateX, rotateY, zoomScale);

        // Mouse Drag 3D Rotation
        viewport.setOnMousePressed(e -> {
            mouseAnchorX = e.getSceneX();
            mouseAnchorY = e.getSceneY();
        });

        viewport.setOnMouseDragged(e -> {
            double dx = e.getSceneX() - mouseAnchorX;
            double dy = e.getSceneY() - mouseAnchorY;

            rotateY.setAngle(rotateY.getAngle() + dx * 0.4);
            rotateX.setAngle(rotateX.getAngle() - dy * 0.4);

            mouseAnchorX = e.getSceneX();
            mouseAnchorY = e.getSceneY();
        });

        // Mouse Scroll Zoom
        viewport.setOnScroll(e -> {
            double delta = e.getDeltaY();
            double cur = zoomScale.getX();
            double next = Math.max(0.65, Math.min(2.5, cur + (delta > 0 ? 0.12 : -0.12)));
            zoomScale.setX(next);
            zoomScale.setY(next);

            String zoomHint = next > 1.3 ? "🔥 High-Zoom Mode (Pins Expanded)" : "Zoom in closer to inspect sub-structures";
            lblZoomInfo.setText(String.format("🔍 Zoom: %.1fx (%s)", next, zoomHint));
        });

        viewport.getChildren().addAll(instruction, modelContainer);
        return viewport;
    }

    private VBox createSidebar() {
        VBox box = new VBox(14);
        box.setPadding(new Insets(18, 20, 24, 20));
        box.setStyle("-fx-background-color: #1e293b;");

        lblOrganTitle = new Label("1. Lungs & Respiratory Tree");
        lblOrganTitle.setFont(Font.font("Segoe UI", FontWeight.BOLD, 22));
        lblOrganTitle.setTextFill(Color.WHITE);
        lblOrganTitle.setWrapText(true);

        lblSystemBadge = new Label("Respiratory System");
        lblSystemBadge.setFont(Font.font("Segoe UI", FontWeight.BOLD, 13));
        lblSystemBadge.setTextFill(Color.web("#38bdf8"));

        // Active Part Briefing Card
        VBox activePartBox = new VBox(6);
        activePartBox.setPadding(new Insets(14));
        activePartBox.setStyle("-fx-background-color: #0f172a; -fx-background-radius: 12; -fx-border-color: #38bdf8; -fx-border-width: 1.5; -fx-border-radius: 12;");

        Label partHeading = new Label("🔍 ACTIVE PART BRIEFING");
        partHeading.setFont(Font.font("Segoe UI", FontWeight.BOLD, 11));
        partHeading.setTextFill(Color.web("#38bdf8"));

        lblSelectedPartTitle = new Label("Trachea (Windpipe)");
        lblSelectedPartTitle.setFont(Font.font("Segoe UI", FontWeight.BOLD, 16));
        lblSelectedPartTitle.setTextFill(Color.WHITE);

        lblSelectedPartHint = new Label("💡 Cartilage-ringed airway tube conducting airflow.");
        lblSelectedPartHint.setFont(Font.font("Segoe UI", FontWeight.NORMAL, 12));
        lblSelectedPartHint.setTextFill(Color.web("#fbbf24"));
        lblSelectedPartHint.setWrapText(true);

        txtSelectedPartBrief = new Text("The segmented cylindrical tube at the top, directing inhaled atmospheric air down from larynx into bronchi.");
        txtSelectedPartBrief.setFont(Font.font("Segoe UI", 12));
        txtSelectedPartBrief.setFill(Color.web("#cbd5e1"));
        txtSelectedPartBrief.setWrappingWidth(360);

        activePartBox.getChildren().addAll(partHeading, lblSelectedPartTitle, lblSelectedPartHint, txtSelectedPartBrief);

        // System Overview
        Label lblOverHdr = createSectionHeader("System Overview");
        txtOverview = new Text();
        txtOverview.setFont(Font.font("Segoe UI", 12));
        txtOverview.setFill(Color.web("#cbd5e1"));
        txtOverview.setWrappingWidth(380);

        // Primary Function
        Label lblFuncHdr = createSectionHeader("Primary Biological Function");
        txtFunction = new Text();
        txtFunction.setFont(Font.font("Segoe UI", 12));
        txtFunction.setFill(Color.web("#cbd5e1"));
        txtFunction.setWrappingWidth(380);

        // Labeled Substructures
        Label lblPartsHdr = createSectionHeader("Anatomical Parts & Labeled Pins");
        pnlSubStructures = new VBox(8);

        // Facts
        Label lblFactsHdr = createSectionHeader("Vital Medical Facts");
        pnlFacts = new VBox(6);

        // Target Preview
        Label lblTargetHdr = createSectionHeader("Target Reference Marker Image");
        imgTargetPreview = new ImageView();
        imgTargetPreview.setFitWidth(380);
        imgTargetPreview.setFitHeight(200);
        imgTargetPreview.setPreserveRatio(true);
        imgTargetPreview.setStyle("-fx-effect: dropshadow(three-pass-box, rgba(0,0,0,0.5), 10, 0, 0, 0);");

        box.getChildren().addAll(
                lblOrganTitle, lblSystemBadge, activePartBox,
                lblOverHdr, txtOverview,
                lblFuncHdr, txtFunction,
                lblPartsHdr, pnlSubStructures,
                lblFactsHdr, pnlFacts,
                lblTargetHdr, imgTargetPreview
        );

        return box;
    }

    private Label createSectionHeader(String title) {
        Label lbl = new Label(title);
        lbl.setFont(Font.font("Segoe UI", FontWeight.BOLD, 13));
        lbl.setTextFill(Color.web("#f1f5f9"));
        lbl.setPadding(new Insets(6, 0, 2, 0));
        return lbl;
    }

    private void selectOrgan(String name) {
        OrganData data = organMap.get(name);
        if (data == null) return;
        this.currentOrgan = data;

        lblOrganTitle.setText(data.name);
        lblSystemBadge.setText(data.system);
        lblSystemBadge.setTextFill(Color.web(data.hexColor));
        txtOverview.setText(data.overview);
        txtFunction.setText(data.primaryFunction);

        // Load 3D Model image
        loadModelImage(data.imageFile);

        // Populate Sub-structures list and 3D Pins
        pnlSubStructures.getChildren().clear();
        pinOverlayPane.getChildren().clear();

        for (SubPart3D part : data.parts) {
            // Sidebar item
            VBox item = new VBox(2);
            item.setPadding(new Insets(6, 10, 6, 10));
            item.setStyle("-fx-background-color: rgba(30, 41, 59, 0.8); -fx-background-radius: 6; -fx-cursor: hand; -fx-border-color: #334155; -fx-border-radius: 6;");

            Label pTitle = new Label("📍 " + part.name);
            pTitle.setFont(Font.font("Segoe UI", FontWeight.BOLD, 12));
            pTitle.setTextFill(Color.web("#f8fafc"));

            Label pHint = new Label("   💡 " + part.hint);
            pHint.setFont(Font.font("Segoe UI", FontWeight.NORMAL, 11));
            pHint.setTextFill(Color.web("#fbbf24"));
            pHint.setWrapText(true);

            item.getChildren().addAll(pTitle, pHint);
            item.setOnMouseClicked(e -> displayPartBrief(part));
            pnlSubStructures.getChildren().add(item);

            // Add 3D Pin badge onto the model
            addPinToViewport(part);
        }

        if (!data.parts.isEmpty()) {
            displayPartBrief(data.parts.get(0));
        }

        // Facts
        pnlFacts.getChildren().clear();
        for (String fact : data.facts) {
            Label factLbl = new Label("✓ " + fact);
            factLbl.setFont(Font.font("Segoe UI", FontWeight.NORMAL, 11));
            factLbl.setTextFill(Color.web("#cbd5e1"));
            factLbl.setWrapText(true);
            pnlFacts.getChildren().add(factLbl);
        }

        // Target Preview Marker
        loadTargetPreview(data.id);
    }

    private void addPinToViewport(SubPart3D part) {
        double containerW = 550;
        double containerH = 550;

        double pinX = containerW * (0.5 + part.relX);
        double pinY = containerH * (0.5 + part.relY);

        StackPane pinMarker = new StackPane();
        pinMarker.setLayoutX(pinX - 16);
        pinMarker.setLayoutY(pinY - 16);
        pinMarker.setPrefSize(32, 32);
        pinMarker.setCursor(Cursor.HAND);

        Circle pulse = new Circle(14, Color.web("#38bdf8", 0.35));
        Circle dot = new Circle(7, Color.web("#38bdf8"));
        Circle core = new Circle(3, Color.WHITE);
        pinMarker.getChildren().addAll(pulse, dot, core);

        // Leader line & Callout Card
        boolean isRight = part.relX >= 0;
        double leaderLen = 45;
        double calloutX = isRight ? pinX + leaderLen : pinX - leaderLen - 170;
        double calloutY = pinY - 32;

        Line leaderLine = new Line(pinX, pinY, isRight ? pinX + leaderLen : pinX - leaderLen, pinY - 14);
        leaderLine.setStroke(Color.web("#38bdf8", 0.7));
        leaderLine.setStrokeWidth(1.5);

        VBox callout = new VBox(2);
        callout.setLayoutX(calloutX);
        callout.setLayoutY(calloutY);
        callout.setPrefWidth(170);
        callout.setPadding(new Insets(5, 8, 5, 8));
        callout.setStyle("-fx-background-color: rgba(15, 23, 42, 0.92); -fx-background-radius: 8; -fx-border-color: #38bdf8; -fx-border-width: 1; -fx-border-radius: 8;");

        Label lblName = new Label("📍 " + part.name);
        lblName.setFont(Font.font("Segoe UI", FontWeight.BOLD, 10));
        lblName.setTextFill(Color.WHITE);

        Label lblHint = new Label("💡 " + part.hint);
        lblHint.setFont(Font.font("Segoe UI", FontWeight.NORMAL, 9));
        lblHint.setTextFill(Color.web("#fbbf24"));
        lblHint.setWrapText(true);

        callout.getChildren().addAll(lblName, lblHint);

        // Hover & Click Interactions
        pinMarker.setOnMouseEntered(e -> {
            pulse.setRadius(18);
            dot.setFill(Color.YELLOW);
            callout.setStyle("-fx-background-color: rgba(15, 23, 42, 0.98); -fx-background-radius: 8; -fx-border-color: #facc15; -fx-border-width: 1.5; -fx-border-radius: 8;");
            displayPartBrief(part);
        });

        pinMarker.setOnMouseExited(e -> {
            pulse.setRadius(14);
            dot.setFill(Color.web("#38bdf8"));
            callout.setStyle("-fx-background-color: rgba(15, 23, 42, 0.92); -fx-background-radius: 8; -fx-border-color: #38bdf8; -fx-border-width: 1; -fx-border-radius: 8;");
        });

        pinMarker.setOnMouseClicked(e -> displayPartBrief(part));
        callout.setOnMouseClicked(e -> displayPartBrief(part));

        pinOverlayPane.getChildren().addAll(leaderLine, pinMarker, callout);
    }

    private void displayPartBrief(SubPart3D part) {
        if (part == null) return;
        this.activePart = part;
        lblSelectedPartTitle.setText(part.name);
        lblSelectedPartHint.setText("💡 " + part.hint);
        txtSelectedPartBrief.setText(part.detailedDescription);
    }

    private void loadModelImage(String fileName) {
        String[] possiblePaths = {
            "desktop/images/" + fileName,
            "desktop/images/" + fileName.replace(".jpg", ".webp"),
            "app/src/main/res/drawable/" + fileName
        };
        for (String p : possiblePaths) {
            File f = new File(p);
            if (f.exists()) {
                try {
                    Image img = new Image(new FileInputStream(f));
                    modelImageView.setImage(img);
                    return;
                } catch (Exception ignored) {}
            }
        }
    }

    private void loadTargetPreview(String organId) {
        String[] possiblePaths = {
            "sample_printable_targets/" + organId + "_diagram.jpg",
            "app/src/main/assets/sample_targets/" + organId + "_diagram.jpg",
            "desktop/images/model_" + organId + ".jpg"
        };
        for (String p : possiblePaths) {
            File f = new File(p);
            if (f.exists()) {
                try {
                    Image img = new Image(new FileInputStream(f));
                    imgTargetPreview.setImage(img);
                    return;
                } catch (Exception ignored) {}
            }
        }
    }

    private void promptScanImage() {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Select Any Anatomy Image to Scan & Identify");
        File initialDir = new File("sample_printable_targets");
        if (initialDir.exists()) {
            chooser.setInitialDirectory(initialDir);
        }
        chooser.getExtensionFilters().addAll(
                new FileChooser.ExtensionFilter("Anatomy Images", "*.jpg", "*.jpeg", "*.png", "*.webp")
        );

        File selected = chooser.showOpenDialog(primaryStage);
        if (selected != null) {
            recognizeAndShowOrgan(selected);
        }
    }

    public void recognizeAndShowOrgan(File file) {
        String fname = file.getName().toLowerCase();
        String matchedKey = null;

        if (fname.contains("lung")) matchedKey = "1. Lungs & Respiratory Tree";
        else if (fname.contains("heart")) matchedKey = "2. Human Heart";
        else if (fname.contains("stomach") || fname.contains("gastric")) matchedKey = "3. Stomach & Gastric Anatomy";
        else if (fname.contains("brain")) matchedKey = "4. Human Brain";
        else if (fname.contains("skeleton") || fname.contains("bone")) matchedKey = "5. Skeletal System";
        else if (fname.contains("intestin")) matchedKey = "6. Large & Small Intestines";
        else if (fname.contains("kidney")) matchedKey = "7. Kidneys & Excretory System";
        else {
            // Custom photo dialog with choices
            ChoiceDialog<String> dialog = new ChoiceDialog<>("1. Lungs & Respiratory Tree", organMap.keySet());
            dialog.setTitle("Identify Anatomy Photo");
            dialog.setHeaderText("Loaded Custom Anatomy Photo: " + file.getName());
            dialog.setContentText("Select matching biological system:");
            Optional<String> result = dialog.showAndWait();
            matchedKey = result.orElse("1. Lungs & Respiratory Tree");
        }

        organSelector.setValue(matchedKey);
        lblScanStatus.setText("✓ Loaded: " + file.getName() + " -> " + matchedKey);
        lblScanStatus.setTextFill(Color.web("#4ade80"));

        // Overlay labeled parts directly onto the user's uploaded photo!
        try {
            Image userImg = new Image(new FileInputStream(file));
            modelImageView.setImage(userImg);
        } catch (Exception ignored) {}

        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("Photo Recognized & Labeled");
        alert.setHeaderText("AR Scanner Recognition Complete");
        alert.setContentText("• Loaded Photo: " + file.getName() + "\n" +
                "• Identified System: " + matchedKey + "\n" +
                "• Labeled Pins & Descriptions: Overlaid directly on your photo!\n\n" +
                "Rotate with left mouse drag, zoom with scroll wheel, and hover pins to view hints!");
        alert.showAndWait();
    }

    // Sequence: 1.Lungs, 2.Heart, 3.Stomach, 4.Brain, 5.Skeleton, 6.Intestines, 7.Kidneys
    private void initOrganData() {
        // 1. Lungs (Respiratory Tree)
        OrganData lungs = new OrganData(
                "lungs", "1. Lungs & Respiratory Tree", "Respiratory System", "model_lungs.jpg", "#0ea5e9",
                "A pair of spongy, air-filled respiratory organs enclosed within the thoracic cavity on either side of the heart.",
                "Performs gas exchange by delivering inhaled atmospheric oxygen to red blood cells and expelling metabolic carbon dioxide."
        );
        lungs.parts.add(new SubPart3D("Trachea (Windpipe)", "Cartilage-ringed airway tube conducting airflow.",
                "The segmented cylindrical tube at the top, directing inhaled atmospheric air down from larynx into bronchi.", 0.0, -0.35));
        lungs.parts.add(new SubPart3D("Bronchial Tree", "Subdividing air conduits distributing air into lobes.",
                "The branching white/pink conduits visible branching into the lung parenchyma.", -0.18, 0.05));
        lungs.parts.add(new SubPart3D("Right Lung Lobe", "Larger pulmonary lobe for high-capacity gas exchange.",
                "The expansive pulmonary lobe on the left of the image, providing high surface area for capillary diffusion.", -0.22, 0.15));
        lungs.parts.add(new SubPart3D("Left Lung Lobe", "Features cardiac notch indentation to nestle heart.",
                "The pulmonary lobe on the right of the image, shaped to accommodate the left ventricle of the heart.", 0.20, 0.15));
        lungs.facts.add("Internal alveolar surface area equals a tennis court (~70-100 m²).");
        lungs.facts.add("Contains over 300 to 500 million microscopic alveoli.");
        lungs.facts.add("Breathes in ~11,000 liters of atmospheric air daily.");
        organMap.put("1. Lungs & Respiratory Tree", lungs);

        // 2. Human Heart
        OrganData heart = new OrganData(
                "heart", "2. Human Heart", "Circulatory System", "model_heart.jpg", "#e11d48",
                "A hollow muscular organ that powers the circulatory system, beating continuously to sustain life.",
                "Pumps oxygen-rich blood through the aorta to the body while routing venous blood to the lungs for gas exchange."
        );
        heart.parts.add(new SubPart3D("Aorta", "Main pipeline distributing oxygenated blood to the body.",
                "The large red aortic arch at the top. Carries pressurized blood leaving the left ventricle out to all bodily organs.", 0.08, -0.36));
        heart.parts.add(new SubPart3D("Superior Vena Cava", "Blue trunk returning spent venous blood to heart.",
                "The large blue vessel on the upper right/top, gathering deoxygenated blood from the upper body into the right atrium.", -0.15, -0.35));
        heart.parts.add(new SubPart3D("Left Ventricle", "Thickest muscular pump driving systemic circulation.",
                "The lower conical portion of the heart, contracting with high force to push blood past the aortic valve.", 0.12, 0.22));
        heart.parts.add(new SubPart3D("Right Atrium", "Upper chamber receiving deoxygenated venous return.",
                "Thin-walled upper right chamber that holds returning venous blood before sending it to the right ventricle.", -0.22, -0.05));
        heart.parts.add(new SubPart3D("Coronary Blood Vessels", "Feeds oxygen directly to heart muscle tissue.",
                "The branching red and blue arteries/veins visible across the myocardium, keeping cardiac myocytes continuously nourished.", -0.02, 0.08));
        heart.facts.add("Beats approx. 100,000 times per day without rest.");
        heart.facts.add("Pumps ~2,000 gallons (7,500L) of blood daily.");
        heart.facts.add("Generates its own electrical rhythm via the Sinoatrial Node.");
        organMap.put("2. Human Heart", heart);

        // 3. Stomach & Gastric Anatomy
        OrganData stomach = new OrganData(
                "stomach", "3. Stomach & Gastric Anatomy", "Digestive System", "model_stomach.jpg", "#ea580c",
                "A muscular J-shaped digestive reservoir located on the left side of the upper abdomen.",
                "Secretes hydrochloric acid and proteolytic enzymes, mechanically churning food into acidic liquid chyme."
        );
        stomach.parts.add(new SubPart3D("Esophageal Junction", "One-way muscular valve preventing acid reflux.",
                "The upper tube entering the stomach, equipped with the cardiac sphincter preventing acid backwash.", -0.08, -0.42));
        stomach.parts.add(new SubPart3D("Gastric Fundus", "Upper reservoir storing food and accumulating gas.",
                "The dome-shaped top curve of the stomach, expanding during meal intake.", 0.12, -0.32));
        stomach.parts.add(new SubPart3D("Gastric Body & Rugae", "Internal muscular folds churning food with acid.",
                "The deeply rippled mucosal folds (rugae) churning food boluses with hydrochloric acid.", 0.10, 0.02));
        stomach.parts.add(new SubPart3D("Pyloric Sphincter", "Metering valve releasing chyme into small intestine.",
                "The muscular lower constriction ring regulating chyme passage into the duodenum.", -0.22, 0.32));
        stomach.facts.add("Stomach acid pH is 1.5 - 2.5 (strong enough to dissolve metal).");
        stomach.facts.add("Routinely replaces its protective mucous mucosal lining every few days.");
        stomach.facts.add("Can comfortably stretch to hold up to 1 liter of food and drink.");
        organMap.put("3. Stomach & Gastric Anatomy", stomach);

        // 4. Human Brain
        OrganData brain = new OrganData(
                "brain", "4. Human Brain", "Nervous System", "model_brain.jpg", "#9333ea",
                "The command center of the central nervous system, consisting of the cerebrum, cerebellum, and brainstem.",
                "Coordinates thought, sensory perception, motor activity, memory, language, and vital autonomic life functions."
        );
        brain.parts.add(new SubPart3D("Frontal Lobe (Red/Pink)", "Decision making, motor planning, and reasoning center.",
                "The anterior cerebral cortex (highlighted in red/pink) controlling executive cognition, problem solving, voluntary movement, and speech.", -0.18, -0.18));
        brain.parts.add(new SubPart3D("Parietal Lobe (Blue)", "Somatosensory touch and 3D spatial awareness.",
                "The upper posterior region (blue), mapping physical sensations, touch, temperature, pressure, and proprioception.", 0.24, -0.25));
        brain.parts.add(new SubPart3D("Temporal Lobe (Yellow/Green)", "Auditory processing, memory formation & language.",
                "The lateral lobe (yellow/green), housing auditory cortex and interfacing with the hippocampus for long-term memory.", 0.14, 0.10));
        brain.parts.add(new SubPart3D("Cerebellum (Purple)", "Coordinates balance, posture and fine motor skills.",
                "The striped purple structure at the bottom, synchronizing muscle timing and smooth motor actions.", 0.16, 0.32));
        brain.parts.add(new SubPart3D("Brainstem (Deep Blue)", "Regulates heartbeat, breathing and autonomic life.",
                "The inferior blue central stalk connecting cerebrum to spinal cord; automatically maintains life-essential cardiac/respiratory cycles.", 0.02, 0.40));
        brain.facts.add("Contains over 86 billion interconnected neurons.");
        brain.facts.add("Consumes 20% of your body's total metabolic energy.");
        brain.facts.add("Neural impulses travel at speeds up to 268 mph (430 km/h).");
        organMap.put("4. Human Brain", brain);

        // 5. Skeletal System
        OrganData skeleton = new OrganData(
                "skeleton", "5. Skeletal System", "Skeletal System", "model_skeleton.jpg", "#94a3b8",
                "The rigid biomechanical framework composed of 206 bones, synovial joints, and cartilage.",
                "Provides structural support, shields visceral organs, manufactures blood cells, and stores essential calcium."
        );
        skeleton.parts.add(new SubPart3D("Cranium (Skull)", "Protective bony helmet shielding the brain.",
                "The uppermost cranial vault encasing cerebral tissue and articulating with facial bones.", 0.02, -0.42));
        skeleton.parts.add(new SubPart3D("Thoracic Rib Cage", "Elastic cage safeguarding the heart and lungs.",
                "The 12 pairs of articulated ribs expanding during breathing to protect cardiac/pulmonary organs.", 0.0, -0.24));
        skeleton.parts.add(new SubPart3D("Vertebral Column", "Flexible central pillar housing the spinal cord.",
                "The central stacked column of 33 vertebrae providing dynamic shock-absorption and neural protection.", 0.0, -0.12));
        skeleton.parts.add(new SubPart3D("Pelvic Girdle", "Bony basin transmitting upper weight to lower limbs.",
                "The wide basin bone anchoring hip joints and cradling lower abdominal organs.", 0.0, 0.02));
        skeleton.parts.add(new SubPart3D("Femur & Long Bones", "Strongest bones powering bipedal locomotion.",
                "The dense thigh bone shafts housing active marrow where blood cells are continuously formed.", 0.06, 0.25));
        skeleton.facts.add("The femur is the strongest and longest bone in the body.");
        skeleton.facts.add("Over half of all bones (106) are located in hands and feet.");
        skeleton.facts.add("Replaces and rebuilds its entire mineral structure every 10 years.");
        organMap.put("5. Skeletal System", skeleton);

        // 6. Large & Small Intestines
        OrganData intestines = new OrganData(
                "intestines", "6. Large & Small Intestines", "Gastrointestinal System", "model_intestines.jpg", "#f472b6",
                "The extensive coiled gastrointestinal highway comprising the small intestine, large colon, and rectum.",
                "Breaks down nutrients for bloodstream absorption and compacts indigestible matter for excretion."
        );
        intestines.parts.add(new SubPart3D("Transverse Colon", "Top ribbed arch reabsorbing water & electrolytes.",
                "The large horizontal ribbed colon segment running across the top of the intestinal frame.", 0.0, -0.28));
        intestines.parts.add(new SubPart3D("Small Intestine", "20ft coiled highway absorbing nutrients & amino acids.",
                "The convoluted central loops packed with millions of microscopic villi for nutrient uptake.", 0.02, 0.02));
        intestines.parts.add(new SubPart3D("Ascending Colon", "Left vertical colon carrying chyme upward.",
                "The segmented large bowel running vertically along the left abdomen.", -0.30, 0.05));
        intestines.parts.add(new SubPart3D("Cecum & Appendix", "Immune junction hosting beneficial gut probiotic flora.",
                "The pouch and worm-like tail at the bottom left, harboring reserve probiotic gut bacteria.", -0.22, 0.35));
        intestines.parts.add(new SubPart3D("Descending Colon & Rectum", "Channels solidified stool downward for evacuation.",
                "The right vertical colon leading down into the central rectum.", 0.28, 0.12));
        intestines.facts.add("Small intestine measures over 20 feet (6 meters).");
        intestines.facts.add("Hosts over 100 trillion beneficial symbiotic bacteria.");
        intestines.facts.add("Produces 90% of the body's serotonin ('gut-brain' axis).");
        organMap.put("6. Large & Small Intestines", intestines);

        // 7. Kidneys & Excretory System
        OrganData kidneys = new OrganData(
                "kidneys", "7. Kidneys & Excretory System", "Excretory System", "model_kidneys.jpg", "#d97706",
                "Two bean-shaped visceral organs located symmetrically against the posterior abdominal wall.",
                "Filters metabolic waste products, urea, and excess salts from blood into urine while maintaining electrolyte balance."
        );
        kidneys.parts.add(new SubPart3D("Adrenal Gland (Yellow)", "Endocrine cap producing adrenaline & aldosterone.",
                "The yellow tissue nestled at the renal hilum/pole, secreting fight-or-flight and fluid balance hormones.", -0.09, -0.02));
        kidneys.parts.add(new SubPart3D("Renal Cortex (Red)", "Outer filtration zone packed with 1M nephrons.",
                "The rich red kidney parenchyma where microscopic glomeruli perform continuous blood plasma filtration.", -0.24, -0.05));
        kidneys.parts.add(new SubPart3D("Renal Vessels (Blue & Red)", "Vascular pipeline filtering 20% of cardiac output.",
                "The vertical blue vena cava and red aorta channeling blood into and out of the renal network.", 0.0, -0.15));
        kidneys.parts.add(new SubPart3D("Ureters (Yellow Tubes)", "Muscular ducts channeling urine down to bladder.",
                "The yellow descending conduits using peristalsis to propel urine droplets into the urinary bladder.", -0.07, 0.25));
        kidneys.facts.add("Filters 120-150 quarts of blood daily.");
        kidneys.facts.add("Each kidney holds approximately 1 million nephrons.");
        kidneys.facts.add("Releases erythropoietin to stimulate red blood cell production.");
        organMap.put("7. Kidneys & Excretory System", kidneys);
    }

    public static void main(String[] args) {
        launch(args);
    }
}
