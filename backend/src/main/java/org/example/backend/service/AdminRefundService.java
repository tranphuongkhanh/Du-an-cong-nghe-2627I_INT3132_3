package org.example.backend.service;

import lombok.RequiredArgsConstructor;
import org.example.backend.dto.response.RefundResponse;
import org.example.backend.enums.RefundStatus;
import org.example.backend.repository.RefundRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class AdminRefundService {
    private static final int MAX_PAGE_SIZE = 100;
    private final RefundRepository refunds;

    public Page<RefundResponse> list(RefundStatus status, Pageable pageable) {
        Pageable bounded = PageRequest.of(Math.max(0, pageable.getPageNumber()), Math.min(Math.max(1, pageable.getPageSize()), MAX_PAGE_SIZE));
        return refunds.findForAdmin(status, bounded).map(RefundResponse::fromEntity);
    }

}
