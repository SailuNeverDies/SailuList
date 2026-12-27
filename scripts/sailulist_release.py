"""Prepare a website update locally. Deployment is a separate decision."""

import argparse
import hashlib
import json
import os
from pathlib import Path
import re
import shutil
import subprocess
from datetime import datetime, timezone


SITE = Path(__file__).resolve().parents[1] / "website"


def inspect_apk(path, tools):
    aapt = tools / ("aapt.exe" if os.name == "nt" else "aapt")
    info = subprocess.check_output([aapt, "dump", "badging", path], encoding="utf-8")
    package = dict(re.findall(r"(\w+)='([^']*)'", info.splitlines()[0]))
    version = package["versionName"]
    if not re.fullmatch(r"(?:0|[1-9][0-9]*)(?:\.(?:0|[1-9][0-9]*)){2}", version):
        raise SystemExit("Expected a stable major.minor.patch version.")
    certs = subprocess.check_output(
        ["java", "-jar", tools / "lib/apksigner.jar", "verify", "--print-certs", path],
        encoding="utf-8",
    )
    signers = set(re.findall(r"certificate SHA-256 digest: ([0-9a-fA-F]{64})", certs))
    if not signers:
        raise SystemExit("No signing certificate found.")
    return package["name"], signers, int(package["versionCode"]), version


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("apk", type=Path)
    parser.add_argument("--tools", type=Path, required=True, help="Android SDK build-tools version directory")
    parser.add_argument("--announcement", required=True)
    parser.add_argument("--notes", type=Path, required=True, help="UTF-8 Markdown release notes")
    args = parser.parse_args()
    feed = SITE / "updates.json"
    history = json.loads(feed.read_text(encoding="utf-8"))
    releases = SITE / "releases"
    previous = SITE / "SailuList.apk"
    if history:
        last = history[0]["version"]
        if not re.fullmatch(r"[0-9]+\.[0-9]+\.[0-9]+", last):
            parser.error("Invalid previous release version.")
        previous = releases / f"SailuList-{last}.apk"
    name, signers, code, version = inspect_apk(args.apk, args.tools)
    old_name, old_signers, old_code, old_version = inspect_apk(previous, args.tools)
    if name != old_name or signers != old_signers:
        parser.error("Package or signing certificate differs from the previous APK.")
    if code <= old_code or tuple(map(int, version.split("."))) <= tuple(map(int, old_version.split("."))):
        parser.error("Both versionCode and versionName must increase.")
    announcement = args.announcement.strip()
    body = args.notes.read_text(encoding="utf-8-sig").strip()
    if not body or not announcement or len(announcement.encode("utf-16-le")) > 480:
        parser.error("Supply release notes and an announcement of up to 240 UTF-16 units.")
    size = args.apk.stat().st_size
    if not 0 < size <= 512 * 1024 * 1024:
        parser.error("Invalid APK size.")
    with args.apk.open("rb") as apk:
        digest = hashlib.file_digest(apk, "sha256").hexdigest()
    history.insert(0, dict(version=version, announcement=announcement, body=body,
                           publishedAt=datetime.now(timezone.utc).isoformat(), size=size,
                           digest="sha256:" + digest))
    data = (json.dumps(history[:25], ensure_ascii=False, indent=2) + "\n").encode()
    if len(data) >= 512 * 1024:
        parser.error("Reduce release notes to keep the feed below 512 KiB.")
    releases.mkdir(exist_ok=True)
    target = releases / f"SailuList-{version}.apk"
    with args.apk.open("rb") as source, target.open("xb") as output:
        shutil.copyfileobj(source, output)
    feed.write_bytes(data)
    print(f"Prepared {target} and {feed}. Nothing was deployed.")


if __name__ == "__main__":
    main()
