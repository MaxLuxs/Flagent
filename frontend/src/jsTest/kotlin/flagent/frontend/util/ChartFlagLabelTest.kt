package flagent.frontend.util

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ChartFlagLabelTest {
    @Test
    fun sharedPrefixKeysStayDistinctBySuffix() {
        val keys = listOf(
            "ui_polish_1797794795789_d_renamed",
            "ui_polish_1797794895752_d_renamed",
            "ui_polish_1797795025821_d_renamed",
            "ui_recheck_1797795996951_d_renamed",
        )
        val labels = distinctFlagChartLabels(keys)
        assertEquals(keys.size, labels.toSet().size)
        assertTrue(labels.none { it.startsWith("ui_polish") || it.startsWith("ui_recheck") })
        assertTrue(labels[0].contains("1797794795789"))
        assertTrue(labels[1].contains("1797794895752"))
        assertTrue(labels[2].contains("1797795025821"))
        assertTrue(labels[3].contains("1797795996951"))
    }

    @Test
    fun uniqueDescriptionsWinOverKeys() {
        val labels = distinctFlagChartLabels(
            keys = listOf("ui_polish_1_d_renamed", "ui_polish_2_d_renamed"),
            descriptions = listOf("Checkout button", "Search ranking"),
        )
        assertEquals(listOf("Checkout button", "Search ranking"), labels)
    }

    @Test
    fun duplicateDescriptionsFallBackToKeySuffix() {
        val labels = distinctFlagChartLabels(
            keys = listOf("alpha_flag_one", "alpha_flag_two"),
            descriptions = listOf("same", "same"),
        )
        assertEquals(2, labels.toSet().size)
        assertTrue(labels[0].endsWith("one"))
        assertTrue(labels[1].endsWith("two"))
    }

    @Test
    fun narrowBudgetDropsSharedTailAndKeepsTimestamp() {
        val keys = listOf(
            "ui_polish_1797794795789_d_renamed",
            "ui_polish_1797795352493_m_renamed",
        )
        val labels = distinctFlagChartLabels(keys, maxLen = 16)
        assertEquals(keys.size, labels.toSet().size)
        assertTrue(labels.all { it.length <= 16 })
        assertTrue(labels[0] != labels[1])
        assertTrue(labels.none { it.startsWith("ui_polish") })
    }

    @Test
    fun shortUniqueKeysStayIntact() {
        val keys = listOf("flag_a", "flag_b")
        assertEquals(keys, distinctFlagChartLabels(keys))
    }

    @Test
    fun uniqueDescriptionsStayReadableWhenNarrow() {
        val labels = distinctFlagChartLabels(
            keys = listOf("new_checkout", "second_flag"),
            descriptions = listOf("New checkout flow", "Second flag"),
            maxLen = 16,
        )
        assertEquals("New checkout fl…", labels[0])
        assertEquals("Second flag", labels[1])
    }
}
