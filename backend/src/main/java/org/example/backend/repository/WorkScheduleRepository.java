package org.example.backend.repository;

import org.example.backend.entity.WorkSchedule;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface WorkScheduleRepository extends JpaRepository<WorkSchedule, Long> {
    List<WorkSchedule> findByDoctorIdAndWorkDateBetweenOrderByWorkDateAscShiftStartAsc(
            Long doctorId, LocalDate fromDate, LocalDate toDate);

    @Query("SELECT w FROM WorkSchedule w WHERE w.doctor.account.id = :accountId AND w.workDate >= :fromDate AND w.workDate <= :toDate ORDER BY w.workDate, w.shiftStart")
    List<WorkSchedule> findByDoctorAccountAndRange(@Param("accountId") Long accountId,
                                                    @Param("fromDate") LocalDate fromDate,
                                                    @Param("toDate") LocalDate toDate);

    @Query("SELECT w FROM WorkSchedule w WHERE w.id = :id AND w.doctor.account.id = :accountId")
    Optional<WorkSchedule> findOwned(@Param("id") Long id, @Param("accountId") Long accountId);

    boolean existsByDoctorIdAndWorkDateAndIsDayOffTrue(Long doctorId, LocalDate workDate);

    List<WorkSchedule> findAllByDoctorIdAndWorkDateAndIsDayOffFalse(Long doctorId, LocalDate workDate);

    List<WorkSchedule> findAllByDoctorIdAndWorkDateAndIsDayOffTrue(Long doctorId, LocalDate workDate);
}
