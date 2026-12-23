# Flagent Kotlin OpenFeature provider

`kotlin-openfeature` ships two clients:

- JVM: `FlagentOfficialProvider` implements the official OpenFeature Kotlin SDK (`dev.openfeature.kotlin-sdk`).
- Other Kotlin Multiplatform targets: `FlagentOpenFeatureProvider` evaluates the same Flagent `/evaluation` API through `:kotlin-client`.

## JVM

```kotlin
import com.flagent.openfeature.FlagentOfficialProvider
import com.flagent.openfeature.FlagentOpenFeatureConfig
import dev.openfeature.kotlin.sdk.ImmutableContext
import dev.openfeature.kotlin.sdk.OpenFeatureAPI

OpenFeatureAPI.setProviderAndWait(
    FlagentOfficialProvider(FlagentOpenFeatureConfig(baseUrl = "http://localhost:18000/api/v1"))
)
OpenFeatureAPI.setEvaluationContextAndWait(ImmutableContext("user-123"))
val enabled = OpenFeatureAPI.getClient().getBooleanValue("new_checkout", false)
```

Boolean evaluation is true when Flagent returns a variant key. String, number, and object values come from `variantAttachment` when present.

The JVM artifacts are built for JDK 25.

## Kotlin Multiplatform

```kotlin
val provider = FlagentOpenFeatureProvider(
    FlagentOpenFeatureConfig(baseUrl = "http://localhost:18000/api/v1")
)
val client = DefaultOpenFeatureClient(provider)
val enabled = client.getBooleanValue(
    key = "new_checkout",
    defaultValue = false,
    context = EvaluationContext(targetingKey = "user-123")
)
```

See `samples/kotlin` for the official provider and `samples/android` for the multiplatform client.
