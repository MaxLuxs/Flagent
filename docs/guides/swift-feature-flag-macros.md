# Swift feature-flag macros

This note records the intended Swift shape. It is not an API, and 0.5.1 does not ship a macro.

## What exists today

Swift apps call `Flagent.builder()` and then `evaluate` or `isEnabled`. The sample in `samples/swift` also installs `FlagentCrashReporter`. Kotlin can mark two classes with `@FeatureFlag` and let KSP generate `FeatureFlagBindings`. Swift has no equivalent selector.

## Intended shape

A later Swift release can add a macro that names the flag and the two implementations. Evaluation stays in the app: the macro should not call the network, and it should not hide `async` evaluation behind a synchronous property.

The generated helper should take the already evaluated boolean and return the matching type. That matches the Kotlin selector: the SDK evaluates, the generated code only picks the implementation.

Constraints that the design has to keep:

- Both implementations share one protocol.
- Each flag key has exactly one enabled type and one disabled type.
- A missing flag or a failed evaluation uses the disabled implementation, unless the caller passes an explicit fallback.
- Offline mode keeps using the last stored snapshot. The macro does not add a second cache.

## Out of scope for this note

No macro target, no `Package.swift` product, and no sample change. Function-level selection and SwiftUI wrappers stay separate from this selector.
