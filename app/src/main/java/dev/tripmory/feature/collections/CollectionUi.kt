package dev.tripmory.feature.collections

import androidx.annotation.StringRes
import androidx.compose.ui.graphics.Color
import dev.tripmory.R
import dev.tripmory.core.domain.memories.MemoryCategory

@StringRes
fun memoryCategoryTitleRes(categoryId: String): Int = when (categoryId) {
    MemoryCategory.FOOD.id -> R.string.collections_category_food
    MemoryCategory.SEA_LAKE.id -> R.string.collections_category_sea_lake
    MemoryCategory.SNOW.id -> R.string.collections_category_snow
    MemoryCategory.NIGHT.id -> R.string.collections_category_night
    MemoryCategory.CITY.id -> R.string.collections_category_city
    MemoryCategory.NATURE.id -> R.string.collections_category_nature
    MemoryCategory.PLANTS.id -> R.string.collections_category_plants
    MemoryCategory.ANIMALS.id -> R.string.collections_category_animals
    MemoryCategory.PEOPLE.id -> R.string.collections_category_people
    else -> R.string.collections_unknown_category
}

fun memoryCategoryAccent(categoryId: String): Color = when (categoryId) {
    MemoryCategory.FOOD.id -> Color(0xFFFFA45B)
    MemoryCategory.SEA_LAKE.id -> Color(0xFF57AFFF)
    MemoryCategory.SNOW.id -> Color(0xFFA28BFF)
    MemoryCategory.NIGHT.id -> Color(0xFF5C6DFF)
    MemoryCategory.CITY.id -> Color(0xFFFF8FB3)
    MemoryCategory.NATURE.id -> Color(0xFF6FCF97)
    MemoryCategory.PLANTS.id -> Color(0xFF7CC47F)
    MemoryCategory.ANIMALS.id -> Color(0xFFF7C948)
    MemoryCategory.PEOPLE.id -> Color(0xFF9AA7FF)
    else -> Color(0xFF8E8E93)
}
