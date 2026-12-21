# Play Console forms: draft answers

Claude drafts, you check and submit. These are your statements to Google, so change anything that isn't true for the app.

| Form | Draft for an app built from this template | Check before you submit |
| --- | --- | --- |
| Privacy policy | `https://YOUR-SITE/privacy/<slug>.html` | The page opens without signing in |
| Ads | Yes, contains ads | |
| App access | All parts work without sign-in | |
| Content rating | Fill in the questionnaire for this app | Unrated apps aren't allowed |
| Target audience | 18 and over, or 13 and over if teenagers are real users | Never pick under 13: the Families rules would apply |
| Advertising ID | Yes, for advertising | The ads SDK adds the permission |
| Government, financial, health | None | If any is yes, stop: wrong account type |
| Trader status | Your own decision, see `SETUP.md` | |

## Data safety
The app itself sends nothing. Google's ads SDK does. From [Google's disclosure page](https://developers.google.com/admob/android/next-gen/privacy/play-data-disclosure):

| Data | Collected | Shared | Why |
| --- | --- | --- | --- |
| Approximate location (from IP address) | Yes | Yes | Advertising, analytics, fraud prevention |
| App interactions (launches, taps, video views) | Yes | Yes | Same |
| Crash logs and diagnostics | Yes | Yes | Same |
| Device or other IDs | Yes | Yes | Same |

Encrypted in transit: yes. If you add any SDK, read its own disclosure page and update this.

## Apply for production
Google asks about your closed test, your app and its readiness. Answer from `private/testing/<slug>.md` only: how you found testers, what they used, what they told you, what you changed. If a tester found nothing, say that.
