package org.example.backend.dto.response;

import lombok.Builder;
import lombok.Getter;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Getter @Builder
public class AdminDashboardResponse {
    private LocalDate from;
    private LocalDate to;
    private Summary summary;
    private List<StatusCount> appointmentsByStatus;
    private List<SpecialtyCount> appointmentsBySpecialty;
    private Revenue revenue;

    @Getter @Builder public static class Summary {
        private long totalAppointments;
        private long cancelledAppointments;
        private long noShowAppointments;
        private double cancellationRate;
        private double noShowRate;
    }
    @Getter @Builder public static class StatusCount {
        private String status;
        private long count;
    }
    @Getter @Builder public static class SpecialtyCount {
        private Long specialtyId;
        private String specialtyName;
        private long count;
    }
    @Getter @Builder public static class Revenue {
        private BigDecimal gross;
        private BigDecimal refunded;
        private BigDecimal net;
    }
}
