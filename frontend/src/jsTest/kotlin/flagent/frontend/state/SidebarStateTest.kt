package flagent.frontend.state

import kotlinx.browser.localStorage
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SidebarStateTest {
    @AfterTest
    fun cleanup() {
        SidebarState.setCollapsed(false)
        localStorage.removeItem("flagent_sidebar_collapsed")
    }

    @Test
    fun togglePersistsCollapsedFlag() {
        SidebarState.setCollapsed(false)
        SidebarState.toggle()
        assertTrue(SidebarState.collapsed.value)
        assertEquals("1", localStorage.getItem("flagent_sidebar_collapsed"))
        SidebarState.toggle()
        assertFalse(SidebarState.collapsed.value)
        assertEquals("0", localStorage.getItem("flagent_sidebar_collapsed"))
    }
}
