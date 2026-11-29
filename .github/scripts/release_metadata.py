#!/usr/bin/env python3
"""Release metadata for Morphe.

Morphe reads a source from three files on the default branch:

* ``patches-bundle.json``: the latest release. Morphe downloads ``download_url`` and treats
  ``created_at`` as a UTC time. If the file points at a release whose ``.mpp`` does not exist
  yet, every update check fails and the source shows "Metadata N/A".
* ``CHANGELOG.md``: what changed since the installed version, read from headings such as
  ``## [4.8.3](compare-url) (2026-11-29)``.
* ``patches-list.json``: the patch list of the latest release.

So these files must only change on ``main`` after the release asset is published. The release
workflow calls ``publish`` once the GitHub release exists; nobody edits them by hand.

Usage:
  release_metadata.py notes VERSION
  release_metadata.py publish VERSION OWNER/REPO NOTES_FILE PATCHES_LIST TARGET_DIR
"""

from __future__ import annotations

import json
import re
import shutil
import subprocess
import sys
from datetime import datetime, timezone
from pathlib import Path

RELEASE_NOTES_FILE = Path("RELEASE_NOTES.md")
BUNDLE_FILE = "patches-bundle.json"
CHANGELOG_FILE = "CHANGELOG.md"
PATCHES_LIST_FILE = "patches-list.json"


def _git(*args: str) -> str:
    return subprocess.run(["git", *args], check=True, capture_output=True, text=True).stdout.strip()


def _previous_tag(version: str) -> str | None:
    try:
        return _git("describe", "--tags", "--abbrev=0", "--match", "v*", f"v{version}^") or None
    except subprocess.CalledProcessError:
        return None


def notes(version: str) -> str:
    """Release notes for ``version``: RELEASE_NOTES.md when it is about this version."""
    if RELEASE_NOTES_FILE.is_file():
        text = RELEASE_NOTES_FILE.read_text(encoding="utf-8-sig").strip()
        if text and re.search(rf"(?<![\d.]){re.escape(version)}(?![\d.])", text):
            return text + "\n"

    # Older releases kept their notes in patches-bundle.json of the tagged commit.
    bundle = Path(BUNDLE_FILE)
    if bundle.is_file():
        try:
            data = json.loads(bundle.read_text(encoding="utf-8-sig"))
            if str(data.get("version")) == version and str(data.get("description", "")).strip():
                return str(data["description"]).strip() + "\n"
        except json.JSONDecodeError:
            pass

    previous = _previous_tag(version)
    log_range = f"{previous}..v{version}" if previous else f"v{version}"
    try:
        subjects = _git("log", "--no-merges", "--format=%s", log_range).splitlines()
    except subprocess.CalledProcessError:
        subjects = []
    subjects = [s for s in subjects if s and not s.startswith("chore(release)")]
    bullets = "\n".join(f"* {s}" for s in subjects) or "* Maintenance release."
    return f"### Changes (v{version})\n\n{bullets}\n"


def _changelog_entry(version: str, repo: str, body: str, previous: str | None, day: str) -> str:
    if previous:
        heading = f"## [{version}](https://github.com/{repo}/compare/{previous}...v{version}) ({day})"
    else:
        heading = f"## [{version}](https://github.com/{repo}/releases/tag/v{version}) ({day})"
    return f"{heading}\n\n{body.strip()}\n"


def _prepend_changelog(path: Path, entry: str, version: str) -> None:
    existing = path.read_text(encoding="utf-8-sig") if path.is_file() else ""
    if re.search(rf"^#{{1,3}}\s+\[{re.escape(version)}\]", existing, re.MULTILINE):
        return
    path.write_text(entry + "\n" + existing, encoding="utf-8")


def publish(version: str, repo: str, notes_file: str, patches_list: str, target_dir: str) -> None:
    target = Path(target_dir)
    body = Path(notes_file).read_text(encoding="utf-8-sig").strip()
    now = datetime.now(timezone.utc)

    bundle = {
        # UTC without an offset, which is how Morphe reads it.
        "created_at": now.strftime("%Y-%m-%dT%H:%M:%S"),
        "description": body + "\n",
        "download_url": f"https://github.com/{repo}/releases/download/v{version}/patches-{version}.mpp",
        "signature_download_url": "",
        "version": version,
    }
    (target / BUNDLE_FILE).write_text(
        json.dumps(bundle, ensure_ascii=False, indent=2) + "\n", encoding="utf-8"
    )

    source_list = Path(patches_list)
    if source_list.is_file():
        shutil.copyfile(source_list, target / PATCHES_LIST_FILE)

    entry = _changelog_entry(version, repo, body, _previous_tag(version), now.strftime("%Y-%m-%d"))
    _prepend_changelog(target / CHANGELOG_FILE, entry, version)


def main(argv: list[str]) -> int:
    if len(argv) >= 2 and argv[0] == "notes":
        sys.stdout.write(notes(argv[1]))
        return 0
    if len(argv) == 6 and argv[0] == "publish":
        publish(*argv[1:])
        return 0
    sys.stderr.write(__doc__ or "")
    return 2


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))
