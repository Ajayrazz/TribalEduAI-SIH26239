# TribalEduAI developer commands. Run `make help`.
COMPOSE := docker compose -f infra/docker-compose.yml --env-file .env
# On macOS pick JDK 21 explicitly; elsewhere use the java on PATH / existing JAVA_HOME.
JAVA21   := $(shell /usr/libexec/java_home -v 21 2>/dev/null)
JAVA_ENV := $(if $(JAVA21),JAVA_HOME=$(JAVA21),)

.PHONY: help env up up-scan down logs ps smoke contracts e2e er docs-check reset-demo test test-api test-web test-ai ai-lock

help: ## Show available commands
	@grep -E '^[a-zA-Z_-]+:.*?## ' $(MAKEFILE_LIST) | awk 'BEGIN {FS = ":.*?## "}; {printf "  \033[36m%-12s\033[0m %s\n", $$1, $$2}'

env: ## Create .env from .env.example with random local tokens (never overwrites)
	@test -f .env && echo ".env already exists" || { cp .env.example .env && \
	  sed -i.bak "s/^AI_SERVICE_TOKEN=.*/AI_SERVICE_TOKEN=$$(openssl rand -hex 24)/; s/^API_INTERNAL_TOKEN=.*/API_INTERNAL_TOKEN=$$(openssl rand -hex 24)/; s/^DATABASE_PASSWORD=.*/DATABASE_PASSWORD=$$(openssl rand -hex 16)/; s/^OBJECT_STORAGE_SECRET_KEY=.*/OBJECT_STORAGE_SECRET_KEY=$$(openssl rand -hex 20)/" .env && \
	  rm -f .env.bak && echo "Created .env with random local secrets"; }

up: env ## Build and start the full stack (web :3000, api :8080, ai :8000)
	$(COMPOSE) up -d --build --wait
	@echo "Open http://localhost:3000"

up-scan: env ## Start the stack including ClamAV malware scanning
	$(COMPOSE) --profile scan up -d --build --wait

down: ## Stop the stack (keeps data)
	$(COMPOSE) --profile scan down

logs: ## Follow logs
	$(COMPOSE) logs -f --tail=100

ps: ## Show service status
	$(COMPOSE) ps

smoke: ## End-to-end smoke test against the running stack
	./scripts/smoke-test.sh

contracts: ## Check running APIs against committed OpenAPI contracts (docs/api)
	./scripts/check-contracts.sh

e2e: ## Browser E2E + accessibility tests against the running stack (Playwright)
	cd tests/e2e && npm ci && npx playwright install $${CI:+--with-deps} chromium && npx playwright test

er: ## Regenerate docs/diagrams/er-current.md from the live schema
	python3 scripts/generate-er.py

docs-check: ## Check Markdown links and render all Mermaid diagrams
	python3 scripts/check-links.py && node scripts/check-mermaid.mjs

reset-demo: ## DESTROYS local data volumes and restarts a clean demo stack
	$(COMPOSE) --profile scan down -v
	$(MAKE) up

test: test-api test-web test-ai ## Run all unit/integration tests

test-api: ## Backend tests (needs Docker for Testcontainers)
	cd apps/api && $(JAVA_ENV) ./mvnw -B verify

test-web: ## Frontend lint, typecheck, unit tests
	cd apps/web && npm run lint && npm run typecheck && npm test

test-ai: ## AI service lint + tests in the Python 3.11 container
	docker build --target test -t tribaleduai-ai-test apps/ai-service

ai-lock: ## Re-pin AI service dependencies (pip-compile in python:3.11)
	docker run --rm -v "$$PWD/apps/ai-service":/src -w /src python:3.11.18-slim sh -c "pip install -q pip-tools && pip-compile -q --strip-extras --no-emit-index-url -o requirements.txt requirements.in && pip-compile -q --strip-extras --no-emit-index-url -o requirements-dev.txt requirements-dev.in"
