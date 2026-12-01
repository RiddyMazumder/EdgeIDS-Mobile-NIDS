# 🛡️ EdgeIDS: On-Device Mobile Network Intrusion Detection System

[![Android Compatibility](https://img.shields.io/badge/Android%20OS-API%2026%2B%20(4KB%20%26%2016KB%20Page%20Aligned)-brightgreen.svg)](#)
[![Inference Engine](https://img.shields.io/badge/Inference-ONNX%20Runtime%20Mobile%20%2F%20ARM%20NEON-orange.svg)](#)
[![Security & Privacy](https://img.shields.io/badge/Privacy-100%25%20On--Device%20(Zero%20Cloud%20Dependency)-blue.svg)](#)

---

## 📌 Overview

**EdgeIDS** is a production-grade, privacy-focused, on-device **Network Intrusion Detection System (NIDS)** designed for Android smartphones. It captures live L3/L4 network packets in real-time via a non-rooted `VpnService`, extracts tabular flow features, and executes machine learning & deep neural network models locally using **ONNX Runtime Mobile with ARM NEON acceleration**.

### ✨ Key Features
* **Zero-Root Packet Capture**: TUN-based `VpnService` interface to process incoming and outgoing network traffic without root privileges.
* **Real-Time Feature Extraction**: Extracts 17, 38, 54, and 81 network flow features dynamically on-device.
* **ONNX Mobile Engine**: JNI-backed execution supporting **INT8 and FP16** models via XNNPACK / ARM NEON.
* **Android 15+ 16 KB Page Alignment**: Fully compliant with Android 15+ 16 KB memory page size requirements.
* **Universal Hardware Profiling**: Live telemetry measuring model latency, CPU utilization, and peak RAM (`VmHWM`).

---

## 📲 Option 1: Direct Install on Any Android Phone (No PC Required)

You can download and run EdgeIDS directly on any Android smartphone without a computer:

### 1️⃣ Download & Install the APK
1. Go to the **[Releases](https://github.com/RiddyMazumder/EdgeIDS-Mobile-NIDS/releases)** section of this GitHub repository (or download `app-release.apk`).
2. Open the downloaded `.apk` file on your Android device.
3. Tap **Install** *(if prompted, allow "Install from Unknown Sources" in your browser settings)*.

### 2️⃣ Download Model Weights to Your Phone
1. Download the ONNX model files (or `models.zip`) from the **Releases** page or GitHub repository.
2. Open your phone's **Files / File Manager** app.
3. Copy or extract the `.onnx` model files into any of the following directories:
   * **`Download/models/`**
   * **`Android/data/com.research.edgeids/files/models/`**
4. Open the **EdgeIDS** app on your phone — it will automatically discover and benchmark all loaded `.onnx` models!

---

## 💻 Option 2: Automated PC & ADB Deployment

For developers building from source and deploying via ADB:

### 1️⃣ Connect Your Device (Wireless or USB ADB)
Connect your phone via USB debugging or Wireless ADB:
```bash
python connect_xiaomi_wireless.py --connect <PHONE_IP>:<PORT>
```

### 2️⃣ Build and Deploy APK to Phone
```cmd
cd AndroidEdgeIDS
deploy_and_run.bat
```

### 3️⃣ Push ONNX Model Weights via ADB
```powershell
.\AndroidEdgeIDS\push_all_96_models.ps1 -SourceDir "C:\path\to\your\onnx_models"
```

---

## 📁 Repository Structure

```
native test on devices/
├── AndroidEdgeIDS/                # Android Studio Project (Kotlin, JNI, Material UI)
│   ├── app/                       # Android App Module
│   │   ├── src/main/java/         # Packet Capture VPN, Feature Extractor, ONNX Engine, Dashboard
│   │   ├── src/main/res/          # Material Layouts & UI Theme
│   │   └── build.gradle.kts       # Dependencies & ONNX Runtime Native Packaging
│   ├── deploy_and_run.bat         # Automated build, install, & launch script
│   └── push_all_96_models.ps1     # Portable ADB model deployment script
├── connect_xiaomi_wireless.py     # Wireless ADB connection & phone hardware inspector
├── models_inventory.json          # ONNX model catalog & feature metadata
├── .gitignore                     # Git build & environment exclusions
└── README.md                      # Project documentation
```

---

## 🛠️ Requirements & Compatibility

* **Target OS**: Android 8.0+ (API Level 26 to API Level 35+)
* **Supported Silicon**: Qualcomm Snapdragon, MediaTek Dimensity, Samsung Exynos, Google Tensor
* **Build Environment**: Android Studio Ladybug / Jellyfish (JDK 17+, Gradle 8.5+)
