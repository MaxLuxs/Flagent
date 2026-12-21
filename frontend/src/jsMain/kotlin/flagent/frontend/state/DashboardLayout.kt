package flagent.frontend.state

import kotlinx.browser.localStorage

data class DashboardLayoutState(
    val order: List<String>,
    val hidden: Set<String>
)

object DashboardLayout {
    const val STORAGE_KEY = "flagent_dashboard_layout"

    val widgetIds = listOf(
        "stats",
        "metrics",
        "crash",
        "quickLinks",
        "health",
        "topFlags",
        "alerts",
        "recent",
        "actions"
    )

    fun defaultState(): DashboardLayoutState =
        DashboardLayoutState(order = widgetIds, hidden = emptySet())

    fun normalize(order: List<String>, hidden: Collection<String>): DashboardLayoutState {
        val seen = linkedSetOf<String>()
        order.forEach { id ->
            if (id in widgetIds) seen += id
        }
        widgetIds.forEach { id ->
            if (id !in seen) seen += id
        }
        val hiddenIds = hidden.filter { it in widgetIds }.toSet()
        return DashboardLayoutState(order = seen.toList(), hidden = hiddenIds)
    }

    fun load(): DashboardLayoutState {
        val raw = localStorage.getItem(STORAGE_KEY) ?: return defaultState()
        val parts = raw.split("|", limit = 2)
        val order = parts.getOrNull(0)?.split(",")?.map { it.trim() }?.filter { it.isNotEmpty() } ?: emptyList()
        val hidden = parts.getOrNull(1)?.split(",")?.map { it.trim() }?.filter { it.isNotEmpty() } ?: emptyList()
        return normalize(order, hidden)
    }

    fun save(state: DashboardLayoutState) {
        val normalized = normalize(state.order, state.hidden)
        val hidden = normalized.order.filter { it in normalized.hidden }.joinToString(",")
        localStorage.setItem(STORAGE_KEY, normalized.order.joinToString(",") + "|" + hidden)
    }

    fun move(state: DashboardLayoutState, id: String, delta: Int): DashboardLayoutState {
        val order = state.order.toMutableList()
        val index = order.indexOf(id)
        if (index < 0) return normalize(state.order, state.hidden)
        val target = (index + delta).coerceIn(0, order.lastIndex)
        if (target == index) return state
        order.removeAt(index)
        order.add(target, id)
        return normalize(order, state.hidden)
    }

    fun toggleHidden(state: DashboardLayoutState, id: String): DashboardLayoutState {
        if (id !in widgetIds) return state
        val hidden = state.hidden.toMutableSet()
        if (!hidden.add(id)) hidden.remove(id)
        return normalize(state.order, hidden)
    }
}
