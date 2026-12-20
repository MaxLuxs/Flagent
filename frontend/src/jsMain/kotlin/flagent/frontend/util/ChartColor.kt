package flagent.frontend.util

import kotlinx.browser.document
import kotlinx.browser.window
import org.w3c.dom.HTMLElement

/** Chart.js cannot paint CSS variables, so resolve them to a computed color. */
fun resolveCssColor(value: String): String {
    if (!value.startsWith("var(")) return value
    val probe = document.createElement("span") as HTMLElement
    probe.style.color = value
    probe.style.display = "none"
    document.body?.appendChild(probe)
    val resolved = window.getComputedStyle(probe).color
    probe.remove()
    return resolved.ifBlank { value }
}
