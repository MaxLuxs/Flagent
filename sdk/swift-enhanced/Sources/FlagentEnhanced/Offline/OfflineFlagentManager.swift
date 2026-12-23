import Foundation
import FlagentClient
import AnyCodable
import Combine

protocol SnapshotFetching {
    func fetchSnapshot() async throws -> OfflineFlagSnapshot
}

extension SnapshotFetcher: SnapshotFetching {}

/// Offline-first manager: fetches snapshot (Export API or FlagAPI fallback) and evaluates locally.
@available(macOS 10.15, iOS 13.0, *)
public final class OfflineFlagentManager {
    private let fetcher: SnapshotFetching
    private let store: SnapshotStore
    private let evaluator = LocalEvaluator()
    private let queue = DispatchQueue(label: "com.flagent.offline")
    private var currentSnapshot: OfflineFlagSnapshot?
    private var isBootstrapped = false

    public init(config: OfflineFlagentConfig = OfflineFlagentConfig()) {
        self.fetcher = SnapshotFetcher(ttlMs: config.snapshotTtlMs)
        self.store = SnapshotStore(config: config)
    }

    init(fetcher: SnapshotFetching, config: OfflineFlagentConfig) {
        self.fetcher = fetcher
        self.store = SnapshotStore(config: config)
    }

    /// Load a fresh cached snapshot, otherwise fetch. If the fetch fails, use the last stored snapshot.
    public func bootstrap(forceRefresh: Bool = false) async throws {
        let shouldSkip = queue.sync { isBootstrapped && !forceRefresh }
        if shouldSkip { return }

        if !forceRefresh, let cached = store.load(), !cached.isExpired() {
            queue.sync {
                currentSnapshot = cached
                isBootstrapped = true
            }
            return
        }

        do {
            let snapshot = try await fetcher.fetchSnapshot()
            store.save(snapshot)
            queue.sync {
                currentSnapshot = snapshot
                isBootstrapped = true
            }
        } catch {
            if let cached = store.load() ?? queue.sync(execute: { currentSnapshot }) {
                queue.sync {
                    currentSnapshot = cached
                    isBootstrapped = true
                }
                return
            }
            throw error
        }
    }

    private func getSnapshot() throws -> OfflineFlagSnapshot {
        let s = queue.sync { currentSnapshot }
        guard let s = s else { throw OfflineFlagentError.notBootstrapped }
        return s
    }

    public func evaluate(
        flagKey: String? = nil,
        flagID: Int64? = nil,
        entityID: String? = nil,
        entityType: String? = nil,
        entityContext: [String: AnyCodable]? = nil,
        enableDebug: Bool = false
    ) async throws -> EvalResult {
        if !isBootstrapped {
            try await bootstrap()
        }
        let snapshot = try getSnapshot()
        let eid = entityID ?? ""
        let result = evaluator.evaluate(
            flagKey: flagKey,
            flagID: flagID,
            entityID: eid,
            entityType: entityType,
            entityContext: entityContext,
            snapshot: snapshot,
            enableDebug: enableDebug
        )
        return result.toEvalResult()
    }

    public func evaluateBatch(
        flagKeys: [String]? = nil,
        flagIDs: [Int64]? = nil,
        entities: [EvaluationEntity],
        enableDebug: Bool = false
    ) async throws -> [EvalResult] {
        if !isBootstrapped {
            try await bootstrap()
        }
        let snapshot = try getSnapshot()
        var results: [EvalResult] = []
        if let keys = flagKeys, !keys.isEmpty {
            for entity in entities {
                for key in keys {
                    let result = evaluator.evaluate(
                        flagKey: key,
                        flagID: nil,
                        entityID: entity.entityID ?? "",
                        entityType: entity.entityType,
                        entityContext: entity.entityContext,
                        snapshot: snapshot,
                        enableDebug: enableDebug
                    )
                    results.append(result.toEvalResult())
                }
            }
        } else if let ids = flagIDs, !ids.isEmpty {
            for entity in entities {
                for id in ids {
                    let result = evaluator.evaluate(
                        flagKey: nil,
                        flagID: id,
                        entityID: entity.entityID ?? "",
                        entityType: entity.entityType,
                        entityContext: entity.entityContext,
                        snapshot: snapshot,
                        enableDebug: enableDebug
                    )
                    results.append(result.toEvalResult())
                }
            }
        } else {
            for entity in entities {
                let result = evaluator.evaluate(
                    flagKey: nil,
                    flagID: nil,
                    entityID: entity.entityID ?? "",
                    entityType: entity.entityType,
                    entityContext: entity.entityContext,
                    snapshot: snapshot,
                    enableDebug: enableDebug
                )
                results.append(result.toEvalResult())
            }
        }
        return results
    }
}

public enum OfflineFlagentError: Error, LocalizedError {
    case notBootstrapped

    public var errorDescription: String? {
        switch self {
        case .notBootstrapped: return "OfflineFlagentManager not bootstrapped. Call bootstrap() first."
        }
    }
}
