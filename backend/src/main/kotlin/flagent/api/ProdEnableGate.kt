package flagent.api

/**
 * When set, a true result means direct enable/disable is blocked and must go through
 * an approved change request. Product bootstrap wires this to environment key "prod".
 */
object ProdEnableGate {
    @Volatile
    var blocksDirectToggle: (suspend (environmentId: Long?) -> Boolean)? = null

    suspend fun requiresChangeRequest(environmentId: Long?): Boolean {
        return blocksDirectToggle?.invoke(environmentId) == true
    }
}

class ProdDirectToggleException : IllegalStateException(
    "Prod enable/disable requires an approved change request"
)
