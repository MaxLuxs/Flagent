package com.flagent.enhanced.platform

import kotlin.time.Clock

actual fun currentTimeMs(): Long = Clock.System.now().toEpochMilliseconds()

actual fun logWarn(message: String) {
    println(message)
}
