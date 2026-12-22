# Facts for Play Console: Drawing Grid by Gridplume

Read from the release build. The owner decides every answer.

| Fact | From the build |
| --- | --- |
| Package | `com.inkfernstudio.drawinggrid` |
| Android versions | API 26 and later, target 36 |
| Bundle size | 9.2 MB before Google splits it per phone |
| Audience in the code | general |
| Ads | Yes: Google AdMob, one banner and spaced full-screen ads |
| Advertising ID permission | In the build |
| Sign-in | None in the shared code |
| Data our code sends | None in the shared code. Check anything this app added |
| Data the ads software sends | Approximate location from the IP address, app interactions, diagnostics, device IDs ([Google's page](https://developers.google.com/admob/android/privacy/play-data-disclosure)) |

| Permission in the build | Why |
| --- | --- |
| `android.permission.ACCESS_ADSERVICES_AD_ID` | ads |
| `android.permission.ACCESS_ADSERVICES_ATTRIBUTION` | ads |
| `android.permission.ACCESS_ADSERVICES_TOPICS` | ads |
| `android.permission.ACCESS_NETWORK_STATE` | ads and consent |
| `android.permission.FOREGROUND_SERVICE` | background work of the ads software |
| `android.permission.INTERNET` | ads and consent |
| `android.permission.WAKE_LOCK` | background work of the ads software |
| `com.google.android.gms.permission.AD_ID` | advertising ID, used by the ads software |
| `com.inkfernstudio.drawinggrid.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION` | private to this app, added by AndroidX |

**Still missing for the store:**
- SPEC.md needs a line that starts with '- Permissions: ', the privacy page is made from it
- 0 phone screenshots, want at least 4. Look at the ones on branch shots/drawinggrid, then copy them in
- strings.xml: privacy_url still points at YOUR-SITE
- site/privacy/drawinggrid.html is missing, run scripts/make_privacy.py drawinggrid

