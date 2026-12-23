import Foundation

/// Configuration for offline (client-side) evaluation.
public struct OfflineFlagentConfig {
    /// Snapshot TTL in milliseconds; snapshot is considered stale after this period.
    public let snapshotTtlMs: Int64
    /// Whether to auto-refresh snapshot in background (reserved for future use).
    public let autoRefresh: Bool
    /// Refresh interval in ms when autoRefresh is true (reserved).
    public let refreshIntervalMs: Int64
    /// Persist the last snapshot so evaluation still works without network.
    public let enablePersistence: Bool
    /// Directory for the snapshot file. Nil uses the caches directory.
    public let storagePath: String?

    public init(
        snapshotTtlMs: Int64 = 300_000,
        autoRefresh: Bool = false,
        refreshIntervalMs: Int64 = 60_000,
        enablePersistence: Bool = true,
        storagePath: String? = nil
    ) {
        self.snapshotTtlMs = snapshotTtlMs
        self.autoRefresh = autoRefresh
        self.refreshIntervalMs = refreshIntervalMs
        self.enablePersistence = enablePersistence
        self.storagePath = storagePath
    }
}
