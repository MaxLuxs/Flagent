# Feature flag implementation sample

KSP reads `@FeatureFlag` and generates `FeatureFlagBindings`. The sample evaluates `new_checkout_flow` and calls the matching `Checkout` implementation.

```bash
./gradlew :backend:runDev
./scripts/seed-demo-data.sh
./gradlew :sample-kotlin-feature-flags:runSample
```
