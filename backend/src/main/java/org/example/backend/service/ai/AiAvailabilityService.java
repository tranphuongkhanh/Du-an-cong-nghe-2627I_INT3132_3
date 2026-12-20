package org.example.backend.service.ai;

import lombok.RequiredArgsConstructor;
import org.example.backend.dto.response.AiAdviceResponse.Option;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import java.util.List;

@Service
@RequiredArgsConstructor
public class AiAvailabilityService {
    private final JdbcTemplate db;

    // Pick one future slot per doctor before applying the global limit.
    public List<Option> earliest(long specialtyId) {
        return db.query("""
            SELECT * FROM (
                SELECT DISTINCT ON (d.id) d.id AS doctor_id, a.full_name, t.id AS slot_id, t.start_time
                FROM doctor d
                JOIN account a ON a.id=d.account_id
                JOIN specialty s ON s.id=d.specialty_id
                JOIN time_slot t ON t.doctor_id=d.id
                JOIN work_schedule w ON w.id=t.schedule_id
                WHERE s.id=? AND s.active AND d.active AND a.status='ACTIVE'
                  AND t.status='AVAILABLE' AND t.start_time > now()
                  AND EXISTS (SELECT 1 FROM service WHERE specialty_id=s.id AND active)
                  AND NOT EXISTS (SELECT 1 FROM work_schedule offday WHERE offday.doctor_id=d.id
                                  AND offday.work_date=w.work_date AND offday.is_day_off)
                ORDER BY d.id, t.start_time, t.id
            ) per_doctor ORDER BY start_time, doctor_id LIMIT 3
            """, (rs, i) -> new Option(rs.getLong("doctor_id"), rs.getString("full_name"),
                rs.getLong("slot_id"), rs.getTimestamp("start_time").toInstant()), specialtyId);
    }
}
