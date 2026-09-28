# ModernizeX — AI-Assisted Legacy API Modernization Platform

> **Disclaimer**: This is an independently developed demonstration project. The legacy application is simulated and does not represent any proprietary HCLTech or client system.

---

## 1. Problem Statement

Enterprise organizations frequently maintain legacy REST APIs built over decades. These monolithic applications often suffer from technical debt such as:
- Business logic directly embedded inside Controller classes.
- Hardcoded business thresholds and financial approval rules.
- Untyped `Map<String, Object>` request bindings instead of validated DTOs.
- Inconsistent HTTP status code usage (e.g., returning HTTP 200 OK with error bodies).
- Embedded configuration values (e.g., hardcoded currency conversion rates).
- Absence of API documentation (OpenAPI / Swagger) and automated tests.

Migrating these legacy APIs manually is slow, error-prone, and risky without contract enforcement and compatibility validation.

---

## 2. Product Overview

**ModernizeX** is an AI-assisted platform designed to analyze, extract, and modernize legacy software APIs. It ingests legacy source code (such as the included `legacy-expense-api`), performs static Java AST parsing, extracts business rules, flags technical debt findings, generates a dynamic modernization roadmap, exposes a modernized REST API (`/api/v1/expenses`), and validates semantic compatibility.

---

## 3. Architecture Overview

ModernizeX consists of two clearly separated applications:

1. **`legacy-expense-api`** (Port `8081`): A simulated legacy Employee Expense REST API containing controlled code smells for ModernizeX to analyze.
2. **`modernizex`** (Port `8080`): The core modernization engine orchestrating analysis, extraction, reporting, modern API endpoints, and live compatibility validation.

```
+------------------------------------+           +-----------------------------------------+
|        legacy-expense-api          |           |               modernizex                |
|            (Port 8081)             |           |               (Port 8080)               |
+------------------------------------+           +-----------------------------------------+
| - Expense Entity (emp_id, amt)     |           | - SourceIngestionService (Security)     |
| - LegacyExpenseController          |  <======  | - ContractExtractionService (JavaParser)|
|   (Controlled Technical Debt)      | Live HTTP | - BusinessRuleExtractionService (AST)   |
|                                    | Validation| - RiskAnalysisService (Findings)        |
+------------------------------------+           | - AiAnalysisClient (Optional Fallback)  |
                                                 | - ModernizationReportService (Plan)    |
                                                 | - ModernExpenseController (/api/v1/exp)|
                                                 | - CompatibilityValidationService        |
                                                 +-----------------------------------------+
```

---

## 4. Why the Simulated Legacy Application Exists

The `legacy-expense-api` module exists as a reproducible, functional baseline. It enables ModernizeX to run real static AST code analysis and perform live HTTP semantic compatibility checks against real endpoints without needing access to proprietary enterprise repositories.

Documented smells in `legacy-expense-api/LEGACY_CHARACTERISTICS.md`:
- Hardcoded approval threshold `$1000.00`.
- Controller-bound approval state transitions.
- Duplicate manual validation checks.
- Inconsistent JSON field names (`emp_id`, `cat`, `amt`).

---

## 5. System Flow

The end-to-end modernization lifecycle follows 8 distinct pipeline steps:

```
Legacy Source Files
  │
  ├── 1. Source Ingestion (Security Path Checks & Extension Filtering)
  │
  ├── 2. API Contract Extraction (JavaParser AST Parsing for @RestController, Paths, Methods)
  │
  ├── 3. Business Rule Extraction (AST Detection of Thresholds & State Guards)
  │
  ├── 4. Risk Analysis Findings (Categorization of Architecture, Security, & Validation Debt)
  │
  ├── 5. Optional AI Enrichment (AiAnalysisClient with Offline Fallback Mode)
  │
  ├── 6. Dynamic Modernization Plan Generation (Custom Roadmap based on Findings)
  │
  ├── 7. Modern API Deployment (/api/v1/expenses with Records & Bean Validation)
  │
  └── 8. Semantic Compatibility Validation (Live HTTP Requests between Ports 8081 & 8080)
```

---

## 6. Technology Stack

- **Java**: 21 LTS
- **Framework**: Spring Boot 3.x / 4.x
- **AST Parser**: JavaParser (`javaparser-core 3.26.3`)
- **Database**: PostgreSQL (Primary), H2 (In-memory Test Profile)
- **Database Migrations**: Flyway (`V1__create_projects_table.sql`, `V2__create_analysis_tables.sql`)
- **Security**: Spring Security HTTP Basic RBAC (`ADMIN`, `ANALYST`, `VIEWER`)
- **API Documentation**: Springdoc OpenAPI 3 (Swagger UI)
- **Containerization**: Docker & Docker Compose

---

## 7. Project Structure

```
ModernizeX/
├── legacy-expense-api/                     # Standalone Legacy Application (Port 8081)
│   ├── pom.xml
│   ├── LEGACY_CHARACTERISTICS.md
│   └── src/main/java/com/sandhya/legacy/
│       ├── controller/LegacyExpenseController.java
│       ├── entity/Expense.java
│       └── service/ExpenseService.java
├── pom.xml                                 # Main Platform Build (Port 8080)
├── Dockerfile
├── docker-compose.yml
├── demo.ps1                                 # Automated End-to-End Demo Script
└── src/main/java/com/sandhya/ModernizeX/
    ├── config/SecurityConfig.java           # RBAC Security Setup
    ├── controller/
    │   ├── ProjectController.java           # Project Management API
    │   ├── AnalysisController.java          # Pipeline Analysis REST Endpoints
    │   └── ModernExpenseController.java     # Modernized Expense API (/api/v1/expenses)
    ├── dto/                                 # Java 21 Record DTOs
    ├── entity/                              # JPA Entities
    ├── enums/                               # Domain Enums
    ├── exception/GlobalExceptionHandler.java # Centralized REST Error Handler
    ├── repository/                          # Spring Data Repositories
    └── service/
        ├── SourceIngestionService.java      # Safe Directory Ingestion
        ├── ContractExtractionService.java    # JavaParser AST Endpoint Extractor
        ├── BusinessRuleExtractionService.java# AST Business Rule Extractor
        ├── RiskAnalysisService.java          # Risk Finding Analyzer
        ├── AiAnalysisClient.java             # Provider-Agnostic AI Interface
        ├── DefaultAiAnalysisClient.java      # Offline-capable AI Provider
        ├── ModernizationReportService.java   # Dynamic Roadmap Generator
        ├── CompatibilityValidationService.java# Live HTTP Comparison Engine
        └── AnalysisOrchestrator.java         # Pipeline Coordinator
```

---

## 8. Database Architecture

PostgreSQL tables managed via Flyway:

- `projects`: Platform project registry.
- `analysis_runs`: Execution state (`PENDING`, `RUNNING`, `COMPLETED`, `FAILED`).
- `source_files`: File metadata and non-executable references.
- `api_endpoints`: Extracted REST controller endpoints.
- `business_rules`: Discovered domain logic constraints.
- `findings`: Technical debt findings and severity ratings.
- `modernization_reports`: Dynamic migration roadmaps.
- `compatibility_test_cases` & `compatibility_results`: Semantic HTTP comparison results.
- `modern_expenses`: Schema for the modernized Expense domain.

---

## 9. AI Architecture & Offline Fallback

`AiAnalysisClient` provides a provider-agnostic interface for optional LLM enrichment.

- **Credential Control**: Configured via environment variable `AI_API_KEY`.
- **Offline & Fallback Guarantee**: If `AI_API_KEY` is absent or offline, **deterministic analysis completes 100% cleanly** without errors. The platform logs:
  `AI API Key absent (AI_API_KEY). Proceeding with deterministic business rule extraction mode.`

---

## 10. Security & Role-Based Access Control (RBAC)

Spring Security HTTP Basic authentication with environment-configurable development credentials:

| Role | Environment Variable | Permissions |
| :--- | :--- | :--- |
| `ADMIN` | `APP_ADMIN_PASSWORD` | Full access including `DELETE /api/v1/projects/{id}` |
| `ANALYST` | `APP_ANALYST_PASSWORD` | Create projects, trigger analysis runs, execute compatibility tests |
| `VIEWER` | `APP_VIEWER_PASSWORD` | Read-only access to projects, findings, and reports |

Default local dev passwords (if env vars omitted): `admin_dev_pass`, `analyst_dev_pass`, `viewer_dev_pass`.

---

## 11. Compatibility Validation Engine

`CompatibilityValidationService` makes **real HTTP requests** to:
- Legacy API: `http://localhost:8081/legacy/expenses`
- Modern API: `http://localhost:8080/api/v1/expenses`

It evaluates semantic behavior across test scenarios (valid submission, zero amount validation, approval threshold enforcement) and records HTTP status code and body differences.

---

## 12. Running Locally

### Prerequisites
- JDK 21
- PostgreSQL 14+ running locally (or use H2 fallback)

### Step 1: Start `legacy-expense-api` (Port 8081)
```cmd
cd legacy-expense-api
..\mvnw.cmd spring-boot:run
```

### Step 2: Start `modernizex` (Port 8080)
```cmd
.\mvnw.cmd spring-boot:run
```

### Step 3: Access Swagger UI Documentation
- ModernizeX API Docs: `http://localhost:8080/swagger-ui.html`

---

## 13. Running with Docker Compose

Build and run both applications along with PostgreSQL in containers:

```cmd
docker-compose up --build
```

---

## 14. Automated Demo Workflow Script

Execute the included automated demo script in PowerShell:

```powershell
.\demo.ps1
```

Or run equivalent `curl` requests:

```bash
# 1. Create Project
curl -X POST http://localhost:8080/api/v1/projects \
  -u analyst:analyst_dev_pass \
  -H "Content-Type: application/json" \
  -d '{"name":"Legacy Expenses","sourceType":"JAVA_SPRING","sourceLocation":"c:/Users/Sandhya Sharma/Projects/ModernizeX/legacy-expense-api"}'

# 2. Trigger Analysis
curl -X POST http://localhost:8080/api/v1/projects/1/analyses \
  -u analyst:analyst_dev_pass

# 3. Retrieve Aggregate Report
curl -X GET http://localhost:8080/api/v1/analyses/1/report \
  -u viewer:viewer_dev_pass
```

---

## 15. Example Modernization Report JSON Payload

```json
{
  "project": {
    "id": 1,
    "name": "Legacy Employee Expense API",
    "sourceType": "JAVA_SPRING"
  },
  "analysisRun": {
    "id": 1,
    "status": "COMPLETED"
  },
  "extractedEndpoints": [
    {
      "path": "/legacy/expenses",
      "httpMethod": "POST",
      "controllerClass": "LegacyExpenseController",
      "methodName": "createExpense"
    }
  ],
  "businessRules": [
    {
      "title": "Manager Approval Threshold Constraint",
      "description": "Expenses exceeding $1000.00 require manager approval.",
      "confidence": 0.95
    }
  ],
  "findings": [
    {
      "category": "ARCHITECTURE",
      "severity": "CRITICAL",
      "title": "Business Logic inside Controller",
      "recommendation": "Move domain state transitions into transactional ExpenseService."
    }
  ],
  "modernizationReport": {
    "executiveSummary": "ModernizeX analyzed project 'Legacy Employee Expense API' and discovered 7 endpoints and 4 findings.",
    "migrationPhases": "1. API Contract Standardization\n2. Replace Map payloads with Java records\n3. Decouple Controller Business Logic\n4. Deploy Modernized API Layer (/api/v1/expenses)"
  }
}
```

---

## 16. Automated Testing Suite

Execute unit and integration tests across both modules:

```cmd
# Run ModernizeX main platform tests
.\mvnw.cmd test

# Run legacy-expense-api tests
cd legacy-expense-api && ..\mvnw.cmd test
```

### Test Metrics Summary
- **ModernizeX Main Platform**: 25 Tests (0 Failures, 0 Errors, 0 Skipped).
- **Legacy Expense API**: 1 Test (0 Failures, 0 Errors, 0 Skipped).
- **Total Suite**: 26 Automated Tests Passing 100%.

---

## 17. Known Limitations

- Static AST analysis currently targets Java source code (`.java`). Additional language extractors (e.g. C# / COBOL) will be added in future versions.
- Live HTTP compatibility validation requires both servers to be running on ports 8081 and 8080. If offline, mock fallback status codes are recorded.

---

## 18. Future Improvements

- Add OAuth2 / OpenID Connect identity provider integration for production enterprise deployment.
- Integrate Testcontainers for PostgreSQL integration testing in CI environments.
- Expand AST analysis to extract SQL query contracts from MyBatis / Hibernate XML files.
