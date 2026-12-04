package com.livingpage.ar;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Defines all 7 LivingPage AR Anatomy Systems, target filenames,
 * and 3D part pin coordinates with biological descriptions.
 */
public final class AnatomyCatalog {

    public static class OrganPart {
        public final String name;
        public final String description;
        public final double x, y, z;

        public OrganPart(String name, String description, double x, double y, double z) {
            this.name = name;
            this.description = description;
            this.x = x;
            this.y = y;
            this.z = z;
        }
    }

    public static class OrganInfo {
        public final String id;
        public final String name;
        public final String system;
        public final String targetFile;
        public final String summary;
        public final List<OrganPart> parts;

        public OrganInfo(String id, String name, String system, String targetFile, String summary, List<OrganPart> parts) {
            this.id = id;
            this.name = name;
            this.system = system;
            this.targetFile = targetFile;
            this.summary = summary;
            this.parts = parts;
        }
    }

    private static final Map<String, OrganInfo> ORGANS = new LinkedHashMap<>();

    static {
        ORGANS.put("heart", new OrganInfo(
                "heart", "Heart", "Circulatory System", "0_heart.png",
                "Muscular four-chambered pump driving oxygenated and venous blood throughout the body.",
                List.of(
                        new OrganPart("Aorta", "Largest systemic artery carrying oxygen-rich blood out of the left ventricle.", 10, -78, 5),
                        new OrganPart("Left Atrium", "Receives freshly oxygenated blood returning from the pulmonary veins.", 38, -28, -5),
                        new OrganPart("Right Atrium", "Receives deoxygenated venous blood from the superior and inferior vena cava.", -45, -24, 6),
                        new OrganPart("Left Ventricle", "Thickest muscular chamber pumping pressurized blood into systemic circulation.", 28, 36, 18),
                        new OrganPart("Right Ventricle", "Pumps deoxygenated blood through the pulmonary trunk to the lungs.", -24, 34, 22)
                )
        ));

        ORGANS.put("lungs", new OrganInfo(
                "lungs", "Lungs", "Respiratory System", "1_lungs.png",
                "Paired spongy respiratory organs performing O2/CO2 gas exchange across millions of alveoli.",
                List.of(
                        new OrganPart("Trachea", "Cartilage-ringed windpipe conducting inhaled air down toward the bronchi.", 0, -82, 5),
                        new OrganPart("Left Lung", "Two-lobed pulmonary organ sculpted with a cardiac notch for the heart.", 52, 8, 12),
                        new OrganPart("Right Lung", "Three-lobed pulmonary organ providing higher total respiratory volume.", -54, 6, 12),
                        new OrganPart("Bronchi", "Primary branching airway conduits entering left and right lung hila.", -24, -22, 8),
                        new OrganPart("Alveoli", "Microscopic air sacs where oxygen diffuses into pulmonary capillaries.", 46, 44, 16)
                )
        ));

        ORGANS.put("kidney", new OrganInfo(
                "kidney", "Kidney", "Excretory System", "2_kidney.png",
                "Bean-shaped retroperitoneal organs filtering metabolic wastes and regulating fluid balance.",
                List.of(
                        new OrganPart("Renal Cortex", "Outer filtration zone packed with roughly one million glomeruli per kidney.", -54, -18, 14),
                        new OrganPart("Renal Medulla", "Inner striated region containing renal pyramids and collecting loops.", -36, 6, 16),
                        new OrganPart("Renal Pelvis", "Funnel-shaped central basin collecting urine from calyces.", -22, 10, 12),
                        new OrganPart("Ureter", "Smooth-muscle peristaltic tube transporting urine down to the bladder.", -18, 58, 10)
                )
        ));

        ORGANS.put("intestines", new OrganInfo(
                "intestines", "Intestines", "Digestive System", "3_intestines.png",
                "Coiled gastrointestinal tract absorbing nutrients, water, and electrolytes.",
                List.of(
                        new OrganPart("Duodenum", "First C-shaped segment of the small intestine receiving gastric chyme.", -20, -48, 10),
                        new OrganPart("Jejunum", "Middle small-intestine loops specialized for rapid nutrient absorption.", -12, -4, 18),
                        new OrganPart("Ileum", "Final small-intestine section absorbing vitamin B12 and bile salts.", 16, 26, 16),
                        new OrganPart("Ascending Colon", "Vertical right-sided colon segment moving digestive residue upward.", -52, 10, 8),
                        new OrganPart("Transverse Colon", "Horizontal upper colon arch reabsorbing water and electrolytes.", 0, -34, 14)
                )
        ));

        ORGANS.put("skeleton", new OrganInfo(
                "skeleton", "Skeletal System", "Musculoskeletal System", "4_skeleton.png",
                "Articulated structural framework of 206 bones protecting vital organs and enabling motion.",
                List.of(
                        new OrganPart("Cranium", "Bony vault enclosing and protecting the brain and sensory organs.", 0, -92, 8),
                        new OrganPart("Clavicle", "S-shaped collarbone strut linking the sternum to the shoulder girdle.", -24, -56, 16),
                        new OrganPart("Rib Cage", "12 pairs of curved ribs shielding the heart and lungs.", 28, -28, 20),
                        new OrganPart("Humerus", "Long upper-arm bone connecting the shoulder joint to the elbow.", -46, -18, 8),
                        new OrganPart("Femur", "Longest and strongest weight-bearing bone in the human thigh.", 24, 62, 8),
                        new OrganPart("Pelvis", "Basin-shaped bony girdle supporting the spine and hip joints.", 0, 26, 12)
                )
        ));

        ORGANS.put("stomach", new OrganInfo(
                "stomach", "Stomach", "Digestive System", "5_stomach.png",
                "J-shaped muscular reservoir secreting gastric acid and enzymes to break down food.",
                List.of(
                        new OrganPart("Esophagus", "Muscular food pipe delivering swallowed boluses into the stomach.", -22, -76, 4),
                        new OrganPart("Fundus", "Upper dome-shaped region storing undigested food and gases.", 28, -42, 12),
                        new OrganPart("Body", "Central gastric chamber churning food with hydrochloric acid and pepsin.", 14, 4, 18),
                        new OrganPart("Pylorus", "Narrowing muscular valve regulating chyme release into the small intestine.", -24, 34, 12),
                        new OrganPart("Duodenum", "Initial segment of the small intestine neutralizing stomach acid.", -48, 56, 6)
                )
        ));

        ORGANS.put("brain", new OrganInfo(
                "brain", "Brain", "Nervous System", "6_brain.png",
                "Command center of the central nervous system governing cognition, sensation, and motor control.",
                List.of(
                        new OrganPart("Frontal Lobe", "Executive center for reasoning, planning, speech, and voluntary movement.", 18, -36, 52),
                        new OrganPart("Parietal Lobe", "Processes touch, spatial orientation, and somatosensory integration.", 18, -56, 0),
                        new OrganPart("Temporal Lobe", "Auditory processing, language comprehension, and memory encoding.", 44, -6, 10),
                        new OrganPart("Occipital Lobe", "Primary visual cortex interpreting signals from the optic nerves.", 16, -24, -58),
                        new OrganPart("Cerebellum", "Coordinates balance, posture, and fine motor precision.", 0, 28, -38),
                        new OrganPart("Brain Stem", "Autonomic relay controlling breathing, heart rate, and consciousness.", 0, 56, -10)
                )
        ));
    }

    public static Map<String, OrganInfo> getAll() {
        return ORGANS;
    }

    public static OrganInfo get(String id) {
        return ORGANS.getOrDefault(id, ORGANS.get("heart"));
    }
}
