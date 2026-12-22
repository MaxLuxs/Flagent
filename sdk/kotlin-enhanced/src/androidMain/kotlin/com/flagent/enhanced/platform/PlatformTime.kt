package com.flagent.enhanced.platform

internal actual fun currentTimeMs(): Long = System.currentTimeMillis()

internal actual fun logWarn(message: String) {
    android.util.Log.w("Flagent", message)
}
