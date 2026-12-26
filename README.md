# FIRST-CURE Android App

AI-Powered Skin Cancer Detection and Triage System using TensorFlow Lite and Firebase.

## System Architecture & Multi-Agent Flow
First Cure uses a **Multi-Agent Architecture** to deliver an offline-first, highly accurate skin cancer detection and clinical triage system.

```
[Camera / Gallery]
       │
       ▼
[Image Quality Agent] ──(Fails)──► [Quality Error Dialog] (Recapture)
       │ (Passes)
       ▼
[Skin Classifier Agent] (TFLite HAM10000 7-Class Model)
       │
       ▼
[Results Screen] ◄───► [Symptom Interview Agent] (ABCDE Clinical Tree)
       │                         │
       └───────────┬─────────────┘
                   ▼
           [Triage Agent] (Escalate-Only Risk Scoring)
                   │
                   ▼
      [Risk Tier & Recommendations]
                   │ (Opt-In Share)
                   ▼
        [Hybrid Sync Layer] (Firebase Storage + Firestore)
```

---

## Project Structure
```
app/src/main/
├── java/com/firstcure/app/
│   ├── ui/
│   │   ├── splash/SplashActivity.kt
│   │   ├── auth/LoginActivity.kt
│   │   ├── MainActivity.kt
│   │   ├── home/HomeFragment.kt + adapters + models
│   │   ├── scan/ScanActivity.kt + adapters
│   │   ├── result/ResultActivity.kt + ResultPagerAdapter.kt
│   │   ├── symptoms/SymptomInterviewActivity.kt
│   │   ├── history/HistoryFragment.kt + HistoryAdapter.kt
│   │   ├── profile/ProfileFragment.kt
│   │   └── more/MoreFragment.kt
│   ├── ml/
│   │   ├── SkinCancerClassifier.kt   ← On-Device TFLite Model
│   │   ├── ImageQualityAgent.kt      ← Blur, Lighting & Skin Check
│   │   └── DetectionResult.kt        ← Unified Model Output
│   ├── symptoms/
│   │   ├── SymptomTree.kt            ← Clinical Decision Tree Node Data
│   │   └── SymptomInterviewEngine.kt ← Offline Question Engine
│   ├── triage/
│   │   └── TriageAgent.kt            ← Escalate-Only Risk Triage Matrix
│   ├── sync/
│   │   └── SyncManager.kt            ← Firebase Cloud Sync
│   └── utils/
│       ├── SessionManager.kt
│       └── HistoryManager.kt
├── res/                              ← Layouts, Values, Drawables, Nav Graph
├── assets/
│   └── skin_cancer_model.tflite      ← TFLite HAM10000 Model
├── firestore.rules                   ← Patient/Doctor Access Rules
└── storage.rules                     ← Upload Size & Auth Limits
```

---

## Key Features & Agents

### 1. 📷 Image Quality Agent
- Pure Kotlin, 100% offline bitmap analysis.
- Checks **Blurriness** (Laplacian Variance), **Lighting** (Grayscale Conversion), and **Skin Presence** (RGB bounds).
- Prevents bad/unclear captures from corrupting AI predictions.

### 2. 🔬 Skin Classifier Agent
- Uses TensorFlow Lite on an edge device (0.0ms network latency).
- Pre-processes images using center-cropping and normalization.
- Classifies into 7 categories: *Actinic Keratosis, Basal Cell Carcinoma, Benign Keratosis, Dermatofibroma, Melanoma, Melanocytic Nevi, Vascular Lesion*.

### 3. 📝 Symptom Interview Agent
- Dynamic, branching clinical decision tree.
- Collects ABCDE criteria (Asymmetry, Border, Color, Diameter, Evolving) plus pain, itching, bleeding, and family history.

### 4. 🧠 Triage Agent (The "Brain")
- **Escalate-Only Design**: Evaluates both the CNN prediction confidence and the clinical red-flag score.
- Categorizes risk into 4 strict tiers:
  - 🟢 **Monitor**: Stable, low risk.
  - 🟡 **Routine**: Non-urgent doctor visit within 2–3 weeks.
  - 🟠 **Urgent**: Evaluation recommended within a few days.
  - 🔴 **Emergency**: Multiple high-risk indicators detected together.

### 5. ☁️ Hybrid Sync Layer
- **Privacy First**: All analyses happen offline locally. Cloud sync is 100% opt-in.
- Tapping **"Share Report"** securely uploads the image to Firebase Storage and writes case metadata to Firestore so a dermatologist can perform remote reviews.
- Role-based security rules restrict access so patients only see their own cases while verified doctors can review open cases.

---

## Setup Instructions

### Step 1: Open in Android Studio
1. Open Android Studio → **File → Open** → select the project root folder.
2. Ensure you have **JDK 21** selected for the Gradle JDK (Go to *Settings -> Build, Execution, Deployment -> Build Tools -> Gradle* and select `jbr-21`).
3. Sync Project with Gradle Files.

### Step 2: Firebase Setup (Optional for Local Usage, Required for Sync)
1. Add your `google-services.json` to the `app/` directory.
2. Deploy Security Rules using Firebase CLI:
   ```bash
   firebase deploy --only firestore,storage
   ```

### Step 3: Build & Run
- Connect an Android device (API 24+) or launch an emulator.
- Click **Run ▶** in Android Studio.

---

## ML Model Details

| Setting | Value |
|---|---|
| Model File | `app/src/main/assets/skin_cancer_model.tflite` |
| Input Size | 224 × 224 px |
| Color Channels | RGB (3) |
| Output Classes | 7 classes |
| Cancerous Classes | Actinic Keratosis, Basal Cell Carcinoma, Melanoma |

---

## Dependencies
All dependencies are declared in `app/build.gradle`:
- CameraX 1.3.1
- TensorFlow Lite 2.14.0 + Support 0.4.4
- Firebase (BOM 32.7.2): Auth, Firestore, Storage
- Glide 4.16.0 (Image loading)
- Navigation Component 2.7.6
- Material Components 1.11.0
- DotsIndicator 5.0
