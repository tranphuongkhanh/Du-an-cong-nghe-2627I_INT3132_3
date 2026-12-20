package org.example.backend.dto.response;

import java.time.Instant;
import java.util.List;
import org.example.backend.dto.response.AiDecision.Status;

public record AiAdviceResponse(Long conversationId, long version, Long profileId, Status status,
                               int followUpCount, Long specialtyId, String specialtyName,
                               boolean emergencyWarning, List<Message> messages, List<Option> options) {
    public record Message(String role, String content) {}
    public record Option(long doctorId, String doctorName, long slotId, Instant startTime) {}
    public record Summary(long id, String title, Instant updatedAt) {}
    public record DemoProfile(long id, String name) {}
}
