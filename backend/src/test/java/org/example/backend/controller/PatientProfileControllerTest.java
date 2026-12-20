package org.example.backend.controller;

import org.example.backend.dto.request.CreatePatientProfileRequest;
import org.example.backend.dto.request.UpdatePatientProfileRequest;
import org.example.backend.dto.response.ApiResponse;
import org.example.backend.dto.response.PatientProfileResponse;
import org.example.backend.enums.Gender;
import org.example.backend.enums.RelationshipType;
import org.example.backend.enums.Role;
import org.example.backend.security.UserPrincipal;
import org.example.backend.service.PatientProfileService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PatientProfileControllerTest {

    @Mock
    private PatientProfileService patientProfileService;

    @InjectMocks
    private PatientProfileController patientProfileController;

    private UserPrincipal userPrincipal;
    private PatientProfileResponse sampleResponse;

    @BeforeEach
    void setUp() {
        userPrincipal = UserPrincipal.builder()
                .id(1L)
                .email("patient@example.com")
                .role(Role.PATIENT)
                .build();

        sampleResponse = PatientProfileResponse.builder()
                .id(10L)
                .accountId(1L)
                .relationship(RelationshipType.CHILD)
                .fullName("Nguyễn Văn Con")
                .dob(LocalDate.of(2018, 5, 20))
                .gender(Gender.MALE)
                .build();
    }

    @Test
    @DisplayName("getMyProfiles - Trả về 200 OK cùng danh sách hồ sơ")
    void getMyProfiles_Success() {
        when(patientProfileService.getMyProfiles(1L)).thenReturn(List.of(sampleResponse));

        ResponseEntity<ApiResponse<List<PatientProfileResponse>>> response =
                patientProfileController.getMyProfiles(userPrincipal);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());
        assertTrue(response.getBody().isSuccess());
        assertEquals(1, response.getBody().getData().size());
        assertEquals("Nguyễn Văn Con", response.getBody().getData().get(0).getFullName());
    }

    @Test
    @DisplayName("createProfile - Trả về 201 CREATED khi tạo hồ sơ thành công")
    void createProfile_Success() {
        CreatePatientProfileRequest request = CreatePatientProfileRequest.builder()
                .relationship(RelationshipType.CHILD)
                .fullName("Nguyễn Văn Con")
                .dob(LocalDate.of(2018, 5, 20))
                .build();

        when(patientProfileService.createProfile(1L, request)).thenReturn(sampleResponse);

        ResponseEntity<ApiResponse<PatientProfileResponse>> response =
                patientProfileController.createProfile(userPrincipal, request);

        assertEquals(HttpStatus.CREATED, response.getStatusCode());
        assertNotNull(response.getBody());
        assertTrue(response.getBody().isSuccess());
        assertEquals("Thêm hồ sơ người thân thành công", response.getBody().getMessage());
        assertEquals(10L, response.getBody().getData().getId());
    }

    @Test
    @DisplayName("getMyProfileById - Trả về 200 OK cùng chi tiết hồ sơ")
    void getMyProfileById_Success() {
        when(patientProfileService.getMyProfileById(1L, 10L)).thenReturn(sampleResponse);

        ResponseEntity<ApiResponse<PatientProfileResponse>> response =
                patientProfileController.getMyProfileById(userPrincipal, 10L);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals("Nguyễn Văn Con", response.getBody().getData().getFullName());
    }

    @Test
    @DisplayName("updateProfile - Trả về 200 OK khi cập nhật hồ sơ")
    void updateProfile_Success() {
        UpdatePatientProfileRequest request = UpdatePatientProfileRequest.builder()
                .relationship(RelationshipType.CHILD)
                .fullName("Nguyễn Văn Con Updated")
                .dob(LocalDate.of(2018, 5, 20))
                .build();

        when(patientProfileService.updateProfile(1L, 10L, request)).thenReturn(sampleResponse);

        ResponseEntity<ApiResponse<PatientProfileResponse>> response =
                patientProfileController.updateProfile(userPrincipal, 10L, request);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals("Cập nhật hồ sơ thành công", response.getBody().getMessage());
    }

    @Test
    @DisplayName("deleteProfile - Trả về 200 OK khi xóa thành công hồ sơ")
    void deleteProfile_Success() {
        doNothing().when(patientProfileService).deleteProfile(1L, 10L);

        ResponseEntity<ApiResponse<Void>> response =
                patientProfileController.deleteProfile(userPrincipal, 10L);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals("Xóa hồ sơ thành công", response.getBody().getMessage());
        verify(patientProfileService, times(1)).deleteProfile(1L, 10L);
    }
}
