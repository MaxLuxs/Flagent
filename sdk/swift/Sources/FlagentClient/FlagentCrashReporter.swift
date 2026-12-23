//
// FlagentCrashReporter.swift
// Firebase Crashlytics-level crash reporting for Flagent.
//

import Foundation

#if os(iOS) || os(macOS) || os(tvOS) || os(watchOS)

/// Crash reporter that sends uncaught exceptions to Flagent backend.
public class FlagentCrashReporter {

    private let baseUrl: String
    private let apiKey: String?
    private let platform: String
    private let appVersion: String?
    private let deviceInfo: String?
    private let activeFlagKeys: () -> [String]
    private static var instance: FlagentCrashReporter?
    private static var previousHandler: (@convention(c) (NSException) -> Void)?

    public init(
        baseUrl: String,
        apiKey: String? = nil,
        platform: String = "ios",
        appVersion: String? = nil,
        deviceInfo: String? = nil,
        activeFlagKeys: @escaping () -> [String] = { [] }
    ) {
        self.baseUrl = baseUrl.replacingOccurrences(of: "/$", with: "", options: .regularExpression)
        self.apiKey = apiKey
        self.platform = platform
        self.appVersion = appVersion
        self.deviceInfo = deviceInfo
        self.activeFlagKeys = activeFlagKeys
    }

    /// Install crash reporter. Call early in app startup (e.g. AppDelegate didFinishLaunching).
    public func install() {
        FlagentCrashReporter.instance = self
        FlagentCrashReporter.previousHandler = NSGetUncaughtExceptionHandler()
        NSSetUncaughtExceptionHandler { exception in
            FlagentCrashReporter.instance?.report(exception: exception)
            FlagentCrashReporter.previousHandler?(exception)
        }
    }

    /// Uninstall and restore previous handler.
    public func uninstall() {
        NSSetUncaughtExceptionHandler(FlagentCrashReporter.previousHandler)
        FlagentCrashReporter.instance = nil
    }

    /// Send a crash report and wait for the POST to finish.
    public func report(message: String, stackTrace: String) {
        var payload: [String: Any] = [
            "stackTrace": stackTrace,
            "message": message,
            "platform": platform,
            "timestamp": Int64(Date().timeIntervalSince1970 * 1000)
        ]
        if let appVersion { payload["appVersion"] = appVersion }
        if let deviceInfo { payload["deviceInfo"] = deviceInfo }
        let keys = activeFlagKeys()
        if !keys.isEmpty { payload["activeFlagKeys"] = keys }
        guard let data = try? JSONSerialization.data(withJSONObject: payload) else { return }
        guard let url = URL(string: "\(baseUrl)/api/v1/crashes") else { return }
        var request = URLRequest(url: url)
        request.httpMethod = "POST"
        request.setValue("application/json", forHTTPHeaderField: "Content-Type")
        if let key = apiKey, !key.isEmpty {
            request.setValue(key, forHTTPHeaderField: "X-API-Key")
            request.setValue(key, forHTTPHeaderField: "X-Flagent-Ingest-Key")
        }
        request.httpBody = data
        let done = DispatchSemaphore(value: 0)
        URLSession.shared.dataTask(with: request) { _, _, _ in
            done.signal()
        }.resume()
        _ = done.wait(timeout: .now() + 5)
    }

    private func report(exception: NSException) {
        let stackTrace = exception.callStackSymbols.joined(separator: "\n")
        let message = exception.reason ?? exception.name.rawValue
        report(message: message, stackTrace: stackTrace)
    }
}

#else

/// Stub for non-Apple platforms.
public class FlagentCrashReporter {
    public init(
        baseUrl: String,
        apiKey: String? = nil,
        platform: String = "unknown",
        appVersion: String? = nil,
        deviceInfo: String? = nil,
        activeFlagKeys: @escaping () -> [String] = { [] }
    ) {}
    public func install() {}
    public func uninstall() {}
    public func report(message: String, stackTrace: String) {}
}

#endif
