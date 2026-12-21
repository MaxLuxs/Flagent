package flagent.frontend.state

import androidx.compose.runtime.mutableStateOf
import kotlinx.browser.localStorage

private const val SIDEBAR_COLLAPSED_KEY = "flagent_sidebar_collapsed"

object SidebarState {
    val collapsed = mutableStateOf(false)

    init {
        collapsed.value = localStorage.getItem(SIDEBAR_COLLAPSED_KEY) == "1"
    }

    fun setCollapsed(value: Boolean) {
        collapsed.value = value
        localStorage.setItem(SIDEBAR_COLLAPSED_KEY, if (value) "1" else "0")
    }

    fun toggle() {
        setCollapsed(!collapsed.value)
    }
}
