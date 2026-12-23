package com.flagent.enhanced.platform

import android.content.Context
import java.io.File

/**
 * Android storage root for offline snapshots. Call [init] from Application.onCreate
 * before the first offline bootstrap.
 */
object FlagentAndroid {
    @Volatile
    internal var storageDir: String = ""
        private set

    fun init(context: Context) {
        val dir = File(context.applicationContext.filesDir, "flagent")
        dir.mkdirs()
        storageDir = dir.absolutePath
    }
}
