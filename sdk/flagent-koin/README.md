# Flagent Koin Module

Koin DI module for Flagent Kotlin client. Auto-configures `FlagentManagerProvider`.

## Installation

Version: see root [VERSION](https://github.com/MaxLuxs/Flagent/blob/main/VERSION) or [Releases](https://github.com/MaxLuxs/Flagent/releases).

```kotlin
dependencies {
    implementation("com.flagent:flagent-koin:0.2.1")
    implementation("io.insert-koin:koin-android:4.0.0")  // for Android
    implementation("io.insert-koin:koin-androidx-compose:4.0.0")  // for Compose ViewModel
}
```

## Usage

### Android

```kotlin
import com.flagent.koin.flagentManagerProviderModule
import io.ktor.client.engine.android.Android
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.startKoin

class MyApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        startKoin {
            androidContext(this@MyApplication)
            modules(flagentManagerProviderModule(httpClientEngine = Android.create()))
        }
    }
}

// In ViewModel or Composable
class MyViewModel : ViewModel() {
    private val provider: FlagentManagerProvider by inject()
    private val manager = provider.getManager("http://10.0.2.2:18000")
}
```

### JVM / Ktor / Desktop

```kotlin
import com.flagent.koin.flagentManagerProviderModule
import org.koin.core.context.startKoin

startKoin {
    modules(flagentManagerProviderModule())
}

val provider: FlagentManagerProvider by inject()
val manager = provider.getManager("http://localhost:18000")
```

## Configuration

- `httpClientEngine` — pass `Android.create()` for Android; `null` uses the platform default engine
- `defaultConfig` — `FlagentConfig` (cache TTL, etc.)
- `FlagentManagerProvider.getManager(baseUrl)` / `getEvaluationApi(baseUrl)` / `getFlagApi(baseUrl)`
