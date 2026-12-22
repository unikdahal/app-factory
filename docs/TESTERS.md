# Closed test kit

Used in step 8 of [PUBLISH.md](PUBLISH.md).

The rule: at least 12 people opted in without a break for the 14 days before you apply. If someone leaves and comes back, their 14 days start again. Aim for 16 to 18 so that you can lose a few.

## Who to ask
Friends, classmates, family, study groups, people who really have the problem. One list works for all your apps, and several apps can be in test at once. Each person opts in to every app and has to really use it, so three apps at a time is a sensible limit.

Google's forum guide says paid testing companies are allowed, but that Google doesn't control them, and it warns about people selling access to groups ([guide](https://support.google.com/googleplay/android-developer/community-guide/255621488)). Don't swap tests or fake use: the production form asks what testers really did.

## Invite, before you have an app
> Hey, I'm making a few small Android apps. Google needs 12 people to test each one for 14 days before it can go public. Would you be up for it? You'd install it from Google Play, keep it for the two weeks, open it when it's useful and tell me one thing that annoyed you. If yes, send me the Gmail address you use on your phone.

## Message for each round
> The test starts today. Please open each link, tap "Become a tester", then install the app from Google Play: [links]
>
> Keep them installed until [date], and use them when you'd really need them. The ads are test ads, so tapping them does nothing. Tell me one thing that annoyed you in each.

## Log (copy to `private/testing/<slug>.md`)
Git ignores that folder, because the log names people.

| Tester | Opted in on | Still in on day 7 | Still in on day 14 | What they said | What I changed |
| --- | --- | --- | --- | --- | --- |

## Rhythm
- Day 0: release goes live to testers. Count opt-ins in Play Console, not in chat.
- Day 3: ask each person for one annoyance.
- Day 7: ship one update that fixes the most common one.
- Day 12: remind everyone to stay in.
- Day 14 or later, counted from the 12th opt-in: apply, once the Console shows the requirement as met.
