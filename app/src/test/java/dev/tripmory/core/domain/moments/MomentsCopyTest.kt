package dev.tripmory.core.domain.moments

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MomentsCopyTest {
    private val input = MomentsInput(
        tripTitle = "南京市 · 2天",
        dayCount = 2,
        photoCount = 16,
        placeNames = listOf("和善园", "夫子庙", "招商银行"),
    )

    @Test
    fun `local options use only trip facts`() {
        val options = MomentsCopy.localOptions(input)
        assertEquals(MomentsCopy.STYLE_COUNT, options.size)
        assertTrue(options.all { it.contains("16 张照片") })
        assertTrue(options.any { it.contains("和善园") })
        assertTrue(options.none { it.contains("雪") })
    }

    @Test
    fun `ai prompt contains trip facts and style instructions`() {
        val prompt = MomentsCopy.prompt(input)
        assertTrue(prompt.contains("温柔、简洁、日常"))
        assertTrue(prompt.contains("南京市"))
        assertTrue(prompt.contains("和善园"))
    }

    @Test
    fun `parses three separated AI options`() {
        val parsed = MomentsCopy.parseAiOptions(
            """
            南京的两天，风很轻。
            ---
            南京 · 2天｜16张照片。
            ---
            下次还想再来南京。
            """.trimIndent(),
        )
        assertEquals(3, parsed?.size)
        assertEquals("南京的两天，风很轻。", parsed?.first())
        assertNull(MomentsCopy.parseAiOptions("只有一条"))
    }
}
