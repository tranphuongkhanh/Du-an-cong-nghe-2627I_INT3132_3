package org.example.backend.service;

import lombok.RequiredArgsConstructor;
import org.example.backend.dto.response.AdminDashboardResponse;
import org.example.backend.enums.AppointmentStatus;
import org.example.backend.enums.PaymentStatus;
import org.example.backend.enums.RefundStatus;
import org.example.backend.exception.BadRequestException;
import org.example.backend.repository.AdminDashboardRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.*;
import java.util.List;

@Service
@RequiredArgsConstructor
public class AdminDashboardService {
    private static final ZoneId CLINIC_ZONE = ZoneId.of("Asia/Ho_Chi_Minh");
    private final AdminDashboardRepository dashboard;

    @Transactional(readOnly = true)
    public AdminDashboardResponse get(LocalDate requestedFrom, LocalDate requestedTo) {
        LocalDate to = requestedTo == null ? LocalDate.now(CLINIC_ZONE) : requestedTo;
        LocalDate from = requestedFrom == null ? to.withDayOfMonth(1) : requestedFrom;
        if (from.isAfter(to)) throw new BadRequestException("Ngày from phải trước hoặc bằng to");
        Instant fromInstant = from.atStartOfDay(CLINIC_ZONE).toInstant();
        Instant toExclusive = to.plusDays(1).atStartOfDay(CLINIC_ZONE).toInstant();

        long total = dashboard.countAppointments(fromInstant, toExclusive);
        long cancelled = dashboard.countAppointmentsByStatus(AppointmentStatus.CANCELLED, fromInstant, toExclusive);
        long noShow = dashboard.countAppointmentsByStatus(AppointmentStatus.NO_SHOW, fromInstant, toExclusive);
        List<AdminDashboardResponse.StatusCount> statuses = dashboard.countAppointmentsByStatus(fromInstant, toExclusive).stream()
                .map(row -> AdminDashboardResponse.StatusCount.builder().status(((AppointmentStatus) row[0]).name())
                        .count(((Number) row[1]).longValue()).build()).toList();
        List<AdminDashboardResponse.SpecialtyCount> specialties = dashboard.countAppointmentsBySpecialty(fromInstant, toExclusive).stream()
                .map(row -> AdminDashboardResponse.SpecialtyCount.builder().specialtyId(((Number) row[0]).longValue())
                        .specialtyName((String) row[1]).count(((Number) row[2]).longValue()).build()).toList();
        BigDecimal gross = dashboard.sumPaid(List.of(
                PaymentStatus.PAID, PaymentStatus.REFUNDED, PaymentStatus.PARTIAL_REFUNDED),
                fromInstant, toExclusive);
        BigDecimal refunded = dashboard.sumRefunded(RefundStatus.COMPLETED, fromInstant, toExclusive);
        BigDecimal net = gross.subtract(refunded);
        return AdminDashboardResponse.builder().from(from).to(to)
                .summary(AdminDashboardResponse.Summary.builder().totalAppointments(total).cancelledAppointments(cancelled)
                        .noShowAppointments(noShow).cancellationRate(rate(cancelled, total)).noShowRate(rate(noShow, total)).build())
                .appointmentsByStatus(statuses).appointmentsBySpecialty(specialties)
                .revenue(AdminDashboardResponse.Revenue.builder().gross(gross).refunded(refunded).net(net).build()).build();
    }

    private double rate(long part, long total) {
        if (total == 0) return 0.0;
        return BigDecimal.valueOf(part).multiply(BigDecimal.valueOf(100)).divide(BigDecimal.valueOf(total), 2, RoundingMode.HALF_UP).doubleValue();
    }
}
