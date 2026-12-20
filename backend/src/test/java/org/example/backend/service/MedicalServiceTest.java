package org.example.backend.service;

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
import org.example.backend.service.impl.MedicalServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class MedicalServiceTest {

    @Mock
    private ServiceRepository serviceRepository;

    @Mock
    private SpecialtyRepository specialtyRepository;

    @InjectMocks
    private MedicalServiceImpl medicalService;

    private Specialty specialty;
    private Service service1;

    @BeforeEach
    void setUp() {
        specialty = Specialty.builder()
                .id(1L)
                .name("Khoa Nhi")
                .description("Chăm sóc trẻ em")
                .active(true)
                .build();

        service1 = Service.builder()
                .id(1L)
                .specialty(specialty)
                .name("Khám Nhi tổng quát")
                .description("Khám tổng thể cho trẻ")
                .price(new BigDecimal("200000"))
                .active(true)
                .createdAt(Instant.now())
                .updatedAt(Instant.now())
                .build();
    }

    @Test
    @DisplayName("getActiveServices - Không có bộ lọc - Trả về danh sách dịch vụ active")
    void getActiveServices_WithoutFilters_ReturnsList() {
        when(serviceRepository.findActiveWithSpecialty()).thenReturn(List.of(service1));

        List<ServiceResponse> result = medicalService.getActiveServices(null, null);

        assertEquals(1, result.size());
        assertEquals("Khám Nhi tổng quát", result.get(0).getName());
        assertEquals("Khoa Nhi", result.get(0).getSpecialtyName());
        verify(serviceRepository).findActiveWithSpecialty();
    }

    @Test
    @DisplayName("getActiveServices - Lọc theo specialtyId - Trả về danh sách theo chuyên khoa")
    void getActiveServices_WithSpecialtyId_ReturnsFilteredList() {
        when(serviceRepository.findActiveBySpecialtyId(1L)).thenReturn(List.of(service1));

        List<ServiceResponse> result = medicalService.getActiveServices(1L, null);

        assertEquals(1, result.size());
        assertEquals(1L, result.get(0).getSpecialtyId());
        verify(serviceRepository).findActiveBySpecialtyId(1L);
    }

    @Test
    @DisplayName("getActiveServiceById - Tìm thấy - Trả về ServiceResponse")
    void getActiveServiceById_Found_ReturnsResponse() {
        when(serviceRepository.findActiveByIdWithSpecialty(1L)).thenReturn(Optional.of(service1));

        ServiceResponse result = medicalService.getActiveServiceById(1L);

        assertNotNull(result);
        assertEquals(1L, result.getId());
        assertEquals("Khám Nhi tổng quát", result.getName());
    }

    @Test
    @DisplayName("getActiveServiceById - Không tìm thấy - Ném ResourceNotFoundException")
    void getActiveServiceById_NotFound_ThrowsException() {
        when(serviceRepository.findActiveByIdWithSpecialty(99L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> medicalService.getActiveServiceById(99L));
    }

    @Test
    @DisplayName("createService - Thành công - Tạo và lưu dịch vụ mới")
    void createService_Success() {
        CreateServiceRequest request = CreateServiceRequest.builder()
                .specialtyId(1L)
                .name("Khám Nhi chuyên sâu")
                .description("Khám chuyên sâu")
                .price(new BigDecimal("300000"))
                .active(true)
                .build();

        Service saved = Service.builder()
                .id(2L)
                .specialty(specialty)
                .name("Khám Nhi chuyên sâu")
                .description("Khám chuyên sâu")
                .price(new BigDecimal("300000"))
                .active(true)
                .createdAt(Instant.now())
                .updatedAt(Instant.now())
                .build();

        when(specialtyRepository.findById(1L)).thenReturn(Optional.of(specialty));
        when(serviceRepository.existsByNameIgnoreCaseAndSpecialtyId("Khám Nhi chuyên sâu", 1L)).thenReturn(false);
        when(serviceRepository.save(any(Service.class))).thenReturn(saved);

        ServiceResponse result = medicalService.createService(request);

        assertNotNull(result);
        assertEquals(2L, result.getId());
        assertEquals("Khám Nhi chuyên sâu", result.getName());
        verify(serviceRepository).save(any(Service.class));
    }

    @Test
    @DisplayName("createService - Không tìm thấy chuyên khoa - Ném ResourceNotFoundException")
    void createService_SpecialtyNotFound_ThrowsException() {
        CreateServiceRequest request = CreateServiceRequest.builder()
                .specialtyId(99L)
                .name("Khám")
                .price(new BigDecimal("100000"))
                .build();

        when(specialtyRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> medicalService.createService(request));
        verify(serviceRepository, never()).save(any());
    }

    @Test
    @DisplayName("createService - Trùng tên dịch vụ trong chuyên khoa - Ném ConflictException")
    void createService_DuplicateName_ThrowsConflictException() {
        CreateServiceRequest request = CreateServiceRequest.builder()
                .specialtyId(1L)
                .name("Khám Nhi tổng quát")
                .price(new BigDecimal("200000"))
                .build();

        when(specialtyRepository.findById(1L)).thenReturn(Optional.of(specialty));
        when(serviceRepository.existsByNameIgnoreCaseAndSpecialtyId("Khám Nhi tổng quát", 1L)).thenReturn(true);

        assertThrows(ConflictException.class, () -> medicalService.createService(request));
        verify(serviceRepository, never()).save(any());
    }

    @Test
    @DisplayName("updateService - Thành công - Cập nhật dịch vụ")
    void updateService_Success() {
        UpdateServiceRequest request = UpdateServiceRequest.builder()
                .specialtyId(1L)
                .name("Khám Nhi tổng quát VIP")
                .description("Mô tả mới")
                .price(new BigDecimal("250000"))
                .active(true)
                .build();

        when(serviceRepository.findById(1L)).thenReturn(Optional.of(service1));
        when(specialtyRepository.findById(1L)).thenReturn(Optional.of(specialty));
        when(serviceRepository.existsByNameIgnoreCaseAndSpecialtyIdAndIdNot("Khám Nhi tổng quát VIP", 1L, 1L)).thenReturn(false);
        when(serviceRepository.save(any(Service.class))).thenAnswer(invocation -> invocation.getArgument(0));

        ServiceResponse result = medicalService.updateService(1L, request);

        assertEquals("Khám Nhi tổng quát VIP", result.getName());
        assertEquals(new BigDecimal("250000"), result.getPrice());
    }

    @Test
    @DisplayName("updateServiceStatus - Thành công - Thay đổi trạng thái active")
    void updateServiceStatus_Success() {
        UpdateServiceStatusRequest request = UpdateServiceStatusRequest.builder()
                .active(false)
                .build();

        when(serviceRepository.findById(1L)).thenReturn(Optional.of(service1));
        when(serviceRepository.save(any(Service.class))).thenAnswer(invocation -> invocation.getArgument(0));

        ServiceResponse result = medicalService.updateServiceStatus(1L, request);

        assertFalse(result.getActive());
    }
}

