package org.example.backend.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.example.backend.dto.request.CreateWorkScheduleRequest;
import org.example.backend.dto.request.CreateFollowUpRequest;
import org.example.backend.dto.request.CancelAppointmentRequest;
import org.example.backend.dto.request.SaveMedicalRecordRequest;
import org.example.backend.dto.request.DayOffRequest;
import org.example.backend.dto.request.UpdateDoctorProfessionalRequest;
import org.example.backend.dto.request.UpdateWorkScheduleRequest;
import org.example.backend.dto.response.ApiResponse;
import org.example.backend.dto.response.DayOffResponse;
import org.example.backend.dto.response.DoctorResponse;
import org.example.backend.dto.response.WorkScheduleResponse;
import org.example.backend.dto.response.AppointmentResponse;
import org.example.backend.dto.response.MedicalRecordResponse;
import org.example.backend.dto.response.AttachmentResponse;
import org.example.backend.dto.response.PatientProfileResponse;
import org.example.backend.security.UserPrincipal;
import org.example.backend.service.DoctorScheduleService;
import org.example.backend.service.DoctorService;
import org.example.backend.service.DoctorMedicalService;
import org.example.backend.service.MedicalAttachmentService;
import org.example.backend.service.DoctorAppointmentService;
import org.example.backend.service.DoctorPatientService;
import org.example.backend.enums.AppointmentStatus;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequiredArgsConstructor
@PreAuthorize("hasRole('DOCTOR')")
@SecurityRequirement(name = "BearerAuth")
@Tag(name = "Bác sĩ", description = "Hồ sơ nghề nghiệp và lịch làm việc của bác sĩ hiện tại")
public class DoctorSelfController {
    private final DoctorService doctorService;
    private final DoctorScheduleService scheduleService;
    private final DoctorMedicalService medicalService;
    private final MedicalAttachmentService attachmentService;
    private final DoctorAppointmentService appointmentService;
    private final DoctorPatientService patientService;

    @GetMapping("/doctor/patients/{profileId}")
    @Operation(summary = "Hồ sơ hành chính và tiền sử bệnh nhân", description = "Chỉ bác sĩ từng có lịch hẹn với hồ sơ này mới được xem.")
    public ResponseEntity<ApiResponse<PatientProfileResponse>> patientProfile(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long profileId) {
        PatientProfileResponse profile = patientService.getProfile(principal.getId(), profileId);
        ApiResponse<PatientProfileResponse> response = ApiResponse.success(profile);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/doctor/patients/{profileId}/medical-records")
    @Operation(summary = "Lịch sử bệnh án bệnh nhân", description = "Trả các kết quả khám trước đây; mỗi lần đọc được ghi audit log.")
    public ResponseEntity<ApiResponse<List<MedicalRecordResponse>>> patientMedicalRecords(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long profileId) {
        List<MedicalRecordResponse> records = patientService.medicalRecords(principal.getId(), profileId);
        ApiResponse<List<MedicalRecordResponse>> response = ApiResponse.success(records);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/doctor/appointments")
    @Operation(summary = "Lịch khám theo khoảng ngày, ngày hoặc tuần")
    public ResponseEntity<ApiResponse<List<AppointmentResponse>>> appointments(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(defaultValue = "day") String view,
            @RequestParam(required = false) AppointmentStatus status) {
        LocalDate requestedDate = date == null
                ? LocalDate.now(java.time.ZoneId.of("Asia/Ho_Chi_Minh"))
                : date;
        List<AppointmentResponse> appointments = from != null || to != null
                ? appointmentService.listRange(principal.getId(), from, to, status)
                : appointmentService.list(principal.getId(), requestedDate, view, status);
        ApiResponse<List<AppointmentResponse>> response = ApiResponse.success(appointments);
        return ResponseEntity.ok(response);
    }

    @PostMapping("/doctor/appointments/{id}/confirm")
    @Operation(summary = "Xác nhận lịch PENDING")
    public ResponseEntity<ApiResponse<AppointmentResponse>> confirmAppointment(
            @AuthenticationPrincipal UserPrincipal principal, @PathVariable Long id) {
        AppointmentResponse appointment = appointmentService.confirm(principal.getId(), id);
        ApiResponse<AppointmentResponse> response = ApiResponse.success("Xác nhận lịch thành công", appointment);
        return ResponseEntity.ok(response);
    }

    @PostMapping("/doctor/appointments/{id}/reject")
    @Operation(summary = "Từ chối lịch PENDING")
    public ResponseEntity<ApiResponse<AppointmentResponse>> rejectAppointment(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id,
            @Valid @RequestBody(required = false) CancelAppointmentRequest request) {
        AppointmentResponse appointment = appointmentService.reject(principal.getId(), id, request);
        ApiResponse<AppointmentResponse> response = ApiResponse.success("Từ chối lịch thành công", appointment);
        return ResponseEntity.ok(response);
    }

    @PostMapping("/doctor/appointments/{id}/no-show")
    @Operation(summary = "Đánh dấu bệnh nhân không đến")
    public ResponseEntity<ApiResponse<AppointmentResponse>> markNoShow(
            @AuthenticationPrincipal UserPrincipal principal, @PathVariable Long id) {
        AppointmentResponse appointment = appointmentService.noShow(principal.getId(), id);
        ApiResponse<AppointmentResponse> response = ApiResponse.success("Đã đánh dấu bệnh nhân không đến", appointment);
        return ResponseEntity.ok(response);
    }

    @PostMapping(value = "/doctor/medical-records/{id}/attachments", consumes = "multipart/form-data")
    public ResponseEntity<ApiResponse<AttachmentResponse>> uploadAttachment(@AuthenticationPrincipal UserPrincipal p, @PathVariable Long id, @RequestParam("file") MultipartFile file) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success("Tải tệp lên thành công", attachmentService.upload(p.getId(), id, file)));
    }

    @DeleteMapping("/doctor/attachments/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteAttachment(@AuthenticationPrincipal UserPrincipal p, @PathVariable Long id) {
        attachmentService.delete(p.getId(), id);
        return ResponseEntity.ok(ApiResponse.message("Xóa tệp thành công"));
    }

    @GetMapping("/doctor/patients/{profileId}/appointments")
    public ResponseEntity<ApiResponse<List<AppointmentResponse>>> patientHistory(@AuthenticationPrincipal UserPrincipal p, @PathVariable Long profileId) {
        return ResponseEntity.ok(ApiResponse.success(medicalService.history(p.getId(), profileId)));
    }

    @PostMapping("/doctor/appointments/{id}/start")
    public ResponseEntity<ApiResponse<AppointmentResponse>> startVisit(@AuthenticationPrincipal UserPrincipal p, @PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.success(medicalService.start(p.getId(), id)));
    }

    @PutMapping("/doctor/appointments/{id}/medical-record")
    public ResponseEntity<ApiResponse<MedicalRecordResponse>> saveMedicalRecord(@AuthenticationPrincipal UserPrincipal p, @PathVariable Long id, @Valid @RequestBody SaveMedicalRecordRequest request) {
        return ResponseEntity.ok(ApiResponse.success("Lưu kết quả khám thành công", medicalService.save(p.getId(), id, request)));
    }

    @PostMapping("/doctor/appointments/{id}/complete")
    public ResponseEntity<ApiResponse<AppointmentResponse>> completeVisit(@AuthenticationPrincipal UserPrincipal p, @PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.success("Hoàn thành buổi khám", medicalService.complete(p.getId(), id)));
    }

    @PostMapping("/doctor/appointments/{id}/follow-up")
    @Operation(summary = "Tạo lịch tái khám", description = "Đặt một khung giờ còn trống cho cùng hồ sơ bệnh nhân và cùng bác sĩ.")
    public ResponseEntity<ApiResponse<AppointmentResponse>> createFollowUp(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id,
            @Valid @RequestBody CreateFollowUpRequest request) {
        AppointmentResponse appointment = medicalService.createFollowUp(principal.getId(), id, request);
        ApiResponse<AppointmentResponse> response = ApiResponse.success("Tạo lịch tái khám thành công", appointment);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/doctor/me")
    @Operation(summary = "Xem hồ sơ nghề nghiệp của tôi")
    public ResponseEntity<ApiResponse<DoctorResponse>> getMyProfile(@AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(ApiResponse.success(doctorService.getMyProfessionalProfile(principal.getId())));
    }

    @PutMapping("/doctor/me")
    @Operation(summary = "Cập nhật hồ sơ nghề nghiệp")
    public ResponseEntity<ApiResponse<DoctorResponse>> updateMyProfile(@AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody UpdateDoctorProfessionalRequest request) {
        return ResponseEntity.ok(ApiResponse.success("Cập nhật hồ sơ nghề nghiệp thành công",
                doctorService.updateMyProfessionalProfile(principal.getId(), request)));
    }

    @GetMapping("/doctor/schedules")
    @Operation(summary = "Danh sách ca làm việc")
    public ResponseEntity<ApiResponse<List<WorkScheduleResponse>>> listSchedules(@AuthenticationPrincipal UserPrincipal principal,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return ResponseEntity.ok(ApiResponse.success(scheduleService.list(principal.getId(), from, to)));
    }

    @PostMapping("/doctor/schedules")
    @Operation(summary = "Đăng ký ca làm việc và sinh slot")
    public ResponseEntity<ApiResponse<WorkScheduleResponse>> createSchedule(@AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody CreateWorkScheduleRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success("Đăng ký ca làm việc thành công",
                scheduleService.create(principal.getId(), request)));
    }

    @PutMapping("/doctor/schedules/{id}")
    @Operation(summary = "Cập nhật ca làm việc")
    public ResponseEntity<ApiResponse<WorkScheduleResponse>> updateSchedule(@AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id, @Valid @RequestBody UpdateWorkScheduleRequest request) {
        return ResponseEntity.ok(ApiResponse.success("Cập nhật ca làm việc thành công",
                scheduleService.update(principal.getId(), id, request)));
    }

    @DeleteMapping("/doctor/schedules/{id}")
    @Operation(summary = "Xóa ca làm việc")
    public ResponseEntity<ApiResponse<Void>> deleteSchedule(@AuthenticationPrincipal UserPrincipal principal, @PathVariable Long id) {
        scheduleService.delete(principal.getId(), id);
        return ResponseEntity.ok(ApiResponse.message("Xóa ca làm việc thành công"));
    }

    @PostMapping("/doctor/schedules/day-off")
    @Operation(summary = "Đăng ký ngày nghỉ")
    public ResponseEntity<ApiResponse<DayOffResponse>> dayOff(@AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody DayOffRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success("Đăng ký ngày nghỉ thành công",
                scheduleService.dayOff(principal.getId(), request)));
    }
}
