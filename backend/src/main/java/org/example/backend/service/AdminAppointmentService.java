package org.example.backend.service;

import lombok.RequiredArgsConstructor;
import org.example.backend.dto.response.AppointmentResponse;
import org.example.backend.enums.AppointmentStatus;
import org.example.backend.exception.BadRequestException;
import org.example.backend.repository.AppointmentRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.Instant;

@Service
@RequiredArgsConstructor
public class AdminAppointmentService {
    private static final int MAX_PAGE_SIZE = 100;
    private final AppointmentRepository appointments;

    @Transactional(readOnly = true)
    public Page<AppointmentResponse> search(Long doctorId, Long specialtyId, AppointmentStatus status,
            Instant from, Instant to, Pageable pageable) {
        if (from != null && to != null && from.isAfter(to))
            throw new BadRequestException("Thời gian from phải trước hoặc bằng to");
        int size = Math.min(Math.max(pageable.getPageSize(), 1), MAX_PAGE_SIZE);
        Pageable boundedPageable = PageRequest.of(Math.max(pageable.getPageNumber(), 0), size);
        return appointments.searchAdminAppointments(doctorId, specialtyId, status, from, to, boundedPageable)
                .map(AppointmentResponse::fromEntity);
    }
}
