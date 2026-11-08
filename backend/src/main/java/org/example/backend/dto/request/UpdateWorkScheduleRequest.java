package org.example.backend.dto.request;

import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;
import java.time.LocalDate;
import java.time.LocalTime;

@Getter @Setter
public class UpdateWorkScheduleRequest {
    @NotNull @FutureOrPresent private LocalDate workDate;
    @NotNull private LocalTime shiftStart;
    @NotNull private LocalTime shiftEnd;
    @NotNull @Min(5) @Max(240) private Short slotMinutes;
}
