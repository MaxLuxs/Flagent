package flagent.service.import

import com.fasterxml.jackson.annotation.JsonIgnoreProperties
import com.fasterxml.jackson.databind.ObjectMapper
import com.fasterxml.jackson.module.kotlin.readValue
import com.fasterxml.jackson.module.kotlin.registerKotlinModule

/**
 * Maps an Unleash feature export onto the Flagent import model.
 * Accepts `{ "features": [ ... ] }` and the versioned export that wraps the same array.
 */
object UnleashImportMapper {
    private val mapper = ObjectMapper().registerKotlinModule()

    fun toFlags(content: String): List<FlagImportItem> {
        val export = mapper.readValue<UnleashExport>(content)
        return export.features.map { feature ->
            val rollout = feature.strategies.mapNotNull { strategy ->
                strategy.parameters["rollout"]?.toIntOrNull()
                    ?: strategy.parameters["percentage"]?.toIntOrNull()
            }.maxOrNull()
            val variants = feature.variants.map { variant ->
                VariantImportItem(key = variant.name)
            }
            val distributions = distributions(feature.variants)
            val segments = if (rollout != null || distributions.isNotEmpty()) {
                listOf(
                    SegmentImportItem(
                        description = "Imported from Unleash",
                        rolloutPercent = (rollout ?: 100).coerceIn(0, 100),
                        distributions = distributions
                    )
                )
            } else {
                emptyList()
            }
            FlagImportItem(
                key = feature.name,
                description = feature.description.orEmpty(),
                enabled = feature.enabled,
                variants = variants,
                segments = segments
            )
        }
    }

    private fun distributions(variants: List<UnleashVariant>): List<DistributionImportItem> {
        if (variants.isEmpty()) return emptyList()
        val weights = variants.map { it.weight ?: 0 }
        val total = weights.sum()
        if (total <= 0) {
            val even = 100 / variants.size
            return variants.mapIndexed { index, variant ->
                val percent = if (index == variants.lastIndex) 100 - even * (variants.size - 1) else even
                DistributionImportItem(variantKey = variant.name, percent = percent)
            }
        }
        var assigned = 0
        return variants.mapIndexed { index, variant ->
            val percent = if (index == variants.lastIndex) {
                100 - assigned
            } else {
                val share = ((variant.weight ?: 0) * 100) / total
                assigned += share
                share
            }
            DistributionImportItem(variantKey = variant.name, percent = percent.coerceIn(0, 100))
        }
    }
}

@JsonIgnoreProperties(ignoreUnknown = true)
data class UnleashExport(
    val features: List<UnleashFeature> = emptyList()
)

@JsonIgnoreProperties(ignoreUnknown = true)
data class UnleashFeature(
    val name: String,
    val description: String? = null,
    val enabled: Boolean = false,
    val strategies: List<UnleashStrategy> = emptyList(),
    val variants: List<UnleashVariant> = emptyList()
)

@JsonIgnoreProperties(ignoreUnknown = true)
data class UnleashStrategy(
    val name: String? = null,
    val parameters: Map<String, String> = emptyMap()
)

@JsonIgnoreProperties(ignoreUnknown = true)
data class UnleashVariant(
    val name: String,
    val weight: Int? = null
)
