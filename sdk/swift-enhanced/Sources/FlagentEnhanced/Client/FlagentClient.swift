import Foundation
import FlagentClient
import AnyCodable

/// Unified client interface for flag evaluation. Use `Flagent.builder()...build()` to obtain an implementation.
@available(macOS 10.15, iOS 13.0, *)
public protocol FlagentClient: AnyObject {
    /// Evaluate a single flag for an entity.
    func evaluate(
        flagKey: String?,
        flagID: Int64?,
        entityID: String?,
        entityType: String?,
        entityContext: [String: AnyCodable]?,
        enableDebug: Bool
    ) async throws -> EvalResult

    /// Convenience: returns `true` when evaluation returns a variant (flag is on), `false` otherwise.
    func isEnabled(
        flagKey: String,
        entityID: String?,
        entityType: String?,
        entityContext: [String: AnyCodable]?
    ) async throws -> Bool

    /// Evaluate multiple flags for multiple entities in one request.
    func evaluateBatch(
        flagKeys: [String]?,
        flagIDs: [Int64]?,
        entities: [EvaluationEntity],
        enableDebug: Bool
    ) async throws -> [EvalResult]

    /// Loads the offline snapshot. No-op for server mode.
    func bootstrap(forceRefresh: Bool) async throws
}

@available(macOS 10.15, iOS 13.0, *)
public extension FlagentClient {
    public func evaluate(
        flagKey: String? = nil,
        flagID: Int64? = nil,
        entityID: String? = nil,
        entityType: String? = nil,
        entityContext: [String: AnyCodable]? = nil
    ) async throws -> EvalResult {
        try await evaluate(
            flagKey: flagKey,
            flagID: flagID,
            entityID: entityID,
            entityType: entityType,
            entityContext: entityContext,
            enableDebug: false
        )
    }

    public func isEnabled(
        flagKey: String,
        entityID: String? = nil,
        entityType: String? = nil
    ) async throws -> Bool {
        try await isEnabled(
            flagKey: flagKey,
            entityID: entityID,
            entityType: entityType,
            entityContext: nil
        )
    }

    public func evaluateBatch(
        flagKeys: [String]? = nil,
        flagIDs: [Int64]? = nil,
        entities: [EvaluationEntity]
    ) async throws -> [EvalResult] {
        try await evaluateBatch(
            flagKeys: flagKeys,
            flagIDs: flagIDs,
            entities: entities,
            enableDebug: false
        )
    }

    public func bootstrap() async throws {
        try await bootstrap(forceRefresh: false)
    }
}
