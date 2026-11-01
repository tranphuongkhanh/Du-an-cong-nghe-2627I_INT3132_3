package org.example.backend.service.impl;

import lombok.RequiredArgsConstructor;
import org.example.backend.dto.request.CreateServiceRequest;
import org.example.backend.dto.request.UpdateServiceRequest;
import org.example.backend.dto.request.UpdateServiceStatusRequest;
import org.example.backend.dto.response.ServiceResponse;
import org.example.backend.entity.Service;
import org.example.backend.entity.Specialty;
import org.example.backend.exception.ConflictException;
import org.example.backend.exception.ResourceNotFoundException;
import org.example.backend.repository.ServiceRepository;
import org.example.backend.repository.SpecialtyRepository;
import org.example.backend.service.MedicalService;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@org.springframework.stereotype.Service
@RequiredArgsConstructor
public class MedicalServiceImpl implements MedicalService {

    private final ServiceRepository serviceRepository;
    private final SpecialtyRepository specialtyRepository;

    @Override
    @Transactional(readOnly = true)
    public List<ServiceResponse> getActiveServices(Long specialtyId, String keyword) {
        String trimmedKeyword = (keyword != null && !keyword.trim().isEmpty()) ? keyword.trim() : null;
        List<Service> services;

        if (trimmedKeyword != null) {
            if (specialtyId != null) {
                services = serviceRepository.searchActiveBySpecialtyIdAndKeyword(specialtyId, trimmedKeyword);
            } else {
                services = serviceRepository.searchActiveByKeyword(trimmedKeyword);
            }
        } else {
            if (specialtyId != null) {
                services = serviceRepository.findActiveBySpecialtyId(specialtyId);
            } else {
                services = serviceRepository.findActiveWithSpecialty();
            }
        }

        return services.stream()
                .map(ServiceResponse::fromEntity)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public ServiceResponse getActiveServiceById(Long id) {
        Service service = serviceRepository.findActiveByIdWithSpecialty(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy dịch vụ đang hoạt động với ID: " + id));
        return ServiceResponse.fromEntity(service);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ServiceResponse> getAllServices(Long specialtyId, String keyword, Boolean active) {
        String trimmedKeyword = (keyword != null && !keyword.trim().isEmpty()) ? keyword.trim() : null;
        List<Service> services;

        if (trimmedKeyword != null) {
            if (specialtyId != null) {
                if (active != null) {
                    services = serviceRepository.searchBySpecialtyIdAndKeywordAndActiveWithSpecialtyOrderByIdDesc(specialtyId, trimmedKeyword, active);
                } else {
                    services = serviceRepository.searchBySpecialtyIdAndKeywordWithSpecialtyOrderByIdDesc(specialtyId, trimmedKeyword);
                }
            } else {
                if (active != null) {
                    services = serviceRepository.searchByKeywordAndActiveWithSpecialtyOrderByIdDesc(trimmedKeyword, active);
                } else {
                    services = serviceRepository.searchByKeywordWithSpecialtyOrderByIdDesc(trimmedKeyword);
                }
            }
        } else {
            if (specialtyId != null) {
                if (active != null) {
                    services = serviceRepository.findBySpecialtyIdAndActiveWithSpecialtyOrderByIdDesc(specialtyId, active);
                } else {
                    services = serviceRepository.findBySpecialtyIdWithSpecialtyOrderByIdDesc(specialtyId);
                }
            } else {
                if (active != null) {
                    services = serviceRepository.findByActiveWithSpecialtyOrderByIdDesc(active);
                } else {
                    services = serviceRepository.findAllWithSpecialtyOrderByIdDesc();
                }
            }
        }

        return services.stream()
                .map(ServiceResponse::fromEntity)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public ServiceResponse getServiceById(Long id) {
        Service service = serviceRepository.findByIdWithSpecialty(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy dịch vụ với ID: " + id));
        return ServiceResponse.fromEntity(service);
    }

    @Override
    @Transactional
    public ServiceResponse createService(CreateServiceRequest request) {
        Specialty specialty = specialtyRepository.findById(request.getSpecialtyId())
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy chuyên khoa với ID: " + request.getSpecialtyId()));

        String trimmedName = request.getName().trim();
        if (serviceRepository.existsByNameIgnoreCaseAndSpecialtyId(trimmedName, specialty.getId())) {
            throw new ConflictException("Tên dịch vụ '" + trimmedName + "' đã tồn tại trong chuyên khoa này");
        }

        Service service = Service.builder()
                .specialty(specialty)
                .name(trimmedName)
                .description(request.getDescription())
                .price(request.getPrice())
                .active(request.getActive() != null ? request.getActive() : true)
                .build();

        Service savedService = serviceRepository.save(service);
        return ServiceResponse.fromEntity(savedService);
    }

    @Override
    @Transactional
    public ServiceResponse updateService(Long id, UpdateServiceRequest request) {
        Service service = serviceRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy dịch vụ với ID: " + id));

        Specialty specialty = specialtyRepository.findById(request.getSpecialtyId())
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy chuyên khoa với ID: " + request.getSpecialtyId()));

        String trimmedName = request.getName().trim();
        if (serviceRepository.existsByNameIgnoreCaseAndSpecialtyIdAndIdNot(trimmedName, specialty.getId(), id)) {
            throw new ConflictException("Tên dịch vụ '" + trimmedName + "' đã tồn tại trong chuyên khoa này");
        }

        service.setSpecialty(specialty);
        service.setName(trimmedName);
        service.setDescription(request.getDescription());
        service.setPrice(request.getPrice());
        if (request.getActive() != null) {
            service.setActive(request.getActive());
        }

        Service updatedService = serviceRepository.save(service);
        return ServiceResponse.fromEntity(updatedService);
    }

    @Override
    @Transactional
    public ServiceResponse updateServiceStatus(Long id, UpdateServiceStatusRequest request) {
        Service service = serviceRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy dịch vụ với ID: " + id));

        service.setActive(request.getActive());
        Service updatedService = serviceRepository.save(service);
        return ServiceResponse.fromEntity(updatedService);
    }
}

