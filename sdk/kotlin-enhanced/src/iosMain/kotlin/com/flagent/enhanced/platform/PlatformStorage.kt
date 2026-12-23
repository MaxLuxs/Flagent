package com.flagent.enhanced.platform

import com.flagent.enhanced.model.FlagSnapshot
import com.flagent.enhanced.storage.InMemorySnapshotStorage
import com.flagent.enhanced.storage.SnapshotStorage
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.serialization.json.Json
import platform.Foundation.NSFileManager
import platform.Foundation.NSSearchPathForDirectoriesInDomains
import platform.Foundation.NSCachesDirectory
import platform.Foundation.NSString
import platform.Foundation.NSUTF8StringEncoding
import platform.Foundation.NSUserDomainMask
import platform.Foundation.create
import platform.Foundation.writeToFile

private val json = Json {
    prettyPrint = false
    ignoreUnknownKeys = true
    allowStructuredMapKeys = true
}

internal actual fun createPersistentStorage(path: String): SnapshotStorage =
    if (path.isBlank()) InMemorySnapshotStorage() else IosFileSnapshotStorage(path)

@OptIn(ExperimentalForeignApi::class, kotlinx.cinterop.BetaInteropApi::class)
internal actual fun defaultStoragePath(): String {
    val caches = NSSearchPathForDirectoriesInDomains(NSCachesDirectory, NSUserDomainMask, true)
        .firstOrNull() as? String
        ?: return ""
    val dir = "$caches/flagent"
    NSFileManager.defaultManager.createDirectoryAtPath(dir, true, null, null)
    return dir
}

@OptIn(ExperimentalForeignApi::class, kotlinx.cinterop.BetaInteropApi::class)
private class IosFileSnapshotStorage(private val storageDir: String) : SnapshotStorage {
    private val snapshotPath: String get() = "$storageDir/flagent_snapshot.json"

    init {
        NSFileManager.defaultManager.createDirectoryAtPath(storageDir, true, null, null)
    }

    override suspend fun save(snapshot: FlagSnapshot) {
        try {
            val text = json.encodeToString(FlagSnapshot.serializer(), snapshot)
            NSString.create(string = text).writeToFile(snapshotPath, true, NSUTF8StringEncoding, null)
        } catch (_: Exception) { }
    }

    override suspend fun load(): FlagSnapshot? {
        return try {
            if (!NSFileManager.defaultManager.fileExistsAtPath(snapshotPath)) return null
            val text = NSString.create(contentsOfFile = snapshotPath, encoding = NSUTF8StringEncoding, error = null)?.toString()
                ?: return null
            json.decodeFromString(FlagSnapshot.serializer(), text)
        } catch (_: Exception) {
            null
        }
    }

    override suspend fun clear() {
        NSFileManager.defaultManager.removeItemAtPath(snapshotPath, null)
    }

    override suspend fun hasValidSnapshot(): Boolean {
        val snapshot = load()
        return snapshot != null && !snapshot.isExpired()
    }
}
