package com.inkfernstudio.streettospace.logic

/** Who says it, by portrait. Below zero it's you. */
class Line(val who: Int, val text: String)

class Scene(val id: Int, val title: String, val lines: List<Line>)

/** One story over seven places. Four scenes in each: you arrive, you're halfway, you own every business, you buy the last piece. */
object Story {
    private fun s(id: Int, title: String, vararg lines: Pair<Int, String>) = Scene(id, title, lines.map { Line(it.first, it.second) })

    val scenes: List<Scene> = listOf(
        s(0, "One cart",
            0 to "So this is it. They took the shop, the flat and the good chair. All we have left is your fruit cart.",
            0 to "Sterling Crane owns this street. He owns the next one too. He owns nearly everything, really.",
            0 to "But nobody owns a cart that rolls. Go on, sell something. Tap!"),
        s(1, "Scratched letters",
            0 to "I was cleaning under the cart. Somebody scratched two letters in the wood. S.C.",
            0 to "It's an old cart. It must have been someone else's before yours. Funny, though."),
        s(2, "The landlady",
            1 to "You've bought every shop on my street! Only the Clock Arcade is left, and that's mine.",
            1 to "Mr Crane told me never to sell. But he never comes to visit, you know. Sit down. Let's talk."),
        s(3, "The first street",
            1 to "Look after the clock. It's four minutes slow. It has always been four minutes slow.",
            0 to "We own a street. A whole street! Look, there's a town behind it."),
        s(4, "Market Town",
            2 to "Welcome, welcome! I'm the mayor. Gus Pike. You'll find that everything here has a price.",
            0 to "He says that as if it were a warning. I think it's a menu."),
        s(5, "A letter",
            0 to "A letter came. Thick paper, no stamp. It says: 'Enjoy the town. Go no further. S. Crane.'",
            0 to "He knows our name now. I'm going to put it on the wall."),
        s(6, "The mayor's chair",
            2 to "The whole town works for you, and I still have the Town Hall. It's draughty. It's glorious.",
            2 to "Make me an offer that I can tell my wife about."),
        s(7, "Out of the valley",
            2 to "I feel lighter! Is this what it's like not to own a town hall?",
            0 to "See those lights over the hill? That's the city. That's where he started getting rich."),
        s(8, "Big City",
            3 to "New money. How lovely. It always squeaks a little.",
            3 to "I'm Dame Odette. I run the Grand Exchange. When I sneeze, prices drop."),
        s(9, "Pushing back",
            0 to "Crane has bought every billboard in the city. They all say 'Go home'.",
            0 to "I had them read by a lawyer. It doesn't say whose home. I like it here."),
        s(10, "Under the dome",
            3 to "You own the city, and you still say thank you to waiters. How unusual.",
            3 to "I might sell you the Exchange. I might not. Amuse me."),
        s(11, "What Odette knew",
            3 to "A word of advice. Sterling wasn't always like this. He used to sell fruit, you know.",
            0 to "Fruit? ...S.C."),
        s(12, "The Country",
            4 to "Governor Brock. I'll be brief. The country isn't for sale.",
            4 to "The trains, the wind, the banks and the airport are, of course. But not the country."),
        s(13, "On every train",
            0 to "I rode from one coast to the other today. Everyone on the train works for us, or married someone who does.",
            0 to "A man gave me his seat. I asked if he knew who I was. He said no, I looked tired."),
        s(14, "Where money is made",
            4 to "You've got everything except the Mint. We print the money there. You do see the problem.",
            4 to "Then again, you'd be paying us with it. Let me think."),
        s(15, "A phone call",
            4 to "Well. That's that. Someone is on the line for you. He's calling from a tower.",
            5 to "Crane here. Come and see me. Bring the cart."),
        s(16, "The World",
            5 to "You kept it. I wasn't sure that you would.",
            5 to "Don't be sentimental. I own four of the seven seas. Let's see what you can do with the rest."),
        s(17, "Why he sold it",
            5 to "Forty years ago I sold that cart for a train ticket. It was the best thing I owned, and I sold it.",
            5 to "I've been buying things ever since. None of them were it."),
        s(18, "Top floor",
            5 to "So it's my tower now, is it? Everything else already has your name on it.",
            5 to "I won't make it easy. I'd be insulted if you did."),
        s(19, "Crane's Tower",
            5 to "Good price. Fair price. May I push the cart for a moment? ...It still pulls to the left.",
            0 to "He's laughing. I didn't know he could. He says there's more, up there. He never got that far."),
        s(20, "The Moon",
            6 to "Doctor Io Marsh. Please don't touch the dust, it takes a million years to settle.",
            6 to "You want to open a hotel. Here. Well, it will be nice to have breakfast with someone."),
        s(21, "Someone else's name",
            6 to "I looked up who owns the Moon. I wanted you to have the right form.",
            6 to "It's already taken. All of it, and everything past it. The form is signed 'The Keeper'."),
        s(22, "The far side",
            6 to "The Observatory is all I have. I came here to be alone with the sky.",
            6 to "But it is crowded now, and I find that I don't mind. Make an offer."),
        s(23, "A light that answers",
            6 to "I pointed the telescope at the Sun, very carefully, and blinked a lamp at it.",
            6 to "It blinked back."),
        s(24, "Past everything",
            7 to "Hello. You're early. The last one took four thousand years.",
            0 to "Is that... who is that? Are we talking to the Sun?",
            7 to "Only to the one who looks after it."),
        s(25, "Questions",
            7 to "You bought a street, and then a town. What did you do with them?",
            7 to "You don't have to say. I can see them from here. They're the ones with the lights on."),
        s(26, "The last owner",
            7 to "Mars, the rocks, the rings, the comets. All yours. There's one thing left on the list.",
            7 to "It's warm, it works, and it has five billion years on it. Let's talk."),
        s(27, "Everything",
            7 to "It's yours. Keep it on, please. A lot of people are using it.",
            0 to "So that's all of it. Everything there is, and it began with one cart.",
            5 to "I kept the cart clean for you. There's a child on Corner Street who's been looking at it."),
    )

    /** The next scene to show, or none. They come strictly in order, and each one is told once in a family's life. */
    fun next(e: Empire): Scene? {
        val at = scenes.firstOrNull { it.id !in e.told } ?: return null
        val place = at.id / 4
        val due = when (at.id % 4) {
            0 -> e.landmarks >= place
            1 -> e.landmarks > place || e.landmarks == place && e.owned(place) >= 3
            2 -> e.landmarks > place || e.landmarks == place && e.owned(place) == PER_PLACE
            else -> e.landmarks > place
        }
        return at.takeIf { due }
    }

    fun tell(e: Empire, scene: Int): Empire = e.copy(told = e.told + scene)
}
