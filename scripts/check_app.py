#!/usr/bin/env python3
"""Check an app against the store limits and our own rules before it is uploaded.

Usage: check_app.py <slug> [--store] [--live]
  (none)   spec, permissions and what an audience under 13 needs
  --store  also listing texts and pictures (before a closed test)
  --live   also real AdMob IDs (before production)
"""
import difflib
import pathlib
import re
import struct
import sys

ROOT = pathlib.Path(__file__).resolve().parent.parent
ALLOWED_PERMISSIONS = {"android.permission.POST_NOTIFICATIONS", "android.permission.VIBRATE"}
HYPE = re.compile(r"#1\b|\b(best|free|no\.? ?1|top|new|sale|popular|million|\d+% off)\b", re.I)
TEST_PUBLISHER = "3940256099942544"

AD_ID = "com.google.android.gms.permission.AD_ID"
AUDIENCES = {"CHILD_DIRECTED": "child", "MIXED_AUDIENCE": "mixed", "GENERAL": "general"}


def audience_of(slug):
    """The profile in the app's AdConfig. An app that sets none is for a general audience, as in core/ui."""
    code = "\n".join(p.read_text(encoding="utf-8") for p in sorted((ROOT / "apps" / slug / "app/src/main").rglob("*.kt")))
    found = {AUDIENCES[name] for name in re.findall(r"AudienceProfile\.(\w+)", code) if name in AUDIENCES}
    if len(found) > 1:
        sys.exit(f"{slug} names more than one AudienceProfile: {', '.join(sorted(found))}. An app has exactly one")
    return found.pop() if found else "general"


def manifest_permissions(text):
    """(asked for, removed with tools:node), without comments."""
    asked, removed = set(), set()
    for tag in re.findall(r"<uses-permission\b[^>]*>", re.sub(r"<!--.*?-->", "", text, flags=re.S)):
        name = re.search(r'android:name="([^"]+)"', tag)
        if name:
            (removed if re.search(r'tools:node="remove"', tag) else asked).add(name.group(1))
    return asked, removed


def png_size(path):
    head = path.read_bytes()[:24]
    if head[:8] != b"\x89PNG\r\n\x1a\n":
        return None
    return struct.unpack(">II", head[16:24])


def listing(slug, name):
    path = ROOT / "apps" / slug / "listing/en-US" / name
    return path.read_text(encoding="utf-8").strip() if path.exists() else ""


def check(slug, store=False, live=False):
    app = ROOT / "apps" / slug
    if not app.is_dir() or slug.startswith("_"):
        return [f"apps/{slug} doesn't exist"]
    bad = []

    if "TODO" in (app / "SPEC.md").read_text(encoding="utf-8"):
        bad.append("SPEC.md still has a TODO")
    left = [str(p.relative_to(ROOT)) for p in app.rglob("*")
            if p.is_file() and p.suffix in {".kt", ".kts", ".xml"} and "build" not in p.relative_to(app).parts and re.search(r"__[A-Z]+__", p.read_text(encoding="utf-8"))]
    bad += [f"{p} still has a template placeholder" for p in left]
    manifest = (app / "app/src/main/AndroidManifest.xml").read_text(encoding="utf-8")
    asked, removed = manifest_permissions(manifest)
    audience = audience_of(slug)
    if audience == "child" and AD_ID not in removed:
        bad.append(f'AndroidManifest.xml: an app for children must remove {AD_ID} with tools:node="remove"')
    for perm in sorted(asked):
        if perm not in ALLOWED_PERMISSIONS:
            bad.append(f"permission {perm}: remove it, or add it to ALLOWED_PERMISSIONS after reading docs/POLICY.md")

    if store or live:
        if not re.search(r"^- Permissions: .+$", (app / "SPEC.md").read_text(encoding="utf-8"), re.M):
            bad.append("SPEC.md needs a line that starts with '- Permissions: ', the privacy page is made from it")
        walk = app / "shots.txt"
        steps = walk.read_text(encoding="utf-8") if walk.exists() else ""
        if "TODO" in steps or len(re.findall(r"^shot ", steps, re.M)) < 4:
            bad.append("shots.txt needs a walk with at least 4 shots, see scripts/phone_run.py")
        if not re.search(r"^restart$", steps, re.M):
            bad.append("shots.txt never restarts the app, so nothing proves that work is kept")
        limits = {"title.txt": 30, "short_description.txt": 80, "full_description.txt": 4000}
        for name, limit in limits.items():
            text = listing(slug, name)
            if not text or "TODO" in text:
                bad.append(f"listing {name} is empty or still has a TODO")
            elif len(text) > limit:
                bad.append(f"listing {name} has {len(text)} characters, the limit is {limit}")
        for name in ("title.txt", "short_description.txt"):
            hit = HYPE.search(listing(slug, name))
            if hit:
                bad.append(f"listing {name} uses \"{hit.group()}\": Play's metadata policy bars words about ranking, price and promotion")
        images = app / "listing/en-US/images"
        for name, want in {"icon.png": (512, 512), "featureGraphic.png": (1024, 500)}.items():
            got = png_size(images / name) if (images / name).exists() else None
            if got != want:
                bad.append(f"images/{name} must be a {want[0]}x{want[1]} PNG, found {got}")
        feature = images / "featureGraphic.png"
        if feature.exists() and feature.read_bytes()[25] in (4, 6):
            bad.append("images/featureGraphic.png has transparency, Play wants a PNG without it")
        shots = list((images / "phoneScreenshots").glob("*.png"))
        if len(shots) < 4:
            bad.append(f"{len(shots)} phone screenshots, want at least 4. Look at the ones on branch shots/{slug}, then copy them in")
        elif len(shots) > 8:
            bad.append(f"{len(shots)} phone screenshots, Play takes 8 at most")
        for shot in shots:
            size = png_size(shot)
            if not size or min(size) < 1080 or max(size) > 3840 or max(size) > 2.3 * min(size):
                bad.append(f"phoneScreenshots/{shot.name} is {size}, want at least 1080 px wide and at most 2.3 times as tall")
            elif shot.read_bytes()[25] in (4, 6):
                bad.append(f"phoneScreenshots/{shot.name} has transparency, Play wants a PNG without it")
        strings = (app / "app/src/main/res/values/strings.xml").read_text(encoding="utf-8")
        if "YOUR-SITE" in strings:
            bad.append("strings.xml: privacy_url still points at YOUR-SITE")
        page = ROOT / "site/privacy" / f"{slug}.html"
        if not page.exists():
            bad.append(f"site/privacy/{slug}.html is missing, run scripts/make_privacy.py {slug}")
        elif f'name="audience" content="{audience}"' not in page.read_text(encoding="utf-8"):
            bad.append(f"site/privacy/{slug}.html was written for another audience, the code says {audience}: run make_privacy.py again")
        mine = listing(slug, "full_description.txt")
        for other in sorted((ROOT / "apps").iterdir()):
            if other.name == slug or other.name.startswith("_") or not other.is_dir():
                continue
            ratio = difflib.SequenceMatcher(None, mine, listing(other.name, "full_description.txt")).ratio()
            if mine and ratio > 0.6:
                bad.append(f"full description is {ratio:.0%} the same as {other.name}: risk of a repetitive content strike")

    if live:
        ads = dict(line.split("=", 1) for line in (app / "ads.properties").read_text().splitlines()
                   if "=" in line and not line.startswith("#"))
        for key, shape in {"appId": r"ca-app-pub-\d{16}~\d+", "bannerUnit": r"ca-app-pub-\d{16}/\d+",
                           "interstitialUnit": r"ca-app-pub-\d{16}/\d+"}.items():
            value = ads.get(key, "").strip()
            if not re.fullmatch(shape, value) or TEST_PUBLISHER in value:
                bad.append(f"ads.properties: {key} needs your own AdMob ID")
    return bad


if __name__ == "__main__":
    if len(sys.argv) < 2 or sys.argv[1].startswith("-"):
        sys.exit(__doc__)
    problems = check(sys.argv[1], "--store" in sys.argv, "--live" in sys.argv)
    print("\n".join(f"- {p}" for p in problems) or f"{sys.argv[1]}: all checks passed")
    sys.exit(1 if problems else 0)
