package dev.tripmory.core.domain.moments

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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
    fun `local options read like a real post without statistics`() {
        val options = MomentsCopy.localOptions(input)
        assertEquals(MomentsCopy.STYLE_COUNT, options.size)
        assertTrue(options.any { it.contains("南京") })
        assertTrue(options.any { it.contains("🌿") })
        assertTrue(options.any { it.contains("📷") })
        assertTrue(options.none { it.contains("张照片") || it.contains("个地方") })
        assertFalse(options.any { it.contains("16") || it.contains("和善园") })
    }

    @Test
    fun `ai prompt asks for natural posts without stats and allows emoji`() {
        val prompt = MomentsCopy.prompt(input)
        assertTrue(prompt.contains("温柔、简洁、日常"))
        assertTrue(prompt.contains("emoji"))
        assertTrue(prompt.contains("不要写照片数量"))
        assertTrue(prompt.contains("南京市"))
    }

    @Test
    fun `parses three separated AI options`() {
        val parsed = MomentsCopy.parseAiOptions(
            """
            南京的两天，风很轻。
            ---
            南京 · 2天｜走走停停，刚刚好。📷
            ---
            下次还想再来南京。
            """.trimIndent(),
        )
        assertEquals(3, parsed?.size)
        assertEquals("南京的两天，风很轻。", parsed?.first())
        assertNull(MomentsCopy.parseAiOptions("只有一条"))
    }
}
