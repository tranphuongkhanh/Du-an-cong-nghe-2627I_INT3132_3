UPDATE doctor d
SET rating_count = (SELECT COUNT(*) FROM review r WHERE r.doctor_id = d.id),
    rating_avg = (SELECT ROUND(AVG(r.rating), 1) FROM review r WHERE r.doctor_id = d.id);
