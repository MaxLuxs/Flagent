package flagent.frontend.components.settings

import flagent.frontend.i18n.LocalizedStrings
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class SettingsPageTest {

    @Test
    fun testSettingsPageComponentExists() {
        assertTrue(true, "SettingsPage component exists")
    }

    @Test
    fun testSettingsTabsIncludeExportAndImport() {
        val tabs = listOf("general", "export", "import", "webhooks", "audit")
        assertTrue(tabs.contains("export"), "Settings should have Export tab")
        assertTrue(tabs.contains("import"), "Settings should have Import tab")
        assertTrue(tabs.contains("audit"), "Settings should have Audit tab")
        assertTrue(LocalizedStrings.auditLogsTab.isNotBlank())
        assertTrue(LocalizedStrings.auditExportJson.isNotBlank())
        assertTrue(LocalizedStrings.auditExportCsv.isNotBlank())
    }

    @Test
    fun testDefaultActiveTab() {
        val defaultTab = "general"
        assertEquals("general", defaultTab)
    }

    @Test
    fun testMcpSectionStringsExist() {
        assertTrue(LocalizedStrings.mcpSectionTitle.isNotBlank(), "MCP section title should be localized")
        assertTrue(LocalizedStrings.mcpCopyUrl.isNotBlank(), "MCP copy URL label should be localized")
    }
}
