# Flagent SDK на Android и iOS

Версию в примерах зависимостей см. в корневом [VERSION](https://github.com/MaxLuxs/Flagent/blob/main/VERSION) или [Releases](https://github.com/MaxLuxs/Flagent/releases).

## Решение

- **Android / KMP**: модуль [`sdk/kotlin`](./kotlin/) уже Kotlin Multiplatform (`com.flagent:kotlin-client`). Таргеты: jvm, androidLibrary, iosArm64, iosSimulatorArm64, js, linuxX64, mingwX64, macosArm64. Для приложений используйте [`kotlin-enhanced`](./kotlin-enhanced/) или [`kotlin-openfeature`](./kotlin-openfeature/).
- **iOS**: [`swift-enhanced`](./swift-enhanced/) поверх [`swift`](./swift/).
- **React Native**: [JavaScript SDK](./REACT_NATIVE.md) — `@flagent/client` + `@flagent/enhanced-client`
- **Flutter**: [Dart SDK](./dart/) + [Flutter Enhanced](./flutter-enhanced/)

Базовые клиенты генерируются из одной OpenAPI спецификации.

## Android — enhanced KMP client

### Gradle (build.gradle.kts)

```kotlin
dependencies {
    implementation("com.flagent:kotlin-enhanced:0.1.7")
}
```

`kotlin-enhanced` тянет KMP `kotlin-client`. Сырой generated API (`EvaluationApi` и остальные) оставляйте для низкоуровневых вызовов.

### Использование

Оценка идёт через корутины. `variantKey != null` значит флаг включён; выключенный или неизвестный ключ даёт `variantKey == null` без падения.

```kotlin
import com.flagent.enhanced.entry.Flagent
import kotlinx.coroutines.launch

val client = Flagent.builder()
    .baseUrl("https://api.example.com/api/v1")
    .cache(true)
    .build()

lifecycleScope.launch {
    val result = client.evaluate(
        flagKey = "new_android_ui",
        entityID = "user123",
        entityType = "user"
    )
    val enabled = result.variantKey != null
    // enabled: вариант назначен
    // !enabled && flagID > 0: флаг есть, но выключен или не попал в сегмент
    // !enabled && flagID == 0: ключ не найден
}
```

Образец приложения: [`samples/android`](../samples/android/).

## iOS — Swift enhanced client

Пакеты Swift лежат в подкаталогах репозитория. В корне нет `Package.swift`, поэтому `.package(url: "https://github.com/MaxLuxs/Flagent.git", from: "0.1.7")` SPM не резолвит. Для локальной сборки укажите путь:

```swift
.package(path: "../Flagent/sdk/swift-enhanced")
```

Тег релиза: `v0.1.7` (см. [Releases](https://github.com/MaxLuxs/Flagent/releases)).

### CocoaPods

Podspec лежит в `sdk/swift/FlagentClient.podspec`. `source_files` заданы относительно этой папки.

```ruby
pod 'FlagentClient', :path => 'path/to/Flagent/sdk/swift'
```

Для git-тега укажите podspec из этого каталога, например из чекаута репозитория: `pod 'FlagentClient', :podspec => 'path/to/Flagent/sdk/swift/FlagentClient.podspec'`.

Приложениям лучше брать enhanced SDK.

### Использование

```swift
import FlagentEnhanced

let client = Flagent.builder()
    .baseURL("https://api.example.com/api/v1")
    .build()

Task {
    let result = try await client.evaluate(
        flagKey: "new_checkout_flow",
        flagID: nil,
        entityID: "user123",
        entityType: "user",
        entityContext: nil,
        enableDebug: false
    )
    let enabled = result.variantKey != nil
}
```

Образец: [`samples/swift/app`](../samples/swift/app/).

## Рекомендация

Для приложений используйте enhanced-клиент (Kotlin `Flagent.builder()` / Swift `Flagent.builder()`), не сырой generated API. OpenFeature-подобный слой: `kotlin-openfeature`.
