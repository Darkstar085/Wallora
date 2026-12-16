#!/usr/bin/env python3
import hashlib
import json
import os
import re
import shutil
import subprocess
import sys
from datetime import datetime, timezone
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
GRADLE_FILE = ROOT / "app/build.gradle.kts"

def run(*args):
    result = subprocess.run(args, cwd=ROOT, text=True, capture_output=True)
    if result.returncode != 0:
        raise RuntimeError(result.stderr.strip() or result.stdout.strip())
    return result.stdout.strip()

def version_from(text):
    name = re.search(r'^\s*versionName\s*=\s*"([^"]+)"', text, re.M)
    code = re.search(r"^\s*versionCode\s*=\s*(\d+)", text, re.M)
    if not name or not code:
        raise SystemExit("Could not determine app version from app/build.gradle.kts.")
    return name.group(1).strip(), int(code.group(1))

def version():
    return version_from(GRADLE_FILE.read_text(encoding="utf-8"))

def latest_tag():
    tags = run("git", "tag", "--list", "v*", "--sort=-version:refname").splitlines()
    return tags[0] if tags else ""

def output(value):
    path = os.environ.get("GITHUB_OUTPUT")
    if path:
        with Path(path).open("a", encoding="utf-8") as fh:
            fh.write(value)

def validate():
    name, code = version()
    tag = latest_tag()
    if tag == f"v{name}":
        print(f"Version {name} is already released; skipping release.")
        output("release=false\n")
        return False
    if not tag:
        output("release=true\n")
        return True
    previous_code = None
    try:
        previous = run("git", "show", f"{tag}:app/build.gradle.kts")
        previous_code = version_from(previous)[1]
    except (RuntimeError, SystemExit):
        pass
    diff = run("git", "diff", "--unified=0", tag, "HEAD", "--", "app/build.gradle.kts")
    if not re.search(r"^[+-]\s*(versionName|versionCode)\s*=", diff, re.M):
        print("App version was not changed since the latest release; skipping release.")
        output("release=false\n")
        return False
    if previous_code is not None and code <= previous_code:
        print(f"versionCode {code} is not greater than {previous_code}; skipping release.")
        output("release=false\n")
        return False
    print(f"Version {name} (code {code}) is ready for release.")
    output("release=true\n")
    return True

def notes():
    tag = latest_tag()
    commit_range = f"{tag}..HEAD" if tag else "HEAD"
    subjects = run("git", "log", commit_range, "--no-merges", "--format=%s").splitlines()
    skip = ("ci:", "ci(", "docs:", "docs(", "chore:", "chore(", "test:", "test(", "style:", "style(", "release:", "release(")
    points = []
    for subject in subjects:
        if subject.lower().startswith(skip):
            continue
        subject = re.sub(r"^[a-zA-Z]+(?:\([^)]*\))?!:\s*", "", subject).strip()
        subject = re.sub(r"\s+\(#[0-9]+\)$", "", subject).strip()
        if subject and subject not in points:
            points.append(subject)
    if not points:
        raise SystemExit("No user-facing commits found for release notes.")
    (ROOT / "RELEASE_NOTES.md").write_text("".join(f"- {point}\n" for point in points), encoding="utf-8")
    print(f"Generated {len(points)} release notes.")

def find_apksigner():
    found = shutil.which("apksigner")
    if found:
        return found
    sdk_roots = [
        os.environ.get("ANDROID_HOME"),
        os.environ.get("ANDROID_SDK_ROOT"),
        "/usr/local/lib/android/sdk",
    ]
    names = ("apksigner.bat", "apksigner") if os.name == "nt" else ("apksigner",)
    for root in sdk_roots:
        if not root:
            continue
        build_tools = Path(root) / "build-tools"
        if not build_tools.is_dir():
            continue
        for version_dir in sorted(build_tools.iterdir(), reverse=True):
            for name in names:
                candidate = version_dir / name
                if candidate.is_file():
                    return str(candidate)
    raise SystemExit("apksigner not found in PATH or Android SDK build-tools.")

def prepare():
    name, _ = version()
    apks = list((ROOT / "app/build/outputs/apk/release").glob("*.apk"))
    if len(apks) != 1:
        raise SystemExit(f"Expected exactly one release APK, found {len(apks)}.")
    apk = apks[0]
    subprocess.run([find_apksigner(), "verify", "--verbose", str(apk)], check=True)
    target = ROOT / f"Wallora_v{name}.apk"
    shutil.copy2(apk, target)
    output_path = os.environ.get("GITHUB_OUTPUT")
    if output_path:
        with Path(output_path).open("a", encoding="utf-8") as fh:
            fh.write(f"apk={target.name}\n")
    print(target.name)

def manifest():
    name, _ = version()
    tag = f"v{name}"
    apk = ROOT / f"Wallora_v{name}.apk"
    if not apk.is_file():
        raise SystemExit(f"Release APK is missing: {apk}")
    repo = os.environ.get("GITHUB_REPOSITORY", "Darkstar085/Wallora")
    digest = hashlib.sha256(apk.read_bytes()).hexdigest()
    notes_file = ROOT / "RELEASE_NOTES.md"
    description = notes_file.read_text(encoding="utf-8") if notes_file.is_file() else ""
    payload = {
        "version": name,
        "tag": tag,
        "name": f"Wallora {name}",
        "description": description,
        "download_url": f"https://github.com/{repo}/releases/download/{tag}/{apk.name}",
        "size": apk.stat().st_size,
        "sha256": digest,
        "published_at": datetime.now(timezone.utc).strftime("%Y-%m-%dT%H:%M:%SZ"),
    }
    manifest_file = ROOT / "app-release.json"
    manifest_file.write_text(json.dumps(payload, indent=2) + "\n", encoding="utf-8")
    print(f"Generated {manifest_file.name}")

def publish():
    name, _ = version()
    tag = f"v{name}"
    apk = ROOT / f"Wallora_v{name}.apk"
    manifest_file = ROOT / "app-release.json"
    notes_file = ROOT / "RELEASE_NOTES.md"
    if not manifest_file.is_file():
        raise SystemExit(f"Update manifest is missing: {manifest_file}")
    existing = subprocess.run(["gh", "release", "view", tag], cwd=ROOT, stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL)
    if existing.returncode == 0:
        print(f"GitHub release {tag} already exists; skipping release.")
        return
    run(
        "gh", "release", "create", tag, str(apk), str(manifest_file),
        "--repo", "Darkstar085/Wallora", "--title", f"Wallora {tag}",
        "--notes-file", str(notes_file), "--latest",
    )

def main():
    if len(sys.argv) != 2:
        raise SystemExit("Usage: release.py validate|notes|prepare|manifest|publish")
    command = sys.argv[1]
    if command == "validate":
        validate()
        return
    {"notes": notes, "prepare": prepare, "manifest": manifest, "publish": publish}[command]()

if __name__ == "__main__":
    main()
