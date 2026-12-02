# EdgeIDS APK
### Native Android Edge Inference Benchmarking: SSL + Classifier + RL vs. Hybrid Deep Learning Models

[![Android OS](https://img.shields.io/badge/Android%20OS-API%2026%2B%20(4KB%20%26%2016KB%20Page%20Aligned)-green.svg)](#)
[![Inference Engine](https://img.shields.io/badge/Inference-ONNX%20Runtime%20Mobile%20%2F%20ARM%20NEON-orange.svg)](#)
[![Pre-Bundled Models](https://img.shields.io/badge/Model%20Zoo-144%20ONNX%20Weights%20(100%25%20Pre--Bundled)-blue.svg)](#)
[![Privacy First](https://img.shields.io/badge/Privacy-100%25%20On--Device%20Inference-purple.svg)](#)

[![DOWNLOAD APP-RELEASE.APK (597 MB)](https://img.shields.io/badge/DOWNLOAD_EDGEIDS_APK-597MB_Direct_Download-blue?style=for-the-badge&logo=android)](https://github.com/RiddyMazumder/EdgeIDS-Mobile-NIDS/releases/download/v1.1.0/app-release.apk)

---

## 1. Overview

**EdgeIDS APK** is an on-device empirical inference benchmarking harness for COTS Android smartphones. It measures real-time forward pass latency, memory footprint, and throughput of machine learning and deep learning network intrusion detection models running natively on Android hardware via ONNX Runtime Mobile with ARM NEON / XNNPACK acceleration.

The benchmarking framework specifically compares two major model architecture paradigms on edge Android smartphones:
1. **Self-Supervised Learning (SSL) + Classifier + Reinforcement Learning (RL) Pipeline**: Ultra-lightweight models optimized for low latency (< 1 ms forward pass) and micro memory footprint (< 1 MB RAM).
2. **Hybrid Deep Learning Architectures**: High-capacity multi-branch networks (Global Autoencoder + 1D-CNN + CBAM Attention, CNN-BLSTM-GRU, TCN-LSTM, Transformer-GAN-AE).

> **100% Pre-Bundled Model Assets**: Installing `app-release.apk` provides **144 pre-bundled INT8 and FP16 ONNX model weights** directly inside the APK assets directory (`assets/models/`). No manual model downloads, external storage dependencies, or internet connectivity required.

---

## 2. On-Device Benchmarking Architecture

```text
┌────────────────────────────────────────────────────────────────────────┐
│                      Android Smartphone (EdgeIDS APK)                  │
│                                                                        │
│  ┌──────────────────────────────────────────────────────────────────┐  │
│  │           Pre-Bundled Asset Model Zoo (144 ONNX Models)          │  │
│  │    (SSL+Classifier+RL vs Heavy Hybrid across 4 Datasets)         │  │
│  └────────────────────────────────┬─────────────────────────────────┘  │
│                                   │                                    │
│  ┌────────────────────┐      ┌────▼─────────────────────────────────┐  │
│  │   ONNX Runtime     │      │     On-Device Benchmark Suite        │  │
│  │   JNI Engine       │◄────┤   Warmup & Repeated Execution Engine  │  │
│  │ (ARM NEON / XNN)   │      └──────────────────┬───────────────────┘  │
│  └─────────┬──────────┘                         │ Granular Timestamps  │
│            │ Forward Pass                       ▼                      │
│            │ Latency (ms)    ┌──────────────────────────────────────┐  │
│            └────────────────►│ Hardware Memory & CPU Profiler       │  │
│                              │ (Process RSS, Peak VmHWM, ORT Heap) │  │
│                              └──────────────────┬───────────────────┘  │
│                                                 │ Telemetry Records    │
│                                                 ▼                      │
│  ┌──────────────────────────────────────────────────────────────────┐  │
│  │            Empirical Telemetry & CSV Benchmark Exporter          │  │
│  │   (Min, Mean, Median, P90, P99, Max Latency in ms, IPS, RAM MB)  │  │
│  └──────────────────────────────────────────────────────────────────┘  │
└────────────────────────────────────────────────────────────────────────┘
```

---

## 3. Benchmarked Model Architectural Paradigms

| Model Architecture Family | Precision | Typical Latency (ms) | Memory Footprint (MB) | Empirical Edge Suitability |
| :--- | :---: | :---: | :---: | :--- |
| **SSL + 1D-CNN + DQN** | INT8 / FP16 | **0.32 ms - 0.65 ms** | **< 1.0 MB** | **Optimal for Real-Time On-Device Wire-Speed Detection** |
| **SSL + ANN + DQN** | INT8 / FP16 | **0.28 ms - 0.55 ms** | **< 0.8 MB** | **Optimal for Ultra-Low Power Wearables & Edge IOT** |
| **SSL + CatBoost + DQN** | INT8 / FP16 | **0.40 ms - 0.75 ms** | **< 1.2 MB** | **High Precision Tabular Feature Classification** |
| **Global AE + 1D-CNN + CBAM** | INT8 / FP16 | 1.42 ms - 2.85 ms | 15.1 MB - 29.8 MB | High Capacity Spatial/Channel Attention Detection |
| **Hybrid CNN-BLSTM-GRU + Attention** | INT8 / FP16 | 2.15 ms - 3.80 ms | 1.9 MB - 3.2 MB | Recurrent Temporal Sequence Flow Modeling |
| **HYBRID CNN-TCN-LSTM** | INT8 / FP16 | 3.71 ms - 5.20 ms | 2.2 MB - 4.2 MB | Temporal Convolutional Network Sequential Ingestion |
| **Transformer-GAN-AE** | INT8 / FP16 | 1.65 ms - 3.90 ms | 3.9 MB - 6.0 MB | Generative Adversarial Zero-Day Anomaly Detection |

---

## 4. Pre-Bundled Dataset Coverage (144 ONNX Weights)

The APK assets directory contains 36 model variants across 4 cyber-attack datasets (144 total models):

| Dataset | Feature Dim | Target Cyber Attack Sub-Types | Bundled Models |
| :--- | :---: | :--- | :---: |
| **CIC IIoT dataset 2023** | 17 | Heavy Hybrid (Global AE+CNN+CBAM, BiLSTM, TCN-LSTM) & SSL Models | 36 models |
| **CIC IIoT dataset 2025** | 54 | Volumetric DoS/DDoS, MITM, Malware Botnets, Zero-Day Folds | 36 models |
| **RT_IOT2022** | 81 | SYN Hping, ARP Poisoning, Slowloris, NMAP Scans, SSH Brute-Force | 36 models |
| **Edge-IIoTset** | 38 | MQTT Exploits, Ransomware, Vulnerability Scans, SQLi, XSS | 36 models |
| **Total Pre-Bundled Zoo** | — | **All 4 Benchmark Datasets Pre-Loaded in APK Assets** | **144 Models** |

---

## 5. Automated On-Device Latency Benchmarking

EdgeIDS APK includes a native benchmarking harness (`BenchmarkSuite.kt`) executed directly on the Android phone:

* **Nanosecond Precision Timestamps**: Captures Min, Mean, Median, P90, P99, and Max forward pass latency in milliseconds (ms) using system nanosecond timers (`System.nanoTime()`).
* **Isolated Hardware Profiler**: Captures Process RSS, **Peak RAM (`VmHWM`)**, Native Heap (ONNX Runtime C++ Allocator), and Dalvik PSS in megabytes (MB) per model execution.
* **Inferences Per Second (IPS)**: Measures raw model throughput on ARM CPU cores.
* **Granular CSV Export**: Saves formatted benchmark reports directly to Android storage (`/sdcard/Android/data/com.research.edgeids/files/`).

---

## 6. Direct Mobile Download & Installation

### Direct Mobile Download Buttons:

[![DOWNLOAD APP-RELEASE.APK (597 MB)](https://img.shields.io/badge/DOWNLOAD_EDGEIDS_APK-597MB_Direct_Download-blue?style=for-the-badge&logo=android)](https://github.com/RiddyMazumder/EdgeIDS-Mobile-NIDS/releases/download/v1.1.0/app-release.apk)
[![VIEW GITHUB RELEASES](https://img.shields.io/badge/VIEW_GITHUB_RELEASES-v1.1.0-green?style=for-the-badge&logo=github)](https://github.com/RiddyMazumder/EdgeIDS-Mobile-NIDS/releases/tag/v1.1.0)

### Step-by-Step Installation:
1. Tap the **DOWNLOAD EDGEIDS APK** button above on your Android smartphone.
2. Open the downloaded `app-release.apk` file from your phone's **Downloads** folder.
3. Tap **Install** (allow "Install from Unknown Sources" if prompted).
4. Open **EdgeIDS** on your phone and tap **RUN BENCHMARK** to benchmark all 144 pre-bundled models natively on your device!

---

## 7. Building from Source

To build the release APK directly using Gradle CLI:

```powershell
# Set Java Home to Android Studio JBR
$env:JAVA_HOME="C:\Program Files\Android\Android Studio\jbr"
$env:PATH="$env:JAVA_HOME\bin;$env:PATH"

# Build Production Release APK
cd AndroidEdgeIDS
.\gradlew.bat assembleRelease
```

The compiled APK is generated at:
`AndroidEdgeIDS/app/build/outputs/apk/release/app-release.apk`

---

## 8. Repository Structure

```text
EdgeIDS-Mobile-NIDS/
├── apk/
│   └── README.md                  # Direct APK download link & file notice
├── AndroidEdgeIDS/                # Main Android Studio Project (API 26-35+)
│   ├── app/
│   │   ├── src/main/assets/models # 144 Pre-Bundled ONNX Model Weights (INT8 & FP16)
│   │   ├── src/main/java/         # ONNX JNI Engine, Benchmark Suite, Hardware Profiler
│   │   ├── src/main/res/          # Material Design Dark UI & Vector Drawables
│   │   └── build.gradle.kts       # Dependencies & ONNX Runtime Packaging
│   └── deploy_and_run.bat         # Automated Gradle build & ADB install script
├── models_inventory.json          # ONNX model catalog & dataset dimensions
└── README.md                      # Project technical documentation
```
