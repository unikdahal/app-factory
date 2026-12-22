#!/usr/bin/env python3
"""Write site/privacy/<slug>.html from the app's name and SPEC.md.

Usage: make_privacy.py <slug> <support-email> [--audience general|mixed|child]
Without --audience it uses the profile that the app's code sets. If both are there, they have to agree.
The developer name comes from the heading in site/index.html.
Read the result before you publish it: it must match what the app really does.
"""
import argparse
import datetime
import html
import pathlib
import re
import sys

from check_app import audience_of

ROOT = pathlib.Path(__file__).resolve().parent.parent

PAGE = """<!doctype html>
<html lang="en"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1">
<meta name="audience" content="{audience}">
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
{ads}
<h2>Deleting your data</h2>
<p>Delete items in the app, clear the app's storage in Android settings, or uninstall the app.</p>
<h2>Children</h2>
{children}
<h2>Contact</h2>
<p><a href="mailto:{email}">{email}</a></p>
</body></html>
"""

# What Google's ads software sends: https://developers.google.com/admob/android/privacy/play-data-disclosure
# What child treatment changes: https://developers.google.com/admob/android/targeting
ADS = {
    "general": """<h2>Ads</h2>
<p>{name} shows ads from Google AdMob. To show ads, measure them and prevent fraud, Google's ads software collects and shares your
approximate location (from your IP address), how you use the app and its ads, diagnostic information, and device identifiers such as
the advertising ID. This data is encrypted while it is sent. Google decides how long it keeps it. See <a href="https://policies.google.com/technologies/partner-sites">how Google uses this information</a>.</p>
<p>Where the law asks for it, the app asks for your consent first. You can change your answer in the app under More, Ad privacy choices.
You can also reset or delete your advertising ID in your phone's settings.</p>""",
    "mixed": """<h2>Ads</h2>
<p>{name} is made for children and older people, and shows ads from Google AdMob. When you first open the app, it asks for a birth date.
The app uses the date once to work out an age group and keeps only the group, on your phone. Neither is sent to the developer.
No ad is requested before the question is answered.</p>
<p><b>Under 13:</b> ads are requested with Google's child treatment. They are not personalised, they are limited to ads rated for
general audiences, and the advertising ID is not sent. <b>13 to 17:</b> ads are requested with Google's teen treatment and the same
rating limit. <b>18 and over:</b> where the law asks for it, the app asks for your consent first, and ads can be personalised if you allow it.
You can change your answer in the app under More, Ad privacy choices.</p>
<p>To show ads, measure them and prevent fraud, Google's ads software collects and shares your approximate location (from your IP address),
how you use the app and its ads, diagnostic information and device identifiers. For adults these include the advertising ID, which you can
reset or delete in your phone's settings. This data is encrypted while it is sent. Google decides how long it keeps it.
See <a href="https://policies.google.com/technologies/partner-sites">how Google uses this information</a>.</p>""",
    "child": """<h2>Ads</h2>
<p>{name} is made for children, and shows ads from Google AdMob. Every ad is requested with Google's child treatment. Ads are not
personalised and are limited to ads rated for general audiences. The app does not have permission to read the advertising ID and does not send it.</p>
<p>To show ads, measure them and prevent fraud, Google's ads software collects and shares approximate location (from the IP address),
how the app and its ads are used, diagnostic information and device identifiers other than the advertising ID. This data is encrypted while
it is sent. Google decides how long it keeps it.
See <a href="https://policies.google.com/technologies/partner-sites">how Google uses this information</a>.</p>""",
}
CHILDREN = {
    "general": "<p>{name} is not made for children.</p>",
    "mixed": """<p>{name} can be used by children. It has no accounts, chat or public sharing, and the developer receives no personal information
from anyone. Ads for children and for anyone whose age isn't known follow the rules above. Parents can write to the address below with any question.</p>""",
    "child": """<p>{name} is made for children. It has no accounts, chat or public sharing, and the developer receives no personal information.
Links that leave the app are behind a question for a grown-up. Parents can write to the address below with any question.</p>""",
}


def main(slug, email, audience=None):
    app = ROOT / "apps" / slug
    in_code = audience_of(slug)
    if audience and audience != in_code:
        sys.exit(f"--audience is {audience}, but the app's code sets {in_code}. Fix AdConfig or the option first")
    audience = in_code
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
    shown = html.escape(name)
    out.write_text(PAGE.format(name=shown, audience=audience, ads=ADS[audience].format(name=shown),
                               children=CHILDREN[audience].format(name=shown),
                               developer=heading.group(1).strip(), email=html.escape(email), permissions=html.escape(permissions),
                               date=f"{today.day} {today:%B %Y}"), encoding="utf-8")
    print(f"Wrote {out.relative_to(ROOT)}. Read it, then publish it.")


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("slug")
    parser.add_argument("email")
    parser.add_argument("--audience", choices=sorted(ADS))
    args = parser.parse_args()
    main(args.slug, args.email, args.audience)
