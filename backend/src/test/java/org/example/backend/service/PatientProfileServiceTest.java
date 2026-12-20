package org.example.backend.service;

import org.example.backend.dto.request.CreatePatientProfileRequest;
import org.example.backend.dto.request.UpdatePatientProfileRequest;
import org.example.backend.dto.response.PatientProfileResponse;
import org.example.backend.entity.Account;
import org.example.backend.entity.PatientProfile;
import org.example.backend.enums.Gender;
import org.example.backend.enums.RelationshipType;
import org.example.backend.enums.Role;
import org.example.backend.exception.BadRequestException;
import org.example.backend.exception.ConflictException;
import org.example.backend.exception.ResourceNotFoundException;
import org.example.backend.repository.AccountRepository;
import org.example.backend.repository.AppointmentRepository;
import org.example.backend.repository.MedicalRecordRepository;
import org.example.backend.repository.PatientProfileRepository;
import org.example.backend.service.impl.PatientProfileServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PatientProfileServiceTest {

    @Mock
    private PatientProfileRepository patientProfileRepository;

    @Mock
    private AccountRepository accountRepository;

    @Mock
    private AppointmentRepository appointmentRepository;

    @Mock
    private MedicalRecordRepository medicalRecordRepository;

    @InjectMocks
    private PatientProfileServiceImpl patientProfileService;

    private Account account;
    private PatientProfile selfProfile;
    private PatientProfile childProfile;

    @BeforeEach
    void setUp() {
        account = Account.builder()
                .id(1L)
                .email("patient@example.com")
                .fullName("Nguyễn Văn A")
                .role(Role.PATIENT)
                .build();

        selfProfile = PatientProfile.builder()
                .id(10L)
                .account(account)
                .relationship(RelationshipType.SELF)
                .fullName("Nguyễn Văn A")
                .dob(LocalDate.of(1990, 1, 1))
                .gender(Gender.MALE)
                .phone("0901234567")
                .build();

        childProfile = PatientProfile.builder()
                .id(11L)
                .account(account)
                .relationship(RelationshipType.CHILD)
                .fullName("Nguyễn Văn Con")
                .dob(LocalDate.of(2018, 5, 20))
                .gender(Gender.MALE)
                .build();
    }

    @Test
    @DisplayName("getMyProfiles - Trả về danh sách hồ sơ của tài khoản")
    void getMyProfiles_Success() {
        when(patientProfileRepository.findAllByAccountIdOrderByIdAsc(1L))
                .thenReturn(List.of(selfProfile, childProfile));

        List<PatientProfileResponse> result = patientProfileService.getMyProfiles(1L);

        assertEquals(2, result.size());
        assertEquals("Nguyễn Văn A", result.get(0).getFullName());
        assertEquals(RelationshipType.SELF, result.get(0).getRelationship());
        assertEquals("Nguyễn Văn Con", result.get(1).getFullName());
        assertEquals(RelationshipType.CHILD, result.get(1).getRelationship());
    }

    @Test
    @DisplayName("getMyProfileById - Thành công khi hồ sơ tồn tại và thuộc tài khoản")
    void getMyProfileById_Success() {
        when(patientProfileRepository.findByIdAndAccountId(11L, 1L))
                .thenReturn(Optional.of(childProfile));

        PatientProfileResponse result = patientProfileService.getMyProfileById(1L, 11L);

        assertNotNull(result);
        assertEquals(11L, result.getId());
        assertEquals("Nguyễn Văn Con", result.getFullName());
    }

    @Test
    @DisplayName("getMyProfileById - Ném lỗi ResourceNotFoundException khi không tìm thấy hồ sơ")
    void getMyProfileById_NotFound() {
        when(patientProfileRepository.findByIdAndAccountId(999L, 1L))
                .thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () ->
                patientProfileService.getMyProfileById(1L, 999L));
    }

    @Test
    @DisplayName("createProfile - Thành công khi tạo hồ sơ người thân")
    void createProfile_Success() {
        CreatePatientProfileRequest request = CreatePatientProfileRequest.builder()
                .relationship(RelationshipType.CHILD)
                .fullName("Nguyễn Văn Con")
                .dob(LocalDate.of(2018, 5, 20))
                .gender(Gender.MALE)
                .phone("0901234567")
                .address("Hà Nội")
                .build();

        when(accountRepository.findById(1L)).thenReturn(Optional.of(account));
        when(patientProfileRepository.save(any(PatientProfile.class))).thenAnswer(invocation -> {
            PatientProfile p = invocation.getArgument(0);
            p.setId(12L);
            return p;
        });

        PatientProfileResponse result = patientProfileService.createProfile(1L, request);

        assertNotNull(result);
        assertEquals(12L, result.getId());
        assertEquals("Nguyễn Văn Con", result.getFullName());
        assertEquals(RelationshipType.CHILD, result.getRelationship());
        verify(patientProfileRepository, times(1)).save(any(PatientProfile.class));
    }

    @Test
    @DisplayName("createProfile - Ném lỗi ConflictException khi tạo thêm hồ sơ SELF đã tồn tại")
    void createProfile_ConflictSelf() {
        CreatePatientProfileRequest request = CreatePatientProfileRequest.builder()
                .relationship(RelationshipType.SELF)
                .fullName("Nguyễn Văn A")
                .dob(LocalDate.of(1990, 1, 1))
                .build();

        when(accountRepository.findById(1L)).thenReturn(Optional.of(account));
        when(patientProfileRepository.existsByAccountIdAndRelationship(1L, RelationshipType.SELF)).thenReturn(true);

        assertThrows(ConflictException.class, () ->
                patientProfileService.createProfile(1L, request));

        verify(patientProfileRepository, never()).save(any());
    }

    @Test
    @DisplayName("updateProfile - Thành công khi cập nhật hồ sơ người thân")
    void updateProfile_Success() {
        UpdatePatientProfileRequest request = UpdatePatientProfileRequest.builder()
                .relationship(RelationshipType.CHILD)
                .fullName("Nguyễn Văn Con Updated")
                .dob(LocalDate.of(2018, 5, 20))
                .gender(Gender.MALE)
                .address("TP. Hồ Chí Minh")
                .build();

        when(patientProfileRepository.findByIdAndAccountId(11L, 1L)).thenReturn(Optional.of(childProfile));
        when(patientProfileRepository.save(any(PatientProfile.class))).thenAnswer(invocation -> invocation.getArgument(0));

        PatientProfileResponse result = patientProfileService.updateProfile(1L, 11L, request);

        assertNotNull(result);
        assertEquals("Nguyễn Văn Con Updated", result.getFullName());
        assertEquals("TP. Hồ Chí Minh", result.getAddress());
        verify(patientProfileRepository, times(1)).save(childProfile);
    }

    @Test
    @DisplayName("updateProfile - Ném lỗi BadRequestException khi đổi relationship của hồ sơ SELF sang loại khác")
    void updateProfile_CannotChangeSelfRelationship() {
        UpdatePatientProfileRequest request = UpdatePatientProfileRequest.builder()
                .relationship(RelationshipType.CHILD)
                .fullName("Nguyễn Văn A")
                .dob(LocalDate.of(1990, 1, 1))
                .build();

        when(patientProfileRepository.findByIdAndAccountId(10L, 1L)).thenReturn(Optional.of(selfProfile));

        assertThrows(BadRequestException.class, () ->
                patientProfileService.updateProfile(1L, 10L, request));

        verify(patientProfileRepository, never()).save(any());
    }

    @Test
    @DisplayName("updateProfile - Ném lỗi ConflictException khi đổi relationship hồ sơ người thân thành SELF đã có")
    void updateProfile_CannotChangeToDuplicateSelf() {
        UpdatePatientProfileRequest request = UpdatePatientProfileRequest.builder()
                .relationship(RelationshipType.SELF)
                .fullName("Nguyễn Văn Con")
                .dob(LocalDate.of(2018, 5, 20))
                .build();

        when(patientProfileRepository.findByIdAndAccountId(11L, 1L)).thenReturn(Optional.of(childProfile));
        when(patientProfileRepository.existsByAccountIdAndRelationship(1L, RelationshipType.SELF)).thenReturn(true);

        assertThrows(ConflictException.class, () ->
                patientProfileService.updateProfile(1L, 11L, request));

        verify(patientProfileRepository, never()).save(any());
    }

    @Test
    @DisplayName("deleteProfile - Thành công khi xóa hồ sơ người thân chưa có lịch hẹn hay bệnh án")
    void deleteProfile_Success() {
        when(patientProfileRepository.findByIdAndAccountId(11L, 1L)).thenReturn(Optional.of(childProfile));
        when(appointmentRepository.existsByPatientProfileId(11L)).thenReturn(false);
        when(medicalRecordRepository.existsByPatientProfileId(11L)).thenReturn(false);

        patientProfileService.deleteProfile(1L, 11L);

        verify(patientProfileRepository, times(1)).delete(childProfile);
    }

    @Test
    @DisplayName("deleteProfile - Ném lỗi BadRequestException khi xóa hồ sơ SELF")
    void deleteProfile_CannotDeleteSelf() {
        when(patientProfileRepository.findByIdAndAccountId(10L, 1L)).thenReturn(Optional.of(selfProfile));

        assertThrows(BadRequestException.class, () ->
                patientProfileService.deleteProfile(1L, 10L));

        verify(patientProfileRepository, never()).delete(any());
    }

    @Test
    @DisplayName("deleteProfile - Ném lỗi ConflictException khi hồ sơ đã có lịch hẹn")
    void deleteProfile_HasAppointment_Conflict() {
        when(patientProfileRepository.findByIdAndAccountId(11L, 1L)).thenReturn(Optional.of(childProfile));
        when(appointmentRepository.existsByPatientProfileId(11L)).thenReturn(true);

        assertThrows(ConflictException.class, () ->
                patientProfileService.deleteProfile(1L, 11L));

        verify(patientProfileRepository, never()).delete(any());
    }

    @Test
    @DisplayName("deleteProfile - Ném lỗi ConflictException khi hồ sơ đã có bệnh án")
    void deleteProfile_HasMedicalRecord_Conflict() {
        when(patientProfileRepository.findByIdAndAccountId(11L, 1L)).thenReturn(Optional.of(childProfile));
        when(appointmentRepository.existsByPatientProfileId(11L)).thenReturn(false);
        when(medicalRecordRepository.existsByPatientProfileId(11L)).thenReturn(true);

        assertThrows(ConflictException.class, () ->
                patientProfileService.deleteProfile(1L, 11L));

        verify(patientProfileRepository, never()).delete(any());
    }
}

