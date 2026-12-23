package flagent.service.import

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class UnleashImportMapperTest {

    @Test
    fun mapsEnabledFeatureRolloutAndVariants() {
        val flags = UnleashImportMapper.toFlags(
            """
            {
              "version": 1,
              "features": [
                {
                  "name": "new-checkout",
                  "description": "Checkout rollout",
                  "enabled": true,
                  "strategies": [
                    { "name": "flexibleRollout", "parameters": { "rollout": "40" } }
                  ],
                  "variants": [
                    { "name": "control", "weight": 500 },
                    { "name": "treatment", "weight": 500 }
                  ]
                }
              ]
            }
            """.trimIndent()
        )
        assertEquals(1, flags.size)
        val flag = flags.single()
        assertEquals("new-checkout", flag.key)
        assertEquals("Checkout rollout", flag.description)
        assertTrue(flag.enabled)
        assertEquals(listOf("control", "treatment"), flag.variants.map { it.key })
        assertEquals(40, flag.segments.single().rolloutPercent)
        assertEquals(100, flag.segments.single().distributions.sumOf { it.percent })
    }

    @Test
    fun mapsLegacyExportWithoutVersion() {
        val flags = UnleashImportMapper.toFlags(
            """{"features":[{"name":"kill-switch","enabled":false}]}"""
        )
        assertEquals("kill-switch", flags.single().key)
        assertEquals(false, flags.single().enabled)
        assertTrue(flags.single().segments.isEmpty())
    }
}
