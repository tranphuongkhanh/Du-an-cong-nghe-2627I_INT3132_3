package org.example.backend.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter @Setter
public class UpdateSystemConfigRequest {
    @NotBlank
    @Size(max = 500)
    private String configValue;
}
