package com.flagent.enhanced.platform

import com.flagent.enhanced.storage.FileSnapshotStorage
import com.flagent.enhanced.storage.SnapshotStorage
import java.io.File

internal actual fun createPersistentStorage(path: String): SnapshotStorage =
    FileSnapshotStorage(File(path))

internal actual fun defaultStoragePath(): String =
    File(System.getProperty("user.home"), ".flagent").absolutePath
