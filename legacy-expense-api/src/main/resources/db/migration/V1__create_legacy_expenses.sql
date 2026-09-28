CREATE TABLE legacy_expenses (
    id BIGSERIAL PRIMARY KEY,
    emp_id VARCHAR(100) NOT NULL,
    cat VARCHAR(50) NOT NULL,
    amt DECIMAL(12,2) NOT NULL,
    currency VARCHAR(10) NOT NULL,
    description TEXT,
    status VARCHAR(30) NOT NULL,
    submitted_at TIMESTAMP WITHOUT TIME ZONE NOT NULL,
    approved_at TIMESTAMP WITHOUT TIME ZONE
);
