package org.example.backend.service.impl;

import lombok.RequiredArgsConstructor;
import org.example.backend.dto.request.CancelAppointmentRequest;
import org.example.backend.dto.request.CreateAppointmentRequest;
import org.example.backend.dto.request.RescheduleAppointmentRequest;
import org.example.backend.dto.response.AppointmentResponse;
import org.example.backend.entity.*;
import org.example.backend.enums.*;
import org.example.backend.exception.BadRequestException;
import org.example.backend.exception.ConflictException;
import org.example.backend.exception.ResourceNotFoundException;
import org.example.backend.repository.*;
import org.example.backend.service.AppointmentService;
import org.example.backend.service.TimeSlotAvailability;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class AppointmentServiceImpl implements AppointmentService {
    private final TimeSlotAvailability slotAvailability;
    private final AppointmentRepository appointmentRepository;
    private final PatientProfileRepository profileRepository;
    private final TimeSlotRepository slotRepository;
    private final ServiceRepository serviceRepository;
    private final AccountRepository accountRepository;
    private final PaymentRepository paymentRepository;
    private final RefundRepository refundRepository;
    private final SystemConfigRepository configRepository;
    private final ReviewRepository reviewRepository;

    @Override
    @Transactional
    public AppointmentResponse create(Long accountId, CreateAppointmentRequest request) {
        PatientProfile profile = profileRepository.findByIdAndAccountId(request.getProfileId(), accountId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy hồ sơ bệnh nhân"));
        Account account = accountRepository.findById(accountId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy tài khoản"));
        org.example.backend.entity.Service service = serviceRepository.findActiveByIdWithSpecialty(request.getServiceId())
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy dịch vụ đang hoạt động"));
        TimeSlot slot = lockSlot(request.getSlotId());
        validateAvailableSlot(slot);
        if (!service.getSpecialty().getId().equals(slot.getDoctor().getSpecialty().getId())) {
            throw new BadRequestException("Dịch vụ không thuộc chuyên khoa của bác sĩ đã chọn");
        }

        slot.setStatus(TimeSlotStatus.HELD);
        Appointment appointment = Appointment.builder().slot(slot).patientProfile(profile).doctor(slot.getDoctor())
                .service(service).bookedBy(account).status(AppointmentStatus.PENDING)
                .reason(trimToNull(request.getReason())).fee(service.getPrice())
                .holdExpiresAt(Instant.now().plus(Duration.ofMinutes(configInt("slot_hold_minutes", 10)))).build();
        return deadlines().apply(appointmentRepository.save(appointment));
    }

    @Override
    @Transactional(readOnly = true)
    public List<AppointmentResponse> listMine(Long accountId, AppointmentStatus status, Long profileId, Instant from, Instant to) {
        if (from != null && to != null && from.isAfter(to)) throw new BadRequestException("Thời gian from phải trước to");
        if (profileId != null && !profileRepository.findByIdAndAccountId(profileId, accountId).isPresent()) {
            throw new ResourceNotFoundException("Không tìm thấy hồ sơ bệnh nhân");
        }
        Specification<Appointment> specification = (root, query, builder) -> {
            root.fetch("patientProfile", JoinType.INNER);
            root.fetch("doctor", JoinType.INNER).fetch("account", JoinType.INNER);
            root.fetch("service", JoinType.INNER);
            root.fetch("slot", JoinType.INNER);
            query.distinct(true);

            List<Predicate> predicates = new ArrayList<>();
            predicates.add(builder.equal(root.get("patientProfile").get("account").get("id"), accountId));
            if (profileId != null) {
                predicates.add(builder.equal(root.get("patientProfile").get("id"), profileId));
            }
            if (status != null) {
                predicates.add(builder.equal(root.get("status"), status));
            }
            if (from != null) {
                predicates.add(builder.greaterThanOrEqualTo(root.get("slot").get("startTime"), from));
            }
            if (to != null) {
                predicates.add(builder.lessThanOrEqualTo(root.get("slot").get("startTime"), to));
            }

            query.orderBy(builder.desc(root.get("slot").get("startTime")));
            return builder.and(predicates.toArray(Predicate[]::new));
        };
        var policy = deadlines();
        var reviewedIds = reviewRepository.findReviewedAppointmentIds(accountId);
        return appointmentRepository.findAll(specification).stream()
                .map(appointment -> policy.apply(appointment).toBuilder()
                        .reviewed(reviewedIds.contains(appointment.getId())).build()).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public AppointmentResponse getMine(Long accountId, Long appointmentId) {
        return deadlines().apply(ownedAppointment(accountId, appointmentId));
    }

    @Override
    @Transactional
    public AppointmentResponse cancel(Long accountId, Long appointmentId, CancelAppointmentRequest request) {
        Appointment appointment = appointmentRepository.findOwnedByIdForUpdate(appointmentId, accountId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy lịch hẹn với ID: " + appointmentId));
        if (appointment.getStatus() == AppointmentStatus.CANCELLED || appointment.getStatus() == AppointmentStatus.COMPLETED
                || appointment.getStatus() == AppointmentStatus.NO_SHOW || appointment.getStatus() == AppointmentStatus.IN_PROGRESS
                || appointment.getStatus() == AppointmentStatus.CHECKED_IN) {
            throw new ConflictException("Lịch hẹn hiện tại không thể hủy");
        }
        Instant now = Instant.now();
        if (appointment.isHoldExpired(now)) {
            throw new ConflictException("Lịch hẹn đã hết hạn giữ chỗ");
        }
        if (now.isAfter(deadlines().cancelUntil(appointment))) {
            throw new ConflictException("Đã quá hạn được phép hủy lịch");
        }
        TimeSlot slot = lockSlot(appointment.getSlot().getId());
        slotAvailability.release(slot);
        appointment.setStatus(AppointmentStatus.CANCELLED);
        appointment.setHoldExpiresAt(null);
        appointment.setCancelledAt(now);
        appointment.setCancelledBy(accountRepository.getReferenceById(accountId));
        appointment.setCancelReason(request == null ? null : trimToNull(request.getReason()));

        List<Payment> paidPayments = paymentRepository.findByAppointmentIdAndStatus(appointmentId, PaymentStatus.PAID);
        for (Payment payment : paidPayments) {
            if (payment.getMethod() != PaymentMethod.ONLINE || !"SEPAY".equals(payment.getGateway())) continue;
            BigDecimal refundAmount = refundAmount(payment.getAmount(), appointment.getSlot().getStartTime(), now);
            if (refundAmount.signum() > 0) {
                refundRepository.save(Refund.builder().payment(payment).amount(refundAmount)
                        .reason(appointment.getCancelReason() == null ? "Bệnh nhân hủy lịch" : appointment.getCancelReason()).build());
            }
        }
        return AppointmentResponse.fromEntity(appointmentRepository.save(appointment));
    }

    @Override
    @Transactional
    public AppointmentResponse reschedule(Long accountId, Long appointmentId, RescheduleAppointmentRequest request) {
        Appointment appointment = appointmentRepository.findOwnedByIdForUpdate(appointmentId, accountId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy lịch hẹn với ID: " + appointmentId));
        if (appointment.getStatus() != AppointmentStatus.PENDING && appointment.getStatus() != AppointmentStatus.CONFIRMED) {
            throw new ConflictException("Chỉ lịch PENDING hoặc CONFIRMED mới được đổi lịch");
        }
        Instant now = Instant.now();
        if (appointment.isHoldExpired(now)) {
            throw new ConflictException("Lịch hẹn đã hết hạn giữ chỗ");
        }
        var policy = deadlines();
        if (now.isAfter(policy.rescheduleUntil(appointment))) {
            throw new ConflictException("Đã quá hạn được phép đổi lịch");
        }
        if (request.getSlotId().equals(appointment.getSlot().getId())) return policy.apply(appointment);
        TimeSlot newSlot = lockSlot(request.getSlotId());
        validateAvailableSlot(newSlot);
        if (!newSlot.getDoctor().getId().equals(appointment.getDoctor().getId())) {
            throw new BadRequestException("Chỉ có thể đổi sang khung giờ khác của cùng bác sĩ");
        }
        TimeSlot oldSlot = lockSlot(appointment.getSlot().getId());
        slotAvailability.release(oldSlot);
        newSlot.setStatus(appointment.getStatus() == AppointmentStatus.CONFIRMED
                ? TimeSlotStatus.BOOKED : TimeSlotStatus.HELD);
        appointment.setSlot(newSlot);
        appointment.setHoldExpiresAt(appointment.getStatus() == AppointmentStatus.PENDING
                ? now.plus(Duration.ofMinutes(configInt("slot_hold_minutes", 10))) : null);
        return policy.apply(appointmentRepository.save(appointment));
    }

    private Appointment ownedAppointment(Long accountId, Long id) {
        return appointmentRepository.findOwnedById(id, accountId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy lịch hẹn với ID: " + id));
    }

    private TimeSlot lockSlot(Long id) {
        return slotRepository.findByIdForUpdate(id).orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy khung giờ"));
    }

    private void validateAvailableSlot(TimeSlot slot) {
        slotAvailability.requireWorkingDay(slot);
        if (slot.getStatus() != TimeSlotStatus.AVAILABLE) throw new ConflictException("Khung giờ này không còn trống");
        if (!Boolean.TRUE.equals(slot.getDoctor().getActive())) throw new ConflictException("Bác sĩ hiện không nhận lịch");
        if (!slot.getStartTime().isAfter(Instant.now())) throw new BadRequestException("Không thể đặt lịch trong quá khứ");
    }

    private Deadlines deadlines() {
        return new Deadlines(configInt("cancel_deadline_hours", 2), configInt("reschedule_deadline_hours", 2));
    }

    private record Deadlines(int cancelHours, int rescheduleHours) {
        Instant cancelUntil(Appointment appointment) {
            return appointment.getSlot().getStartTime().minus(Duration.ofHours(cancelHours));
        }

        Instant rescheduleUntil(Appointment appointment) {
            return appointment.getSlot().getStartTime().minus(Duration.ofHours(rescheduleHours));
        }

        AppointmentResponse apply(Appointment appointment) {
            var response = AppointmentResponse.fromEntity(appointment);
            if (appointment.getStatus() != AppointmentStatus.PENDING
                    && appointment.getStatus() != AppointmentStatus.CONFIRMED) return response;
            return response.toBuilder().cancelUntil(cancelUntil(appointment))
                    .rescheduleUntil(rescheduleUntil(appointment)).build();
        }
    }

    private int configInt(String key, int fallback) {
        return configRepository.findById(key).map(c -> {
            try { return Integer.parseInt(c.getConfigValue()); } catch (NumberFormatException ignored) { return fallback; }
        }).orElse(fallback);
    }

    private BigDecimal refundAmount(BigDecimal paid, Instant appointmentTime, Instant now) {
        long hours = Duration.between(now, appointmentTime).toHours();
        int fullRefundHours = configInt("refund_full_hours", 24);
        int partialPercent = configInt("refund_partial_percent", 50);
        BigDecimal fraction = hours >= fullRefundHours ? BigDecimal.ONE
                : BigDecimal.valueOf(Math.max(0, Math.min(100, partialPercent))).movePointLeft(2);
        return paid.multiply(fraction).setScale(0, RoundingMode.DOWN);
    }

    private String trimToNull(String value) { return value == null || value.isBlank() ? null : value.trim(); }
}
