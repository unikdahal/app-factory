package com.inkfernstudio.streettospace.logic

/**
 * What a choice does. [minutes] of earnings come in or, below zero, go out. [times] for [last] minutes is a boost.
 * [name] moves how people see you. [then] is a card that comes back later.
 */
class Choice(val label: String, val result: String, val minutes: Double = 0.0, val times: Double = 1.0, val last: Int = 0, val name: Int = 0, val then: Int = -1)

class Card(val id: Int, val who: Int, val text: String, val a: Choice, val b: Choice, val place: Int = 0, val sequel: Boolean = false)

object Cards {
    const val GAP = 210_000L

    val all: List<Card> = listOf(
        Card(0, 15, "I built a machine that peels oranges. It also peels gloves. Lend me some money to fix it?",
            Choice("Lend it", "Kit runs off, dropping screws all the way down the road.", -4.0, name = 3, then = 100),
            Choice("Not today", "Kit nods and takes the machine home. It peels the gate on the way.", name = -1)),
        Card(1, 10, "I've slept behind your shop for a week. It's warm there. Do you mind?",
            Choice("Come inside", "Old Finn sweeps the floor every morning now. Nobody asked him to.", -1.0, name = 4, then = 101),
            Choice("Move along", "He goes. The doorway looks bigger without him.", 1.0, name = -4)),
        Card(2, 14, "I sell fire insurance. Terrible things can happen, you know. Especially to people without it.",
            Choice("Pay him", "Nothing burns. Was it worth it? Hard to say.", -4.0),
            Choice("Show him out", "He leaves in a huff and forgets his hat. It's a good hat.", 2.0, name = 1, then = 102)),
        Card(3, 9, "I can paint your name on every wall in town by Friday. People will talk!",
            Choice("Paint them all", "By Friday even the pigeons know you.", -2.0, 2.0, 4),
            Choice("Just one wall", "One wall, very tasteful. She adds a small duck.", name = 1)),
        Card(4, 12, "Your delivery vans are parked all over the pavement. That's a fine, or a favour.",
            Choice("Pay the fine", "Officer Dunn writes it out in lovely handwriting.", -2.0, name = 1),
            Choice("Offer a favour", "She says she'll remember it. She writes that down too.", name = -2, then = 103)),
        Card(5, 11, "The whole staff wants a half day for the big match. Everyone will be watching anyway.",
            Choice("Give it", "They come back hoarse and work twice as fast.", -2.0, 2.0, 5, 3),
            Choice("No match", "Everybody stays. Nobody hums.", 3.0, name = -3)),
        Card(6, 8, "A crate fell off a lorry outside. No name on it. It's heavy.",
            Choice("Find the owner", "It takes all day. The owner cries. It was his mother's piano.", -1.0, name = 4),
            Choice("Open it", "Lamps! A hundred little lamps. They sell by noon.", 6.0, name = -3)),
        Card(7, 13, "I write for the paper. One honest answer, please: is it luck or work?",
            Choice("Luck", "She prints it on the front page. People like you for it.", name = 4),
            Choice("Work", "It becomes a poster. It hangs in three gyms.", 0.0, 1.5, 6)),
        Card(8, 0, "I went through the books. We could be a little less exact on the scales. Nobody checks.",
            Choice("Stay exact", "Good, she says. I only wanted to see what you'd say.", name = 3, times = 1.5, last = 3),
            Choice("A little less", "The money is good. Nila is quiet at lunch.", 7.0, name = -5, then = 104)),
        Card(9, 9, "The school needs a roof before the rain comes. Any roof.",
            Choice("Pay for all of it", "The children draw you on the wall. You have very long arms.", -6.0, name = 7, then = 105),
            Choice("Send a tarpaulin", "It flaps, but it holds.", -1.0, name = 1)),
        Card(10, 14, "Buy my warehouse of rubber ducks. Forty thousand of them. Don't ask.",
            Choice("Buy the ducks", "They're in the river now, all of them. The town has never been happier.", -3.0, 2.5, 4, 1),
            Choice("Ask", "He looks at his shoes and leaves quickly.")),
        Card(11, 8, "There's a shortcut through the park for our vans. It saves an hour. It goes past the duck pond.",
            Choice("Take the shortcut", "An hour saved. The ducks write a letter, more or less.", 5.0, name = -3),
            Choice("Go around", "The long way is pretty. A driver starts painting it.", name = 2)),
        Card(12, 11, "Somebody copied our sign. Same letters, same colour. Shall we go to court?",
            Choice("Go to court", "You win. They have to add the word 'other' to their name.", 4.0, name = -2),
            Choice("Shake hands", "They paint it green and send customers your way.", 0.0, 1.5, 6, 2)),
        Card(13, 10, "I found this map in a wall. There's a cross on it. And a stain. It could be soup.",
            Choice("Pay for a dig", "It takes a spade and a night.", -2.0, then = 106),
            Choice("Frame it", "It looks grand over the desk. Visitors ask about the soup.", name = 1)),
        Card(14, 13, "A famous singer wants to stand in your window and sing. For nothing. She's just bored.",
            Choice("Open the window", "The street is full until midnight.", 0.0, 3.0, 2),
            Choice("Keep it quiet", "Your neighbours bring you cake to say thanks.", 1.0, name = 2)),
        Card(15, 12, "I've got a boy here who took an apple from your cart. What do you want to do?",
            Choice("Give him the bag", "He runs off with his cheeks full.", -.5, name = 3, then = 107),
            Choice("Make him work it off", "He's fast and good with numbers. You nearly keep him.", 2.0, name = -1)),
        Card(16, 15, "I taught a parrot to say your prices. It adds a little on top, by itself.",
            Choice("Hire the parrot", "It's a born seller. It never says sorry.", 4.0, 1.5, 4, -1),
            Choice("Teach it manners", "Now it says 'mind the step'. Everyone loves it.", name = 2)),
        Card(17, 14, "A competitor is about to go under. One push would do it.",
            Choice("Push", "They close on Monday. Their customers find you by Tuesday.", 8.0, name = -6),
            Choice("Lend a hand", "They stay open. They send you half their orders when it's busy.", -3.0, 2.0, 6, 5), place = 1),
        Card(18, 11, "The night shift wants a kettle. The good one, with the light.",
            Choice("Buy two", "The night shift now beats the day shift.", -.5, 1.5, 8, 2),
            Choice("They have a tap", "They do have a tap.", 1.0, name = -3)),
        Card(19, 9, "The film people want to blow up your oldest building. In a film. But also really.",
            Choice("Let them", "It's a very good film. You're in the credits as 'building'.", 9.0, name = -2),
            Choice("Certainly not", "The old building gets a plaque and a queue of admirers.", 0.0, 1.5, 6, 3), place = 1),
        Card(20, 8, "Two drivers fell in love. They want the same shift. It breaks the plan.",
            Choice("Change the plan", "There's a wedding in the depot. Somebody brings a trombone.", -1.0, 2.0, 4, 3),
            Choice("Keep the plan", "They wave at each other at the crossing, twice a day.", 1.0, name = -2), place = 1),
        Card(21, 13, "I know something about you that would sell a lot of papers.",
            Choice("Print it", "It turns out people already knew, and like you anyway.", name = 3),
            Choice("How much?", "She laughs. You pay. You never find out what it was.", -5.0, name = -2), place = 1),
        Card(22, 12, "The river is a funny colour today. It starts at your pipes.",
            Choice("Clean it up", "By spring there are otters. Otters!", -7.0, name = 7, then = 108),
            Choice("What river?", "The complaint goes in a drawer. It's a deep drawer.", 5.0, name = -8), place = 2),
        Card(23, 11, "The robots work well. Do you want more of them, and fewer of us?",
            Choice("More robots", "It's very quiet on the floor now.", 9.0, name = -7),
            Choice("Both", "The robots carry, the people think. It works better than either.", -2.0, 2.0, 7, 4), place = 2),
        Card(24, 14, "Every hill in this country has room for one more billboard. Imagine.",
            Choice("Buy the hills", "You can read your own name from any train.", -2.0, 3.0, 4, -5),
            Choice("Leave the hills", "Walkers put up a bench with your name. It's a small one.", name = 5), place = 3),
        Card(25, 9, "The library is closing. It only needs a home for the books.",
            Choice("Give them a floor", "There is a waiting list for the window seats.", -4.0, 1.5, 9, 5),
            Choice("Buy the books", "They look very good by the yard.", -1.0, name = -2), place = 2),
        Card(26, 15, "I want to send a potato to the edge of space. For science.",
            Choice("Pay for the potato", "It lands in a field, baked.", -2.0, name = 2, then = 109),
            Choice("Use a carrot", "It was the wrong shape. Science is hard.", name = 1), place = 3),
        Card(27, 13, "They want your face on a coin. A small one, but real.",
            Choice("Good side only", "You buy a loaf of bread with yourself.", 6.0),
            Choice("Put a tree on it", "It's the prettiest coin in the drawer.", name = 5), place = 3),
        Card(28, 10, "The sea people say our ships are too loud for the whales.",
            Choice("Slow down", "A whale swims next to the harbour for an hour, for no reason.", -4.0, name = 6),
            Choice("Full steam", "On time, every time. The sea is quiet.", 7.0, name = -5), place = 4),
        Card(29, 14, "I have a paper here that says you own Tuesday. Sign, and it's done.",
            Choice("Sign", "Every Tuesday you earn a little more. Nobody can say why.", 0.0, 2.0, 12, -3),
            Choice("Nobody owns Tuesday", "He tears it up. He looks relieved.", name = 4), place = 4),
        Card(30, 11, "The crew would like a window. A real one. Glass is heavy up here.",
            Choice("A big window", "They look at Earth all evening. Nobody leaves the job after that.", -5.0, 2.0, 9, 5),
            Choice("A painting of one", "It's a good painting, to be fair.", -.5, name = -3), place = 5),
        Card(31, 15, "I found footprints on the far side. They aren't ours.",
            Choice("Follow them", "They go round in a circle and end at a deck chair.", -2.0, then = 110),
            Choice("Sweep them up", "The dust remembers everything. But fine.", 2.0, name = -1), place = 5),
        Card(32, 9, "A little planet has a little town. They ask if they may keep their night.",
            Choice("Keep it", "They light one lamp and wave it. You can see it from here.", -4.0, name = 6),
            Choice("Sell them daylight", "They buy it. They are very tired.", 9.0, name = -6), place = 6),
        Card(33, 0, "Quiet day. I made soup. Do you ever just stop?",
            Choice("Sit down", "It's good soup. The numbers go up by themselves for a while.", 0.0, 2.0, 5, 2),
            Choice("Later", "She puts a lid on yours.", 2.0)),

        Card(100, 15, "It works! It peels anything now. The factory wants a thousand. Half of it is yours.",
            Choice("Take your half", "Kit has bought shoes. Two different ones, on purpose.", 14.0, name = 1),
            Choice("Keep it, Kit", "Kit names the next machine after you. It's loud.", 4.0, 2.0, 6, 6), sequel = true),
        Card(101, 10, "I used to run a railway, long ago. Let me look at your vans for a week.",
            Choice("Give him a week", "Nothing waits any more. He whistles while he sweeps.", 0.0, 3.0, 6, 2),
            Choice("Just sweep, Finn", "He sweeps. He has fixed two of the vans anyway.", 6.0), sequel = true),
        Card(102, 14, "I came for my hat. I also heard you had no fire. Not even a small one?",
            Choice("Give back the hat", "He's so surprised that he pays you for storage.", 6.0, name = 2),
            Choice("What hat?", "It suits you better anyway.", 3.0, name = -2), sequel = true),
        Card(103, 12, "About that favour. My cousin needs a job. He's not good at anything. He's very keen.",
            Choice("Hire the cousin", "He turns out to be good at one thing: people adore him.", -1.0, 2.0, 6, 1),
            Choice("Pay it off", "She folds the money small and says you're even.", -6.0), sequel = true),
        Card(104, 0, "Someone checked the scales.",
            Choice("Say sorry, pay it back", "It costs a lot. People stand in line to shake your hand.", -10.0, name = 9),
            Choice("Blame the scales", "The scales say nothing. Neither does Nila.", -3.0, name = -6), sequel = true),
        Card(105, 9, "The school has a roof, and a prize for the best idea. A girl drew a shop on wheels that comes to you.",
            Choice("Build it", "It's sold out before it stops rolling.", 12.0, 1.5, 5, 3),
            Choice("Give her the prize", "She shakes your hand like a banker.", -1.0, name = 5), sequel = true),
        Card(106, 10, "We found a box. In the box was a smaller box. In that one, coins!",
            Choice("Split it", "Old Finn buys a coat with too many pockets.", 9.0, name = 3),
            Choice("My wall, my box", "It's a lot of money. The map wasn't yours either, he says.", 15.0, name = -4), sequel = true),
        Card(107, 12, "Remember the boy with the apples? He opened a stall next to yours. Nice apples.",
            Choice("Buy his apples", "He gives you one for free. It's the best one.", 5.0, 1.5, 6, 3),
            Choice("Sell cheaper", "He moves two streets down. He still waves.", 8.0, name = -4), sequel = true),
        Card(108, 12, "The otters are famous. People come by the busload. They all need lunch.",
            Choice("Open for lunch", "An otter steals a sandwich. It makes the news.", 18.0, name = 2),
            Choice("Fence it for the otters", "The otters look at you as if they know.", 0.0, 2.0, 8, 5), sequel = true),
        Card(109, 15, "The potato went viral! Three companies want to fly things on my rocket.",
            Choice("Start a company", "Its logo is a potato. It doesn't have to make sense.", 20.0),
            Choice("Put it in a museum", "A guard is hired to watch the potato. He loves it.", 0.0, 2.0, 8, 5), sequel = true),
        Card(110, 15, "Someone sat there first, long before us. They left a note. It says: 'Lovely view. Your turn.'",
            Choice("Leave a chair", "One day someone will find two chairs.", 0.0, 2.0, 12, 5),
            Choice("Sell tickets", "The queue goes over the horizon. That's not far, up here.", 22.0, name = -3), sequel = true),
    )

    private val byId = all.associateBy { it.id }
    fun of(id: Int): Card? = byId[id]

    /** Someone knocks when it's time. Old choices come first, then cards that haven't been seen for longest. */
    fun knock(e: Empire, now: Long): Empire {
        if (e.card != null || now < e.cardDue || e.allLevels == 0) return e
        val old = e.later.filter { it.at <= now }.minByOrNull { it.at }
        if (old != null) return e.copy(card = old.card, later = e.later - old)
        val fits = all.filter { !it.sequel && it.place <= e.place }
        val fresh = fits.filter { it.id !in e.seen }
        val pick = if (fresh.isNotEmpty()) fresh[(chance(e.seed, e.seen.size.toLong(), 71) * fresh.size).toInt()] else fits.minBy { e.seen.lastIndexOf(it.id) }
        return e.copy(card = pick.id)
    }

    /** What the money part comes to right now. A cost never takes more than you have. */
    fun money(e: Empire, c: Choice): Double {
        val m = Rules.minutes(e, kotlin.math.abs(c.minutes))
        return if (c.minutes >= 0) m * if (c.minutes == 0.0) 0 else 1 else -minOf(m, e.money)
    }

    fun answer(e: Empire, first: Boolean, now: Long): Empire {
        val card = e.card?.let(::of) ?: return e.copy(card = null)
        val c = if (first) card.a else card.b
        val amount = money(e, c)
        val paid = if (amount >= 0) Rules.pay(e, amount) else e.copy(money = (e.money + amount).coerceAtLeast(0.0))
        val name = (e.name + c.name).coerceIn(-50, 50)
        return paid.copy(
            card = null, cardDue = now + GAP + (chance(e.seed, e.counts.cards.toLong(), 72) * 90_000).toLong(),
            name = name, seen = (e.seen + card.id).takeLast(120),
            later = if (c.then >= 0) e.later + Later(c.then, now + 900_000) else e.later,
            boosts = if (c.times > 1) e.boosts + Boost(c.times, now + c.last * 60_000L, PEOPLE[card.who]) else e.boosts,
            counts = e.counts.copy(cards = e.counts.cards + 1, kindest = maxOf(e.counts.kindest, name), coldest = minOf(e.counts.coldest, name)),
        ).work(Task.CARDS, 1)
    }

    fun nameOf(name: Int): String = when {
        name >= 35 -> "Adored"
        name >= 18 -> "Loved"
        name >= 6 -> "Liked"
        name > -6 -> "Known"
        name > -18 -> "Sharp"
        name > -35 -> "Feared"
        else -> "Dreaded"
    }
}
