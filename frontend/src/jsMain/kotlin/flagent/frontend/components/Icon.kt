package flagent.frontend.components

import androidx.compose.runtime.Composable
import org.jetbrains.compose.web.attributes.AttrsScopeBuilder
import org.jetbrains.compose.web.css.*
import org.jetbrains.compose.web.dom.Span
import org.jetbrains.compose.web.dom.Text
import org.w3c.dom.HTMLElement

/**
 * Material Icon component with smooth animations
 *
 * Usage:
 * Icon("add") - inherits parent color
 * Icon("search", size = 20.px, color = FlagentTheme.Primary, animated = true)
 */
@Composable
fun Icon(
    name: String,
    size: CSSSizeValue<CSSUnit.px> = 24.px,
    color: CSSColorValue? = null,
    animated: Boolean = false,
    attrs: (AttrsScopeBuilder<HTMLElement>) -> Unit = {}
) {
    val glyph = navGlyph(name)
    Span({
        classes("flagent-icon")
        if (glyph == null) {
            classes("material-icons")
        }
        style {
            fontSize(size)
            property("transition", "all 0.2s cubic-bezier(0.4, 0, 0.2, 1)")
            property("vertical-align", "middle")
            property("flex-shrink", "0")
            property("color", (color ?: "currentColor").toString())
            if (glyph != null) {
                width(size)
                height(size)
                property("display", "inline-block")
                property("background-color", "currentColor")
                property("mask", "url(\"$glyph\") center / contain no-repeat")
                property("-webkit-mask", "url(\"$glyph\") center / contain no-repeat")
            }
        }
        if (animated) {
            onMouseEnter {
                val element = it.target as HTMLElement
                element.style.transform = "scale(1.15) rotate(5deg)"
            }
            onMouseLeave {
                val element = it.target as HTMLElement
                element.style.transform = "scale(1) rotate(0deg)"
            }
        }
        attrs.invoke(this.unsafeCast<AttrsScopeBuilder<HTMLElement>>())
    }) {
        if (glyph == null) {
            Text(name)
        }
    }
}

private fun navGlyph(name: String): String? {
    val svg = when (name) {
        "report", "bug_report" ->
            """<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 24 24"><path fill="black" d="M8 3h8v2h3v3h2v3h-2v6a5 5 0 0 1-5 5h-4a5 5 0 0 1-5-5v-6H3V8h2V5h3V3zm1 6v2h6V9H9zm0 4v2h6v-2H9z"/></svg>"""
        "terminal" ->
            """<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 24 24"><path fill="black" d="M3 4h18v16H3V4zm2 2v12h14V6H5zm2.2 2.3 3.2 2.7-3.2 2.7-1.2-1.4 1.8-1.3-1.8-1.3 1.2-1.4zM12 14h5v2h-5v-2z"/></svg>"""
        "person" ->
            """<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 24 24"><path fill="black" d="M12 3a4 4 0 1 1 0 8 4 4 0 0 1 0-8zm0 10c4 0 8 2 8 4.5V20H4v-2.5C4 15 8 13 12 13z"/></svg>"""
        else -> return null
    }
    return "data:image/svg+xml," + svg.replace("#", "%23").replace("\"", "'")
}
