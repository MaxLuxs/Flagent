package flagent.frontend.state

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * Shared flag key cache so breadcrumbs and the flag header stay in sync after rename.
 */
object FlagUiState {
    var keysById by mutableStateOf<Map<Int, String>>(emptyMap())
        private set

    fun keyFor(flagId: Int): String? = keysById[flagId]

    fun publish(flagId: Int, key: String) {
        if (keysById[flagId] == key) return
        keysById = keysById + (flagId to key)
    }
}
