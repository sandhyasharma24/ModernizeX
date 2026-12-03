ALTER TABLE projects
    ADD COLUMN source_branch VARCHAR(255);

ALTER TABLE analysis_runs
    ADD COLUMN language_stats TEXT;

ALTER TABLE analysis_runs
    ADD COLUMN analysis_notes TEXT;
