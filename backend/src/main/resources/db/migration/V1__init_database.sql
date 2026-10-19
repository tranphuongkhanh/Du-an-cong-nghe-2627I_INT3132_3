-- =====================================================================
-- Ứng dụng đặt lịch khám bệnh trực tuyến
-- Flyway tự bọc trong transaction nên file này không có BEGIN/COMMIT.
-- Lưu ý: CREATE EXTENSION btree_gist có thể cần quyền superuser (hoặc
-- chạy một lần bằng tay). Cần cho ràng buộc chống chồng ca của bác sĩ.
-- =====================================================================

CREATE EXTENSION IF NOT EXISTS btree_gist;

-- ---------------------------------------------------------------------
-- Hàm dùng chung
-- ---------------------------------------------------------------------
CREATE OR REPLACE FUNCTION set_updated_at() RETURNS trigger AS $$
BEGIN
    NEW.updated_at = now();
    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

-- =====================================================================
-- 1. NHÓM TÀI KHOẢN
-- =====================================================================

CREATE TABLE account (
    id              BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    email           VARCHAR(255) NOT NULL,
    phone           VARCHAR(20)  NOT NULL,          -- dạng quốc tế, ví dụ +84901234567
    full_name       VARCHAR(150) NOT NULL,
    password_hash   VARCHAR(100) NOT NULL,          -- BCrypt
    role            VARCHAR(20)  NOT NULL,
    status          VARCHAR(20)  NOT NULL DEFAULT 'ACTIVE',
    email_verified  BOOLEAN      NOT NULL DEFAULT FALSE,
    last_login_at   TIMESTAMPTZ,
    created_at      TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at      TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT ck_account_role   CHECK (role IN ('PATIENT', 'DOCTOR', 'RECEPTIONIST', 'ADMIN')),
    CONSTRAINT ck_account_status CHECK (status IN ('ACTIVE', 'LOCKED', 'PENDING_VERIFY')),
    CONSTRAINT ck_account_email  CHECK (position('@' IN email) > 1),
    CONSTRAINT ck_account_phone  CHECK (phone ~ '^\+[0-9]{8,15}$'),
    CONSTRAINT uq_account_phone  UNIQUE (phone)
);
-- Email không phân biệt hoa thường
CREATE UNIQUE INDEX uq_account_email ON account (lower(email));

CREATE TRIGGER trg_account_updated_at BEFORE UPDATE ON account
    FOR EACH ROW EXECUTE FUNCTION set_updated_at();

CREATE TABLE specialty (
    id          BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    name        VARCHAR(100) NOT NULL,
    description TEXT,
    active      BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT uq_specialty_name UNIQUE (name)
);

CREATE TABLE doctor (
    id               BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    account_id       BIGINT       NOT NULL,
    specialty_id     BIGINT       NOT NULL,
    experience_years SMALLINT,
    bio              TEXT,
    avatar_url       VARCHAR(500),
    rating_avg       NUMERIC(2,1),                  -- tính lại khi có đánh giá mới
    rating_count     INT          NOT NULL DEFAULT 0,
    active           BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at       TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT uq_doctor_account    UNIQUE (account_id),
    CONSTRAINT fk_doctor_account    FOREIGN KEY (account_id)   REFERENCES account (id),
    CONSTRAINT fk_doctor_specialty  FOREIGN KEY (specialty_id) REFERENCES specialty (id),
    CONSTRAINT ck_doctor_experience CHECK (experience_years IS NULL OR experience_years >= 0),
    CONSTRAINT ck_doctor_rating     CHECK (rating_avg IS NULL OR (rating_avg >= 1 AND rating_avg <= 5)),
    CONSTRAINT ck_doctor_rating_cnt CHECK (rating_count >= 0)
);
CREATE INDEX idx_doctor_specialty ON doctor (specialty_id) WHERE active;

-- Hồ sơ bệnh nhân. account_id NULL = bệnh nhân vãng lai do lễ tân tạo.
CREATE TABLE patient_profile (
    id              BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    account_id      BIGINT,
    relationship    VARCHAR(20)  NOT NULL DEFAULT 'SELF',
    full_name       VARCHAR(150) NOT NULL,
    dob             DATE         NOT NULL,
    gender          VARCHAR(10),
    phone           VARCHAR(20),
    address         VARCHAR(255),
    id_number       VARCHAR(20),                    -- CCCD, nên mã hóa hoặc che khi hiển thị
    insurance_no    VARCHAR(20),
    blood_type      VARCHAR(5),
    allergies       TEXT,
    medical_history TEXT,
    created_by      BIGINT,
    created_at      TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at      TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT fk_patient_profile_account    FOREIGN KEY (account_id) REFERENCES account (id),
    CONSTRAINT fk_patient_profile_created_by FOREIGN KEY (created_by) REFERENCES account (id),
    CONSTRAINT ck_patient_profile_relationship
        CHECK (relationship IN ('SELF', 'CHILD', 'PARENT', 'SPOUSE', 'OTHER')),
    CONSTRAINT ck_patient_profile_gender
        CHECK (gender IS NULL OR gender IN ('MALE', 'FEMALE', 'OTHER'))
);
-- Mỗi tài khoản tối đa một hồ sơ SELF
CREATE UNIQUE INDEX uq_patient_profile_self
    ON patient_profile (account_id)
    WHERE relationship = 'SELF' AND account_id IS NOT NULL;
CREATE INDEX idx_patient_profile_account ON patient_profile (account_id);
CREATE INDEX idx_patient_profile_phone   ON patient_profile (phone);
CREATE INDEX idx_patient_profile_name    ON patient_profile (lower(full_name));

CREATE TRIGGER trg_patient_profile_updated_at BEFORE UPDATE ON patient_profile
    FOR EACH ROW EXECUTE FUNCTION set_updated_at();

-- =====================================================================
-- 2. NHÓM DANH MỤC
-- =====================================================================

CREATE TABLE service (
    id           BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    specialty_id BIGINT        NOT NULL,
    name         VARCHAR(150)  NOT NULL,
    description  TEXT,
    price        NUMERIC(12,0) NOT NULL,            -- VND
    active       BOOLEAN       NOT NULL DEFAULT TRUE,
    created_at   TIMESTAMPTZ   NOT NULL DEFAULT now(),
    updated_at   TIMESTAMPTZ   NOT NULL DEFAULT now(),
    CONSTRAINT fk_service_specialty FOREIGN KEY (specialty_id) REFERENCES specialty (id),
    CONSTRAINT ck_service_price     CHECK (price >= 0),
    CONSTRAINT uq_service_name      UNIQUE (specialty_id, name)
);

CREATE TRIGGER trg_service_updated_at BEFORE UPDATE ON service
    FOR EACH ROW EXECUTE FUNCTION set_updated_at();

-- =====================================================================
-- 3. NHÓM LỊCH VÀ ĐẶT LỊCH
-- =====================================================================

CREATE TABLE work_schedule (
    id           BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    doctor_id    BIGINT      NOT NULL,
    work_date    DATE        NOT NULL,
    shift_start  TIME,                              -- NULL nếu là ngày nghỉ
    shift_end    TIME,
    slot_minutes SMALLINT    NOT NULL DEFAULT 30,
    is_day_off   BOOLEAN     NOT NULL DEFAULT FALSE,
    note         VARCHAR(255),
    created_at   TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT fk_work_schedule_doctor FOREIGN KEY (doctor_id) REFERENCES doctor (id),
    CONSTRAINT ck_work_schedule_slot   CHECK (slot_minutes > 0),
    CONSTRAINT ck_work_schedule_shift  CHECK (
        (is_day_off AND shift_start IS NULL AND shift_end IS NULL)
        OR
        (NOT is_day_off AND shift_start IS NOT NULL AND shift_end IS NOT NULL AND shift_end > shift_start)
    ),
    CONSTRAINT uq_work_schedule_shift  UNIQUE (doctor_id, work_date, shift_start),
    -- Cần cho khóa ngoại ghép từ time_slot (đảm bảo slot cùng bác sĩ với ca)
    CONSTRAINT uq_work_schedule_id_doctor UNIQUE (id, doctor_id),
    -- Hai ca của cùng bác sĩ không được chồng giờ
    CONSTRAINT ex_work_schedule_no_overlap EXCLUDE USING gist (
        doctor_id WITH =,
        tsrange(work_date + shift_start, work_date + shift_end) WITH &&
    ) WHERE (NOT is_day_off)
);
-- Mỗi ngày nghỉ chỉ ghi một lần
CREATE UNIQUE INDEX uq_work_schedule_day_off
    ON work_schedule (doctor_id, work_date) WHERE is_day_off;
CREATE INDEX idx_work_schedule_doctor_date ON work_schedule (doctor_id, work_date);

CREATE TABLE time_slot (
    id          BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    schedule_id BIGINT      NOT NULL,
    doctor_id   BIGINT      NOT NULL,               -- lưu lặp để unique và truy vấn nhanh
    start_time  TIMESTAMPTZ NOT NULL,
    end_time    TIMESTAMPTZ NOT NULL,
    status      VARCHAR(15) NOT NULL DEFAULT 'AVAILABLE',
    CONSTRAINT fk_time_slot_schedule FOREIGN KEY (schedule_id, doctor_id)
        REFERENCES work_schedule (id, doctor_id) ON DELETE CASCADE,
    CONSTRAINT ck_time_slot_status CHECK (status IN ('AVAILABLE', 'HELD', 'BOOKED', 'CLOSED')),
    CONSTRAINT ck_time_slot_time   CHECK (end_time > start_time),
    CONSTRAINT uq_time_slot_doctor_start UNIQUE (doctor_id, start_time),
    -- Cần cho khóa ngoại ghép từ appointment
    CONSTRAINT uq_time_slot_id_doctor UNIQUE (id, doctor_id)
);
CREATE INDEX idx_time_slot_lookup   ON time_slot (doctor_id, start_time, status);
CREATE INDEX idx_time_slot_schedule ON time_slot (schedule_id);

CREATE TABLE appointment (
    id                 BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    slot_id            BIGINT        NOT NULL,
    patient_profile_id BIGINT        NOT NULL,
    doctor_id          BIGINT        NOT NULL,
    service_id         BIGINT        NOT NULL,
    booked_by          BIGINT        NOT NULL,      -- bệnh nhân hoặc lễ tân đặt hộ
    status             VARCHAR(15)   NOT NULL DEFAULT 'PENDING',
    reason             TEXT,
    fee                NUMERIC(12,0) NOT NULL,      -- giá tại thời điểm đặt
    queue_number       INT,                         -- cấp khi check-in, trong transaction
    check_in_time      TIMESTAMPTZ,
    hold_expires_at    TIMESTAMPTZ,                 -- hết hạn giữ chỗ khi chờ thanh toán
    cancelled_at       TIMESTAMPTZ,
    cancelled_by       BIGINT,
    cancel_reason      VARCHAR(255),
    created_at         TIMESTAMPTZ   NOT NULL DEFAULT now(),
    updated_at         TIMESTAMPTZ   NOT NULL DEFAULT now(),
    -- Khóa ngoại ghép đảm bảo doctor_id khớp với doctor của slot
    CONSTRAINT fk_appointment_slot FOREIGN KEY (slot_id, doctor_id)
        REFERENCES time_slot (id, doctor_id),
    CONSTRAINT fk_appointment_patient_profile FOREIGN KEY (patient_profile_id) REFERENCES patient_profile (id),
    CONSTRAINT fk_appointment_service         FOREIGN KEY (service_id)         REFERENCES service (id),
    CONSTRAINT fk_appointment_booked_by       FOREIGN KEY (booked_by)          REFERENCES account (id),
    CONSTRAINT fk_appointment_cancelled_by    FOREIGN KEY (cancelled_by)       REFERENCES account (id),
    CONSTRAINT ck_appointment_status CHECK (status IN (
        'PENDING', 'CONFIRMED', 'CHECKED_IN', 'IN_PROGRESS', 'COMPLETED', 'CANCELLED', 'NO_SHOW')),
    CONSTRAINT ck_appointment_fee       CHECK (fee >= 0),
    CONSTRAINT ck_appointment_cancelled CHECK (status <> 'CANCELLED' OR cancelled_at IS NOT NULL),
    -- Cần cho khóa ngoại ghép từ medical_record và review
    CONSTRAINT uq_appointment_id_doctor         UNIQUE (id, doctor_id),
    CONSTRAINT uq_appointment_id_patient_doctor UNIQUE (id, patient_profile_id, doctor_id)
);
-- Một slot chỉ có một lịch còn hiệu lực (lịch đã hủy thì slot được đặt lại)
CREATE UNIQUE INDEX uq_appointment_active_slot
    ON appointment (slot_id) WHERE status <> 'CANCELLED';
CREATE INDEX idx_appointment_patient ON appointment (patient_profile_id, created_at DESC);
CREATE INDEX idx_appointment_doctor  ON appointment (doctor_id, status);
CREATE INDEX idx_appointment_hold    ON appointment (hold_expires_at) WHERE status = 'PENDING';
CREATE INDEX idx_appointment_booked_by ON appointment (booked_by);

CREATE TRIGGER trg_appointment_updated_at BEFORE UPDATE ON appointment
    FOR EACH ROW EXECUTE FUNCTION set_updated_at();

-- =====================================================================
-- 4. NHÓM THANH TOÁN
-- =====================================================================

CREATE TABLE payment (
    id               BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    appointment_id   BIGINT        NOT NULL,
    amount           NUMERIC(12,0) NOT NULL,
    method           VARCHAR(10)   NOT NULL,
    gateway          VARCHAR(20),                   -- VNPAY, MOMO...; NULL nếu CASH
    status           VARCHAR(20)   NOT NULL DEFAULT 'PENDING',
    txn_ref          VARCHAR(64)   NOT NULL,        -- mã giao dịch do hệ thống sinh
    gateway_txn_no   VARCHAR(64),
    received_by      BIGINT,                        -- lễ tân nhận tiền mặt
    gateway_response JSONB,
    paid_at          TIMESTAMPTZ,
    created_at       TIMESTAMPTZ   NOT NULL DEFAULT now(),
    CONSTRAINT fk_payment_appointment FOREIGN KEY (appointment_id) REFERENCES appointment (id),
    CONSTRAINT fk_payment_received_by FOREIGN KEY (received_by)    REFERENCES account (id),
    CONSTRAINT uq_payment_txn_ref     UNIQUE (txn_ref),
    CONSTRAINT ck_payment_amount CHECK (amount > 0),
    CONSTRAINT ck_payment_method CHECK (method IN ('ONLINE', 'CASH')),
    CONSTRAINT ck_payment_status CHECK (status IN ('PENDING', 'PAID', 'FAILED', 'REFUNDED', 'PARTIAL_REFUNDED')),
    CONSTRAINT ck_payment_cash   CHECK (method <> 'CASH' OR (gateway IS NULL AND received_by IS NOT NULL))
);
CREATE INDEX idx_payment_appointment ON payment (appointment_id);

CREATE TABLE refund (
    id                 BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    payment_id         BIGINT        NOT NULL,
    amount             NUMERIC(12,0) NOT NULL,
    status             VARCHAR(15)   NOT NULL DEFAULT 'REQUESTED',
    reason             VARCHAR(255),
    processed_by       BIGINT,
    gateway_refund_ref VARCHAR(64),
    requested_at       TIMESTAMPTZ   NOT NULL DEFAULT now(),
    refunded_at        TIMESTAMPTZ,
    CONSTRAINT fk_refund_payment      FOREIGN KEY (payment_id)   REFERENCES payment (id),
    CONSTRAINT fk_refund_processed_by FOREIGN KEY (processed_by) REFERENCES account (id),
    CONSTRAINT ck_refund_amount CHECK (amount > 0),
    CONSTRAINT ck_refund_status CHECK (status IN ('REQUESTED', 'APPROVED', 'COMPLETED', 'REJECTED'))
);
CREATE INDEX idx_refund_payment ON refund (payment_id);
CREATE INDEX idx_refund_status  ON refund (status);

-- =====================================================================
-- 5. NHÓM HỒ SƠ Y TẾ
-- =====================================================================

CREATE TABLE medical_record (
    id                 BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    appointment_id     BIGINT      NOT NULL,
    patient_profile_id BIGINT      NOT NULL,
    doctor_id          BIGINT      NOT NULL,
    symptoms           TEXT,
    diagnosis          TEXT,
    advice             TEXT,
    follow_up_date     DATE,
    created_at         TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at         TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uq_medical_record_appointment UNIQUE (appointment_id),
    -- Bệnh nhân và bác sĩ phải khớp với lịch hẹn
    CONSTRAINT fk_medical_record_appointment FOREIGN KEY (appointment_id, patient_profile_id, doctor_id)
        REFERENCES appointment (id, patient_profile_id, doctor_id)
);
CREATE INDEX idx_medical_record_patient ON medical_record (patient_profile_id);
CREATE INDEX idx_medical_record_doctor  ON medical_record (doctor_id);

CREATE TRIGGER trg_medical_record_updated_at BEFORE UPDATE ON medical_record
    FOR EACH ROW EXECUTE FUNCTION set_updated_at();

CREATE TABLE prescription_item (
    id          BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    record_id   BIGINT       NOT NULL,
    drug_name   VARCHAR(200) NOT NULL,
    dosage      VARCHAR(100),
    duration    VARCHAR(100),
    instruction VARCHAR(255),
    CONSTRAINT fk_prescription_item_record FOREIGN KEY (record_id)
        REFERENCES medical_record (id) ON DELETE CASCADE
);
CREATE INDEX idx_prescription_item_record ON prescription_item (record_id);

CREATE TABLE attachment (
    id          BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    record_id   BIGINT       NOT NULL,
    file_name   VARCHAR(255) NOT NULL,
    file_url    VARCHAR(500) NOT NULL,              -- khóa lưu trữ, không phải link công khai
    file_type   VARCHAR(100) NOT NULL,              -- MIME
    file_size   BIGINT       NOT NULL,
    uploaded_by BIGINT       NOT NULL,
    uploaded_at TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT fk_attachment_record      FOREIGN KEY (record_id)   REFERENCES medical_record (id),
    CONSTRAINT fk_attachment_uploaded_by FOREIGN KEY (uploaded_by) REFERENCES account (id),
    CONSTRAINT ck_attachment_size CHECK (file_size > 0)
);
CREATE INDEX idx_attachment_record ON attachment (record_id);

CREATE TABLE review (
    id             BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    appointment_id BIGINT      NOT NULL,
    doctor_id      BIGINT      NOT NULL,
    rating         SMALLINT    NOT NULL,
    comment        TEXT,
    created_at     TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uq_review_appointment UNIQUE (appointment_id),
    CONSTRAINT fk_review_appointment FOREIGN KEY (appointment_id, doctor_id)
        REFERENCES appointment (id, doctor_id),
    CONSTRAINT ck_review_rating CHECK (rating BETWEEN 1 AND 5)
);
CREATE INDEX idx_review_doctor ON review (doctor_id, created_at DESC);

-- =====================================================================
-- 6. NHÓM HỆ THỐNG
-- =====================================================================

CREATE TABLE notification (
    id             BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    account_id     BIGINT       NOT NULL,           -- người nhận
    appointment_id BIGINT,
    type           VARCHAR(30)  NOT NULL,
    channel        VARCHAR(10)  NOT NULL,
    title          VARCHAR(200),
    content        TEXT,
    status         VARCHAR(10)  NOT NULL DEFAULT 'PENDING',
    retry_count    SMALLINT     NOT NULL DEFAULT 0,
    scheduled_at   TIMESTAMPTZ,
    sent_at        TIMESTAMPTZ,
    read_at        TIMESTAMPTZ,
    created_at     TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT fk_notification_account     FOREIGN KEY (account_id)     REFERENCES account (id),
    CONSTRAINT fk_notification_appointment FOREIGN KEY (appointment_id) REFERENCES appointment (id),
    CONSTRAINT ck_notification_type CHECK (type IN (
        'BOOKING_CONFIRMED', 'REMINDER_24H', 'REMINDER_2H', 'APPT_CANCELLED',
        'APPT_RESCHEDULED', 'PAYMENT_SUCCESS', 'REFUND_DONE')),
    CONSTRAINT ck_notification_channel CHECK (channel IN ('EMAIL', 'IN_APP')),
    CONSTRAINT ck_notification_status  CHECK (status IN ('PENDING', 'SENT', 'FAILED', 'READ')),
    CONSTRAINT ck_notification_retry   CHECK (retry_count >= 0),
    -- Job nhắc lịch chạy lại không gửi trùng
    CONSTRAINT uq_notification_dedup UNIQUE (appointment_id, type, channel)
);
CREATE INDEX idx_notification_account ON notification (account_id, created_at DESC);
CREATE INDEX idx_notification_due     ON notification (scheduled_at) WHERE status = 'PENDING';
CREATE INDEX idx_notification_unread  ON notification (account_id)
    WHERE channel = 'IN_APP' AND read_at IS NULL;

-- Chỉ thêm, không sửa, không xóa. Không đặt khóa ngoại để không chặn nghiệp vụ khác.
CREATE TABLE audit_log (
    id                 BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    account_id         BIGINT,
    action             VARCHAR(30)  NOT NULL,       -- VIEW, CREATE, UPDATE, DELETE, LOGIN, EXPORT
    entity             VARCHAR(50)  NOT NULL,
    entity_id          BIGINT,
    patient_profile_id BIGINT,                      -- hồ sơ bị truy cập: ai xem hồ sơ nào, khi nào
    ip_address         VARCHAR(45),
    detail             JSONB,                       -- chỉ tên trường thay đổi, không ghi nội dung bệnh án
    created_at         TIMESTAMPTZ  NOT NULL DEFAULT now()
);
CREATE INDEX idx_audit_log_patient ON audit_log (patient_profile_id, created_at DESC);
CREATE INDEX idx_audit_log_account ON audit_log (account_id, created_at DESC);

CREATE OR REPLACE FUNCTION audit_log_append_only() RETURNS trigger AS $$
BEGIN
    RAISE EXCEPTION 'audit_log is append-only';
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER trg_audit_log_immutable BEFORE UPDATE OR DELETE ON audit_log
    FOR EACH ROW EXECUTE FUNCTION audit_log_append_only();

CREATE TABLE system_config (
    config_key   VARCHAR(100) PRIMARY KEY,
    config_value VARCHAR(500) NOT NULL,
    description  VARCHAR(255),
    updated_by   BIGINT,
    updated_at   TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT fk_system_config_updated_by FOREIGN KEY (updated_by) REFERENCES account (id)
);

CREATE TRIGGER trg_system_config_updated_at BEFORE UPDATE ON system_config
    FOR EACH ROW EXECUTE FUNCTION set_updated_at();

-- =====================================================================
-- 7. NHÓM XÁC THỰC VÀ PHIÊN ĐĂNG NHẬP
-- =====================================================================

CREATE TABLE verification_token (
    id         BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    account_id BIGINT       NOT NULL,
    token_hash VARCHAR(100) NOT NULL,               -- lưu bản băm, không lưu token gốc
    type       VARCHAR(20)  NOT NULL,
    expires_at TIMESTAMPTZ  NOT NULL,
    used_at    TIMESTAMPTZ,
    created_at TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT fk_verification_token_account FOREIGN KEY (account_id)
        REFERENCES account (id) ON DELETE CASCADE,
    CONSTRAINT uq_verification_token_hash UNIQUE (token_hash),
    CONSTRAINT ck_verification_token_type CHECK (type IN ('EMAIL_VERIFY', 'PASSWORD_RESET'))
);
CREATE INDEX idx_verification_token_account ON verification_token (account_id);
CREATE INDEX idx_verification_token_expires ON verification_token (expires_at);

CREATE TABLE refresh_token (
    id          BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    account_id  BIGINT       NOT NULL,
    token_hash  VARCHAR(100) NOT NULL,              -- SHA-256 của refresh token
    family_id   VARCHAR(36)  NOT NULL,              -- UUID chung cho chuỗi token của một lần đăng nhập
    device_info VARCHAR(255),
    ip_address  VARCHAR(45),
    expires_at  TIMESTAMPTZ  NOT NULL,
    revoked_at  TIMESTAMPTZ,                        -- NULL = còn hiệu lực
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT fk_refresh_token_account FOREIGN KEY (account_id)
        REFERENCES account (id) ON DELETE CASCADE,
    CONSTRAINT uq_refresh_token_hash UNIQUE (token_hash)
);
CREATE INDEX idx_refresh_token_account ON refresh_token (account_id);
CREATE INDEX idx_refresh_token_family  ON refresh_token (family_id);
CREATE INDEX idx_refresh_token_expires ON refresh_token (expires_at);

-- =====================================================================
-- 8. DỮ LIỆU KHỞI TẠO: CẤU HÌNH MẶC ĐỊNH
-- (Tài khoản Admin đầu tiên nên tạo bằng script riêng hoặc seeder trong
-- ứng dụng để băm mật khẩu bằng BCrypt, không đặt mật khẩu trong SQL.)
-- =====================================================================

INSERT INTO system_config (config_key, config_value, description) VALUES
    ('reminder_hours_before',     '24,2',  'Các mốc nhắc lịch trước giờ khám (giờ)'),
    ('cancel_deadline_hours',     '2',     'Hạn chót hủy lịch trước giờ khám (giờ)'),
    ('reschedule_deadline_hours', '2',     'Hạn chót đổi lịch trước giờ khám (giờ)'),
    ('slot_hold_minutes',         '10',    'Thời gian giữ slot khi chờ thanh toán (phút)'),
    ('refund_full_hours',         '24',    'Hủy trước mốc này thì hoàn 100% (giờ)'),
    ('refund_partial_percent',    '50',    'Tỷ lệ hoàn khi hủy sau mốc trên (0 nếu không hoàn)'),
    ('require_doctor_confirm',    'false', 'Bật chế độ bác sĩ hoặc lễ tân duyệt lịch')
ON CONFLICT (config_key) DO NOTHING;