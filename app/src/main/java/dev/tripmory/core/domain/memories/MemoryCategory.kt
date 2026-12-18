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
            "pizza", "hamburger", "sandwich", "bread", "cake", "pastry", "coffee", "tea",
            "drink", "beverage", "cocktail", "wine", "beer", "sushi", "noodle", "pasta",
            "salad", "fruit", "vegetable", "meat", "barbecue", "chocolate", "produce",
            "cream", "baked", "breakfast", "lunch", "dinner", "buffet", "picnic", "banquet",
        ),
    ),
    SEA_LAKE(
        id = "sea_lake",
        keywords = listOf(
            "sea", "ocean", "lake", "beach", "coast", "shore", "island", "bay", "harbor",
            "harbour", "pier", "sailboat", "boat", "ship", "yacht", "river", "creek",
            "pond", "lagoon", "waterfall", "water", "wave", "waterfront", "coastline",
            "lakeside", "seaside", "resort", "dock", "marina", "sail",
        ),
    ),
    SNOW(
        id = "snow",
        keywords = listOf(
            "snow", "snowy", "winter", "ski", "skiing", "snowman", "frost", "icicle",
            "glacier", "blizzard", "ice", "snowboard", "snowboarding", "sled",
        ),
    ),
    NIGHT(
        id = "night",
        keywords = listOf(
            "night", "nightlife", "moon", "moonlight", "star", "starry", "fireworks",
            "neon", "dusk", "twilight", "evening", "lamplight", "city lights", "night sky",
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
 * At most two categories are suggested per photo; when a night photo is too
 * dark for labels, average luminance becomes a fallback signal.
 */
object MemoryCategoryMatcher {
    const val NIGHT_MAX_LUMINANCE = 0.22f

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
        if (averageLuminance != null && averageLuminance <= NIGHT_MAX_LUMINANCE) {
            val previous = scores[MemoryCategory.NIGHT.id] ?: 0f
            if (0.35f > previous) scores[MemoryCategory.NIGHT.id] = 0.35f
        }
        return scores.entries
            .sortedByDescending { it.value }
            .take(MAX_CATEGORIES)
            .map { it.key }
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

    private const val MAX_CATEGORIES = 2
    private val TOKEN_SEPARATOR = Regex("[^a-z0-9]+")
}
