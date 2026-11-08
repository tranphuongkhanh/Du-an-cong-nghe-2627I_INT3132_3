package org.example.backend.dto.request;

import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;

@Getter @Setter
public class DayOffRequest {
    @NotNull @FutureOrPresent private LocalDate workDate;
    @Size(max = 255) private String note;
}
