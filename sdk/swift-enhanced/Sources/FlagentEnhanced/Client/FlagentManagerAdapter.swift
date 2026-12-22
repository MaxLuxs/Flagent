import Foundation
import FlagentClient
import AnyCodable

/// Adapts `FlagentManager` to the unified `FlagentClient` protocol and adds `isEnabled`.
@available(macOS 10.15, iOS 13.0, *)
final class FlagentManagerAdapter: FlagentClient {
    private let evaluator: FlagentEvaluating

    init(manager: FlagentManager) {
        self.evaluator = manager
    }

    init(evaluator: FlagentEvaluating) {
        self.evaluator = evaluator
    }

    func evaluate(
        flagKey: String? = nil,
        flagID: Int64? = nil,
        entityID: String? = nil,
        entityType: String? = nil,
        entityContext: [String: AnyCodable]? = nil,
        enableDebug: Bool = false
    ) async throws -> EvalResult {
        try await evaluator.evaluate(
            flagKey: flagKey,
            flagID: flagID,
            entityID: entityID,
            entityType: entityType,
            entityContext: entityContext,
            enableDebug: enableDebug
        )
    }

    func isEnabled(
        flagKey: String,
        entityID: String? = nil,
        entityType: String? = nil,
        entityContext: [String: AnyCodable]? = nil
    ) async throws -> Bool {
        let result = try await evaluator.evaluate(
            flagKey: flagKey,
            flagID: nil,
            entityID: entityID,
            entityType: entityType,
            entityContext: entityContext,
            enableDebug: false
        )
        return result.variantKey != nil
    }

    func evaluateBatch(
        flagKeys: [String]? = nil,
        flagIDs: [Int64]? = nil,
        entities: [EvaluationEntity],
        enableDebug: Bool = false
    ) async throws -> [EvalResult] {
        try await evaluator.evaluateBatch(
            flagKeys: flagKeys,
            flagIDs: flagIDs,
            entities: entities,
            enableDebug: enableDebug
        )
    }

    func bootstrap(forceRefresh: Bool = false) async throws {
        try await evaluator.bootstrap(forceRefresh: forceRefresh)
    }
}
