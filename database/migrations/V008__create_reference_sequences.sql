-- =====================================================================
-- NCJIS - V008 : sequences behind the human-readable reference numbers
-- ---------------------------------------------------------------------
-- Case files are referred to by number in the physical world, so each record
-- carries a short public reference such as RPT-2026-000042. Deriving it from a
-- database sequence keeps it gap-tolerant but strictly unique under concurrency,
-- which a "SELECT COUNT(*) + 1" scheme could never guarantee.
-- =====================================================================

CREATE SEQUENCE report_reference_seq        START WITH 1000 INCREMENT BY 1;
CREATE SEQUENCE investigation_reference_seq START WITH 1000 INCREMENT BY 1;
CREATE SEQUENCE case_reference_seq          START WITH 1000 INCREMENT BY 1;
CREATE SEQUENCE prisoner_reference_seq      START WITH 1000 INCREMENT BY 1;
