# One-time setup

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
Choose the account type before you pay. In November 2026 a developer reported that a personal account changed to an organization account still got the 12-tester rule on a new app ([thread](https://support.google.com/googleplay/android-developer/thread/478267883)). An organization account can't be changed back to a personal one.

**Organization account (a registered company).** Google's 12-tester page covers personal accounts only.
1. Ask an accountant or the company registrar whether the company's registered purpose covers publishing apps. The apps and their income belong to the company.
2. Get a free D-U-N-S number from [Dun & Bradstreet](https://www.dnb.com/en-us/smb/duns/get-a-duns.html). It can take up to 30 business days. Have the registration certificate, the tax certificate and the first page of the articles ready. Write the name and address exactly as on the certificate.
3. Have ready: the registration or tax certificate, your passport, the company website, a contact email at the company's domain, and a phone number.
4. Make a Google account only for this, with two-step verification. Sign up as an organization, link a payments profile in the company's name, read the agreement, pay USD 25 once. Name and address must match the D-U-N-S record letter for letter.
5. Always public on Google Play: legal name, legal address, D-U-N-S number, email and phone number.

**Personal account.**
1. Have ready: the government photo ID that Google lists for your country, and a bank or card statement from the last 90 days. Name and address must match your payments profile letter for letter.
2. Sign up, read the agreement, pay USD 25 once.
3. Every new app needs the closed test in `TESTERS.md`.

**Both.** Decide on the trader declaration. Google lists ad-sponsored apps as a sign of a profit motive. From 1 Mar 2027, traders' phone number and address are displayed. Then verify your ID, and a real, unrooted phone with Android 10 or later through the Play Console app.

## 6. Website
One small site for all apps: `site/`. It must serve `/app-ads.txt` at the root of its address.
- Simplest: your own domain, about USD 10 a year, on GitHub Pages or Cloudflare Pages.
- No cost: Firebase Hosting, which Google's app-ads.txt page suggests.
Replace YOUR-SITE in `apps/_template/app/src/main/res/values/strings.xml`.

## 7. First upload, then automation
1. Run the Release workflow with target `file-only` and download the bundle.
2. (you) In Play Console create the app, fill in the forms with `docs/CONSOLE.md`, and upload the bundle to a test track by hand. Google's tools can't upload the first one for you.
3. (you) In Google Cloud: new project, enable the Google Play Android Developer API, create a service account and a JSON key.
4. (you) In Play Console, Users and permissions: invite the service account's email. Give it only "Release apps to testing tracks" and "Manage store presence", for your apps. Add production later if you want it.
5. `gh secret set PLAY_SERVICE_ACCOUNT_JSON < key.json`, then delete `key.json`.

## 8. AdMob (you, when app 1 is in a test track)
1. Sign up with the same Google account. If you already have AdSense, use that account: one person may have only one AdMob account.
2. The payment country can't be changed later. For a company, use the company's country, name and bank account. For yourself, use where you live and bank. India is paid by wire transfer; Nepal by check, wire transfer or PayPal Hyperwallet ([methods](https://support.google.com/adsense/answer/1714397)).
3. Add the app as "unpublished", make one banner unit and one interstitial unit, and put the three IDs in `ads.properties`.
4. Privacy & messaging: create the European and US states messages. Without them the consent form has nothing to show.
5. Put your publisher ID in `site/app-ads.txt` and publish it.
6. When the app is public: link it to its Play listing, set the website in Play Console's store settings, and press "Verify app" in AdMob.
