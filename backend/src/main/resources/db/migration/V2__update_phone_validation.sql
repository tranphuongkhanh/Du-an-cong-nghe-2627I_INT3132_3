-- =====================================================================
-- Migration V2: Cập nhật ràng buộc định dạng số điện thoại
-- Quy định mới: Số điện thoại bắt đầu bằng 0, gồm 9 đến 12 chữ số dương
-- =====================================================================

-- 1. Bảng account: Xóa constraint cũ (định dạng quốc tế +...) và thêm constraint mới
ALTER TABLE account DROP CONSTRAINT IF EXISTS ck_account_phone;
ALTER TABLE account ADD CONSTRAINT ck_account_phone CHECK (phone ~ '^0[0-9]{8,11}$');

-- 2. Bảng patient_profile: Thêm constraint định dạng số điện thoại (cho phép NULL nếu không cung cấp)
ALTER TABLE patient_profile DROP CONSTRAINT IF EXISTS ck_patient_profile_phone;
ALTER TABLE patient_profile ADD CONSTRAINT ck_patient_profile_phone CHECK (phone IS NULL OR phone ~ '^0[0-9]{8,11}$');

