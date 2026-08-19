-- =====================================================================
-- NCJIS - V001 : PostgreSQL enumerated types
-- ---------------------------------------------------------------------
-- Every workflow status in the system is modelled as a native PostgreSQL
-- ENUM. This gives the database itself the authority over which values
-- are legal, instead of relying on application-level validation alone.
-- The JPA entities map these with @JdbcTypeCode(SqlTypes.NAMED_ENUM) and
-- an explicit columnDefinition so that Hibernate schema validation and
-- the JDBC binding both agree with the type declared here.
-- =====================================================================

CREATE TYPE report_category AS ENUM (
    'THEFT',
    'ASSAULT',
    'HOMICIDE',
    'FRAUD',
    'CYBERCRIME',
    'DRUG_OFFENSE',
    'TRAFFIC_OFFENSE',
    'VANDALISM',
    'DOMESTIC_VIOLENCE',
    'KIDNAPPING',
    'CORRUPTION',
    'OTHER'
);

CREATE TYPE report_status AS ENUM (
    'SUBMITTED',
    'UNDER_REVIEW',
    'ACCEPTED',
    'REJECTED',
    'IN_INVESTIGATION',
    'CLOSED'
);

CREATE TYPE investigation_status AS ENUM (
    'OPEN',
    'IN_PROGRESS',
    'PENDING_REVIEW',
    'SUSPENDED',
    'TRANSFERRED',
    'CLOSED'
);

CREATE TYPE participant_role AS ENUM (
    'LEAD_INVESTIGATOR',
    'INVESTIGATOR',
    'FORENSIC_ANALYST',
    'SUPPORT_OFFICER',
    'OBSERVER'
);

CREATE TYPE evidence_type AS ENUM (
    'PHYSICAL',
    'DIGITAL',
    'DOCUMENT',
    'PHOTO',
    'VIDEO',
    'AUDIO',
    'BIOLOGICAL',
    'TESTIMONY',
    'OTHER'
);

CREATE TYPE case_status AS ENUM (
    'FILED',
    'UNDER_REVIEW',
    'SCHEDULED',
    'IN_TRIAL',
    'DECIDED',
    'APPEALED',
    'DISMISSED',
    'CLOSED'
);

CREATE TYPE sentence_type AS ENUM (
    'ACQUITTAL',
    'DISMISSAL',
    'FINE',
    'PROBATION',
    'COMMUNITY_SERVICE',
    'SUSPENDED_SENTENCE',
    'IMPRISONMENT',
    'LIFE_IMPRISONMENT'
);

CREATE TYPE hearing_type AS ENUM (
    'ARRAIGNMENT',
    'PRELIMINARY',
    'TRIAL',
    'SENTENCING',
    'APPEAL',
    'MOTION'
);

CREATE TYPE hearing_status AS ENUM (
    'SCHEDULED',
    'HELD',
    'ADJOURNED',
    'CANCELLED'
);

CREATE TYPE prisoner_status AS ENUM (
    'INCARCERATED',
    'ON_PAROLE',
    'TRANSFERRED',
    'RELEASED',
    'DECEASED',
    'ESCAPED'
);

CREATE TYPE movement_type AS ENUM (
    'ADMISSION',
    'TRANSFER',
    'COURT_APPEARANCE',
    'MEDICAL',
    'PAROLE',
    'RELEASE',
    'RETURN'
);

CREATE TYPE notification_type AS ENUM (
    'INFO',
    'ASSIGNMENT',
    'STATUS_CHANGE',
    'DECISION',
    'ALERT'
);
