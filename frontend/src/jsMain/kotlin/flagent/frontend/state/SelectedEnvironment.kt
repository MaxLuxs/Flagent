package flagent.frontend.state

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.browser.localStorage

private const val STORAGE_KEY = "flagent_environment_id"

object SelectedEnvironment {
    var id by mutableStateOf(localStorage.getItem(STORAGE_KEY)?.toLongOrNull())
        private set

    fun select(value: Long?) {
        id = value
        if (value == null) {
            localStorage.removeItem(STORAGE_KEY)
        } else {
            localStorage.setItem(STORAGE_KEY, value.toString())
        }
    }
}
