package com.inkfernstudio.babyphoneanimals.logic

/** The order is the order in the meadow. Saved files use the names, so never rename one. */
enum class Animal(val food: Food, val ground: Ground) {
    COW(Food.CLOVER, Ground.MOSS),
    PIG(Food.APPLE, Ground.SKY),
    SHEEP(Food.CLOVER, Ground.CLAYPOT),
    HORSE(Food.CARROT, Ground.SAGE),
    ROOSTER(Food.CORN, Ground.SKY),
    DUCK(Food.BREAD, Ground.LAKE),
    DOG(Food.BONE, Ground.BLUSH),
    CAT(Food.FISH, Ground.BUTTER),
    MOUSE(Food.CHEESE, Ground.CLAYPOT),
    FROG(Food.CORN, Ground.BLUSH),
    OWL(Food.BREAD, Ground.LAKE),
    MONKEY(Food.BANANA, Ground.SAGE),
    LION(Food.BONE, Ground.SKY),
    ELEPHANT(Food.APPLE, Ground.BUTTER),
    BEAR(Food.HONEY, Ground.MOSS),
}

enum class Food { CLOVER, APPLE, CARROT, CORN, BREAD, BONE, FISH, CHEESE, BANANA, HONEY }

/** A felt colour for a whole screen, by day and in the evening. */
enum class Ground(val day: Int, val evening: Int) {
    OAT(0xFFEBDCC4.toInt(), 0xFF4A3F3A.toInt()),
    MOSS(0xFF9DB07C.toInt(), 0xFF3F4C38.toInt()),
    SKY(0xFFA8C8D6.toInt(), 0xFF35495C.toInt()),
    CLAYPOT(0xFFD99A78.toInt(), 0xFF5F3F35.toInt()),
    SAGE(0xFFBCCBB0.toInt(), 0xFF3E4C45.toInt()),
    LAKE(0xFF7FB0AE.toInt(), 0xFF2C484C.toInt()),
    BLUSH(0xFFEABFB3.toInt(), 0xFF5A3F45.toInt()),
    BUTTER(0xFFF0D48C.toInt(), 0xFF5B4A2E.toInt()),
    NIGHT(0xFF3B4668.toInt(), 0xFF283150.toInt()),
}
