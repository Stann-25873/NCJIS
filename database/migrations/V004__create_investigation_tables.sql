-- =====================================================================
-- NCJIS - V004 : police investigations and their satellite records
-- ---------------------------------------------------------------------
-- Everything hanging off an investigation (people, evidence, interrogations)
-- is cascade-deleted with it: those rows have no meaning on their own.
-- =====================================================================

CREATE TABLE investigations (
    id                   UUID                 PRIMARY KEY DEFAULT gen_random_uuid(),
    reference            VARCHAR(24)          NOT NULL,
    report_id            UUID                 NOT NULL,
    lead_investigator_id UUID,
    opened_by_id         UUID                 NOT NULL,
    title                VARCHAR(200)         NOT NULL,
    summary              TEXT,
    status               investigation_status NOT NULL DEFAULT 'OPEN',
    opened_at            TIMESTAMPTZ          NOT NULL DEFAULT NOW(),
    closed_at            TIMESTAMPTZ,
    created_at           TIMESTAMPTZ          NOT NULL DEFAULT NOW(),
    updated_at           TIMESTAMPTZ          NOT NULL DEFAULT NOW(),
    CONSTRAINT uk_investigations_reference UNIQUE (reference),
    -- One investigation per report keeps the report -> investigation -> case
    -- chain unambiguous for the transfer workflow.
    CONSTRAINT uk_investigations_report    UNIQUE (report_id),
    CONSTRAINT fk_investigations_report    FOREIGN KEY (report_id)            REFERENCES reports (id) ON DELETE RESTRICT,
    CONSTRAINT fk_investigations_lead      FOREIGN KEY (lead_investigator_id) REFERENCES users (id)   ON DELETE SET NULL,
    CONSTRAINT fk_investigations_opener    FOREIGN KEY (opened_by_id)         REFERENCES users (id)   ON DELETE RESTRICT
);

CREATE INDEX idx_investigations_status ON investigations (status);
CREATE INDEX idx_investigations_lead   ON investigations (lead_investigator_id);
CREATE INDEX idx_investigations_report ON investigations (report_id);

CREATE TABLE investigation_participants (
    id               UUID             PRIMARY KEY DEFAULT gen_random_uuid(),
    investigation_id UUID             NOT NULL,
    user_id          UUID             NOT NULL,
    role             participant_role NOT NULL DEFAULT 'INVESTIGATOR',
    assigned_at      TIMESTAMPTZ      NOT NULL DEFAULT NOW(),
    CONSTRAINT fk_participants_investigation FOREIGN KEY (investigation_id) REFERENCES investigations (id) ON DELETE CASCADE,
    CONSTRAINT fk_participants_user          FOREIGN KEY (user_id)          REFERENCES users (id)          ON DELETE CASCADE
);

-- A given officer appears at most once on a given investigation.
CREATE UNIQUE INDEX uk_participants_inv_user ON investigation_participants (investigation_id, user_id);
CREATE INDEX idx_participants_user ON investigation_participants (user_id);

CREATE TABLE suspects (
    id               UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    investigation_id UUID         NOT NULL,
    first_name       VARCHAR(80)  NOT NULL,
    last_name        VARCHAR(80)  NOT NULL,
    age              INTEGER,
    national_id      VARCHAR(60),
    description      TEXT,
    in_custody       BOOLEAN      NOT NULL DEFAULT FALSE,
    created_at       TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at       TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    CONSTRAINT fk_suspects_investigation FOREIGN KEY (investigation_id) REFERENCES investigations (id) ON DELETE CASCADE,
    CONSTRAINT ck_suspects_age CHECK (age IS NULL OR (age >= 0 AND age <= 130))
);

CREATE INDEX idx_suspects_investigation ON suspects (investigation_id);
CREATE INDEX idx_suspects_last_name     ON suspects (lower(last_name));

CREATE TABLE victims (
    id               UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    investigation_id UUID         NOT NULL,
    first_name       VARCHAR(80)  NOT NULL,
    last_name        VARCHAR(80)  NOT NULL,
    age              INTEGER,
    contact          VARCHAR(180),
    notes            TEXT,
    created_at       TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at       TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    CONSTRAINT fk_victims_investigation FOREIGN KEY (investigation_id) REFERENCES investigations (id) ON DELETE CASCADE,
    CONSTRAINT ck_victims_age CHECK (age IS NULL OR (age >= 0 AND age <= 130))
);

CREATE INDEX idx_victims_investigation ON victims (investigation_id);

CREATE TABLE witnesses (
    id               UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    investigation_id UUID         NOT NULL,
    first_name       VARCHAR(80)  NOT NULL,
    last_name        VARCHAR(80)  NOT NULL,
    age              INTEGER,
    contact          VARCHAR(180),
    statement        TEXT,
    created_at       TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at       TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    CONSTRAINT fk_witnesses_investigation FOREIGN KEY (investigation_id) REFERENCES investigations (id) ON DELETE CASCADE,
    CONSTRAINT ck_witnesses_age CHECK (age IS NULL OR (age >= 0 AND age <= 130))
);

CREATE INDEX idx_witnesses_investigation ON witnesses (investigation_id);

CREATE TABLE evidence (
    id               UUID          PRIMARY KEY DEFAULT gen_random_uuid(),
    investigation_id UUID          NOT NULL,
    collected_by_id  UUID,
    label            VARCHAR(160)  NOT NULL,
    description      TEXT,
    type             evidence_type NOT NULL DEFAULT 'OTHER',
    file_path        VARCHAR(512),
    collected_at     TIMESTAMPTZ   NOT NULL DEFAULT NOW(),
    created_at       TIMESTAMPTZ   NOT NULL DEFAULT NOW(),
    updated_at       TIMESTAMPTZ   NOT NULL DEFAULT NOW(),
    CONSTRAINT fk_evidence_investigation FOREIGN KEY (investigation_id) REFERENCES investigations (id) ON DELETE CASCADE,
    CONSTRAINT fk_evidence_collector     FOREIGN KEY (collected_by_id)  REFERENCES users (id)          ON DELETE SET NULL
);

CREATE INDEX idx_evidence_investigation ON evidence (investigation_id);
CREATE INDEX idx_evidence_type          ON evidence (type);

CREATE TABLE interrogations (
    id               UUID        PRIMARY KEY DEFAULT gen_random_uuid(),
    investigation_id UUID        NOT NULL,
    suspect_id       UUID        NOT NULL,
    interviewer_id   UUID        NOT NULL,
    conducted_at     TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    duration_minutes INTEGER     NOT NULL DEFAULT 0,
    notes            TEXT,
    created_at       TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at       TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT fk_interrogations_investigation FOREIGN KEY (investigation_id) REFERENCES investigations (id) ON DELETE CASCADE,
    CONSTRAINT fk_interrogations_suspect       FOREIGN KEY (suspect_id)       REFERENCES suspects (id)       ON DELETE CASCADE,
    CONSTRAINT fk_interrogations_interviewer   FOREIGN KEY (interviewer_id)   REFERENCES users (id)          ON DELETE RESTRICT,
    CONSTRAINT ck_interrogations_duration CHECK (duration_minutes >= 0 AND duration_minutes <= 1440)
);

CREATE INDEX idx_interrogations_investigation ON interrogations (investigation_id);
CREATE INDEX idx_interrogations_suspect       ON interrogations (suspect_id);
