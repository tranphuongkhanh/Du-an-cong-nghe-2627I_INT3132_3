package org.example.backend.dto.response;

public record AiDecision(Status status, String text, Long specialtyId) {
    public enum Status { ASK, RECOMMEND, EMERGENCY, INSUFFICIENT }
}
