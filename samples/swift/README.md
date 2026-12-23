# Flagent Swift Sample

Console sample that evaluates flags against a local Flagent server with the enhanced Swift client.

## Features

- Configurable `FLAGENT_BASE_URL` (default `http://localhost:18000/api/v1`)
- Enhanced client (`Flagent.builder()`): evaluate, `isEnabled`, batch
- Disabled and unknown keys are reported; the process does not crash
- `FlagentCrashReporter` sends a sample crash with the active flag keys
- Offline mode bootstraps a snapshot and evaluates locally. After a successful bootstrap, a later start without network uses the stored snapshot.

## Requirements

- Swift 5.1+
- Xcode for Apple platforms
- Flagent backend (default: `http://localhost:18000`)

## Setup

```bash
./gradlew :backend:runDev
./scripts/seed-demo-data.sh
```

Optional:

```bash
export FLAGENT_BASE_URL=http://localhost:18000/api/v1
export FLAGENT_FLAG_KEY=new_checkout_flow
export FLAGENT_DISABLED_FLAG_KEY=your_disabled_flag
```

## Build and Run

```bash
cd samples/swift/app
swift build
swift run
```

Enabled seeded flags return a variant. A disabled flag or unknown key returns no variant (`isEnabled` is false). An evaluation HTTP failure exits with status 1. The sample then posts one crash to `/api/v1/crashes`. Set `FLAGENT_INGEST_KEY` when the server requires an ingest key.

## SDK

The executable lives in `samples/swift/app` so SwiftPM identity does not collide with `sdk/swift`. Local packages:

- `../../../sdk/swift` — generated client
- `../../../sdk/swift-enhanced` — evaluation API used by the sample

The repo root has `Package.swift`. Local sample builds still use the subdirectory packages above.

## License

Apache 2.0 - See parent project license
