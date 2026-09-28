# Intentional Legacy Characteristics & Technical Debt Catalog

`legacy-expense-api` is a simulated legacy Spring Boot REST API built to serve as a real-world modernization baseline for ModernizeX analysis.

---

## Controlled Technical Debt Patterns

1. **Business Logic in Controllers**:
   - `LegacyExpenseController.java` directly enforces business rules in `/legacy/expenses/{id}/approve` and `/legacy/expenses/{id}/reject`.
   - Direct threshold logic checking `if (amtVal > APPROVAL_THRESHOLD)` inside the controller method.

2. **Hard-coded Business Threshold**:
   - `APPROVAL_THRESHOLD = 1000.00` hardcoded directly in `LegacyExpenseController.java`.

3. **Manual Parameter Validation & Duplicate Validation Checks**:
   - Controller manually parses maps (`payload.get("emp_id")`, `payload.get("amt")`) instead of using Jakarta `@Valid` Bean Validation.
   - Validation for non-zero/positive amount (`amtVal <= 0`) is duplicated in both `POST` and `PUT` controller methods.

4. **Inconsistent Response Payloads & Naming Discrepancies**:
   - Incoming requests expect JSON keys `emp_id`, `cat`, and `amt`, whereas domain entities use `employeeId`, `category`, and `amount`.
   - `GET /legacy/expenses/{id}` returns the raw entity object.
   - `POST /legacy/expenses` returns a custom wrapper `{"status": "SUCCESS", "data": ...}`.
   - `DELETE` and `PUT` return ad-hoc `Map<String, String>` responses.

5. **Inconsistent HTTP Error Handling**:
   - `GET /legacy/expenses/{id}` returns `404 NOT_FOUND` with plain text string `"Expense not found"`.
   - Attempting to approve a rejected expense returns `200 OK` with JSON error payload `{"error": "Rejected expenses cannot be approved"}` instead of proper `400 BAD_REQUEST` / `422 UNPROCESSABLE_ENTITY`.

6. **Multi-Responsibility Service & Embedded Configuration**:
   - `ExpenseService` mixes database persistence with direct stdout audit logging, notification simulation (`notifyManager`), and hardcoded currency conversion exchange rates (`USD_TO_EUR_RATE = 0.92`).

7. **Documentation & Testing Gaps**:
   - No OpenAPI / Swagger documentation annotations provided.
   - Minimal test coverage.
