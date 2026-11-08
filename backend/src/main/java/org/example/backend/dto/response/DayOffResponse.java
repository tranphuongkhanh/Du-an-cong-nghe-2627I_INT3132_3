package org.example.backend.dto.response;

import lombok.Builder;
import lombok.Getter;
import java.util.List;

@Getter @Builder
public class DayOffResponse {
    private WorkScheduleResponse schedule;
    private List<AppointmentResponse> affectedAppointments;
}
