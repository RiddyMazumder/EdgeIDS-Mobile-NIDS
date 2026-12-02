# EdgeIDS: On-Device Mobile Network Intrusion Detection System (NIDS)

[![Android OS](https://img.shields.io/badge/Android%20OS-API%2026%2B%20(4KB%20%26%2016KB%20Page%20Aligned)-green.svg)](#)
[![Inference Engine](https://img.shields.io/badge/Inference-ONNX%20Runtime%20Mobile%20%2F%20ARM%20NEON-orange.svg)](#)
[![Pre-Bundled Models](https://img.shields.io/badge/Model%20Zoo-144%20ONNX%20Weights%20(100%25%20Pre--Bundled)-blue.svg)](#)
[![Privacy First](https://img.shields.io/badge/Privacy-100%25%20On--Device%20Inference-purple.svg)](#)

[![DOWNLOAD APP-RELEASE.APK (597 MB)](https://img.shields.io/badge/DOWNLOAD_EDGEIDS_APK-597MB_Direct_Download-blue?style=for-the-badge&logo=android)](https://github.com/RiddyMazumder/EdgeIDS-Mobile-NIDS/releases/download/v1.1.0/app-release.apk)

---

## 1. Overview

EdgeIDS is a production-grade, privacy-preserving Network Intrusion Detection System (NIDS) designed for COTS Android smartphones. It captures raw L3/L4 network packets in real-time via an unrooted `VpnService` TUN interface, extracts 5-tuple tabular flow features, and executes localized machine learning and deep neural network models via ONNX Runtime Mobile with ARM NEON / XNNPACK acceleration.

> **Zero-Configuration Deployment**: When you install `app-release.apk`, all **144 Android-optimized INT8 and FP16 ONNX model weights** across 4 major cyber-attack datasets are pre-bundled directly inside the APK assets directory (`assets/models/`). Users do NOT need external file downloads or manual model transfers.

---

## 2. System Architecture

```text
┌────────────────────────────────────────────────────────────────────────┐
│                      Android Smartphone (EdgeIDS APK)                  │
│                                                                        │
│  ┌──────────────────────────────────────────────────────────────────┐  │
│  │               Pre-Bundled Asset Model Zoo (144 ONNX)             │  │
│  │       (144 INT8 & FP16 Models Across 4 Benchmark Datasets)       │  │
│  └────────────────────────────────┬─────────────────────────────────┘  │
│                                   │                                    │
│  ┌────────────────────┐      ┌────▼─────────────────────────────────┐  │
│  │   ONNX Runtime     │      │     Android VpnService (TUN fd)      │  │
│  │   JNI Engine       │◄────┤   No-Root Packet Capture & Parser    │  │
│  │ (ARM NEON / XNN)   │      └──────────────────┬───────────────────┘  │
│  └─────────┬──────────┘                         │ Raw IP Flows         │
│            │ Class + Prob                       ▼                      │
│            │ + Latency (ms)      ┌────────────────────────────────────┐  │
│            └────────────────────►│ 5-Tuple Real-Time Flow Aggregator│  │
│                                  └──────────────────┬─────────────────┘  │
│                                                     │ Live Metrics       │
│                                                     ▼                    │
│  ┌──────────────────────────────────────────────────────────────────┐  │
│  │                On-Device Telemetry & Benchmark Suite             │  │
│  │  (Nanosecond Latency, Peak RAM, IPS Throughput & CSV Exporter)   │  │
│  └──────────────────────────────────────────────────────────────────┘  │
└────────────────────────────────────────────────────────────────────────┘
```

---

## 3. Pre-Bundled Model Zoo (144 ONNX Weights)

The APK includes full model weights for 4 benchmark intrusion detection datasets across INT8 and FP16 precisions:

| Dataset | Feature Dim | Target Cyber Attack Sub-Types | Bundled Models |
| :--- | :---: | :--- | :---: |
| **CIC IIoT dataset 2023** | 17 | Heavy Hybrid (Global AE+CNN+CBAM, BiLSTM, TCN-LSTM) & SSL Models | 36 models |
| **CIC IIoT dataset 2025** | 54 | Volumetric DoS/DDoS, MITM, Malware Botnets, Zero-Day Folds | 36 models |
| **RT_IOT2022** | 81 | SYN Hping, ARP Poisoning, Slowloris, NMAP Scans, SSH Brute-Force | 36 models |
| **Edge-IIoTset** | 38 | MQTT Exploits, Ransomware, Vulnerability Scans, SQLi, XSS | 36 models |
| **Total Pre-Bundled Zoo** | — | **All 4 Benchmark Datasets Pre-Loaded in APK Assets** | **144 Models** |

---

## 4. On-Device Benchmark & Telemetry Suite

EdgeIDS includes an automated on-device benchmarking suite (`BenchmarkSuite.kt`) that iterates through all 144 model weights in assets one by one natively on your Android device:

* **Nanosecond Precision Benchmarking**: Measures Min, Mean, Median, P90, P99, and Max forward pass latency in milliseconds (ms).
* **Hardware Memory Profiling**: Measures Process RSS, **Peak RAM (`VmHWM`)**, Native Heap (ORT), and Dalvik PSS in megabytes (MB).
* **Throughput Measurement**: Evaluates Inferences Per Second (IPS).
* **CSV Telemetry Logging**: Exports comprehensive benchmark reports directly to on-device storage.

---

## 5. Direct Mobile Installation & Download Links

### Direct Mobile Download Buttons:

[![DOWNLOAD APP-RELEASE.APK (597 MB)](https://img.shields.io/badge/DOWNLOAD_EDGEIDS_APK-597MB_Direct_Download-blue?style=for-the-badge&logo=android)](https://github.com/RiddyMazumder/EdgeIDS-Mobile-NIDS/releases/download/v1.1.0/app-release.apk)
[![VIEW GITHUB RELEASES](https://img.shields.io/badge/VIEW_GITHUB_RELEASES-v1.1.0-green?style=for-the-badge&logo=github)](https://github.com/RiddyMazumder/EdgeIDS-Mobile-NIDS/releases/tag/v1.1.0)

### Step-by-Step Installation:
1. Tap the **DOWNLOAD EDGEIDS APK** button above on your Android phone's browser (Chrome, Edge, Firefox).
2. Open the downloaded `app-release.apk` file from your phone's **Downloads** folder.
3. Tap **Install** (allow "Install from Unknown Sources" if prompted by your browser).
4. Open EdgeIDS on your phone and tap **Start Live VPN** — all 144 pre-loaded models are active and ready instantly!

---

## 6. Building from Source

To build the release APK directly using Android Studio or Gradle CLI:

```powershell
# Set Java Home to Android Studio JBR
$env:JAVA_HOME="C:\Program Files\Android\Android Studio\jbr"
$env:PATH="$env:JAVA_HOME\bin;$env:PATH"

# Build Production Release APK
cd AndroidEdgeIDS
.\gradlew.bat assembleRelease
```

The compiled APK will be located at:
`AndroidEdgeIDS/app/build/outputs/apk/release/app-release.apk`

---

## 7. Project Structure

```text
EdgeIDS-Mobile-NIDS/
├── apk/
│   └── README.md                  # Direct APK download link & file location notice
├── AndroidEdgeIDS/                # Main Android Studio Project (API 26-35+)
│   ├── app/
│   │   ├── src/main/assets/models # 144 Pre-Bundled ONNX Model Weights (INT8 & FP16)
│   │   ├── src/main/java/         # VPN Service, Flow Extractor, ONNX JNI, Benchmark Suite
│   │   ├── src/main/res/          # Material Design Dark Layouts & Vector Icons
│   │   └── build.gradle.kts       # Dependencies & ONNX Runtime Packaging
│   └── deploy_and_run.bat         # Automated Gradle build & ADB install script
├── models_inventory.json          # ONNX model catalog & dataset dimensions
└── README.md                      # Project technical documentation
```
