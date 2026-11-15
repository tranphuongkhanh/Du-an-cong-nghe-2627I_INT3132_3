package org.example.backend.service;

import lombok.RequiredArgsConstructor;
import org.example.backend.dto.response.AppointmentResponse;
import org.example.backend.entity.Appointment;
import org.example.backend.enums.AppointmentStatus;
import org.example.backend.exception.ConflictException;
import org.example.backend.exception.ResourceNotFoundException;
import org.example.backend.repository.AppointmentRepository;
import org.example.backend.repository.DoctorRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ReceptionQueueService {
    private static final ZoneId CLINIC_ZONE = ZoneId.of("Asia/Ho_Chi_Minh");
    private final AppointmentRepository appointments;
    private final DoctorRepository doctors;

    @Transactional
    public AppointmentResponse checkIn(Long appointmentId) {
        Appointment appointment = appointments.findForReception(appointmentId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy lịch hẹn"));
        Long doctorId = appointment.getDoctor().getId();
        doctors.findByIdForUpdate(doctorId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy bác sĩ"));
        appointment = appointments.findForReception(appointmentId).orElseThrow();
        if (appointment.getStatus() != AppointmentStatus.CONFIRMED) {
            throw new ConflictException("Chỉ check-in lịch đã xác nhận");
        }

        Instant start = appointment.getSlot().getStartTime().atZone(CLINIC_ZONE).toLocalDate()
                .atStartOfDay(CLINIC_ZONE).toInstant();
        Instant end = start.atZone(CLINIC_ZONE).toLocalDate().plusDays(1).atStartOfDay(CLINIC_ZONE).toInstant();
        int queueNumber = appointments.findMaxQueueNumber(doctorId, start, end) + 1;
        appointment.setQueueNumber(queueNumber);
        appointment.setCheckInTime(Instant.now());
        appointment.setStatus(AppointmentStatus.CHECKED_IN);
        return AppointmentResponse.fromEntity(appointment);
    }

    @Transactional(readOnly = true)
    public List<AppointmentResponse> queue(Long doctorId, LocalDate date) {
        if (!doctors.existsById(doctorId)) {
            throw new ResourceNotFoundException("Không tìm thấy bác sĩ");
        }
        Instant from = date.atStartOfDay(CLINIC_ZONE).toInstant();
        Instant to = date.plusDays(1).atStartOfDay(CLINIC_ZONE).toInstant();
        return appointments.findQueue(doctorId, from, to,
                        List.of(AppointmentStatus.CHECKED_IN, AppointmentStatus.IN_PROGRESS))
                .stream()
                .map(AppointmentResponse::fromEntity)
                .toList();
    }

    @Transactional
    public AppointmentResponse noShow(Long appointmentId) {
        Appointment appointment = appointments.findForReception(appointmentId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy lịch hẹn"));
        if (appointment.getStatus() != AppointmentStatus.CONFIRMED
                && appointment.getStatus() != AppointmentStatus.CHECKED_IN) {
            throw new ConflictException("Chỉ đánh dấu vắng mặt cho lịch đã xác nhận hoặc đã check-in");
        }
        appointment.setStatus(AppointmentStatus.NO_SHOW);
        return AppointmentResponse.fromEntity(appointment);
    }
}
