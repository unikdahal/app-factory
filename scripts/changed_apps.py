#!/usr/bin/env python3
"""Print the apps a change touches, as JSON for a GitHub Actions matrix.

Usage: changed_apps.py <base-ref>   or   changed_apps.py --all
A change to shared code builds two apps as a spot check, because building all of them costs minutes.
"""
import json
import pathlib
import subprocess
import sys

ROOT = pathlib.Path(__file__).resolve().parent.parent
SHARED = ("core/", "gradle/", "build.gradle.kts", "settings.gradle.kts", "gradle.properties", ".github/workflows/ci.yml")


def all_apps():
    return sorted(p.name for p in (ROOT / "apps").iterdir() if p.is_dir() and not p.name.startswith("_"))


def pick(files, apps):
    touched = {f.split("/")[1] for f in files if f.startswith("apps/") and f.count("/") >= 2}
    chosen = {a for a in touched if a in apps}
    if any(f.startswith(SHARED) for f in files):
        chosen.update(apps[:2])
    return sorted(chosen)


def main():
    apps = all_apps()
    if sys.argv[1] == "--all":
        print(json.dumps(apps))
        return
    out = subprocess.run(["git", "diff", "--name-only", f"{sys.argv[1]}...HEAD"],
                         cwd=ROOT, check=True, capture_output=True, text=True).stdout
    print(json.dumps(pick(out.split(), apps)))


if __name__ == "__main__":
    main()
