import Foundation
import FlagentClient
import AnyCodable

/// Snapshot of flags for local evaluation.
struct OfflineFlagSnapshot: Codable {
    let flags: [Int64: OfflineLocalFlag]
    let revision: String?
    let fetchedAtMs: Int64
    let ttlMs: Int64

    init(flags: [Int64: OfflineLocalFlag], revision: String? = nil, fetchedAtMs: Int64, ttlMs: Int64) {
        self.flags = flags
        self.revision = revision
        self.fetchedAtMs = fetchedAtMs
        self.ttlMs = ttlMs
    }

    func isExpired(nowMs: Int64? = nil) -> Bool {
        let now = nowMs ?? Int64(Date().timeIntervalSince1970 * 1000)
        return now - fetchedAtMs > ttlMs
    }
}

struct OfflineLocalFlag: Codable {
    let id: Int64
    let key: String
    let enabled: Bool
    let segments: [OfflineLocalSegment]
    let variants: [OfflineLocalVariant]

    init(id: Int64, key: String, enabled: Bool, segments: [OfflineLocalSegment], variants: [OfflineLocalVariant]) {
        self.id = id
        self.key = key
        self.enabled = enabled
        self.segments = segments
        self.variants = variants
    }
}

struct OfflineLocalSegment: Codable {
    let id: Int64
    let rank: Int
    let rolloutPercent: Int
    let constraints: [OfflineLocalConstraint]
    let distributions: [OfflineLocalDistribution]

    init(id: Int64, rank: Int, rolloutPercent: Int, constraints: [OfflineLocalConstraint], distributions: [OfflineLocalDistribution]) {
        self.id = id
        self.rank = rank
        self.rolloutPercent = rolloutPercent
        self.constraints = constraints
        self.distributions = distributions
    }
}

struct OfflineLocalVariant: Codable {
    let id: Int64
    let key: String
    let attachment: [String: AnyCodable]?

    init(id: Int64, key: String, attachment: [String: AnyCodable]? = nil) {
        self.id = id
        self.key = key
        self.attachment = attachment
    }
}

struct OfflineLocalConstraint: Codable {
    let id: Int64
    let property: String
    let operator_: String
    let value: String

    init(id: Int64, property: String, operator_: String, value: String) {
        self.id = id
        self.property = property
        self.operator_ = operator_
        self.value = value
    }
}

struct OfflineLocalDistribution: Codable {
    let id: Int64
    let variantID: Int64
    let percent: Int

    init(id: Int64, variantID: Int64, percent: Int) {
        self.id = id
        self.variantID = variantID
        self.percent = percent
    }
}
