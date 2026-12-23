package flagent.frontend.components.alerts

import androidx.compose.runtime.*
import flagent.frontend.components.CircularProgress
import flagent.frontend.components.Icon
import flagent.frontend.components.common.EmptyState
import flagent.frontend.config.AppConfig
import flagent.frontend.i18n.LocalizedStrings
import flagent.frontend.navigation.Route
import flagent.frontend.navigation.Router
import flagent.frontend.state.LocalThemeMode
import flagent.frontend.theme.FlagentTheme
import flagent.frontend.viewmodel.AnomalyViewModel
import org.jetbrains.compose.web.css.*
import org.jetbrains.compose.web.dom.*

/** Alerts Page – global list of all anomaly alerts. */
@Composable
fun AlertsPage() {
    if (!AppConfig.Features.enableAnomalyDetection) {
        EmptyState(
            icon = "notifications",
            title = "Alerts are off",
            description = "Enable ENV_FEATURE_ANOMALY_DETECTION to use anomaly alerts."
        )
        return
    }
    
    val themeMode = LocalThemeMode.current
    val viewModel = remember { AnomalyViewModel() }
    
    LaunchedEffect(Unit) {
        viewModel.loadUnresolvedAlerts()
    }
    
    Div({
        style {
            padding(0.px)
        }
    }) {
        // Header
        Div({
            style {
                display(DisplayStyle.Flex)
                justifyContent(JustifyContent.SpaceBetween)
                alignItems(AlignItems.Center)
                marginBottom(30.px)
            }
        }) {
            Div {
                H1({
                    style {
                        fontSize(20.px)
                        fontWeight("bold")
                        color(FlagentTheme.text(themeMode))
                        margin(0.px)
                        display(DisplayStyle.Flex)
                        alignItems(AlignItems.Center)
                        gap(8.px)
                    }
                }) {
                    Icon("notifications", size = 22.px, color = FlagentTheme.Primary)
                    Text(LocalizedStrings.anomalyAlerts)
                }
                P({
                    style {
                        color(FlagentTheme.textLight(themeMode))
                        fontSize(14.px)
                        marginTop(5.px)
                    }
                }) {
                    Text("Monitor and resolve anomaly alerts across all flags")
                }
            }
            
            Button({
                style {
                    padding(10.px, 20.px)
                    backgroundColor(FlagentTheme.Primary)
                    color(Color.white)
                    border(0.px)
                    borderRadius(FlagentTheme.RadiusControl)
                    cursor("pointer")
                    fontSize(14.px)
                    fontWeight("500")
                }
                onClick {
                    viewModel.loadUnresolvedAlerts()
                }
            }) {
                Icon("refresh", size = 16.px, color = FlagentTheme.Background)
                Text(" Refresh")
            }
        }
        
        if (viewModel.isLoading) {
            Div({
                style {
                    textAlign("center")
                    padding(40.px)
                }
            }) {
                Text("Loading...")
            }
        } else if (viewModel.error != null) {
            EmptyState(
                icon = "notifications",
                title = "Alerts unavailable",
                description = viewModel.error
            )
        } else if (viewModel.alerts.isEmpty()) {
            Div({
                style {
                    padding(40.px)
                    textAlign("center")
                    backgroundColor(FlagentTheme.inputBg(themeMode))
                    borderRadius(8.px)
                }
            }) {
                Icon("check_circle", size = 48.px, color = FlagentTheme.Success)
                P({
                    style {
                        fontSize(18.px)
                        fontWeight("500")
                        marginTop(15.px)
                        color(FlagentTheme.text(themeMode))
                    }
                }) {
                    Text("No unresolved alerts")
                }
                P({
                    style {
                        fontSize(14.px)
                        color(FlagentTheme.textLight(themeMode))
                    }
                }) {
                    Text("All anomalies have been resolved")
                }
            }
        } else {
            Div({
                style {
                    display(DisplayStyle.Flex)
                    property("flex-direction", "column")
                    gap(15.px)
                }
            }) {
                viewModel.alerts.forEach { alert ->
                    Div({
                        style {
                            backgroundColor(FlagentTheme.cardBg(themeMode))
                            borderRadius(8.px)
                            padding(20.px)
                            property("box-shadow", FlagentTheme.ShadowCard)
                            property("transition", "transform 0.2s")
                        }
                        onMouseEnter {
                            (it.target as org.w3c.dom.HTMLElement).style.transform = "translateX(4px)"
                        }
                        onMouseLeave {
                            (it.target as org.w3c.dom.HTMLElement).style.transform = "translateX(0)"
                        }
                    }) {
                        Div({
                            style {
                                display(DisplayStyle.Flex)
                                justifyContent(JustifyContent.SpaceBetween)
                                alignItems(AlignItems.FlexStart)
                            }
                        }) {
                            Div {
                                // Severity badge
                                Span({
                                    style {
                                        display(DisplayStyle.InlineBlock)
                                        padding(4.px, 12.px)
                                        borderRadius(12.px)
                                        fontSize(12.px)
                                        fontWeight("600")
                                        marginBottom(10.px)
                                        val severityColor = when (alert.severity) {
                                            flagent.frontend.api.AlertSeverity.CRITICAL -> FlagentTheme.Error
                                            flagent.frontend.api.AlertSeverity.HIGH -> FlagentTheme.Error
                                            flagent.frontend.api.AlertSeverity.MEDIUM -> FlagentTheme.Warning
                                            flagent.frontend.api.AlertSeverity.LOW -> FlagentTheme.Success
                                        }
                                        backgroundColor(severityColor)
                                        color(Color.white)
                                    }
                                }) {
                                    Text(alert.severity.name)
                                }
                                
                                // Flag link
                                A(href = "/flags/${alert.flagId}", attrs = {
                                    style {
                                        fontSize(18.px)
                                        fontWeight("600")
                                        color(FlagentTheme.Primary)
                                        textDecoration("none")
                                        display(DisplayStyle.Block)
                                        marginBottom(8.px)
                                    }
                                }) {
                                    Text("Flag #${alert.flagId}")
                                }
                                
                                // Message
                                P({
                                    style {
                                        fontSize(14.px)
                                        color(FlagentTheme.textLight(themeMode))
                                        margin(0.px)
                                        marginBottom(8.px)
                                    }
                                }) {
                                    Text(alert.message)
                                }
                                
                                // Metric type
                                Div({
                                    style {
                                        fontSize(12.px)
                                        color(FlagentTheme.textLight(themeMode))
                                    }
                                }) {
                                    Text("Metric: ${alert.metricType} • Detected: ${formatTimestamp(alert.createdAt)}")
                                }
                            }
                            
                            // Resolve button
                            Button({
                                style {
                                    padding(8.px, 16.px)
                                    backgroundColor(FlagentTheme.Success)
                                    color(Color.white)
                                    border(0.px)
                                    borderRadius(FlagentTheme.RadiusControl)
                                    cursor("pointer")
                                    fontSize(14.px)
                                    fontWeight("500")
                                }
                                onClick {
                                    viewModel.resolveAlert(alert.id) {
                                        // Success callback handled by viewModel
                                    }
                                }
                            }) {
                                Icon("check", size = 16.px, color = FlagentTheme.Background)
                                Text(" Resolve")
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun formatTimestamp(timestamp: Long): String {
    // Simple timestamp formatting for JS
    val date = kotlin.js.Date(timestamp.toDouble())
    return date.toISOString().substring(0, 19).replace("T", " ")
}
