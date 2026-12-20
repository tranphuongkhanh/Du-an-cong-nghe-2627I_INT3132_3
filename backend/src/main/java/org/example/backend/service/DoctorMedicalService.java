package org.example.backend.service;

import lombok.RequiredArgsConstructor;
import org.example.backend.config.AppProperties;
import org.example.backend.exception.BadRequestException;
import org.example.backend.dto.request.SaveMedicalRecordRequest;
import org.example.backend.dto.request.CreateFollowUpRequest;
import org.example.backend.dto.response.AppointmentResponse;
import org.example.backend.dto.response.MedicalRecordResponse;
import org.example.backend.entity.*;
import org.example.backend.enums.AppointmentStatus;
import org.example.backend.enums.TimeSlotStatus;
import org.example.backend.exception.ConflictException;
import org.example.backend.exception.ResourceNotFoundException;
import org.example.backend.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.List;

@Service @RequiredArgsConstructor
public class DoctorMedicalService {
    private final TimeSlotAvailability slotAvailability;
    private final AppointmentRepository appointments;
    private final DoctorRepository doctors;
    private final MedicalRecordRepository records;
    private final PrescriptionItemRepository prescriptions;
    private final TimeSlotRepository slots;
    private final SystemConfigRepository configs;
    private final AppProperties properties;
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final String ALPHABET = "0123456789abcdefghijklmnopqrstuvwxyz";

    @Transactional(readOnly = true)
    public List<AppointmentResponse> history(Long accountId, Long profileId) {
        return appointments.findPatientHistoryForDoctor(profileId, accountId).stream().map(AppointmentResponse::fromEntity).toList();
    }

    @Transactional
    public MedicalRecordResponse save(Long accountId, Long appointmentId, SaveMedicalRecordRequest request) {
        Appointment a = appointments.findAssignedToDoctorForUpdate(appointmentId, accountId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy lịch hẹn được phân công"));
        if (a.getStatus() != AppointmentStatus.IN_PROGRESS && a.getStatus() != AppointmentStatus.CHECKED_IN)
            throw new ConflictException("Chỉ có thể ghi kết quả cho lịch đang khám hoặc đã check-in");
        Doctor d = doctors.findByAccountIdWithDetails(accountId).orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy hồ sơ bác sĩ"));
        MedicalRecord record = records.findByAppointmentId(appointmentId).orElseGet(() -> MedicalRecord.builder().appointment(a).patientProfile(a.getPatientProfile()).doctor(d).build());
        record.setSymptoms(request.getSymptoms()); record.setDiagnosis(request.getDiagnosis()); record.setAdvice(request.getAdvice()); record.setFollowUpDate(request.getFollowUpDate());
        record.setWeightKg(request.getWeightKg());
        record.setPrescriptionCode(resolvePrescriptionCode(record.getPrescriptionCode(), request));
        record = records.save(record);
        prescriptions.deleteAllByMedicalRecordId(record.getId());
        if (request.getPrescriptions() != null) for (var p : request.getPrescriptions()) prescriptions.save(PrescriptionItem.builder().medicalRecord(record).drugName(p.getDrugName().trim()).dosage(p.getDosage()).quantity(p.getQuantity()).unit(p.getUnit() == null || p.getUnit().isBlank() ? null : p.getUnit().trim()).duration(p.getDuration()).instruction(p.getInstruction()).build());
        return MedicalRecordResponse.from(record, prescriptions.findAllByMedicalRecordId(record.getId()));
    }

    private String resolvePrescriptionCode(String current, SaveMedicalRecordRequest request) {
        if (request.getPrescriptions() == null || request.getPrescriptions().isEmpty()) return null;
        if (current != null) return current;

        String type = request.getPrescriptionType() == null ? "C" : request.getPrescriptionType();
        String facility = properties.getClinic().getCode();
        if (facility == null || !facility.matches("[A-Za-z0-9]{5}")) {
            throw new BadRequestException("Cần cấu hình CLINIC_CODE gồm 5 ký tự chữ hoặc số để tự tạo mã đơn thuốc.");
        }
        for (int attempt = 0; attempt < 5; attempt++) {
            StringBuilder candidate = new StringBuilder(facility);
            for (int i = 0; i < 7; i++) {
                candidate.append(ALPHABET.charAt(RANDOM.nextInt(ALPHABET.length())));
            }
            String code = candidate.append('-').append(type).toString();
            if (!records.existsByPrescriptionCode(code)) return code;
        }
        throw new ConflictException("Không tạo được mã đơn thuốc duy nhất. Vui lòng thử lại.");
    }

    @Transactional
    public AppointmentResponse start(Long accountId, Long id) {
        Appointment a = appointment(accountId, id);
        if (a.getStatus() != AppointmentStatus.CHECKED_IN) throw new ConflictException("Chỉ bắt đầu khám với lịch đã check-in");
        a.setStatus(AppointmentStatus.IN_PROGRESS); return AppointmentResponse.fromEntity(a);
    }

    @Transactional
    public AppointmentResponse complete(Long accountId, Long id) {
        Appointment a = appointment(accountId, id);
        if (a.getStatus() != AppointmentStatus.IN_PROGRESS) throw new ConflictException("Lịch hẹn chưa ở trạng thái đang khám");
        if (!records.existsByAppointmentId(id)) throw new ConflictException("Cần lưu kết quả khám trước khi hoàn tất");
        a.setStatus(AppointmentStatus.COMPLETED); return AppointmentResponse.fromEntity(a);
    }

    @Transactional
    public AppointmentResponse createFollowUp(Long accountId, Long appointmentId, CreateFollowUpRequest request) {
        Appointment original = appointment(accountId, appointmentId);
        if (original.getStatus() != AppointmentStatus.COMPLETED) {
            throw new ConflictException("Chỉ tạo lịch tái khám từ buổi khám đã hoàn tất");
        }
        TimeSlot slot = slots.findByIdForUpdate(request.getSlotId())
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy khung giờ"));
        if (!slot.getDoctor().getId().equals(original.getDoctor().getId())) {
            throw new ConflictException("Lịch tái khám phải cùng bác sĩ");
        }
        slotAvailability.requireWorkingDay(slot);
        if (slot.getStatus() != TimeSlotStatus.AVAILABLE || !slot.getStartTime().isAfter(Instant.now())) {
            throw new ConflictException("Khung giờ này không còn trống");
        }

        slot.setStatus(TimeSlotStatus.HELD);
        Appointment followUp = Appointment.builder()
                .slot(slot)
                .patientProfile(original.getPatientProfile())
                .doctor(original.getDoctor())
                .service(original.getService())
                .bookedBy(original.getDoctor().getAccount())
                .status(AppointmentStatus.PENDING)
                .reason("Tái khám theo lịch hẹn " + original.getId())
                .fee(original.getFee())
                .holdExpiresAt(Instant.now().plus(Duration.ofMinutes(configInt("slot_hold_minutes", 10))))
                .build();
        return AppointmentResponse.fromEntity(appointments.save(followUp));
    }

    private int configInt(String key, int fallback) {
        return configs.findById(key)
                .map(config -> {
                    try {
                        return Integer.parseInt(config.getConfigValue());
                    } catch (NumberFormatException ignored) {
                        return fallback;
                    }
                })
                .orElse(fallback);
    }

    private Appointment appointment(Long accountId, Long id) { return appointments.findAssignedToDoctor(id, accountId).orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy lịch hẹn được phân công")); }
}
