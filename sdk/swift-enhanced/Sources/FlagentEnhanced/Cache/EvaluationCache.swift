import Foundation
import FlagentClient
import AnyCodable

struct CacheKey: Hashable {
    let flagKey: String?
    let flagID: Int64?
    let entityID: String?
    let entityType: String?
    let entityContextKey: String
    
    init(
        flagKey: String? = nil,
        flagID: Int64? = nil,
        entityID: String? = nil,
        entityType: String? = nil,
        entityContext: [String: AnyCodable]? = nil
    ) {
        self.flagKey = flagKey
        self.flagID = flagID
        self.entityID = entityID
        self.entityType = entityType
        self.entityContextKey = CacheKey.canonicalEntityContext(entityContext)
    }
    
    func toKeyString() -> String {
        return "\(flagID?.description ?? flagKey ?? "")_\(entityID ?? "")_\(entityType ?? "")_\(entityContextKey)"
    }

    private static func canonicalEntityContext(_ entityContext: [String: AnyCodable]?) -> String {
        guard let entityContext, !entityContext.isEmpty else { return "" }
        let encoder = JSONEncoder()
        encoder.outputFormatting = [.sortedKeys]
        guard let data = try? encoder.encode(entityContext),
              let encoded = String(data: data, encoding: .utf8) else {
            return entityContext.keys.sorted().map { "\($0)=\(String(describing: entityContext[$0]?.value))" }.joined(separator: "&")
        }
        return encoded
    }
}

private struct CachedEntry {
    let result: EvalResult
    let timestamp: Date
    
    func isExpired(ttl: TimeInterval, currentTime: Date) -> Bool {
        return currentTime.timeIntervalSince(timestamp) > ttl
    }
}

protocol EvaluationCache {
    func get(key: CacheKey) -> EvalResult?
    func put(key: CacheKey, result: EvalResult)
    func clear()
    func evictExpired()
}

class InMemoryEvaluationCache: EvaluationCache {
    private var cache: [String: CachedEntry] = [:]
    private let ttl: TimeInterval
    private let queue = DispatchQueue(label: "com.flagent.cache", attributes: .concurrent)
    
    init(ttl: TimeInterval) {
        self.ttl = ttl
    }
    
    func get(key: CacheKey) -> EvalResult? {
        return queue.sync(flags: .barrier) {
            guard let entry = cache[key.toKeyString()],
                  !entry.isExpired(ttl: ttl, currentTime: Date()) else {
                cache.removeValue(forKey: key.toKeyString())
                return nil
            }
            return entry.result
        }
    }
    
    func put(key: CacheKey, result: EvalResult) {
        queue.async(flags: .barrier) {
            self.cache[key.toKeyString()] = CachedEntry(result: result, timestamp: Date())
        }
    }
    
    func clear() {
        queue.async(flags: .barrier) {
            self.cache.removeAll()
        }
    }
    
    func evictExpired() {
        queue.async(flags: .barrier) {
            let currentTime = Date()
            let keysToRemove = self.cache.filter { $0.value.isExpired(ttl: self.ttl, currentTime: currentTime) }.map { $0.key }
            keysToRemove.forEach { self.cache.removeValue(forKey: $0) }
        }
    }
}