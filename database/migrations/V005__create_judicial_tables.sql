-- =====================================================================
-- NCJIS - V005 : judicial layer (cases, decisions, hearings)
-- =====================================================================

CREATE TABLE judicial_cases (
    id               UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    reference        VARCHAR(24)  NOT NULL,
    investigation_id UUID         NOT NULL,
    prosecutor_id    UUID,
    judge_id         UUID,
    title            VARCHAR(200) NOT NULL,
    summary          TEXT,
    status           case_status  NOT NULL DEFAULT 'FILED',
    filed_at         TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    closed_at        TIMESTAMPTZ,
    created_at       TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at       TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    CONSTRAINT uk_cases_reference     UNIQUE (reference),
    CONSTRAINT uk_cases_investigation UNIQUE (investigation_id),
    CONSTRAINT fk_cases_investigation FOREIGN KEY (investigation_id) REFERENCES investigations (id) ON DELETE RESTRICT,
    CONSTRAINT fk_cases_prosecutor    FOREIGN KEY (prosecutor_id)    REFERENCES users (id)          ON DELETE SET NULL,
    CONSTRAINT fk_cases_judge         FOREIGN KEY (judge_id)         REFERENCES users (id)          ON DELETE SET NULL
);

COMMENT ON TABLE judicial_cases IS 'A case is created when a police investigation is transferred to the judiciary.';

CREATE INDEX idx_cases_status     ON judicial_cases (status);
CREATE INDEX idx_cases_judge      ON judicial_cases (judge_id);
CREATE INDEX idx_cases_prosecutor ON judicial_cases (prosecutor_id);
CREATE INDEX idx_cases_filed      ON judicial_cases (filed_at DESC);

CREATE TABLE court_decisions (
    id                     UUID          PRIMARY KEY DEFAULT gen_random_uuid(),
    case_id                UUID          NOT NULL,
    judge_id               UUID,
    decision_date          TIMESTAMPTZ   NOT NULL DEFAULT NOW(),
    sentence_type          sentence_type NOT NULL,
    sentence_length_months INTEGER,
    fine_amount            NUMERIC(14,2),
    notes                  TEXT,
    created_at             TIMESTAMPTZ   NOT NULL DEFAULT NOW(),
    updated_at             TIMESTAMPTZ   NOT NULL DEFAULT NOW(),
    CONSTRAINT fk_decisions_case  FOREIGN KEY (case_id)  REFERENCES judicial_cases (id) ON DELETE CASCADE,
    CONSTRAINT fk_decisions_judge FOREIGN KEY (judge_id) REFERENCES users (id)          ON DELETE SET NULL,
    CONSTRAINT ck_decisions_length CHECK (sentence_length_months IS NULL OR sentence_length_months >= 0),
    CONSTRAINT ck_decisions_fine   CHECK (fine_amount IS NULL OR fine_amount >= 0),
    -- A custodial sentence is meaningless without a duration.
    CONSTRAINT ck_decisions_custodial_length CHECK (
        sentence_type <> 'IMPRISONMENT' OR sentence_length_months IS NOT NULL
    )
);

CREATE INDEX idx_decisions_case ON court_decisions (case_id);
CREATE INDEX idx_decisions_date ON court_decisions (decision_date DESC);

CREATE TABLE court_hearings (
    id            UUID           PRIMARY KEY DEFAULT gen_random_uuid(),
    case_id       UUID           NOT NULL,
    judge_id      UUID,
    type          hearing_type   NOT NULL DEFAULT 'TRIAL',
    status        hearing_status NOT NULL DEFAULT 'SCHEDULED',
    scheduled_at  TIMESTAMPTZ    NOT NULL,
    courtroom     VARCHAR(80),
    minutes       TEXT,
    created_at    TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    updated_at    TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    CONSTRAINT fk_hearings_case  FOREIGN KEY (case_id)  REFERENCES judicial_cases (id) ON DELETE CASCADE,
    CONSTRAINT fk_hearings_judge FOREIGN KEY (judge_id) REFERENCES users (id)          ON DELETE SET NULL
);

COMMENT ON TABLE court_hearings IS 'Backing table for the /api/cases/{id}/audiences endpoints.';

CREATE INDEX idx_hearings_case      ON court_hearings (case_id);
CREATE INDEX idx_hearings_scheduled ON court_hearings (scheduled_at);
