import Foundation
import FlagentClient
import FlagentEnhanced

func status(of result: EvalResult) -> String {
    if result.variantKey != nil {
        return "enabled variant=\(result.variantKey ?? "")"
    }
    let missing = (result.flagID == nil || result.flagID == 0)
        || (result.evalDebugLog?.msg?.localizedCaseInsensitiveContains("not found") ?? false)
    return missing ? "not found" : "disabled"
}

@available(macOS 10.15, iOS 13.0, *)
func evaluateAndPrint(
    client: FlagentClient,
    title: String,
    flagKey: String,
    entityID: String
) async {
    print(title)
    print(String(repeating: "-", count: 60))
    do {
        let result = try await client.evaluate(
            flagKey: flagKey,
            flagID: nil,
            entityID: entityID,
            entityType: "user",
            entityContext: nil,
            enableDebug: true
        )
        let enabled = try await client.isEnabled(
            flagKey: flagKey,
            entityID: entityID,
            entityType: "user",
            entityContext: nil
        )
        print("Flag Key: \(result.flagKey ?? flagKey)")
        print("Flag ID: \(result.flagID ?? 0)")
        print("Status: \(status(of: result))")
        print("isEnabled: \(enabled)")
        if let msg = result.evalDebugLog?.msg, !msg.isEmpty {
            print("Debug: \(msg)")
        }
    } catch {
        print("Evaluation error: \(error.localizedDescription)")
        exit(1)
    }
    print()
}

func main() async {
    let basePath = ProcessInfo.processInfo.environment["FLAGENT_BASE_URL"] ?? "http://localhost:18000/api/v1"
    let enabledKey = ProcessInfo.processInfo.environment["FLAGENT_FLAG_KEY"] ?? "new_checkout_flow"
    let disabledKey = ProcessInfo.processInfo.environment["FLAGENT_DISABLED_FLAG_KEY"] ?? "disabled_flagent_sample"
    let missingKey = ProcessInfo.processInfo.environment["FLAGENT_MISSING_FLAG_KEY"] ?? "missing_flagent_sample_key"

    print(String(repeating: "=", count: 60))
    print("Flagent Swift SDK Sample")
    print(String(repeating: "=", count: 60))
    print("Base URL: \(basePath)")
    print()

    guard #available(macOS 10.15, iOS 13.0, *) else {
        print("FlagentEnhanced requires macOS 10.15 / iOS 13")
        return
    }

    let ingestKey = ProcessInfo.processInfo.environment["FLAGENT_INGEST_KEY"]
        ?? ProcessInfo.processInfo.environment["FLAGENT_API_KEY"]
    let crashBase = basePath
        .replacingOccurrences(of: "/api/v1", with: "")
        .trimmingCharacters(in: CharacterSet(charactersIn: "/"))
    var activeFlagKeys: [String] = []
    let reporter = FlagentCrashReporter(
        baseUrl: crashBase.isEmpty ? "http://localhost:18000" : crashBase,
        apiKey: ingestKey,
        platform: "swift",
        appVersion: "sample",
        activeFlagKeys: { activeFlagKeys }
    )
    reporter.install()

    let client = Flagent.builder()
        .baseURL(basePath)
        .cache(enable: false)
        .build()

    await evaluateAndPrint(
        client: client,
        title: "Enabled flag (expects a variant when seeded)",
        flagKey: enabledKey,
        entityID: "user123"
    )
    await evaluateAndPrint(
        client: client,
        title: "Disabled flag (no crash when variant is missing)",
        flagKey: disabledKey,
        entityID: "user123"
    )
    await evaluateAndPrint(
        client: client,
        title: "Unknown key (no crash)",
        flagKey: missingKey,
        entityID: "user123"
    )

    print("Batch evaluation")
    print(String(repeating: "-", count: 60))
    do {
        let results = try await client.evaluateBatch(
            flagKeys: [enabledKey, missingKey],
            flagIDs: nil,
            entities: [
                EvaluationEntity(entityID: "user1", entityType: "user"),
                EvaluationEntity(entityID: "user2", entityType: "user"),
            ],
            enableDebug: false
        )
        print("Total Results: \(results.count)")
        for (index, result) in results.enumerated() {
            print("Result \(index + 1): \(result.flagKey ?? "?") -> \(status(of: result))")
        }
    } catch {
        print("Batch evaluation error: \(error.localizedDescription)")
        exit(1)
    }

    print()
    print("Crash reporter")
    print(String(repeating: "-", count: 60))
    do {
        let enabled = try await client.isEnabled(
            flagKey: enabledKey,
            entityID: "user123",
            entityType: "user",
            entityContext: nil
        )
        if enabled { activeFlagKeys = [enabledKey] }
    } catch {
        print("Crash flag lookup error: \(error.localizedDescription)")
        exit(1)
    }
    reporter.report(
        message: "swift sample crash",
        stackTrace: "FlagentSwiftSample.main"
    )
    print("Reported sample crash with flags: \(activeFlagKeys)")

    print()
    print("Offline snapshot")
    print(String(repeating: "-", count: 60))
    let offline = Flagent.builder()
        .baseURL(basePath)
        .mode(.offline)
        .build()
    do {
        try await offline.bootstrap()
        let offlineEnabled = try await offline.isEnabled(
            flagKey: enabledKey,
            entityID: "user123",
            entityType: "user",
            entityContext: nil
        )
        print("offline isEnabled: \(offlineEnabled)")
    } catch {
        print("Offline bootstrap error: \(error.localizedDescription)")
        exit(1)
    }

    print()
    print(String(repeating: "=", count: 60))
    print("Sample completed")
    print(String(repeating: "=", count: 60))
}

if #available(macOS 12.0, iOS 15.0, *) {
    Task {
        await main()
        exit(0)
    }
    RunLoop.main.run()
} else {
    let semaphore = DispatchSemaphore(value: 0)
    Task {
        await main()
        semaphore.signal()
    }
    semaphore.wait()
}
