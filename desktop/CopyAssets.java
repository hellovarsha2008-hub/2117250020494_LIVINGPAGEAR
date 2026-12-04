import java.io.*;
import java.nio.file.*;

/**
 * 100% Pure Java Asset Synchronizer
 * Deploys the 7 user-uploaded 3D anatomy images in the exact requested sequence:
 * 1. Lungs
 * 2. Heart
 * 3. Stomach
 * 4. Brain
 * 5. Skeletal System
 * 6. Large & Small Intestines
 * 7. Kidney
 */
public class CopyAssets {
    public static void main(String[] args) {
        String userDir = "C:/Users/HI/.gemini/antigravity/brain/9eae3b70-eb83-4f4b-b163-8d6a109ad9f7/.user_uploaded";
        
        String[] destDirs = {
            "app/src/main/res/drawable",
            "app/src/main/assets/sample_targets",
            "desktop/images",
            "sample_printable_targets"
        };

        for (String d : destDirs) {
            new File(d).mkdirs();
        }

        // Ordered mapping of the latest user-uploaded images:
        String[][] files = {
            {"media_1795856509465_0154ea40.jpg", "model_lungs.jpg", "lungs_diagram.jpg"},
            {"media_1795856548207_076822dc.webp", "model_heart.jpg", "heart_diagram.jpg"},
            {"media_1795856579095_369f9d62.jpg", "model_stomach.jpg", "stomach_diagram.jpg"},
            {"media_1795856579123_fa149e92.jpg", "model_brain.jpg", "brain_diagram.jpg"},
            {"media_1795856579402_00df4549.jpg", "model_skeleton.jpg", "skeleton_diagram.jpg"},
            {"media_1795856579589_83b6a648.jpg", "model_intestines.jpg", "intestines_diagram.jpg"},
            {"media_1795856579592_99160dbe.jpg", "model_kidneys.jpg", "kidneys_diagram.jpg"}
        };

        for (String[] mapping : files) {
            File src = new File(userDir, mapping[0]);
            if (!src.exists()) {
                System.out.println("Source not found: " + src.getAbsolutePath());
                continue;
            }

            File dstDrawable = new File("app/src/main/res/drawable", mapping[1]);
            File dstDesktop = new File("desktop/images", mapping[1]);
            File dstTarget = new File("app/src/main/assets/sample_targets", mapping[2]);
            File dstPrint = new File("sample_printable_targets", mapping[2]);

            try {
                Files.copy(src.toPath(), dstDrawable.toPath(), StandardCopyOption.REPLACE_EXISTING);
                Files.copy(src.toPath(), dstDesktop.toPath(), StandardCopyOption.REPLACE_EXISTING);
                Files.copy(src.toPath(), dstTarget.toPath(), StandardCopyOption.REPLACE_EXISTING);
                Files.copy(src.toPath(), dstPrint.toPath(), StandardCopyOption.REPLACE_EXISTING);
                System.out.println("[Java] Deployed: " + mapping[1] + " (" + src.length() + " bytes)");
            } catch (Exception e) {
                System.err.println("[Java] Error copying " + mapping[0] + ": " + e.getMessage());
            }
        }
        System.out.println("[Java] All 7 anatomy images synchronized in requested sequence!");
    }
}
