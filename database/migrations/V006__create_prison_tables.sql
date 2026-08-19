-- =====================================================================
-- NCJIS - V006 : correctional layer (prisoners, movements)
-- =====================================================================

CREATE TABLE prisoners (
    id             UUID            PRIMARY KEY DEFAULT gen_random_uuid(),
    reference      VARCHAR(24)     NOT NULL,
    case_id        UUID,
    first_name     VARCHAR(80)     NOT NULL,
    last_name      VARCHAR(80)     NOT NULL,
    date_of_birth  DATE,
    sentence_start DATE            NOT NULL,
    sentence_end   DATE,
    facility       VARCHAR(120)    NOT NULL,
    cell           VARCHAR(40),
    status         prisoner_status NOT NULL DEFAULT 'INCARCERATED',
    released_at    TIMESTAMPTZ,
    notes          TEXT,
    created_at     TIMESTAMPTZ     NOT NULL DEFAULT NOW(),
    updated_at     TIMESTAMPTZ     NOT NULL DEFAULT NOW(),
    CONSTRAINT uk_prisoners_reference UNIQUE (reference),
    -- A case may be dismissed on appeal without the custody record disappearing,
    -- so the link is nullable and detached rather than cascaded.
    CONSTRAINT fk_prisoners_case      FOREIGN KEY (case_id) REFERENCES judicial_cases (id) ON DELETE SET NULL,
    CONSTRAINT ck_prisoners_sentence_window CHECK (sentence_end IS NULL OR sentence_end >= sentence_start)
);

CREATE INDEX idx_prisoners_status    ON prisoners (status);
CREATE INDEX idx_prisoners_facility  ON prisoners (facility);
CREATE INDEX idx_prisoners_case      ON prisoners (case_id);
CREATE INDEX idx_prisoners_last_name ON prisoners (lower(last_name));

CREATE TABLE prisoner_movements (
    id            UUID          PRIMARY KEY DEFAULT gen_random_uuid(),
    prisoner_id   UUID          NOT NULL,
    recorded_by_id UUID,
    movement_type movement_type NOT NULL,
    from_facility VARCHAR(120),
    to_facility   VARCHAR(120),
    occurred_at   TIMESTAMPTZ   NOT NULL DEFAULT NOW(),
    notes         TEXT,
    created_at    TIMESTAMPTZ   NOT NULL DEFAULT NOW(),
    CONSTRAINT fk_movements_prisoner FOREIGN KEY (prisoner_id)    REFERENCES prisoners (id) ON DELETE CASCADE,
    CONSTRAINT fk_movements_recorder FOREIGN KEY (recorded_by_id) REFERENCES users (id)     ON DELETE SET NULL
);

CREATE INDEX idx_movements_prisoner ON prisoner_movements (prisoner_id);
CREATE INDEX idx_movements_occurred ON prisoner_movements (occurred_at DESC);
