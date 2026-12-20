package org.example.backend.service;

import lombok.RequiredArgsConstructor;
import org.example.backend.dto.request.CancelAppointmentRequest;
import org.example.backend.dto.response.AppointmentResponse;
import org.example.backend.entity.Refund;
import org.example.backend.enums.AppointmentStatus;
import org.example.backend.enums.PaymentStatus;
import org.example.backend.enums.RefundStatus;
import org.example.backend.enums.TimeSlotStatus;
import org.example.backend.exception.ConflictException;
import org.example.backend.exception.BadRequestException;
import org.example.backend.exception.ResourceNotFoundException;
import org.example.backend.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.Instant;
import java.time.LocalDate;
import java.time.DayOfWeek;
import java.time.ZoneId;
import java.util.List;

@Service
@RequiredArgsConstructor
public class DoctorAppointmentService {
    private static final ZoneId CLINIC_ZONE = ZoneId.of("Asia/Ho_Chi_Minh");
    private final TimeSlotAvailability slotAvailability;
    private final AppointmentRepository appointments;
    private final DoctorRepository doctors;
    private final PaymentRepository payments;
    private final RefundRepository refunds;

    @Transactional(readOnly = true)
    public List<AppointmentResponse> listRange(Long accountId, LocalDate fromDate, LocalDate toDate, AppointmentStatus status) {
        if (fromDate == null || toDate == null || toDate.isBefore(fromDate)) {
            throw new BadRequestException("Vui lòng chọn khoảng ngày hợp lệ");
        }
        var from = fromDate.atStartOfDay(CLINIC_ZONE).toInstant();
        var to = toDate.plusDays(1).atStartOfDay(CLINIC_ZONE).toInstant();
        return appointments.findDoctorAppointments(accountId, from, to, status)
                .stream().map(AppointmentResponse::fromEntity).toList();
    }

    @Transactional(readOnly = true)
    public List<AppointmentResponse> list(Long accountId, LocalDate date, String view, AppointmentStatus status) {
        LocalDate startDate = date;
        LocalDate endDate = date.plusDays(1);
        if ("week".equalsIgnoreCase(view)) {
            startDate = date.with(DayOfWeek.MONDAY);
            endDate = startDate.plusDays(7);
        } else if (view != null && !"day".equalsIgnoreCase(view)) {
            throw new BadRequestException("view chỉ nhận day hoặc week");
        }
        var from = startDate.atStartOfDay(CLINIC_ZONE).toInstant();
        var to = endDate.atStartOfDay(CLINIC_ZONE).toInstant();
        return appointments.findDoctorAppointments(accountId, from, to, status)
                .stream().map(AppointmentResponse::fromEntity).toList();
    }

    @Transactional
    public AppointmentResponse confirm(Long accountId, Long id) {
        var appointment = assigned(accountId, id);
        if (appointment.getStatus() != AppointmentStatus.PENDING) {
            throw new ConflictException("Chỉ xác nhận lịch PENDING");
        }
        if (appointment.isHoldExpired(Instant.now())) {
            throw new ConflictException("Lịch hẹn đã hết hạn giữ chỗ");
        }
        appointment.getSlot().setStatus(TimeSlotStatus.BOOKED);
        appointment.setStatus(AppointmentStatus.CONFIRMED);
        appointment.setHoldExpiresAt(null);
        return AppointmentResponse.fromEntity(appointment);
    }

    @Transactional
    public AppointmentResponse reject(Long accountId, Long id, CancelAppointmentRequest request) {
        var appointment = assigned(accountId, id);
        if (appointment.getStatus() != AppointmentStatus.PENDING) {
            throw new ConflictException("Chỉ từ chối lịch PENDING");
        }
        String reason = request == null || request.getReason() == null || request.getReason().isBlank()
                ? "Bác sĩ từ chối lịch hẹn"
                : request.getReason().trim();
        slotAvailability.release(appointment.getSlot());
        appointment.setStatus(AppointmentStatus.CANCELLED);
        appointment.setCancelledAt(java.time.Instant.now());
        appointment.setCancelledBy(doctors.findByAccountIdWithDetails(accountId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy hồ sơ bác sĩ")).getAccount());
        appointment.setCancelReason(reason);
        appointment.setHoldExpiresAt(null);
        for (var payment : payments.findByAppointmentIdAndStatus(id, PaymentStatus.PAID)) {
            if (payment.getMethod() != org.example.backend.enums.PaymentMethod.ONLINE || !"SEPAY".equals(payment.getGateway())) continue;
            refunds.save(Refund.builder()
                    .payment(payment)
                    .amount(payment.getAmount())
                    .reason(reason)
                    .status(RefundStatus.REQUESTED)
                    .build());
        }
        return AppointmentResponse.fromEntity(appointment);
    }

    @Transactional
    public AppointmentResponse noShow(Long accountId, Long id) {
        var appointment = assigned(accountId, id);
        if (appointment.getStatus() != AppointmentStatus.CONFIRMED) {
            throw new ConflictException("Chỉ đánh dấu vắng mặt cho lịch CONFIRMED");
        }
        appointment.setStatus(AppointmentStatus.NO_SHOW);
        return AppointmentResponse.fromEntity(appointment);
    }

    private org.example.backend.entity.Appointment assigned(Long accountId, Long id) {
        return appointments.findAssignedToDoctorForUpdate(id, accountId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy lịch được phân công"));
    }
}
