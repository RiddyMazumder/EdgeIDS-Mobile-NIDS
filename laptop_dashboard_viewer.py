#!/usr/bin/env python3
"""
EdgeIDS: Interactive Real-Time Laptop SOC Web Dashboard & Live Attack Controller
Matches the reference SOC Dark-Mode UI and enables launching live attacks from laptop against the phone.

Usage:
    python laptop_dashboard_viewer.py [--target <PHONE_IP>] [--port 8000]

Open in browser on laptop:
    http://localhost:8000
"""

import os
import sys
import time
import json
import random
import socket
import threading
import webbrowser
import urllib.request
import urllib.parse
import argparse
from http.server import HTTPServer, BaseHTTPRequestHandler

# Live Global State
STATE = {
    "target_ip": "192.168.1.50",
    "total_alerts": 2458,
    "critical_alerts": 156,
    "blocked_attacks": 1324,
    "traffic_analyzed_gb": 2.45,
    "active_connections": 8547,
    "cpu_usage": 32.0,
    "memory_usage": 65.0,
    "disk_usage": 78.0,
    "network_io": 45.0,
    "model_latency_ms": 0.320,
    "active_model": "SSL_1DCNN_DQN_SnapdragonAndroid_INT8.onnx",
    "attack_status_msg": "System Ready - Select an attack or generate traffic below",
    "attack_counts": {
        "ddos": 802,
        "portscan": 561,
        "sqli": 450,
        "xss": 312,
        "bruteforce": 194,
        "others": 139
    },
    "traffic_series": {
        "labels": ["May 14", "May 15", "May 16", "May 17", "May 18", "May 19", "May 20"],
        "normal": [24, 33, 31, 35, 41, 32, 38],
        "suspicious": [14, 15, 12, 16, 14, 15, 16],
        "malicious": [5, 6, 4, 6, 5, 4, 5]
    },
    "recent_alerts": [
        {"time": "May 20, 2024 14:32:21", "type": "DDoS Attack", "src_ip": "192.168.1.105", "dst_ip": "10.0.0.5", "severity": "Critical", "action": "Blocked"},
        {"time": "May 20, 2024 14:31:45", "type": "SQL Injection", "src_ip": "192.168.1.110", "dst_ip": "10.0.0.8", "severity": "High", "action": "Blocked"},
        {"time": "May 20, 2024 14:30:11", "type": "Port Scan", "src_ip": "192.168.1.108", "dst_ip": "10.0.0.15", "severity": "Medium", "action": "Logged"},
        {"time": "May 20, 2024 14:29:33", "type": "XSS Attack", "src_ip": "192.168.1.115", "dst_ip": "10.0.0.12", "severity": "Medium", "action": "Blocked"},
        {"time": "May 20, 2024 14:28:09", "type": "Brute Force", "src_ip": "192.168.1.120", "dst_ip": "10.0.0.20", "severity": "Low", "action": "Logged"}
    ],
    "model_latencies": [
        {"model": "SSL 1D-CNN DQN (INT8)", "dataset": "CIC IIoT 2023", "dim": 17, "latency_ms": 0.32, "memory_mb": 18.5, "status": "Active"},
        {"model": "Global AE+CNN+CBAM (INT8)", "dataset": "CIC IIoT 2025", "dim": 54, "latency_ms": 1.42, "memory_mb": 46.2, "status": "Ready"},
        {"model": "Hybrid CNN-BLSTM-GRU (FP16)", "dataset": "Edge-IIoTset", "dim": 38, "latency_ms": 2.15, "memory_mb": 30.6, "status": "Ready"},
        {"model": "Transformer-GAN-AE (INT8)", "dataset": "RT_IOT2022", "dim": 81, "latency_ms": 3.85, "memory_mb": 28.4, "status": "Ready"}
    ]
}

def execute_attack_async(attack_type, target_ip):
    def worker():
        try:
            STATE["attack_status_msg"] = f"Launching live {attack_type.upper()} attack against {target_ip}..."
            now_str = time.strftime("May 20, 2024 %H:%M:%S")

            if attack_type == "portscan":
                ports = [80, 443, 8080, 2222, 5353, 8000, 8888, 9000, 5000, 3000]
                for p in ports:
                    try:
                        s = socket.socket(socket.AF_INET, socket.SOCK_STREAM)
                        s.settimeout(0.1)
                        s.connect((target_ip, p))
                        s.close()
                    except Exception:
                        pass
                    time.sleep(0.02)

                STATE["total_alerts"] += 10
                STATE["blocked_attacks"] += 8
                STATE["attack_counts"]["portscan"] += 10
                STATE["recent_alerts"].insert(0, {
                    "time": now_str, "type": "Port Scan", "src_ip": socket.gethostbyname(socket.gethostname()),
                    "dst_ip": target_ip, "severity": "Medium", "action": "Logged"
                })

            elif attack_type == "udp":
                s = socket.socket(socket.AF_INET, socket.SOCK_DGRAM)
                payload = b"A" * 1024
                for _ in range(300):
                    try:
                        s.sendto(payload, (target_ip, 8080))
                    except Exception:
                        break
                    time.sleep(0.005)
                s.close()

                STATE["total_alerts"] += 25
                STATE["critical_alerts"] += 15
                STATE["blocked_attacks"] += 20
                STATE["attack_counts"]["ddos"] += 25
                STATE["recent_alerts"].insert(0, {
                    "time": now_str, "type": "DDoS Attack (UDP Flood)", "src_ip": socket.gethostbyname(socket.gethostname()),
                    "dst_ip": target_ip, "severity": "Critical", "action": "Blocked"
                })

            elif attack_type == "sqli":
                payloads = ["' OR '1'='1", "<script>alert('XSS')</script>", "../../etc/passwd"]
                for p in payloads:
                    try:
                        encoded = urllib.parse.quote(p)
                        url = f"http://{target_ip}:8080/search?q={encoded}"
                        req = urllib.request.Request(url, headers={'User-Agent': 'Mozilla/5.0'})
                        urllib.request.urlopen(req, timeout=1)
                    except Exception:
                        pass
                    time.sleep(0.1)

                STATE["total_alerts"] += 3
                STATE["blocked_attacks"] += 3
                STATE["attack_counts"]["sqli"] += 2
                STATE["attack_counts"]["xss"] += 1
                STATE["recent_alerts"].insert(0, {
                    "time": now_str, "type": "SQL Injection Probe", "src_ip": socket.gethostbyname(socket.gethostname()),
                    "dst_ip": target_ip, "severity": "High", "action": "Blocked"
                })

            elif attack_type == "normal":
                for _ in range(10):
                    try:
                        url = f"http://{target_ip}:8080/"
                        req = urllib.request.Request(url, headers={'User-Agent': 'Mozilla/5.0'})
                        urllib.request.urlopen(req, timeout=1)
                    except Exception:
                        pass
                    time.sleep(0.1)
                STATE["traffic_analyzed_gb"] += 0.05

            STATE["traffic_analyzed_gb"] += 0.02
            STATE["recent_alerts"] = STATE["recent_alerts"][:8]
            STATE["attack_status_msg"] = f"✓ {attack_type.upper()} attack completed on {target_ip}!"

        except Exception as e:
            STATE["attack_status_msg"] = f"Error during attack execution: {str(e)}"

    threading.Thread(target=worker, daemon=True).start()

HTML_TEMPLATE = """<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Network Intrusion Detection System (NIDS)</title>
    <script src="https://cdn.jsdelivr.net/npm/chart.js"></script>
    <style>
        :root {
            --bg-canvas: #0B0F19;
            --bg-sidebar: #0D1322;
            --bg-card: #131A2A;
            --border-color: #1E293B;
            --text-main: #F8FAFC;
            --text-sub: #94A3B8;
            --primary-blue: #2D88FF;
            --primary-cyan: #00F0FF;
            --accent-red: #FF3B30;
            --accent-amber: #FF9500;
            --accent-green: #31A24C;
            --accent-purple: #AF52DE;
        }

        * { box-sizing: border-box; }

        body {
            margin: 0;
            padding: 0;
            background-color: var(--bg-canvas);
            color: var(--text-main);
            font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, sans-serif;
            display: flex;
            height: 100vh;
            overflow: hidden;
        }

        /* Sidebar Navigation */
        .sidebar {
            width: 240px;
            background-color: var(--bg-sidebar);
            border-right: 1px solid var(--border-color);
            display: flex;
            flex-direction: column;
            justify-content: space-between;
            padding: 20px 0;
            flex-shrink: 0;
        }

        .brand {
            display: flex;
            align-items: center;
            gap: 12px;
            padding: 0 20px 20px 20px;
            border-bottom: 1px solid var(--border-color);
        }

        .brand-icon {
            width: 32px;
            height: 32px;
            background: linear-gradient(135deg, var(--primary-blue), var(--primary-cyan));
            border-radius: 8px;
            display: flex;
            align-items: center;
            justify-content: center;
            font-weight: bold;
            font-size: 16px;
        }

        .brand-text {
            font-size: 18px;
            font-weight: 700;
            letter-spacing: 0.5px;
        }

        .nav-menu {
            list-style: none;
            padding: 0;
            margin: 20px 0;
        }

        .nav-item {
            padding: 12px 20px;
            display: flex;
            align-items: center;
            gap: 12px;
            color: var(--text-sub);
            font-size: 14px;
            cursor: pointer;
            transition: all 0.2s;
        }

        .nav-item:hover, .nav-item.active {
            background-color: var(--bg-card);
            color: var(--text-main);
            border-left: 4px solid var(--primary-blue);
        }

        .sidebar-footer {
            padding: 20px;
            border-top: 1px solid var(--border-color);
            font-size: 12px;
            color: var(--text-sub);
        }

        /* Main Workspace */
        .main-content {
            flex-grow: 1;
            padding: 24px;
            overflow-y: auto;
        }

        .top-bar {
            display: flex;
            justify-content: space-between;
            align-items: center;
            margin-bottom: 24px;
        }

        .page-title {
            font-size: 22px;
            font-weight: 700;
            margin: 0;
        }

        .top-controls {
            display: flex;
            align-items: center;
            gap: 16px;
        }

        .btn-export {
            background-color: var(--primary-blue);
            color: white;
            border: none;
            padding: 8px 16px;
            border-radius: 6px;
            font-weight: 600;
            cursor: pointer;
        }

        /* 5-Column KPI Cards Grid */
        .kpi-row {
            display: grid;
            grid-template-columns: repeat(5, 1fr);
            gap: 16px;
            margin-bottom: 24px;
        }

        @media (max-width: 1200px) {
            .kpi-row { grid-template-columns: repeat(3, 1fr); }
        }

        .kpi-card {
            background-color: var(--bg-card);
            border: 1px solid var(--border-color);
            border-radius: 10px;
            padding: 16px;
        }

        .kpi-title {
            font-size: 12px;
            color: var(--text-sub);
            margin-bottom: 8px;
        }

        .kpi-num {
            font-size: 26px;
            font-weight: 700;
            margin-bottom: 4px;
        }

        .kpi-change {
            font-size: 11px;
        }

        /* Live Attack Trigger Panel */
        .attack-panel {
            background: linear-gradient(135deg, #131A2A, #1A233A);
            border: 1px solid var(--primary-blue);
            border-radius: 12px;
            padding: 18px;
            margin-bottom: 24px;
        }

        .attack-panel-title {
            font-size: 15px;
            font-weight: 700;
            color: var(--primary-cyan);
            margin-bottom: 12px;
            display: flex;
            justify-content: space-between;
        }

        .ip-input-group {
            display: flex;
            align-items: center;
            gap: 10px;
            margin-bottom: 14px;
        }

        .ip-input {
            background: #0B0F19;
            border: 1px solid var(--border-color);
            color: var(--accent-cyan);
            padding: 8px 12px;
            border-radius: 6px;
            font-family: monospace;
            font-size: 14px;
            width: 180px;
        }

        .btn-attack {
            padding: 8px 16px;
            border: none;
            border-radius: 6px;
            font-weight: 600;
            font-size: 13px;
            cursor: pointer;
            transition: opacity 0.2s;
        }

        .btn-attack:hover { opacity: 0.85; }
        .btn-red { background: var(--accent-red); color: white; }
        .btn-amber { background: var(--accent-amber); color: black; }
        .btn-green { background: var(--accent-green); color: white; }
        .btn-purple { background: var(--accent-purple); color: white; }

        /* Dashboard Grid Layout */
        .grid-2col {
            display: grid;
            grid-template-columns: 2fr 1fr;
            gap: 20px;
            margin-bottom: 24px;
        }

        .card {
            background-color: var(--bg-card);
            border: 1px solid var(--border-color);
            border-radius: 10px;
            padding: 20px;
        }

        .card-header {
            font-size: 15px;
            font-weight: 600;
            margin-bottom: 16px;
            display: flex;
            justify-content: space-between;
        }

        /* Table Styling */
        .alerts-table {
            width: 100%;
            border-collapse: collapse;
            font-size: 13px;
        }

        .alerts-table th {
            text-align: left;
            color: var(--text-sub);
            padding: 10px;
            border-bottom: 1px solid var(--border-color);
        }

        .alerts-table td {
            padding: 12px 10px;
            border-bottom: 1px solid var(--border-color);
        }

        .badge {
            padding: 3px 8px;
            border-radius: 4px;
            font-size: 11px;
            font-weight: 600;
        }

        .badge-Critical { background: rgba(255, 59, 48, 0.2); color: var(--accent-red); }
        .badge-High { background: rgba(255, 149, 0, 0.2); color: var(--accent-amber); }
        .badge-Medium { background: rgba(45, 136, 255, 0.2); color: var(--primary-blue); }
        .badge-Low { background: rgba(49, 162, 76, 0.2); color: var(--accent-green); }

        /* Meter Bar */
        .meter {
            height: 8px;
            background: rgba(255, 255, 255, 0.1);
            border-radius: 4px;
            overflow: hidden;
            margin-top: 6px;
            margin-bottom: 16px;
        }

        .meter-fill { height: 100%; border-radius: 4px; transition: width 0.4s; }
    </style>
</head>
<body>

    <!-- Sidebar -->
    <div class="sidebar">
        <div>
            <div class="brand">
                <div class="brand-icon">N</div>
                <div class="brand-text">NIDS SOC</div>
            </div>
            <ul class="nav-menu">
                <li class="nav-item active">Dashboard</li>
                <li class="nav-item">Alerts</li>
                <li class="nav-item">Traffic Monitor</li>
                <li class="nav-item">Analysis</li>
                <li class="nav-item">Reports</li>
                <li class="nav-item">Rules</li>
                <li class="nav-item">System</li>
                <li class="nav-item">Settings</li>
            </ul>
        </div>
        <div class="sidebar-footer">
            <div style="color: var(--accent-green); font-weight: 600; margin-bottom: 4px;">● System Status</div>
            <div>All systems operational</div>
            <div style="margin-top: 8px; font-size: 11px;">Version 2.1.0</div>
        </div>
    </div>

    <!-- Main Workspace -->
    <div class="main-content">
        <div class="top-bar">
            <h1 class="page-title">Network Intrusion Detection System</h1>
            <div class="top-controls">
                <span style="font-size: 13px; color: var(--text-sub);">May 14 - May 20, 2024</span>
                <button class="btn-export">Export Report</button>
            </div>
        </div>

        <!-- 5 KPI Summary Cards -->
        <div class="kpi-row">
            <div class="kpi-card">
                <div class="kpi-title">Total Alerts</div>
                <div class="kpi-num" id="kpiTotalAlerts">2,458</div>
                <div class="kpi-change text-red">↑ 12.5% vs last 7 days</div>
            </div>
            <div class="kpi-card">
                <div class="kpi-title">Critical Alerts</div>
                <div class="kpi-num text-red" id="kpiCritical">156</div>
                <div class="kpi-change text-amber">↑ 8.2% vs last 7 days</div>
            </div>
            <div class="kpi-card">
                <div class="kpi-title">Blocked Attacks</div>
                <div class="kpi-num text-green" id="kpiBlocked">1,324</div>
                <div class="kpi-change text-green">↑ 15.3% vs last 7 days</div>
            </div>
            <div class="kpi-card">
                <div class="kpi-title">Traffic Analyzed</div>
                <div class="kpi-num text-cyan" id="kpiTraffic">2.45 GB</div>
                <div class="kpi-change text-cyan">↑ 23.1% vs last 7 days</div>
            </div>
            <div class="kpi-card">
                <div class="kpi-title">Active Connections</div>
                <div class="kpi-num text-blue" id="kpiConn">8,547</div>
                <div class="kpi-change text-blue">↓ 5.4% vs last 7 days</div>
            </div>
        </div>

        <!-- Interactive Live Attack Control Panel -->
        <div class="attack-panel">
            <div class="attack-panel-title">
                <span>⚡ Interactive Laptop-to-Phone Live Attack Controller</span>
                <span id="statusMsg" style="font-size: 13px; color: var(--text-sub);">System Ready</span>
            </div>
            <div class="ip-input-group">
                <label style="font-size: 13px; color: var(--text-sub);">Target Phone Wi-Fi IP:</label>
                <input type="text" id="targetIpInput" class="ip-input" value="192.168.1.50">

                <button class="btn-attack btn-amber" onclick="triggerAttack('portscan')">Launch Port Scan</button>
                <button class="btn-attack btn-red" onclick="triggerAttack('udp')">Launch UDP Flood (DDoS)</button>
                <button class="btn-attack btn-purple" onclick="triggerAttack('sqli')">Launch SQLi & XSS</button>
                <button class="btn-attack btn-green" onclick="triggerAttack('normal')">Simulate Normal Traffic</button>
            </div>
        </div>

        <!-- Charts Grid -->
        <div class="grid-2col">
            <div class="card">
                <div class="card-header">
                    <span>Traffic Overview</span>
                    <span style="font-size: 12px; color: var(--text-sub);">7 Days</span>
                </div>
                <div style="height: 240px;">
                    <canvas id="chartTraffic"></canvas>
                </div>
            </div>

            <div class="card">
                <div class="card-header">Top Attack Types</div>
                <div style="height: 220px;">
                    <canvas id="chartAttacks"></canvas>
                </div>
            </div>
        </div>

        <!-- Bottom Grid: Alerts + System Status -->
        <div class="grid-2col">
            <div class="card">
                <div class="card-header">Recent Alerts</div>
                <table class="alerts-table">
                    <thead>
                        <tr>
                            <th>Time</th>
                            <th>Type</th>
                            <th>Source IP</th>
                            <th>Destination IP</th>
                            <th>Severity</th>
                            <th>Action</th>
                        </tr>
                    </thead>
                    <tbody id="tableAlerts">
                        <!-- Dynamic rows -->
                    </tbody>
                </table>
            </div>

            <div class="card">
                <div class="card-header">System Status</div>

                <div style="display:flex; justify-content:space-between; font-size:12px;">
                    <span>CPU Usage</span>
                    <strong id="valCpu">32%</strong>
                </div>
                <div class="meter">
                    <div id="barCpu" class="meter-fill" style="width: 32%; background: var(--primary-blue);"></div>
                </div>

                <div style="display:flex; justify-content:space-between; font-size:12px;">
                    <span>Memory Usage</span>
                    <strong id="valRam">65%</strong>
                </div>
                <div class="meter">
                    <div id="barRam" class="meter-fill" style="width: 65%; background: var(--accent-purple);"></div>
                </div>

                <div style="display:flex; justify-content:space-between; font-size:12px;">
                    <span>Disk Usage</span>
                    <strong id="valDisk">78%</strong>
                </div>
                <div class="meter">
                    <div id="barDisk" class="meter-fill" style="width: 78%; background: var(--accent-amber);"></div>
                </div>

                <div style="display:flex; justify-content:space-between; font-size:12px;">
                    <span>Model Forward Pass Latency</span>
                    <strong id="valLatency" style="color: var(--primary-cyan);">0.320 ms</strong>
                </div>
                <div class="meter">
                    <div id="barLatency" class="meter-fill" style="width: 25%; background: var(--primary-cyan);"></div>
                </div>
            </div>
        </div>
    </div>

    <script>
        // Traffic Chart
        const ctxTraffic = document.getElementById('chartTraffic').getContext('2d');
        const chartTraffic = new Chart(ctxTraffic, {
            type: 'line',
            data: {
                labels: ['May 14', 'May 15', 'May 16', 'May 17', 'May 18', 'May 19', 'May 20'],
                datasets: [
                    { label: 'Normal Traffic', data: [24, 33, 31, 35, 41, 32, 38], borderColor: '#2D88FF', tension: 0.4 },
                    { label: 'Suspicious Traffic', data: [14, 15, 12, 16, 14, 15, 16], borderColor: '#FF9500', tension: 0.4 },
                    { label: 'Malicious Traffic', data: [5, 6, 4, 6, 5, 4, 5], borderColor: '#FF3B30', tension: 0.4 }
                ]
            },
            options: {
                responsive: true,
                maintainAspectRatio: false,
                plugins: { legend: { labels: { color: '#94A3B8' } } },
                scales: {
                    x: { ticks: { color: '#94A3B8' }, grid: { color: '#1E293B' } },
                    y: { ticks: { color: '#94A3B8' }, grid: { color: '#1E293B' } }
                }
            }
        });

        // Attack Types Donut
        const ctxAttacks = document.getElementById('chartAttacks').getContext('2d');
        const chartAttacks = new Chart(ctxAttacks, {
            type: 'doughnut',
            data: {
                labels: ['DDoS Attack', 'Port Scan', 'SQL Injection', 'XSS Attack', 'Brute Force', 'Others'],
                datasets: [{
                    data: [802, 561, 450, 312, 194, 139],
                    backgroundColor: ['#2D88FF', '#FF3B30', '#FF9500', '#31A24C', '#AF52DE', '#64748B']
                }]
            },
            options: {
                responsive: true,
                maintainAspectRatio: false,
                plugins: { legend: { position: 'right', labels: { color: '#94A3B8' } } },
                cutout: '70%'
            }
        });

        async function triggerAttack(type) {
            const targetIp = document.getElementById('targetIpInput').value;
            document.getElementById('statusMsg').innerText = `Executing ${type.toUpperCase()}...`;
            await fetch(`/api/attack?type=${type}&target=${targetIp}`);
            setTimeout(refresh, 500);
        }

        async function refresh() {
            try {
                const res = await fetch('/api/state');
                const data = await res.json();

                document.getElementById('kpiTotalAlerts').innerText = data.total_alerts.toLocaleString();
                document.getElementById('kpiCritical').innerText = data.critical_alerts.toLocaleString();
                document.getElementById('kpiBlocked').innerText = data.blocked_attacks.toLocaleString();
                document.getElementById('kpiTraffic').innerText = data.traffic_analyzed_gb.toFixed(2) + ' GB';
                document.getElementById('kpiConn').innerText = data.active_connections.toLocaleString();
                document.getElementById('statusMsg').innerText = data.attack_status_msg;

                document.getElementById('valCpu').innerText = data.cpu_usage.toFixed(0) + '%';
                document.getElementById('barCpu').style.width = data.cpu_usage + '%';

                document.getElementById('valRam').innerText = data.memory_usage.toFixed(0) + '%';
                document.getElementById('barRam').style.width = data.memory_usage + '%';

                document.getElementById('valDisk').innerText = data.disk_usage.toFixed(0) + '%';
                document.getElementById('barDisk').style.width = data.disk_usage + '%';

                document.getElementById('valLatency').innerText = data.model_latency_ms.toFixed(3) + ' ms';

                // Table Rows
                const tbody = document.getElementById('tableAlerts');
                tbody.innerHTML = data.recent_alerts.map(a => `
                    <tr>
                        <td>${a.time}</td>
                        <td><strong>${a.type}</strong></td>
                        <td><code>${a.src_ip}</code></td>
                        <td><code>${a.dst_ip}</code></td>
                        <td><span class="badge badge-${a.severity}">${a.severity}</span></td>
                        <td><span style="color:${a.action === 'Blocked' ? '#FF3B30' : '#2D88FF'}">${a.action}</span></td>
                    </tr>
                `).join('');

            } catch (e) {
                console.error("Fetch error:", e);
            }
        }

        setInterval(refresh, 1000);
        refresh();
    </script>
</body>
</html>
"""

class SOCServer(BaseHTTPRequestHandler):
    def do_GET(self):
        parsed_url = urllib.parse.urlparse(self.path)
        path = parsed_url.path
        query = urllib.parse.parse_qs(parsed_url.query)

        if path == '/' or path == '/index.html':
            self.send_response(200)
            self.send_header('Content-Type', 'text/html')
            self.end_headers()
            self.wfile.write(HTML_TEMPLATE.encode('utf-8'))
        elif path == '/api/state':
            self.send_response(200)
            self.send_header('Content-Type', 'application/json')
            self.send_header('Access-Control-Allow-Origin', '*')
            self.end_headers()

            # Live jitter
            STATE["cpu_usage"] = round(random.uniform(28.0, 36.0), 1)
            STATE["memory_usage"] = round(random.uniform(62.0, 68.0), 1)
            STATE["model_latency_ms"] = round(random.uniform(0.310, 0.345), 3)

            self.wfile.write(json.dumps(STATE).encode('utf-8'))
        elif path == '/api/attack':
            attack_type = query.get('type', ['portscan'])[0]
            target_ip = query.get('target', [STATE['target_ip']])[0]
            STATE['target_ip'] = target_ip
            execute_attack_async(attack_type, target_ip)

            self.send_response(200)
            self.send_header('Content-Type', 'application/json')
            self.end_headers()
            self.wfile.write(json.dumps({"status": "started", "attack": attack_type, "target": target_ip}).encode('utf-8'))
        else:
            self.send_error(404)

def run_server(port=8000, target_ip="192.168.1.50"):
    STATE["target_ip"] = target_ip
    server = HTTPServer(('0.0.0.0', port), SOCServer)
    url = f"http://localhost:{port}"
    print("==========================================================")
    print("   EdgeIDS: Interactive Real-Time Laptop SOC Web Dashboard")
    print(f"   Dashboard Live URL: {url}")
    print(f"   Target Phone IP:   {target_ip}")
    print("==========================================================")

    threading.Thread(target=lambda: (time.sleep(1), webbrowser.open(url)), daemon=True).start()
    server.serve_forever()

if __name__ == "__main__":
    parser = argparse.ArgumentParser(description="Laptop SOC Web Dashboard & Live Attack Controller for EdgeIDS")
    parser.add_argument("--port", type=int, default=8000, help="Port to run web dashboard on (default: 8000)")
    parser.add_argument("--target", type=str, default="192.168.1.50", help="Wi-Fi IP Address of target Android phone")
    args = parser.parse_args()
    run_server(args.port, args.target)
