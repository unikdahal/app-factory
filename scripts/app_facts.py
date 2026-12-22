#!/usr/bin/env python3
"""Write the facts for Play Console's forms from the finished build, not from memory.

Usage: app_facts.py <slug> <output of "aapt2 dump badging" for the release APK> [file.aab]
It lists facts only. The owner decides and submits every answer: docs/CONSOLE.md.
"""
import pathlib
import re
import sys

from check_app import ROOT, audience_of, check, listing

# Permissions that Google's ads software and the libraries under it are known to add. Anything else needs a reason.
FROM_ADS = {
    "android.permission.INTERNET": "ads and consent",
    "android.permission.ACCESS_NETWORK_STATE": "ads and consent",
    "android.permission.WAKE_LOCK": "background work of the ads software",
    "android.permission.RECEIVE_BOOT_COMPLETED": "background work of the ads software",
    "android.permission.FOREGROUND_SERVICE": "background work of the ads software",
    "android.permission.ACCESS_ADSERVICES_AD_ID": "ads",
    "android.permission.ACCESS_ADSERVICES_ATTRIBUTION": "ads",
    "android.permission.ACCESS_ADSERVICES_TOPICS": "ads",
    "com.google.android.gms.permission.AD_ID": "advertising ID, used by the ads software",
}


def facts(slug, badging, bundle=None):
    text = pathlib.Path(badging).read_text(encoding="utf-8", errors="replace")  # other languages can hold broken bytes
    package = re.search(r"^package: name='([^']+)'", text, re.M).group(1)
    sdk = {k: re.search(rf"^{k}:'(\d+)'", text, re.M).group(1) for k in ("(?:minSdk|sdk)Version", "targetSdkVersion")}
    perms = sorted(set(re.findall(r"^uses-permission(?:-sdk-\d+)?: name='([^']+)'", text, re.M)))
    audience = audience_of(slug)
    ad_id = "com.google.android.gms.permission.AD_ID" in perms
    lines = [f"# Facts for Play Console: {listing(slug, 'title.txt')}", "",
             "Read from the release build. The owner decides every answer.", "",
             "| Fact | From the build |", "| --- | --- |",
             f"| Package | `{package}` |",
             f"| Android versions | API {sdk['(?:minSdk|sdk)Version']} and later, target {sdk['targetSdkVersion']} |"]
    if bundle:
        lines.append(f"| Bundle size | {pathlib.Path(bundle).stat().st_size / 1e6:.1f} MB before Google splits it per phone |")
    lines += [f"| Audience in the code | {audience} |",
              "| Ads | Yes: Google AdMob, one banner and spaced full-screen ads |",
              f"| Advertising ID permission | {'In the build' if ad_id else 'Not in the build'} |",
              "| Sign-in | None in the shared code |",
              "| Data our code sends | None in the shared code. Check anything this app added |",
              "| Data the ads software sends | Approximate location from the IP address, app interactions, diagnostics, device IDs"
              " ([Google's page](https://developers.google.com/admob/android/privacy/play-data-disclosure)) |", "",
              "| Permission in the build | Why |", "| --- | --- |"]
    unknown = []
    for perm in perms:
        why = FROM_ADS.get(perm)
        if perm.startswith(package + "."):
            why = "private to this app, added by AndroidX"
        if not why:
            why = "**Explain this one**"
            unknown.append(perm)
        lines.append(f"| `{perm}` | {why} |")
    todo = check(slug, store=True)
    lines += ["", "**Still missing for the store:**" if todo else "**Store checks:** all passed", *[f"- {t}" for t in todo], ""]
    problems = []
    if audience == "child" and ad_id:
        problems.append("a child app still has the AD_ID permission in its release build")
    if any("LOCATION" in p or p == "android.permission.READ_PHONE_STATE" for p in perms):
        problems.append("the build asks for location or phone state, see docs/PUBLISH.md step 6")
    return "\n".join(lines), unknown, problems


if __name__ == "__main__":
    if len(sys.argv) < 3:
        sys.exit(__doc__)
    report, strange, bad = facts(*sys.argv[1:4])
    print(report)
    for item in strange:
        print(f"::warning title=Permission to explain::{sys.argv[1]}: {item}", file=sys.stderr)
    for item in bad:
        print(f"::error title=Release build::{sys.argv[1]}: {item}", file=sys.stderr)
    sys.exit(1 if bad else 0)
