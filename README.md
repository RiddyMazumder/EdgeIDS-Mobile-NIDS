# EdgeIDS: On-Device Mobile Network Intrusion Detection System (NIDS)

[![Android OS](https://img.shields.io/badge/Android%20OS-API%2026%2B%20(4KB%20%26%2016KB%20Page%20Aligned)-green.svg)](#)
[![Inference Engine](https://img.shields.io/badge/Inference-ONNX%20Runtime%20Mobile%20%2F%20ARM%20NEON-orange.svg)](#)
[![Zero Setup](https://img.shields.io/badge/Setup-100%25%20Pre--Bundled%20Models%20(Zero%20Manual%20Download)-blue.svg)](#)
[![Privacy First](https://img.shields.io/badge/Privacy-100%25%20On--Device%20(No%20Cloud%20Dependency)-purple.svg)](#)

[![DOWNLOAD APP-RELEASE.APK (597 MB)](https://img.shields.io/badge/DOWNLOAD_EDGEIDS_APK-597MB_Direct_Download-blue?style=for-the-badge&logo=android)](https://github.com/RiddyMazumder/EdgeIDS-Mobile-NIDS/releases/download/v1.0.0/app-release.apk)

---

## 1. Overview

EdgeIDS is a production-grade, privacy-preserving Network Intrusion Detection System (NIDS) designed for COTS Android smartphones. It captures raw L3/L4 network packets in real-time via an unrooted VpnService TUN interface, extracts tabular flow features, and executes localized machine learning and deep neural network models via ONNX Runtime Mobile with ARM NEON acceleration.

> Zero-Configuration Install: When you install app-release.apk, all 144 Android-optimized INT8 and FP16 ONNX model weights across 4 major cyber-attack datasets are pre-bundled directly inside the APK assets. Users do NOT need to manually download model archives, extract files, or move folders.

---

## 2. System Architecture

```text
[Wi-Fi Network / Attacker Laptop]
               │
               ▼
┌──────────────────────────────────────────────────────────────────────┐
│                      Android Smartphone (EdgeIDS APK)                │
│                                                                      │
│  ┌────────────────────────────────────────────────────────────────┐  │
│  │                Pre-Bundled Asset Models Zoo                    │  │
│  │     (144 INT8 & FP16 ONNX Models Across 4 Datasets)            │  │
│  └───────────────────────────────┬────────────────────────────────┘  │
│                                  ▼                                   │
│  ┌───────────────────┐      ┌─────────────────────────────────────┐  │
│  │  ONNX Runtime     │      │     Android VpnService (TUN fd)     │  │
│  │  JNI Engine       │◄────┤   No-Root Packet Capture & Parser   │  │
│  │  (ARM NEON / XNN) │      └──────────────────┬──────────────────┘  │
│  └─────────┬─────────┘                         │ Raw IP Flows        │
│            │ Class + Prob                      ▼                     │
│            │ + Latency (ms)     ┌─────────────────────────────────────┐  │
│            └───────────────────►│ 5-Tuple Real-Time Flow Aggregator │  │
│                                 └──────────────────┬──────────────────┘  │
│                                                    │ Live Metrics        │
│                                                    ▼                     │
│  ┌────────────────────────────────────────────────────────────────┐  │
│  │          Live SOC Dark-Mode Material Dashboard                 │  │
│  │    (Real-Time Traffic Charts, Alert Feed, Hardware Telemetry)  │  │
│  └────────────────────────────────────────────────────────────────┘  │
└──────────────────────────────────────────────────────────────────────┘
```

---

## 3. Direct Mobile Installation & Download Links

### Direct Mobile Download Buttons:

[![DOWNLOAD APP-RELEASE.APK (597 MB)](https://img.shields.io/badge/DOWNLOAD_EDGEIDS_APK-597MB_Direct_Download-blue?style=for-the-badge&logo=android)](https://github.com/RiddyMazumder/EdgeIDS-Mobile-NIDS/releases/download/v1.0.0/app-release.apk)
[![VIEW GITHUB RELEASES](https://img.shields.io/badge/VIEW_GITHUB_RELEASES-v1.0.0-green?style=for-the-badge&logo=github)](https://github.com/RiddyMazumder/EdgeIDS-Mobile-NIDS/releases/tag/v1.0.0)

### Step-by-Step Installation:
1. Tap the **DOWNLOAD EDGEIDS APK** button above on your Android phone's browser (Chrome, Edge, Firefox).
2. Open the downloaded `app-release.apk` file from your phone's **Downloads** folder.
3. Tap **Install** (allow "Install from Unknown Sources" if prompted by your browser).
4. Open EdgeIDS on your phone and tap **Toggle Monitoring** — all 144 pre-loaded models are active and ready instantly!

---

## 4. Pre-Bundled Model Zoo (144 ONNX Weights)

The APK includes full model weights for 4 benchmark intrusion detection datasets across INT8 and FP16 precisions:

| Dataset | Feature Dim | Target Cyber Attack Sub-Types | Bundled Models |
| :--- | :---: | :--- | :---: |
| CIC IIoT dataset 2023 | 17 | Heavy Hybrid (Global AE+CNN+CBAM, BiLSTM, TCN-LSTM) & SSL Models | 36 models |
| CIC IIoT dataset 2025 | 54 | Volumetric DoS/DDoS, MITM, Malware Botnets, Zero-Day Folds | 36 models |
| RT_IOT2022 | 81 | SYN Hping, ARP Poisoning, Slowloris, NMAP Scans, SSH Brute-Force | 36 models |
| Edge-IIoTset | 38 | MQTT Exploits, Ransomware, Vulnerability Scans, SQLi, XSS | 36 models |
| Total Pre-Bundled Zoo | — | All 4 Benchmark Datasets Pre-Loaded in APK Assets | 144 Models |

---

## 5. Live Wi-Fi Attack Testing (Laptop to Phone)

Test EdgeIDS in real-time by generating attacks from a laptop connected to the same Wi-Fi router as your phone:

```bash
# 1. Clone the repository on your laptop:
git clone https://github.com/RiddyMazumder/EdgeIDS-Mobile-NIDS.git
cd EdgeIDS-Mobile-NIDS

# 2. Launch live attack generator against target phone's Wi-Fi IP:
python live_wifi_attack_generator.py --target <PHONE_WIFI_IP> --attack all
```

### Supported Live Attack Types
* portscan: Rapid TCP SYN and port sweep.
* udp: High-volume UDP flood packet stream.
* http: HTTP Flood / Slowloris application DoS.
* sqli: Web application SQL injection and XSS probe strings.

---

## 6. Developer & ADB Command Reference

For developers building from source and deploying via ADB:

```cmd
# 1. Connect target phone via Wireless ADB
python connect_xiaomi_wireless.py --connect <PHONE_IP>:<PORT>

# 2. Build, Align, Install, and Launch Release APK
cd AndroidEdgeIDS
deploy_and_run.bat

# 3. Optional: Push custom models directory to phone
.\push_all_96_models.ps1 -SourceDir ".\models"
```

---

## 7. Project Structure

```
native test on devices/
├── apk/
│   └── README.md                  # Direct APK download link & file location notice
├── AndroidEdgeIDS/                # Main Android Studio Project (API 26-35+)
│   ├── app/
│   │   ├── src/main/assets/models # 144 Pre-Bundled ONNX Model Weights (INT8 & FP16)
│   │   ├── src/main/java/         # VPN Service, Flow Extractor, ONNX JNI, UI
│   │   ├── src/main/res/          # Material Design SOC Dark Layouts
│   │   └── build.gradle.kts       # Dependencies & ONNX Runtime Packaging
│   ├── deploy_and_run.bat         # Automated Gradle build & ADB install script
│   └── push_all_96_models.ps1     # Portable ADB model transfer script
├── connect_xiaomi_wireless.py     # Wireless ADB connection & hardware verifier
├── live_wifi_attack_generator.py # Laptop-to-phone live attack simulation tool
├── models_inventory.json          # ONNX model catalog & dataset dimensions
└── README.md                      # Project documentation
```
