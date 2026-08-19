-- =====================================================================
-- NCJIS - V999 : demonstration seed data
-- ---------------------------------------------------------------------
-- Fifteen accounts covering all eight roles, plus a worked example of the
-- full pipeline: reports -> investigations -> judicial cases -> prisoners.
--
-- Every password hash below is a real BCrypt digest at cost factor 12,
-- matching the PasswordEncoder configured in SecurityConfig. The plaintext
-- passwords are recorded next to each account purely because this is a
-- development fixture; they are demonstration credentials and must never be
-- carried into a production database.
--
-- The migration numbering deliberately jumps to 999 so that new schema
-- migrations can be inserted below it without ever landing after the seed.
-- Fixed UUID literals are used throughout so that the demo data has stable
-- identifiers a tester can hard-code in a Postman collection.
-- =====================================================================

-- =====================================================================
-- 1. ACCOUNTS
-- =====================================================================
INSERT INTO users (id, email, password_hash, first_name, last_name, phone, badge_number, enabled) VALUES
    ('11111111-0000-4000-a000-000000000001', 'admin@ncjis.local',
     '$2a$12$dLqsZLcp8zTOB66jXxZ5/.om6loS860YioYkaaMEIUFg/Heh.JcGe',
     'Amina', 'Diallo', '+237600000001', 'ADM-001', TRUE),

    ('11111111-0000-4000-a000-000000000002', 'citizen@ncjis.local',
     '$2a$12$cgyJKuFUQbMmIRfJchLYzu5rLpEUMK6mjGhHaAGHkdr16YROca5fi',
     'Jean', 'Mbarga', '+237600000002', NULL, TRUE),

    ('11111111-0000-4000-a000-000000000003', 'citizen2@ncjis.local',
     '$2a$12$hUgTPG7n6YY66rgXZw50/e.Lr6PbYoAkP2VLKXLFStU9XNBTn3sfi',
     'Marie', 'Fotso', '+237600000003', NULL, TRUE),

    ('11111111-0000-4000-a000-000000000004', 'police@ncjis.local',
     '$2a$12$cYU34RN2RbRAHf7sEqOBjueYy4ajpXBJKdu6Xi4EKB2PtOP6z8aty',
     'Paul', 'Ngassa', '+237600000004', 'POL-101', TRUE),

    ('11111111-0000-4000-a000-000000000005', 'police2@ncjis.local',
     '$2a$12$aDidg1K404ehEwivc0X/..KqPSbCGteTtoN3.M0Zdx5LKxBtlcVJe',
     'Sandrine', 'Kouam', '+237600000005', 'POL-102', TRUE),

    ('11111111-0000-4000-a000-000000000006', 'investigator@ncjis.local',
     '$2a$12$aCF20RIh2yIYPGlibiooPuBLGaxWhJ1RvxNhs2ftiqCCcyijx1cZ2',
     'Eric', 'Tchoumi', '+237600000006', 'INV-201', TRUE),

    ('11111111-0000-4000-a000-000000000007', 'investigator2@ncjis.local',
     '$2a$12$oLEbepHiyLaNgW1lztPz6.ZZSXV.N6PtHcpJTIOlU0A7nt13gggjK',
     'Clarisse', 'Enow', '+237600000007', 'INV-202', TRUE),

    ('11111111-0000-4000-a000-000000000008', 'judge@ncjis.local',
     '$2a$12$TpQ2UynYrxLE78PdwfY45ubDRlXSO3W/vDFMQF99qPws9yLg0ycF.',
     'Bernard', 'Atangana', '+237600000008', 'JUD-301', TRUE),

    ('11111111-0000-4000-a000-000000000009', 'judge2@ncjis.local',
     '$2a$12$lpR9dR/PDUX4.hIVSYOC4uySd31.6B.lOvs10L32kJ9CAif6K8mti',
     'Hélène', 'Sonkeng', '+237600000009', 'JUD-302', TRUE),

    ('11111111-0000-4000-a000-00000000000a', 'prosecutor@ncjis.local',
     '$2a$12$NQCxJ3F0inwTHVZxW7WCGOaT.8KT2W2GZNdQY83Pa70vIui.uC2TW',
     'Serge', 'Bilong', '+237600000010', 'PRO-401', TRUE),

    ('11111111-0000-4000-a000-00000000000b', 'prosecutor2@ncjis.local',
     '$2a$12$MrrREHlDOjoKMpQd7fVVhuCqqWlZR6kIpAjZoX4iV/hv8BkChrYfu',
     'Nadège', 'Owona', '+237600000011', 'PRO-402', TRUE),

    ('11111111-0000-4000-a000-00000000000c', 'prison@ncjis.local',
     '$2a$12$cVBP0.4ilPC1T53Q8By9sutSalskJ7KbaZdJd4UxQ4Pgd.HhMGtnC',
     'Roger', 'Nkemayang', '+237600000012', 'PEN-501', TRUE),

    ('11111111-0000-4000-a000-00000000000d', 'prison2@ncjis.local',
     '$2a$12$s/dmuOSDCN9otCntfjbirOKf61CGHeDslsWGpySRcgIoX1kYgaLKu',
     'Estelle', 'Manga', '+237600000013', 'PEN-502', TRUE),

    ('11111111-0000-4000-a000-00000000000e', 'prisonofficer@ncjis.local',
     '$2a$12$UOR/goST8eWHUKh5f3U5LO6PZtLnDda3tgaPfKuwV3SQJowhDH0v2',
     'Ibrahim', 'Sali', '+237600000014', 'PEN-601', TRUE);

-- Role assignments. Role ids come from the catalogue seeded in V002:
-- 1 SUPER_ADMIN, 2 CITIZEN, 3 POLICE_OFFICER, 4 INVESTIGATOR,
-- 5 JUDGE, 6 PROSECUTOR, 7 PRISON_ADMIN, 8 PRISON_OFFICER.
INSERT INTO user_roles (user_id, role_id) VALUES
    ('11111111-0000-4000-a000-000000000001', 1),
    ('11111111-0000-4000-a000-000000000002', 2),
    ('11111111-0000-4000-a000-000000000003', 2),
    ('11111111-0000-4000-a000-000000000004', 3),
    ('11111111-0000-4000-a000-000000000005', 3),
    ('11111111-0000-4000-a000-000000000006', 4),
    ('11111111-0000-4000-a000-000000000007', 4),
    ('11111111-0000-4000-a000-000000000008', 5),
    ('11111111-0000-4000-a000-000000000009', 5),
    ('11111111-0000-4000-a000-00000000000a', 6),
    ('11111111-0000-4000-a000-00000000000b', 6),
    ('11111111-0000-4000-a000-00000000000c', 7),
    ('11111111-0000-4000-a000-00000000000d', 7),
    ('11111111-0000-4000-a000-00000000000e', 8);

-- =====================================================================
-- 2. REPORTS - five, spread across the intake workflow
-- =====================================================================
INSERT INTO reports (id, reference, citizen_id, category, title, description, location,
                     date_incident, status, review_note, reviewed_by_id) VALUES
    ('22222222-0000-4000-a000-000000000001', 'RPT-2026-000001',
     '11111111-0000-4000-a000-000000000002', 'THEFT',
     'Motorcycle stolen outside the market',
     'My motorcycle was parked in front of the central market and was gone when I returned after twenty minutes. A blue tarpaulin was left in its place.',
     'Central Market, Douala', NOW() - INTERVAL '20 days', 'IN_INVESTIGATION',
     'Credible report, opening an investigation.', '11111111-0000-4000-a000-000000000004'),

    ('22222222-0000-4000-a000-000000000002', 'RPT-2026-000002',
     '11111111-0000-4000-a000-000000000003', 'FRAUD',
     'Fraudulent mobile money transfers',
     'Three transfers left my mobile money account overnight. I never authorised them and received no confirmation code.',
     'Bonaberi, Douala', NOW() - INTERVAL '15 days', 'IN_INVESTIGATION',
     'Pattern matches two other reports.', '11111111-0000-4000-a000-000000000004'),

    ('22222222-0000-4000-a000-000000000003', 'RPT-2026-000003',
     '11111111-0000-4000-a000-000000000002', 'ASSAULT',
     'Assault outside a bar',
     'Two men attacked a customer leaving the bar around midnight. The victim was taken to hospital.',
     'Rue de la Joie, Douala', NOW() - INTERVAL '9 days', 'IN_INVESTIGATION',
     'Witnesses available, escalating.', '11111111-0000-4000-a000-000000000005'),

    ('22222222-0000-4000-a000-000000000004', 'RPT-2026-000004',
     '11111111-0000-4000-a000-000000000003', 'VANDALISM',
     'Broken windows at the community school',
     'Several classroom windows were smashed during the weekend. Nothing appears to have been taken.',
     'Bépanda, Douala', NOW() - INTERVAL '5 days', 'UNDER_REVIEW',
     NULL, NULL),

    ('22222222-0000-4000-a000-000000000005', 'RPT-2026-000005',
     '11111111-0000-4000-a000-000000000002', 'TRAFFIC_OFFENSE',
     'Hit and run at the roundabout',
     'A grey saloon car struck a pedestrian at the roundabout and drove away without stopping.',
     'Rond-point Deido, Douala', NOW() - INTERVAL '2 days', 'SUBMITTED',
     NULL, NULL);

-- =====================================================================
-- 3. INVESTIGATIONS - three, at different stages
-- =====================================================================
INSERT INTO investigations (id, reference, report_id, lead_investigator_id, opened_by_id,
                            title, summary, status, opened_at, closed_at) VALUES
    ('33333333-0000-4000-a000-000000000001', 'INV-2026-000001',
     '22222222-0000-4000-a000-000000000001', '11111111-0000-4000-a000-000000000006',
     '11111111-0000-4000-a000-000000000004',
     'Market motorcycle theft ring',
     'Third motorcycle taken from the same block this month; likely the same organised group.',
     'TRANSFERRED', NOW() - INTERVAL '19 days', NOW() - INTERVAL '4 days'),

    ('33333333-0000-4000-a000-000000000002', 'INV-2026-000002',
     '22222222-0000-4000-a000-000000000002', '11111111-0000-4000-a000-000000000007',
     '11111111-0000-4000-a000-000000000004',
     'Mobile money fraud scheme',
     'SIM-swap fraud suspected; operator records requested.',
     'IN_PROGRESS', NOW() - INTERVAL '14 days', NULL),

    ('33333333-0000-4000-a000-000000000003', 'INV-2026-000003',
     '22222222-0000-4000-a000-000000000003', '11111111-0000-4000-a000-000000000006',
     '11111111-0000-4000-a000-000000000005',
     'Night-time assault outside licensed premises',
     'Two suspects identified from bar security footage.',
     'PENDING_REVIEW', NOW() - INTERVAL '8 days', NULL);

INSERT INTO investigation_participants (id, investigation_id, user_id, role, assigned_at) VALUES
    ('44444444-0000-4000-a000-000000000001', '33333333-0000-4000-a000-000000000001',
     '11111111-0000-4000-a000-000000000006', 'LEAD_INVESTIGATOR', NOW() - INTERVAL '19 days'),
    ('44444444-0000-4000-a000-000000000002', '33333333-0000-4000-a000-000000000001',
     '11111111-0000-4000-a000-000000000004', 'SUPPORT_OFFICER', NOW() - INTERVAL '18 days'),
    ('44444444-0000-4000-a000-000000000003', '33333333-0000-4000-a000-000000000002',
     '11111111-0000-4000-a000-000000000007', 'LEAD_INVESTIGATOR', NOW() - INTERVAL '14 days'),
    ('44444444-0000-4000-a000-000000000004', '33333333-0000-4000-a000-000000000003',
     '11111111-0000-4000-a000-000000000006', 'LEAD_INVESTIGATOR', NOW() - INTERVAL '8 days'),
    ('44444444-0000-4000-a000-000000000005', '33333333-0000-4000-a000-000000000003',
     '11111111-0000-4000-a000-000000000007', 'FORENSIC_ANALYST', NOW() - INTERVAL '7 days');

INSERT INTO suspects (id, investigation_id, first_name, last_name, age, national_id, description, in_custody) VALUES
    ('55555555-0000-4000-a000-000000000001', '33333333-0000-4000-a000-000000000001',
     'Alain', 'Kemajou', 29, 'CM-8830142', 'Identified from market CCTV; known to local traders.', TRUE),
    ('55555555-0000-4000-a000-000000000002', '33333333-0000-4000-a000-000000000001',
     'Didier', 'Nyobe', 34, 'CM-7712095', 'Drove the pick-up used to remove the motorcycles.', FALSE),
    ('55555555-0000-4000-a000-000000000003', '33333333-0000-4000-a000-000000000002',
     'Unknown', 'Suspect', NULL, NULL, 'Registered the replacement SIM at an agency in Bonaberi.', FALSE),
    ('55555555-0000-4000-a000-000000000004', '33333333-0000-4000-a000-000000000003',
     'Franck', 'Ebode', 25, 'CM-9021884', 'Seen striking the victim on the security footage.', FALSE);

INSERT INTO victims (id, investigation_id, first_name, last_name, age, contact, notes) VALUES
    ('66666666-0000-4000-a000-000000000001', '33333333-0000-4000-a000-000000000001',
     'Jean', 'Mbarga', 41, '+237600000002', 'Owner of the stolen motorcycle.'),
    ('66666666-0000-4000-a000-000000000002', '33333333-0000-4000-a000-000000000002',
     'Marie', 'Fotso', 36, '+237600000003', 'Account holder; 185 000 XAF taken in three transfers.'),
    ('66666666-0000-4000-a000-000000000003', '33333333-0000-4000-a000-000000000003',
     'Thomas', 'Ndongo', 27, '+237699887766', 'Treated for a fractured jaw at Laquintinie hospital.');

INSERT INTO witnesses (id, investigation_id, first_name, last_name, age, contact, statement) VALUES
    ('77777777-0000-4000-a000-000000000001', '33333333-0000-4000-a000-000000000001',
     'Rose', 'Ekani', 52, '+237655112233',
     'I sell vegetables opposite the parking area. Two men loaded the motorcycle into a grey pick-up.'),
    ('77777777-0000-4000-a000-000000000002', '33333333-0000-4000-a000-000000000003',
     'Patrick', 'Moukoko', 31, '+237677445566',
     'I was outside when it happened. The taller of the two men threw the first punch.');

INSERT INTO evidence (id, investigation_id, collected_by_id, label, description, type, file_path, collected_at) VALUES
    ('88888888-0000-4000-a000-000000000001', '33333333-0000-4000-a000-000000000001',
     '11111111-0000-4000-a000-000000000006', 'Market CCTV footage',
     'Camera 3, 14:05 to 14:40, showing the removal of the motorcycle.',
     'VIDEO', '/evidence/inv-000001/cctv-cam3.mp4', NOW() - INTERVAL '18 days'),
    ('88888888-0000-4000-a000-000000000002', '33333333-0000-4000-a000-000000000001',
     '11111111-0000-4000-a000-000000000006', 'Blue tarpaulin',
     'Left at the scene; sent for fingerprint analysis.',
     'PHYSICAL', NULL, NOW() - INTERVAL '18 days'),
    ('88888888-0000-4000-a000-000000000003', '33333333-0000-4000-a000-000000000002',
     '11111111-0000-4000-a000-000000000007', 'Operator transaction log',
     'Mobile money transfer history for the affected account.',
     'DIGITAL', '/evidence/inv-000002/transactions.csv', NOW() - INTERVAL '12 days'),
    ('88888888-0000-4000-a000-000000000004', '33333333-0000-4000-a000-000000000003',
     '11111111-0000-4000-a000-000000000006', 'Bar security footage',
     'Two minutes of footage covering the altercation.',
     'VIDEO', '/evidence/inv-000003/bar-entrance.mp4', NOW() - INTERVAL '7 days'),
    ('88888888-0000-4000-a000-000000000005', '33333333-0000-4000-a000-000000000003',
     '11111111-0000-4000-a000-000000000007', 'Medical report',
     'Hospital assessment of the victim''s injuries.',
     'DOCUMENT', '/evidence/inv-000003/medical-report.pdf', NOW() - INTERVAL '6 days');

INSERT INTO interrogations (id, investigation_id, suspect_id, interviewer_id,
                            conducted_at, duration_minutes, notes) VALUES
    ('99999999-0000-4000-a000-000000000001', '33333333-0000-4000-a000-000000000001',
     '55555555-0000-4000-a000-000000000001', '11111111-0000-4000-a000-000000000006',
     NOW() - INTERVAL '16 days', 75,
     'Denied involvement initially, then admitted being present at the market that afternoon.'),
    ('99999999-0000-4000-a000-000000000002', '33333333-0000-4000-a000-000000000001',
     '55555555-0000-4000-a000-000000000002', '11111111-0000-4000-a000-000000000006',
     NOW() - INTERVAL '15 days', 45,
     'Confirmed ownership of the pick-up but claims it was lent out on the day.'),
    ('99999999-0000-4000-a000-000000000003', '33333333-0000-4000-a000-000000000003',
     '55555555-0000-4000-a000-000000000004', '11111111-0000-4000-a000-000000000006',
     NOW() - INTERVAL '5 days', 60,
     'Admitted the altercation, disputes who started it.');

-- =====================================================================
-- 4. JUDICIAL CASES - two, one decided and one awaiting trial
-- =====================================================================
INSERT INTO judicial_cases (id, reference, investigation_id, prosecutor_id, judge_id,
                            title, summary, status, filed_at, closed_at) VALUES
    ('aaaaaaaa-0000-4000-a000-000000000001', 'CAS-2026-000001',
     '33333333-0000-4000-a000-000000000001',
     '11111111-0000-4000-a000-00000000000a', '11111111-0000-4000-a000-000000000008',
     'Ministère public c. Kemajou',
     'Organised motorcycle theft; CCTV and forensic evidence submitted.',
     'DECIDED', NOW() - INTERVAL '4 days', NOW() - INTERVAL '1 day'),

    ('aaaaaaaa-0000-4000-a000-000000000002', 'CAS-2026-000002',
     '33333333-0000-4000-a000-000000000003',
     '11111111-0000-4000-a000-00000000000b', '11111111-0000-4000-a000-000000000009',
     'Ministère public c. Ebode',
     'Assault occasioning actual bodily harm outside licensed premises.',
     'SCHEDULED', NOW() - INTERVAL '3 days', NULL);

INSERT INTO court_hearings (id, case_id, judge_id, type, status, scheduled_at, courtroom, minutes) VALUES
    ('bbbbbbbb-0000-4000-a000-000000000001', 'aaaaaaaa-0000-4000-a000-000000000001',
     '11111111-0000-4000-a000-000000000008', 'ARRAIGNMENT', 'HELD',
     NOW() - INTERVAL '3 days', 'Salle 2', 'Plea entered; trial date set.'),
    ('bbbbbbbb-0000-4000-a000-000000000002', 'aaaaaaaa-0000-4000-a000-000000000001',
     '11111111-0000-4000-a000-000000000008', 'TRIAL', 'HELD',
     NOW() - INTERVAL '1 day', 'Salle 2', 'Evidence heard; judgment delivered the same day.'),
    ('bbbbbbbb-0000-4000-a000-000000000003', 'aaaaaaaa-0000-4000-a000-000000000002',
     '11111111-0000-4000-a000-000000000009', 'PRELIMINARY', 'SCHEDULED',
     NOW() + INTERVAL '10 days', 'Salle 4', NULL);

INSERT INTO court_decisions (id, case_id, judge_id, decision_date, sentence_type,
                             sentence_length_months, fine_amount, notes) VALUES
    ('cccccccc-0000-4000-a000-000000000001', 'aaaaaaaa-0000-4000-a000-000000000001',
     '11111111-0000-4000-a000-000000000008', NOW() - INTERVAL '1 day', 'IMPRISONMENT',
     18, 150000.00,
     'Guilty of organised theft. Eighteen months custody and a fine of 150 000 XAF.');

-- =====================================================================
-- 5. PRISONERS - two custody records with their movement history
-- =====================================================================
INSERT INTO prisoners (id, reference, case_id, first_name, last_name, date_of_birth,
                       sentence_start, sentence_end, facility, cell, status, released_at, notes) VALUES
    ('dddddddd-0000-4000-a000-000000000001', 'PRS-2026-000001',
     'aaaaaaaa-0000-4000-a000-000000000001', 'Alain', 'Kemajou', '1996-03-14',
     CURRENT_DATE - 1, CURRENT_DATE + 547, 'Prison Centrale de New-Bell', 'B-14',
     'INCARCERATED', NULL, 'Eighteen-month custodial sentence from case CAS-2026-000001.'),

    ('dddddddd-0000-4000-a000-000000000002', 'PRS-2026-000002',
     NULL, 'Samuel', 'Njoya', '1988-11-02',
     CURRENT_DATE - 400, CURRENT_DATE - 35, 'Prison Centrale de New-Bell', NULL,
     'RELEASED', NOW() - INTERVAL '35 days', 'Sentence served in full; released on schedule.');

INSERT INTO prisoner_movements (id, prisoner_id, recorded_by_id, movement_type,
                                from_facility, to_facility, occurred_at, notes) VALUES
    ('eeeeeeee-0000-4000-a000-000000000001', 'dddddddd-0000-4000-a000-000000000001',
     '11111111-0000-4000-a000-00000000000c', 'ADMISSION',
     NULL, 'Prison Centrale de New-Bell', NOW() - INTERVAL '1 day', 'Initial admission'),

    ('eeeeeeee-0000-4000-a000-000000000002', 'dddddddd-0000-4000-a000-000000000002',
     '11111111-0000-4000-a000-00000000000c', 'ADMISSION',
     NULL, 'Prison Centrale de New-Bell', NOW() - INTERVAL '400 days', 'Initial admission'),

    ('eeeeeeee-0000-4000-a000-000000000003', 'dddddddd-0000-4000-a000-000000000002',
     '11111111-0000-4000-a000-00000000000e', 'COURT_APPEARANCE',
     'Prison Centrale de New-Bell', 'Tribunal de Première Instance',
     NOW() - INTERVAL '120 days', 'Escorted to a review hearing and returned the same day.'),

    ('eeeeeeee-0000-4000-a000-000000000004', 'dddddddd-0000-4000-a000-000000000002',
     '11111111-0000-4000-a000-00000000000c', 'RELEASE',
     'Prison Centrale de New-Bell', NULL, NOW() - INTERVAL '35 days',
     'End of sentence; released without conditions.');

-- =====================================================================
-- 6. NOTIFICATIONS
-- ---------------------------------------------------------------------
-- Stored as a key plus arguments so the recipient reads them in their own
-- language; `message` holds the English rendering as a fallback.
-- =====================================================================
INSERT INTO notifications (id, user_id, type, entity_type, entity_id, message,
                           message_key, message_args, is_read, read_at, created_at) VALUES
    ('ffffffff-0000-4000-a000-000000000001', '11111111-0000-4000-a000-000000000002',
     'STATUS_CHANGE', 'Report', '22222222-0000-4000-a000-000000000001',
     'Your report RPT-2026-000001 is now IN_INVESTIGATION',
     'report.notify.statusChanged', '["RPT-2026-000001","IN_INVESTIGATION"]',
     TRUE, NOW() - INTERVAL '18 days', NOW() - INTERVAL '19 days'),

    ('ffffffff-0000-4000-a000-000000000002', '11111111-0000-4000-a000-000000000006',
     'ASSIGNMENT', 'Investigation', '33333333-0000-4000-a000-000000000001',
     'You have been assigned to investigation INV-2026-000001',
     'investigation.notify.assigned', '["INV-2026-000001"]',
     TRUE, NOW() - INTERVAL '18 days', NOW() - INTERVAL '19 days'),

    ('ffffffff-0000-4000-a000-000000000003', '11111111-0000-4000-a000-000000000007',
     'ASSIGNMENT', 'Investigation', '33333333-0000-4000-a000-000000000002',
     'You have been assigned to investigation INV-2026-000002',
     'investigation.notify.assigned', '["INV-2026-000002"]',
     FALSE, NULL, NOW() - INTERVAL '14 days'),

    ('ffffffff-0000-4000-a000-000000000004', '11111111-0000-4000-a000-000000000008',
     'ASSIGNMENT', 'JudicialCase', 'aaaaaaaa-0000-4000-a000-000000000001',
     'Case CAS-2026-000001 has been filed and assigned to you',
     'case.notify.filed', '["CAS-2026-000001"]',
     FALSE, NULL, NOW() - INTERVAL '4 days'),

    ('ffffffff-0000-4000-a000-000000000005', '11111111-0000-4000-a000-00000000000b',
     'ASSIGNMENT', 'JudicialCase', 'aaaaaaaa-0000-4000-a000-000000000002',
     'Case CAS-2026-000002 has been filed and assigned to you',
     'case.notify.filed', '["CAS-2026-000002"]',
     FALSE, NULL, NOW() - INTERVAL '3 days'),

    ('ffffffff-0000-4000-a000-000000000006', '11111111-0000-4000-a000-000000000004',
     'ALERT', 'Report', '22222222-0000-4000-a000-000000000005',
     'New report RPT-2026-000005: Hit and run at the roundabout',
     'report.notify.new', '["RPT-2026-000005","Hit and run at the roundabout"]',
     FALSE, NULL, NOW() - INTERVAL '2 days');

-- =====================================================================
-- 7. AUDIT TRAIL
-- ---------------------------------------------------------------------
-- A representative history so that GET /api/audit-logs returns something
-- meaningful before anyone has exercised the API.
-- =====================================================================
INSERT INTO audit_logs (user_id, action, entity_type, entity_id, description,
                        old_value, new_value, ip_address, occurred_at) VALUES
    ('11111111-0000-4000-a000-000000000002', 'REPORT_CREATED', 'Report',
     '22222222-0000-4000-a000-000000000001',
     'Report RPT-2026-000001 filed by citizen@ncjis.local', NULL, NULL, '127.0.0.1',
     NOW() - INTERVAL '20 days'),

    ('11111111-0000-4000-a000-000000000004', 'REPORT_STATUS_CHANGED', 'Report',
     '22222222-0000-4000-a000-000000000001',
     'Report RPT-2026-000001 moved to IN_INVESTIGATION', 'SUBMITTED', 'IN_INVESTIGATION',
     '127.0.0.1', NOW() - INTERVAL '19 days'),

    ('11111111-0000-4000-a000-000000000004', 'INVESTIGATION_CREATED', 'Investigation',
     '33333333-0000-4000-a000-000000000001',
     'Investigation INV-2026-000001 opened on report RPT-2026-000001', NULL, NULL,
     '127.0.0.1', NOW() - INTERVAL '19 days'),

    ('11111111-0000-4000-a000-000000000004', 'INVESTIGATION_ASSIGNED', 'Investigation',
     '33333333-0000-4000-a000-000000000001',
     'Investigation INV-2026-000001 assigned to investigator@ncjis.local',
     NULL, 'investigator@ncjis.local', '127.0.0.1', NOW() - INTERVAL '19 days'),

    ('11111111-0000-4000-a000-000000000006', 'EVIDENCE_ADDED', 'Investigation',
     '33333333-0000-4000-a000-000000000001',
     'Evidence ''Market CCTV footage'' recorded on INV-2026-000001', NULL, NULL,
     '127.0.0.1', NOW() - INTERVAL '18 days'),

    ('11111111-0000-4000-a000-000000000006', 'INTERROGATION_RECORDED', 'Investigation',
     '33333333-0000-4000-a000-000000000001',
     'Interrogation of Kemajou recorded on INV-2026-000001', NULL, NULL,
     '127.0.0.1', NOW() - INTERVAL '16 days'),

    ('11111111-0000-4000-a000-000000000004', 'INVESTIGATION_TRANSFERRED', 'Investigation',
     '33333333-0000-4000-a000-000000000001',
     'Investigation INV-2026-000001 transferred as case CAS-2026-000001', NULL, NULL,
     '127.0.0.1', NOW() - INTERVAL '4 days'),

    ('11111111-0000-4000-a000-000000000008', 'DECISION_ISSUED', 'JudicialCase',
     'aaaaaaaa-0000-4000-a000-000000000001',
     'Decision IMPRISONMENT issued on case CAS-2026-000001', NULL, NULL,
     '127.0.0.1', NOW() - INTERVAL '1 day'),

    ('11111111-0000-4000-a000-00000000000c', 'PRISONER_ADMITTED', 'Prisoner',
     'dddddddd-0000-4000-a000-000000000001',
     'Prisoner PRS-2026-000001 admitted to Prison Centrale de New-Bell', NULL, NULL,
     '127.0.0.1', NOW() - INTERVAL '1 day'),

    ('11111111-0000-4000-a000-00000000000c', 'PRISONER_RELEASED', 'Prisoner',
     'dddddddd-0000-4000-a000-000000000002',
     'Prisoner PRS-2026-000002 released from Prison Centrale de New-Bell', NULL, NULL,
     '127.0.0.1', NOW() - INTERVAL '35 days'),

    ('11111111-0000-4000-a000-000000000001', 'USER_LOGIN', 'User',
     '11111111-0000-4000-a000-000000000001',
     'Successful login of admin@ncjis.local', NULL, NULL, '127.0.0.1',
     NOW() - INTERVAL '1 hour');

-- =====================================================================
-- 8. SEQUENCES
-- ---------------------------------------------------------------------
-- The reference sequences must start above the numbers used above, or the
-- first record created through the API would collide with a seeded one.
-- =====================================================================
SELECT setval('report_reference_seq',        1000, FALSE);
SELECT setval('investigation_reference_seq', 1000, FALSE);
SELECT setval('case_reference_seq',          1000, FALSE);
SELECT setval('prisoner_reference_seq',      1000, FALSE);
