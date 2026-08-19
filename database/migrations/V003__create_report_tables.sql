-- =====================================================================
-- NCJIS - V003 : citizen incident reports
-- =====================================================================

CREATE TABLE reports (
    id             UUID            PRIMARY KEY DEFAULT gen_random_uuid(),
    reference      VARCHAR(24)     NOT NULL,
    citizen_id     UUID            NOT NULL,
    category       report_category NOT NULL,
    title          VARCHAR(200)    NOT NULL,
    description    TEXT            NOT NULL,
    location       VARCHAR(255)    NOT NULL,
    date_incident  TIMESTAMPTZ     NOT NULL,
    status         report_status   NOT NULL DEFAULT 'SUBMITTED',
    review_note    TEXT,
    reviewed_by_id UUID,
    created_at     TIMESTAMPTZ     NOT NULL DEFAULT NOW(),
    updated_at     TIMESTAMPTZ     NOT NULL DEFAULT NOW(),
    CONSTRAINT uk_reports_reference   UNIQUE (reference),
    -- A report belongs to the citizen who filed it; deleting the citizen must
    -- not silently erase criminal-justice records, hence RESTRICT.
    CONSTRAINT fk_reports_citizen     FOREIGN KEY (citizen_id)     REFERENCES users (id) ON DELETE RESTRICT,
    CONSTRAINT fk_reports_reviewer    FOREIGN KEY (reviewed_by_id) REFERENCES users (id) ON DELETE SET NULL,
    CONSTRAINT ck_reports_incident_past CHECK (date_incident <= created_at + INTERVAL '1 day')
);

COMMENT ON TABLE reports IS 'Incident reports filed by citizens; the entry point of every case in the system.';
COMMENT ON COLUMN reports.reference IS 'Human-readable public identifier, e.g. RPT-2026-000123.';

CREATE INDEX idx_reports_citizen  ON reports (citizen_id);
CREATE INDEX idx_reports_status   ON reports (status);
CREATE INDEX idx_reports_category ON reports (category);
CREATE INDEX idx_reports_created  ON reports (created_at DESC);
-- Free-text search over title + description is exposed by GET /api/reports/search.
CREATE INDEX idx_reports_title_lower ON reports (lower(title));
