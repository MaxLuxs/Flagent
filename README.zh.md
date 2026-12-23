<p align="center">
  <a href="README.md">English</a> ·
  <a href="README.ru.md">Русский</a> ·
  <a href="README.zh.md">中文</a>
</p>

# Flagent

自托管的功能开关、灰度发布和 A/B 测试。Kotlin/Ktor API 与 Web UI 在同一个进程里。Apache 2.0。

![Flagent 界面预览](docs/assets/flagent-quickstart.gif)

![开关列表](docs/assets/screenshots/screenshot-flags-list.png)

<p align="center">
  <img src="docs/assets/screenshots/screenshot-dashboard.png" alt="仪表盘" width="49%">
  <img src="docs/assets/screenshots/screenshot-create-flag.png" alt="创建开关" width="49%">
</p>
<p align="center">
  <img src="docs/assets/screenshots/screenshot-experiments.png" alt="实验" width="49%">
  <img src="docs/assets/screenshots/screenshot-debug-console.png" alt="调试台" width="49%">
</p>

## 快速开始

```bash
docker run -d --name flagent -p 18000:18000 \
  -v flagent-data:/data \
  -e FLAGENT_ADMIN_EMAIL="admin@local" \
  -e FLAGENT_ADMIN_PASSWORD="replace-with-a-strong-password" \
  -e FLAGENT_JWT_AUTH_SECRET="replace-with-a-unique-secret-32chars-min" \
  ghcr.io/maxluxs/flagent:v0.4.0
```

打开 http://localhost:18000 ，用 `admin@local` 和你设置的密码登录。镜像会拒绝空密码和密码 `admin`。

计算开关：

```bash
curl -s http://localhost:18000/api/v1/evaluation \
  -H "Content-Type: application/json" \
  -d '{"flagKey":"new_checkout","entityID":"user-1"}'
```

服务启动后的 Kotlin 客户端：

```kotlin
val client = Flagent.builder()
    .baseUrl("http://localhost:18000/api/v1")
    .build()
runBlocking {
    if (client.isEnabled("new_checkout", "user-1")) {
        // 新的结算流程
    }
}
```

JVM 构件目前在 [GitHub Packages](https://github.com/MaxLuxs/Flagent/packages)，读取需要带 `read:packages` 的 GitHub token。尚未发布到 Maven Central。版本以 [最新 release](https://github.com/MaxLuxs/Flagent/releases) 为准。详见 [Kotlin Enhanced](sdk/kotlin-enhanced/README.md)。

## 功能

- 功能开关、紧急关闭、百分比发布、分段和约束
- 多变体实验，确定性分桶
- 管理 UI、调试台，SQLite / PostgreSQL / MySQL
- 自托管 SSO（OAuth/OIDC）、RBAC、审计日志、Smart Rollout、异常告警
- SDK：Kotlin、Java、JavaScript、Swift、Python、Go、Dart

状态：积极开发中。已发布镜像和版本：`v0.4.0`。`main` 可能领先该标签。

## PostgreSQL

```bash
git clone https://github.com/MaxLuxs/Flagent.git
cd Flagent
export POSTGRES_PASSWORD='replace-with-a-db-password'
export FLAGENT_ADMIN_PASSWORD='replace-with-a-strong-password'
export FLAGENT_JWT_AUTH_SECRET='replace-with-a-unique-secret-32chars-min'
docker compose up -d
```

未设置这些变量时 Compose 会失败。见 [docker-compose.yml](docker-compose.yml)。

## SDK

| SDK | 文档 |
|-----|------|
| Kotlin Enhanced | [sdk/kotlin-enhanced](sdk/kotlin-enhanced/README.md) |
| Ktor 插件 | [ktor-flagent](ktor-flagent/README.md) |
| Java / Spring Boot | [sdk/java](sdk/java/README.md) · [sdk/spring-boot-starter](sdk/spring-boot-starter/README.md) |
| JavaScript | [sdk/javascript-enhanced](sdk/javascript-enhanced/README.md) |
| Swift | [sdk/swift-enhanced](sdk/swift-enhanced/README.md) |
| Python | [sdk/python](sdk/python/README.md) |
| Go | [sdk/go-enhanced](sdk/go-enhanced/README.md) |
| Dart / Flutter | [sdk/flutter-enhanced](sdk/flutter-enhanced/README.md) |
| OpenFeature Java provider | [sdk/java-openfeature](sdk/java-openfeature/README.md) |
| Kotlin OpenFeature 风格客户端 | [sdk/kotlin-openfeature](sdk/kotlin-openfeature/README.md)（实验性外观层，不是官方 OpenFeature SDK） |

JS、Python、Dart 包尚未发布到 npm、PyPI、pub.dev。请从本仓库构建，或使用 release 附件。

## 文档

- [Getting Started](docs/guides/getting-started.md)（英文）
- [Configuration](docs/guides/configuration.md)
- [Deployment](docs/guides/deployment.md)
- [Benchmarks](docs/performance/benchmarks.md)
- [网站](https://maxluxs.github.io/Flagent/)

压测目标和复现步骤在 benchmarks 文档中。本 README 不承诺延迟 SLA。

控制台语言：英语、俄语、中文（Settings → Interface language）。中文目录未完成的页面会回退到英语。

## 开发

需要 JDK 25。在仓库根目录：

```bash
export FLAGENT_ADMIN_EMAIL=admin@local
export FLAGENT_ADMIN_PASSWORD=admin
export FLAGENT_JWT_AUTH_SECRET=dev-secret-at-least-32-characters-long
export FLAGENT_JWT_AUTH_ENABLED=true
export FLAGENT_ALLOW_INSECURE_DEFAULTS=true
./gradlew :backend:run
```

`FLAGENT_ALLOW_INSECURE_DEFAULTS` 仅用于本地运行。

## 许可证

[Apache 2.0](LICENSE)
