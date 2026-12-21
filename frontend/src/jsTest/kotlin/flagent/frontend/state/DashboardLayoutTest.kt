package flagent.frontend.state

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class DashboardLayoutTest {
    @Test
    fun normalizeFillsMissingWidgetsAndDropsUnknown() {
        val state = DashboardLayout.normalize(listOf("crash", "nope", "stats"), listOf("crash", "ghost"))
        assertEquals("crash", state.order.first())
        assertEquals("stats", state.order[1])
        assertTrue(DashboardLayout.widgetIds.all { it in state.order })
        assertEquals(setOf("crash"), state.hidden)
    }

    @Test
    fun moveSwapsNeighbor() {
        val start = DashboardLayout.defaultState()
        val moved = DashboardLayout.move(start, "metrics", -1)
        assertEquals("metrics", moved.order.first())
        assertEquals("stats", moved.order[1])
        val blocked = DashboardLayout.move(moved, "metrics", -1)
        assertEquals(moved.order, blocked.order)
    }

    @Test
    fun toggleHiddenAddsAndRemoves() {
        val start = DashboardLayout.defaultState()
        val hidden = DashboardLayout.toggleHidden(start, "alerts")
        assertTrue("alerts" in hidden.hidden)
        val shown = DashboardLayout.toggleHidden(hidden, "alerts")
        assertFalse("alerts" in shown.hidden)
    }
}
