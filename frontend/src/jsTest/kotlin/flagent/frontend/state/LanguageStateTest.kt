package flagent.frontend.state

import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals

class LanguageStateTest {
    @AfterTest
    fun restore() {
        LanguageState.set("en")
    }

    @Test
    fun acceptsRussianEnglishAndChinese() {
        LanguageState.set("ru")
        assertEquals("ru", LanguageState.current.value)
        LanguageState.set("zh")
        assertEquals("zh", LanguageState.current.value)
        LanguageState.set("zh-CN")
        assertEquals("zh", LanguageState.current.value)
        LanguageState.set("de")
        assertEquals("en", LanguageState.current.value)
    }
}
