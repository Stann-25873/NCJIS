-- =====================================================================
-- NCJIS - V002 : identity (users, roles, user_roles)
-- =====================================================================

CREATE TABLE users (
    id            UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    email         VARCHAR(180) NOT NULL,
    password_hash VARCHAR(120) NOT NULL,
    first_name    VARCHAR(80)  NOT NULL,
    last_name     VARCHAR(80)  NOT NULL,
    phone         VARCHAR(40),
    badge_number  VARCHAR(40),
    enabled       BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at    TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at    TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    CONSTRAINT uk_users_email       UNIQUE (email),
    CONSTRAINT uk_users_badge       UNIQUE (badge_number),
    CONSTRAINT ck_users_email_shape CHECK (email = lower(email) AND position('@' IN email) > 1)
);

COMMENT ON TABLE users IS 'All human actors of the system, regardless of role.';
COMMENT ON COLUMN users.badge_number IS 'Service identifier for law-enforcement / judicial / prison staff. NULL for citizens.';

CREATE INDEX idx_users_last_name ON users (last_name);
CREATE INDEX idx_users_enabled   ON users (enabled);

CREATE TABLE roles (
    id          SMALLINT     PRIMARY KEY,
    code        VARCHAR(40)  NOT NULL,
    name        VARCHAR(80)  NOT NULL,
    description VARCHAR(255),
    CONSTRAINT uk_roles_code UNIQUE (code)
);

COMMENT ON TABLE roles IS 'Fixed catalogue of RBAC roles. Mirrored by the com.ncjis.entity.RoleCode enum.';

CREATE TABLE user_roles (
    user_id UUID     NOT NULL,
    role_id SMALLINT NOT NULL,
    CONSTRAINT pk_user_roles PRIMARY KEY (user_id, role_id),
    CONSTRAINT fk_user_roles_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_user_roles_role FOREIGN KEY (role_id) REFERENCES roles (id) ON DELETE RESTRICT
);

CREATE INDEX idx_user_roles_role ON user_roles (role_id);

-- The role catalogue is reference data, not seed data: it is part of the
-- schema contract and must exist in every environment, including tests.
INSERT INTO roles (id, code, name, description) VALUES
    (1, 'SUPER_ADMIN',    'Super Administrator', 'Unrestricted access to every module and to the audit trail.'),
    (2, 'CITIZEN',        'Citizen',             'Files incident reports and follows up on their own submissions.'),
    (3, 'POLICE_OFFICER', 'Police Officer',      'Triages reports and opens investigations.'),
    (4, 'INVESTIGATOR',   'Investigator',        'Conducts investigations, records evidence and interrogations.'),
    (5, 'JUDGE',          'Judge',               'Presides over judicial cases and issues court decisions.'),
    (6, 'PROSECUTOR',     'Prosecutor',          'Reviews transferred investigations and prosecutes cases.'),
    (7, 'PRISON_ADMIN',   'Prison Administrator','Manages facilities, prisoner intake and releases.'),
    (8, 'PRISON_OFFICER', 'Prison Officer',      'Records prisoner movements and day-to-day custody operations.');
