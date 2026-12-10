ALTER TABLE perk_reports
    ADD COLUMN status VARCHAR(20) NOT NULL DEFAULT 'OPEN',
    ADD COLUMN reviewed_by BIGINT,
    ADD COLUMN reviewed_at TIMESTAMP WITH TIME ZONE,
    ADD CONSTRAINT chk_perk_reports_status CHECK (status IN ('OPEN', 'DISMISSED')),
    ADD CONSTRAINT chk_perk_reports_review_time CHECK (
        (status = 'OPEN' AND reviewed_at IS NULL)
        OR (status = 'DISMISSED' AND reviewed_at IS NOT NULL)
    ),
    ADD CONSTRAINT fk_perk_reports_reviewer FOREIGN KEY (reviewed_by)
        REFERENCES users(id) ON DELETE SET NULL;

CREATE INDEX idx_perk_reports_perk_status ON perk_reports(perk_id, status);
