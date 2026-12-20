package flagent.frontend.components.common

import androidx.compose.runtime.Composable
import flagent.frontend.state.LocalThemeMode
import flagent.frontend.theme.FlagentTheme
import org.jetbrains.compose.web.css.*
import org.jetbrains.compose.web.dom.Div
import org.jetbrains.compose.web.dom.Span
import org.jetbrains.compose.web.dom.Text

enum class ToggleSize {
    Small,
    Medium
}

/**
 * Standard on/off switch. Optional visible label sits next to the control.
 */
@Composable
fun ToggleSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    enabled: Boolean = true,
    size: ToggleSize = ToggleSize.Medium,
    label: String? = null,
    ariaLabel: String? = null,
) {
    val themeMode = LocalThemeMode.current
    val accessibleName = ariaLabel ?: label

    val trackWidth = when (size) {
        ToggleSize.Small -> 36.px
        ToggleSize.Medium -> 44.px
    }
    val trackHeight = when (size) {
        ToggleSize.Small -> 20.px
        ToggleSize.Medium -> 24.px
    }
    val knobSize = when (size) {
        ToggleSize.Small -> 16.px
        ToggleSize.Medium -> 20.px
    }
    val paddingPx = 2
    val translateX = when (size) {
        ToggleSize.Small -> 36 - 16 - paddingPx * 2
        ToggleSize.Medium -> 44 - 20 - paddingPx * 2
    }

    Div({
        classes("flagent-switch-row")
        style {
            display(DisplayStyle.Flex)
            alignItems(AlignItems.Center)
            gap(8.px)
            property("flex-shrink", "0")
        }
    }) {
        Div({
            classes("flagent-switch")
            attr("role", "switch")
            attr("aria-checked", checked.toString())
            if (accessibleName != null) {
                attr("aria-label", accessibleName)
            }
            attr("tabindex", if (enabled) "0" else "-1")
            if (!enabled) {
                attr("aria-disabled", "true")
            }
            style {
                display(DisplayStyle.Flex)
                alignItems(AlignItems.Center)
                width(trackWidth)
                height(trackHeight)
                padding(paddingPx.px)
                borderRadius(999.px)
                backgroundColor(
                    if (checked) FlagentTheme.Primary
                    else FlagentTheme.Neutral
                )
                border(
                    1.px,
                    LineStyle.Solid,
                    if (checked) FlagentTheme.Primary else FlagentTheme.inputBorder(themeMode)
                )
                cursor(if (enabled) "pointer" else "not-allowed")
                property("transition", "background-color 0.15s ease, border-color 0.15s ease")
                property("flex-shrink", "0")
                property("box-sizing", "border-box")
            }
            if (enabled) {
                onClick {
                    it.stopPropagation()
                    onCheckedChange(!checked)
                }
                onKeyDown { event ->
                    if (event.key == " " || event.key == "Enter") {
                        event.preventDefault()
                        onCheckedChange(!checked)
                    }
                }
            }
        }) {
            Div({
                style {
                    width(knobSize)
                    height(knobSize)
                    borderRadius(999.px)
                    backgroundColor(Color.white)
                    property(
                        "transform",
                        if (checked) "translateX(${translateX}px)" else "translateX(0px)"
                    )
                    property("transition", "transform 0.15s ease")
                    property("flex-shrink", "0")
                }
            })
        }
        if (label != null) {
            Span({
                style {
                    fontSize(13.px)
                    fontWeight("500")
                    color(FlagentTheme.text(themeMode))
                    property("user-select", "none")
                    cursor(if (enabled) "pointer" else "default")
                }
                if (enabled) {
                    onClick { onCheckedChange(!checked) }
                }
            }) {
                Text(label)
            }
        }
    }
}
