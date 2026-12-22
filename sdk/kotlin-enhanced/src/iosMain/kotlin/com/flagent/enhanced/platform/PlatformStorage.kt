package com.flagent.enhanced.platform

import com.flagent.enhanced.storage.InMemorySnapshotStorage
import com.flagent.enhanced.storage.SnapshotStorage

internal actual fun createPersistentStorage(path: String): SnapshotStorage =
    InMemorySnapshotStorage()

internal actual fun defaultStoragePath(): String = ""
