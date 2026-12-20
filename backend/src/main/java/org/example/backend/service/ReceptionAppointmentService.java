package org.example.backend.service;

import lombok.RequiredArgsConstructor;
import org.example.backend.dto.request.ReceptionCreateAppointmentRequest;
import org.example.backend.dto.response.AppointmentResponse;
import org.example.backend.entity.Appointment;
import org.example.backend.enums.AppointmentStatus;
import org.example.backend.enums.TimeSlotStatus;
import org.example.backend.enums.PaymentMethod;
import org.example.backend.enums.PaymentStatus;
import org.example.backend.exception.ConflictException;
import org.example.backend.exception.ResourceNotFoundException;
import org.example.backend.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ReceptionAppointmentService {
    private static final ZoneId CLINIC_ZONE = ZoneId.of("Asia/Ho_Chi_Minh");
    private final TimeSlotAvailability slotAvailability;
    private final AppointmentRepository appointments;
    private final PatientProfileRepository profiles;
    private final TimeSlotRepository slots;
    private final org.example.backend.repository.ServiceRepository services;
    private final AccountRepository accounts;
    private final SystemConfigRepository configs;
    private final PaymentRepository payments;

    @Transactional(readOnly = true)
    public List<AppointmentResponse> search(Long doctorId, Long specialtyId, LocalDate date,
            AppointmentStatus status, String query) {
        Instant from = date == null ? null : date.atStartOfDay(CLINIC_ZONE).toInstant();
        Instant to = date == null ? null : date.plusDays(1).atStartOfDay(CLINIC_ZONE).toInstant();
        String keyword = query == null || query.isBlank() ? null : query.trim();
        List<Appointment> matches;
        if (date == null) {
            matches = keyword == null
                    ? appointments.searchReceptionAppointmentsAnyDateWithoutKeyword(doctorId, specialtyId, status)
                    : appointments.searchReceptionAppointmentsAnyDate(doctorId, specialtyId, status, keyword);
        } else {
            matches = keyword == null
                    ? appointments.searchReceptionAppointmentsWithoutKeyword(doctorId, specialtyId, status, from, to)
                    : appointments.searchReceptionAppointments(doctorId, specialtyId, status, from, to, keyword);
        }
        return matches
                .stream().map(AppointmentResponse::fromEntity).toList();
    }

    @Transactional
    public AppointmentResponse create(Long receptionistId, ReceptionCreateAppointmentRequest request) {
        var profile = profiles.findById(request.getPatientProfileId())
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy hồ sơ bệnh nhân"));
        var service = services.findActiveByIdWithSpecialty(request.getServiceId())
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy dịch vụ đang hoạt động"));
        var slot = slots.findByIdForUpdate(request.getSlotId())
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy khung giờ"));
        slotAvailability.requireWorkingDay(slot);
        if (slot.getStatus() != TimeSlotStatus.AVAILABLE || !slot.getStartTime().isAfter(Instant.now())) {
            throw new ConflictException("Khung giờ này không còn trống");
        }
        if (!service.getSpecialty().getId().equals(slot.getDoctor().getSpecialty().getId())) {
            throw new ConflictException("Dịch vụ không thuộc chuyên khoa của bác sĩ đã chọn");
        }
        slot.setStatus(TimeSlotStatus.HELD);
        Appointment appointment = Appointment.builder().slot(slot).patientProfile(profile).doctor(slot.getDoctor())
                .service(service).bookedBy(accounts.getReferenceById(receptionistId)).status(AppointmentStatus.PENDING)
                .reason(request.getReason() == null ? null : request.getReason().trim()).fee(service.getPrice())
                .holdExpiresAt(Instant.now().plus(Duration.ofMinutes(configInt("slot_hold_minutes", 10)))).build();
        return AppointmentResponse.fromEntity(appointments.save(appointment));
    }

    @Transactional
    public AppointmentResponse confirm(Long id) {
        Appointment appointment = get(id);
        if (appointment.getStatus() != AppointmentStatus.PENDING) throw new ConflictException("Chỉ xác nhận lịch PENDING");
        if (appointment.isHoldExpired(Instant.now())) throw new ConflictException("Lịch hẹn đã hết hạn giữ chỗ");
        appointment.getSlot().setStatus(TimeSlotStatus.BOOKED);
        appointment.setHoldExpiresAt(null);
        appointment.setStatus(AppointmentStatus.CONFIRMED);
        return AppointmentResponse.fromEntity(appointment);
    }

    @Transactional
    public AppointmentResponse cancel(Long receptionistId, Long id, String reason) {
        Appointment appointment = get(id);
        if (appointment.getStatus() != AppointmentStatus.PENDING && appointment.getStatus() != AppointmentStatus.CONFIRMED)
            throw new ConflictException("Không thể hủy lịch ở trạng thái hiện tại");
        slotAvailability.release(slots.findByIdForUpdate(appointment.getSlot().getId()).orElseThrow());
        appointment.setStatus(AppointmentStatus.CANCELLED);
        appointment.setCancelledAt(Instant.now());
        appointment.setCancelReason(reason);
        appointment.setCancelledBy(accounts.getReferenceById(receptionistId));
        appointment.setHoldExpiresAt(null);
        return AppointmentResponse.fromEntity(appointment);
    }

    @Transactional
    public AppointmentResponse reschedule(Long id, Long newSlotId) {
        Appointment appointment = get(id);
        if (appointment.getStatus() != AppointmentStatus.PENDING && appointment.getStatus() != AppointmentStatus.CONFIRMED)
            throw new ConflictException("Chỉ đổi lịch PENDING hoặc CONFIRMED");
        if (appointment.isHoldExpired(Instant.now())) throw new ConflictException("Lịch hẹn đã hết hạn giữ chỗ");
        var newSlot = slots.findByIdForUpdate(newSlotId).orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy khung giờ mới"));
        slotAvailability.requireWorkingDay(newSlot);
        if (newSlot.getStatus() != TimeSlotStatus.AVAILABLE || !newSlot.getStartTime().isAfter(Instant.now()))
            throw new ConflictException("Khung giờ mới không còn trống");
        if (!newSlot.getDoctor().getId().equals(appointment.getDoctor().getId()))
            throw new ConflictException("Đổi lịch phải cùng bác sĩ; dùng chức năng phân công để đổi bác sĩ");
        slotAvailability.release(slots.findByIdForUpdate(appointment.getSlot().getId()).orElseThrow());
        newSlot.setStatus(appointment.getStatus() == AppointmentStatus.CONFIRMED ? TimeSlotStatus.BOOKED : TimeSlotStatus.HELD);
        appointment.setSlot(newSlot);
        return AppointmentResponse.fromEntity(appointment);
    }

    @Transactional
    public AppointmentResponse receiveCash(Long receptionistId, Long id) {
        Appointment appointment = get(id);
        if (appointment.getStatus() != AppointmentStatus.PENDING
                && appointment.getStatus() != AppointmentStatus.CONFIRMED) {
            throw new ConflictException("Chỉ ghi nhận tiền mặt cho lịch PENDING hoặc CONFIRMED");
        }
        Instant paidAt = Instant.now();
        if (appointment.isHoldExpired(paidAt)) throw new ConflictException("Lịch hẹn đã hết hạn giữ chỗ");
        if (payments.existsByAppointmentIdAndStatus(id, PaymentStatus.PAID)) {
            throw new ConflictException("Lịch hẹn đã được thanh toán");
        }

        var payment = org.example.backend.entity.Payment.builder()
                .appointment(appointment)
                .amount(appointment.getFee())
                .method(PaymentMethod.CASH)
                .status(PaymentStatus.PAID)
                .txnRef("CASH-" + java.util.UUID.randomUUID())
                .receivedBy(accounts.getReferenceById(receptionistId))
                .paidAt(paidAt)
                .build();
        payments.save(payment);

        appointment.getSlot().setStatus(TimeSlotStatus.BOOKED);
        appointment.setStatus(AppointmentStatus.CONFIRMED);
        appointment.setHoldExpiresAt(null);
        return AppointmentResponse.fromEntity(appointment);
    }

    private Appointment get(Long id) {
        return appointments.findByIdForUpdate(id).orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy lịch hẹn"));
    }

    private int configInt(String key, int fallback) {
        return configs.findById(key).map(c -> {
            try { return Integer.parseInt(c.getConfigValue()); }
            catch (NumberFormatException ignored) { return fallback; }
        }).orElse(fallback);
    }
}
