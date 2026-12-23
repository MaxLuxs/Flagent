import Foundation

struct SnapshotStore {
    private let fileURL: URL?

    init(config: OfflineFlagentConfig) {
        guard config.enablePersistence else {
            fileURL = nil
            return
        }
        let dir: URL
        if let path = config.storagePath, !path.isEmpty {
            dir = URL(fileURLWithPath: path, isDirectory: true)
        } else {
            let caches = FileManager.default.urls(for: .cachesDirectory, in: .userDomainMask).first
                ?? FileManager.default.temporaryDirectory
            dir = caches.appendingPathComponent("flagent", isDirectory: true)
        }
        try? FileManager.default.createDirectory(at: dir, withIntermediateDirectories: true)
        fileURL = dir.appendingPathComponent("flagent_snapshot.json")
    }

    func save(_ snapshot: OfflineFlagSnapshot) {
        guard let fileURL else { return }
        let stored = StoredSnapshot(
            flags: Dictionary(uniqueKeysWithValues: snapshot.flags.map { (String($0.key), $0.value) }),
            revision: snapshot.revision,
            fetchedAtMs: snapshot.fetchedAtMs,
            ttlMs: snapshot.ttlMs
        )
        guard let data = try? JSONEncoder().encode(stored) else { return }
        try? data.write(to: fileURL, options: .atomic)
    }

    func load() -> OfflineFlagSnapshot? {
        guard let fileURL, let data = try? Data(contentsOf: fileURL) else { return nil }
        guard let stored = try? JSONDecoder().decode(StoredSnapshot.self, from: data) else { return nil }
        var flags: [Int64: OfflineLocalFlag] = [:]
        for (key, flag) in stored.flags {
            guard let id = Int64(key) else { continue }
            flags[id] = flag
        }
        return OfflineFlagSnapshot(
            flags: flags,
            revision: stored.revision,
            fetchedAtMs: stored.fetchedAtMs,
            ttlMs: stored.ttlMs
        )
    }
}

private struct StoredSnapshot: Codable {
    let flags: [String: OfflineLocalFlag]
    let revision: String?
    let fetchedAtMs: Int64
    let ttlMs: Int64
}
