package org.example.backend.repository;

import org.example.backend.entity.TimeSlot;
import org.example.backend.enums.TimeSlotStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import jakarta.persistence.LockModeType;

@Repository
public interface TimeSlotRepository extends JpaRepository<TimeSlot, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT t FROM TimeSlot t JOIN FETCH t.doctor d JOIN FETCH d.account WHERE t.id = :id")
    Optional<TimeSlot> findByIdForUpdate(@Param("id") Long id);

    List<TimeSlot> findAllByScheduleIdOrderByStartTimeAsc(Long scheduleId);

    void deleteAllByScheduleId(Long scheduleId);

    @Query("SELECT t FROM TimeSlot t JOIN FETCH t.doctor d JOIN FETCH d.account JOIN FETCH d.specialty " +
           "WHERE d.id = :doctorId " +
           "AND t.status = :status " +
           "AND NOT EXISTS (SELECT w.id FROM WorkSchedule w WHERE w.doctor.id = d.id " +
           "AND w.workDate = t.schedule.workDate AND w.isDayOff = true) " +
           "AND t.startTime > :now " +
           "AND t.startTime >= :fromTime " +
           "AND t.startTime <= :toTime " +
           "ORDER BY t.startTime ASC")
    List<TimeSlot> findAvailableSlotsByDoctorAndRange(
            @Param("doctorId") Long doctorId,
            @Param("status") TimeSlotStatus status,
            @Param("now") Instant now,
            @Param("fromTime") Instant fromTime,
            @Param("toTime") Instant toTime
    );

    @Query("SELECT COUNT(w) > 0 FROM WorkSchedule w WHERE w.isDayOff = true " +
           "AND w.doctor.id = (SELECT t.doctor.id FROM TimeSlot t WHERE t.id = :slotId) " +
           "AND w.workDate = (SELECT t.schedule.workDate FROM TimeSlot t WHERE t.id = :slotId)")
    boolean isOnDayOff(@Param("slotId") Long slotId);
}

