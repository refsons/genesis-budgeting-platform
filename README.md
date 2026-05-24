# genesis-budgeting-platform

Implementation of the **budgeting-platform** system referenced by `OKR-2026-Q3-001` (GCP cost governance) in atlas-master.

- **System ID:** `budgeting-platform`
- **Registry entry:** `atlas-master/system-registry/budgeting-platform.yaml`
- **Owning OKR:** `OKR-2026-Q3-001` (KR-1: MAU >= 1000, KR-2: monthly GCP spend visibility, etc.)
- **Runtime:** Spring Boot 3.2.5, Java 21
- **Owner agent:** FORGE (builds), SENTINEL (reviews), VULCAN (deploys)

## Status

🟢 **Scaffolded, awaiting first FORGE-built feature.**

The first story scheduled to land here is [GEN-84](https://srefson.atlassian.net/browse/GEN-84) — *MAU tracking: define and instrument Monthly Active User metric*.

## Build

```
./mvnw verify
```

## Run locally

```
./mvnw spring-boot:run
```

The service exposes:
- `http://localhost:8200/actuator/health`
- `http://localhost:8200/actuator/prometheus`

## Constitutional contract

This system is GENESIS-built. Every contribution must satisfy the invariants declared in `atlas-master/system-registry/budgeting-platform.yaml → target_state_architecture`:

- **INV-001** — every state-changing operation emits an `AuditEvent`
- **INV-003** — constructor injection only
- **INV-004** — every commit references a JIRA story
- **STD-004** — `/actuator/prometheus` exposed; OTel spans on public methods

SENTINEL enforces these at PR-review time; VULCAN gates deployment on the same rules.
