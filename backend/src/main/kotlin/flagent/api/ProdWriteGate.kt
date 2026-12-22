package flagent.api

import kotlin.coroutines.AbstractCoroutineContextElement
import kotlin.coroutines.CoroutineContext

/**
 * Request role for the current coroutine. Product middleware installs this so
 * flag writes can see OWNER/ADMIN vs MEMBER after dispatcher hops.
 */
class RequestRoleElement(val role: String?) : AbstractCoroutineContextElement(Key) {
    companion object Key : CoroutineContext.Key<RequestRoleElement>
}

/**
 * When set, MEMBER (and any non-admin role) cannot mutate flags in the prod
 * environment. Change-request apply does not go through this gate.
 */
object ProdWriteGate {
    @Volatile
    var blocksWrite: (suspend (environmentId: Long?) -> Boolean)? = null

    suspend fun requiresAdmin(environmentId: Long?): Boolean {
        return blocksWrite?.invoke(environmentId) == true
    }
}

class ProdWriteDeniedException : IllegalStateException(
    "Editors cannot write flags in the prod environment"
)
