package org.example.backend.service.impl;

import lombok.RequiredArgsConstructor;
import org.example.backend.dto.request.CreateWorkScheduleRequest;
import org.example.backend.dto.request.DayOffRequest;
import org.example.backend.dto.request.UpdateWorkScheduleRequest;
import org.example.backend.dto.response.AppointmentResponse;
import org.example.backend.dto.response.DayOffResponse;
import org.example.backend.dto.response.WorkScheduleResponse;
import org.example.backend.entity.Doctor;
import org.example.backend.entity.TimeSlot;
import org.example.backend.entity.WorkSchedule;
import org.example.backend.entity.Notification;
import org.example.backend.enums.AppointmentStatus;
import org.example.backend.enums.TimeSlotStatus;
import org.example.backend.exception.BadRequestException;
import org.example.backend.exception.ConflictException;
import org.example.backend.exception.ResourceNotFoundException;
import org.example.backend.repository.AppointmentRepository;
import org.example.backend.repository.DoctorRepository;
import org.example.backend.repository.TimeSlotRepository;
import org.example.backend.repository.WorkScheduleRepository;
import org.example.backend.repository.NotificationRepository;
import org.example.backend.service.DoctorScheduleService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;

@Service
@RequiredArgsConstructor
public class DoctorScheduleServiceImpl implements DoctorScheduleService {
    private static final ZoneId CLINIC_ZONE = ZoneId.of("Asia/Ho_Chi_Minh");
    private static final List<AppointmentStatus> AFFECTING_STATUSES = List.of(
            AppointmentStatus.PENDING, AppointmentStatus.CONFIRMED, AppointmentStatus.CHECKED_IN,
            AppointmentStatus.IN_PROGRESS);

    private final DoctorRepository doctorRepository;
    private final WorkScheduleRepository scheduleRepository;
    private final TimeSlotRepository slotRepository;
    private final AppointmentRepository appointmentRepository;
    private final NotificationRepository notificationRepository;

    @Override
    @Transactional(readOnly = true)
    public List<WorkScheduleResponse> list(Long accountId, LocalDate from, LocalDate to) {
        LocalDate effectiveFrom = from == null ? LocalDate.now(CLINIC_ZONE) : from;
        LocalDate effectiveTo = to == null ? effectiveFrom.plusDays(30) : to;
        if (effectiveTo.isBefore(effectiveFrom)) throw new BadRequestException("Ngày to phải bằng hoặc sau ngày from");
        return scheduleRepository.findByDoctorAccountAndRange(accountId, effectiveFrom, effectiveTo).stream()
                .map(WorkScheduleResponse::fromEntity).toList();
    }

    @Override
    @Transactional
    public WorkScheduleResponse create(Long accountId, CreateWorkScheduleRequest request) {
        Doctor doctor = findDoctor(accountId);
        validateShift(request.getWorkDate(), request.getShiftStart(), request.getShiftEnd(), request.getSlotMinutes());
        if (scheduleRepository.existsByDoctorIdAndWorkDateAndIsDayOffTrue(doctor.getId(), request.getWorkDate())) {
            throw new ConflictException("Bác sĩ đã đăng ký nghỉ ngày này");
        }
        ensureNoOverlap(doctor.getId(), request.getWorkDate(), request.getShiftStart(), request.getShiftEnd(), null);
        WorkSchedule schedule = WorkSchedule.builder().doctor(doctor).workDate(request.getWorkDate())
                .shiftStart(request.getShiftStart()).shiftEnd(request.getShiftEnd())
                .slotMinutes(request.getSlotMinutes()).isDayOff(false).build();
        schedule = scheduleRepository.save(schedule);
        generateSlots(schedule);
        return WorkScheduleResponse.fromEntity(schedule);
    }

    @Override
    @Transactional
    public WorkScheduleResponse update(Long accountId, Long scheduleId, UpdateWorkScheduleRequest request) {
        WorkSchedule schedule = ownedSchedule(accountId, scheduleId);
        return updateSchedule(schedule, scheduleId, request);
    }

    @Override
    @Transactional
    public WorkScheduleResponse adminUpdate(Long scheduleId, UpdateWorkScheduleRequest request) {
        WorkSchedule schedule = scheduleRepository.findById(scheduleId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy ca làm việc"));
        return updateSchedule(schedule, scheduleId, request);
    }

    private WorkScheduleResponse updateSchedule(WorkSchedule schedule, Long scheduleId, UpdateWorkScheduleRequest request) {
        if (Boolean.TRUE.equals(schedule.getIsDayOff())) throw new BadRequestException("Không thể sửa ngày nghỉ thành ca làm; hãy xóa ngày nghỉ trước");
        validateShift(request.getWorkDate(), request.getShiftStart(), request.getShiftEnd(), request.getSlotMinutes());
        if (scheduleRepository.existsByDoctorIdAndWorkDateAndIsDayOffTrue(schedule.getDoctor().getId(), request.getWorkDate())) {
            throw new ConflictException("Bác sĩ đã đăng ký nghỉ ngày này");
        }
        ensureNoOverlap(schedule.getDoctor().getId(), request.getWorkDate(), request.getShiftStart(), request.getShiftEnd(), scheduleId);
        if (appointmentRepository.existsBySlotScheduleId(scheduleId)) {
            throw new ConflictException("Không thể sửa ca đã có lịch hẹn; hãy xử lý các lịch hẹn trước");
        }
        slotRepository.deleteAllByScheduleId(scheduleId);
        schedule.setWorkDate(request.getWorkDate());
        schedule.setShiftStart(request.getShiftStart());
        schedule.setShiftEnd(request.getShiftEnd());
        schedule.setSlotMinutes(request.getSlotMinutes());
        schedule = scheduleRepository.save(schedule);
        generateSlots(schedule);
        return WorkScheduleResponse.fromEntity(schedule);
    }

    @Override
    @Transactional
    public void delete(Long accountId, Long scheduleId) {
        WorkSchedule schedule = ownedSchedule(accountId, scheduleId);
        if (appointmentRepository.existsBySlotScheduleId(scheduleId)) {
            throw new ConflictException("Không thể xóa ca đã có lịch hẹn; hãy xử lý các lịch hẹn trước");
        }
        scheduleRepository.delete(schedule);
    }

    @Override
    @Transactional
    public DayOffResponse dayOff(Long accountId, DayOffRequest request) {
        Doctor doctor = findDoctor(accountId);
        return createDayOff(doctor, request, AFFECTING_STATUSES, false);
    }

    @Override
    @Transactional
    public DayOffResponse adminDayOff(Long doctorId, DayOffRequest request) {
        Doctor doctor = doctorRepository.findByIdWithDetails(doctorId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy hồ sơ bác sĩ"));
        return createDayOff(doctor, request,
                List.of(AppointmentStatus.PENDING, AppointmentStatus.CONFIRMED), true);
    }

    private DayOffResponse createDayOff(Doctor doctor, DayOffRequest request,
            List<AppointmentStatus> affectingStatuses, boolean notifyPatients) {
        if (scheduleRepository.existsByDoctorIdAndWorkDateAndIsDayOffTrue(doctor.getId(), request.getWorkDate())) {
            throw new ConflictException("Bác sĩ đã đăng ký nghỉ ngày này");
        }
        WorkSchedule dayOff = scheduleRepository.save(WorkSchedule.builder().doctor(doctor)
                .workDate(request.getWorkDate()).shiftStart(null).shiftEnd(null).isDayOff(true)
                .note(request.getNote() == null || request.getNote().isBlank() ? null : request.getNote().trim()).build());

        List<WorkSchedule> shifts = scheduleRepository.findAllByDoctorIdAndWorkDateAndIsDayOffFalse(doctor.getId(), request.getWorkDate());
        for (WorkSchedule shift : shifts) {
            List<TimeSlot> slots = slotRepository.findAllByScheduleIdOrderByStartTimeAsc(shift.getId());
            slots.stream().filter(s -> s.getStatus() == TimeSlotStatus.AVAILABLE)
                    .forEach(s -> s.setStatus(TimeSlotStatus.CLOSED));
        }
        List<AppointmentResponse> affected = shifts.stream()
                .flatMap(s -> appointmentRepository.findAffectedBySchedule(s.getId(), affectingStatuses).stream())
                .map(AppointmentResponse::fromEntity).toList();
        if (notifyPatients) {
            shifts.stream().flatMap(s -> appointmentRepository.findAffectedBySchedule(s.getId(), affectingStatuses).stream())
                    .filter(a -> a.getPatientProfile().getAccount() != null)
                    .forEach(a -> notificationRepository.save(Notification.builder()
                            .account(a.getPatientProfile().getAccount()).appointment(a)
                            .type(org.example.backend.enums.NotificationType.APPT_RESCHEDULED)
                            .channel(org.example.backend.enums.NotificationChannel.IN_APP)
                            .title("Bác sĩ nghỉ, lịch khám cần được điều phối")
                            .content("Bác sĩ " + doctor.getAccount().getFullName() + " nghỉ ngày " + request.getWorkDate()
                                    + ". Vui lòng liên hệ lễ tân để sắp xếp lại lịch khám.")
                            .status(org.example.backend.enums.NotificationStatus.SENT).sentAt(Instant.now()).build()));
        }
        return DayOffResponse.builder().schedule(WorkScheduleResponse.fromEntity(dayOff))
                .affectedAppointments(affected).build();
    }

    private Doctor findDoctor(Long accountId) {
        return doctorRepository.findByAccountIdWithDetails(accountId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy hồ sơ bác sĩ"));
    }

    private WorkSchedule ownedSchedule(Long accountId, Long scheduleId) {
        return scheduleRepository.findOwned(scheduleId, accountId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy ca làm việc"));
    }

    private void validateShift(LocalDate date, LocalTime start, LocalTime end, Short slotMinutes) {
        if (date == null || start == null || end == null || slotMinutes == null) throw new BadRequestException("Thiếu thông tin ca làm việc");
        LocalDate today = LocalDate.now(CLINIC_ZONE);
        if (date.isBefore(today) || !end.isAfter(start)) throw new BadRequestException("Ngày hoặc giờ ca làm việc không hợp lệ");
        if (slotMinutes < 5 || slotMinutes > 240) throw new BadRequestException("Thời lượng mỗi slot phải từ 5 đến 240 phút");
        Instant startInstant = LocalDateTime.of(date, start).atZone(CLINIC_ZONE).toInstant();
        if (!startInstant.isAfter(Instant.now())) throw new BadRequestException("Không thể đăng ký ca đã bắt đầu");
    }

    private void ensureNoOverlap(Long doctorId, LocalDate date, LocalTime start, LocalTime end, Long excludeId) {
        boolean overlaps = scheduleRepository.findAllByDoctorIdAndWorkDateAndIsDayOffFalse(doctorId, date).stream()
                .filter(s -> excludeId == null || !s.getId().equals(excludeId))
                .anyMatch(s -> start.isBefore(s.getShiftEnd()) && end.isAfter(s.getShiftStart()));
        if (overlaps) throw new ConflictException("Ca làm việc bị trùng với ca khác");
    }

    private void generateSlots(WorkSchedule schedule) {
        int minutes = schedule.getSlotMinutes();
        LocalTime start = schedule.getShiftStart();
        LocalTime end = schedule.getShiftEnd();
        while (!start.plusMinutes(minutes).isAfter(end)) {
            LocalTime slotEnd = start.plusMinutes(minutes);
            Instant startInstant = LocalDateTime.of(schedule.getWorkDate(), start).atZone(CLINIC_ZONE).toInstant();
            Instant endInstant = LocalDateTime.of(schedule.getWorkDate(), slotEnd).atZone(CLINIC_ZONE).toInstant();
            slotRepository.save(TimeSlot.builder().schedule(schedule).doctor(schedule.getDoctor())
                    .startTime(startInstant).endTime(endInstant).status(TimeSlotStatus.AVAILABLE).build());
            start = slotEnd;
        }
    }
}
