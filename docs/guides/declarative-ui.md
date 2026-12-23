# Declarative UI

Компоненты `FeatureFlag` и `FlagentProvider` для Compose и React.

## React (`@flagent/debug-ui`)

```tsx
import { FlagentProvider, FeatureFlag } from '@flagent/debug-ui';
import { FlagentManager } from '@flagent/enhanced-client';

const manager = new FlagentManager(config);

<FlagentProvider manager={manager}>
  <FeatureFlag flagKey="new_checkout" fallback={<OldCheckout />}>
    <NewCheckout />
  </FeatureFlag>
</FlagentProvider>
```

### useFlag

```tsx
import { useFlag } from '@flagent/debug-ui';

const { enabled, loading } = useFlag(manager, 'new_feature', 'user123', { tier: 'premium' });
```

## Kotlin Compose (`sdk/kotlin-debug-ui`)

```kotlin
FlagentProvider(manager = manager) {
    FeatureFlag(
        key = "new_checkout",
        fallback = { OldCheckout() }
    ) {
        NewCheckout()
    }
}
```

## `@FeatureFlag` class selector

Compose and React wrappers switch UI. Kotlin services can mark two classes that share an interface:

```kotlin
@FeatureFlag("new_checkout_flow", enabled = true)
class NewCheckout : Checkout

@FeatureFlag("new_checkout_flow", enabled = false)
class LegacyCheckout : Checkout
```

KSP generates `com.flagent.featureflags.FeatureFlagBindings`. The app evaluates the flag, then calls the generated selector. Function annotations, Koin/Dagger bindings, and Spring `@ConditionalOnFlag` are not part of this selector. See [feature-flag-selection.md](feature-flag-selection.md).

## См. также

- [Preview environments](preview-environments.md) — передача `entityContext` в preview
