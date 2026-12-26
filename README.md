# First Cure 🩺
> **AI-Powered Multi-Agent Skin Cancer Detection & Clinical Triage System**

First Cure is an **offline-first**, privacy-centric Android application that combines edge-based AI computer vision with a clinical decision-tree engine to detect, triage, and provide actionable next steps for skin lesions.

[![Android Studio](https://img.shields.io/badge/Android%20Studio-2026.1+-brightgreen.svg)](https://developer.android.com/studio)
[![Kotlin](https://img.shields.io/badge/Kotlin-1.9.10-blue.svg)](https://kotlinlang.org/)
[![TensorFlow Lite](https://img.shields.io/badge/TensorFlow%20Lite-2.14.0-orange.svg)](https://www.tensorflow.org/lite)
[![Firebase](https://img.shields.io/badge/Firebase-Firestore%20%2B%20Storage-yellow.svg)](https://firebase.google.com/)
[![License](https://img.shields.io/badge/License-MIT-green.svg)](LICENSE)

---

## 🌟 Key Highlights

- **🔒 100% Offline Core Capabilities**: All computer vision and symptom assessments run on-device. Zero network requests required for analysis.
- **🤖 Multi-Agent Orchestration**: Four cooperative agents manage image validation, neural inference, clinical interviewing, and risk tiering.
- **🛡️ Escalate-Only Triage Protocol**: High-risk clinical red flags will *never* be overridden or diluted by a low-confidence or false-benign machine learning output.
- **☁️ Opt-In Hybrid Doctor Sync**: Medical reports remain private on-device unless the user explicitly chooses to upload them for remote dermatologist review.

---

## 🏗️ System Architecture & Multi-Agent Workflow

First Cure replaces traditional single-pass classification with an intelligent pipeline:

```mermaid
flowchart TD
    A[📷 Camera / Gallery Input] --> B[🔍 Image Quality Agent]
    B -->|Fails Quality Check| C[⚠️ Recapture Prompt]
    B -->|Passes Quality Check| D[🔬 Skin Classifier Agent]
    D --> E[📊 On-Device Prediction & Confidence]
    E --> F[📱 Results Screen]
    F <-->|Optional Interview| G[📝 Symptom Interview Agent]
    E --> H[🧠 Triage Agent]
    G --> H
    H --> I[🎯 Risk Tier & Actionable Recommendations]
    I -->|User Opt-In| J[☁️ Hybrid Sync Layer - Firebase]
```

### The 4 Specialized Agents:

1. **🔍 Image Quality Agent**: Validates blurriness (Laplacian Variance), brightness, and skin tone coverage before inference to prevent garbage-in/garbage-out scenarios.
2. **🔬 Skin Classifier Agent**: Runs an optimized MobileNet-based TensorFlow Lite model locally, classifying lesions into **7 categories** (*Melanoma, Basal Cell Carcinoma, Actinic Keratosis, Benign Keratosis, Dermatofibroma, Melanocytic Nevi, Vascular Lesion*).
3. **📝 Symptom Interview Agent**: Executes a dynamic, rule-based branching decision tree based on the clinical **ABCDE criteria** (Asymmetry, Border, Color, Diameter, Evolving) plus secondary symptoms (bleeding, pain, itch, family history).
4. **🧠 Triage Agent**: Combines ML outputs and symptom red flags into a **4-tier risk classification matrix** (🟢 *Monitor*, 🟡 *Routine*, 🟠 *Urgent*, 🔴 *Emergency*).

---

## 📁 Project Structure

```text
app/src/main/
├── java/com/firstcure/app/
│   ├── ml/                       # Machine Learning Agents & Extensions
│   │   ├── SkinCancerClassifier.kt   # TFLite Model Execution
│   │   ├── ImageQualityAgent.kt      # Image Quality Validation Engine
│   │   └── DetectionResult.kt        # Unified ML Output Data Model
│   ├── symptoms/                 # Clinical Knowledge Graph
│   │   ├── SymptomTree.kt            # ABCDE Clinical Decision Tree Nodes
│   │   └── SymptomInterviewEngine.kt # Branching Question Navigator
│   ├── triage/                   # Risk Assessment Engine
│   │   └── TriageAgent.kt            # Escalate-Only Risk Scoring Logic
│   ├── sync/                     # Cloud Sync Layer
│   │   └── SyncManager.kt            # Secure Firebase Storage/Firestore Sync
│   └── ui/                       # Modern View Binding Android UI
│       ├── scan/                 # CameraX Capture & Image Preview
│       ├── result/               # Comprehensive Diagnosis & Risk Report
│       ├── symptoms/             # Interactive Interview UI
│       └── history/              # Local Storage History & Sync Badges
├── assets/
│   └── skin_cancer_model.tflite  # Edge AI TFLite Model (~42MB)
├── firestore.rules               # Granular Role-Based Data Security
└── storage.rules                 # Upload Constraints & Size Caps
```

---

## 🚀 Getting Started

### Prerequisites
- **Android Studio**: `2024.1+` (Ladybug / Jellyfish or newer)
- **JDK**: `Java 21` (Configured in Gradle settings)
- **Minimum SDK**: `API 24` (Android 7.0+)
- **Target SDK**: `API 34` (Android 14)

### Setup Steps

1. **Clone the Repository**
   ```bash
   git clone https://github.com/your-username/FirstCure-Android.git
   cd FirstCure-Android
   ```

2. **Configure JDK Version in Android Studio**
   - Go to **Settings/Preferences → Build, Execution, Deployment → Build Tools → Gradle**
   - Set **Gradle JDK** to `jbr-21` (Java 21).

3. **Firebase Setup (Optional)**
   - To enable the "Share with Doctor" feature, place your `google-services.json` inside the `app/` directory.
   - Deploy Firestore and Storage security rules:
     ```bash
     firebase deploy --only firestore,storage
     ```

4. **Build and Run**
   - Sync the project with Gradle files.
   - Select an emulator or connected device and click **Run ▶**.

---

## ⚙️ ML & Quality Pipeline Technical Specs

| Feature | Specification |
|---|---|
| **Model Type** | MobileNet Architecture quantized for Edge Devices |
| **Model File** | `app/src/main/assets/skin_cancer_model.tflite` |
| **Input Dimensions** | `224 x 224 x 3` (RGB) |
| **Normalization** | Pixel scaling `[-1, 1]` |
| **Inference Time** | `< 40ms` on modern mid-range devices |
| **Cancerous Output Classes** | *Actinic Keratosis, Basal Cell Carcinoma, Melanoma* |
| **Non-Cancerous Classes** | *Benign Keratosis, Dermatofibroma, Melanocytic Nevi, Vascular Lesion* |

---

## 🔒 Security & Privacy

- **On-Device Storage**: Scan records are stored locally using encrypted `SharedPreferences` JSON structures.
- **Granular Access Control**: Firestore security rules (`firestore.rules`) enforce strict boundaries: patients can **only read/write their own cases**, while doctors (verified via Firebase Auth custom claims) are restricted to review queues.
- **Data Minimization**: Photo uploads are capped at `10MB` and restricted strictly to image mime types (`storage.rules`).

---

## 🛠️ Built With

- [Kotlin](https://kotlinlang.org/) - Primary programming language.
- [CameraX](https://developer.android.com/training/camerax) - Robust camera integration and preview capture.
- [TensorFlow Lite](https://www.tensorflow.org/lite) - On-device AI inference engine.
- [Firebase Android SDK](https://firebase.google.com/docs/android/setup) - Authentication, Cloud Firestore, and Firebase Storage.
- [Glide](https://github.com/bumptech/glide) - Fast and efficient image loading.
- [Material Components for Android](https://github.com/material-components/material-components-android) - Material Design 3 UI components.

---

## 📄 License

This project is licensed under the MIT License - see the [LICENSE](LICENSE) file for details.

> ⚠️ **Medical Disclaimer**: First Cure is designed as an AI decision-support and risk-triage tool. It is NOT a substitute for professional medical advice, diagnosis, or treatment. Always consult a qualified dermatologist for skin health concerns.
