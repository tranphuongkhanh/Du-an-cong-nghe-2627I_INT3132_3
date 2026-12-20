package org.example.backend.service;

import lombok.RequiredArgsConstructor;
import org.example.backend.dto.request.ReassignAppointmentRequest;
import org.example.backend.dto.response.AppointmentResponse;
import org.example.backend.entity.Notification;
import org.example.backend.enums.*;
import org.example.backend.exception.ConflictException;
import org.example.backend.exception.ResourceNotFoundException;
import org.example.backend.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDate;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ReceptionAffectedAppointmentService {
    private static final List<AppointmentStatus> AFFECTED = List.of(
            AppointmentStatus.PENDING, AppointmentStatus.CONFIRMED);
    private final TimeSlotAvailability slotAvailability;
    private final AppointmentRepository appointments;
    private final WorkScheduleRepository schedules;
    private final DoctorRepository doctors;
    private final TimeSlotRepository slots;
    private final NotificationRepository notifications;

    @Transactional(readOnly = true)
    public List<AppointmentResponse> affected(Long doctorId, LocalDate date) {
        if (!doctors.existsById(doctorId)) {
            throw new ResourceNotFoundException("Không tìm thấy bác sĩ");
        }
        var dayOff = schedules.findAllByDoctorIdAndWorkDateAndIsDayOffTrue(doctorId, date);
        if (dayOff.isEmpty()) {
            throw new ResourceNotFoundException("Không tìm thấy ngày nghỉ của bác sĩ vào ngày đã chọn");
        }
        return schedules.findAllByDoctorIdAndWorkDateAndIsDayOffFalse(doctorId, date).stream()
                .flatMap(schedule -> appointments.findAffectedBySchedule(schedule.getId(), AFFECTED).stream())
                .map(AppointmentResponse::fromEntity)
                .toList();
    }

    @Transactional
    public AppointmentResponse reassign(Long id, ReassignAppointmentRequest request) {
        var appointment = appointments.findByIdForUpdate(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy lịch hẹn"));
        if (!AFFECTED.contains(appointment.getStatus())) {
            throw new ConflictException("Chỉ điều phối lịch PENDING hoặc CONFIRMED");
        }
        if (appointment.isHoldExpired(java.time.Instant.now())) {
            throw new ConflictException("Lịch hẹn đã hết hạn giữ chỗ");
        }
        var newDoctor = doctors.findByIdWithDetails(request.getNewDoctorId())
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy bác sĩ mới"));
        var newSlot = slots.findByIdForUpdate(request.getNewSlotId())
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy khung giờ mới"));
        if (!newSlot.getDoctor().getId().equals(newDoctor.getId())) {
            throw new ConflictException("Khung giờ mới không thuộc bác sĩ được chọn");
        }
        slotAvailability.requireWorkingDay(newSlot);
        if (!Boolean.TRUE.equals(newDoctor.getActive()) || newSlot.getStatus() != TimeSlotStatus.AVAILABLE
                || !newSlot.getStartTime().isAfter(java.time.Instant.now())) {
            throw new ConflictException("Bác sĩ hoặc khung giờ mới không khả dụng");
        }
        if (!appointment.getService().getSpecialty().getId().equals(newDoctor.getSpecialty().getId())) {
            throw new ConflictException("Bác sĩ mới không thuộc chuyên khoa của dịch vụ đã đặt");
        }

        var oldSlot = slots.findByIdForUpdate(appointment.getSlot().getId())
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy khung giờ hiện tại"));
        slotAvailability.release(oldSlot);
        newSlot.setStatus(appointment.getStatus() == AppointmentStatus.CONFIRMED
                ? TimeSlotStatus.BOOKED : TimeSlotStatus.HELD);
        appointment.setDoctor(newDoctor);
        appointment.setSlot(newSlot);
        if (appointment.getStatus() == AppointmentStatus.PENDING) {
            appointment.setHoldExpiresAt(java.time.Instant.now().plusSeconds(600));
        }

        var account = appointment.getPatientProfile().getAccount();
        if (account != null && !notifications.existsByAppointmentIdAndTypeAndChannel(
                id, NotificationType.APPT_RESCHEDULED, NotificationChannel.IN_APP)) {
            notifications.save(Notification.builder()
                    .account(account)
                    .appointment(appointment)
                    .type(NotificationType.APPT_RESCHEDULED)
                    .channel(NotificationChannel.IN_APP)
                    .title("Lịch khám đã được điều phối")
                    .content("Lịch khám của bạn đã được chuyển sang bác sĩ "
                            + newDoctor.getAccount().getFullName() + ".")
                    .status(NotificationStatus.SENT)
                    .sentAt(java.time.Instant.now())
                    .build());
        }
        return AppointmentResponse.fromEntity(appointment);
    }
}
