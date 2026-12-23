package com.inkfernstudio.streettospace.logic

import kotlin.math.pow

const val PLACES = 7
const val PER_PLACE = 5
const val BUSINESSES = PLACES * PER_PLACE

/** How much dearer each level is than the one before. */
const val GROWTH = 1.13

/** Seconds until the very first level has paid for itself, and how much longer each business takes than the one before. */
private const val PAY = 24.0
private const val SLOW = 1.95

class Business(val id: Int, val name: String, val firstIdea: String, val secondIdea: String) {
    val place get() = id / PER_PLACE
    val slot get() = id % PER_PLACE

    /** Price of the first level. */
    val cost: Double get() = 5.0 * 9.4.pow(id)

    /** Coins a second from one level before anything helps. */
    val income: Double get() = cost / (PAY * SLOW.pow(id))
}

class Place(val id: Int, val name: String, val landmark: String, val owner: Int, val ideas: List<String>) {
    /** What the owner of the landmark asks for before any haggling. */
    val price: Double get() = 5.0 * 9.4.pow((id + 1) * PER_PLACE) * 2.2
}

/** Everybody with a face. The number is the portrait. */
val PEOPLE = listOf(
    "Nila", "Mrs Plum", "Mayor Pike", "Dame Odette", "Governor Brock", "Sterling Crane", "Dr Io Marsh", "The Keeper",
    "Tomas", "Bea", "Old Finn", "Priya", "Officer Dunn", "Zuri", "Mr Lomax", "Kit",
)

object Catalog {
    val places = listOf(
        Place(0, "Corner Street", "Clock Arcade", 1, listOf("Fresh paint for every door", "A louder bell", "Lights left on at night")),
        Place(1, "Market Town", "Town Hall Square", 2, listOf("Saturday market", "Free samples", "Night buses")),
        Place(2, "Big City", "Grand Exchange", 3, listOf("One card for every shop", "Billboards that wink", "Doors that never close")),
        Place(3, "The Country", "The Mint", 4, listOf("One timetable", "Holiday Mondays", "Sleeper trains")),
        Place(4, "The World", "Crane Tower", 5, listOf("Same day anywhere", "A tune everyone hums", "Follow the sun")),
        Place(5, "The Moon", "Far Side Observatory", 6, listOf("Moon boots for all", "One small discount", "Two-week daylight")),
        Place(6, "The Sun", "The Sun", 7, listOf("Free delivery to Neptune", "Say hello to everyone", "Time is only a habit")),
    )

    val businesses = listOf(
        Triple("Fruit Cart", "Taste one first", "Mangoes by post"),
        Triple("Bike Repair", "Fixed while you wait", "Bells with your name"),
        Triple("Bakery", "Warm bread at five", "The crooked bun"),
        Triple("Barber Shop", "Jokes with every cut", "Beards by appointment"),
        Triple("Corner Shop", "Open one hour longer", "The shelf of odd things"),
        Triple("Farm", "Tractors that text", "Square melons"),
        Triple("Cinema", "Double butter", "Films on the roof"),
        Triple("Garage", "Honest bills", "Cars that wash themselves"),
        Triple("Supermarket", "Trolleys that go straight", "Ten more tills"),
        Triple("Hotel", "Softer pillows", "Breakfast until noon"),
        Triple("Taxi Fleet", "Drivers who listen", "Electric cabs"),
        Triple("TV Station", "The late show", "A channel for cats"),
        Triple("Hospital", "Shorter queues", "Nurses paid double"),
        Triple("Stadium", "Seats with a view", "Roof that opens"),
        Triple("Office Tower", "Windows that open", "Fridays off"),
        Triple("Railway", "Trains on time", "Tracks through the hills"),
        Triple("Wind Farm", "Taller towers", "Sell the breeze"),
        Triple("Car Factory", "Robots that whistle", "Paint in any colour"),
        Triple("Big Bank", "No small print", "Vault tours"),
        Triple("Airport", "Bags come first", "A fifth runway"),
        Triple("Harbour", "Cranes that dance", "Ships without crews"),
        Triple("Airline", "Room for knees", "Paris for lunch"),
        Triple("Phone Maker", "A battery that lasts", "Phones that fold"),
        Triple("Film Studio", "Write it twice", "The endless sequel"),
        Triple("Ocean Lab", "Talk to whales", "Power from the tides"),
        Triple("Rocket Yard", "Land it, use it again", "Launch on the hour"),
        Triple("Moon Hotel", "Earth-view rooms", "Low gravity pool"),
        Triple("Moon Farm", "Tomatoes under glass", "Cheese, of course"),
        Triple("Helium Mine", "Diggers that hum", "Dig after dark"),
        Triple("Moon Train", "Magnets, no wheels", "Once round in an hour"),
        Triple("Mars Town", "Grow a red forest", "Rain on Tuesdays"),
        Triple("Asteroid Mine", "Lasso the big ones", "Gold by the mountain"),
        Triple("Ring Resort", "Skate on Saturn", "Rooms on every ring"),
        Triple("Comet Post", "Letters by tail", "Yesterday delivery"),
        Triple("Star Mirror", "Polish it daily", "Catch every ray"),
    ).mapIndexed { i, (name, a, b) -> Business(i, name, a, b) }

    fun inPlace(place: Int) = businesses.subList(place * PER_PLACE, place * PER_PLACE + PER_PLACE)

    /** Eight homes, one for each step up in the world. */
    val homes = listOf("A tent", "A rented room", "A town house", "A city flat", "A country villa", "A private island", "A house on the Moon", "A palace in the sky")
    fun homeCost(home: Int): Double = if (home == 0) 0.0 else 5.0 * 9.4.pow((home - 1) * PER_PLACE + 2.6) * 12
    /** Hours of earnings that wait for you while you are away. */
    val homeHours = listOf(2, 4, 6, 8, 12, 16, 20, 24)

    val treasures = listOf(
        "Red bicycle", "Record player", "Brass telescope", "Little yellow car", "Grand piano", "Racing horse", "Hot-air balloon",
        "Sailing boat", "Dinosaur bone", "Private jet", "Submarine", "Moon buggy", "Robot butler", "A small planet",
    )
    fun treasureCost(i: Int): Double = 5.0 * 9.4.pow(1.8 + i * 2.35) * 25

    val firstNames = listOf(
        "Ada", "Bruno", "Cleo", "Dev", "Esme", "Farid", "Gita", "Hugo", "Ines", "Jonah", "Keiko", "Luca", "Maya", "Nuno", "Olga", "Pema",
        "Quinn", "Rosa", "Sami", "Tara", "Umar", "Vera", "Wes", "Yuki",
    )
}

/** What a manager is good at. You pick one of three for each business. */
enum class Skill(val title: String, val line: String) {
    SELLER("Seller", "Earns 2 times more"),
    NIGHT("Night owl", "Earns 4 times more while you are away"),
    SAVER("Saver", "Every level costs 20% less"),
}

/** The gift an heir is born with. */
enum class Gift(val title: String, val line: String) {
    TALKER("Smooth talker", "Owners are one step more patient, and drop further"),
    BUILDER("Builder", "Every level costs 15% less"),
    CHARMER("Charmer", "Your taps earn 5 times more"),
    DREAMER("Dreamer", "Earns 2 times more while you are away"),
    SPARK("Bright spark", "Ideas cost 40% less"),
}

/** What stars buy. They last for every generation after. */
enum class Perk(val title: String, val line: String, val price: Int, val max: Int) {
    BLOOD("Good blood", "All earnings +50%", 3, 25),
    START("Head start", "Begin with 10 more levels of every street business", 4, 5),
    HANDS("Quick hands", "Taps earn 2 times more", 2, 8),
    SLEEP("Deep sleep", "2 more hours of earnings while away", 5, 6),
    TONGUE("Silver tongue", "Owners are one step more patient", 12, 2),
    BULK("Bulk price", "Every level costs 4% less", 6, 5),
    STREAK("Hot streak", "Rush lasts 5 seconds longer", 4, 4),
    THINK("Quick thinking", "Ideas cost 10% less", 6, 5),
    FRIENDS("Old friends", "Managers ask for half as much", 8, 3),
    PARCEL("Lucky parcels", "Parcels hold 2 times more", 5, 4),
    ;

    fun cost(level: Int): Int = (price * 1.7.pow(level)).toInt()
}
