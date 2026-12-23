# Selecting an implementation with `@FeatureFlag`

Mark two classes that implement the same interface:

```kotlin
@FeatureFlag("new_checkout_flow", enabled = true)
class NewCheckout : Checkout

@FeatureFlag("new_checkout_flow", enabled = false)
class LegacyCheckout : Checkout
```

KSP generates `com.flagent.featureflags.FeatureFlagBindings`. Evaluate the flag, then call the generated selector:

```kotlin
val enabled = client.isEnabled(FeatureFlagBindings.NEW_CHECKOUT_FLOW, entityId)
val checkout = FeatureFlagBindings.checkout(enabled)
```

Each annotated class needs a public no-arg constructor. The sample is `samples/kotlin-feature-flags`.
