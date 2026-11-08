package org.example.backend.service;

import org.example.backend.dto.request.CancelAppointmentRequest;
import org.example.backend.dto.request.CreateAppointmentRequest;
import org.example.backend.dto.request.RescheduleAppointmentRequest;
import org.example.backend.dto.response.AppointmentResponse;
import org.example.backend.enums.AppointmentStatus;
import java.time.Instant;
import java.util.List;

public interface AppointmentService {
    AppointmentResponse create(Long accountId, CreateAppointmentRequest request);
    List<AppointmentResponse> listMine(Long accountId, AppointmentStatus status, Long profileId, Instant from, Instant to);
    AppointmentResponse getMine(Long accountId, Long appointmentId);
    AppointmentResponse cancel(Long accountId, Long appointmentId, CancelAppointmentRequest request);
    AppointmentResponse reschedule(Long accountId, Long appointmentId, RescheduleAppointmentRequest request);
}
