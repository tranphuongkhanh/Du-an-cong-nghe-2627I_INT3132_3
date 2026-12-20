ALTER TABLE prescription_item
    ADD COLUMN quantity INTEGER,
    ADD CONSTRAINT ck_prescription_item_quantity CHECK (quantity IS NULL OR quantity > 0);
