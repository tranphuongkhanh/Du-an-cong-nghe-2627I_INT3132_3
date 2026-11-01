package org.example.backend.service;

import org.example.backend.dto.request.CreateServiceRequest;
import org.example.backend.dto.request.UpdateServiceRequest;
import org.example.backend.dto.request.UpdateServiceStatusRequest;
import org.example.backend.dto.response.ServiceResponse;

import java.util.List;

public interface MedicalService {

    // Public
    List<ServiceResponse> getActiveServices(Long specialtyId, String keyword);

    ServiceResponse getActiveServiceById(Long id);

    // Admin
    List<ServiceResponse> getAllServices(Long specialtyId, String keyword, Boolean active);

    ServiceResponse getServiceById(Long id);

    ServiceResponse createService(CreateServiceRequest request);

    ServiceResponse updateService(Long id, UpdateServiceRequest request);

    ServiceResponse updateServiceStatus(Long id, UpdateServiceStatusRequest request);
}

