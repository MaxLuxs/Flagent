package flagent.frontend.api

import flagent.api.constants.ApiConstants
import flagent.api.model.*
import flagent.api.model.PutSegmentReorderRequest
import flagent.frontend.config.AppConfig
import flagent.frontend.util.AppLogger
import io.ktor.client.*
import io.ktor.client.call.*
import io.ktor.client.plugins.*
import io.ktor.client.plugins.contentnegotiation.*
import io.ktor.client.request.*
import io.ktor.client.statement.*
import io.ktor.http.*
import io.ktor.serialization.kotlinx.json.*
import kotlinx.browser.localStorage
import kotlinx.browser.window
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * API Client for Flagent backend (Singleton)
 */
private const val AUTH_TOKEN_KEY = "auth_token"
private const val USER_KEY = "current_user"
private const val API_KEY_STORAGE_KEY = "api_key"
private const val ADMIN_API_KEY_HEADER = "X-Admin-Key"

object ApiClient {
    private const val TAG = "ApiClient"
    
    internal val client = HttpClient {
        expectSuccess = true  // Throw ClientRequestException on 4xx before body parsing
        
        install(ContentNegotiation) {
            json(Json {
                ignoreUnknownKeys = true
                encodeDefaults = true
            })
        }
        
        install(HttpTimeout) {
            requestTimeoutMillis = AppConfig.apiTimeout
            connectTimeoutMillis = AppConfig.apiTimeout
        }
        
        defaultRequest {
            val apiKey = getApiKey()
            if (apiKey != null) {
                header(ApiConstants.Headers.API_KEY, apiKey)
            }
            val token = getAuthToken()
            if (token != null) {
                header(HttpHeaders.Authorization, "Bearer $token")
            }
            val tenantId = getTenantId()
            if (tenantId != null) {
                header("X-Tenant-ID", tenantId)
            }
        }
        
        HttpResponseValidator {
            handleResponseExceptionWithRequest { exception, request ->
                val ex = exception as? ClientRequestException ?: return@handleResponseExceptionWithRequest
                if (ex.response.status == HttpStatusCode.Unauthorized) {
                    val hasAuth = getAuthToken() != null
                    val path = request.url.encodedPath
                    // 401 on /api/v1/* = tenant required (Create tenant first / X-API-Key) — show CTA, do NOT clear token or redirect
                    val isTenantApi = path.contains("/api/v1/") || path.contains("/api/v1")
                    if (isTenantApi || !hasAuth) {
                        throw exception  // Let ErrorHandler show "Create tenant first" / "Missing X-API-Key"
                    }
                    // 401 on /admin/* = admin auth required — clear session and redirect to login (SaaS / admin session expired)
                    localStorage.removeItem(AUTH_TOKEN_KEY)
                    localStorage.removeItem(USER_KEY)
                    window.location.href = "/login"
                    return@handleResponseExceptionWithRequest
                }
                throw exception
            }
        }
    }
    
    private fun encodeURLParameter(value: String): String =
        js("encodeURIComponent")(value).toString()

    internal fun getApiPath(path: String): String {
        val baseUrl = AppConfig.apiBaseUrl
        return if (baseUrl.isEmpty() || baseUrl == "http://localhost" || baseUrl == "https://localhost") {
            "${ApiConstants.API_BASE_PATH}$path"
        } else {
            "$baseUrl${ApiConstants.API_BASE_PATH}$path"
        }
    }
    
    /** Admin API path (no API_BASE_PATH prefix) for tenants, etc. */
    internal fun getAdminPath(path: String): String {
        val baseUrl = AppConfig.apiBaseUrl
        return if (baseUrl.isEmpty() || baseUrl == "http://localhost" || baseUrl == "https://localhost") {
            "/admin$path"
        } else {
            "$baseUrl/admin$path"
        }
    }

    /** Auth API path for login (no API key required). */
    internal fun getAuthPath(path: String): String {
        val base = AppConfig.apiBaseUrl.trimEnd('/')
        return if (base.isEmpty()) path else "$base$path"
    }

    /** Public path for newsletter (no API key). */
    internal fun getNewsletterPath(): String = getAuthPath("/newsletter")

    /** Public signup path (no API key). */
    internal fun getPublicSignupPath(path: String): String = getAuthPath("/public/signup$path")
    
    private fun getApiKey(): String? {
        (js("window.ENV_API_KEY") as? String)?.takeIf { it.isNotBlank() }?.let { return it }
        return localStorage.getItem(API_KEY_STORAGE_KEY)?.takeIf { it.isNotBlank() }
    }

    private fun getAuthToken(): String? = localStorage.getItem(AUTH_TOKEN_KEY)

    private fun getAdminApiKey(): String? {
        (js("window.ENV_ADMIN_API_KEY") as? String)?.takeIf { it.isNotBlank() }?.let { return it }
        return localStorage.getItem("admin_api_key")?.takeIf { it.isNotBlank() }
    }

    private fun getTenantId(): String? =
        localStorage.getItem("current_tenant")?.takeIf { it.isNotBlank() }

    // ========== Public signup (SaaS) ==========

    suspend fun publicSignup(request: PublicSignupRequest): PublicSignupResponse {
        return client.post(getPublicSignupPath("")) {
            contentType(ContentType.Application.Json)
            setBody(request)
        }.body()
    }

    suspend fun verifySignup(token: String): MagicLinkVerifyResponse {
        return client.get(getPublicSignupPath("/verify")) {
            url {
                parameters.append("token", token)
            }
        }.body()
    }

    /**
     * Admin login (email/password). Returns token and user. Throws on 401.
     */
    suspend fun login(email: String, password: String): LoginResponse {
        return client.post(getAuthPath("/auth/login")) {
            contentType(ContentType.Application.Json)
            setBody(LoginRequest(email = email, password = password))
        }.body()
    }
    
    /**
     * Get flags with optional filters and pagination.
     * Returns pair of (flags, totalCount). totalCount from X-Total-Count header.
     */
    suspend fun getFlags(
        limit: Int? = null,
        offset: Int = 0,
        enabled: Boolean? = null,
        descriptionLike: String? = null,
        key: String? = null,
        tags: String? = null,
        preload: Boolean = false,
        includeArchived: Boolean = false,
        environmentId: Long? = null,
        projectId: Long? = null
    ): Pair<List<FlagResponse>, Long> {
        val response = client.get(getApiPath("/flags")) {
            limit?.let { parameter("limit", it) }
            if (offset > 0) parameter("offset", offset)
            enabled?.let { parameter("enabled", it) }
            descriptionLike?.takeIf { it.isNotBlank() }?.let { parameter("descriptionLike", it) }
            key?.takeIf { it.isNotBlank() }?.let { parameter("key", it) }
            tags?.takeIf { it.isNotBlank() }?.let { parameter("tags", it) }
            parameter("preload", preload)
            if (includeArchived) parameter("includeArchived", true)
            environmentId?.let { parameter("environmentId", it) }
            projectId?.let { parameter("projectId", it) }
        }
        val total = response.headers["X-Total-Count"]?.toLongOrNull() ?: 0L
        return response.body<List<FlagResponse>>() to total
    }

    /**
     * Get all tags (for filter dropdown)
     */
    suspend fun getTags(limit: Int? = 500, valueLike: String? = null): List<TagResponse> {
        return client.get(getApiPath("/tags")) {
            limit?.let { parameter("limit", it) }
            valueLike?.takeIf { it.isNotBlank() }?.let { parameter("value_like", it) }
        }.body()
    }
    
    /**
     * Get flag by ID
     */
    suspend fun getFlag(id: Int): FlagResponse {
        return client.get(getApiPath("/flags/$id")).body()
    }
    
    /**
     * Create flag
     */
    suspend fun createFlag(flag: CreateFlagRequest): FlagResponse {
        return client.post(getApiPath("/flags")) {
            contentType(ContentType.Application.Json)
            setBody(flag)
        }.body()
    }
    
    /**
     * Update flag
     */
    suspend fun updateFlag(id: Int, flag: UpdateFlagRequest): FlagResponse {
        return client.put(getApiPath("/flags/$id")) {
            contentType(ContentType.Application.Json)
            setBody(flag)
        }.body()
    }
    
    /**
     * Update flag with full PutFlagRequest
     */
    suspend fun updateFlagFull(id: Int, flag: PutFlagRequest): FlagResponse {
        return client.put(getApiPath("/flags/$id")) {
            contentType(ContentType.Application.Json)
            setBody(flag)
        }.body()
    }
    
    /**
     * Delete flag
     */
    suspend fun deleteFlag(id: Int) {
        client.delete(getApiPath("/flags/$id"))
    }
    
    /**
     * Evaluate flag
     */
    suspend fun evaluate(request: EvaluationRequest): EvaluationResponse {
        return client.post(getApiPath("/evaluation")) {
            contentType(ContentType.Application.Json)
            setBody(request)
        }.body()
    }
    
    // Segments
    suspend fun getSegments(flagId: Int): List<SegmentResponse> {
        return client.get(getApiPath("/flags/$flagId/segments")).body()
    }
    
    suspend fun createSegment(flagId: Int, request: CreateSegmentRequest): SegmentResponse {
        return client.post(getApiPath("/flags/$flagId/segments")) {
            contentType(ContentType.Application.Json)
            setBody(request)
        }.body()
    }
    
    suspend fun updateSegment(flagId: Int, segmentId: Int, request: PutSegmentRequest): SegmentResponse {
        return client.put(getApiPath("/flags/$flagId/segments/$segmentId")) {
            contentType(ContentType.Application.Json)
            setBody(request)
        }.body()
    }
    
    suspend fun deleteSegment(flagId: Int, segmentId: Int) {
        client.delete(getApiPath("/flags/$flagId/segments/$segmentId"))
    }
    
    suspend fun reorderSegments(flagId: Int, request: PutSegmentReorderRequest) {
        client.put(getApiPath("/flags/$flagId/segments/reorder")) {
            contentType(ContentType.Application.Json)
            setBody(request)
        }
    }
    
    // Constraints
    suspend fun getConstraints(flagId: Int, segmentId: Int): List<ConstraintResponse> {
        return client.get(getApiPath("/flags/$flagId/segments/$segmentId/constraints")).body()
    }
    
    suspend fun createConstraint(flagId: Int, segmentId: Int, request: CreateConstraintRequest): ConstraintResponse {
        return client.post(getApiPath("/flags/$flagId/segments/$segmentId/constraints")) {
            contentType(ContentType.Application.Json)
            setBody(request)
        }.body()
    }
    
    suspend fun updateConstraint(flagId: Int, segmentId: Int, constraintId: Int, request: PutConstraintRequest): ConstraintResponse {
        return client.put(getApiPath("/flags/$flagId/segments/$segmentId/constraints/$constraintId")) {
            contentType(ContentType.Application.Json)
            setBody(request)
        }.body()
    }
    
    suspend fun deleteConstraint(flagId: Int, segmentId: Int, constraintId: Int) {
        client.delete(getApiPath("/flags/$flagId/segments/$segmentId/constraints/$constraintId"))
    }
    
    // Distributions
    suspend fun getDistributions(flagId: Int, segmentId: Int): List<DistributionResponse> {
        return client.get(getApiPath("/flags/$flagId/segments/$segmentId/distributions")).body()
    }
    
    suspend fun updateDistributions(flagId: Int, segmentId: Int, request: PutDistributionsRequest): List<DistributionResponse> {
        return client.put(getApiPath("/flags/$flagId/segments/$segmentId/distributions")) {
            contentType(ContentType.Application.Json)
            setBody(request)
        }.body()
    }
    
    // Variants
    suspend fun getVariants(flagId: Int): List<VariantResponse> {
        return client.get(getApiPath("/flags/$flagId/variants")).body()
    }
    
    suspend fun createVariant(flagId: Int, request: CreateVariantRequest): VariantResponse {
        return client.post(getApiPath("/flags/$flagId/variants")) {
            contentType(ContentType.Application.Json)
            setBody(request)
        }.body()
    }
    
    suspend fun updateVariant(flagId: Int, variantId: Int, request: PutVariantRequest): VariantResponse {
        return client.put(getApiPath("/flags/$flagId/variants/$variantId")) {
            contentType(ContentType.Application.Json)
            setBody(request)
        }.body()
    }
    
    suspend fun deleteVariant(flagId: Int, variantId: Int) {
        client.delete(getApiPath("/flags/$flagId/variants/$variantId"))
    }
    
    // Flag Snapshots (History)
    suspend fun getFlagSnapshots(flagId: Int, limit: Int? = null, offset: Int = 0): List<FlagSnapshotResponse> {
        val url = buildString {
            append(getApiPath("/flags/$flagId/snapshots"))
            if (limit != null) append("?limit=$limit")
            if (offset > 0) append(if (limit != null) "&offset=$offset" else "?offset=$offset")
        }
        return client.get(url).body()
    }
    
    // Deleted / Archived Flags
    suspend fun getDeletedFlags(limit: Int = 500): List<FlagResponse> {
        val (list, _) = getFlags(limit = limit, includeArchived = true)
        return list
    }
    
    suspend fun restoreFlag(flagId: Int): FlagResponse {
        return client.put(getApiPath("/flags/$flagId/restore")).body()
    }
    
    /** Permanently delete flag (and cascade). Use after archive. Cannot be undone. */
    suspend fun permanentDeleteFlag(flagId: Int) {
        client.delete(getApiPath("/flags/$flagId/permanent"))
    }
    
    // Tags
    suspend fun getAllTags(): List<TagResponse> {
        return client.get(getApiPath("/tags")).body()
    }
    
    suspend fun addTagToFlag(flagId: Int, tagValue: String): TagResponse {
        return client.post(getApiPath("/flags/$flagId/tags")) {
            contentType(ContentType.Application.Json)
            setBody(CreateTagRequest(tagValue))
        }.body()
    }
    
    suspend fun removeTagFromFlag(flagId: Int, tagId: Int) {
        client.delete(getApiPath("/flags/$flagId/tags/$tagId"))
    }
    
    // Entity Types
    suspend fun getEntityTypes(): List<String> {
        return client.get(getApiPath("/flags/entity_types")).body()
    }
    
    // Batch Evaluation
    suspend fun evaluateBatch(request: EvaluationBatchRequest): EvaluationBatchResponse {
        return client.post(getApiPath("/evaluation/batch")) {
            contentType(ContentType.Application.Json)
            setBody(request)
        }.body()
    }
    
    /**
     * Get server version info (no auth required for /info).
     */
    suspend fun getInfo(): InfoResponse {
        return client.get(getApiPath("/info")).body()
    }

    /**
     * Download export file with auth headers. Use for eval_cache, gitops, sqlite.
     */
    suspend fun downloadExport(path: String): ByteArray {
        return client.get(getApiPath(path)).bodyAsBytes()
    }

    /**
     * Import flags from GitOps format (YAML or JSON).
     */
    suspend fun importFlags(format: String, content: String): ImportResult {
        return client.post(getApiPath("/import")) {
            contentType(ContentType.Application.Json)
            setBody(ImportRequest(format = format, content = content))
        }.body()
    }

    // Set Flag Enabled
    suspend fun setFlagEnabled(flagId: Int, enabled: Boolean): FlagResponse {
        return client.put(getApiPath("/flags/$flagId/enabled")) {
            contentType(ContentType.Application.Json)
            setBody(SetFlagEnabledRequest(enabled))
        }.body()
    }

    suspend fun batchSetFlagEnabled(ids: List<Int>, enabled: Boolean): List<FlagResponse> {
        return client.put(getApiPath("/flags/batch/enabled")) {
            contentType(ContentType.Application.Json)
            setBody(BatchFlagEnabledRequest(ids = ids, enabled = enabled))
        }.body()
    }
    
    // ========== Tenants (Admin API) ==========
    
    suspend fun getTenants(includeDeleted: Boolean = false): List<TenantResponse> {
        val url = getAdminPath("/tenants") + if (includeDeleted) "?includeDeleted=true" else ""
        return client.get(url) {
            if (getAuthToken() == null) getAdminApiKey()?.let { header(ADMIN_API_KEY_HEADER, it) }
        }.body()
    }
    
    suspend fun getTenant(key: String): TenantResponse {
        return client.get(getAdminPath("/tenants/$key")) {
            if (getAuthToken() == null) getAdminApiKey()?.let { header(ADMIN_API_KEY_HEADER, it) }
        }.body()
    }

    /**
     * Get current tenant info when request is made with X-API-Key (tenant context).
     * Used when user pastes an API key from another device to resolve and store the tenant.
     * Enterprise: GET /tenants/me. Requires valid X-API-Key in localStorage (set before calling).
     */
    suspend fun getTenantMe(): TenantResponse {
        return client.get(getAuthPath("/tenants/me")).body()
    }
    
    suspend fun createTenant(request: CreateTenantRequest): CreateTenantResponse {
        return client.post(getAdminPath("/tenants")) {
            contentType(ContentType.Application.Json)
            setBody(request)
            if (getAuthToken() == null) getAdminApiKey()?.let { header(ADMIN_API_KEY_HEADER, it) }
        }.body()
    }
    
    suspend fun deleteTenant(id: Long, immediate: Boolean = false) {
        val url = getAdminPath("/tenants/$id") + if (immediate) "?immediate=true" else ""
        client.delete(url) {
            if (getAuthToken() == null) getAdminApiKey()?.let { header(ADMIN_API_KEY_HEADER, it) }
        }
    }

    /**
     * Create a new API key for a tenant (admin only). Use when a user lost their key — the old key cannot be restored, but this issues a new one.
     * Enterprise: POST /admin/tenants/{id}/api-keys. Returns the new key once; store it securely.
     */
    suspend fun createTenantApiKey(tenantId: Long, request: CreateApiKeyRequest = CreateApiKeyRequest(name = "Recovery", scopes = emptyList())): CreateApiKeyResponse {
        return client.post(getAdminPath("/tenants/$tenantId/api-keys")) {
            contentType(ContentType.Application.Json)
            setBody(request)
            if (getAuthToken() == null) getAdminApiKey()?.let { header(ADMIN_API_KEY_HEADER, it) }
        }.body()
    }

    suspend fun getChangeRequests(
        status: String? = null,
        limit: Int = 50,
        offset: Int = 0
    ): ChangeRequestsListResponse =
        client.get(getApiPath("/change-requests")) {
            status?.takeIf { it.isNotBlank() }?.let { parameter("status", it) }
            parameter("limit", limit)
            parameter("offset", offset)
        }.body()

    suspend fun createChangeRequest(flagId: Int, changes: List<ChangeItemRequest>): ChangeRequestResponse =
        client.post(getApiPath("/change-requests")) {
            contentType(ContentType.Application.Json)
            setBody(CreateChangeRequestRequest(flagId = flagId, changes = changes))
        }.body()

    suspend fun approveChangeRequest(id: Long): ChangeRequestResponse =
        client.post(getApiPath("/change-requests/$id/approve")).body()

    suspend fun rejectChangeRequest(id: Long): ChangeRequestResponse =
        client.post(getApiPath("/change-requests/$id/reject")).body()

    suspend fun applyChangeRequest(id: Long) {
        client.post(getApiPath("/change-requests/$id/apply"))
    }

    suspend fun getEnvironments(): List<EnvironmentResponse> =
        client.get(getApiPath("/environments")).body()

    suspend fun createEnvironment(key: String, name: String): EnvironmentResponse =
        client.post(getApiPath("/environments")) {
            contentType(ContentType.Application.Json)
            setBody(CreateEnvironmentRequest(key = key, name = name))
        }.body()

    // ========== Projects / Applications / Instances (Enterprise) ==========
    
    suspend fun getProjects(): List<ProjectResponse> =
        client.get(getApiPath("/projects")).body()
    
    suspend fun getProject(projectId: Long): ProjectResponse =
        client.get(getApiPath("/projects/$projectId")).body()
    
    suspend fun createProject(name: String, key: String): ProjectResponse =
        client.post(getApiPath("/projects")) {
            contentType(ContentType.Application.Json)
            setBody(ProjectCreateRequest(name = name, key = key))
        }.body()
    
    suspend fun getApplications(projectId: Long): List<ApplicationResponse> =
        client.get(getApiPath("/projects/$projectId/applications")).body()
    
    suspend fun createApplication(projectId: Long, name: String, key: String, platform: String = "web"): ApplicationResponse =
        client.post(getApiPath("/projects/$projectId/applications")) {
            contentType(ContentType.Application.Json)
            setBody(ApplicationCreateRequest(name = name, key = key, platform = platform))
        }.body()
    
    suspend fun getInstances(projectId: Long, appId: Long): List<InstanceResponse> =
        client.get(getApiPath("/projects/$projectId/applications/$appId/instances")).body()
    
    suspend fun createInstance(projectId: Long, appId: Long, environmentId: Long, name: String): InstanceResponse =
        client.post(getApiPath("/projects/$projectId/applications/$appId/instances")) {
            contentType(ContentType.Application.Json)
            setBody(InstanceCreateRequest(environmentId = environmentId, name = name))
        }.body()

    // ========== Billing (Enterprise, requires auth) ==========
    
    internal fun getBillingPath(path: String): String {
        val baseUrl = AppConfig.apiBaseUrl
        return if (baseUrl.isEmpty() || baseUrl == "http://localhost" || baseUrl == "https://localhost") {
            "/api/billing$path"
        } else {
            "$baseUrl/api/billing$path"
        }
    }
    
    suspend fun createBillingCheckout(request: CreateCheckoutSessionRequest): CreateCheckoutSessionResponse {
        return client.post(getBillingPath("/checkout")) {
            contentType(ContentType.Application.Json)
            setBody(request)
        }.body()
    }
    
    suspend fun createBillingPortal(request: CreatePortalSessionRequest): CreatePortalSessionResponse {
        return client.post(getBillingPath("/portal")) {
            contentType(ContentType.Application.Json)
            setBody(request)
        }.body()
    }
    
    suspend fun getBillingSubscription(): SubscriptionResponse? {
        return try {
            client.get(getBillingPath("/subscription")).body<SubscriptionResponse>()
        } catch (e: Exception) {
            null
        }
    }
    
    suspend fun getBillingInvoices(limit: Int = 10): List<InvoiceResponse> {
        return client.get(getBillingPath("/invoices?limit=$limit")).body()
    }
    
    suspend fun getBillingUsage(startTime: String? = null, endTime: String? = null): UsageStatsResponse {
        val params = mutableListOf<String>()
        startTime?.let { params.add("startTime=$it") }
        endTime?.let { params.add("endTime=$it") }
        val query = if (params.isEmpty()) "" else "?${params.joinToString("&")}"
        return client.get(getBillingPath("/usage$query")).body()
    }
    
    suspend fun cancelBillingSubscription(cancelAtPeriodEnd: Boolean = true) {
        client.post(getBillingPath("/subscription/cancel?cancelAtPeriodEnd=$cancelAtPeriodEnd"))
    }
    
    // ========== SSO (Enterprise, requires tenant context) ==========
    
    /** Path for tenant-scoped routes (GET /tenants/me/users, etc.). */
    internal fun getTenantMePath(path: String): String {
        val baseUrl = AppConfig.apiBaseUrl.trimEnd('/')
        return if (baseUrl.isEmpty() || baseUrl == "http://localhost" || baseUrl == "https://localhost") {
            "/tenants/me$path"
        } else {
            "$baseUrl/tenants/me$path"
        }
    }

    /** Path for tenant-scoped SSO providers list (GET /tenants/me/sso/providers). */
    internal fun getSsoProvidersListPath(): String = getTenantMePath("/sso/providers")

    internal fun getSsoPath(path: String): String {
        val baseUrl = AppConfig.apiBaseUrl
        return if (baseUrl.isEmpty() || baseUrl == "http://localhost" || baseUrl == "https://localhost") {
            "/sso/providers$path"
        } else {
            "$baseUrl/sso/providers$path"
        }
    }

    internal fun getSsoAuthPath(path: String): String {
        val baseUrl = AppConfig.apiBaseUrl
        return if (baseUrl.isEmpty() || baseUrl == "http://localhost" || baseUrl == "https://localhost") {
            "/sso$path"
        } else {
            "$baseUrl/sso$path"
        }
    }

    suspend fun ssoLogout() {
        client.post(getSsoAuthPath("/logout"))
    }
    
    suspend fun getSsoProviders(): List<SsoProviderResponse> {
        return client.get(getSsoProvidersListPath()).body()
    }

    /** Public list for the login page: id, name, type, enabled. */
    suspend fun listSsoLoginProviders(): List<SsoProviderResponse> {
        return client.get(getSsoAuthPath("/providers")).body()
    }
    
    suspend fun createSsoProvider(request: CreateSsoProviderRequest): SsoProviderResponse {
        return client.post(getSsoPath("")) {
            contentType(ContentType.Application.Json)
            setBody(request)
        }.body()
    }

    // ========== Public Google OAuth callback (SaaS) ==========

    private fun getPublicGoogleOAuthPath(path: String): String = getAuthPath("/public/oauth/google$path")

    suspend fun completeGoogleSignup(code: String, state: String?): MagicLinkVerifyResponse {
        return client.get(getPublicGoogleOAuthPath("/callback")) {
            url {
                parameters.append("code", code)
                state?.takeIf { it.isNotBlank() }?.let { parameters.append("state", it) }
            }
        }.body()
    }
    
    // ========== Slack (Enterprise, webhook via env) ==========
    
    suspend fun getSlackStatus(): SlackStatusResponse {
        return client.get(getApiPath("/slack/status")).body()
    }
    
    suspend fun sendSlackTestNotification(): SlackTestResponse {
        return client.post(getApiPath("/slack/test")).body()
    }

    // ========== Audit logs ==========

    suspend fun getAuditLogs(
        resource: String? = null,
        action: String? = null,
        actor: String? = null,
        startMs: Long? = null,
        endMs: Long? = null,
        limit: Int = 50,
        offset: Int = 0
    ): AuditLogsResponse {
        return client.get(getApiPath("/audit-logs")) {
            resource?.takeIf { it.isNotBlank() }?.let { parameter("resource", it) }
            action?.takeIf { it.isNotBlank() }?.let { parameter("action", it) }
            actor?.takeIf { it.isNotBlank() }?.let { parameter("actor", it) }
            startMs?.let { parameter("start", it) }
            endMs?.let { parameter("end", it) }
            parameter("limit", limit)
            parameter("offset", offset)
        }.body()
    }

    suspend fun exportAuditLogs(
        format: String,
        resource: String? = null,
        action: String? = null,
        actor: String? = null,
        startMs: Long? = null,
        endMs: Long? = null
    ): String {
        return client.get(getApiPath("/audit-logs/export")) {
            parameter("format", format)
            resource?.takeIf { it.isNotBlank() }?.let { parameter("resource", it) }
            action?.takeIf { it.isNotBlank() }?.let { parameter("action", it) }
            actor?.takeIf { it.isNotBlank() }?.let { parameter("actor", it) }
            startMs?.let { parameter("start", it) }
            endMs?.let { parameter("end", it) }
        }.bodyAsText()
    }

    // ========== Webhooks ==========

    suspend fun getWebhooks(): List<WebhookResponse> {
        return client.get(getApiPath("/webhooks")).body()
    }

    suspend fun createWebhook(request: CreateWebhookRequest): WebhookResponse {
        return client.post(getApiPath("/webhooks")) {
            contentType(ContentType.Application.Json)
            setBody(request)
        }.body()
    }

    suspend fun updateWebhook(id: Int, request: PutWebhookRequest): WebhookResponse {
        return client.put(getApiPath("/webhooks/$id")) {
            contentType(ContentType.Application.Json)
            setBody(request)
        }.body()
    }

    suspend fun deleteWebhook(id: Int) {
        client.delete(getApiPath("/webhooks/$id"))
    }

    // ========== RBAC (Enterprise) ==========

    suspend fun getRoles(): RolesResponse {
        return client.get(getApiPath("/roles")).body()
    }

    suspend fun getMe(): MeResponse {
        return client.get(getApiPath("/me")).body()
    }

    suspend fun createRole(key: String, name: String, permissions: List<String>) {
        client.post(getApiPath("/roles")) {
            contentType(ContentType.Application.Json)
            setBody(mapOf("key" to key, "name" to name, "permissions" to permissions))
        }
    }

    suspend fun getTenantUsers(): List<TenantUserResponse> {
        return client.get(getTenantMePath("/users")).body()
    }

    suspend fun assignUserRole(userId: Long, roleKey: String?, customRoleId: Long?) {
        client.put(getTenantMePath("/users/$userId/roles")) {
            contentType(ContentType.Application.Json)
            setBody(AssignRoleRequest(roleKey = roleKey, customRoleId = customRoleId))
        }
    }

    // ========== Admin users (UI login management) ==========

    /**
     * Get admin users list with pagination. Returns (list, totalCount) from X-Total-Count header.
     */
    suspend fun getAdminUsers(limit: Int = 50, offset: Int = 0): Pair<List<AdminUserResponse>, Long> {
        val response = client.get(getAdminPath("/users")) {
            parameter("limit", limit)
            parameter("offset", offset)
        }
        val total = response.headers["X-Total-Count"]?.toLongOrNull() ?: 0L
        return response.body<List<AdminUserResponse>>() to total
    }

    suspend fun createAdminUser(email: String, password: String, name: String? = null): AdminUserResponse {
        return client.post(getAdminPath("/users")) {
            contentType(ContentType.Application.Json)
            setBody(CreateAdminUserRequest(email = email, password = password, name = name))
        }.body()
    }

    suspend fun getAdminUser(id: Int): AdminUserResponse {
        return client.get(getAdminPath("/users/$id")).body()
    }

    suspend fun updateAdminUser(id: Int, name: String? = null, password: String? = null): AdminUserResponse {
        return client.put(getAdminPath("/users/$id")) {
            contentType(ContentType.Application.Json)
            setBody(UpdateAdminUserRequest(name = name, password = password))
        }.body()
    }

    suspend fun deleteAdminUser(id: Int) {
        client.delete(getAdminPath("/users/$id"))
    }

    suspend fun blockAdminUser(id: Int): AdminUserResponse {
        return client.post(getAdminPath("/users/$id/block")).body()
    }

    suspend fun unblockAdminUser(id: Int): AdminUserResponse {
        return client.post(getAdminPath("/users/$id/unblock")).body()
    }

    // ========== Newsletter (public, no API key) ==========

    /**
     * Subscribe email to newsletter. On success returns; on 4xx/5xx throws (error message in exception).
     */
    suspend fun subscribeNewsletter(email: String) {
        client.post(getNewsletterPath()) {
            contentType(ContentType.Application.Json)
            setBody(mapOf("email" to email))
        }
    }

    // ========== Metrics overview (global aggregates) ==========

    /**
     * Get A/B experiment insights: conversion by variant, confidence intervals, significance.
     */
    suspend fun getExperimentInsights(
        flagId: Int,
        startTime: Long,
        endTime: Long
    ): ExperimentInsightsResponse {
        val url = "${getApiPath("/flags/$flagId/experiment-insights")}?start=$startTime&end=$endTime"
        return client.get(url).body()
    }

    /**
     * Get analytics events overview (Firebase-level: totalEvents, uniqueUsers, topEvents, timeSeries, dauByDay).
     * Optional filters: platform, appVersion, eventName.
     */
    suspend fun getAnalyticsOverview(
        startTime: Long? = null,
        endTime: Long? = null,
        topLimit: Int = 20,
        timeBucketMs: Long = 3600_000,
        platform: String? = null,
        appVersion: String? = null,
        eventName: String? = null
    ): AnalyticsOverviewResponse {
        val end = endTime ?: (kotlin.js.Date().getTime().toLong())
        val start = startTime ?: (end - 86400_000)
        val url = buildString {
            append(getApiPath("/analytics/overview"))
            append("?start=$start&end=$end&topLimit=$topLimit&timeBucketMs=$timeBucketMs")
            platform?.takeIf { it.isNotBlank() }?.let { append("&platform=${encodeURLParameter(it)}") }
            appVersion?.takeIf { it.isNotBlank() }?.let { append("&appVersion=${encodeURLParameter(it)}") }
            eventName?.takeIf { it.isNotBlank() }?.let { append("&eventName=${encodeURLParameter(it)}") }
        }
        return client.get(url).body()
    }

    /**
     * Get crash overview: totalCrashes, timeSeries, byPlatform, byAppVersion.
     */
    suspend fun getCrashesOverview(
        startTime: Long,
        endTime: Long,
        timeBucketMs: Long = 3600_000
    ): CrashOverviewResponse {
        val url = "${getApiPath("/crashes/overview")}?start=$startTime&end=$endTime&timeBucketMs=$timeBucketMs"
        return client.get(url).body()
    }

    /**
     * Compute funnel: steps (event sequence), entity dimension, time range.
     */
    suspend fun postFunnel(request: FunnelRequest): FunnelResultResponse =
        client.post(getApiPath("/analytics/funnel")) {
            setBody(request)
        }.body()

    /**
     * Get global metrics overview: time series (evaluations per bucket) and top flags.
     * @param startTime start of range (ms), default last 24h
     * @param endTime end of range (ms), default now
     * @param topLimit max top flags (default 10)
     * @param timeBucketMs bucket size in ms (default 3600000 = 1h)
     */
    suspend fun getMetricsOverview(
        startTime: Long? = null,
        endTime: Long? = null,
        topLimit: Int = 10,
        timeBucketMs: Long = 3600_000
    ): GlobalMetricsOverviewResponse {
        val end = endTime ?: (kotlin.js.Date().getTime().toLong())
        val start = startTime ?: (end - 86400_000)
        val url = buildString {
            append(getApiPath("/metrics/overview"))
            append("?start=$start&end=$end&topLimit=$topLimit&timeBucketMs=$timeBucketMs")
        }
        return client.get(url).body()
    }

    /**
     * Get crash reports (Enterprise). Requires X-API-Key or Bearer token.
     */
    suspend fun getCrashes(
        startTime: Long? = null,
        endTime: Long? = null,
        limit: Int = 50,
        offset: Int = 0
    ): CrashListResponse {
        val url = buildString {
            append(getApiPath("/crashes"))
            append("?limit=$limit&offset=$offset")
            startTime?.let { append("&start=$it") }
            endTime?.let { append("&end=$it") }
        }
        return client.get(url).body()
    }

    /**
     * Get per-flag evaluation stats (Core OSS only): API evaluation count and time series.
     */
    suspend fun getFlagEvaluationStats(
        flagId: Int,
        startTime: Long,
        endTime: Long,
        timeBucketMs: Long = 3600_000
    ): FlagEvaluationStatsResponse {
        val url = buildString {
            append(getApiPath("/flags/$flagId/evaluation-stats"))
            append("?start=$startTime&end=$endTime&timeBucketMs=$timeBucketMs")
        }
        return client.get(url).body()
    }

    /**
     * Get per-flag usage by client (OSS): who evaluated this flag (X-Client-Id).
     */
    suspend fun getFlagUsage(
        flagId: Int,
        startTime: Long,
        endTime: Long
    ): FlagUsageByClientResponse {
        val url = buildString {
            append(getApiPath("/flags/$flagId/usage"))
            append("?start=$startTime&end=$endTime")
        }
        return client.get(url).body()
    }

    // ========== Integrations (Firebase) ==========

    /**
     * Get Firebase integration status (Remote Config sync + Analytics).
     * Admin-only route protected by JWT or Admin API key.
     */
    suspend fun getFirebaseStatus(): FirebaseStatusResponse {
        return client.get(getAdminPath("/integrations/firebase/status")) {
            if (getAuthToken() == null) {
                getAdminApiKey()?.let { header(ADMIN_API_KEY_HEADER, it) }
            }
        }.body()
    }
}

@Serializable
data class WebhookResponse(
    val id: Int,
    val url: String,
    val events: List<String>,
    val secretSet: Boolean = false,
    val enabled: Boolean = true,
    val tenantId: String? = null,
    val createdAt: Long = 0,
    val updatedAt: Long = 0
)

@Serializable
data class CreateWebhookRequest(
    val url: String,
    val events: List<String>,
    val secret: String? = null,
    val enabled: Boolean = true
)

@Serializable
data class PutWebhookRequest(
    val url: String,
    val events: List<String>,
    val secret: String? = null,
    val enabled: Boolean = true
)

@Serializable
data class LoginRequest(val email: String = "", val password: String = "")

@Serializable
data class LoginUserResponse(val id: String, val email: String, val name: String)

@Serializable
data class LoginResponse(val token: String, val user: LoginUserResponse)

@Serializable
data class ImportRequest(val format: String = "json", val content: String = "")

@Serializable
data class ImportResult(
    val created: Int = 0,
    val updated: Int = 0,
    val errors: List<String> = emptyList()
)

@Serializable
data class ProjectResponse(val id: Long, val tenantId: Long, val name: String, val key: String)

@Serializable
data class ApplicationResponse(val id: Long, val projectId: Long, val name: String, val key: String, val platform: String = "web")

@Serializable
data class InstanceResponse(val id: Long, val applicationId: Long, val environmentId: Long, val name: String)

@Serializable
data class ProjectCreateRequest(val name: String, val key: String)

@Serializable
data class ApplicationCreateRequest(val name: String, val key: String, val platform: String = "web")

@Serializable
data class InstanceCreateRequest(val environmentId: Long, val name: String)

@Serializable
data class FirebaseRcStatusResponse(
    val enabled: Boolean,
    val projectId: String? = null,
    val syncIntervalSeconds: Long,
    val parameterPrefix: String,
    val hasCredentials: Boolean
)

@Serializable
data class FirebaseAnalyticsStatusResponse(
    val enabled: Boolean,
    val measurementId: String? = null,
    val hasApiSecret: Boolean
)

@Serializable
data class FirebaseStatusResponse(
    val firebaseRc: FirebaseRcStatusResponse,
    val firebaseAnalytics: FirebaseAnalyticsStatusResponse
)

@Serializable
data class AuditLogEntryResponse(
    val id: Long,
    val timestamp: Long,
    val actor: String,
    val action: String,
    val resource: String,
    val details: kotlinx.serialization.json.JsonObject = kotlinx.serialization.json.buildJsonObject { }
)

@Serializable
data class AuditLogsResponse(
    val logs: List<AuditLogEntryResponse>,
    val total: Int
)
