#!/usr/bin/env python3
"""Write site/privacy/<slug>.html from the app's name and SPEC.md.

Usage: make_privacy.py <slug> <support-email>
The developer name comes from the heading in site/index.html.
Read the result before you publish it: it must match what the app really does.
It says the app isn't made for children. If that isn't true, read docs/PUBLISH.md first.
"""
import datetime
import html
import pathlib
import re
import sys

ROOT = pathlib.Path(__file__).resolve().parent.parent

PAGE = """<!doctype html>
<html lang="en"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1">
<title>Privacy policy: {name}</title>
<style>body{{font:16px/1.6 system-ui,sans-serif;max-width:40rem;margin:2rem auto;padding:0 1rem}}</style></head><body>
<h1>Privacy policy: {name}</h1>
<p>Last updated {date}. {name} is made by {developer}.</p>
<h2>What the app keeps</h2>
<p>What you type or create in {name} is stored on your phone. The developer has no account system or server and never receives it.
If Android backup is on, Google may keep a copy in your own Google account.
It stays until you delete it.</p>
<h2>Permissions</h2>
<p>{permissions}</p>
<h2>Ads</h2>
<p>{name} shows ads from Google AdMob. To show ads, measure them and prevent fraud, Google's ads software collects and shares your
approximate location (from your IP address), how you use the app and its ads, diagnostic information, and device identifiers such as
the advertising ID. This data is encrypted while it is sent. Google decides how long it keeps it. See <a href="https://policies.google.com/technologies/partner-sites">how Google uses this information</a>.</p>
<p>Where the law asks for it, the app asks for your consent first. You can change your answer in the app under More, Ad privacy choices.
You can also reset or delete your advertising ID in your phone's settings.</p>
<h2>Deleting your data</h2>
<p>Delete items in the app, clear the app's storage in Android settings, or uninstall the app.</p>
<h2>Children</h2>
<p>{name} is not made for children.</p>
<h2>Contact</h2>
<p><a href="mailto:{email}">{email}</a></p>
</body></html>
"""


def main(slug, email):
    app = ROOT / "apps" / slug
    name = (app / "listing/en-US/title.txt").read_text(encoding="utf-8").strip()
    match = re.search(r"^- Permissions: (.+)$", (app / "SPEC.md").read_text(encoding="utf-8"), re.M)
    if not match:
        sys.exit("SPEC.md needs a line that starts with '- Permissions: '")
    listed = match.group(1).strip().rstrip(".")
    permissions = ("The app asks for no special permissions." if listed.lower() == "none"
                   else f"The app asks for: {listed}. It uses this only for the feature you start.")
    heading = re.search(r"<h1>(.+?)</h1>", (ROOT / "site/index.html").read_text(encoding="utf-8"))
    if not heading or "YOUR DEVELOPER NAME" in heading.group(1):
        sys.exit("Put the developer name in the heading of site/index.html first")
    out = ROOT / "site/privacy" / f"{slug}.html"
    out.parent.mkdir(parents=True, exist_ok=True)
    today = datetime.date.today()
    out.write_text(PAGE.format(name=html.escape(name), developer=heading.group(1).strip(), email=html.escape(email), permissions=html.escape(permissions),
                               date=f"{today.day} {today:%B %Y}"), encoding="utf-8")
    print(f"Wrote {out.relative_to(ROOT)}. Read it, then publish it.")


if __name__ == "__main__":
    if len(sys.argv) != 3:
        sys.exit(__doc__)
    main(sys.argv[1], sys.argv[2])
