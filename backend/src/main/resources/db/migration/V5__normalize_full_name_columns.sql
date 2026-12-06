-- Normalize legacy BYTEA name columns in place. Earlier V1 declares both as
-- VARCHAR, but installations created from an older schema may differ.
DO $$
DECLARE
    table_name_to_fix TEXT;
BEGIN
    FOREACH table_name_to_fix IN ARRAY ARRAY['account', 'patient_profile'] LOOP
        IF EXISTS (
            SELECT 1
            FROM information_schema.columns
            WHERE table_schema = current_schema()
              AND table_name = table_name_to_fix
              AND column_name = 'full_name'
              AND data_type = 'bytea'
        ) THEN
            EXECUTE format(
                'ALTER TABLE %I ALTER COLUMN full_name TYPE VARCHAR(150) USING convert_from(full_name, %L)',
                table_name_to_fix,
                'UTF8'
            );
        END IF;
    END LOOP;
END $$;
