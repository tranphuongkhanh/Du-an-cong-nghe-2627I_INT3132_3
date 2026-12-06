-- Repair legacy BYTEA name columns wherever this application's clinic tables
-- are installed, including schemas not returned by current_schema().
DO $$
DECLARE
    target RECORD;
BEGIN
    FOR target IN
        SELECT c.table_schema, c.table_name
        FROM information_schema.columns c
        WHERE c.table_name IN ('account', 'patient_profile')
          AND c.column_name = 'full_name'
          AND c.data_type = 'bytea'
          AND c.table_schema NOT IN ('information_schema', 'pg_catalog')
          AND EXISTS (
              SELECT 1
              FROM information_schema.tables d
              WHERE d.table_schema = c.table_schema
                AND d.table_name = 'doctor'
          )
    LOOP
        EXECUTE format(
            'ALTER TABLE %I.%I ALTER COLUMN full_name TYPE VARCHAR(150) USING convert_from(full_name, %L)',
            target.table_schema,
            target.table_name,
            'UTF8'
        );
        RAISE NOTICE 'Converted %.%.full_name from BYTEA to VARCHAR(150)', target.table_schema, target.table_name;
    END LOOP;
END $$;
