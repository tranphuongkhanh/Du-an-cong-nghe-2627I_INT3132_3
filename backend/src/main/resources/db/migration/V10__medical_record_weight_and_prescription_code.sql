ALTER TABLE medical_record
    ADD COLUMN weight_kg NUMERIC(6,3) CHECK (weight_kg > 0),
    ADD COLUMN prescription_code VARCHAR(14) UNIQUE
        CHECK (prescription_code ~ '^[A-Za-z0-9]{5}[a-z0-9]{7}-[NHC]$');
