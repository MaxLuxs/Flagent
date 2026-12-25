# Flagent Swift Debug UI

Debug UI library for Flagent Enhanced SDK using SwiftUI.

## Installation

Version: see root [VERSION](https://github.com/MaxLuxs/Flagent/blob/main/VERSION) or [Releases](https://github.com/MaxLuxs/Flagent/releases).

SPM resolves the root `Package.swift` (release tags are `v0.7.0`):

```swift
dependencies: [
    .package(url: "https://github.com/MaxLuxs/Flagent.git", from: "0.7.0"),
]
```

Then depend on product `FlagentDebugUI`. Local path: `.package(path: "../Flagent")`.

## Usage

**macOS:** A debug panel opens automatically.

```swift
import FlagentDebugUI
import FlagentEnhanced

let manager = FlagentManager()
FlagentDebugUI.show(manager: manager)
```

**iOS:** Present `DebugView(manager:flagsProvider:)` in a sheet from your app:

```swift
import FlagentDebugUI
import FlagentEnhanced

.sheet(isPresented: $showDebug) {
    DebugView(manager: manager)
}
```

With **list of all flags** (e.g. from FlagAPI in FlagentClient). The `.async()` extension (Combine `Publisher` → async/await) is provided by FlagentEnhanced:

```swift
import FlagentDebugUI
import FlagentEnhanced  // provides .async() on AnyPublisher
import FlagentClient    // provides FlagAPI

let flagsProvider: () async throws -> [FlagRow] = {
    let flags = try await FlagAPI.findFlags(limit: 1000).async()
    return flags.map { FlagRow(key: $0.key, id: $0.id, enabled: $0.enabled, variantKeys: $0.variants?.map(\.key) ?? []) }
}

FlagentDebugUI.show(manager: manager, flagsProvider: flagsProvider)
// or on iOS:
DebugView(manager: manager, flagsProvider: flagsProvider)
```

## Features

- **Flags / Evaluate / Cache** tabs
- Flags load from the public eval-cache snapshot when `flagsProvider` is omitted
- Search, On/Off/Overrides filters, A–Z / Z–A, group by tag or key prefix
- Tap a flag to evaluate; Override chips apply and re-evaluate
- Local overrides apply to Evaluate; Refresh and Clear all overrides
- Evaluation form with flag-key suggestions, entity ID/type, enable debug
- Result display with Copy; last evaluations are tappable
- Clear cache and evict expired entries