package flagent.frontend.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import flagent.frontend.api.ApiClient
import flagent.frontend.components.Icon
import flagent.frontend.i18n.LocalizedStrings
import flagent.frontend.state.LocalThemeMode
import flagent.frontend.theme.FlagentTheme
import flagent.api.model.EvaluationRequest
import flagent.api.model.EvaluationResponse
import flagent.api.model.EvaluationBatchRequest
import flagent.api.model.EvaluationBatchResponse
import flagent.api.model.EntityRequest
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.encodeToString
import org.jetbrains.compose.web.attributes.InputType
import org.jetbrains.compose.web.css.*
import org.jetbrains.compose.web.dom.*

private val prettyJson = Json { prettyPrint = true }
private val lenientJson = Json { ignoreUnknownKeys = true }

/**
 * DebugConsole component - console for testing evaluation
 */
@Composable
fun DebugConsole(initialFlagKey: String? = null) {
    val themeMode = LocalThemeMode.current
    val activeSection = remember { mutableStateOf("single") } // "single" or "batch"
    
        Div({
            style {
                padding(12.px)
                border {
                    width(1.px)
                    style(LineStyle.Solid)
                    color(FlagentTheme.cardBorder(themeMode))
                }
            borderRadius(FlagentTheme.RadiusCard)
            backgroundColor(FlagentTheme.cardBg(themeMode))
        }
    }) {
        Div({
            style {
                display(DisplayStyle.Flex)
                alignItems(AlignItems.Center)
                gap(12.px)
                marginBottom(12.px)
                paddingBottom(12.px)
                property("border-bottom", "1px solid ${FlagentTheme.cardBorder(themeMode)}")
            }
        }) {
            Icon(
                name = "bug_report",
                size = 22.px,
                color = FlagentTheme.Primary
            )
            H2({
                style {
                    margin(0.px)
                    color(FlagentTheme.text(themeMode))
                    fontSize(18.px)
                    fontWeight("600")
                }
            }) {
                Text(LocalizedStrings.debugConsole)
            }
            InfoTooltip(
                title = LocalizedStrings.debugConsole,
                description = LocalizedStrings.debugConsoleTooltipDescription,
                details = LocalizedStrings.debugConsoleTooltipDetails
            )
        }
        
        // Tabs for Single/Batch evaluation
        Div({
            style {
                display(DisplayStyle.Flex)
                gap(8.px)
                marginBottom(12.px)
                property("border-bottom", "2px solid ${FlagentTheme.inputBorder(themeMode)}")
                paddingBottom(0.px)
            }
        }) {
            Button({
                onClick { activeSection.value = "single" }
                style {
                    padding(12.px, 24.px)
                    property("background-color", "transparent")
                    color(if (activeSection.value == "single") FlagentTheme.Primary else FlagentTheme.textLight(themeMode))
                    border {
                        width(0.px)
                        style(LineStyle.None)
                    }
                    property("border-bottom", if (activeSection.value == "single") "3px solid ${FlagentTheme.Primary}" else "3px solid transparent")
                    cursor("pointer")
                    fontWeight(if (activeSection.value == "single") "600" else "500")
                    fontSize(15.px)
                    display(DisplayStyle.Flex)
                    alignItems(AlignItems.Center)
                    gap(8.px)
                    property("transition", "all 0.2s")
                    marginBottom(-2.px)
                }
                onMouseEnter {
                    if (activeSection.value != "single") {
                        (it.target as org.w3c.dom.HTMLElement).style.color = FlagentTheme.text(themeMode).toString()
                    }
                }
                onMouseLeave {
                    if (activeSection.value != "single") {
                        (it.target as org.w3c.dom.HTMLElement).style.color = FlagentTheme.textLight(themeMode).toString()
                    }
                }
            }) {
                Icon(
                    name = "search",
                    size = 18.px,
                    color = if (activeSection.value == "single") FlagentTheme.Primary else FlagentTheme.textLight(themeMode)
                )
                Text(LocalizedStrings.evaluation)
            }
            Button({
                onClick { activeSection.value = "batch" }
                style {
                    padding(12.px, 24.px)
                    property("background-color", "transparent")
                    color(if (activeSection.value == "batch") FlagentTheme.Primary else FlagentTheme.textLight(themeMode))
                    border {
                        width(0.px)
                        style(LineStyle.None)
                    }
                    property("border-bottom", if (activeSection.value == "batch") "3px solid ${FlagentTheme.Primary}" else "3px solid transparent")
                    cursor("pointer")
                    fontWeight(if (activeSection.value == "batch") "600" else "500")
                    fontSize(15.px)
                    display(DisplayStyle.Flex)
                    alignItems(AlignItems.Center)
                    gap(8.px)
                    property("transition", "all 0.2s")
                    marginBottom(-2.px)
                }
                onMouseEnter {
                    if (activeSection.value != "batch") {
                        (it.target as org.w3c.dom.HTMLElement).style.color = FlagentTheme.text(themeMode).toString()
                    }
                }
                onMouseLeave {
                    if (activeSection.value != "batch") {
                        (it.target as org.w3c.dom.HTMLElement).style.color = FlagentTheme.textLight(themeMode).toString()
                    }
                }
            }) {
                Icon(
                    name = if (activeSection.value == "batch") "inventory_2" else "list",
                    size = 18.px,
                    color = if (activeSection.value == "batch") FlagentTheme.Primary else FlagentTheme.textLight(themeMode)
                )
                Text(LocalizedStrings.batchEvaluation)
            }
        }
        
        when (activeSection.value) {
            "single" -> SingleEvaluationSection(initialFlagKey)
            "batch" -> BatchEvaluationSection(initialFlagKey)
        }
    }
}

/**
 * Single Evaluation Section
 */
@Composable
private fun SingleEvaluationSection(initialFlagKey: String?) {
    val themeMode = LocalThemeMode.current
    val flagKey = remember { mutableStateOf(initialFlagKey ?: "") }
    val entityID = remember { mutableStateOf("user_123") }
    val entityType = remember { mutableStateOf("user") }
    val entityContextJson = remember { mutableStateOf("""{
  "user_id": "user_123",
  "region": "EU",
  "tier": "premium"
}""") }
    val enableDebug = remember { mutableStateOf(true) }
    val result = remember { mutableStateOf<String?>(null) }
    val variantKey = remember { mutableStateOf<String?>(null) }
    val debugMessage = remember { mutableStateOf<String?>(null) }
    val loading = remember { mutableStateOf(false) }
    val error = remember { mutableStateOf<String?>(null) }
    
    LaunchedEffect(initialFlagKey) {
        if (initialFlagKey != null) {
            flagKey.value = initialFlagKey
        }
    }
    
    fun formatJson(json: String): String {
        return try {
            val element = Json.parseToJsonElement(json)
            prettyJson.encodeToString(JsonElement.serializer(), element)
        } catch (e: Exception) {
            json
        }
    }
    
    Div({
        classes("debug-eval-layout")
        style {
            display(DisplayStyle.Flex)
            flexDirection(FlexDirection.Column)
            gap(12.px)
        }
    }) {
        // Request section
        Div({
            style {
                flex(1)
            }
        }) {
            Div({
                style {
                    display(DisplayStyle.Flex)
                    justifyContent(JustifyContent.SpaceBetween)
                    alignItems(AlignItems.Center)
                    marginBottom(10.px)
                }
            }) {
                Span({ style { color(FlagentTheme.text(themeMode)) } }) {
                    Text(LocalizedStrings.request)
                }
                Button({
                    onClick {
                        loading.value = true
                        error.value = null
                        result.value = null
                        variantKey.value = null
                        debugMessage.value = null
                        
                        CoroutineScope(Dispatchers.Main).launch {
                            try {
                                val context = try {
                                    if (entityContextJson.value.isNotBlank()) {
                                        val jsonObj = lenientJson.parseToJsonElement(entityContextJson.value) as? JsonObject
                                        jsonObj?.entries?.associate { entry ->
                                            entry.key to entry.value.toString().trim('"')
                                        }
                                    } else null
                                } catch (e: Exception) {
                                    error.value = LocalizedStrings.invalidJsonInEntityContext(e.message)
                                    loading.value = false
                                    return@launch
                                }
                                
                                val evalRequest = EvaluationRequest(
                                    entityID = entityID.value.ifEmpty { null },
                                    entityType = entityType.value.ifEmpty { null },
                                    entityContext = context,
                                    flagKey = flagKey.value,
                                    enableDebug = enableDebug.value
                                )
                                val evalResult = ApiClient.evaluate(evalRequest)
                                variantKey.value = evalResult.variantKey
                                debugMessage.value = evalResult.evalDebugLog?.msg
                                result.value = formatJson(Json.encodeToString(EvaluationResponse.serializer(), evalResult))
                            } catch (e: Exception) {
                                error.value = e.message ?: LocalizedStrings.failedToEvaluateFlag
                            } finally {
                                loading.value = false
                            }
                        }
                    }
                    if (loading.value || flagKey.value.isBlank()) {
                        attr("disabled", "true")
                    }
                    style {
                        padding(10.px, 20.px)
                        backgroundColor(FlagentTheme.Primary)
                        color(Color.white)
                        property("opacity", if (loading.value || flagKey.value.isBlank()) "0.45" else "1")
                        border {
                            width(0.px)
                            style(LineStyle.None)
                        }
                        borderRadius(FlagentTheme.RadiusControl)
                        cursor(if (loading.value || flagKey.value.isBlank()) "not-allowed" else "pointer")
                        fontSize(14.px)
                        fontWeight("600")
                        display(DisplayStyle.Flex)
                        alignItems(AlignItems.Center)
                        gap(8.px)
                        property("transition", "all 0.2s")
                        property("box-shadow", if (loading.value || flagKey.value.isBlank()) "none" else "0 2px 4px ${FlagentTheme.Shadow}")
                    }
                    onMouseEnter {
                        if (!loading.value && flagKey.value.isNotBlank()) {
                            val element = it.target as org.w3c.dom.HTMLElement
                            element.style.transform = "translateY(-1px)"
                            element.style.setProperty("box-shadow", "0 4px 6px ${FlagentTheme.ShadowHover}")
                        }
                    }
                    onMouseLeave {
                        if (!loading.value && flagKey.value.isNotBlank()) {
                            val element = it.target as org.w3c.dom.HTMLElement
                            element.style.transform = "translateY(0)"
                            element.style.setProperty("box-shadow", "0 2px 4px ${FlagentTheme.Shadow}")
                        }
                    }
                }) {
                    Icon(
                        name = if (loading.value) "hourglass_empty" else "send",
                        size = 18.px,
                        color = FlagentTheme.Background
                    )
                    Text(if (loading.value) LocalizedStrings.loading else LocalizedStrings.evaluate)
                }
            }
            
            Div({
                style {
                    display(DisplayStyle.Flex)
                    flexDirection(FlexDirection.Column)
                    gap(10.px)
                }
            }) {
                Label {
                    Text(LocalizedStrings.flagKeyWithColon)
                    Input(InputType.Text) {
                        value(flagKey.value)
                        onInput { event -> flagKey.value = event.value }
                        style {
                            width(100.percent)
                            padding(10.px, 12.px)
                            backgroundColor(FlagentTheme.inputBg(themeMode))
                            color(FlagentTheme.text(themeMode))
                            border {
                                width(1.px)
                                style(LineStyle.Solid)
                                color(FlagentTheme.inputBorder(themeMode))
                            }
                            borderRadius(FlagentTheme.RadiusControl)
                            fontSize(14.px)
                        }
                    }
                }
                Label {
                    Text(LocalizedStrings.entityIdWithColon)
                    Input(InputType.Text) {
                        value(entityID.value)
                        onInput { event -> entityID.value = event.value }
                        style {
                            width(100.percent)
                            padding(10.px, 12.px)
                            backgroundColor(FlagentTheme.inputBg(themeMode))
                            color(FlagentTheme.text(themeMode))
                            border {
                                width(1.px)
                                style(LineStyle.Solid)
                                color(FlagentTheme.inputBorder(themeMode))
                            }
                            borderRadius(FlagentTheme.RadiusControl)
                            fontSize(14.px)
                        }
                    }
                }
                Label {
                    Text(LocalizedStrings.entityType)
                    Input(InputType.Text) {
                        value(entityType.value)
                        onInput { event -> entityType.value = event.value }
                        style {
                            width(100.percent)
                            padding(10.px, 12.px)
                            backgroundColor(FlagentTheme.inputBg(themeMode))
                            color(FlagentTheme.text(themeMode))
                            border {
                                width(1.px)
                                style(LineStyle.Solid)
                                color(FlagentTheme.inputBorder(themeMode))
                            }
                            borderRadius(FlagentTheme.RadiusControl)
                            fontSize(14.px)
                        }
                    }
                }
                Label {
                    Text(LocalizedStrings.entityContextJsonWithColon)
                    TextArea {
                        value(entityContextJson.value)
                        onInput { event -> entityContextJson.value = event.value }
                        attr("placeholder", "{\"user_id\": \"...\", \"region\": \"EU\", \"tier\": \"premium\"}")
                        style {
                            width(100.percent)
                            padding(10.px)
                            minHeight(120.px)
                            fontFamily("monospace")
                            fontSize(13.px)
                            backgroundColor(FlagentTheme.inputBg(themeMode))
                            color(FlagentTheme.text(themeMode))
                            border {
                                width(1.px)
                                style(LineStyle.Solid)
                                color(FlagentTheme.inputBorder(themeMode))
                            }
                            borderRadius(FlagentTheme.RadiusControl)
                        }
                    }
                    Span({
                        style {
                            display(DisplayStyle.Block)
                            fontSize(11.px)
                            color(FlagentTheme.textLight(themeMode))
                            marginTop(4.px)
                        }
                    }) {
                        Text(LocalizedStrings.entityContextPlaceholderHint)
                    }
                }
                Div({
                    style {
                        display(DisplayStyle.Flex)
                        alignItems(AlignItems.Center)
                        gap(5.px)
                        cursor("pointer")
                    }
                }) {
                    Label {
                        Input(InputType.Checkbox) {
                            checked(enableDebug.value)
                            onChange { event ->
                                enableDebug.value = event.target.checked
                            }
                            style {
                                cursor("pointer")
                            }
                        }
                        Span({ style { color(FlagentTheme.text(themeMode)) } }) { Text(LocalizedStrings.enableDebug) }
                    }
                }
            }
        }
        
        // Response section
        Div({
            style {
                flex(1)
            }
        }) {
            Span({
                style {
                    marginBottom(10.px)
                    display(DisplayStyle.Block)
                }
            }) {
                Span({ style { color(FlagentTheme.text(themeMode)) } }) { Text(LocalizedStrings.response) }
            }
            if (loading.value) {
                Spinner()
            } else if (error.value != null) {
                Div({
                    style {
                        color(FlagentTheme.errorText(themeMode))
                        padding(10.px)
                        backgroundColor(FlagentTheme.errorBg(themeMode))
                        borderRadius(FlagentTheme.RadiusControl)
                    }
                }) {
                    Text("${LocalizedStrings.error}: ${error.value}")
                }
            } else if (result.value != null) {
                Div({
                    style {
                        padding(12.px, 14.px)
                        marginBottom(10.px)
                        backgroundColor(FlagentTheme.successBg(themeMode))
                        border {
                            width(1.px)
                            style(LineStyle.Solid)
                            color(FlagentTheme.cardBorder(themeMode))
                        }
                        borderRadius(FlagentTheme.RadiusControl)
                    }
                }) {
                    Div({
                        style {
                            fontSize(14.px)
                            fontWeight("600")
                            color(FlagentTheme.text(themeMode))
                        }
                    }) {
                        Text("${LocalizedStrings.result}: ${variantKey.value ?: "—"}")
                    }
                    if (!debugMessage.value.isNullOrBlank()) {
                        Div({
                            style {
                                marginTop(6.px)
                                fontSize(13.px)
                                color(FlagentTheme.textLight(themeMode))
                            }
                        }) {
                            Text(debugMessage.value!!)
                        }
                    }
                }
                Pre({
                    classes("debug-json")
                    style {
                        padding(12.px, 14.px, 16.px, 14.px)
                        backgroundColor(FlagentTheme.inputBg(themeMode))
                        border {
                            width(1.px)
                            style(LineStyle.Solid)
                            color(FlagentTheme.inputBorder(themeMode))
                        }
                        borderRadius(FlagentTheme.RadiusControl)
                        overflow("auto")
                        fontFamily("monospace")
                        fontSize(13.px)
                        lineHeight("1.45")
                        whiteSpace("pre-wrap")
                        property("word-wrap", "break-word")
                        property("overflow-wrap", "anywhere")
                        color(FlagentTheme.text(themeMode))
                    }
                }) {
                    Text(result.value!!)
                }
            } else {
                Div({
                    style {
                        padding(15.px)
                        backgroundColor(FlagentTheme.inputBg(themeMode))
                        border {
                            width(1.px)
                            style(LineStyle.Solid)
                            color(FlagentTheme.inputBorder(themeMode))
                        }
                        borderRadius(FlagentTheme.RadiusControl)
                        minHeight(200.px)
                        color(FlagentTheme.textLight(themeMode))
                    }
                }) {
                    Text(LocalizedStrings.noResponseYet)
                }
            }
        }
    }
}

/**
 * Batch Evaluation Section
 */
@Composable
private fun BatchEvaluationSection(initialFlagKey: String?) {
    val themeMode = LocalThemeMode.current
    val entitiesJson = remember { mutableStateOf("""[
  {
    "entityID": "a1234",
    "entityType": "report",
    "entityContext": {
      "hello": "world"
    }
  },
  {
    "entityID": "a5678",
    "entityType": "report",
    "entityContext": {
      "hello": "world"
    }
  }
]""") }
    val flagIDs = remember { mutableStateOf("") }
    val flagKeys = remember { mutableStateOf(initialFlagKey ?: "") }
    val enableDebug = remember { mutableStateOf(true) }
    val result = remember { mutableStateOf<String?>(null) }
    val loading = remember { mutableStateOf(false) }
    val error = remember { mutableStateOf<String?>(null) }
    
    LaunchedEffect(initialFlagKey) {
        if (initialFlagKey != null) {
            flagKeys.value = initialFlagKey
        }
    }
    
    fun formatJson(json: String): String {
        return try {
            val element = Json.parseToJsonElement(json)
            prettyJson.encodeToString(JsonElement.serializer(), element)
        } catch (e: Exception) {
            json
        }
    }
    
    Div({
        style {
            display(DisplayStyle.Flex)
            flexDirection(FlexDirection.Column)
            gap(15.px)
        }
    }) {
        // Request section
        Div({
            style {
                flex(1)
            }
        }) {
            Div({
                style {
                    display(DisplayStyle.Flex)
                    justifyContent(JustifyContent.SpaceBetween)
                    alignItems(AlignItems.Center)
                    marginBottom(10.px)
                }
            }) {
                Span({ style { color(FlagentTheme.text(themeMode)) } }) {
                    Text(LocalizedStrings.request)
                }
                Button({
                    onClick {
                        loading.value = true
                        error.value = null
                        result.value = null
                        
                        CoroutineScope(Dispatchers.Main).launch {
                            try {
                                // Parse entities
                                val entities = try {
                                    val entitiesList = lenientJson.parseToJsonElement(entitiesJson.value) as? JsonArray
                                    entitiesList?.mapNotNull { element ->
                                        val obj = element as? JsonObject
                                        obj?.let {
                                            val entityID = it["entityID"]?.toString()?.trim('"')
                                            val entityType = it["entityType"]?.toString()?.trim('"')
                                            val entityContext = it["entityContext"]?.let { ctx ->
                                                (ctx as? JsonObject)?.entries?.associate { entry ->
                                                    entry.key to entry.value.toString().trim('"')
                                                }
                                            }
                                            EntityRequest(
                                                entityID = entityID,
                                                entityType = entityType,
                                                entityContext = entityContext
                                            )
                                        }
                                    } ?: emptyList()
                                } catch (e: Exception) {
                                    error.value = LocalizedStrings.invalidJsonInEntities(e.message)
                                    loading.value = false
                                    return@launch
                                }
                                
                                // Parse flag IDs
                                val flagIDList = flagIDs.value.split(",")
                                    .mapNotNull { it.trim().toIntOrNull() }
                                
                                // Parse flag keys
                                val flagKeyList = flagKeys.value.split(",")
                                    .map { it.trim() }
                                    .filter { it.isNotEmpty() }
                                
                                val batchRequest = EvaluationBatchRequest(
                                    entities = entities,
                                    flagIDs = flagIDList,
                                    flagKeys = flagKeyList,
                                    enableDebug = enableDebug.value
                                )
                                
                                val batchResult = ApiClient.evaluateBatch(batchRequest)
                                result.value = formatJson(Json.encodeToString(EvaluationBatchResponse.serializer(), batchResult))
                            } catch (e: Exception) {
                                error.value = e.message ?: LocalizedStrings.failedToEvaluateBatch
                            } finally {
                                loading.value = false
                            }
                        }
                    }
                    if (loading.value) {
                        attr("disabled", "true")
                    }
                    style {
                        padding(5.px, 10.px)
                        backgroundColor(if (loading.value) FlagentTheme.NeutralLighter else FlagentTheme.Primary)
                        color(Color.white)
                        border {
                            width(0.px)
                            style(LineStyle.None)
                        }
                        borderRadius(FlagentTheme.RadiusControl)
                        cursor(if (loading.value) "not-allowed" else "pointer")
                        fontSize(13.px)
                    }
                }) {
                    Text(if (loading.value) LocalizedStrings.loading else LocalizedStrings.evaluateBatch)
                }
            }
            
            Div({
                style {
                    display(DisplayStyle.Flex)
                    flexDirection(FlexDirection.Column)
                    gap(10.px)
                }
            }) {
                Label {
                    Text(LocalizedStrings.entitiesJsonArrayWithColon)
                    TextArea {
                        value(entitiesJson.value)
                        onInput { event -> entitiesJson.value = event.value }
                        style {
                            width(100.percent)
                            padding(10.px)
                            minHeight(200.px)
                            fontFamily("monospace")
                            fontSize(13.px)
                            backgroundColor(FlagentTheme.inputBg(themeMode))
                            color(FlagentTheme.text(themeMode))
                            border {
                                width(1.px)
                                style(LineStyle.Solid)
                                color(FlagentTheme.inputBorder(themeMode))
                            }
                            borderRadius(FlagentTheme.RadiusControl)
                        }
                    }
                }
                Label {
                    Text(LocalizedStrings.flagIdsCommaSeparated)
                    Input(InputType.Text) {
                        attr("placeholder", "1, 2, 3")
                        value(flagIDs.value)
                        onInput { event -> flagIDs.value = event.value }
                        style {
                            width(100.percent)
                            padding(10.px, 12.px)
                            backgroundColor(FlagentTheme.inputBg(themeMode))
                            color(FlagentTheme.text(themeMode))
                            border {
                                width(1.px)
                                style(LineStyle.Solid)
                                color(FlagentTheme.inputBorder(themeMode))
                            }
                            borderRadius(FlagentTheme.RadiusControl)
                            fontSize(14.px)
                        }
                    }
                }
                Label {
                    Text(LocalizedStrings.flagKeysCommaSeparated)
                    Input(InputType.Text) {
                        attr("placeholder", "flag1, flag2")
                        value(flagKeys.value)
                        onInput { event -> flagKeys.value = event.value }
                        style {
                            width(100.percent)
                            padding(10.px, 12.px)
                            backgroundColor(FlagentTheme.inputBg(themeMode))
                            color(FlagentTheme.text(themeMode))
                            border {
                                width(1.px)
                                style(LineStyle.Solid)
                                color(FlagentTheme.inputBorder(themeMode))
                            }
                            borderRadius(FlagentTheme.RadiusControl)
                            fontSize(14.px)
                        }
                    }
                }
                Div({
                    style {
                        display(DisplayStyle.Flex)
                        alignItems(AlignItems.Center)
                        gap(5.px)
                        cursor("pointer")
                    }
                }) {
                    Label {
                        Input(InputType.Checkbox) {
                            checked(enableDebug.value)
                            onChange { event ->
                                enableDebug.value = event.target.checked
                            }
                            style {
                                cursor("pointer")
                            }
                        }
                        Span({ style { color(FlagentTheme.text(themeMode)) } }) { Text(LocalizedStrings.enableDebug) }
                    }
                }
            }
        }
        
        // Response section
        Div({
            style {
                flex(1)
            }
        }) {
            Span({
                style {
                    marginBottom(10.px)
                    display(DisplayStyle.Block)
                }
            }) {
                Span({ style { color(FlagentTheme.text(themeMode)) } }) { Text(LocalizedStrings.response) }
            }
            if (loading.value) {
                Spinner()
            } else if (error.value != null) {
                Div({
                    style {
                        color(FlagentTheme.errorText(themeMode))
                        padding(10.px)
                        backgroundColor(FlagentTheme.errorBg(themeMode))
                        borderRadius(FlagentTheme.RadiusControl)
                    }
                }) {
                    Text("${LocalizedStrings.error}: ${error.value}")
                }
            } else if (result.value != null) {
                Pre({
                    classes("debug-json")
                    style {
                        padding(12.px, 14.px, 16.px, 14.px)
                        backgroundColor(FlagentTheme.inputBg(themeMode))
                        border {
                            width(1.px)
                            style(LineStyle.Solid)
                            color(FlagentTheme.inputBorder(themeMode))
                        }
                        borderRadius(FlagentTheme.RadiusControl)
                        overflow("auto")
                        fontFamily("monospace")
                        fontSize(13.px)
                        lineHeight("1.45")
                        whiteSpace("pre-wrap")
                        property("word-wrap", "break-word")
                        property("overflow-wrap", "anywhere")
                        color(FlagentTheme.text(themeMode))
                    }
                }) {
                    Text(result.value!!)
                }
            } else {
                Div({
                    style {
                        padding(15.px)
                        backgroundColor(FlagentTheme.inputBg(themeMode))
                        border {
                            width(1.px)
                            style(LineStyle.Solid)
                            color(FlagentTheme.inputBorder(themeMode))
                        }
                        borderRadius(FlagentTheme.RadiusControl)
                        minHeight(200.px)
                        color(FlagentTheme.textLight(themeMode))
                    }
                }) {
                    Text(LocalizedStrings.noResponseYet)
                }
            }
        }
    }
}
