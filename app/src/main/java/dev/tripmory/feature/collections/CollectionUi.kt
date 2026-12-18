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
    else -> R.string.collections_unknown_category
}

fun memoryCategoryAccent(categoryId: String): Color = when (categoryId) {
    MemoryCategory.FOOD.id -> Color(0xFFFFA45B)
    MemoryCategory.SEA_LAKE.id -> Color(0xFF57AFFF)
    MemoryCategory.SNOW.id -> Color(0xFFA28BFF)
    MemoryCategory.NIGHT.id -> Color(0xFF5C6DFF)
    else -> Color(0xFF8E8E93)
}
