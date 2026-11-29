package org.example.backend.service;

import lombok.RequiredArgsConstructor;
import org.example.backend.dto.response.AppointmentResponse;
import org.example.backend.entity.Appointment;
import org.example.backend.entity.TimeSlot;
import org.example.backend.enums.AppointmentStatus;
import org.example.backend.exception.BadRequestException;
import org.example.backend.repository.AppointmentRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Predicate;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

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
        Specification<Appointment> filters = (root, query, builder) -> {
            List<Predicate> predicates = new ArrayList<>();

            if (doctorId != null) predicates.add(builder.equal(root.get("doctor").get("id"), doctorId));
            if (specialtyId != null) predicates.add(builder.equal(root.get("doctor").get("specialty").get("id"), specialtyId));
            if (status != null) predicates.add(builder.equal(root.get("status"), status));

            Join<Appointment, TimeSlot> slot = null;
            if (from != null || to != null) {
                slot = root.join("slot", JoinType.INNER);
                if (from != null) predicates.add(builder.greaterThanOrEqualTo(slot.get("startTime"), from));
                if (to != null) predicates.add(builder.lessThanOrEqualTo(slot.get("startTime"), to));
            }

            if (!Long.class.equals(query.getResultType())) {
                if (slot == null) slot = root.join("slot", JoinType.INNER);
                root.fetch("patientProfile", JoinType.INNER);
                root.fetch("doctor", JoinType.INNER).fetch("account", JoinType.INNER);
                root.fetch("service", JoinType.INNER);
                root.fetch("slot", JoinType.INNER);
                query.orderBy(builder.desc(slot.get("startTime")), builder.desc(root.get("id")));
            }

            return builder.and(predicates.toArray(Predicate[]::new));
        };

        return appointments.findAll(filters, boundedPageable)
                .map(AppointmentResponse::fromEntity);
    }
}
