# Rent and sub-meter bill (example of a filled-in spec)

Copy this over `apps/<slug>/SPEC.md` after `scripts/new-app.sh`. Pick a name nobody else on Play uses.

Status: idea

## The one job
A landlord or flatmate types this month's meter reading and shares a clear bill in under 20 seconds.

## Who searches for it, and the exact words
- "sub meter bill calculator", "room rent bill", "ghar bhada".
- Seen on 22 Dec 2026: Sub Meter Electricity Bill Cal has 10K+ installs, 4.4 stars, and was last updated in January 2018. Ghar Bhada has 500+ installs and no ads.
- Check all three phrases on your own phone before you build. I read one or two listings, not the whole results page.

## Why this and not the top result
It remembers each room's last reading, carries unpaid money forward, and makes a bill that looks good in a chat.

## Different from my other apps
The only one about rent and shared bills.

## Screens (three at most)
1. Rooms: name, last reading, amount due, one button for a new bill.
2. New bill: reading now, rent, water, other, note. The total updates as you type.
3. Bill: what was used, each line, total, paid so far. Share as picture or text, mark as paid.

## Rules (each becomes a unit test)
- units = reading now - last reading. 120 to 185 gives 65.
- If the reading now is lower than the last one, don't bill. Ask: new meter, or typing mistake? For a new meter, units = (old meter's last reading - last bill's reading) + reading now - new meter's start.
- total = units x rate + rent + water + other + unpaid from before - advance.
- Money is stored in paisa as a whole number, never as a decimal. The final total rounds half up to a full rupee.
- One meter shared by several rooms: split equally, or by a share each room has. The parts must add up to the total exactly. The last room takes the leftover paisa.
- First bill for a room asks for the starting reading.
- The user types the rate per unit. The app never claims to know NEA's or an Indian board's tariff.
- Reading limits: 0 to 9,999,999, with up to one decimal.
- Deleting a room keeps its old bills until you confirm, and can be undone.

## Data
- Stored on the phone only. No account. No network calls except ads and consent.
- Permissions: none
- Export: all bills as a CSV file through the file picker.

## Ads
- Banner at the bottom of the Rooms screen.
- Full-screen ad only after a bill has been shared. Never on launch, exit or back.

## Not in version 1
- Reminders, cloud sync, online payment, tenant ID papers, Nepali calendar months. Add Nepali text second, once testers ask.
