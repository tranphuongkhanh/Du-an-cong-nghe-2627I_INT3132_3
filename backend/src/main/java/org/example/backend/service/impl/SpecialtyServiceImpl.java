package org.example.backend.service.impl;

import lombok.RequiredArgsConstructor;
import org.example.backend.dto.request.CreateSpecialtyRequest;
import org.example.backend.dto.request.UpdateSpecialtyRequest;
import org.example.backend.dto.request.UpdateSpecialtyStatusRequest;
import org.example.backend.dto.response.SpecialtyResponse;
import org.example.backend.entity.Specialty;
import org.example.backend.exception.ConflictException;
import org.example.backend.exception.ResourceNotFoundException;
import org.example.backend.repository.SpecialtyRepository;
import org.example.backend.service.SpecialtyService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class SpecialtyServiceImpl implements SpecialtyService {

    private final SpecialtyRepository specialtyRepository;

    @Override
    @Transactional(readOnly = true)
    public List<SpecialtyResponse> getActiveSpecialties(String keyword) {
        List<Specialty> specialties;
        if (keyword != null && !keyword.trim().isEmpty()) {
            specialties = specialtyRepository.findByActiveTrueAndNameContainingIgnoreCaseOrderByNameAsc(keyword.trim());
        } else {
            specialties = specialtyRepository.findByActiveTrueOrderByNameAsc();
        }
        return specialties.stream()
                .map(SpecialtyResponse::fromEntity)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public SpecialtyResponse getActiveSpecialtyById(Long id) {
        Specialty specialty = specialtyRepository.findByIdAndActiveTrue(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy chuyên khoa đang hoạt động với ID: " + id));
        return SpecialtyResponse.fromEntity(specialty);
    }

    @Override
    @Transactional(readOnly = true)
    public List<SpecialtyResponse> getAllSpecialties(String keyword, Boolean active) {
        String trimmedKeyword = (keyword != null && !keyword.trim().isEmpty()) ? keyword.trim() : null;
        List<Specialty> specialties;

        if (trimmedKeyword != null) {
            if (active != null) {
                specialties = specialtyRepository.searchByKeywordAndActive(trimmedKeyword, active);
            } else {
                specialties = specialtyRepository.searchByKeyword(trimmedKeyword);
            }
        } else {
            if (active != null) {
                specialties = specialtyRepository.findByActiveOrderByIdDesc(active);
            } else {
                specialties = specialtyRepository.findAllByOrderByIdDesc();
            }
        }

        return specialties.stream()
                .map(SpecialtyResponse::fromEntity)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public SpecialtyResponse getSpecialtyById(Long id) {
        Specialty specialty = specialtyRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy chuyên khoa với ID: " + id));
        return SpecialtyResponse.fromEntity(specialty);
    }

    @Override
    @Transactional
    public SpecialtyResponse createSpecialty(CreateSpecialtyRequest request) {
        String trimmedName = request.getName().trim();
        if (specialtyRepository.existsByNameIgnoreCase(trimmedName)) {
            throw new ConflictException("Tên chuyên khoa '" + trimmedName + "' đã tồn tại trong hệ thống");
        }

        Specialty specialty = Specialty.builder()
                .name(trimmedName)
                .description(request.getDescription())
                .active(request.getActive() != null ? request.getActive() : true)
                .build();

        Specialty savedSpecialty = specialtyRepository.save(specialty);
        return SpecialtyResponse.fromEntity(savedSpecialty);
    }

    @Override
    @Transactional
    public SpecialtyResponse updateSpecialty(Long id, UpdateSpecialtyRequest request) {
        Specialty specialty = specialtyRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy chuyên khoa với ID: " + id));

        String trimmedName = request.getName().trim();
        if (specialtyRepository.existsByNameIgnoreCaseAndIdNot(trimmedName, id)) {
            throw new ConflictException("Tên chuyên khoa '" + trimmedName + "' đã tồn tại trong hệ thống");
        }

        specialty.setName(trimmedName);
        specialty.setDescription(request.getDescription());
        if (request.getActive() != null) {
            specialty.setActive(request.getActive());
        }

        Specialty updatedSpecialty = specialtyRepository.save(specialty);
        return SpecialtyResponse.fromEntity(updatedSpecialty);
    }

    @Override
    @Transactional
    public SpecialtyResponse updateSpecialtyStatus(Long id, UpdateSpecialtyStatusRequest request) {
        Specialty specialty = specialtyRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy chuyên khoa với ID: " + id));

        specialty.setActive(request.getActive());
        Specialty updatedSpecialty = specialtyRepository.save(specialty);
        return SpecialtyResponse.fromEntity(updatedSpecialty);
    }
}

