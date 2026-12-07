package com.factory.wordflowdailymindpuzzles.data

object WordBank {
    val scrambleWords: List<String> = listOf(
        "APPLE", "BEACH", "CLOUD", "DANCE", "EAGLE", "FLAME", "GRAPE", "HOUSE", "IMAGE", "JELLY",
        "LEMON", "MONEY", "NIGHT", "OCEAN", "PIANO", "QUEEN", "RIVER", "STONE", "TIGER", "UNITY",
        "VOICE", "WATER", "YOUTH", "BREAD", "CANDY", "DREAM", "EARTH", "FRUIT", "GARDEN", "HONEY",
        "ISLAND", "JACKET", "KITTEN", "LADDER", "MARKET", "NATURE", "ORANGE", "PENCIL", "RABBIT",
        "SILVER", "TURTLE", "VELVET", "WINTER", "YELLOW", "ANCHOR", "BASKET", "CASTLE", "DOLPHIN",
        "ELEPHANT", "FEATHER", "GALAXY", "HARVEST", "JOURNEY", "KINGDOM", "LANTERN", "MEADOW",
        "NOTEBOOK", "ORCHARD", "PUZZLE", "RAINBOW", "SUNSET", "TREASURE", "VOLCANO", "WHISPER",
        "CRYSTAL", "DIAMOND", "ECLIPSE", "FOUNTAIN", "GLACIER", "HORIZON", "ICEBERG", "JASMINE",
        "KOALA", "LAGOON", "MYSTERY", "NEBULA", "OASIS", "PELICAN", "QUARTZ", "RIPPLE", "SPARROW",
        "TORNADO", "UNICORN", "CANYON", "DESERT", "FALCON", "GRANITE", "HAMMOCK", "IGLOO", "JUNGLE",
        "KETTLE", "LAVENDER", "MARBLE", "NECTAR", "OYSTER", "PEACOCK", "QUIVER", "ROCKET", "SATURN",
        "THUNDER", "URCHIN", "VIOLET", "WALNUT", "PLANET", "COMET", "METEOR"
    )

    /**
     * Common real-word anagrams of bank words. Hand-curated, so not exhaustive. A guess that matches
     * one of these is treated as "a word, but not today's" instead of a failed attempt.
     */
    val scrambleAlternates: Map<String, List<String>> = mapOf(
        "EARTH" to listOf("HEART", "HATER"),
        "NIGHT" to listOf("THING"),
        "STONE" to listOf("NOTES", "TONES", "ONSET"),
        "LEMON" to listOf("MELON"),
        "DESERT" to listOf("RESTED"),
        "SILVER" to listOf("SLIVER", "LIVERS"),
        "PLANET" to listOf("PLATEN"),
        "DANCE" to listOf("CANED"),
        "BREAD" to listOf("BEARD", "BARED"),
        "DREAM" to listOf("ARMED"),
        "OCEAN" to listOf("CANOE"),
        "CASTLE" to listOf("CLEATS"),
        "METEOR" to listOf("REMOTE"),
        "NECTAR" to listOf("RECANT", "TRANCE")
    )

    val wordSearchCategories: Map<String, List<String>> = mapOf(
        "Animals" to listOf("CAT", "LION", "TIGER", "ZEBRA", "PANDA", "EAGLE", "RABBIT", "DOLPHIN"),
        "Nature" to listOf("RIVER", "MOUNTAIN", "FOREST", "OCEAN", "DESERT", "VOLCANO", "GLACIER", "CANYON"),
        "Food" to listOf("PIZZA", "BURGER", "PASTA", "SALAD", "COOKIE", "MANGO", "BANANA", "CHEESE"),
        "Space" to listOf("PLANET", "COMET", "GALAXY", "ROCKET", "METEOR", "ORBIT", "NEBULA", "SATURN")
    )
}
