# Flagent OpenFeature Provider

Java provider for the official [OpenFeature](https://openfeature.dev/) SDK. It evaluates flags with Flagent `POST /api/v1/evaluation`.

This artifact is not on Maven Central yet. Until it is published, build it from this repository:

```bash
./gradlew :flagent-openfeature:jar
```

```java
import com.flagent.openfeature.FlagentProvider;
import dev.openfeature.sdk.Client;
import dev.openfeature.sdk.ImmutableContext;
import dev.openfeature.sdk.OpenFeatureAPI;

OpenFeatureAPI api = OpenFeatureAPI.getInstance();
api.setProviderAndWait(new FlagentProvider("http://localhost:18000"));
Client client = api.getClient();

boolean enabled = client.getBooleanValue(
    "new_checkout",
    false,
    new ImmutableContext("user-1")
);
```

Boolean evaluation is true when Flagent returns a variant key. String, number, and object values come from `variantAttachment` when present.

The Kotlin module `kotlin-openfeature` provides `FlagentOfficialProvider` for the official OpenFeature Kotlin SDK on the JVM.
