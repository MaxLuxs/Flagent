import SwiftUI
import FlagentEnhanced
import FlagentClient
import AnyCodable
#if canImport(UIKit)
import UIKit
#endif

// MARK: - Flag row (for flags list)

@available(macOS 10.15, iOS 13.0, *)
public struct FlagRow: Identifiable {
    public let key: String
    public let id: Int64
    public let enabled: Bool
    public let variantKeys: [String]
    public let description: String?
    public let tags: [String]

    public init(
        key: String,
        id: Int64,
        enabled: Bool,
        variantKeys: [String] = [],
        description: String? = nil,
        tags: [String] = []
    ) {
        self.key = key
        self.id = id
        self.enabled = enabled
        self.variantKeys = variantKeys
        self.description = description
        self.tags = tags
    }
}

@available(macOS 10.15, iOS 13.0, *)
public enum FlagentDebugFlags {
    /// Public eval-cache snapshot. Does not require management JWT.
    public static func loadFromSnapshot() async throws -> [FlagRow] {
        let body = try await ExportAPI.getExportEvalCacheJSON().async()
        return parseSnapshot(body)
    }

    static func parseSnapshot(_ json: [String: AnyCodable]) -> [FlagRow] {
        let rawFlags: [Any]
        if let array = json["flags"]?.value as? [Any] {
            rawFlags = array
        } else if let array = json["flags"]?.value as? [AnyCodable] {
            rawFlags = array.map { $0.value }
        } else {
            return []
        }
        return rawFlags.compactMap { item -> FlagRow? in
            let obj: [String: Any]
            if let typed = item as? [String: Any] {
                obj = typed
            } else if let typed = item as? [String: AnyCodable] {
                obj = typed.mapValues { $0.value }
            } else {
                return nil
            }
            guard let key = obj["key"] as? String, !key.isEmpty else { return nil }
            let id = int64(obj["id"]) ?? 0
            let enabled = (obj["enabled"] as? Bool) ?? false
            let variants: [String] = {
                let raw = (obj["variants"] as? [Any]) ?? ((obj["variants"] as? [AnyCodable])?.map { $0.value } ?? [])
                return raw.compactMap { variant -> String? in
                    let dict = (variant as? [String: Any]) ?? (variant as? [String: AnyCodable])?.mapValues { $0.value }
                    return dict?["key"] as? String
                }
            }()
            let tags: [String] = {
                let raw = (obj["tags"] as? [Any]) ?? ((obj["tags"] as? [AnyCodable])?.map { $0.value } ?? [])
                return raw.compactMap { tag -> String? in
                    if let s = tag as? String { return s }
                    let dict = (tag as? [String: Any]) ?? (tag as? [String: AnyCodable])?.mapValues { $0.value }
                    return dict?["value"] as? String
                }
            }()
            return FlagRow(
                key: key,
                id: id,
                enabled: enabled,
                variantKeys: variants,
                description: obj["description"] as? String,
                tags: tags
            )
        }
        .sorted { $0.key < $1.key }
    }

    private static func int64(_ value: Any?) -> Int64? {
        if let n = value as? Int { return Int64(n) }
        if let n = value as? Int64 { return n }
        if let n = value as? Double { return Int64(n) }
        if let s = value as? String { return Int64(s) }
        return nil
    }
}

// MARK: - Entry point

@available(macOS 10.15, iOS 13.0, *)
public struct FlagentDebugUI {
    /// Presents the debug UI. On macOS, opens a new panel; on iOS, the app should present `DebugView(manager:flagsProvider:)` in a sheet.
    public static func show(manager: FlagentManager, flagsProvider: (() async throws -> [FlagRow])? = nil) {
        #if os(macOS)
        let panel = NSPanel(
            contentRect: NSRect(x: 0, y: 0, width: 480, height: 640),
            styleMask: [.titled, .closable, .resizable],
            backing: .buffered,
            defer: false
        )
        panel.title = "Flagent Debug"
        panel.minSize = NSSize(width: 400, height: 400)
        panel.contentViewController = NSHostingController(rootView: DebugView(manager: manager, flagsProvider: flagsProvider))
        panel.center()
        panel.makeKeyAndOrderFront(nil)
        #endif
    }
}

// MARK: - Debug view

@available(macOS 10.15, iOS 13.0, *)
public struct DebugView: View {
    private enum Tab: String, CaseIterable {
        case flags = "Flags"
        case evaluate = "Evaluate"
        case cache = "Cache"
    }

    private enum FlagFilter: String, CaseIterable {
        case all = "All"
        case on = "On"
        case off = "Off"
        case overridden = "Overrides"
    }

    private enum FlagGroup: String, CaseIterable {
        case none = "None"
        case tag = "Tag"
        case prefix = "Prefix"
    }

    private struct ListItem: Identifiable {
        enum Kind {
            case group(String)
            case flag(FlagRow)
        }
        let id: String
        let kind: Kind
    }

    let manager: FlagentManager
    let flagsProvider: (() async throws -> [FlagRow])?

    @State private var tab: Tab = .flags
    @State private var flagFilter: FlagFilter = .all
    @State private var flagGroup: FlagGroup = .none
    @State private var sortAscending = true
    @State private var flagKey: String = ""
    @State private var flagIDText: String = ""
    @State private var entityID: String = "user"
    @State private var entityType: String = "user"
    @State private var enableDebug: Bool = false
    @State private var result: EvalResult?
    @State private var errorMessage: String?
    @State private var isEvaluating: Bool = false
    @State private var cacheClearedMessage: String?
    @State private var lastEvaluations: [EvalResult] = []
    @State private var flagsList: [FlagRow] = []
    @State private var flagsLoading: Bool = false
    @State private var flagsError: String?
    @State private var flagsQuery: String = ""
    @State private var expandedOverrideKey: String?
    @State private var overrides: [String: String] = [:]
    @State private var copiedMessage: String?
    @State private var copiedKey: String?
    private let lastEvalLimit: Int = 10
    private let palette = DebugPalette()
    private let entityDefaultsKey = "flagent.debug.entity"

    public init(manager: FlagentManager, flagsProvider: (() async throws -> [FlagRow])? = nil) {
        self.manager = manager
        self.flagsProvider = flagsProvider
    }

    public var body: some View {
        NavigationView {
            VStack(spacing: 0) {
                tabBar
                Group {
                    switch tab {
                    case .flags: flagsPane
                    case .evaluate: evaluatePane
                    case .cache: cachePane
                    }
                }
                .id(tab)
                .transition(.opacity)
            }
            .background(
                LinearGradient(
                    gradient: Gradient(colors: [palette.panel, palette.background]),
                    startPoint: .top,
                    endPoint: .bottom
                )
                .edgesIgnoringSafeArea(.all)
            )
            #if os(iOS)
            .navigationBarTitle("Debug console", displayMode: .inline)
            .navigationBarItems(trailing: headerActions)
            #endif
        }
        #if os(iOS)
        .navigationViewStyle(StackNavigationViewStyle())
        #endif
        .accentColor(palette.primary)
        .preferredColorScheme(.dark)
        .onAppear {
            restoreEntity()
            loadFlagsIfNeeded()
        }
    }

    private var headerActions: some View {
        HStack(spacing: 12) {
            if !overrides.isEmpty {
                Button("Clear all") { overrides = [:] }
                    .font(.caption.weight(.semibold))
            }
            Button(flagsLoading ? "…" : "Refresh") { loadFlagsIfNeeded() }
                .font(.caption.weight(.semibold))
                .disabled(flagsLoading)
        }
    }

    private var tabBar: some View {
        VStack(spacing: 8) {
            #if os(macOS)
            HStack {
                Text("Debug console")
                    .font(.headline)
                    .foregroundColor(palette.text)
                Spacer()
                headerActions
            }
            #endif
            HStack(spacing: 6) {
                ForEach(Tab.allCases, id: \.self) { item in
                    Button(action: { selectTab(item) }) {
                        Text(item.rawValue)
                            .font(.subheadline.weight(.semibold))
                            .frame(maxWidth: .infinity)
                            .padding(.vertical, 8)
                            .background(tab == item ? palette.primarySoft : Color.clear)
                            .foregroundColor(tab == item ? palette.primary : palette.muted)
                            .overlay(
                                RoundedRectangle(cornerRadius: 8)
                                    .stroke(tab == item ? palette.glow : Color.clear, lineWidth: 1)
                            )
                            .cornerRadius(8)
                    }
                    .accessibility(identifier: "tab-\(item.rawValue.lowercased())")
                }
            }
        }
        .padding(.horizontal, 16)
        .padding(.vertical, 10)
        .background(palette.panel.opacity(0.92))
    }

    // MARK: - Flags

    private var filteredFlags: [FlagRow] {
        let q = flagsQuery.trimmingCharacters(in: .whitespacesAndNewlines).lowercased()
        let rows = flagsList.filter { row in
            let matchesQuery = q.isEmpty
                || row.key.lowercased().contains(q)
                || (row.description?.lowercased().contains(q) ?? false)
                || row.tags.contains { $0.lowercased().contains(q) }
            let matchesFilter: Bool = {
                switch flagFilter {
                case .all: return true
                case .on: return row.enabled
                case .off: return !row.enabled
                case .overridden: return overrides[row.key] != nil
                }
            }()
            return matchesQuery && matchesFilter
        }
        return sortAscending ? rows.sorted { $0.key < $1.key } : rows.sorted { $0.key > $1.key }
    }

    private var groupedItems: [ListItem] {
        let flags = filteredFlags
        switch flagGroup {
        case .none:
            return flags.map { ListItem(id: "flag-\($0.key)", kind: .flag($0)) }
        case .tag:
            let grouped = Dictionary(grouping: flags) { $0.tags.first ?? "" }
            return grouped.keys.sorted { a, b in
                if a.isEmpty { return false }
                if b.isEmpty { return true }
                return a < b
            }.flatMap { tag -> [ListItem] in
                let title = tag.isEmpty ? "No tag" : tag
                let header = ListItem(id: "group-tag-\(title)", kind: .group(title))
                let rows = (grouped[tag] ?? []).map { ListItem(id: "flag-\($0.key)", kind: .flag($0)) }
                return [header] + rows
            }
        case .prefix:
            let grouped = Dictionary(grouping: flags) { row -> String in
                let part = row.key.split(whereSeparator: { $0 == "_" || $0 == "." }).first.map(String.init) ?? ""
                return part.isEmpty ? "other" : part
            }
            return grouped.keys.sorted().flatMap { prefix -> [ListItem] in
                let header = ListItem(id: "group-prefix-\(prefix)", kind: .group(prefix))
                let rows = (grouped[prefix] ?? []).map { ListItem(id: "flag-\($0.key)", kind: .flag($0)) }
                return [header] + rows
            }
        }
    }

    private var flagSuggestions: [FlagRow] {
        let q = flagKey.trimmingCharacters(in: .whitespacesAndNewlines).lowercased()
        if q.isEmpty { return [] }
        if flagsList.contains(where: { $0.key.lowercased() == q }) { return [] }
        return flagsList.filter { $0.key.lowercased().contains(q) }.prefix(8).map { $0 }
    }

    private var flagsPane: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 12) {
                HStack {
                    VStack(alignment: .leading, spacing: 2) {
                        Text("FLAGENT  ·  SDK")
                            .font(.caption.weight(.semibold))
                            .foregroundColor(palette.primary)
                        Text(flagsList.isEmpty ? "Eval cache snapshot" : "\(filteredFlags.count) of \(flagsList.count) flags")
                            .font(.caption)
                            .foregroundColor(palette.faint)
                            .accessibility(identifier: "debug-title")
                    }
                    Spacer()
                    if let r = result {
                        Button(action: { selectTab(.evaluate) }) {
                            Text("\(r.flagKey ?? "flag") → \(r.variantKey ?? "—")")
                                .font(.system(.caption, design: .monospaced).weight(.semibold))
                                .foregroundColor(palette.primary)
                                .padding(.horizontal, 8)
                                .padding(.vertical, 5)
                                .background(palette.primarySoft)
                                .cornerRadius(8)
                                .lineLimit(1)
                        }
                        .transition(.opacity)
                    }
                }
                consoleField("Search by key, description, tag", text: $flagsQuery, identifier: "flags-search")
                ScrollView(.horizontal, showsIndicators: false) {
                    chipRow(FlagFilter.allCases.map(\.rawValue), selected: flagFilter.rawValue) { raw in
                        if let next = FlagFilter(rawValue: raw) { flagFilter = next }
                    }
                }
                ScrollView(.horizontal, showsIndicators: false) {
                    HStack(spacing: 6) {
                        chip("A–Z", selected: sortAscending) { sortAscending = true }
                        chip("Z–A", selected: !sortAscending) { sortAscending = false }
                        ForEach(FlagGroup.allCases, id: \.self) { group in
                            chip(group.rawValue, selected: flagGroup == group) { flagGroup = group }
                        }
                    }
                }
                if flagsLoading && flagsList.isEmpty {
                    LoadingPulse(palette: palette)
                } else if let err = flagsError, flagsList.isEmpty {
                    Text(err).font(.caption).foregroundColor(palette.danger)
                } else if flagsList.isEmpty {
                    Text("No flags. Check the backend URL and that the eval-cache snapshot is reachable.")
                        .font(.caption)
                        .foregroundColor(palette.muted)
                } else if filteredFlags.isEmpty {
                    Text("No flags match this search or filter.")
                        .font(.caption)
                        .foregroundColor(palette.muted)
                } else {
                    card {
                        ForEach(groupedItems) { item in
                            switch item.kind {
                            case .group(let title):
                                Text(title.uppercased())
                                    .font(.caption.weight(.semibold))
                                    .foregroundColor(palette.primary)
                                    .padding(.top, 4)
                            case .flag(let row):
                                flagRow(row)
                                if row.key != lastVisibleFlagKey {
                                    Divider().background(palette.hairline)
                                }
                            }
                        }
                    }
                    .accessibilityElement(children: .contain)
                    .accessibility(identifier: "flags-card")
                }
            }
            .padding(16)
        }
    }

    private var lastVisibleFlagKey: String? {
        groupedItems.reversed().compactMap { item -> String? in
            if case .flag(let row) = item.kind { return row.key }
            return nil
        }.first
    }

    private func flagRow(_ row: FlagRow) -> some View {
        VStack(alignment: .leading, spacing: 8) {
            HStack(alignment: .top, spacing: 10) {
                Circle()
                    .fill(row.enabled ? palette.success : palette.danger)
                    .frame(width: 8, height: 8)
                    .padding(.top, 6)
                Button(action: { evaluateFlag(row.key) }) {
                    VStack(alignment: .leading, spacing: 4) {
                        Text(row.key)
                            .font(.system(.body, design: .monospaced).weight(.medium))
                            .foregroundColor(palette.primary)
                        if let description = row.description, !description.isEmpty {
                            Text(description)
                                .font(.caption)
                                .foregroundColor(palette.muted)
                        }
                        if let variantLabel = variantCaption(row) {
                            Text(variantLabel)
                                .font(.system(.caption, design: .monospaced))
                                .foregroundColor(palette.faint)
                        }
                        if copiedKey == row.key {
                            Text("Copied key")
                                .font(.caption)
                                .foregroundColor(palette.faint)
                        }
                    }
                    .frame(maxWidth: .infinity, alignment: .leading)
                }
                .buttonStyle(PlainButtonStyle())
                .onLongPressGesture { copyFlagKey(row.key) }
                VStack(alignment: .trailing, spacing: 4) {
                    statusPill(
                        overrides[row.key] ?? (row.enabled ? "on" : "off"),
                        override: overrides[row.key] != nil,
                        enabled: row.enabled
                    )
                    HStack(spacing: 8) {
                        Button(overrides[row.key] == nil ? "Override" : "Change") {
                            haptic()
                            withAnimation(.easeInOut(duration: 0.22)) {
                                expandedOverrideKey = expandedOverrideKey == row.key ? nil : row.key
                            }
                        }
                        .accessibility(identifier: "override-\(row.key)")
                        if overrides[row.key] != nil {
                            Button("Clear") {
                                overrides.removeValue(forKey: row.key)
                                if expandedOverrideKey == row.key { expandedOverrideKey = nil }
                            }
                            .accessibility(identifier: "clear-override-\(row.key)")
                        }
                    }
                    .font(.caption.weight(.semibold))
                }
            }
            if expandedOverrideKey == row.key {
                WrapHStack(items: ["disabled"] + row.variantKeys) { option in
                    Button(option) {
                        haptic()
                        withAnimation(.easeInOut(duration: 0.2)) {
                            overrides[row.key] = option
                            expandedOverrideKey = nil
                        }
                        applyOverride(row.key)
                    }
                    .font(.system(.caption, design: .monospaced).weight(.medium))
                    .padding(.horizontal, 10)
                    .padding(.vertical, 6)
                    .background(overrides[row.key] == option ? palette.primarySoft : palette.raised)
                    .foregroundColor(overrides[row.key] == option ? palette.primary : palette.text)
                    .cornerRadius(8)
                    .accessibility(identifier: "override-option-\(option)")
                }
                .transition(.opacity)
            }
        }
        .padding(.vertical, 6)
        .accessibilityElement(children: .contain)
        .accessibility(identifier: "flag-row-\(row.key)")
    }

    // MARK: - Evaluate

    private var evaluatePane: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 12) {
                card {
                    Text("Evaluate")
                        .font(.headline)
                        .foregroundColor(palette.text)
                    labeledField("Flag key", text: $flagKey, identifier: "eval-flag-key")
                    if !flagSuggestions.isEmpty {
                        WrapHStack(items: flagSuggestions.map(\.key)) { key in
                            Button(key) {
                                evaluateFlag(key)
                            }
                            .font(.system(.caption, design: .monospaced))
                            .padding(.horizontal, 8)
                            .padding(.vertical, 5)
                            .background(flagKey == key ? palette.primarySoft : palette.raised)
                            .foregroundColor(flagKey == key ? palette.primary : palette.muted)
                            .cornerRadius(8)
                        }
                    }
                    labeledField("Flag ID (optional)", text: $flagIDText, identifier: "eval-flag-id")
                    Text("ENTITY")
                        .font(.caption.weight(.semibold))
                        .foregroundColor(palette.faint)
                    labeledField("Entity ID", text: $entityID, identifier: "eval-entity-id")
                    labeledField("Entity type", text: $entityType, identifier: "eval-entity-type")
                    Toggle("Enable debug log", isOn: $enableDebug)
                        .foregroundColor(palette.text)
                    Button(action: {
                        haptic()
                        persistEntity()
                        runEvaluate(switchTab: false)
                    }) {
                        Text(isEvaluating ? "Evaluating…" : "Evaluate")
                            .font(.body.weight(.semibold))
                            .frame(maxWidth: .infinity)
                            .padding(.vertical, 12)
                            .background(palette.primary)
                            .foregroundColor(.white)
                            .cornerRadius(10)
                    }
                    .disabled(isEvaluating || (flagKey.isEmpty && flagIDText.isEmpty))
                    .accessibility(identifier: "evaluate-button")
                }
                resultSection
                lastEvaluationsSection
            }
            .padding(16)
        }
    }

    // MARK: - Cache

    private var cachePane: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 12) {
                card {
                    Text("Cache")
                        .font(.headline)
                        .foregroundColor(palette.text)
                    Text("Clears in-memory evaluation results. Overrides stay until you clear them.")
                        .font(.caption)
                        .foregroundColor(palette.muted)
                    HStack(spacing: 12) {
                        cacheButton("Clear cache", identifier: "clear-cache-button") {
                            manager.clearCache()
                            flashCache("Cache cleared")
                        }
                        cacheButton("Evict expired", identifier: "evict-expired-button") {
                            manager.evictExpired()
                            flashCache("Evict expired done")
                        }
                    }
                    if let msg = cacheClearedMessage {
                        Text(msg).foregroundColor(palette.muted).font(.caption)
                    }
                }
                card {
                    Text("Session")
                        .font(.headline)
                        .foregroundColor(palette.text)
                    resultRow("Flags", "\(flagsList.count)")
                    resultRow("Overrides", "\(overrides.count)")
                    resultRow("Evaluations", "\(lastEvaluations.count)")
                    resultRow("Entity", "\(entityType)/\(entityID)")
                    if !overrides.isEmpty {
                        ForEach(overrides.keys.sorted(), id: \.self) { key in
                            resultRow(key, overrides[key])
                        }
                        Button("Clear all overrides") { overrides = [:] }
                            .font(.subheadline.weight(.semibold))
                    }
                }
            }
            .padding(16)
        }
    }

    private func cacheButton(_ title: String, identifier: String, action: @escaping () -> Void) -> some View {
        Button(action: action) {
            Text(title)
                .font(.subheadline.weight(.semibold))
                .padding(.horizontal, 12)
                .padding(.vertical, 8)
                .background(palette.raised)
                .overlay(RoundedRectangle(cornerRadius: 8).stroke(palette.hairline, lineWidth: 1))
                .cornerRadius(8)
        }
        .accessibility(identifier: identifier)
    }

    private func flashCache(_ message: String) {
        cacheClearedMessage = message
        DispatchQueue.main.asyncAfter(deadline: .now() + 2) {
            cacheClearedMessage = nil
        }
    }

    // MARK: - Shared chrome

    private func chipRow(_ labels: [String], selected: String, onSelect: @escaping (String) -> Void) -> some View {
        HStack(spacing: 6) {
            ForEach(labels, id: \.self) { label in
                chip(label, selected: selected == label) { onSelect(label) }
            }
        }
    }

    private func chip(_ title: String, selected: Bool, action: @escaping () -> Void) -> some View {
        Button(action: {
            withAnimation(.easeInOut(duration: 0.18)) { action() }
        }) {
            Text(title)
                .font(.caption.weight(.semibold))
                .padding(.horizontal, 10)
                .padding(.vertical, 6)
                .background(selected ? palette.primarySoft : palette.raised)
                .foregroundColor(selected ? palette.primary : palette.muted)
                .cornerRadius(8)
        }
    }

    private func labeledField(_ title: String, text: Binding<String>, identifier: String) -> some View {
        VStack(alignment: .leading, spacing: 4) {
            Text(title).font(.caption).foregroundColor(palette.muted)
            consoleField(title, text: text, identifier: identifier)
        }
    }

    private func consoleField(_ placeholder: String, text: Binding<String>, identifier: String) -> some View {
        TextField(placeholder, text: text)
            .padding(10)
            .background(palette.raised)
            .overlay(RoundedRectangle(cornerRadius: 10).stroke(palette.hairline, lineWidth: 1))
            .cornerRadius(10)
            .foregroundColor(palette.text)
            #if os(iOS)
            .autocapitalization(.none)
            #endif
            .disableAutocorrection(true)
            .accessibility(identifier: identifier)
    }

    private func variantCaption(_ row: FlagRow) -> String? {
        if row.variantKeys.isEmpty { return "no variants" }
        if row.variantKeys.count == 1 && (row.variantKeys[0] == "on" || row.variantKeys[0] == "off") {
            return nil
        }
        return row.variantKeys.joined(separator: "  ·  ")
    }

    private func statusPill(_ text: String, override: Bool, enabled: Bool) -> some View {
        let bg = override ? palette.primarySoft : (enabled ? palette.successSoft : palette.dangerSoft)
        let fg = override ? palette.primary : (enabled ? palette.success : Color(red: 0.988, green: 0.647, blue: 0.647))
        return Text(text)
            .font(.system(.caption, design: .monospaced).weight(.semibold))
            .padding(.horizontal, 8)
            .padding(.vertical, 3)
            .background(bg)
            .foregroundColor(fg)
            .cornerRadius(999)
    }

    private var resultSection: some View {
        Group {
            if let err = errorMessage {
                Text(err)
                    .foregroundColor(Color(red: 0.996, green: 0.792, blue: 0.792))
                    .font(.subheadline)
                    .padding(12)
                    .frame(maxWidth: .infinity, alignment: .leading)
                    .background(palette.dangerSoft)
                    .cornerRadius(14)
            }
            if let r = result {
                card {
                    HStack {
                        Text("Result")
                            .font(.headline)
                            .foregroundColor(palette.text)
                        Spacer()
                        Button(copiedMessage ?? "Copy") { copyResult(r) }
                            .font(.caption.weight(.semibold))
                    }
                    resultRow("Flag", r.flagKey)
                    resultRow("Variant", r.variantKey)
                    resultRow("Segment", r.segmentID.map { "\($0)" })
                    if let att = r.variantAttachment, !att.isEmpty {
                        resultRow("Attachment", formatAttachment(att))
                    }
                    if enableDebug, let log = r.evalDebugLog {
                        evalDebugLogView(log)
                    }
                }
                .accessibilityElement(children: .contain)
                .accessibility(identifier: "result-card")
                .transition(.opacity)
            }
        }
    }

    private func resultRow(_ label: String, _ value: String?) -> some View {
        HStack {
            Text(label).foregroundColor(palette.muted).lineLimit(1)
            Spacer()
            Text(value ?? "—")
                .font(.system(.subheadline, design: .monospaced).weight(.medium))
                .foregroundColor(palette.text)
                .lineLimit(2)
        }
        .font(.subheadline)
    }

    private func formatAttachment(_ att: [String: AnyCodable]) -> String {
        att.map { "\($0.key): \($0.value)" }.joined(separator: ", ")
    }

    private func evalDebugLogView(_ log: EvalDebugLog) -> some View {
        VStack(alignment: .leading, spacing: 4) {
            if let msg = log.msg {
                Text(msg)
                    .font(.system(.caption, design: .monospaced))
                    .foregroundColor(palette.muted)
            }
            if let segments = log.segmentDebugLogs, !segments.isEmpty {
                ForEach(Array(segments.enumerated()), id: \.offset) { _, s in
                    Text(segmentDebugDescription(s))
                        .font(.system(.caption, design: .monospaced))
                        .foregroundColor(palette.muted)
                }
            }
        }
        .padding(10)
        .frame(maxWidth: .infinity, alignment: .leading)
        .background(palette.code)
        .cornerRadius(8)
    }

    private func segmentDebugDescription(_ s: SegmentDebugLog) -> String {
        let sid = s.segmentID.map { "\($0)" } ?? "?"
        return "Segment \(sid): \(s.msg ?? "")"
    }

    private var lastEvaluationsSection: some View {
        Group {
            if !lastEvaluations.isEmpty {
                card {
                    Text("Last evaluations")
                        .font(.headline)
                        .foregroundColor(palette.text)
                    ForEach(Array(lastEvaluations.enumerated()), id: \.offset) { idx, r in
                        Button(action: {
                            if let key = r.flagKey { evaluateFlag(key) }
                        }) {
                            HStack {
                                Text("\(idx + 1). \(r.flagKey ?? "id=\(r.flagID.map(String.init) ?? "?")")")
                                    .lineLimit(1)
                                Spacer()
                                Text(r.variantKey ?? "—").lineLimit(1)
                            }
                            .font(.system(.caption, design: .monospaced))
                            .foregroundColor(palette.muted)
                        }
                    }
                }
            }
        }
    }

    private func card<Content: View>(@ViewBuilder content: () -> Content) -> some View {
        VStack(alignment: .leading, spacing: 12) {
            content()
        }
        .padding(16)
        .frame(maxWidth: .infinity, alignment: .leading)
        .background(palette.panel)
        .overlay(RoundedRectangle(cornerRadius: 16).stroke(palette.hairline, lineWidth: 1))
        .cornerRadius(16)
        .shadow(color: Color.black.opacity(0.22), radius: 10, x: 0, y: 4)
    }

    private func selectTab(_ next: Tab) {
        haptic()
        withAnimation(.easeInOut(duration: 0.22)) { tab = next }
    }

    private func haptic() {
        #if canImport(UIKit)
        UIImpactFeedbackGenerator(style: .light).impactOccurred()
        #endif
    }

    // MARK: - Actions

    private func loadFlagsIfNeeded() {
        flagsLoading = true
        flagsError = nil
        Task {
            do {
                let rows: [FlagRow]
                if let provider = flagsProvider {
                    rows = try await provider()
                } else {
                    rows = try await FlagentDebugFlags.loadFromSnapshot()
                }
                await MainActor.run {
                    flagsList = rows
                    flagsLoading = false
                }
            } catch {
                await MainActor.run {
                    flagsError = error.localizedDescription
                    flagsLoading = false
                }
            }
        }
    }

    private func evaluateFlag(_ key: String) {
        flagKey = key
        flagIDText = ""
        persistEntity()
        selectTab(.evaluate)
        runEvaluate(switchTab: false)
    }

    private func applyOverride(_ key: String) {
        flagKey = key
        flagIDText = ""
        persistEntity()
        runEvaluate(switchTab: false)
    }

    private func runEvaluate(switchTab: Bool) {
        errorMessage = nil
        result = nil
        isEvaluating = true
        copiedMessage = nil
        if switchTab { tab = .evaluate }
        let key = flagKey.isEmpty ? nil : flagKey
        let fid = Int64(flagIDText.trimmingCharacters(in: .whitespaces))
        let eid = entityID.isEmpty ? nil : entityID
        let etype = entityType.isEmpty ? nil : entityType

        if let k = key, let overrideVariant = overrides[k] {
            let r = EvalResult(flagKey: k, variantKey: overrideVariant)
            result = r
            prependLastEvaluation(r)
            isEvaluating = false
            return
        }

        Task {
            do {
                let r = try await manager.evaluate(
                    flagKey: key,
                    flagID: fid,
                    entityID: eid,
                    entityType: etype,
                    entityContext: nil,
                    enableDebug: enableDebug
                )
                await MainActor.run {
                    result = r
                    prependLastEvaluation(r)
                    isEvaluating = false
                }
            } catch {
                await MainActor.run {
                    errorMessage = error.localizedDescription
                    isEvaluating = false
                }
            }
        }
    }

    private func prependLastEvaluation(_ r: EvalResult) {
        lastEvaluations.insert(r, at: 0)
        if lastEvaluations.count > lastEvalLimit {
            lastEvaluations = Array(lastEvaluations.prefix(lastEvalLimit))
        }
    }

    private func copyResult(_ r: EvalResult) {
        let text = [
            "flag=\(r.flagKey ?? "—")",
            "variant=\(r.variantKey ?? "—")",
            "segment=\(r.segmentID.map(String.init) ?? "—")"
        ].joined(separator: " ")
        copyToPasteboard(text)
        copiedMessage = "Copied"
        DispatchQueue.main.asyncAfter(deadline: .now() + 1.5) {
            copiedMessage = nil
        }
    }

    private func copyFlagKey(_ key: String) {
        copyToPasteboard(key)
        copiedKey = key
        DispatchQueue.main.asyncAfter(deadline: .now() + 1.5) {
            if copiedKey == key { copiedKey = nil }
        }
    }

    private func copyToPasteboard(_ text: String) {
        #if canImport(UIKit)
        UIPasteboard.general.string = text
        #endif
    }

    private func persistEntity() {
        UserDefaults.standard.set(["id": entityID, "type": entityType], forKey: entityDefaultsKey)
    }

    private func restoreEntity() {
        guard let stored = UserDefaults.standard.dictionary(forKey: entityDefaultsKey) as? [String: String] else { return }
        if let id = stored["id"], !id.isEmpty { entityID = id }
        if let type = stored["type"], !type.isEmpty { entityType = type }
    }
}

@available(macOS 10.15, iOS 13.0, *)
private struct LoadingPulse: View {
    let palette: DebugPalette
    @State private var pulse = false

    var body: some View {
        VStack(alignment: .leading, spacing: 8) {
            ForEach(0..<3, id: \.self) { _ in
                RoundedRectangle(cornerRadius: 6)
                    .fill(palette.raised)
                    .frame(height: 12)
            }
            Text("Loading snapshot…")
                .font(.caption)
                .foregroundColor(palette.muted)
        }
        .opacity(pulse ? 1 : 0.4)
        .onAppear {
            withAnimation(Animation.easeInOut(duration: 0.7).repeatForever(autoreverses: true)) {
                pulse = true
            }
        }
    }
}

/// Simple wrapping row for override chips. iOS 13 compatible.
@available(macOS 10.15, iOS 13.0, *)
private struct WrapHStack<Item: Hashable, Content: View>: View {
    let items: [Item]
    let content: (Item) -> Content

    var body: some View {
        VStack(alignment: .leading, spacing: 8) {
            ForEach(chunked(items, size: 3), id: \.self) { row in
                HStack(spacing: 8) {
                    ForEach(row, id: \.self) { item in
                        content(item)
                    }
                    Spacer(minLength: 0)
                }
            }
        }
    }

    private func chunked(_ items: [Item], size: Int) -> [[Item]] {
        stride(from: 0, to: items.count, by: size).map {
            Array(items[$0..<min($0 + size, items.count)])
        }
    }
}

#if os(macOS)
import AppKit
#endif
