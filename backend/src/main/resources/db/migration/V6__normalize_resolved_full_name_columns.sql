-- Resolve the actual tables through PostgreSQL's search_path. A deployment may
-- have an empty current_schema() before the schema that contains the tables.
DO $$
DECLARE
    table_name_to_fix TEXT;
    resolved_schema TEXT;
BEGIN
    FOREACH table_name_to_fix IN ARRAY ARRAY['account', 'patient_profile'] LOOP
        SELECT n.nspname
        INTO resolved_schema
        FROM pg_class c
        JOIN pg_namespace n ON n.oid = c.relnamespace
        WHERE c.oid = to_regclass(table_name_to_fix);

        IF resolved_schema IS NOT NULL AND EXISTS (
            SELECT 1
            FROM information_schema.columns
            WHERE table_schema = resolved_schema
              AND table_name = table_name_to_fix
              AND column_name = 'full_name'
              AND data_type = 'bytea'
        ) THEN
            EXECUTE format(
                'ALTER TABLE %I.%I ALTER COLUMN full_name TYPE VARCHAR(150) USING convert_from(full_name, %L)',
                resolved_schema,
                table_name_to_fix,
                'UTF8'
            );
        END IF;
    END LOOP;
END $$;
