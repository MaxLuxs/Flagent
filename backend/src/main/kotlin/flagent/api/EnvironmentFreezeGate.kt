package flagent.api

/**
 * When set, a true result means flag mutations in that environment are blocked.
 * Kill switch bypasses this gate. Product bootstrap wires it to environments.frozen.
 */
object EnvironmentFreezeGate {
    @Volatile
    var isFrozen: (suspend (environmentId: Long?) -> Boolean)? = null

    suspend fun blocksMutation(environmentId: Long?): Boolean {
        return isFrozen?.invoke(environmentId) == true
    }
}

class EnvironmentFrozenException : IllegalStateException(
    "Environment is frozen"
)
