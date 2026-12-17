#!/usr/bin/env python3

import hashlib
import html
import json
import os
import re
import shutil
import subprocess
import sys
from pathlib import Path
from urllib import request


def run(command, *, env=None):
    print("$ " + " ".join(command), flush=True)
    subprocess.run(command, check=True, env=env)


def output(command, *, env=None):
    return subprocess.check_output(command, text=True, env=env).strip()


def version_info():
    text = Path("app/build.gradle.kts").read_text(encoding="utf-8")
    match = re.search(r'versionName\s*=\s*"([^"]+)"', text)
    if not match:
        raise SystemExit("Could not determine versionName.")
    version = match.group(1)
    return version, f"v{version}", f"Wallora_v{version}.apk"


def apk_path():
    _, _, name = version_info()
    return Path(os.environ.get("GITHUB_WORKSPACE", ".")) / name


def validate(requested=""):
    version, _, _ = version_info()
    if requested and version != requested:
        raise SystemExit(
            f"Requested version {requested} does not match app version {version}."
        )
    print(f"Release version validated: {version}")


def build():
    target = apk_path()
    run(["chmod", "+x", "./gradlew"])
    run(["./gradlew", "assembleRelease", "--stacktrace"])

    apk_dir = Path("app/build/outputs/apk/release")
    candidates = sorted(apk_dir.glob("*.apk"))
    if not candidates:
        raise SystemExit("No release APK was produced.")

    shutil.move(str(candidates[0]), target)
    print(f"Renamed release APK: {target}")
    print(f"Release APK size: {target.stat().st_size} bytes")


def verify():
    target = apk_path()
    if not target.is_file():
        raise SystemExit(f"Release APK is missing: {target}")

    sdk_root = os.environ.get("ANDROID_SDK_ROOT") or os.environ.get("ANDROID_HOME")
    if not sdk_root or not (Path(sdk_root) / "build-tools").is_dir():
        raise SystemExit("Android SDK build-tools directory was not found.")

    signers = sorted(
        (Path(sdk_root) / "build-tools").glob("*/apksigner"),
        key=lambda path: tuple(
            int(part) if part.isdigit() else part
            for part in re.split(r"([0-9]+)", str(path))
        ),
    )
    if not signers or not signers[-1].is_file():
        raise SystemExit("Android Build Tools apksigner was not found.")

    print(f"Using apksigner: {signers[-1]}")
    run([str(signers[-1]), "verify", "--verbose", str(target)])


def previous_version():
    tags = output(["git", "tag", "--sort=-version:refname", "--list", "v*"]).splitlines()
    version_tags = [
        tag
        for tag in tags
        if re.fullmatch(r"v\d+(?:\.\d+){1,3}(?:[-+][0-9A-Za-z.-]+)?", tag)
    ]
    if not version_tags:
        return "", ""

    previous_tag = version_tags[0]
    return previous_tag[1:], previous_tag


def split_messages(lines, max_chars=3300):
    chunks = []
    current = []
    current_length = 0

    for line in lines:
        parts = [line[index:index + max_chars] for index in range(0, len(line), max_chars)] or [""]
        for part in parts:
            if current and current_length + len(part) + 1 > max_chars:
                chunks.append("\n".join(current))
                current = []
                current_length = 0
            current.append(part)
            current_length += len(part) + 1

    if current:
        chunks.append("\n".join(current))
    return chunks


def notes():
    version, tag, _ = version_info()
    _, previous_tag = previous_version()
    release_notes = ["## What's new", ""]

    range_value = f"{previous_tag}..HEAD" if previous_tag else "HEAD"
    commits = output(
        ["git", "log", range_value, "--no-merges", "--pretty=format:%s"]
    ).splitlines()

    seen = set()
    for commit in commits:
        if ":" not in commit:
            continue
        text = commit.split(":", 1)[1].strip()
        if not text or text in seen:
            continue
        seen.add(text)
        release_notes.append(f"- {text[:1].upper()}{text[1:]}")

    if previous_tag:
        release_notes.extend(
            [
                "",
                f"**Full Changelog:** https://github.com/{os.environ['GITHUB_REPOSITORY']}/compare/{previous_tag}...{tag}",
            ]
        )

    Path("RELEASE_NOTES.md").write_text(
        "\n".join(release_notes) + "\n", encoding="utf-8"
    )
    print("Generated RELEASE_NOTES.md")
    print(Path("RELEASE_NOTES.md").read_text(encoding="utf-8"))


def manifest():
    version, tag, filename = version_info()
    target = apk_path()
    if not target.is_file():
        raise SystemExit(f"Release APK is missing: {target}")

    repo = os.environ["GITHUB_REPOSITORY"]
    digest = hashlib.sha256(target.read_bytes()).hexdigest()
    release_url = f"https://github.com/{repo}/releases/download/{tag}/{filename}"
    published_at = output(["date", "-u", "+%Y-%m-%dT%H:%M:%SZ"])
    description = Path("RELEASE_NOTES.md").read_text(encoding="utf-8")
    payload = {
        "version": version,
        "tag": tag,
        "name": f"Wallora {version}",
        "description": description,
        "download_url": release_url,
        "size": target.stat().st_size,
        "sha256": digest,
        "published_at": published_at,
    }
    Path("app-release.json").write_text(
        json.dumps(payload, indent=2) + "\n",
        encoding="utf-8",
    )
    print("Generated app-release.json")
    print(Path("app-release.json").read_text(encoding="utf-8"))


def release():
    _, tag, _ = version_info()
    target = apk_path()
    manifest_file = Path("app-release.json")
    if not target.is_file():
        raise SystemExit(f"Release APK is missing: {target}")
    if not manifest_file.is_file():
        raise SystemExit(f"Update manifest is missing: {manifest_file}")

    repo = os.environ["GITHUB_REPOSITORY"]
    result = subprocess.run(
        ["gh", "release", "view", tag, "--repo", repo],
        stdout=subprocess.DEVNULL,
        stderr=subprocess.DEVNULL,
    )
    if result.returncode == 0:
        run(
            [
                "gh",
                "release",
                "upload",
                tag,
                str(manifest_file),
                "--repo",
                repo,
                "--clobber",
            ]
        )
        print(f"Release {tag} already exists. Refreshed app-release.json.")
        return

    run(
        [
            "gh",
            "release",
            "create",
            tag,
            str(target),
            str(manifest_file),
            "--repo",
            repo,
            "--title",
            f"Wallora v{version_info()[0]}",
            "--notes-file",
            "RELEASE_NOTES.md",
            "--latest",
        ]
    )
    print(f"GitHub release {tag} created with update manifest.")


def notify():
    token = os.environ.get("TELEGRAM_BOT_TOKEN", "").strip()
    chat_id = os.environ.get("TELEGRAM_CHAT_ID", "").strip()
    if not token or not chat_id:
        print("Skipping Telegram notification (TELEGRAM_BOT_TOKEN or TELEGRAM_CHAT_ID not set).")
        return

    version, tag, _ = version_info()
    repo = os.environ["GITHUB_REPOSITORY"]
    prev_version, _ = previous_version()
    version_line = (
        f"<code>{html.escape(prev_version)}</code> ➜ <code>{html.escape(version)}</code>"
        if prev_version
        else f"<code>{html.escape(version)}</code>"
    )

    notes_path = Path("RELEASE_NOTES.md")
    bullets = []
    skip_prefixes = ("prepare wallora", "update apk download badge", "commit generated download json")
    if notes_path.is_file():
        for line in notes_path.read_text(encoding="utf-8").splitlines():
            stripped = line.strip()
            if stripped.startswith("- "):
                item = stripped[2:].strip()
                if item.lower().startswith(skip_prefixes):
                    continue
                bullets.append(f"• {html.escape(item)}")

    if not bullets:
        bullets = ["• Bug fixes and performance improvements"]
    elif len(bullets) > 8:
        extra = len(bullets) - 8
        bullets = bullets[:8] + [f"• <i>…and {extra} more improvements</i>"]

    changelog_chunks = split_messages(bullets)

    target = apk_path()
    size_line = (
        f"\n📦 <b>APK Size:</b> <code>{target.stat().st_size / (1024 * 1024):.1f} MB</code>"
        if target.is_file()
        else ""
    )

    header = (
        "🖼️ <b>Wallora Update Available!</b>\n\n"
        "<i>A new version of Wallora is ready to download.</i>\n\n"
        f"🚀 <b>Version:</b> {version_line}"
        f"{size_line}\n\n"
    )
    messages = [
        header + "📝 <b>What's New</b>\n" + changelog_chunks[0],
        *[
            f"📝 <b>What's New (continued {index}/{len(changelog_chunks) - 1})</b>\n\n{chunk}"
            for index, chunk in enumerate(changelog_chunks[1:], start=1)
        ],
    ]

    for index, message in enumerate(messages):
        payload = {
            "chat_id": chat_id,
            "text": message,
            "parse_mode": "HTML",
            "disable_web_page_preview": True,
        }
        if index == 0:
            payload["reply_markup"] = {
                "inline_keyboard": [
                    [
                        {
                            "text": f"⬇️ Download v{version}",
                            "url": f"https://github.com/{repo}/releases/tag/{tag}",
                        }
                    ]
                ]
            }

        req = request.Request(
            f"https://api.telegram.org/bot{token}/sendMessage",
            data=json.dumps(payload).encode("utf-8"),
            headers={"Content-Type": "application/json"},
            method="POST",
        )
        with request.urlopen(req, timeout=20) as resp:
            body = json.loads(resp.read().decode("utf-8"))
            if not body.get("ok"):
                raise SystemExit(f"Telegram API error: {body}")
    print("Telegram update notification sent.")


def main():
    stage = sys.argv[1] if len(sys.argv) > 1 else ""
    if stage == "validate":
        validate(sys.argv[2] if len(sys.argv) > 2 else "")
    elif stage == "build":
        build()
    elif stage == "verify":
        verify()
    elif stage == "notes":
        notes()
    elif stage == "manifest":
        manifest()
    elif stage == "release":
        release()
    elif stage == "notify":
        notify()
    else:
        raise SystemExit(
            "Usage: release.py {validate|build|verify|notes|manifest|release|notify}"
        )


if __name__ == "__main__":
    main()
