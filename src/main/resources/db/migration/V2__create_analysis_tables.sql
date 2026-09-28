CREATE TABLE analysis_runs (
    id BIGSERIAL PRIMARY KEY,
    project_id BIGINT NOT NULL REFERENCES projects(id) ON DELETE CASCADE,
    status VARCHAR(50) NOT NULL,
    started_at TIMESTAMP WITHOUT TIME ZONE NOT NULL,
    completed_at TIMESTAMP WITHOUT TIME ZONE,
    error_message TEXT
);

CREATE TABLE source_files (
    id BIGSERIAL PRIMARY KEY,
    analysis_run_id BIGINT NOT NULL REFERENCES analysis_runs(id) ON DELETE CASCADE,
    relative_path VARCHAR(500) NOT NULL,
    file_name VARCHAR(255) NOT NULL,
    language VARCHAR(50) NOT NULL,
    size_bytes BIGINT NOT NULL,
    source_reference VARCHAR(500) NOT NULL
);

CREATE TABLE api_endpoints (
    id BIGSERIAL PRIMARY KEY,
    analysis_run_id BIGINT NOT NULL REFERENCES analysis_runs(id) ON DELETE CASCADE,
    path VARCHAR(500) NOT NULL,
    http_method VARCHAR(20) NOT NULL,
    controller_class VARCHAR(255) NOT NULL,
    method_name VARCHAR(255) NOT NULL,
    request_type VARCHAR(255),
    response_type VARCHAR(255),
    source_reference VARCHAR(500) NOT NULL
);

CREATE TABLE business_rules (
    id BIGSERIAL PRIMARY KEY,
    analysis_run_id BIGINT NOT NULL REFERENCES analysis_runs(id) ON DELETE CASCADE,
    title VARCHAR(255) NOT NULL,
    description TEXT NOT NULL,
    source_reference VARCHAR(500) NOT NULL,
    confidence DOUBLE PRECISION NOT NULL,
    requires_human_review BOOLEAN NOT NULL
);

CREATE TABLE findings (
    id BIGSERIAL PRIMARY KEY,
    analysis_run_id BIGINT NOT NULL REFERENCES analysis_runs(id) ON DELETE CASCADE,
    category VARCHAR(50) NOT NULL,
    severity VARCHAR(30) NOT NULL,
    title VARCHAR(255) NOT NULL,
    description TEXT NOT NULL,
    recommendation TEXT NOT NULL,
    source_reference VARCHAR(500) NOT NULL,
    confidence DOUBLE PRECISION NOT NULL,
    requires_human_review BOOLEAN NOT NULL
);

CREATE TABLE modernization_reports (
    id BIGSERIAL PRIMARY KEY,
    analysis_run_id BIGINT NOT NULL REFERENCES analysis_runs(id) ON DELETE CASCADE,
    executive_summary TEXT NOT NULL,
    current_state TEXT NOT NULL,
    target_state TEXT NOT NULL,
    identified_risks TEXT NOT NULL,
    migration_phases TEXT NOT NULL,
    compatibility_requirements TEXT NOT NULL,
    testing_requirements TEXT NOT NULL,
    human_review_items TEXT NOT NULL,
    created_at TIMESTAMP WITHOUT TIME ZONE NOT NULL
);

CREATE TABLE compatibility_test_cases (
    id BIGSERIAL PRIMARY KEY,
    analysis_run_id BIGINT NOT NULL REFERENCES analysis_runs(id) ON DELETE CASCADE,
    name VARCHAR(255) NOT NULL,
    description TEXT NOT NULL,
    input_json TEXT NOT NULL,
    expected_legacy_status INT NOT NULL,
    expected_modern_status INT NOT NULL,
    expected_outcome TEXT NOT NULL
);

CREATE TABLE compatibility_results (
    id BIGSERIAL PRIMARY KEY,
    test_case_id BIGINT NOT NULL REFERENCES compatibility_test_cases(id) ON DELETE CASCADE,
    analysis_run_id BIGINT NOT NULL REFERENCES analysis_runs(id) ON DELETE CASCADE,
    passed BOOLEAN NOT NULL,
    legacy_status INT NOT NULL,
    modern_status INT NOT NULL,
    differences TEXT,
    executed_at TIMESTAMP WITHOUT TIME ZONE NOT NULL
);

CREATE TABLE modern_expenses (
    id BIGSERIAL PRIMARY KEY,
    employee_id VARCHAR(100) NOT NULL,
    category VARCHAR(50) NOT NULL,
    amount DECIMAL(12,2) NOT NULL,
    currency VARCHAR(10) NOT NULL,
    description TEXT,
    status VARCHAR(30) NOT NULL,
    submitted_at TIMESTAMP WITHOUT TIME ZONE NOT NULL,
    approved_at TIMESTAMP WITHOUT TIME ZONE
);

CREATE INDEX idx_analysis_runs_project ON analysis_runs(project_id);
CREATE INDEX idx_api_endpoints_analysis ON api_endpoints(analysis_run_id);
CREATE INDEX idx_business_rules_analysis ON business_rules(analysis_run_id);
CREATE INDEX idx_findings_analysis ON findings(analysis_run_id);
