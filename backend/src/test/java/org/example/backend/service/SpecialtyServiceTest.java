package org.example.backend.service;

import org.example.backend.dto.request.CreateSpecialtyRequest;
import org.example.backend.dto.request.UpdateSpecialtyRequest;
import org.example.backend.dto.request.UpdateSpecialtyStatusRequest;
import org.example.backend.dto.response.SpecialtyResponse;
import org.example.backend.entity.Specialty;
import org.example.backend.exception.ConflictException;
import org.example.backend.exception.ResourceNotFoundException;
import org.example.backend.repository.SpecialtyRepository;
import org.example.backend.service.impl.SpecialtyServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SpecialtyServiceTest {

    @Mock
    private SpecialtyRepository specialtyRepository;

    @InjectMocks
    private SpecialtyServiceImpl specialtyService;

    private Specialty specialty1;
    private Specialty specialty2;

    @BeforeEach
    void setUp() {
        specialty1 = Specialty.builder()
                .id(1L)
                .name("Khoa Nhi")
                .description("Khám và điều trị cho trẻ em")
                .active(true)
                .createdAt(Instant.now())
                .build();

        specialty2 = Specialty.builder()
                .id(2L)
                .name("Khoa Tim mạch")
                .description("Khám và điều trị các bệnh tim mạch")
                .active(true)
                .createdAt(Instant.now())
                .build();
    }

    @Test
    @DisplayName("getActiveSpecialties - Không có từ khóa - Trả về danh sách chuyên khoa active")
    void getActiveSpecialties_WithoutKeyword_ReturnsActiveList() {
        when(specialtyRepository.findByActiveTrueOrderByNameAsc()).thenReturn(List.of(specialty1, specialty2));

        List<SpecialtyResponse> result = specialtyService.getActiveSpecialties(null);

        assertEquals(2, result.size());
        assertEquals("Khoa Nhi", result.get(0).getName());
        verify(specialtyRepository, times(1)).findByActiveTrueOrderByNameAsc();
    }

    @Test
    @DisplayName("getActiveSpecialties - Có từ khóa tìm kiếm - Trả về danh sách lọc theo từ khóa")
    void getActiveSpecialties_WithKeyword_ReturnsFilteredList() {
        when(specialtyRepository.findByActiveTrueAndNameContainingIgnoreCaseOrderByNameAsc("nhi"))
                .thenReturn(List.of(specialty1));

        List<SpecialtyResponse> result = specialtyService.getActiveSpecialties("  nhi  ");

        assertEquals(1, result.size());
        assertEquals("Khoa Nhi", result.get(0).getName());
        verify(specialtyRepository, times(1))
                .findByActiveTrueAndNameContainingIgnoreCaseOrderByNameAsc("nhi");
    }

    @Test
    @DisplayName("getActiveSpecialtyById - Tìm thấy chuyên khoa active - Trả về response")
    void getActiveSpecialtyById_Found_ReturnsResponse() {
        when(specialtyRepository.findByIdAndActiveTrue(1L)).thenReturn(Optional.of(specialty1));

        SpecialtyResponse result = specialtyService.getActiveSpecialtyById(1L);

        assertNotNull(result);
        assertEquals(1L, result.getId());
        assertEquals("Khoa Nhi", result.getName());
    }

    @Test
    @DisplayName("getActiveSpecialtyById - Không tìm thấy hoặc inactive - Ném ResourceNotFoundException")
    void getActiveSpecialtyById_NotFound_ThrowsException() {
        when(specialtyRepository.findByIdAndActiveTrue(99L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> specialtyService.getActiveSpecialtyById(99L));
    }

    @Test
    @DisplayName("createSpecialty - Thành công - Trả về SpecialtyResponse")
    void createSpecialty_Success() {
        CreateSpecialtyRequest request = CreateSpecialtyRequest.builder()
                .name("Khoa Răng Hàm Mặt")
                .description("Chăm sóc răng miệng")
                .active(true)
                .build();

        Specialty saved = Specialty.builder()
                .id(3L)
                .name("Khoa Răng Hàm Mặt")
                .description("Chăm sóc răng miệng")
                .active(true)
                .createdAt(Instant.now())
                .build();

        when(specialtyRepository.existsByNameIgnoreCase("Khoa Răng Hàm Mặt")).thenReturn(false);
        when(specialtyRepository.save(any(Specialty.class))).thenReturn(saved);

        SpecialtyResponse result = specialtyService.createSpecialty(request);

        assertNotNull(result);
        assertEquals(3L, result.getId());
        assertEquals("Khoa Răng Hàm Mặt", result.getName());
        verify(specialtyRepository).save(any(Specialty.class));
    }

    @Test
    @DisplayName("createSpecialty - Trùng tên chuyên khoa - Ném ConflictException")
    void createSpecialty_DuplicateName_ThrowsConflictException() {
        CreateSpecialtyRequest request = CreateSpecialtyRequest.builder()
                .name("Khoa Nhi")
                .build();

        when(specialtyRepository.existsByNameIgnoreCase("Khoa Nhi")).thenReturn(true);

        assertThrows(ConflictException.class, () -> specialtyService.createSpecialty(request));
        verify(specialtyRepository, never()).save(any());
    }

    @Test
    @DisplayName("updateSpecialty - Thành công - Cập nhật thông tin")
    void updateSpecialty_Success() {
        UpdateSpecialtyRequest request = UpdateSpecialtyRequest.builder()
                .name("Khoa Nhi Quốc Tế")
                .description("Mô tả mới")
                .active(true)
                .build();

        when(specialtyRepository.findById(1L)).thenReturn(Optional.of(specialty1));
        when(specialtyRepository.existsByNameIgnoreCaseAndIdNot("Khoa Nhi Quốc Tế", 1L)).thenReturn(false);
        when(specialtyRepository.save(any(Specialty.class))).thenAnswer(invocation -> invocation.getArgument(0));

        SpecialtyResponse result = specialtyService.updateSpecialty(1L, request);

        assertEquals("Khoa Nhi Quốc Tế", result.getName());
        assertEquals("Mô tả mới", result.getDescription());
    }

    @Test
    @DisplayName("updateSpecialty - Trùng tên với chuyên khoa khác - Ném ConflictException")
    void updateSpecialty_DuplicateName_ThrowsConflictException() {
        UpdateSpecialtyRequest request = UpdateSpecialtyRequest.builder()
                .name("Khoa Tim mạch")
                .build();

        when(specialtyRepository.findById(1L)).thenReturn(Optional.of(specialty1));
        when(specialtyRepository.existsByNameIgnoreCaseAndIdNot("Khoa Tim mạch", 1L)).thenReturn(true);

        assertThrows(ConflictException.class, () -> specialtyService.updateSpecialty(1L, request));
        verify(specialtyRepository, never()).save(any());
    }

    @Test
    @DisplayName("updateSpecialtyStatus - Thành công - Đổi trạng thái active")
    void updateSpecialtyStatus_Success() {
        UpdateSpecialtyStatusRequest request = UpdateSpecialtyStatusRequest.builder()
                .active(false)
                .build();

        when(specialtyRepository.findById(1L)).thenReturn(Optional.of(specialty1));
        when(specialtyRepository.save(any(Specialty.class))).thenAnswer(invocation -> invocation.getArgument(0));

        SpecialtyResponse result = specialtyService.updateSpecialtyStatus(1L, request);

        assertFalse(result.getActive());
    }

    @Test
    @DisplayName("getAllSpecialties - Không có filter - Gọi findAllByOrderByIdDesc")
    void getAllSpecialties_WithoutFilters_ReturnsAll() {
        when(specialtyRepository.findAllByOrderByIdDesc()).thenReturn(List.of(specialty2, specialty1));

        List<SpecialtyResponse> result = specialtyService.getAllSpecialties(null, null);

        assertEquals(2, result.size());
        verify(specialtyRepository).findAllByOrderByIdDesc();
    }

    @Test
    @DisplayName("getAllSpecialties - Chỉ lọc active - Gọi findByActiveOrderByIdDesc")
    void getAllSpecialties_WithActiveOnly_ReturnsFiltered() {
        when(specialtyRepository.findByActiveOrderByIdDesc(true)).thenReturn(List.of(specialty1));

        List<SpecialtyResponse> result = specialtyService.getAllSpecialties(null, true);

        assertEquals(1, result.size());
        verify(specialtyRepository).findByActiveOrderByIdDesc(true);
    }

    @Test
    @DisplayName("getAllSpecialties - Có keyword và active - Gọi searchByKeywordAndActive")
    void getAllSpecialties_WithKeywordAndActive_ReturnsFiltered() {
        when(specialtyRepository.searchByKeywordAndActive("nhi", true)).thenReturn(List.of(specialty1));

        List<SpecialtyResponse> result = specialtyService.getAllSpecialties("  nhi  ", true);

        assertEquals(1, result.size());
        verify(specialtyRepository).searchByKeywordAndActive("nhi", true);
    }
}

