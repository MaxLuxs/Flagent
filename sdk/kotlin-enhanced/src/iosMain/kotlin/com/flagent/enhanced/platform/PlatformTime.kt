package com.flagent.enhanced.platform

import kotlin.time.Clock

internal actual fun currentTimeMs(): Long = Clock.System.now().toEpochMilliseconds()

internal actual fun logWarn(message: String) {
    println(message)
}
