package dev.tripmory.core.domain.moments

data class MomentsInput(
    val tripTitle: String?,
    val dayCount: Int,
    val photoCount: Int,
    val placeNames: List<String>,
)

/**
 * Local, deterministic copy for Moments. Three styles are always available and
 * only use real trip facts; an optional DeepSeek prompt can replace them.
 */
object MomentsCopy {
    const val STYLE_COUNT = 3

    fun localOptions(input: MomentsInput): List<String> {
        val place = input.tripTitle?.let(::shortPlaceName) ?: "这趟旅行"
        val places = input.placeNames.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
        val placeCount = places.size
        val placeText = if (placeCount > 0) "，走过 $placeCount 个地方" else ""
        val namedPlaces = if (places.size <= 3) places.joinToString("、") else places.take(3).joinToString("、") + "等"
        val namedSentence = if (namedPlaces.isNotEmpty()) "喜欢$namedPlaces。" else "下次还想再来。"
        return listOf(
            "在${place}的${input.dayCount}天，拍下 ${input.photoCount} 张照片$placeText。把喜欢的风景，都收进相册里。",
            "${place} · ${input.dayCount}天｜${input.photoCount} 张照片$placeText。慢慢走，慢慢看，把日子过成喜欢的样子。",
            "这趟${place}，走走停停，拍下 ${input.photoCount} 张照片，好多舍不得删。$namedSentence",
        )
    }

    fun prompt(input: MomentsInput): String {
        val place = input.tripTitle?.let(::shortPlaceName) ?: "这趟旅行"
        val places = input.placeNames.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
        val namedPlaces = if (places.isEmpty()) "未记录具体地点" else places.joinToString("、")
        return buildString {
            append("请为一次旅行写 3 条朋友圈文案，风格依次是：温柔、简洁、日常。")
            append("每条不超过 70 字，中文，第一人称；只使用下面提供的真实信息，不要编造地点、人物或事件。")
            append("只输出 3 条正文，用单独一行 --- 分隔，不要编号或标题。\n\n")
            append("目的地/标题：").append(place).append('\n')
            append("天数：").append(input.dayCount).append("；照片数：").append(input.photoCount)
            append("；地点：").append(namedPlaces).append('\n')
        }
    }

    /** Accepts an AI response with 3 `---`-separated snippets; otherwise null. */
    fun parseAiOptions(raw: String): List<String>? {
        val parts = raw.split(Regex("(?m)^\\s*---\\s*$"))
            .map { it.trim() }
            .filter { it.isNotEmpty() }
        if (parts.size < STYLE_COUNT) return null
        return parts.take(STYLE_COUNT).map { option ->
            option.replace(Regex("^\\d+[.、)]\\s*"), "")
                .replace(Regex("^(温柔|简洁|日常)\\s*[:：]\\s*"), "")
                .trim()
                .take(120)
        }
    }

    private fun shortPlaceName(raw: String): String? {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return null
        val beforeDot = trimmed.substringBefore(" · ").trim()
        val candidate = if (beforeDot.isNotEmpty()) beforeDot else trimmed
        if (candidate.none { it in '\u4e00'..'\u9fff' }) return null
        return candidate
    }
}
