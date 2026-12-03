ALTER TABLE compatibility_results
    ADD COLUMN status VARCHAR(30) NOT NULL DEFAULT 'FAILED';

ALTER TABLE analysis_runs
    ADD COLUMN skipped_files TEXT;
