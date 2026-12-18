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
        val place = input.tripTitle?.let(::shortPlaceName)
        val where = place ?: "这趟旅行"
        val arrival = if (place != null) "来${place}啦" else "出门走走啦"
        return listOf(
            if (place != null) {
                "在${place}的${input.dayCount}天，风很轻，时间很慢。把喜欢的瞬间都收进相册，也收进心里。🌿✨"
            } else {
                "这趟旅行的${input.dayCount}天，风很轻，时间很慢。把喜欢的瞬间都收进相册，也收进心里。🌿✨"
            },
            "${where} · ${input.dayCount}天，走走停停，刚刚好。📷💛",
            "${arrival}～吃到了想吃的，也看到了想看的。下次还来！🍜🌇",
        )
    }

    fun prompt(input: MomentsInput): String {
        val place = input.tripTitle?.let(::shortPlaceName) ?: "这趟旅行"
        val places = input.placeNames.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
        val namedPlaces = if (places.isEmpty()) "未记录具体地点" else places.joinToString("、")
        return buildString {
            append("请为一次旅行写 3 条朋友圈文案，风格依次是：温柔、简洁、日常。")
            append("要求：像真人发的朋友圈，短句、有当下情绪和画面感，可以自然加 1～2 个合适的 emoji；")
            append("不要写照片数量、地点数量，不要列清单或统计数据，不要写成总结报告；")
            append("不要编造数据之外的景点、人物或事件；每条不超过 60 字。")
            append("只输出 3 条正文，用单独一行 --- 分隔，不要编号或标题。\n\n")
            append("目的地/标题：").append(place).append('\n')
            append("天数：").append(input.dayCount).append('\n')
            append("可参考的地点（不必全部写进去）：").append(namedPlaces).append('\n')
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
