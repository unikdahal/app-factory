# Policy checklist

The things that get an app or the account removed. How to publish, step by step, is in [PUBLISH.md](PUBLISH.md).

Read on Google's pages on 21 Dec 2026. Rules change, so open the link before you rely on a line.

## Never
- Two apps that do almost the same job. "Creating multiple apps with highly similar functionality, content, and user experience" is a violation. [Spam](https://support.google.com/googleplay/android-developer/answer/9899034)
- An app that is only text, a PDF, a web page in a frame, or one tiny function. [Minimum functionality](https://support.google.com/googleplay/android-developer/answer/9898783)
- Health, finance, VPN or government apps. They need an organization account. [Account types](https://support.google.com/googleplay/android-developer/answer/13634885)
- Another brand's name, logo, app text or screenshots in ours.
- Paid or swapped installs or reviews, and testers who don't really use the app. Google's October 2026 update says developers can't manipulate the review process. [Announcement](https://support.google.com/googleplay/android-developer/answer/18100766)
- Clicking our own live ads, or asking anyone to. [Invalid traffic](https://support.google.com/admob/answer/3342054)

## Ads
- Full-screen ads only at a natural break, after a finished task. Never on launch, exit or back. [Disallowed interstitials](https://support.google.com/admob/answer/6201362)
- Nothing in widgets, notifications or the lock screen. [Ads policy](https://support.google.com/googleplay/android-developer/answer/9857753)
- Keep space between the banner and any button.

- Children under 13 in the target audience change the ad rules. The shared ad code isn't ready for them. See "Apps that children use" in `PUBLISH.md`. [Families](https://support.google.com/googleplay/android-developer/answer/9893335)

## Permissions
- Default is none. The photo picker, file picker and share sheet need no permission.
- Contacts, location, SMS, call log, all-files access and accessibility need a declaration, a review and a strong reason. New contacts and location rules apply from 27 Jan 2027. [Deadlines](https://support.google.com/googleplay/android-developer/table/12921780)

## Listing
- No ranking, price or promotion words, no emoji, no all caps, no keyword lists, no anonymous quotes. [Metadata](https://support.google.com/googleplay/android-developer/answer/9898842)
- Texts, sizes and pictures: steps 2 and 3 of `PUBLISH.md`.

## Technical
- Target API 36 for new apps. [Target API](https://support.google.com/googleplay/android-developer/answer/11926878)
- From 15 Feb 2027: memory limits for every app, and at least 25% code shrinking for apps with more than 10 MB of code and games with more than 50 MB. The release build has shrinking on. [Requirement](https://support.google.com/googleplay/android-developer/answer/18852573)
- Signing in, if an app ever has it, must restore by itself on a new phone from April 2027. Our apps have no sign-in.
