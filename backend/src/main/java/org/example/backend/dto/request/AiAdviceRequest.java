package org.example.backend.dto.request;

import jakarta.validation.constraints.*;
import java.util.UUID;

public record AiAdviceRequest(@NotBlank @Size(max = 1200) String symptoms,
                              @NotNull UUID requestId, @Positive Long conversationId,
                              @Positive Long profileId, @Positive Long version) {}
