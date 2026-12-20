-- Synthetic fixture. Run only in a disposable test database.
INSERT INTO account(id, email, phone, full_name, password_hash, role, email_verified)
OVERRIDING SYSTEM VALUE
SELECT i, 'demo'||i||'@example.invalid', '098'||i, 'Mẫu '||i, 'disabled',
       CASE WHEN i < 810003 THEN 'PATIENT' ELSE 'DOCTOR' END, true
FROM generate_series(810001,810033) i;

INSERT INTO patient_profile(id,account_id,relationship,full_name,dob,gender,allergies,medical_history)
OVERRIDING SYSTEM VALUE VALUES
(810001,810001,'CHILD','Hồ sơ con mẫu','2016-04-02','FEMALE','Bụi','Không'),
(810002,810002,'SELF','Tài khoản khác','1994-10-08','MALE',null,null),
(810003,810001,'SELF','Hồ sơ chính','1995-05-03','FEMALE',null,null);

INSERT INTO specialty(id,name) OVERRIDING SYSTEM VALUE VALUES
(810001,'Tai Mũi Họng'), (810002,'Da liễu'), (810003,'Nội tổng quát');
INSERT INTO service(id,specialty_id,name,price) OVERRIDING SYSTEM VALUE
VALUES (810001,810001,'Khám mẫu',100000);
INSERT INTO doctor(id,account_id,specialty_id) OVERRIDING SYSTEM VALUE
SELECT i,i,810001 FROM generate_series(810003,810033) i;

INSERT INTO work_schedule(id,doctor_id,work_date,shift_start,shift_end) OVERRIDING SYSTEM VALUE
SELECT i,i,(now() AT TIME ZONE 'Asia/Ho_Chi_Minh')::date+1,'08:00','16:00'
FROM generate_series(810003,810033) i;

INSERT INTO time_slot(id,schedule_id,doctor_id,start_time,end_time) OVERRIDING SYSTEM VALUE
SELECT id,id,id,begin_at,begin_at+interval '30 minutes'
FROM (SELECT id,(work_date+time '08:00' + CASE WHEN id=810033 THEN interval '0' ELSE interval '1 hour' END)
       AT TIME ZONE 'Asia/Ho_Chi_Minh' AS begin_at
       FROM work_schedule WHERE id BETWEEN 810003 AND 810033) x;
