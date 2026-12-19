#!/usr/bin/env python3
"""Verify EVERY PT_LOAD segment of EVERY 64-bit .so inside an APK (or directory) has p_align >= 0x4000 (16 KB)."""
from __future__ import annotations

import argparse
import os
import re
import shutil
import struct
import subprocess
import sys
import zipfile
from pathlib import Path

REQUIRED_ALIGN_64BIT = 0x4000
TARGET_64BIT_ABIS = ("arm64-v8a", "x86_64")
ELF_MAGIC = b"\x7fELF"
PT_LOAD = 1
ELFCLASS64 = 2
EM_MACHINES = {183: "arm64-v8a", 62: "x86_64"}

# Exact relative "<abi>/<filename>" entries for upstream prebuilt binaries pending 16 KB releases.
# Only honored when --allow-known-external is passed; all other < 16 KB libs still fail hard.
KNOWN_EXTERNAL_4KB_ALLOWLIST: dict[str, str] = {
    "x86_64/libcloudflared.so": "upstream cloudflared x86_64 prebuilt (arm64-v8a is 0x10000)",
    "arm64-v8a/libonnxruntime_extensions4j_jni.so": "com.microsoft.onnxruntime:onnxruntime-extensions-android:0.13.0",
    "arm64-v8a/libortextensions.so": "com.microsoft.onnxruntime:onnxruntime-extensions-android:0.13.0",
    "x86_64/libonnxruntime_extensions4j_jni.so": "com.microsoft.onnxruntime:onnxruntime-extensions-android:0.13.0",
    "x86_64/libortextensions.so": "com.microsoft.onnxruntime:onnxruntime-extensions-android:0.13.0",
}


def parse_elf64_load_alignments(data: bytes) -> tuple[str | None, list[int]]:
    """Pure-Python ELF64 PT_LOAD p_align parser (no external llvm-readelf required)."""
    if len(data) < 64 or data[:4] != ELF_MAGIC or data[4] != ELFCLASS64:
        return None, []
    endian = "<" if data[5] == 1 else ">"
    e_machine = struct.unpack_from(f"{endian}H", data, 18)[0]
    e_phoff = struct.unpack_from(f"{endian}Q", data, 32)[0]
    e_phentsize = struct.unpack_from(f"{endian}H", data, 54)[0]
    e_phnum = struct.unpack_from(f"{endian}H", data, 56)[0]
    aligns: list[int] = []
    for i in range(e_phnum):
        offset = e_phoff + i * e_phentsize
        if offset + 56 > len(data):
            break
        p_type = struct.unpack_from(f"{endian}I", data, offset)[0]
        if p_type == PT_LOAD:
            p_align = struct.unpack_from(f"{endian}Q", data, offset + 48)[0]
            aligns.append(p_align)
    return EM_MACHINES.get(e_machine, f"unknown({e_machine})"), aligns


def check_apk(
    apk_path: Path,
    allow_missing_abis: bool = False,
    allow_known_external: bool = False,
) -> tuple[int, int, int]:
    failures = 0
    warnings = 0
    checked = 0
    seen_abis: set[str] = set()
    print(f"\n=== Checking APK: {apk_path} ===")
    with zipfile.ZipFile(apk_path, "r") as zf:
        so_entries = sorted(
            (
                info for info in zf.infolist()
                if info.filename.startswith("lib/") and info.filename.endswith(".so")
            ),
            key=lambda info: info.filename,
        )
        if not so_entries:
            print("WARNING: No native libraries found in APK.")
            return 0, 0, 1
        for info in so_entries:
            parts = info.filename.split("/")
            abi = parts[1] if len(parts) >= 3 else "unknown"
            rel_key = "/".join(parts[1:]) if len(parts) >= 3 else info.filename
            seen_abis.add(abi)
            if abi == "armeabi-v7a":
                print(f"FAIL  {info.filename}: 32-bit armeabi-v7a is disallowed in P205 64-bit builds")
                failures += 1
                continue
            if abi not in TARGET_64BIT_ABIS:
                continue
            data = zf.read(info.filename)
            arch, aligns = parse_elf64_load_alignments(data)
            checked += 1
            if not aligns:
                print(f"FAIL  {info.filename}: not a valid ELF64 binary")
                failures += 1
                continue
            min_align = min(aligns)
            comp = "STORED" if info.compress_type == zipfile.ZIP_STORED else f"DEFLATED({info.compress_type})"
            align_hex = ", ".join(hex(a) for a in aligns)
            if min_align < REQUIRED_ALIGN_64BIT:
                allow_reason = KNOWN_EXTERNAL_4KB_ALLOWLIST.get(rel_key) if allow_known_external else None
                if allow_reason:
                    print(
                        f"WARN  {info.filename} [{arch}, {comp}]: PT_LOAD aligns = [{align_hex}] "
                        f"(allowlisted external 4KB: {allow_reason})"
                    )
                    warnings += 1
                else:
                    print(f"FAIL  {info.filename} [{arch}, {comp}]: PT_LOAD aligns = [{align_hex}] (min {hex(min_align)} < 0x4000)")
                    failures += 1
            else:
                print(f"OK    {info.filename} [{arch}, {comp}]: min_align={hex(min_align)} ({len(data)/1024/1024:.2f} MB)")
    if not allow_missing_abis:
        print(f"ABIs present: {sorted(seen_abis)}")
    return checked, warnings, failures


def check_dir(root: Path, allow_known_external: bool = False) -> tuple[int, int, int]:
    failures = 0
    warnings = 0
    checked = 0
    print(f"\n=== Checking Directory: {root} ===")
    for so_path in sorted(root.rglob("*.so")):
        rel = so_path.relative_to(root).as_posix()
        data = so_path.read_bytes()
        arch, aligns = parse_elf64_load_alignments(data)
        if not aligns:
            continue
        checked += 1
        min_align = min(aligns)
        align_hex = ", ".join(hex(a) for a in aligns)
        if min_align < REQUIRED_ALIGN_64BIT:
            allow_reason = KNOWN_EXTERNAL_4KB_ALLOWLIST.get(rel) if allow_known_external else None
            if allow_reason:
                print(f"WARN  {rel} [{arch}]: PT_LOAD aligns = [{align_hex}] (allowlisted external 4KB: {allow_reason})")
                warnings += 1
            else:
                print(f"FAIL  {rel} [{arch}]: PT_LOAD aligns = [{align_hex}] (min {hex(min_align)} < 0x4000)")
                failures += 1
        else:
            print(f"OK    {rel} [{arch}]: min_align={hex(min_align)} ({len(data)/1024/1024:.2f} MB)")
    return checked, warnings, failures


def main() -> int:
    parser = argparse.ArgumentParser(description="Verify 16 KB ELF PT_LOAD alignment for 64-bit Android .so libraries.")
    parser.add_argument(
        "--allow-known-external",
        action="store_true",
        help="Downgrade exact known upstream 4 KB binaries (cloudflared x86_64, onnxruntime-extensions 0.13.0) to WARN.",
    )
    parser.add_argument("targets", nargs="+", help="APK files or directories to inspect.")
    args = parser.parse_args()

    total_checked = 0
    total_warnings = 0
    total_failures = 0
    for target_str in args.targets:
        target = Path(target_str)
        if not target.exists():
            print(f"ERROR: Target not found: {target}", file=sys.stderr)
            return 1
        if target.is_dir():
            c, w, f = check_dir(target, allow_known_external=args.allow_known_external)
        else:
            c, w, f = check_apk(target, allow_known_external=args.allow_known_external)
        total_checked += c
        total_warnings += w
        total_failures += f

    print(f"\nSummary: checked={total_checked}, warnings={total_warnings}, failures={total_failures}")
    return 1 if total_failures > 0 else 0


if __name__ == "__main__":
    raise SystemExit(main())
