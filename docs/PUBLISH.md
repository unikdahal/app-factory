# Publish an app on Google Play

Start here when an app is built. This page covers everything between a green build and a public app, in order. Follow it once per app.

Google's rules were read on Google's own pages on 22 Dec 2026, and each rule links to its page. Rules change, so open the link before you rely on a number.

**Who does what**
- **Agent:** any coding agent, or a person doing the same work. Writes files in this repo and opens a pull request.
- **Owner:** the person whose Play and AdMob accounts these are. Everything that signs, declares, pays, accepts terms, uploads or publishes.
- An agent never fills in a Play Console form, ticks a declaration, or writes an answer as if the owner had given it.

**Other pages:** one-time account setup is in [SETUP.md](SETUP.md), the never-do list in [POLICY.md](POLICY.md), the tester kit in [TESTERS.md](TESTERS.md), and the blank answer sheet for Google's forms in [CONSOLE.md](CONSOLE.md).

## The whole path

| # | Step | Agent | Owner |
| --- | --- | --- | --- |
| 1 | Decide who the app is for | Suggests, with reasons | Decides |
| 2 | Store texts | Writes | Reads and corrects |
| 3 | Icon, feature graphic, screenshots, video | Makes the first two, takes the screenshots in CI | Looks at them |
| 4 | Category, tags, contact details | Suggests | Enters |
| 5 | Privacy policy | Generates the page | Checks and puts it online |
| 6 | App content forms | `facts.md` lists them from the build | Answers and submits |
| 7 | Signed bundle, version, release notes | Checks and writes notes | Runs the release |
| 8 | Closed test, then production access | Drafts messages, fixes problems | Finds testers, applies |
| 9 | AdMob and app-ads.txt | Puts the IDs in the file | Creates them, verifies the app |
| 10 | Review and launch | Fixes what Google reports | Submits, publishes |
| 11 | After launch | Watches for deadlines, ships fixes | Reads the Console and AdMob |

Our apps are free and earn from ads only. Set the price to Free, and add no in-app products. A free app [can never be changed to a paid one](https://support.google.com/googleplay/android-developer/answer/6334373).

## 1. Decide who the app is for
Do this first, because it changes the ads, the pictures and the privacy page. Google offers these [age groups](https://support.google.com/googleplay/android-developer/answer/9867159): 5 and under, 6 to 8, 9 to 12, 13 to 15, 16 to 17, 18 and over.

- Pick only groups the app was really designed for. Google says not to pick all ages just so that everyone can get the app.
- **Any group under 13 brings in the Families policy.** Read [Apps that children use](#apps-that-children-use) before going on. Then set the audience in the app's `AdConfig`.
- Leaving children out isn't enough if the listing looks childish. Google may reject an app that says 13 and over but shows "youthful animation or young characters".
- Google says 13 to 17 can also count as children in some countries. The owner checks the countries the app will be in.

Write the suggestion and the reason in the pull request. The owner makes the decision.

## 2. Store texts
Files are in `apps/<slug>/listing/en-US/`. The rules are in Google's [metadata policy](https://support.google.com/googleplay/android-developer/answer/9898842).

| File | Limit | What goes in |
| --- | --- | --- |
| `title.txt` | 30 characters | The name, plus the main search words if they fit |
| `short_description.txt` | 80 | What it does and for whom, in one sentence |
| `full_description.txt` | 4,000. Aim for 1,200 to 2,000 | See the outline below |
| `changelogs/default.txt` | [500](https://support.google.com/googleplay/android-developer/answer/9859348) | What changed in this version |
| `video.txt` (optional) | One YouTube address | See step 3 |

**Outline for the full description**
1. Two lines with the main job, in words a person would search for.
2. What you can do with it: short paragraphs or a few plain bullets.
3. What it doesn't do, so nobody installs it for the wrong reason.
4. Works offline, where the data is kept, and that the app shows ads.

**Not allowed or risky**
- Ranking or price words such as best, #1, top, new, free, sale or a number of downloads. No emoji, no ALL CAPS, no rows of symbols.
- Lists of keywords, comparisons with other brands, and quotes from unnamed users.
- Another app's name, or a feature the app doesn't have yet. Google rejects listings that don't match the app.
- Text reused from another app of ours. `check_app.py` stops at 60% similarity.

Before settling on a title, search Google Play and the web for it, and drop it if another app or brand uses it.

**Other languages:** copy the `en-US` folder to the new language code and translate all of it, words on pictures included. Only do this when someone who speaks the language has read it.

## 3. Pictures and video
Sizes are from Google's [asset page](https://support.google.com/googleplay/android-developer/answer/9866151) and [icon page](https://developer.android.com/distribute/google-play/resources/icon-design-specifications). Everything goes in `listing/en-US/images/`.

| Asset | File or folder | Google's rule | Who |
| --- | --- | --- | --- |
| Icon | `icon.png` | Required. 512x512, 32-bit PNG, 1,024 KB at most, full square | Agent |
| Feature graphic | `featureGraphic.png` | Required. 1024x500, JPEG or PNG without transparency | Agent |
| Phone screenshots | `phoneScreenshots/` | Required: 2 to 8. PNG without transparency or JPEG, 8 MB at most, sides 320 to 3,840 px, long side at most 2.3 times the short one | Agent, from CI |
| 7-inch tablet | `sevenInchScreenshots/` | Optional. At least 4, sides 1,080 to 7,680 px, 16:9 or 9:16 | Owner, if they have one |
| 10-inch tablet | `tenInchScreenshots/` | Same | Owner, if they have one |
| Foldable | In Play Console | Optional. 3 to 8, special shapes, needs an emulator | Skip at first |
| Video | `video.txt` | Optional | Skip at first |

**Icon:** fill the whole square. Google rounds the corners and adds the shadow, so don't draw either. No text about ranking or price.

**Feature graphic:** show what the app is for. Keep the important part in the middle, don't repeat the icon, and avoid plain white, black or dark grey backgrounds. No picture of a phone, no store badges.

**Phone screenshots**
- CI takes them. It installs the shrunk release build on an emulator, plays `apps/<slug>/shots.txt`, and puts the pictures on the branch `shots/<slug>` at 1080x1920 without transparency. The steps are explained at the top of `scripts/phone_run.py`.
- The agent looks at each one and copies the best four to eight to `phoneScreenshots/`. Captures from a real phone are just as good, and the points below are for those.
- Our target is four pictures at 1080x1920 or larger, exactly 9:16. That makes the app eligible for larger spots in the store. Games need three.
- Most phones are taller than 9:16. Crop the capture or place it on a plain background. Never stretch it.
- Phones often save captures with a transparency layer. Remove it with `magick mogrify -alpha off *.png` on copies of the files.
- The first three show the app itself, doing its main job with believable, invented data. No empty screens, no real names.
- Turn on Do Not Disturb. No notifications, no network name, full battery and signal.
- A caption is optional, and takes at most 20% of the picture. No "download now", no ranking or price words, no fingers, no phone frames.
- Every picture must come from the real app. Never draw a screen that doesn't exist.

The agent writes alt text for each picture, 140 characters at most, not starting with "image of". The owner pastes it in Play Console.

**Video:** a normal YouTube address, public or unlisted, with ads turned off, no age limit and embedding allowed. Google plays only the first 30 seconds by itself, and wants the real app on screen within 10 seconds.

## 4. Category, tags and contact details
The owner enters these in Play Console, on the app's store settings page.
- **App or game,** then one category. Pick where a person would look for it, not where there are fewer rivals. The [list of categories](https://support.google.com/googleplay/android-developer/answer/9859673) has 33 for apps and 17 for games.
- **Tags:** five at most. Someone who has never seen the app should understand why each one fits.
- **Email:** required, and public. Use the address made for the apps, not a personal one.
- **Website:** Google calls it optional, but we need it. AdMob finds `app-ads.txt` through this address.
- **Phone:** optional here. The account's own public details are a separate matter, see `SETUP.md`.

## 5. Privacy policy
Every app needs one, even if it collects nothing. It has to be [linked in Play Console and inside the app](https://support.google.com/googleplay/android-developer/answer/9859455).

1. **Agent:** once the owner has put the developer name in `site/index.html` and given a support email, run `python3 scripts/make_privacy.py <slug> <support email>`. Compare each sentence with what the app does.
2. **Owner:** put `site/` online and check that the page opens in a private window, without a sign-in, on https. A PDF isn't accepted.
3. Replace `YOUR-SITE` in the app's `strings.xml`. The link then shows under More in the app.

Google's [list of what it must say](https://support.google.com/googleplay/android-developer/answer/10144311): who the developer is and how to reach them, what data is collected, used and shared and with whom, how it's protected, how long it's kept and how to delete it. It must be titled as a privacy policy. The generated page covers these for an app that stores data on the phone and shows AdMob ads. It reads the audience from the app's code and has a separate text for general, mixed and child apps.

## 6. App content forms
In Play Console, open the App content page and complete everything it lists. **These are the owner's statements to Google.** The agent prepares the facts in [CONSOLE.md](CONSOLE.md), and the owner answers.

| Form | Needed | What to know |
| --- | --- | --- |
| Privacy policy | Every app | The address from step 5 |
| Ads | Every app | Asks whether the app contains ads. A wrong answer can lead to suspension |
| Sign-in details | If any part needs a login | Give Google a way in. Our apps have no login |
| [Content rating](https://support.google.com/googleplay/android-developer/answer/9859655) | Every app | A questionnaire about the content. Unrated apps may be removed. Fill it in again when an update changes an answer |
| [Target audience](https://support.google.com/googleplay/android-developer/answer/9867159) | Every app | The decision from step 1 |
| [Data safety](https://support.google.com/googleplay/android-developer/answer/10787469) | Every app beyond internal testing | Has to include what the ads software collects, not only our own code |
| [Advertising ID](https://support.google.com/googleplay/android-developer/answer/6048248) | Apps for Android 13 and later | Has to match the build. The ads software adds this permission by itself |
| [Financial features](https://support.google.com/googleplay/android-developer/answer/13849271) | Every app | There is a choice for apps with none |
| [Health](https://support.google.com/googleplay/android-developer/answer/14738291) | Every app | There is a choice for apps with none |
| Permissions form | Only with sensitive permissions | Ours should never show it. If it appears, stop and find out why |
| News, government | If the page lists them | If either is true for the app, stop: see `POLICY.md` |
| Trader status | Once per account | See `SETUP.md` |

After the first upload, open the bundle in Play Console and read its list of permissions. Compare it with `SPEC.md`. The ads software can bring in permissions that aren't in our own manifest. If location or phone state is there, don't publish until an agent has explained or removed it.

**Age laws:** Google says some US states and Brazil require apps to handle users' age information, with [California and Brazil starting in January 2027](https://developer.android.com/distribute/age-appropriate-experiences/regional-protections). Google leaves it to each developer to work out [whether a law applies](https://support.google.com/googleplay/android-developer/answer/16569691). The owner decides this before choosing those places.

## 7. Bundle, signing and version
**Checks by the agent**
- The phone run in CI is green. It uses the same shrunk code as the bundle, so it finds crashes that a debug build hides. It isn't a real phone: feel, sound, speed and real ads are for the owner to try.
- `python3 scripts/check_app.py <slug> --store` passes, and CI is green on `main`.
- The package name is final. It can't be changed or used again after the first upload. `com.example` isn't accepted.
- The target Android version meets [Google's current minimum](https://support.google.com/googleplay/android-developer/answer/11926878). The template targets API 36.
- No native code was added. If it was, it needs 64-bit and 16 KB page support ([technical requirements](https://support.google.com/googleplay/android-developer/answer/17492799)).
- The download is small. Over 200 MB, people on mobile data [see a warning](https://support.google.com/googleplay/android-developer/answer/9859372).

**Signing:** Google holds the real signing key. We hold an upload key, which the Release workflow uses. If the upload key is lost, the owner can [ask for a reset](https://support.google.com/googleplay/android-developer/answer/9842756). The key and its password live only in GitHub secrets and the owner's password manager.

**Version:** the Release workflow uses its own run number as the version code, so every new run is higher than the last. Always start a new run. Don't press "Re-run", because that repeats the old number and Google refuses it. Don't rename `release.yml`, because the count may start again from 1.

**First upload (owner):** create the app in Play Console, run Release with `file-only`, and upload the bundle by hand. After that the workflow can upload. The steps are in `SETUP.md`, section 7.

| Target in the Release workflow | Ads | Use |
| --- | --- | --- |
| `file-only` | Test ads | First upload by hand |
| `internal` | Test ads | Quick look on the owner's phone, up to 100 people |
| `closed-test` | Test ads | The 14-day test |
| `production` | Real ads | Public release |

**Release notes:** say what changed for the user, in one to three short lines. For the first version, say what the app does. Never "bug fixes" alone if there is something to name.

**Countries:** the owner picks them. Closed tests [follow the production list](https://support.google.com/googleplay/android-developer/answer/7550024) unless they are separated. Check that every tester's country is on it. The choice must match the trader declaration.

## 8. Closed test and production access
New personal accounts need this for every app: [at least 12 testers, opted in for 14 days in a row](https://support.google.com/googleplay/android-developer/answer/14151465). The messages, log and rhythm are in `TESTERS.md`.

1. **Owner:** make one email list or Google Group and use it for every app. Add a feedback address.
2. Submit the closed test. The [opt-in link](https://support.google.com/googleplay/android-developer/answer/9845334) appears once the test is published.
3. Testers open the link, join, and install from Google Play. Someone who joined the internal test can't get the closed one until they leave it.
4. **Agent:** fix what testers report, and send at least one update during the test.
5. **Owner:** after 14 days, press "Apply for production" and answer from the real log only. Google asks:
   - how you found testers, how they used the app, what they said and how you collected it
   - who the app is for, what makes it useful, and how many installs you expect in the first year
   - what you changed because of the test, and how you decided it was ready
6. Google says an answer usually takes seven days or less. It may ask for more testing.

## 9. AdMob and app-ads.txt
1. **Owner:** in AdMob, [add the app](https://support.google.com/admob/answer/9989980) as not yet listed. Create one banner unit and one interstitial unit.
2. **Agent:** put the three IDs in `apps/<slug>/ads.properties`. They ship inside the app, so they aren't secret. Then run `python3 scripts/check_app.py <slug> --live`.
3. **Owner:** publish [`app-ads.txt`](https://support.google.com/admob/answer/9363762) at the top level of the website, with the publisher ID in it. One file serves all apps. It can take 24 hours to be found.
4. **Owner:** create the consent messages in AdMob under Privacy & messaging.
5. **Owner, once the app is public:** link it to its store page in AdMob, then press [Verify app](https://support.google.com/admob/answer/14538460). A [review](https://support.google.com/admob/answer/10564477) follows, usually two to three days.

Until that review is passed, AdMob shows few ads, so low income in the first days is normal. The owner and testers never tap a real ad. The Google account also needs payment details before AdMob will finish the check.

**Ad placement:** one banner, away from buttons. Full-screen ads only after a finished task, never on opening, on leaving, at the start of a level or before a result is shown. `core/ui` already spaces them out. The ads must also [suit the app's content rating](https://support.google.com/googleplay/android-developer/answer/9857753), and the owner can limit categories in AdMob.

## 10. Review and launch
Before sending the app to Google, the owner installs the closed-test version and goes through it:
- [ ] Opens in a few seconds, on Wi-Fi and in flight mode
- [ ] The main job works, and closing the app loses nothing
- [ ] Privacy policy opens from inside the app
- [ ] Every screenshot and every sentence in the listing matches what is there
- [ ] Test ads show, and none covers a button

Google says some reviews can take [up to seven days, or longer in exceptional cases](https://support.google.com/googleplay/android-developer/answer/9859751). Turn on managed publishing to choose the moment it goes public. A first production release goes to everyone at once. Updates can start with a small percentage.

**Common reasons for rejection**, from [Google's tips](https://support.google.com/googleplay/android-developer/answer/15191715) and its policies:

| Reason | How we avoid it |
| --- | --- |
| The listing promises something the app doesn't do | Compare them line by line, step 10 |
| It crashes, or does too little | Phone check, and [minimum functionality](https://support.google.com/googleplay/android-developer/answer/9898783) |
| Data safety or the privacy page doesn't match the ads software | Facts from the code, `CONSOLE.md` |
| Ranking words, emoji or keyword lists | `check_app.py --store` |
| Pictures that appeal to children in an app for older people | Step 1 |
| Too much like another app, ours included | The "different from my other apps" line in `SPEC.md` |
| Full-screen ads at the wrong moment | Only `Ads.onTaskFinished` |

**If it's rejected:** read the email, find the exact page or sentence it names, fix that, test it, and send a new version. If Google is wrong, the owner can appeal. Don't resend the same version and hope. Google says repeated rejections [can lead to suspension](https://support.google.com/googleplay/android-developer/answer/15191715), and closing an account [removes every app in it](https://support.google.com/googleplay/android-developer/answer/9899234).

## 11. After launch
- **First day:** open the store page signed out, install it, and check the developer details that are shown.
- **Every week:** read reviews and Android vitals. Google may show an app less if more than [1.09% of daily users see a crash or 0.47% see it freeze](https://developer.android.com/google/play/vitals).
- **Every update:** same package name, same upload key, a new workflow run, new release notes. Go through step 6 again if the app collects something new, adds a permission or changes its content.
- **Replies to reviews:** the agent drafts, the owner posts. Never ask for or trade ratings.
- **Every month:** read Google's [deadlines page](https://support.google.com/googleplay/android-developer/table/12921780). From 15 Feb 2027 there are [memory limits](https://support.google.com/googleplay/android-developer/answer/18852573), and code shrinking rules for apps with more than 10 MB of code and games with more than 50 MB.
- **Taking an app down:** unpublishing stops new installs. People who have it keep it.

## Apps that children use
This applies when any age group under 13 is chosen, even beside older ones. The source is the [Families policy](https://support.google.com/googleplay/android-developer/answer/9893335).

**Two kinds of app**

| | Only for children | For children and older people |
| --- | --- | --- |
| Ads software | Only [versions on Google's list](https://support.google.com/googleplay/android-developer/answer/12955712) | Same, for children and anyone whose age isn't known |
| Personalised ads | Never | Never for children or unknown age |
| Advertising ID | [Never sent](https://support.google.com/googleplay/android-developer/answer/11043825), and the permission removed | Not sent until the person is known to be older |
| Age screen | Not needed | [Needed](https://support.google.com/googleplay/android-developer/answer/9285070) |
| Location | No permission, no exact location | Not for children |

**Rules for the ads**
- No full-screen ad when the app opens.
- An ad that interrupts play, rewarded ones included, must be closable after 5 seconds.
- One ad placement on a page. No second banner.
- Ads must look like ads, away from where a child normally taps.
- No pressure or upsetting pictures to get a child to watch.
- Nothing about gambling, dating, alcohol, or anything else unsuitable for children.

**Age screen:** ask for the full date of birth with nothing filled in. Don't say which age opens more of the app, and don't start with a date that passes. Until it's answered, treat the person as a child.

**AdMob settings:** Google's [AdMob page for families](https://support.google.com/admob/answer/6223431) asks for the child age treatment and a highest ad rating of G on ad requests. Expect fewer ads to be available.

**Also needed**
- Content, links and sounds that suit the youngest age chosen.
- A privacy page written for this app, without "not made for children".
- Children's privacy laws such as COPPA and GDPR apply too. The owner should get advice on these, because Google's tools don't cover the legal side.
- Teacher Approved is an optional extra label that Google decides on.

### How the shared code does this
Written on 22 Dec 2026. One line in the app decides everything: the `audience` in its `AdConfig`.

| | `GENERAL` (default) | `MIXED_AUDIENCE` | `CHILD_DIRECTED` |
| --- | --- | --- | --- |
| Birth date question | No | Before anything else, once. `AppFrame` shows it, and no ad loads until it's answered | No |
| Age treatment | Not set | Child under 13, teen from 13 to 17, none for adults | Child |
| Highest ad rating | From AdMob | G under 18, PG for adults | G |
| Consent form | Where the law asks | Never under 18 | Never |
| Links that leave the app | Open | Open | Behind a sum for a grown-up |
| Advertising ID permission | In the build | In the build, not sent for children | **The app's manifest must remove it** |

- **Ads software:** `play-services-ads`, because [Google's Families list](https://support.google.com/googleplay/android-developer/answer/12955712) names it and doesn't name the Next-Gen `ads-mobile-sdk`. An app can't hold both, so every app uses the listed one. Google calls it the legacy version and only maintains it. If the Next-Gen version joins the list, moving back is a change in one file, `Ads.kt`.
- **What is kept:** only the age group, on the phone. Never the birth date. The question isn't asked twice, so a child can't try another date.
- **Minors and consent:** the age of consent goes up to 16 in some countries, so the code never asks anyone under 18.
- **For a child app,** add this to the manifest, inside `<manifest>`, with `xmlns:tools="http://schemas.android.com/tools"`:
  `<uses-permission android:name="com.google.android.gms.permission.AD_ID" tools:node="remove" />`
- **Anything else that leaves a child app,** such as a share sheet, goes behind `ParentalGate`.
- `check_app.py` fails a child app that keeps the permission, and a privacy page written for another audience.

## What only the owner can supply
Collect these once:
- [ ] Google Play developer account, with its fee, ID check and terms
- [ ] Developer name, and the package prefix that every app will use
- [ ] Support email made for the apps
- [ ] Website address, with `site/` online
- [ ] Trader declaration and the list of countries
- [ ] Upload key and GitHub secrets
- [ ] AdMob account, publisher ID, payment and tax details, consent messages
- [ ] 12 or more real testers

And for each app:
- [ ] The age decision
- [ ] Answers to every App content form
- [ ] The three AdMob IDs
- [ ] The production application
- [ ] The final yes to publish

## Handover from the agent
Paste this into the pull request when an app is ready to package, and fill it in. Leave the owner's lines empty.

```
Package name:
Title (characters used):
Suggested category and tags (five at most):
Suggested age groups, and why:
Facts for the App content forms (table from docs/CONSOLE.md):
Permissions in our manifest:
Screenshots in order, with alt text:
1.
2.
3.
4.
Alt text for the feature graphic:
Release notes:
check_app.py --store says:
Not tested:
Owner decisions:
```
