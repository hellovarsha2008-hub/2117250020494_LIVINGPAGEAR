import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.*;
import java.awt.event.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.*;
import java.util.List;
import javax.imageio.ImageIO;

/**
 * Living Page AR - 100% Pure Java Anatomy Learning Platform
 * Standard JDK (Swing / AWT) - Zero external libraries required.
 * 
 * Configured in the exact requested section sequence:
 * 1. Lungs & Respiratory Tree
 * 2. Human Heart
 * 3. Stomach & Gastric Anatomy
 * 4. Human Brain
 * 5. Skeletal System
 * 6. Large & Small Intestines
 * 7. Kidneys & Excretory System
 */
public class LivingPageDesktop extends JFrame {

    static class SubPart3D {
        String name;
        String hint;
        String detailedDescription;
        double relX, relY; // Coordinates on model (-0.5 to 0.5)

        SubPart3D(String name, String hint, String detailedDescription, double relX, double relY) {
            this.name = name;
            this.hint = hint;
            this.detailedDescription = detailedDescription;
            this.relX = relX;
            this.relY = relY;
        }
    }

    static class OrganData {
        String id;
        String name;
        String system;
        String imageFile;
        String overview;
        String primaryFunction;
        List<String> facts = new ArrayList<>();
        List<SubPart3D> parts = new ArrayList<>();
        Color themeColor;

        OrganData(String id, String name, String system, String imageFile, Color themeColor, String overview, String primaryFunction) {
            this.id = id;
            this.name = name;
            this.system = system;
            this.imageFile = imageFile;
            this.themeColor = themeColor;
            this.overview = overview;
            this.primaryFunction = primaryFunction;
        }
    }

    private final JComboBox<String> organSelector;
    private final Canvas3D canvas3D;
    private final JLabel lblOrganName;
    private final JLabel lblSystem;
    private final JTextArea txtOverview;
    private final JTextArea txtFunction;
    private final JPanel pnlSubStructures;
    private final JPanel pnlFacts;
    private final JLabel lblTargetPreview;
    private final JLabel lblScanStatus;
    private final JLabel lblZoomInfo;
    private final JPanel pnlSelectedPartDetail;
    private final JLabel lblSelectedPartTitle;
    private final JLabel lblSelectedPartHint;
    private final JTextArea txtSelectedPartBrief;

    private final Map<String, OrganData> organMap = new LinkedHashMap<>();

    public LivingPageDesktop() {
        setTitle("Living Page AR - Interactive 3D Anatomy (100% Java)");
        setSize(1380, 900);
        setMinimumSize(new Dimension(1120, 760));
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);

        Color bgDark = new Color(15, 23, 42);
        Color bgCard = new Color(30, 41, 59);
        Color accentCyan = new Color(56, 189, 248);

        getContentPane().setBackground(bgDark);
        setLayout(new BorderLayout());

        initOrganData();

        // Top Navigation Bar
        JPanel topBar = new JPanel(new BorderLayout());
        topBar.setBackground(bgDark);
        topBar.setBorder(new EmptyBorder(14, 20, 14, 20));

        JPanel titlePanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 0));
        titlePanel.setOpaque(false);

        JLabel appTitle = new JLabel("LIVING PAGE AR");
        appTitle.setFont(new Font("Segoe UI", Font.BOLD, 22));
        appTitle.setForeground(Color.WHITE);

        JLabel appBadge = new JLabel(" 100% PURE JAVA APPLICATION ");
        appBadge.setFont(new Font("Segoe UI", Font.BOLD, 11));
        appBadge.setForeground(accentCyan);
        appBadge.setOpaque(true);
        appBadge.setBackground(new Color(3, 105, 161));
        appBadge.setBorder(new EmptyBorder(4, 8, 4, 8));

        lblScanStatus = new JLabel("⚡ Auto-Detector Ready");
        lblScanStatus.setFont(new Font("Segoe UI", Font.BOLD, 12));
        lblScanStatus.setForeground(new Color(74, 222, 128));

        lblZoomInfo = new JLabel("🔍 Zoom: 1.0x");
        lblZoomInfo.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        lblZoomInfo.setForeground(new Color(148, 163, 184));

        titlePanel.add(appTitle);
        titlePanel.add(appBadge);
        titlePanel.add(lblScanStatus);
        titlePanel.add(lblZoomInfo);

        // Right side: Scan Button & Subject Selector
        JPanel selectorPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        selectorPanel.setOpaque(false);

        JButton btnScanAnyImage = new JButton("📷 Scan / Identify Any Image");
        btnScanAnyImage.setFont(new Font("Segoe UI", Font.BOLD, 12));
        btnScanAnyImage.setBackground(new Color(2, 132, 199));
        btnScanAnyImage.setForeground(Color.WHITE);
        btnScanAnyImage.setFocusPainted(false);
        btnScanAnyImage.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btnScanAnyImage.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(accentCyan, 1),
                new EmptyBorder(8, 14, 8, 14)
        ));
        btnScanAnyImage.addActionListener(e -> promptScanImage());

        JLabel selectLbl = new JLabel("Topic Sequence:");
        selectLbl.setForeground(new Color(203, 213, 225));
        selectLbl.setFont(new Font("Segoe UI", Font.PLAIN, 13));

        organSelector = new JComboBox<>(organMap.keySet().toArray(new String[0]));
        organSelector.setFont(new Font("Segoe UI", Font.BOLD, 13));
        organSelector.setBackground(bgCard);
        organSelector.setForeground(Color.WHITE);
        organSelector.setPreferredSize(new Dimension(260, 36));
        organSelector.addActionListener(e -> selectOrgan((String) organSelector.getSelectedItem()));

        selectorPanel.add(btnScanAnyImage);
        selectorPanel.add(selectLbl);
        selectorPanel.add(organSelector);

        topBar.add(titlePanel, BorderLayout.WEST);
        topBar.add(selectorPanel, BorderLayout.EAST);
        add(topBar, BorderLayout.NORTH);

        // Center 3D Canvas
        canvas3D = new Canvas3D(this);
        add(canvas3D, BorderLayout.CENTER);

        // Right Sidebar
        JPanel sidebar = new JPanel();
        sidebar.setLayout(new BoxLayout(sidebar, BoxLayout.Y_AXIS));
        sidebar.setBackground(bgCard);
        sidebar.setPreferredSize(new Dimension(430, 0));
        sidebar.setBorder(new EmptyBorder(16, 18, 16, 18));

        lblOrganName = new JLabel("Lungs & Respiratory");
        lblOrganName.setFont(new Font("Segoe UI", Font.BOLD, 22));
        lblOrganName.setForeground(Color.WHITE);

        lblSystem = new JLabel("Respiratory System");
        lblSystem.setFont(new Font("Segoe UI", Font.BOLD, 13));
        lblSystem.setForeground(accentCyan);

        sidebar.add(lblOrganName);
        sidebar.add(Box.createVerticalStrut(3));
        sidebar.add(lblSystem);
        sidebar.add(Box.createVerticalStrut(12));

        JPanel detailsContent = new JPanel();
        detailsContent.setLayout(new BoxLayout(detailsContent, BoxLayout.Y_AXIS));
        detailsContent.setBackground(bgCard);

        pnlSelectedPartDetail = new JPanel();
        pnlSelectedPartDetail.setLayout(new BoxLayout(pnlSelectedPartDetail, BoxLayout.Y_AXIS));
        pnlSelectedPartDetail.setBackground(new Color(15, 23, 42));
        pnlSelectedPartDetail.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(accentCyan, 1),
                new EmptyBorder(12, 14, 12, 14)
        ));

        JLabel inspectorHeading = new JLabel("🔍 ACTIVE PART BRIEFING");
        inspectorHeading.setFont(new Font("Segoe UI", Font.BOLD, 11));
        inspectorHeading.setForeground(accentCyan);

        lblSelectedPartTitle = new JLabel("Trachea (Windpipe)");
        lblSelectedPartTitle.setFont(new Font("Segoe UI", Font.BOLD, 15));
        lblSelectedPartTitle.setForeground(Color.WHITE);

        lblSelectedPartHint = new JLabel("💡 Cartilage-ringed airway tube conducting airflow.");
        lblSelectedPartHint.setFont(new Font("Segoe UI", Font.ITALIC, 12));
        lblSelectedPartHint.setForeground(new Color(251, 191, 36));

        txtSelectedPartBrief = createReadableTextArea();
        txtSelectedPartBrief.setText("The segmented cylindrical tube at the top, directing inhaled atmospheric air down from larynx into bronchi.");

        pnlSelectedPartDetail.add(inspectorHeading);
        pnlSelectedPartDetail.add(Box.createVerticalStrut(4));
        pnlSelectedPartDetail.add(lblSelectedPartTitle);
        pnlSelectedPartDetail.add(Box.createVerticalStrut(2));
        pnlSelectedPartDetail.add(lblSelectedPartHint);
        pnlSelectedPartDetail.add(Box.createVerticalStrut(6));
        pnlSelectedPartDetail.add(txtSelectedPartBrief);

        detailsContent.add(pnlSelectedPartDetail);
        detailsContent.add(Box.createVerticalStrut(14));

        detailsContent.add(createSectionHeader("System Overview"));
        txtOverview = createReadableTextArea();
        detailsContent.add(txtOverview);
        detailsContent.add(Box.createVerticalStrut(10));

        detailsContent.add(createSectionHeader("Primary Biological Function"));
        txtFunction = createReadableTextArea();
        detailsContent.add(txtFunction);
        detailsContent.add(Box.createVerticalStrut(12));

        detailsContent.add(createSectionHeader("Anatomical Parts & Labeled Pins"));
        pnlSubStructures = new JPanel();
        pnlSubStructures.setLayout(new BoxLayout(pnlSubStructures, BoxLayout.Y_AXIS));
        pnlSubStructures.setOpaque(false);
        detailsContent.add(pnlSubStructures);
        detailsContent.add(Box.createVerticalStrut(12));

        detailsContent.add(createSectionHeader("Vital Medical Facts"));
        pnlFacts = new JPanel();
        pnlFacts.setLayout(new BoxLayout(pnlFacts, BoxLayout.Y_AXIS));
        pnlFacts.setOpaque(false);
        detailsContent.add(pnlFacts);
        detailsContent.add(Box.createVerticalStrut(14));

        detailsContent.add(createSectionHeader("Target Reference Marker Image"));
        lblTargetPreview = new JLabel();
        lblTargetPreview.setHorizontalAlignment(SwingConstants.CENTER);
        lblTargetPreview.setBorder(BorderFactory.createLineBorder(new Color(71, 85, 105), 1));
        lblTargetPreview.setPreferredSize(new Dimension(380, 200));
        lblTargetPreview.setMaximumSize(new Dimension(380, 200));
        detailsContent.add(lblTargetPreview);

        JScrollPane scrollPane = new JScrollPane(detailsContent);
        scrollPane.setBorder(null);
        scrollPane.setOpaque(false);
        scrollPane.getViewport().setOpaque(false);
        scrollPane.getVerticalScrollBar().setUnitIncrement(16);
        sidebar.add(scrollPane);

        add(sidebar, BorderLayout.EAST);

        // Launch directly into 1. Lungs
        selectOrgan("1. Lungs & Respiratory Tree");
    }

    private JLabel createSectionHeader(String title) {
        JLabel lbl = new JLabel(title);
        lbl.setFont(new Font("Segoe UI", Font.BOLD, 13));
        lbl.setForeground(new Color(241, 245, 249));
        lbl.setBorder(new EmptyBorder(4, 0, 4, 0));
        return lbl;
    }

    private JTextArea createReadableTextArea() {
        JTextArea area = new JTextArea();
        area.setWrapStyleWord(true);
        area.setLineWrap(true);
        area.setEditable(false);
        area.setOpaque(false);
        area.setForeground(new Color(203, 213, 225));
        area.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        area.setBorder(null);
        return area;
    }

    public void displayPartBrief(SubPart3D part) {
        if (part == null) return;
        lblSelectedPartTitle.setText(part.name);
        lblSelectedPartHint.setText("💡 " + part.hint);
        txtSelectedPartBrief.setText(part.detailedDescription);
        pnlSelectedPartDetail.revalidate();
        pnlSelectedPartDetail.repaint();
    }

    public void updateZoomLabel(double scaleFactor) {
        String hintText = scaleFactor > 1.25 ? "🔥 High-Zoom Mode (Pins Fully Expanded)" : "Zoom in closer to expand pins";
        lblZoomInfo.setText(String.format("🔍 Zoom: %.1fx (%s)", scaleFactor, hintText));
    }

    private void promptScanImage() {
        JFileChooser chooser = new JFileChooser(new File("sample_printable_targets"));
        chooser.setDialogTitle("Select Any Anatomy Image to Scan & Recognize");
        chooser.setFileFilter(new FileNameExtensionFilter("Anatomy Images (*.jpg, *.png, *.webp)", "jpg", "jpeg", "png", "webp"));

        int res = chooser.showOpenDialog(this);
        if (res == JFileChooser.APPROVE_OPTION) {
            File selectedFile = chooser.getSelectedFile();
            recognizeAndShowOrgan(selectedFile);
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
            // Smart organ selector dialog if the photo has an arbitrary name (e.g. IMG_001.jpg)
            String[] options = {
                "1. Lungs", "2. Heart", "3. Stomach", "4. Brain",
                "5. Skeleton", "6. Intestines", "7. Kidneys"
            };
            int choice = JOptionPane.showOptionDialog(this,
                    "Loaded custom photo: " + file.getName() + "\n\n" +
                    "Which anatomical organ/system does this photo show?",
                    "Identify Anatomy Photo",
                    JOptionPane.DEFAULT_OPTION, JOptionPane.QUESTION_MESSAGE,
                    null, options, options[0]);

            switch (choice) {
                case 0: matchedKey = "1. Lungs & Respiratory Tree"; break;
                case 1: matchedKey = "2. Human Heart"; break;
                case 2: matchedKey = "3. Stomach & Gastric Anatomy"; break;
                case 3: matchedKey = "4. Human Brain"; break;
                case 4: matchedKey = "5. Skeletal System"; break;
                case 5: matchedKey = "6. Large & Small Intestines"; break;
                case 6: matchedKey = "7. Kidneys & Excretory System"; break;
                default: matchedKey = "1. Lungs & Respiratory Tree"; break;
            }
        }

        organSelector.setSelectedItem(matchedKey);
        lblScanStatus.setText("✓ Loaded: " + file.getName() + " -> " + matchedKey);
        lblScanStatus.setForeground(new Color(74, 222, 128));

        // Load the user's custom photo directly into the 3D viewport!
        canvas3D.loadCustomImage(file);

        JOptionPane.showMessageDialog(this,
                "AR Scanner Result:\n\n" +
                "• Loaded Photo: " + file.getName() + "\n" +
                "• Anatomy System: " + matchedKey + "\n" +
                "• Labeled Pins & Descriptions: Overlaid directly on your photo!",
                "Photo Recognized & Labeled", JOptionPane.INFORMATION_MESSAGE);
    }

    private void selectOrgan(String name) {
        OrganData data = organMap.get(name);
        if (data == null) return;

        lblOrganName.setText(data.name);
        lblSystem.setText(data.system);
        lblSystem.setForeground(data.themeColor);
        txtOverview.setText(data.overview);
        txtFunction.setText(data.primaryFunction);

        if (!data.parts.isEmpty()) {
            displayPartBrief(data.parts.get(0));
        }

        pnlSubStructures.removeAll();
        for (SubPart3D part : data.parts) {
            JPanel partItem = new JPanel();
            partItem.setLayout(new BoxLayout(partItem, BoxLayout.Y_AXIS));
            partItem.setOpaque(false);
            partItem.setBorder(new EmptyBorder(4, 0, 6, 0));

            JLabel subName = new JLabel("📍 " + part.name);
            subName.setFont(new Font("Segoe UI", Font.BOLD, 12));
            subName.setForeground(new Color(248, 250, 252));
            subName.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            subName.addMouseListener(new MouseAdapter() {
                @Override
                public void mouseClicked(MouseEvent e) {
                    displayPartBrief(part);
                    canvas3D.focusOnPart(part);
                }
            });

            JLabel subHint = new JLabel("  💡 " + part.hint);
            subHint.setFont(new Font("Segoe UI", Font.ITALIC, 11));
            subHint.setForeground(new Color(251, 191, 36));

            partItem.add(subName);
            partItem.add(subHint);
            pnlSubStructures.add(partItem);
        }

        pnlFacts.removeAll();
        for (String fact : data.facts) {
            JLabel factLbl = new JLabel("<html><p style=\"width:280px\">✓ " + fact + "</p></html>");
            factLbl.setFont(new Font("Segoe UI", Font.PLAIN, 11));
            factLbl.setForeground(new Color(203, 213, 225));
            factLbl.setBorder(new EmptyBorder(2, 0, 4, 0));
            pnlFacts.add(factLbl);
        }

        loadTargetImage(data.id);
        canvas3D.setOrgan(data);

        pnlSubStructures.revalidate();
        pnlFacts.revalidate();
        repaint();
    }

    private void loadTargetImage(String organId) {
        String[] paths = {
            "desktop/images/model_" + organId + ".jpg",
            "sample_printable_targets/" + organId + "_diagram.jpg"
        };
        for (String p : paths) {
            File f = new File(p);
            if (f.exists()) {
                ImageIcon icon = new ImageIcon(p);
                Image img = icon.getImage();
                if (img.getWidth(null) > 0) {
                    Image scaled = img.getScaledInstance(360, 200, Image.SCALE_SMOOTH);
                    lblTargetPreview.setIcon(new ImageIcon(scaled));
                    lblTargetPreview.setText("");
                    return;
                }
            }
        }
        lblTargetPreview.setIcon(null);
        lblTargetPreview.setText("Target: " + organId + "_diagram.jpg");
    }

    // 3D Viewport with Labeled Part Pins & Simple Hint Callouts
    static class Canvas3D extends JPanel {
        private final LivingPageDesktop parent;
        private OrganData currentOrgan;
        private BufferedImage currentModelImage;

        private double rotX = 10.0;
        private double rotY = -12.0;
        private double zoomScale = 1.0;

        private Point lastMousePos;
        private SubPart3D hoveredPart = null;

        public Canvas3D(LivingPageDesktop parent) {
            this.parent = parent;
            setBackground(new Color(11, 17, 32));

            addMouseListener(new MouseAdapter() {
                @Override
                public void mousePressed(MouseEvent e) {
                    lastMousePos = e.getPoint();
                    checkPartClick(e.getPoint());
                }
            });

            addMouseMotionListener(new MouseAdapter() {
                @Override
                public void mouseDragged(MouseEvent e) {
                    if (lastMousePos != null) {
                        int dx = e.getX() - lastMousePos.x;
                        int dy = e.getY() - lastMousePos.y;
                        rotY += dx * 0.5;
                        rotX += dy * 0.5;
                        lastMousePos = e.getPoint();
                        repaint();
                    }
                }

                @Override
                public void mouseMoved(MouseEvent e) {
                    checkPartHover(e.getPoint());
                }
            });

            addMouseWheelListener(e -> {
                double delta = e.getPreciseWheelRotation();
                zoomScale = Math.max(0.65, Math.min(3.0, zoomScale - delta * 0.12));
                parent.updateZoomLabel(zoomScale);
                repaint();
            });
        }

        public void setOrgan(OrganData organ) {
            this.currentOrgan = organ;
            this.hoveredPart = null;
            loadOrganModelImage(organ.id);
            repaint();
        }

        private void loadOrganModelImage(String id) {
            String[] paths = {
                "desktop/images/model_" + id + ".jpg",
                "sample_printable_targets/" + id + "_diagram.jpg",
                "app/src/main/res/drawable/model_" + id + ".jpg"
            };
            currentModelImage = null;
            for (String p : paths) {
                File f = new File(p);
                if (f.exists()) {
                    try {
                        currentModelImage = ImageIO.read(f);
                        if (currentModelImage != null) break;
                    } catch (Exception ignored) {}
                }
            }
        }

        public void loadCustomImage(File customFile) {
            if (customFile != null && customFile.exists()) {
                try {
                    BufferedImage img = ImageIO.read(customFile);
                    if (img != null) {
                        currentModelImage = img;
                        repaint();
                    }
                } catch (Exception ignored) {}
            }
        }

        public void focusOnPart(SubPart3D part) {
            this.hoveredPart = part;
            if (zoomScale < 1.3) {
                zoomScale = 1.45;
                parent.updateZoomLabel(zoomScale);
            }
            repaint();
        }

        private Point getScreenLocationOfPart(SubPart3D part, int cx, int cy, int baseW, int baseH) {
            double radX = Math.toRadians(rotX);
            double radY = Math.toRadians(rotY);

            double ox = part.relX * baseW;
            double oy = part.relY * baseH;

            double rx = ox * Math.cos(radY);
            double ry = oy * Math.cos(radX) - (ox * Math.sin(radY)) * Math.sin(radX);

            int px = cx + (int) (rx * zoomScale);
            int py = cy + (int) (ry * zoomScale);
            return new Point(px, py);
        }

        private void checkPartHover(Point mousePt) {
            if (currentOrgan == null) return;
            SubPart3D prev = hoveredPart;
            hoveredPart = findPartAtScreenPoint(mousePt);
            if (hoveredPart != prev) {
                if (hoveredPart != null) {
                    parent.displayPartBrief(hoveredPart);
                    setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
                } else {
                    setCursor(Cursor.getDefaultCursor());
                }
                repaint();
            }
        }

        private void checkPartClick(Point mousePt) {
            SubPart3D clicked = findPartAtScreenPoint(mousePt);
            if (clicked != null) {
                hoveredPart = clicked;
                parent.displayPartBrief(clicked);
                repaint();
            }
        }

        private SubPart3D findPartAtScreenPoint(Point pt) {
            if (currentOrgan == null || currentOrgan.parts.isEmpty()) return null;
            int cx = getWidth() / 2;
            int cy = getHeight() / 2;
            int baseW = 480;
            int baseH = 480;

            for (SubPart3D part : currentOrgan.parts) {
                Point screenPt = getScreenLocationOfPart(part, cx, cy, baseW, baseH);
                if (pt.distance(screenPt) <= 24) {
                    return part;
                }
            }
            return null;
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g;
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

            int w = getWidth();
            int h = getHeight();
            int cx = w / 2;
            int cy = h / 2;

            g2.setColor(new Color(20, 30, 48));
            for (int x = 0; x < w; x += 40) g2.drawLine(x, 0, x, h);
            for (int y = 0; y < h; y += 40) g2.drawLine(0, y, w, y);

            g2.setColor(new Color(148, 163, 184));
            g2.setFont(new Font("Segoe UI", Font.BOLD, 12));
            g2.drawString("🖱 Drag Left Mouse: Rotate 360° in 3D Perspective", 20, 30);
            g2.drawString("🔍 Mouse Scroll: Zoom In to inspect parts & hints", 20, 50);

            if (currentOrgan == null) return;

            int baseW = 500;
            int baseH = 500;
            int drawW = (int) (baseW * zoomScale);
            int drawH = (int) (baseH * zoomScale);

            g2.translate(cx, cy);
            double radY = Math.toRadians(rotY);
            double radX = Math.toRadians(rotX);
            g2.shear(-Math.sin(radY) * 0.14, Math.sin(radX) * 0.12);

            g2.setColor(new Color(15, 23, 42, 220));
            g2.fillRoundRect(-drawW / 2 - 14, -drawH / 2 - 14, drawW + 28, drawH + 28, 28, 28);
            g2.setColor(new Color(56, 189, 248, 180));
            g2.drawRoundRect(-drawW / 2 - 14, -drawH / 2 - 14, drawW + 28, drawH + 28, 28, 28);

            if (currentModelImage != null) {
                g2.drawImage(currentModelImage, -drawW / 2, -drawH / 2, drawW, drawH, null);
            } else {
                g2.setColor(currentOrgan.themeColor);
                g2.fillOval(-drawW / 4, -drawH / 4, drawW / 2, drawH / 2);
            }

            g2.shear(Math.sin(radY) * 0.14, -Math.sin(radX) * 0.12);
            g2.translate(-cx, -cy);

            // Render Labeled Part Pins & Simple Hint Badges
            for (SubPart3D part : currentOrgan.parts) {
                Point pt = getScreenLocationOfPart(part, cx, cy, baseW, baseH);
                boolean isSelected = (part == hoveredPart);

                int radius = isSelected ? 26 : 15;
                g2.setColor(new Color(56, 189, 248, isSelected ? 130 : 60));
                g2.fillOval(pt.x - radius, pt.y - radius, radius * 2, radius * 2);

                g2.setColor(isSelected ? Color.YELLOW : Color.CYAN);
                g2.fillOval(pt.x - 6, pt.y - 6, 12, 12);
                g2.setColor(Color.WHITE);
                g2.drawOval(pt.x - 6, pt.y - 6, 12, 12);

                int leaderLen = isSelected ? 55 : 38;
                int leaderX = pt.x + (part.relX >= 0 ? leaderLen : -leaderLen);
                int leaderY = pt.y - 30;

                g2.setColor(new Color(56, 189, 248, 210));
                g2.drawLine(pt.x, pt.y, leaderX, leaderY);

                String titleText = "📍 " + part.name;
                String hintText = "💡 " + part.hint;

                g2.setFont(new Font("Segoe UI", Font.BOLD, 12));
                FontMetrics fm = g2.getFontMetrics();
                int boxW = Math.max(fm.stringWidth(titleText), fm.stringWidth(hintText)) + 18;
                int boxH = 42;
                int boxX = part.relX >= 0 ? leaderX : leaderX - boxW;
                int boxY = leaderY - boxH / 2;

                g2.setColor(new Color(15, 23, 42, 240));
                g2.fillRoundRect(boxX, boxY, boxW, boxH, 10, 10);
                g2.setColor(isSelected ? Color.YELLOW : new Color(56, 189, 248, 220));
                g2.drawRoundRect(boxX, boxY, boxW, boxH, 10, 10);

                g2.setColor(Color.WHITE);
                g2.drawString(titleText, boxX + 8, boxY + 17);
                g2.setFont(new Font("Segoe UI", Font.PLAIN, 10));
                g2.setColor(new Color(251, 191, 36));
                g2.drawString(hintText, boxX + 8, boxY + 33);
            }
        }
    }

    // Sequence: 1.Lungs, 2.Heart, 3.Stomach, 4.Brain, 5.Skeleton, 6.Intestines, 7.Kidney
    private void initOrganData() {
        // 1. Lungs (Respiratory Tree)
        OrganData lungs = new OrganData(
                "lungs", "1. Lungs & Respiratory Tree", "Respiratory System", "model_lungs.jpg", new Color(14, 165, 233),
                "A pair of spongy, air-filled respiratory organs enclosed within the thoracic cavity on either side of the heart.",
                "Performs gas exchange by delivering inhaled oxygen to red blood cells and expelling metabolic carbon dioxide."
        );
        lungs.parts.add(new SubPart3D("Trachea (Windpipe)", "Cartilage-ringed airway tube conducting airflow.",
                "The segmented cylindrical tube at the top, directing inhaled atmospheric air down from larynx into bronchi.", 0.0, -0.35));
        lungs.parts.add(new SubPart3D("Bronchial Tree", "Subdividing air conduits distributing air into lobes.",
                "The branching white/pink conduits visible branching into the lung parenchyma.", -0.18, 0.05));
        lungs.parts.add(new SubPart3D("Right Lung Lobe", "Larger pulmonary lobe for high-capacity gas exchange.",
                "The expansive pulmonary lobe on the left of the image, providing high surface area for capillary diffusion.", -0.22, 0.15));
        lungs.parts.add(new SubPart3D("Left Lung Lobe", "Features cardiac notch indentation to nestle heart.",
                "The pulmonary lobe on the right of the image, shaped to accommodate the left ventricle of the heart.", 0.20, 0.15));
        lungs.facts.add("Internal alveolar surface area equals a tennis court.");
        lungs.facts.add("Contains over 300 to 500 million microscopic alveoli.");
        lungs.facts.add("Breathes in ~11,000 liters of atmospheric air daily.");
        organMap.put("1. Lungs & Respiratory Tree", lungs);

        // 2. Human Heart
        OrganData heart = new OrganData(
                "heart", "2. Human Heart", "Circulatory System", "model_heart.jpg", new Color(225, 29, 72),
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
                "stomach", "3. Stomach & Gastric Anatomy", "Digestive System", "model_stomach.jpg", new Color(234, 88, 12),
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
                "brain", "4. Human Brain", "Nervous System", "model_brain.jpg", new Color(147, 51, 234),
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
                "skeleton", "5. Skeletal System", "Skeletal System", "model_skeleton.jpg", new Color(148, 163, 184),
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
                "intestines", "6. Large & Small Intestines", "Gastrointestinal System", "model_intestines.jpg", new Color(244, 114, 182),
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
                "kidneys", "7. Kidneys & Excretory System", "Excretory System", "model_kidneys.jpg", new Color(217, 119, 6),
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
        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception ignored) {}

            LivingPageDesktop app = new LivingPageDesktop();
            app.setVisible(true);
        });
    }
}
