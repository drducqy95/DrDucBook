#!/usr/bin/env python3
"""Cross-platform secret & BuildConfig leak scanner for DrDucBook."""
from __future__ import annotations

import argparse
import os
import re
import sys
from pathlib import Path

ALLOWED_EXTENSIONS = {
    ".gradle", ".java", ".js", ".json", ".kt", ".kts", ".md", ".properties",
    ".ps1", ".py", ".sh", ".toml", ".ts", ".txt", ".vue", ".xml", ".yaml", ".yml",
}
EXCLUDED_DIRS = {
    ".git", ".gradle", ".idea", ".kotlin", ".secrets", ".venv",
    "__pycache__", "build", "data", "dist", "models", "node_modules",
    "release", "scratch", "target", "tools",
}
ALLOWLISTED_FILES = {
    "app/google-services.json",
    "app/src/test/java/io/legado/app/security/DiagnosticRedactionTest.kt",
    "app/src/test/java/io/legado/app/domain/agent/AgentAuditSanitizerTest.kt",
    "app/src/test/java/io/legado/app/domain/agent/AgentSkillValidatorTest.kt",
    "app/src/test/java/io/legado/app/help/asset/HuggingFaceAssetDeliveryTest.kt",
    "plans/261003-1053-mlkit-fix-opds-server/guide-private-drive-opds.md",
    "scripts/security/scan-secrets.py",
    "scripts/security/scan-secrets.ps1",
}
DETECTORS: list[tuple[str, re.Pattern[str]]] = [
    ("HF_TOKEN", re.compile(r"(?i)\bhf_[a-z0-9]{20,}\b")),
    ("PRIVATE_KEY", re.compile(r"-----BEGIN (?:RSA |EC |OPENSSH )?PRIVATE KEY-----")),
    ("BEARER_TOKEN", re.compile(r"(?i)\bBearer\s+[a-z0-9._~+/=-]{20,}")),
    ("GITHUB_TOKEN", re.compile(r"\bgh[opusr]_[A-Za-z0-9]{20,}\b")),
    ("GOOGLE_API_KEY", re.compile(r"\bAIza[0-9A-Za-z_-]{30,}\b")),
]
FORBIDDEN_BUILDCONFIG_FIELDS = (
    "HF_DATASET_TOKEN",
    "GOOGLE_DRIVE_API_KEY",
    "GOOGLE_TRANSLATE_WEB_KEYS",
)


def scan_repository(root: Path, include_build_outputs: bool) -> int:
    findings: list[tuple[bool, str, str, int]] = []
    excluded = EXCLUDED_DIRS - ({"build"} if include_build_outputs else set())

    for dirpath, dirnames, filenames in os.walk(root):
        dirnames[:] = [d for d in dirnames if d not in excluded]
        for filename in filenames:
            path = Path(dirpath) / filename
            if path.suffix.lower() not in ALLOWED_EXTENSIONS:
                continue
            rel = path.relative_to(root).as_posix()
            if rel == "local.properties":
                # local.properties is gitignored and never read into BuildConfig after P205 Phase 01
                continue
            try:
                content = path.read_text(encoding="utf-8", errors="ignore")
            except OSError:
                continue
            allowed = rel in ALLOWLISTED_FILES
            for line_no, line in enumerate(content.splitlines(), start=1):
                for detector_id, pattern in DETECTORS:
                    if pattern.search(line):
                        findings.append((allowed, detector_id, rel, line_no))

    gradle_kts = root / "app" / "build.gradle.kts"
    if gradle_kts.is_file():
        gradle_text = gradle_kts.read_text(encoding="utf-8", errors="ignore")
        for line_no, line in enumerate(gradle_text.splitlines(), start=1):
            for field in FORBIDDEN_BUILDCONFIG_FIELDS:
                if f'"{field}"' in line and "buildConfigField" in line:
                    findings.append((False, f"FORBIDDEN_BUILDCONFIG_{field}", "app/build.gradle.kts", line_no))

    unapproved = 0
    allowlisted = 0
    for allowed, detector_id, rel, line_no in sorted(findings, key=lambda x: (x[2], x[3], x[1])):
        tag = "ALLOWLISTED" if allowed else "UNAPPROVED"
        print(f"{tag} {detector_id} {rel}:{line_no}")
        if allowed:
            allowlisted += 1
        else:
            unapproved += 1

    if unapproved > 0:
        print(
            f"ERROR: Secret scan failed with {unapproved} unapproved finding(s) "
            f"({allowlisted} allow-listed). Values were intentionally omitted.",
            file=sys.stderr,
        )
        return 1

    print(f"Secret scan passed: {allowlisted} allow-listed finding(s), 0 unapproved finding(s).")
    return 0


def main() -> int:
    parser = argparse.ArgumentParser(description="Scan repository for hardcoded secrets.")
    parser.add_argument(
        "--root",
        default=str(Path(__file__).resolve().parents[2]),
        help="Repository root directory.",
    )
    parser.add_argument(
        "--include-build-outputs",
        action="store_true",
        help="Include build/ directories in scan.",
    )
    args = parser.parse_args()
    return scan_repository(Path(args.root).resolve(), args.include_build_outputs)


if __name__ == "__main__":
    raise SystemExit(main())
