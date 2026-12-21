# Closed test kit

For personal accounts opened after 13 Nov 2023. An organization account doesn't need it, but five people trying each app first is still worth it.

The rule: at least 12 people opted in without a break for the 14 days before you apply. If someone leaves and comes back, their 14 days start again. Aim for 16 to 18 so that you can lose a few.

## Who to ask
Friends, classmates, family, study groups, people who really have the problem. One list works for all your apps, and several apps can be in test at once. Each person opts in to every app and has to really use it, so three apps at a time is a sensible limit.

Google's forum guide says paid testing companies are allowed, but that Google doesn't control them, and it warns about people selling access to groups ([guide](https://support.google.com/googleplay/android-developer/community-guide/255621488)). Don't swap tests or fake use: the production form asks what testers really did.

## Message to send
> Hi! I made a small Android app, [name]. It [does what]. Google needs 12 people to keep it installed for 14 days before it can go public. Can you help?
>
> 1. Send me the Gmail address you use on your phone.
> 2. I'll send a link. Tap "Become a tester", then install the app from Google Play.
> 3. Please keep it installed until [date], and use it when you'd really need it.
> 4. Tell me one thing that annoyed you.
>
> The ads in it are test ads, so tapping them does nothing.

## Log (copy to `private/testing/<slug>.md`)
Git ignores that folder, because the log names people.

| Tester | Opted in on | Still in on day 7 | Still in on day 14 | What they said | What I changed |
| --- | --- | --- | --- | --- | --- |

## Rhythm
- Day 0: release goes live to testers. Count opt-ins in Play Console, not in chat.
- Day 3: ask each person for one annoyance.
- Day 7: ship one update that fixes the most common one.
- Day 12: remind everyone to stay in.
- Day 14 or later: apply, once the Console shows the requirement as met.
