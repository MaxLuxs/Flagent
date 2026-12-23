# Air-gapped build

A normal build downloads the Gradle distribution, Maven artifacts, the Node toolchain used by the frontend build, and the base images in `Dockerfile`.

Mirror those inputs before an offline build:

- Gradle wrapper: `gradle/wrapper/gradle-wrapper.properties` points at `services.gradle.org`. Host the same zip and set `distributionUrl` to the mirror. Keep `distributionSha256Sum`.
- Maven and Gradle plugins: point `repositories` at an internal Maven mirror that already contains the versions in `gradle/libs.versions.toml`.
- Node: the Docker build installs Node 20 from NodeSource. An offline image build needs that toolchain already in the build image, or a vendored frontend bundle.
- Runtime image: `debian:forky-slim`, `eclipse-temurin:25-jre`, and `eclipse-temurin:25-jdk-noble` must be pullable from the internal registry.
- Postgres image used by Compose, if the install uses Compose.

The repository does not vendor those artifacts. An air-gapped install uses the published image `ghcr.io/maxluxs/flagent` copied into the internal registry, then runs that image. Building from source offline needs the mirrors above.
