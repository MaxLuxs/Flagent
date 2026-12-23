######################################
# Build stage (Debian-based: Gradle's Node.js binary requires glibc, Alpine uses musl)
######################################
FROM eclipse-temurin:25-jdk-noble AS build

WORKDIR /app

# Install dependencies for building (git for Gradle; Node for design-system token generation)
RUN apt-get update && apt-get install -y --no-install-recommends git ca-certificates curl && \
    curl -fsSL https://deb.nodesource.com/setup_20.x | bash - && \
    apt-get install -y --no-install-recommends nodejs && \
    rm -rf /var/lib/apt/lists/*

# Copy Gradle wrapper and build files
COPY gradlew ./
COPY gradlew.bat ./
COPY gradle ./gradle
COPY gradle.properties ./
COPY build.gradle.kts ./
COPY settings.gradle.kts ./
COPY gradle/libs.versions.toml ./gradle/

# Copy source code (backend + frontend + deps for Gradle project structure)
COPY shared ./shared
COPY backend ./backend
COPY frontend ./frontend
COPY design-system ./design-system
COPY ktor-flagent ./ktor-flagent
COPY sdk ./sdk
COPY samples ./samples
COPY gradle-plugins ./gradle-plugins
COPY VERSION ./

# Limit Gradle heap in Docker so multi-platform build does not OOM (runner has ~7GB)
ENV GRADLE_OPTS="-Xmx2048m -XX:MaxMetaspaceSize=512m"

# Build backend and frontend (separate RUNs for clearer CI logs on failure)
WORKDIR /app
RUN chmod +x ./gradlew

RUN ./gradlew :backend:installDist :backend:shadowJar --no-daemon --stacktrace

RUN ./gradlew :frontend:jsBrowserDevelopmentWebpack --no-daemon

######################################
# Patched libexpat. Debian forky still ships 2.11.0, which is vulnerable to
# CVE-2026-137992 until 2.12.0. The fix is upstream PR 1537.
######################################
FROM debian:forky-slim AS expat
RUN apt-get update && apt-get install -y --no-install-recommends ca-certificates curl patch build-essential \
 && rm -rf /var/lib/apt/lists/*
COPY docker/expat-CVE-2026-137992.patch /tmp/expat-CVE-2026-137992.patch
RUN set -eux; \
    curl -fsSL -o /tmp/expat.tar.gz https://github.com/libexpat/libexpat/releases/download/R_2_11_0/expat-2.11.0.tar.gz; \
    echo "b3e3fcbb629e4d357a9cc0af5b146b85959bcf1cefe87e529d2c0a9234be737f  /tmp/expat.tar.gz" | sha256sum -c; \
    tar -C /tmp -xzf /tmp/expat.tar.gz; \
    cd /tmp/expat-2.11.0; \
    patch -p1 < /tmp/expat-CVE-2026-137992.patch; \
    ./configure --prefix=/usr --libdir=/usr/lib/$(uname -m)-linux-gnu --disable-static; \
    make -j"$(nproc)"; \
    make install DESTDIR=/expat

######################################
# Runtime OS: Debian forky packages, uid 65532, no shell.
# Distroless java25-debian13 stays on trixie. Trivy scores that image as
# debian 13 and keeps the unfixed High findings even if newer .so files are copied in.
######################################
FROM debian:forky-slim AS runtime-os
RUN apt-get update && apt-get upgrade -y --no-install-recommends \
 && apt-get install -y --no-install-recommends \
      ca-certificates libuuid1 zlib1g libstdc++6 libgcc-s1 libexpat1 \
      libfreetype6 libfontconfig1 libpng16-16t64 liblcms2-2 \
 && rm -rf /var/lib/apt/lists/* \
 && mkdir -p /home/nonroot /app /data /usr/bin \
 && echo 'nonroot:x:65532:65532:nonroot:/home/nonroot:/usr/sbin/nologin' >> /etc/passwd \
 && echo 'nonroot:x:65532:' >> /etc/group \
 && chown 65532:65532 /home/nonroot /app /data \
 && chmod 775 /data /app
COPY --from=expat /expat/usr/lib/ /usr/lib/
RUN set -eux; \
    ln -sf /opt/java/openjdk/bin/java /usr/bin/java; \
    find / -xdev -perm -4000 -exec chmod a-s {} +; \
    rm -rf /bin/sh /bin/bash /usr/bin/dash /usr/bin/bash /bin/rbash \
           /usr/bin/apt /usr/bin/apt-get /usr/bin/apt-cache /usr/bin/apt-config \
           /usr/bin/dpkg /usr/bin/dpkg-deb /usr/bin/dpkg-query \
           /usr/bin/perl /usr/bin/perl5* \
           /var/cache/apt /var/lib/apt/lists

######################################
FROM eclipse-temurin:25-jre AS jre

######################################
# scratch: Trivy reads Debian forky from os-release. Java stays Temurin 25.
######################################
FROM scratch
COPY --from=runtime-os / /
COPY --from=jre /opt/java/openjdk /opt/java/openjdk

ENV JAVA_HOME=/opt/java/openjdk
ENV PATH="/opt/java/openjdk/bin:/usr/bin"
ENV SSL_CERT_FILE=/etc/ssl/certs/ca-certificates.crt
ENV LANG=C.UTF-8
ENV HOST=0.0.0.0
ENV PORT=18000
ENV FLAGENT_DB_DBDRIVER=sqlite3
ENV FLAGENT_DB_DBCONNECTIONSTR=/data/flagent.sqlite
ENV FLAGENT_STATIC_DIR=/app/static
ENV FLAGENT_JWT_AUTH_ENABLED=true
ENV FLAGENT_EVAL_DEBUG_ENABLED=false

# Copy before WORKDIR: classic docker creates dest /app with this ownership.
COPY --chown=65532:65532 --from=build /app/backend/build/libs/backend-all.jar /app/backend.jar
COPY --from=build /app/frontend/build/kotlin-webpack/js/developmentExecutable /app/static
WORKDIR /app
VOLUME /data

USER 65532
EXPOSE 18000
ENTRYPOINT ["/usr/bin/java", "-jar"]
CMD ["/app/backend.jar"]
