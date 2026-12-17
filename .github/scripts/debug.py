#!/usr/bin/env python3

import os
import shutil
import subprocess
import sys
from pathlib import Path


def run(command):
    print("$ " + " ".join(command), flush=True)
    subprocess.run(command, check=True)


def build():
    run(["chmod", "+x", "./gradlew"])
    run(["./gradlew", "assembleDebug", "--stacktrace"])


def package_apk():
    source = Path("app/build/outputs/apk/debug/app-debug.apk")
    if not source.is_file():
        raise SystemExit(f"Debug APK is missing: {source}")

    short_sha = os.environ.get("GITHUB_SHA", "local")[:7]
    target = Path(f"Wallora-debug-{short_sha}.apk")
    shutil.copy2(source, target)

    size = target.stat().st_size
    print(f"APK: {target}")
    print(f"APK size: {size} bytes")


def release():
    short_sha = os.environ.get("GITHUB_SHA", "local")[:7]
    target = Path(f"Wallora-debug-{short_sha}.apk")
    if not target.is_file():
        raise SystemExit(f"Packaged debug APK is missing: {target}")

    repo = os.environ["GITHUB_REPOSITORY"]
    tag = "test"
    notes = f"Latest debug build: `{short_sha}`"

    exists = subprocess.run(
        ["gh", "release", "view", tag, "--repo", repo],
        stdout=subprocess.DEVNULL,
        stderr=subprocess.DEVNULL,
    ).returncode == 0

    if exists:
        assets = subprocess.check_output(
            ["gh", "release", "view", tag, "--repo", repo, "--json", "assets", "--jq", ".assets[].name"],
            text=True,
        ).splitlines()
        for asset in assets:
            if asset.endswith(".apk"):
                run(["gh", "release", "delete-asset", tag, asset, "--repo", repo, "--yes"])
        run(["gh", "release", "upload", tag, str(target), "--repo", repo, "--clobber"])
        run(["gh", "release", "edit", tag, "--repo", repo, "--prerelease", "--notes", notes])
    else:
        run(["gh", "release", "create", tag, str(target), "--repo", repo, "--title", tag, "--notes", notes, "--prerelease"])


def main():
    stage = sys.argv[1] if len(sys.argv) > 1 else ""
    if stage == "build":
        build()
    elif stage == "package":
        package_apk()
    elif stage == "release":
        release()
    else:
        raise SystemExit("Usage: debug.py {build|package|release}")


if __name__ == "__main__":
    main()
