package flagent.frontend.util

/**
 * Labels for the top-flags chart. Shared key prefixes are not unique, so a
 * truncated prefix collapses several flags into the same caption.
 *
 * Uses the description when every description is non-blank and unique.
 * Otherwise keeps the shortest underscore tail that still distinguishes the set.
 */
fun distinctFlagChartLabels(
    keys: List<String>,
    descriptions: List<String> = emptyList(),
    maxLen: Int = 26,
): List<String> {
    if (keys.isEmpty()) return emptyList()
    val desc = keys.indices.map { i -> descriptions.getOrNull(i)?.trim().orEmpty() }
    if (desc.all { it.isNotEmpty() } && desc.toSet().size == desc.size) {
        val fitted = desc.map { fitStart(it, maxLen) }
        if (fitted.toSet().size == fitted.size) return fitted
        return uniqueTailLabels(desc, maxLen)
    }
    return uniqueTailLabels(keys, maxLen)
}

private fun uniqueTailLabels(values: List<String>, maxLen: Int): List<String> {
    if (values.toSet().size == values.size && values.all { it.length <= maxLen }) {
        return values
    }
    val segmentLabels = uniqueSegmentTails(values)
    if (segmentLabels != null) {
        val shrunk = dropSharedTrailingSegments(segmentLabels, maxLen)
        val fitted = shrunk.map { fitEnd(it, maxLen) }
        return if (fitted.toSet().size == fitted.size) fitted else shrunk
    }
    return uniqueCharSuffixes(values, maxLen)
}

private fun dropSharedTrailingSegments(labels: List<String>, maxLen: Int): List<String> {
    var current = labels
    while (current.any { it.length > maxLen }) {
        val parts = current.map { it.split('_') }
        if (parts.any { it.size < 2 }) break
        val last = parts.map { it.last() }.toSet()
        if (last.size != 1) break
        val next = parts.map { it.dropLast(1).joinToString("_") }
        if (next.toSet().size != next.size) break
        current = next
    }
    return current
}

private fun uniqueSegmentTails(values: List<String>): List<String>? {
    if (values.none { '_' in it }) return null
    val maxParts = values.maxOf { it.split('_').size }
    for (count in 1..maxParts) {
        val tails = values.map { value ->
            val parts = value.split('_')
            parts.takeLast(count.coerceAtMost(parts.size)).joinToString("_")
        }
        if (tails.toSet().size == tails.size) return tails
    }
    return null
}

private fun uniqueCharSuffixes(values: List<String>, maxLen: Int): List<String> {
    val budget = (maxLen - 1).coerceAtLeast(1)
    for (take in budget downTo 1) {
        val labels = values.map { value ->
            if (value.length <= maxLen) value else endLabel(value, take)
        }
        if (labels.toSet().size == labels.size && labels.all { it.length <= maxLen }) {
            return labels
        }
    }
    return values.mapIndexed { index, value -> "${fitEnd(value, (maxLen - 3).coerceAtLeast(1))} #${index + 1}" }
}

private fun fitEnd(label: String, maxLen: Int): String {
    if (label.length <= maxLen) return label
    return endLabel(label, (maxLen - 1).coerceAtLeast(1))
}

private fun fitStart(label: String, maxLen: Int): String {
    if (label.length <= maxLen) return label
    return label.take((maxLen - 1).coerceAtLeast(1)) + "…"
}

private fun endLabel(value: String, take: Int): String {
    if (value.length <= take) return value
    return "…" + value.takeLast(take)
}
