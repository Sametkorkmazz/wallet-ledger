CREATE FUNCTION forbid_ledger_change() RETURNS trigger
    LANGUAGE plpgsql AS
$$
BEGIN
    RAISE EXCEPTION '% on % is not allowed: journal tables are append-only, post a reversal', TG_OP, TG_TABLE_NAME;
END;
$$;


CREATE TRIGGER trg_journal_lines_append_only
    BEFORE UPDATE OR DELETE
    ON journal_lines
    FOR EACH ROW
EXECUTE FUNCTION forbid_ledger_change();

CREATE TRIGGER trg_journal_lines_no_truncate
    BEFORE TRUNCATE
    ON journal_lines
    FOR EACH STATEMENT
EXECUTE FUNCTION forbid_ledger_change();

CREATE TRIGGER trg_journal_entries_append_only
    BEFORE UPDATE OR DELETE
    ON journal_entries
    FOR EACH ROW
EXECUTE FUNCTION forbid_ledger_change();

CREATE TRIGGER trg_journal_entries_no_truncate
    BEFORE TRUNCATE
    ON journal_entries
    FOR EACH STATEMENT
EXECUTE FUNCTION forbid_ledger_change();


CREATE FUNCTION check_entry_balanced() RETURNS trigger
    LANGUAGE plpgsql AS
$$
BEGIN
    IF (SELECT count(*) FROM journal_lines WHERE entry_id = NEW.entry_id) < 2
    THEN
        RAISE EXCEPTION 'entry % has fewer than 2 lines', NEW.entry_id
            USING ERRCODE = 'check_violation';
    END IF;

    IF EXISTS(SELECT 1
              FROM journal_lines l
                       JOIN accounts a on l.account_id = a.id
              WHERE l.entry_id = NEW.entry_id
              GROUP BY a.currency
              HAVING sum(l.amount) <> 0) THEN
        RAISE EXCEPTION 'entry % does not balance per currency', NEW.entry_id USING ERRCODE = 'check_violation';
    END IF;

    RETURN NULL;
END;
$$;

CREATE CONSTRAINT TRIGGER trg_journal_lines_balanced
    AFTER INSERT
    ON journal_lines DEFERRABLE INITIALLY DEFERRED
    FOR EACH ROW
EXECUTE FUNCTION check_entry_balanced();
