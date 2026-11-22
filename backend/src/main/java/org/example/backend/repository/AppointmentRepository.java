package org.example.backend.repository;

import org.example.backend.entity.Appointment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.example.backend.enums.AppointmentStatus;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

@Repository
public interface AppointmentRepository extends JpaRepository<Appointment, Long> {

    boolean existsByPatientProfileId(Long patientProfileId);

    boolean existsByPatientProfileIdAndDoctorAccountId(Long patientProfileId, Long accountId);

    boolean existsBySlotScheduleId(Long scheduleId);

    @Query("SELECT a FROM Appointment a JOIN FETCH a.patientProfile JOIN FETCH a.doctor d JOIN FETCH d.account JOIN FETCH a.service JOIN FETCH a.slot WHERE a.id = :id")
    Optional<Appointment> findForReception(@Param("id") Long id);

    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT a FROM Appointment a JOIN FETCH a.patientProfile JOIN FETCH a.doctor d JOIN FETCH d.account JOIN FETCH a.service JOIN FETCH a.slot WHERE a.id = :id")
    Optional<Appointment> findForReceptionForUpdate(@Param("id") Long id);

    @Query("""
            SELECT a FROM Appointment a
            JOIN FETCH a.patientProfile
            JOIN FETCH a.doctor d JOIN FETCH d.account
            JOIN FETCH a.service
            JOIN FETCH a.slot s
            WHERE (:doctorId IS NULL OR d.id = :doctorId)
              AND (:specialtyId IS NULL OR d.specialty.id = :specialtyId)
              AND (:status IS NULL OR a.status = :status)
              AND (:date IS NULL OR (s.startTime >= :fromTime AND s.startTime < :toTime))
              AND (:keyword IS NULL OR LOWER(a.patientProfile.fullName) LIKE LOWER(CONCAT('%', :keyword, '%'))
                   OR a.patientProfile.phone LIKE CONCAT('%', :keyword, '%'))
            ORDER BY s.startTime DESC
            """)
    List<Appointment> searchReceptionAppointments(@Param("doctorId") Long doctorId,
            @Param("specialtyId") Long specialtyId, @Param("status") AppointmentStatus status,
            @Param("date") java.time.LocalDate date, @Param("fromTime") Instant fromTime,
            @Param("toTime") Instant toTime, @Param("keyword") String keyword);

    @Query("SELECT COALESCE(MAX(a.queueNumber), 0) FROM Appointment a WHERE a.doctor.id = :doctorId AND a.slot.startTime >= :fromTime AND a.slot.startTime < :toTime")
    Integer findMaxQueueNumber(@Param("doctorId") Long doctorId, @Param("fromTime") Instant fromTime, @Param("toTime") Instant toTime);

    @Query("SELECT a FROM Appointment a JOIN FETCH a.patientProfile JOIN FETCH a.doctor d JOIN FETCH d.account JOIN FETCH a.service JOIN FETCH a.slot WHERE a.doctor.id = :doctorId AND a.slot.startTime >= :fromTime AND a.slot.startTime < :toTime AND a.status IN :statuses ORDER BY a.queueNumber ASC, a.slot.startTime ASC")
    List<Appointment> findQueue(@Param("doctorId") Long doctorId, @Param("fromTime") Instant fromTime, @Param("toTime") Instant toTime, @Param("statuses") List<AppointmentStatus> statuses);

    @Query("SELECT a FROM Appointment a JOIN FETCH a.patientProfile JOIN FETCH a.doctor d JOIN FETCH d.account JOIN FETCH a.service JOIN FETCH a.slot WHERE a.slot.schedule.id = :scheduleId AND a.status IN :statuses ORDER BY a.slot.startTime")
    List<Appointment> findAffectedBySchedule(@Param("scheduleId") Long scheduleId,
                                             @Param("statuses") List<AppointmentStatus> statuses);

    @Query("SELECT a FROM Appointment a JOIN FETCH a.patientProfile JOIN FETCH a.doctor d JOIN FETCH d.account JOIN FETCH a.service JOIN FETCH a.slot WHERE a.id = :id AND a.patientProfile.account.id = :accountId")
    Optional<Appointment> findOwnedById(@Param("id") Long id, @Param("accountId") Long accountId);

    @Query("SELECT a FROM Appointment a JOIN FETCH a.patientProfile JOIN FETCH a.doctor WHERE a.id = :id AND a.patientProfile.account.id = :accountId")
    Optional<Appointment> findOwnedForReview(@Param("id") Long id, @Param("accountId") Long accountId);

    @Query("SELECT a FROM Appointment a JOIN FETCH a.patientProfile p LEFT JOIN FETCH p.account JOIN FETCH a.doctor d JOIN FETCH d.account JOIN FETCH a.slot WHERE a.id = :id AND d.account.id = :accountId")
    Optional<Appointment> findAssignedToDoctor(@Param("id") Long id, @Param("accountId") Long accountId);

    @Query("SELECT a FROM Appointment a JOIN FETCH a.patientProfile p JOIN FETCH p.account JOIN FETCH a.doctor d JOIN FETCH d.account JOIN FETCH a.slot WHERE p.id = :profileId AND d.account.id = :accountId ORDER BY a.slot.startTime DESC")
    List<Appointment> findPatientHistoryForDoctor(@Param("profileId") Long profileId, @Param("accountId") Long accountId);

    @Query("""
            SELECT a FROM Appointment a
            JOIN FETCH a.patientProfile p LEFT JOIN FETCH p.account
            JOIN FETCH a.doctor d JOIN FETCH d.account
            JOIN FETCH a.service JOIN FETCH a.slot s
            WHERE d.account.id = :accountId
              AND s.startTime >= :fromTime AND s.startTime < :toTime
              AND (:status IS NULL OR a.status = :status)
            ORDER BY s.startTime ASC
            """)
    List<Appointment> findDoctorAppointments(@Param("accountId") Long accountId,
            @Param("fromTime") Instant fromTime, @Param("toTime") Instant toTime,
            @Param("status") AppointmentStatus status);

    @Query("SELECT a FROM Appointment a JOIN FETCH a.patientProfile JOIN FETCH a.doctor d JOIN FETCH d.account JOIN FETCH a.service JOIN FETCH a.slot WHERE a.patientProfile.account.id = :accountId AND (:profileId IS NULL OR a.patientProfile.id = :profileId) AND (:status IS NULL OR a.status = :status) AND (:fromTime IS NULL OR a.slot.startTime >= :fromTime) AND (:toTime IS NULL OR a.slot.startTime <= :toTime) ORDER BY a.slot.startTime DESC")
    List<Appointment> findMine(@Param("accountId") Long accountId, @Param("profileId") Long profileId,
                               @Param("status") AppointmentStatus status, @Param("fromTime") Instant fromTime,
                               @Param("toTime") Instant toTime);

    @Query(value = """
            SELECT a FROM Appointment a
            JOIN FETCH a.patientProfile p
            JOIN FETCH a.doctor d JOIN FETCH d.account
            JOIN FETCH a.service
            JOIN FETCH a.slot s
            WHERE (:doctorId IS NULL OR d.id = :doctorId)
              AND (:specialtyId IS NULL OR d.specialty.id = :specialtyId)
              AND (:status IS NULL OR a.status = :status)
              AND (:fromTime IS NULL OR s.startTime >= :fromTime)
              AND (:toTime IS NULL OR s.startTime <= :toTime)
            ORDER BY s.startTime DESC, a.id DESC
            """,
            countQuery = """
            SELECT count(a) FROM Appointment a
            JOIN a.doctor d JOIN a.slot s
            WHERE (:doctorId IS NULL OR d.id = :doctorId)
              AND (:specialtyId IS NULL OR d.specialty.id = :specialtyId)
              AND (:status IS NULL OR a.status = :status)
              AND (:fromTime IS NULL OR s.startTime >= :fromTime)
              AND (:toTime IS NULL OR s.startTime <= :toTime)
            """)
    Page<Appointment> searchAdminAppointments(@Param("doctorId") Long doctorId,
            @Param("specialtyId") Long specialtyId, @Param("status") AppointmentStatus status,
            @Param("fromTime") Instant fromTime, @Param("toTime") Instant toTime, Pageable pageable);
}

