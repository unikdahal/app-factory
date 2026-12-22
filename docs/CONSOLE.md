# Answer sheet for Google's forms

Used in step 6 of [PUBLISH.md](PUBLISH.md). CI writes most of the facts from the finished build into `facts.md`, on the branch `shots/<slug>`. The agent copies the tables into the pull request and fills in the rest. The owner decides every answer and submits it. These are the owner's statements to Google, so nothing here counts as an answer until the owner has checked it.

## App content

| Form | Fact to look up | Where | Owner's answer |
| --- | --- | --- | --- |
| Privacy policy | Address of the page, and whether it opens signed out | `strings.xml`, a private browser window | |
| Ads | Whether the app shows ads. Everything built from the template does | `ads.properties`, `AppFrame`, `Ads.onTaskFinished` | |
| Sign-in details | Whether any part needs a login, code or place | `SPEC.md` | |
| Content rating | Violence, fear, gambling (simulated too), language, sexual content, drugs, contact between users, sharing of location | The app and its texts | |
| Target audience | Suggested age groups and the reason | `SPEC.md`, step 1 of `PUBLISH.md` | |
| Advertising ID | Whether the build has the `AD_ID` permission. The ads software adds it, and apps for children remove it | Permission list of the uploaded bundle | |
| Financial features | Whether there are any | `SPEC.md` | |
| Health | Whether there are any | `SPEC.md` | |
| Other permissions | Each one, and the feature that needs it | Permission list of the uploaded bundle | |

If the app has health, money or government features, stop and read `POLICY.md`.

## Data safety
Two sources: what our code sends, and what the ads software sends.

**Our code.** List anything that leaves the phone. For an app built from the template, there is nothing: no account, no server, no analytics. Check that this is still true.

**The ads software.** This is what [Google's disclosure page](https://developers.google.com/admob/android/privacy/play-data-disclosure) says, read on 22 Dec 2026. Read it again for the version in `gradle/libs.versions.toml`.

| Data | What Google's page says | Owner's answer |
| --- | --- | --- |
| Approximate location | Worked out from the IP address. Collected and shared for advertising, analytics and fraud prevention | |
| App interactions | App starts, taps and video views. Same purposes | |
| Crash logs and diagnostics | Same purposes | |
| Device or other IDs | Advertising ID, app set ID and others. Same purposes | |
| Encryption while sending | The page says the data is encrypted | |
| Deleting data | People can reset or delete the advertising ID in Android's settings | |

If the app has any other library that sends data, add its own disclosure page.

## Applying for production
The agent doesn't draft these from imagination. The owner answers from the log in `private/testing/<slug>.md`. If a tester found nothing, say that.
