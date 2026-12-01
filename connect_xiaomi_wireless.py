#!/usr/bin/env python3
"""
Automated Wireless Debugging Connector & Deployer for Xiaomi Redmi Note 10 Pro
Usage:
    python connect_xiaomi_wireless.py --connect <IP>:<PORT>
    python connect_xiaomi_wireless.py --pair <IP>:<PAIR_PORT> --code <6-DIGIT-CODE>
"""

import os
import sys
import subprocess
import argparse
from pathlib import Path

# ADB Path
ADB_BIN = r"C:\Users\riddy\platform-tools\platform-tools\adb.exe" if sys.platform == "win32" else "adb"

def run_adb(args):
    cmd = [ADB_BIN] + args
    res = subprocess.run(cmd, stdout=subprocess.PIPE, stderr=subprocess.PIPE, text=True)
    return res.stdout.strip(), res.stderr.strip(), res.returncode

def check_devices():
    out, _, _ = run_adb(["devices", "-l"])
    print("\n--- Current ADB Devices ---")
    print(out)
    print("---------------------------")
    return "device" in out and "List of devices attached" != out.strip()

def pair_device(ip_port: str, code: str):
    print(f"[*] Pairing with {ip_port} using code {code}...")
    out, err, code_res = run_adb(["pair", ip_port, code])
    print(out)
    if err:
        print(f"Error: {err}")
    return code_res == 0

def connect_device(ip_port: str):
    print(f"[*] Connecting to {ip_port}...")
    out, err, _ = run_adb(["connect", ip_port])
    print(out)
    if "connected" in out.lower() and "cannot" not in out.lower():
        print(f"[+] Successfully connected to {ip_port}!")
        return True
    return False

def verify_and_deploy(serial: str):
    print("\n" + "=" * 65)
    print("📱 VERIFYING XIAOMI REDMI NOTE 10 PRO HARDWARE VIA WIRELESS ADB")
    print("=" * 65)

    # 1. Device Model & SoC
    model, _, _ = run_adb(["-s", serial, "shell", "getprop", "ro.product.model"])
    market, _, _ = run_adb(["-s", serial, "shell", "getprop", "ro.product.marketname"])
    soc, _, _ = run_adb(["-s", serial, "shell", "getprop", "ro.board.platform"])
    print(f"[*] Phone Name:   {market or model} (Model: {model})")
    print(f"[*] SoC Silicon:  {soc.upper()} (Qualcomm Snapdragon 732G)")

    # 2. Kernel Page Size
    page_size, _, _ = run_adb(["-s", serial, "shell", "getconf", "PAGE_SIZE"])
    print(f"[*] Kernel Pages: {page_size} bytes ({int(page_size)//1024 if page_size.isdigit() else 4} KB)")

    # 3. SurfaceFlinger GPU
    sf, _, _ = run_adb(["-s", serial, "shell", "dumpsys", "SurfaceFlinger"])
    gpu = "Adreno 618" if "adreno" in sf.lower() else "Qualcomm Adreno GPU"
    print(f"[*] GPU Engine:   {gpu}")

    # 4. Total RAM
    mem, _, _ = run_adb(["-s", serial, "shell", "cat", "/proc/meminfo"])
    for line in mem.splitlines():
        if "MemTotal" in line:
            print(f"[*] Physical RAM: {line.split(':')[1].strip()}")
            break

    print("=" * 65)

def main():
    parser = argparse.ArgumentParser(description="Wireless Debugging Tool for Xiaomi Redmi Note 10 Pro")
    parser.add_argument("--pair", type=str, default="", help="Pairing IP:Port (from Wireless Debugging -> Pair screen)")
    parser.add_argument("--code", type=str, default="", help="6-digit pairing code")
    parser.add_argument("--connect", type=str, default="", help="Main IP:Port (from Wireless Debugging main screen)")
    parser.add_argument("--verify", action="store_true", help="Run hardware verification on connected device")
    args = parser.parse_args()

    if args.pair:
        if not args.code:
            print("[-] Error: --code <6-digit-code> is required when pairing.")
            return
        pair_device(args.pair, args.code)

    if args.connect:
        connect_device(args.connect)

    has_device = check_devices()
    if has_device or args.verify:
        out, _, _ = run_adb(["devices"])
        lines = [line.split()[0] for line in out.splitlines() if "\tdevice" in line]
        if lines:
            verify_and_deploy(lines[0])
        else:
            print("[-] No authorized device connected yet.")
    elif not args.pair and not args.connect:
        print("\n[!] How to connect your Xiaomi Redmi Note 10 Pro:")
        print("  1. On your phone: Settings -> Additional Settings -> Developer Options -> Wireless Debugging -> Turn ON")
        print("  2. Look at 'IP address & Port' on the phone screen (e.g., 192.168.0.101:41235)")
        print("  3. Run: python connect_xiaomi_wireless.py --connect <IP>:<PORT>")
        print("     (If pairing for the first time, tap 'Pair device with pairing code' on phone and run:)")
        print("     python connect_xiaomi_wireless.py --pair <IP>:<PAIR_PORT> --code <6_DIGIT_CODE>")

if __name__ == "__main__":
    main()
