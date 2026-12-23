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
    implementation("com.flagent:kotlin-enhanced:0.4.1")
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

SPM резолвит корневой `Package.swift`. Тег релиза: `v0.4.1`.

```swift
.package(url: "https://github.com/MaxLuxs/Flagent.git", from: "0.4.1")
```

Продукты: `FlagentClient`, `FlagentEnhanced`, `FlagentDebugUI`. Для локальной сборки можно указать путь:

```swift
.package(path: "../Flagent")
```

Подпакеты в `sdk/swift*` остаются для разработки внутри репо.

### CocoaPods

Корневой `FlagentClient.podspec` ставится с git-тега. Локально:

```ruby
pod 'FlagentClient', :path => 'path/to/Flagent'
```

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

Для приложений используйте enhanced-клиент (Kotlin `Flagent.builder()` / Swift `Flagent.builder()`), не сырой generated API. На JVM официальный OpenFeature provider живёт в `kotlin-openfeature`. Офлайн: после успешного bootstrap следующий запуск без сети берёт сохранённый snapshot. На Android до первого offline bootstrap вызовите `FlagentAndroid.init(context)`.
