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

## Planned: `@FeatureFlag` for functions and classes

Compose/React wrappers switch UI. The next SDK step is a Kotlin annotation that picks an implementation:

```kotlin
@FeatureFlag("new_checkout", enabled = true)
fun newCheckout() { ... }

@FeatureFlag("new_checkout", enabled = false)
fun oldCheckout() { ... }
```

Same idea for a class, a Koin/Dagger binding, or a Spring `@ConditionalOnFlag`. A compiler/KSP plugin evaluates the flag and wires the matching function or type. This is not shipped yet; Compose `FeatureFlag` remains the supported API.

## См. также

- [Preview environments](preview-environments.md) — передача `entityContext` в preview
