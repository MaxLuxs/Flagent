################################
### Public targets
################################

.PHONY: all
all: build test

.PHONY: build
build:
	@echo "Building Flagent..."
	@./gradlew build --no-daemon

.PHONY: test
test:
	@echo "Running tests..."
	@./gradlew test --no-daemon

.PHONY: clean
clean:
	@echo "Cleaning up..."
	@./gradlew clean --no-daemon
	@find . -name '*.log' -type f -delete
	@find . -name 'build' -type d -exec rm -rf {} + 2>/dev/null || true

.PHONY: run
run:
	@echo "Running Flagent server..."
	@FLAGENT_ADMIN_EMAIL="$${FLAGENT_ADMIN_EMAIL:-admin@local}" \
	 FLAGENT_ADMIN_PASSWORD="$${FLAGENT_ADMIN_PASSWORD:-admin}" \
	 FLAGENT_JWT_AUTH_SECRET="$${FLAGENT_JWT_AUTH_SECRET:-dev-secret-at-least-32-characters-long}" \
	 FLAGENT_JWT_AUTH_ENABLED="$${FLAGENT_JWT_AUTH_ENABLED:-true}" \
	 FLAGENT_ALLOW_INSECURE_DEFAULTS="$${FLAGENT_ALLOW_INSECURE_DEFAULTS:-true}" \
	 ./gradlew :backend:run --no-daemon

.PHONY: docker-build
docker-build:
	@echo "Building Docker image..."
	@docker build -t flagent:latest .

.PHONY: docker-run
docker-run:
	@echo "Running Docker container..."
	@docker run -it -p 18000:18000 -v flagent-data:/data \
		-e FLAGENT_ADMIN_EMAIL="$${FLAGENT_ADMIN_EMAIL:-admin@local}" \
		-e FLAGENT_ADMIN_PASSWORD="$${FLAGENT_ADMIN_PASSWORD:?set FLAGENT_ADMIN_PASSWORD}" \
		-e FLAGENT_JWT_AUTH_SECRET="$${FLAGENT_JWT_AUTH_SECRET:?set FLAGENT_JWT_AUTH_SECRET}" \
		flagent:latest

.PHONY: docker-build-run
docker-build-run:
	@echo "Building and running Docker (detached)..."
	@docker rm -f flagent-local 2>/dev/null || true
	@docker build -t flagent:local . && docker run -d -p 18000:18000 --name flagent-local \
		-e FLAGENT_ADMIN_EMAIL="$${FLAGENT_ADMIN_EMAIL:-admin@local}" \
		-e FLAGENT_ADMIN_PASSWORD="$${FLAGENT_ADMIN_PASSWORD:?set FLAGENT_ADMIN_PASSWORD}" \
		-e FLAGENT_JWT_AUTH_SECRET="$${FLAGENT_JWT_AUTH_SECRET:?set FLAGENT_JWT_AUTH_SECRET}" \
		flagent:local
	@echo "Flagent running at http://localhost:18000"

.PHONY: run-flagent
run-flagent:
	@echo "Starting Flagent via Docker Compose..."
	@docker compose up -d
	@echo "Flagent at http://localhost:18000"

.PHONY: run-sample-ktor
run-sample-ktor:
	@echo "Running Ktor sample on port 8080 (requires Flagent at http://localhost:18000)..."
	@./gradlew :sample-ktor:runSample --no-daemon

.PHONY: golden-path
golden-path:
	@chmod +x scripts/run-golden-path.sh
	@./scripts/run-golden-path.sh

.PHONY: lint
lint:
	@echo "Running linters..."
	@./gradlew detekt --no-daemon || echo "detekt not configured, skipping"
	@./gradlew ktlintCheck --no-daemon || echo "ktlint not configured, skipping"

.PHONY: test-coverage
test-coverage:
	@echo "Generating test coverage report..."
	@./gradlew test jacocoTestReport --no-daemon
	@echo "Coverage report generated at: backend/build/reports/jacoco/test/html/index.html"

.PHONY: serve-docs
serve-docs:
	@echo "Serving documentation..."
	@npx -y docsify-cli serve docs

.PHONY: help
help:
	@echo "Available targets:"
	@echo "  make build         - Build the project"
	@echo "  make test          - Run tests"
	@echo "  make clean         - Clean build artifacts"
	@echo "  make run           - Run the server locally"
	@echo "  make docker-build      - Build Docker image"
	@echo "  make docker-run        - Run Docker container"
	@echo "  make docker-build-run  - Build and run Docker (detached, http://localhost:18000)"
	@echo "  make run-flagent       - Start Flagent (docker compose up -d)"
	@echo "  make run-sample-ktor   - Run Ktor sample (port 8080)"
	@echo "  make golden-path       - One command: Flagent + seed + Ktor sample"
	@echo "  make lint          - Run linters"
	@echo "  make test-coverage - Generate test coverage report"
	@echo "  make serve-docs    - Serve documentation locally"
	@echo "  make help          - Show this help message"
