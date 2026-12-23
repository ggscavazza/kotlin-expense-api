<div align="center">

# `kotlin-expense-api` — Personal Finance REST API + Installable PWA

**Spring Boot 3 + Kotlin REST API with PostgreSQL, Flyway, JWT + Rotating Refresh Tokens, RFC 7807 Problem Details & React PWA**

[![CI](https://img.shields.io/badge/CI-GitHub%20Actions-2088FF?style=flat-square&logo=githubactions&logoColor=white)](./.github/workflows/ci.yml)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.1.10%20(Spring%20Boot%203.4)-7F52FF?style=flat-square&logo=kotlin&logoColor=white)](https://kotlinlang.org/)
[![PWA](https://img.shields.io/badge/Frontend-React%20%2B%20Vite%20PWA-61DAFB?style=flat-square&logo=react&logoColor=black)](./web/)
[![English](https://img.shields.io/badge/Docs-English-blue?style=flat-square)](#english)
[![Português](https://img.shields.io/badge/Docs-Português-green?style=flat-square)](#português)

</div>

---

## <a id="english"></a>🇺🇸 English

### Objective
Project 2 of the **Kotlin Portfolio Track (Junior → Senior)** — proving production-ready **Spring Boot 3 + Kotlin** engineering: relational modeling with **PostgreSQL + Flyway**, stateless **JWT + rotating refresh sessions**, strict multi-tenant **IDOR isolation**, **RFC 7807 `ProblemDetail`** error responses, **Testcontainers** integration testing, and an **installable PWA dashboard**.

### Architecture
```mermaid
flowchart LR
    PWA["React + Vite PWA (:3000)"] --> NGINX["Nginx (/api proxy)"]
    NGINX --> API["Spring Boot 3 + Kotlin (:8080)"]
    API --> SEC["JWT Filter + Rotating Refresh"]
    API --> SVC["Domain Services (@JvmInline IDs)"]
    SVC --> PG["PostgreSQL 16 + Flyway"]
```

### Highlights & Trade-offs
- **Regular Classes for JPA `@Entity` ([ADR-0001](./docs/adr/0001-jpa-entities-not-data-classes.md)):** Avoids broken Hibernate proxy `equals`/`hashCode` and lazy `toString`, while keeping Domain models and DTOs as immutable `data class`es.
- **`@JvmInline value class` IDs:** `UserId`, `AccountId`, `CategoryId`, `TransactionId`, and `MonthlyGoalId` prevent mixing UUIDs at compile time with zero runtime allocation overhead.
- **Short-Lived JWT + Rotating Refresh Tokens ([ADR-0002](./docs/adr/0002-short-lived-jwt-with-rotating-refresh-tokens.md)):** 15-minute access token paired with opaque CSPRNG refresh tokens stored as SHA-256 hashes; reuse revokes the entire session family.
- **Installable PWA (`web/`, [ADR-0003](./docs/adr/0003-spa-pwa-frontend-with-vite-in-web-directory.md)):** Generates `manifest.webmanifest` and Service Worker via `vite-plugin-pwa`, supporting login/refresh, summary dashboard, accounts, filtered/paginated transactions, and monthly goals.
- **Zero `!!` & RFC 7807:** Global `@RestControllerAdvice` with `Ordered.HIGHEST_PRECEDENCE` guarantees standardized `application/problem+json` payloads with field-level `errors`.

### Quick Start & Testing
```bash
# 1. Start full stack (PostgreSQL 16 + Kotlin API + Installable PWA)
docker compose up --build
```
- **PWA Dashboard:** `http://localhost:3000`
- **API & Swagger UI:** `http://localhost:8080/swagger-ui.html`
- **Health Check:** `http://localhost:8080/actuator/health`

```bash
# 2. Run lint, unit tests, Testcontainers integration tests, and build
./gradlew ktlintCheck test build

# 3. Frontend PWA typecheck & production build
cd web && npm install && npm run typecheck && npm run build
```

**Windows PowerShell (if global `JAVA_HOME` is JDK 8):**
```powershell
$env:JAVA_HOME = 'C:\Program Files\Microsoft\jdk-17.0.21.21-hotspot'
$env:GRADLE_OPTS = '-Djavax.net.ssl.trustStoreType=WINDOWS-ROOT'
.\gradlew.bat ktlintCheck test build --no-daemon '-Djavax.net.ssl.trustStoreType=WINDOWS-ROOT'
```

**Manual Smoke Test (API Flow):**
1. Open `http://localhost:3000`, register a new user (seeds 6 default categories automatically).
2. Create an account (`CHECKING` / `BRL`), add an `INCOME` and an `EXPENSE` transaction, set a monthly goal, and verify the Dashboard summary & progress bar update live.
3. Or explore endpoints directly at `http://localhost:8080/swagger-ui.html`.

---

## <a id="português"></a>🇵🇹/🇧🇷 Português

### Objetivo
Projeto 2 da **Trilha de Portfólio Kotlin (Júnior → Sênior)** — demonstrando domínio prático de **Spring Boot 3 + Kotlin**, **PostgreSQL + Flyway**, **JWT com Refresh Token rotativo e detecção de reuso**, isolamento multi-tenant (anti-IDOR), erros **RFC 7807 (`ProblemDetail`)**, testes reais com **Testcontainers** e um **dashboard PWA instalável**.

### Como Subir e Testar
```bash
# 1. Subir PostgreSQL 16 + API Kotlin + PWA instalável
docker compose up --build
```
- **Dashboard PWA:** `http://localhost:3000`
- **API & Swagger UI:** `http://localhost:8080/swagger-ui.html`
- **Health Check:** `http://localhost:8080/actuator/health`

```bash
# 2. Rodar lint, testes unitários, Testcontainers e build completo
./gradlew ktlintCheck test build

# 3. Typecheck e build de produção do frontend PWA
cd web && npm install && npm run typecheck && npm run build
```

**Windows PowerShell (caso o `JAVA_HOME` global seja JDK 8):**
```powershell
$env:JAVA_HOME = 'C:\Program Files\Microsoft\jdk-17.0.21.21-hotspot'
$env:GRADLE_OPTS = '-Djavax.net.ssl.trustStoreType=WINDOWS-ROOT'
.\gradlew.bat ktlintCheck test build --no-daemon '-Djavax.net.ssl.trustStoreType=WINDOWS-ROOT'
```

**Teste Manual Rápido (Fluxo Completo):**
1. Acesse `http://localhost:3000` e crie uma conta (6 categorias padrão são criadas automaticamente).
2. Cadastre uma conta (`CHECKING` / `BRL`), lance uma receita (`INCOME`) e uma despesa (`EXPENSE`), defina uma meta mensal e confira o saldo e a barra de progresso no Dashboard.
3. Para testar a API diretamente, use o Swagger UI em `http://localhost:8080/swagger-ui.html`.

> **Nota:** Para parar e remover os containers, execute `docker compose down` (use `docker compose down -v` para limpar também os dados do PostgreSQL).
