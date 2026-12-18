package dev.tripmory.core.domain.memories

/** Content-based memory collections shown on the 合集 tab. */
enum class MemoryCategory(
    val id: String,
    val keywords: List<String>,
) {
    FOOD(
        id = "food",
        keywords = listOf(
            "food", "meal", "dish", "cuisine", "restaurant", "seafood", "dessert", "snack",
            "pizza", "hamburger", "sandwich", "bread", "cake", "pastry", "bakery", "coffee",
            "tea", "drink", "beverage", "cocktail", "wine", "beer", "sushi", "noodle", "ramen",
            "pasta", "salad", "fruit", "vegetable", "meat", "steak", "barbecue", "chocolate",
            "produce", "cream", "baked", "breakfast", "lunch", "dinner", "buffet", "picnic",
            "banquet", "dumpling", "rice", "soup", "cheese", "yogurt",
        ),
    ),
    SEA_LAKE(
        id = "sea_lake",
        keywords = listOf(
            "sea", "ocean", "lake", "beach", "coast", "shore", "island", "bay", "harbor",
            "harbour", "pier", "sailboat", "boat", "ship", "yacht", "river", "creek",
            "pond", "lagoon", "waterfall", "water", "wave", "waterfront", "coastline",
            "lakeside", "seaside", "dock", "marina", "sail",
        ),
    ),
    SNOW(
        id = "snow",
        keywords = listOf(
            "snow", "snowy", "winter", "ski", "skiing", "snowman", "frost", "icicle",
            "glacier", "blizzard", "ice", "snowboard", "snowboarding", "sled", "frozen",
        ),
    ),
    NIGHT(
        id = "night",
        keywords = listOf(
            "night", "nightlife", "moon", "moonlight", "star", "starry", "fireworks",
            "neon", "dusk", "twilight", "lamplight", "city lights", "night sky",
        ),
    ),
    CITY(
        id = "city",
        keywords = listOf(
            "city", "skyline", "building", "skyscraper", "street", "town", "architecture",
            "bridge", "house", "road", "tower", "temple", "shop", "store", "urban",
            "monument", "castle", "palace", "plaza", "downtown", "apartment", "church",
            "museum", "stadium", "marketplace", "alley",
        ),
    ),
    NATURE(
        id = "nature",
        keywords = listOf(
            "mountain", "forest", "hill", "valley", "landscape", "meadow", "field", "park",
            "desert", "canyon", "cliff", "volcano", "countryside", "wilderness", "trail",
            "hiking", "hillside", "mountain range", "national park",
        ),
    ),
    PLANTS(
        id = "plants",
        keywords = listOf(
            "flower", "plant", "blossom", "tree", "garden", "rose", "sunflower", "leaf",
            "grass", "flowerpot", "flora", "vegetation", "bouquet", "tulip", "lotus", "maple",
            "cherry blossom",
        ),
    ),
    ANIMALS(
        id = "animals",
        keywords = listOf(
            "animal", "dog", "cat", "bird", "horse", "wildlife", "pet", "fish", "cow",
            "sheep", "rabbit", "panda", "tiger", "lion", "elephant", "monkey", "duck",
            "swan", "insect", "butterfly", "kitten", "puppy", "bear", "giraffe", "zebra",
            "penguin", "dolphin", "whale",
        ),
    ),
    PEOPLE(
        id = "people",
        keywords = listOf(
            "person", "people", "portrait", "selfie", "human", "face", "smile", "child",
            "kid", "man", "woman", "crowd", "group", "couple", "family", "girl", "boy",
            "baby", "pedestrian",
        ),
    ),
}

data class DetectedLabel(
    val text: String,
    val confidence: Float,
)

/**
 * Pure mapping from on-device image labels (English ML Kit labels) to the
 * collection categories. Kept independent of Android so it can be unit-tested.
 *
 * To reduce visible mis-categorisation, each photo gets ONE best category
 * instead of being pushed into several. A very dark photo with no usable
 * labels becomes 夜景 as a last resort.
 */
object MemoryCategoryMatcher {
    const val NIGHT_MAX_LUMINANCE = 0.16f

    fun match(
        labels: List<DetectedLabel>,
        averageLuminance: Float? = null,
    ): List<String> {
        val scores = linkedMapOf<String, Float>()
        labels.forEach { label ->
            val text = label.text.lowercase().trim()
            if (text.isEmpty()) return@forEach
            val tokens = text.split(TOKEN_SEPARATOR).filter { it.isNotEmpty() }
            MemoryCategory.entries.forEach { category ->
                if (category == MemoryCategory.SNOW && text.contains("ice cream")) return@forEach
                if (matches(category, text, tokens)) {
                    val previous = scores[category.id] ?: 0f
                    if (label.confidence > previous) scores[category.id] = label.confidence
                }
            }
        }
        // Generic "people"/"city" labels appear in many photos; when a specific
        // travel category is nearly as confident, prefer the specific one.
        val best = scores.maxByOrNull { (id, confidence) -> effectiveScore(id, confidence) }?.key
        if (best != null) return listOf(best)
        if (averageLuminance != null && averageLuminance <= NIGHT_MAX_LUMINANCE) {
            return listOf(MemoryCategory.NIGHT.id)
        }
        return emptyList()
    }

    private fun effectiveScore(id: String, confidence: Float): Float = when (id) {
        MemoryCategory.PEOPLE.id -> confidence - 0.12f
        MemoryCategory.CITY.id -> confidence - 0.04f
        else -> confidence
    }

    private fun matches(category: MemoryCategory, text: String, tokens: List<String>): Boolean =
        category.keywords.any { keyword ->
            if (' ' in keyword) {
                text.contains(keyword)
            } else {
                tokens.any { token ->
                    token == keyword || token == keyword + "s" || token == keyword + "es"
                }
            }
        }

    private val TOKEN_SEPARATOR = Regex("[^a-z0-9]+")
}
