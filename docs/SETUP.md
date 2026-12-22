# One-time setup

Do this once for all apps. For each app after that, follow [PUBLISH.md](PUBLISH.md).

About three hours in all, plus waiting for Google. Steps marked (you) can't be done by Claude: accounts, ID checks, payments, terms and declarations.

## 1. Tools on your laptop
Git, `gh`, Claude Code, Java 21, Python 3. Fedora: `sudo dnf install gh java-21-openjdk-devel python3 librsvg2-tools ImageMagick`. You don't need Android Studio or an emulator. Use your own laptop, not your employer's.

## 2. Repo
```bash
cd app-factory
git init -b main && git add -A && git commit -m "App factory starter"
gh repo create app-factory --private --source . --push
scripts/g.sh -PlogicOnly test
```
Drop `--private` for a public repo. In a public repo, standard GitHub runners are free, and anyone can read and copy the code. A private repo on the free plan includes about 2,000 Linux minutes a month (USD 12 at 0.006 a minute), so set the Actions spending limit to 0 to avoid a bill.

Tester names, your numbers and your hours go in `private/`, which git ignores. Never put a tester's email address, a key or a password anywhere else in the repo.

## 3. Get the Android build green (before anything else)
```bash
scripts/new-app.sh hello com.yourname.hello "Hello"
git checkout -b app/hello && git add -A && git commit -m "Test app" && git push -u origin app/hello
gh pr create --fill
```
This passed on 22 Dec 2026. If it fails later, run `/fix-ci` in Claude Code. Install the APK from the run's artifacts on your phone. Delete `apps/hello` afterwards. You can't change a package name after its first upload to Play, so pick your real prefix now.

## 4. Upload key
```bash
keytool -genkeypair -keystore ~/upload.jks -storetype PKCS12 -alias upload \
  -keyalg RSA -keysize 4096 -validity 10000 -dname "CN=Upload"
base64 -w0 ~/upload.jks | gh secret set UPLOAD_KEYSTORE_BASE64
gh secret set UPLOAD_KEYSTORE_PASSWORD
```
On a Mac, use `base64 -i ~/upload.jks`. Keep `upload.jks` and its password in your password manager. Google holds the real signing key, and can reset this one if you lose it. The starter uses one upload key for all apps. Google's page doesn't cover that choice, so make one per app if you'd rather limit the damage of a leak.

## 5. Play Console account (you)
These steps are for a personal account.
1. Make a Google account only for this, with two-step verification. The developer email is public, so don't use your own.
2. Have ready: the government photo ID that Google lists for your country, and a bank or card statement from the last 90 days. Name and address must match your payments profile letter for letter.
3. Sign up as a personal account, read the agreement, pay USD 25 once. The developer name can be a studio name.
4. Make the trader declaration yourself. It has to be true, and Google can remove apps over a false one.
5. Verify your ID, then a real, unrooted phone with Android 10 or later through the Play Console app.

What a personal account with ads shows ([account details](https://support.google.com/googleplay/android-developer/answer/13628312), [trader status](https://support.google.com/googleplay/android-developer/answer/17594752), read on 22 Dec 2026):
- Always: legal name, country and developer email.
- As a trader, from 1 Mar 2027: phone number and address too. Google lists ad-sponsored apps as a sign of a trader.
- Google's page says you can declare as a non-trader if you don't distribute apps in the EEA or the UK. Then set the countries of every app to match, and check the preview in Play Console before you publish.

Every new app needs the closed test in `TESTERS.md`.

## 6. Website
One small site for all apps: `site/`. It must serve `/app-ads.txt` at the root of its address.
- Simplest: your own domain, about USD 10 a year, on GitHub Pages or Cloudflare Pages.
- No cost: Firebase Hosting, which Google's app-ads.txt page suggests.
Replace YOUR-SITE in `apps/_template/app/src/main/res/values/strings.xml`, and YOUR DEVELOPER NAME and YOUR SUPPORT EMAIL in `site/index.html`. The privacy pages take the developer name from there.

## 7. First upload, then automation
1. Run the Release workflow with target `file-only` and download the bundle.
2. (you) In Play Console create the app, complete the forms (step 6 of `docs/PUBLISH.md`), and upload the bundle to a closed test by hand. Google's tools can't upload the first one for you.
3. (you) In Google Cloud: new project, enable the Google Play Android Developer API, create a service account and a JSON key.
4. (you) In Play Console, Users and permissions: invite the service account's email. Give it only "Release apps to testing tracks" and "Manage store presence", for your apps. Add production later if you want it.
5. `gh secret set PLAY_SERVICE_ACCOUNT_JSON < key.json`, then delete `key.json`.

## 8. AdMob (you, when app 1 is in its closed test)
1. Sign up with the same Google account. If you already have AdSense, use that account: one person may have only one AdMob account.
2. The payment country can't be changed later. Use the country where you live and bank ([payment methods](https://support.google.com/adsense/answer/1714397)).
3. Add the app as "unpublished", make one banner unit and one interstitial unit, and put the three IDs in `ads.properties`.
4. Privacy & messaging: create the European and US states messages. Without them the consent form has nothing to show.
5. Put your publisher ID in `site/app-ads.txt` and publish it.

What to do in AdMob for each app is step 9 of `docs/PUBLISH.md`.
