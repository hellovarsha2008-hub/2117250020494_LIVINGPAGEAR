# Living Page AR: Interactive 3D Human Anatomy Learning (100% Java)

Living Page AR is an interactive human anatomy educational application built **exclusively in Java**. It takes your 3D anatomy images and projects them in Augmented Reality and in a modern 3D JavaFX desktop application with interactive labeled pins and simple function hints.

---

## 🫀 The 7 Anatomy Systems in Exact Sequence

The application is structured into the exact 7 anatomy systems requested:

| # | System / Organ | Target Diagram | 3D Model Image | Interactive Labeled Part Pins & Simple Hints |
|---|---|---|---|---|
| **1** | **Lungs & Respiratory Tree** | `lungs_diagram.jpg` | `model_lungs.jpg` | 📍 **Trachea (Windpipe)** (*💡 Cartilage-ringed airway tube conducting airflow*)<br>📍 **Bronchial Tree** (*💡 Subdividing air conduits distributing air into lobes*)<br>📍 **Right Lung Lobe** (*💡 Larger pulmonary lobe for high-capacity gas exchange*)<br>📍 **Left Lung Lobe** (*💡 Features cardiac notch indentation to nestle heart*) |
| **2** | **Human Heart** | `heart_diagram.jpg` | `model_heart.jpg` | 📍 **Aorta** (*💡 Main pipeline distributing oxygenated blood to the body*)<br>📍 **Superior Vena Cava** (*💡 Blue trunk returning spent venous blood to heart*)<br>📍 **Left Ventricle** (*💡 Thickest muscular pump driving systemic circulation*)<br>📍 **Right Atrium** (*💡 Upper chamber receiving deoxygenated venous return*)<br>📍 **Coronary Blood Vessels** (*💡 Feeds oxygen directly to heart muscle tissue*) |
| **3** | **Stomach & Gastric Anatomy** | `stomach_diagram.jpg` | `model_stomach.jpg` | 📍 **Esophageal Junction** (*💡 One-way muscular valve preventing acid reflux*)<br>📍 **Gastric Fundus** (*💡 Upper reservoir storing food and accumulating gas*)<br>📍 **Gastric Body & Rugae** (*💡 Internal muscular folds churning food with acid*)<br>📍 **Pyloric Sphincter** (*💡 Metering valve releasing chyme into small intestine*) |
| **4** | **Human Brain** | `brain_diagram.jpg` | `model_brain.jpg` | 📍 **Frontal Lobe** (*💡 Decision making, motor planning, and reasoning center*)<br>📍 **Parietal Lobe** (*💡 Somatosensory touch and 3D spatial awareness*)<br>📍 **Temporal Lobe** (*💡 Auditory processing, memory formation & language*)<br>📍 **Cerebellum** (*💡 Coordinates balance, posture and fine motor skills*)<br>📍 **Brainstem** (*💡 Regulates heartbeat, breathing and autonomic life*) |
| **5** | **Skeletal System** | `skeleton_diagram.jpg` | `model_skeleton.jpg` | 📍 **Cranium (Skull)** (*💡 Protective bony helmet shielding the brain*)<br>📍 **Thoracic Rib Cage** (*💡 Elastic cage safeguarding the heart and lungs*)<br>📍 **Vertebral Column** (*💡 Flexible central pillar housing the spinal cord*)<br>📍 **Pelvic Girdle** (*💡 Bony basin transmitting upper weight to lower limbs*)<br>📍 **Femur & Long Bones** (*💡 Strongest bones powering bipedal locomotion*) |
| **6** | **Large & Small Intestines** | `intestines_diagram.jpg` | `model_intestines.jpg` | 📍 **Transverse Colon** (*💡 Top ribbed arch reabsorbing water & electrolytes*)<br>📍 **Small Intestine** (*💡 20ft coiled highway absorbing nutrients & amino acids*)<br>📍 **Ascending Colon** (*💡 Left vertical colon carrying chyme upward*)<br>📍 **Cecum & Appendix** (*💡 Immune junction hosting beneficial gut probiotic flora*)<br>📍 **Descending Colon & Rectum** (*💡 Channels solidified stool downward for evacuation*) |
| **7** | **Kidneys & Excretory System** | `kidneys_diagram.jpg` | `model_kidneys.jpg` | 📍 **Adrenal Gland** (*💡 Endocrine cap producing adrenaline & aldosterone*)<br>📍 **Renal Cortex** (*💡 Outer filtration zone packed with 1M nephrons*)<br>📍 **Renal Vessels** (*💡 Vascular pipeline filtering 20% of cardiac output*)<br>📍 **Ureters** (*💡 Muscular ducts channeling urine down to bladder*) |

---

## 🔍 Interactive Features & Hints

- **Hover / Tap Pins for Simple Hints:**
  - Every pin has a concise hint icon and explanation (e.g. `💡 Aorta: Main pipeline distributing oxygenated blood to the body`).
- **3D Perspective & Zoom:**
  - Drag mouse to rotate in 3D space.
  - Scroll mouse wheel (or pinch-to-zoom on mobile) to zoom in and out.
- **Side-Panel Medical Briefing:**
  - Selecting any part displays its in-depth anatomical function, system overview, and vital medical facts.
- **📷 Click/Scan Any Photo to Label Parts:**
  - **On Desktop:** Click **"📷 Scan / Identify Any Image"** to pick any photo. The system identifies the organ and overlays the labeled pins and hints directly on your photo.
  - **On Mobile:** Tap **"📷 Capture & Label This Photo"**. The camera snaps and freezes on your photo, projecting the labeled pins and hints right where you took the picture.

---

## 💻 1. How to Run on Desktop (JavaFX Version)

### Quick Launch
Double-click [`run_desktop_javafx.bat`](file:///c:/Users/HI/Desktop/Living%20Page%20AR/run_desktop_javafx.bat) (or [`run_desktop.bat`](file:///c:/Users/HI/Desktop/Living%20Page%20AR/run_desktop.bat)).

### Manual Terminal Command:
```cmd
javac --module-path javafx-lib --add-modules javafx.controls,javafx.graphics -d bin desktop\LivingPageFX.java
java --module-path javafx-lib --add-modules javafx.controls,javafx.graphics -cp bin desktop.LivingPageFX
```

*(Note: JDK Swing fallback is also available via [`run_desktop_swing.bat`](file:///c:/Users/HI/Desktop/Living%20Page%20AR/run_desktop_swing.bat)).*

---

## 📱 2. How to Run on Android Phone (No Cable Required!)

Since you do not have a USB cable, you can easily build the `.apk` in Android Studio and transfer it wirelessly:

### Step 1: Open Project in Android Studio
1. Open **Android Studio**.
2. Click **Open** and select: `c:\Users\HI\Desktop\Living Page AR`.
3. Let Gradle sync for a moment.

### Step 2: Build the APK
1. In the top menu, click **Build** > **Build Bundle(s) / APK(s)** > **Build APK(s)**.
2. Android Studio will compile the app and show a notification in the bottom right:
   *`Build APK(s): APK(s) generated successfully. [locate]`*
3. Click **locate** (or find it at `app\build\outputs\apk\debug\app-debug.apk`).

### Step 3: Send to Your Phone Wirelessly
Send `app-debug.apk` to your phone using any of these easy methods:
- **WhatsApp Web:** Open web.whatsapp.com, drag & drop `app-debug.apk` into "Message yourself", then tap and install on your phone.
- **Google Drive:** Drag `app-debug.apk` into Google Drive on laptop, open Drive app on phone, and tap Install.
- **Email:** Email `app-debug.apk` to your own email address and open the attachment on your phone.

### Step 4: Run the App
1. Open the app on your phone.
2. Allow Camera permissions.
3. Tap **Launch AR Scanner**.
4. Point at any anatomy diagram or tap **"📷 Capture & Label This Photo"** to take a picture of any anatomy diagram and see the parts labeled on your photo!
"# 2117250020494_LIVINGPAGEAR" 
