package flagent.product.middleware

import io.ktor.server.auth.Principal

/**
 * Principal for JWT-authenticated SSO users (enterprise).
 */
data class UserPrincipal(val tenantId: Long) : Principal
