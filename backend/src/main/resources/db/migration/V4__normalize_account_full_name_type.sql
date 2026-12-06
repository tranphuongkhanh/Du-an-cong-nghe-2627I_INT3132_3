-- Some existing PostgreSQL databases were initialized with account.full_name as BYTEA.
-- The application stores and searches names as text, so normalize the legacy column.
DO $$
BEGIN
    IF EXISTS (
        SELECT 1
        FROM information_schema.columns
        WHERE table_schema = current_schema()
          AND table_name = 'account'
          AND column_name = 'full_name'
          AND data_type = 'bytea'
    ) THEN
        ALTER TABLE account
            ALTER COLUMN full_name TYPE VARCHAR(150)
            USING convert_from(full_name, 'UTF8');
    END IF;
END $$;
