package flagent.frontend.state

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class FlagUiStateTest {
    @Test
    fun publishUpdatesKeyForFlag() {
        FlagUiState.publish(42, "old_key")
        assertEquals("old_key", FlagUiState.keyFor(42))
        FlagUiState.publish(42, "new_key")
        assertEquals("new_key", FlagUiState.keyFor(42))
        assertNull(FlagUiState.keyFor(7))
    }
}
