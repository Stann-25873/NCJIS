-- =====================================================================
-- NCJIS - V009 : make notifications bilingual
-- ---------------------------------------------------------------------
-- A notification is written by one user and read by another, possibly days
-- later and possibly in the other language. Storing a finished sentence would
-- freeze it in the language of whoever triggered the action.
--
-- So the row keeps the message *key* and its arguments, and the sentence is
-- rendered when the recipient reads it, in the language their request asks for.
-- The pre-rendered English text stays in `message` as a fallback for rows whose
-- key is no longer known and as something readable in ad-hoc SQL queries.
-- =====================================================================

ALTER TABLE notifications
    ADD COLUMN message_key  VARCHAR(120),
    ADD COLUMN message_args TEXT;

COMMENT ON COLUMN notifications.message_key IS
    'Bundle key resolved against i18n/messages at read time; NULL for legacy rows.';
COMMENT ON COLUMN notifications.message_args IS
    'JSON array of the arguments interpolated into message_key.';
COMMENT ON COLUMN notifications.message IS
    'English rendering, kept as a fallback when message_key cannot be resolved.';
