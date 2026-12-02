#!/usr/bin/env python3
"""
Live Wi-Fi Attack Generator for EdgeIDS Mobile NIDS Evaluation
Usage:
    python live_wifi_attack_generator.py --target <PHONE_WIFI_IP> [--attack <type>]
Examples:
    python live_wifi_attack_generator.py --target 192.168.1.50 --attack portscan
    python live_wifi_attack_generator.py --target 192.168.1.50 --attack ddos
    python live_wifi_attack_generator.py --target 192.168.1.50 --attack all
"""

import sys
import time
import socket
import threading
import argparse
import urllib.request
import urllib.parse

def log(msg, color="32"):
    print(f"\033[1;{color}m[{time.strftime('%H:%M:%S')}] {msg}\033[0m")

def run_port_scan(target_ip, ports=(80, 443, 8080, 2222, 5353, 8000, 8888, 9000, 5000, 3000)):
    log(f"⚡ Starting Port Scan against target: {target_ip}...", "33")
    for port in ports:
        try:
            s = socket.socket(socket.AF_INET, socket.SOCK_STREAM)
            s.settimeout(0.2)
            s.connect((target_ip, port))
            log(f"  -> Port {port} OPEN", "32")
            s.close()
        except Exception:
            pass
        time.sleep(0.05)
    log("✓ Port Scan Completed", "32")

def run_udp_flood(target_ip, duration_sec=5, port=8080):
    log(f"⚡ Starting UDP Flood against {target_ip}:{port} ({duration_sec}s)...", "31")
    s = socket.socket(socket.AF_INET, socket.SOCK_DGRAM)
    payload = b"X" * 1024
    end_time = time.time() + duration_sec
    sent = 0
    while time.time() < end_time:
        try:
            s.sendto(payload, (target_ip, port))
            sent += 1
            if sent % 500 == 0:
                time.sleep(0.01)
        except Exception:
            break
    s.close()
    log(f"✓ UDP Flood Completed ({sent} packets sent)", "32")

def run_http_flood(target_ip, duration_sec=5, port=8080):
    log(f"⚡ Starting HTTP Flood / Slowloris against http://{target_ip}:{port} ({duration_sec}s)...", "35")
    url = f"http://{target_ip}:{port}/search"
    end_time = time.time() + duration_sec
    requests_sent = 0

    headers = {
        'User-Agent': 'Mozilla/5.0 (Windows NT 10.0; Win64; x64) EdgeIDS/LiveTest',
        'Accept': 'text/html,application/xhtml+xml,application/xml'
    }

    while time.time() < end_time:
        try:
            req = urllib.request.Request(url, headers=headers)
            with urllib.request.urlopen(req, timeout=1) as resp:
                _ = resp.read()
            requests_sent += 1
        except Exception:
            requests_sent += 1
        time.sleep(0.02)

    log(f"✓ HTTP Flood Completed ({requests_sent} requests sent)", "32")

def run_sqli_probes(target_ip, port=8080):
    log(f"⚡ Starting SQLi & Web Exploitation Probes against http://{target_ip}:{port}...", "31")
    payloads = [
        "' OR '1'='1",
        "1; DROP TABLE users;--",
        "<script>alert('XSS')</script>",
        "../../../../etc/passwd",
        "' UNION SELECT 1,2,3,4,5--"
    ]
    for p in payloads:
        try:
            encoded = urllib.parse.quote(p)
            url = f"http://{target_ip}:{port}/search?q={encoded}"
            req = urllib.request.Request(url, headers={'User-Agent': 'SQLiProbe/1.0'})
            urllib.request.urlopen(req, timeout=1)
        except Exception:
            pass
        time.sleep(0.1)
    log("✓ Web Probes Completed", "32")

def main():
    parser = argparse.ArgumentParser(description="Live Wi-Fi Attack Generator for EdgeIDS Mobile NIDS")
    parser.add_argument("--target", type=str, required=True, help="Wi-Fi IP Address of the Android Phone running EdgeIDS")
    parser.add_argument("--attack", type=str, default="all", choices=["portscan", "udp", "http", "sqli", "all"], help="Type of attack to generate")
    args = parser.parse_args()

    print("==========================================================")
    print("   EdgeIDS: Live Wi-Fi Attack Generator")
    print(f"   Target Phone IP: {args.target}")
    print("==========================================================")

    if args.attack in ["portscan", "all"]:
        run_port_scan(args.target)
        time.sleep(2)

    if args.attack in ["udp", "all"]:
        run_udp_flood(args.target, duration_sec=5)
        time.sleep(2)

    if args.attack in ["http", "all"]:
        run_http_flood(args.target, duration_sec=5)
        time.sleep(2)

    if args.attack in ["sqli", "all"]:
        run_sqli_probes(args.target)

    print("\n[SUCCESS] Live attack cycle completed! Check EdgeIDS Dashboard on your phone.")

if __name__ == "__main__":
    main()
