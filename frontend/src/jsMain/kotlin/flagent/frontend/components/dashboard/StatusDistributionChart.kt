package flagent.frontend.components.dashboard

import androidx.compose.runtime.*
import flagent.frontend.state.ThemeMode
import flagent.frontend.theme.FlagentTheme
import flagent.frontend.util.currentTimeMillis
import kotlinx.browser.document
import org.jetbrains.compose.web.css.*
import org.jetbrains.compose.web.dom.*
import org.w3c.dom.HTMLCanvasElement

/**
 * Data for a single pie slice: label and count.
 */
data class StatusSlice(val label: String, val count: Int, val color: String)

/** Hex palette for Chart.js (does not resolve CSS vars). Matches design-system tokens: success, error, primary, secondary. */
private val CHART_PALETTE = arrayOf("#10B981", "#EF4444", "#0EA5E9", "#14B8A6")

/**
 * Doughnut chart for mutually exclusive flag status (enabled vs disabled).
 */
@Composable
fun StatusDistributionChart(
    slices: List<StatusSlice>,
    title: String,
    themeMode: ThemeMode
) {
    val canvasId = remember { "status-chart-${currentTimeMillis()}" }
    var chartInstance by remember { mutableStateOf<dynamic>(null) }
    val resolved = slices.mapIndexed { i, s ->
        if (s.color.startsWith("var(")) s.copy(color = CHART_PALETTE[i % CHART_PALETTE.size]) else s
    }

    LaunchedEffect(slices, themeMode) {
        val canvas = document.getElementById(canvasId) as? HTMLCanvasElement
        if (canvas != null) destroyChartOnCanvas(canvas)
        chartInstance = null
        if (canvas != null && slices.isNotEmpty() && slices.any { it.count > 0 }) {
            chartInstance = createPieChart(canvas, resolved, title, themeMode)
        }
    }

    DisposableEffect(canvasId) {
        onDispose {
            val canvas = document.getElementById(canvasId) as? HTMLCanvasElement
            if (canvas != null) destroyChartOnCanvas(canvas)
            chartInstance = null
        }
    }

    H3({
        style {
            margin(0.px, 0.px, 12.px, 0.px)
            fontSize(15.px)
            fontWeight("600")
            color(FlagentTheme.text(themeMode))
            textAlign("center")
        }
    }) {
        Text(title)
    }
    Div({
        style {
            display(DisplayStyle.Flex)
            alignItems(AlignItems.Center)
            justifyContent(JustifyContent.Center)
            gap(32.px)
            flexWrap(FlexWrap.Wrap)
            width(100.percent)
        }
    }) {
        Div({
            style {
                width(200.px)
                height(200.px)
                flexShrink(0)
                position(Position.Relative)
                overflow("visible")
            }
        }) {
            Canvas({
                id(canvasId)
                style { width(100.percent); height(100.percent) }
            })
        }
        Div({
            style {
                display(DisplayStyle.Flex)
                flexDirection(FlexDirection.Column)
                gap(10.px)
                property("min-width", "180px")
            }
        }) {
            resolved.forEach { slice ->
                Div({
                    style {
                        display(DisplayStyle.Flex)
                        alignItems(AlignItems.Center)
                        gap(10.px)
                    }
                }) {
                    Span({
                        style {
                            width(10.px)
                            height(10.px)
                            borderRadius(999.px)
                            property("background", slice.color)
                            flexShrink(0)
                        }
                    })
                    Span({
                        style {
                            flex(1)
                            fontSize(13.px)
                            color(FlagentTheme.text(themeMode))
                        }
                    }) { Text(slice.label) }
                    Span({
                        style {
                            fontSize(13.px)
                            fontWeight("600")
                            color(FlagentTheme.text(themeMode))
                        }
                    }) { Text(slice.count.toString()) }
                }
            }
        }
    }
}

private fun destroyChartOnCanvas(canvas: HTMLCanvasElement) {
    val Chart = js("window.Chart")
    val existing = Chart.getChart(canvas)
    if (existing != null) existing.destroy()
}

private fun createPieChart(
    canvas: HTMLCanvasElement,
    slices: List<StatusSlice>,
    title: String,
    themeMode: ThemeMode
): dynamic {
    val labels = slices.map { it.label }.toTypedArray()
    val data = slices.map { it.count }.toTypedArray()
    val colors = slices.map { it.color }.toTypedArray()
    val Chart = js("window.Chart")

    val config = js("""({
        type: 'doughnut',
        data: { labels: [], datasets: [{ data: [], backgroundColor: [], borderColor: 'transparent', borderWidth: 2, hoverOffset: 4 }] },
        options: {
            responsive: true,
            maintainAspectRatio: false,
            plugins: {
                title: { display: false, text: '', font: { size: 16, weight: 'bold' }, color: '' },
                legend: { display: false }
            },
            cutout: '62%'
        }
    })""")
    config.data.labels = labels
    config.data.datasets[0].data = data
    config.data.datasets[0].backgroundColor = colors
    return js("new Chart(canvas, config)")
}
