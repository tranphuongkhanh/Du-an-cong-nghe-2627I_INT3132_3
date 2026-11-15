package org.example.backend.service;

import lombok.RequiredArgsConstructor;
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
import java.time.Duration;
import java.time.Instant;
import java.util.List;

@Service @RequiredArgsConstructor
public class DoctorMedicalService {
    private final AppointmentRepository appointments;
    private final DoctorRepository doctors;
    private final MedicalRecordRepository records;
    private final PrescriptionItemRepository prescriptions;
    private final TimeSlotRepository slots;
    private final SystemConfigRepository configs;

    @Transactional(readOnly = true)
    public List<AppointmentResponse> history(Long accountId, Long profileId) {
        return appointments.findPatientHistoryForDoctor(profileId, accountId).stream().map(AppointmentResponse::fromEntity).toList();
    }

    @Transactional
    public MedicalRecordResponse save(Long accountId, Long appointmentId, SaveMedicalRecordRequest request) {
        Appointment a = appointment(accountId, appointmentId);
        if (a.getStatus() != AppointmentStatus.IN_PROGRESS && a.getStatus() != AppointmentStatus.CHECKED_IN)
            throw new ConflictException("Chỉ có thể ghi kết quả cho lịch đang khám hoặc đã check-in");
        Doctor d = doctors.findByAccountIdWithDetails(accountId).orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy hồ sơ bác sĩ"));
        MedicalRecord record = records.findByAppointmentId(appointmentId).orElseGet(() -> MedicalRecord.builder().appointment(a).patientProfile(a.getPatientProfile()).doctor(d).build());
        record.setSymptoms(request.getSymptoms()); record.setDiagnosis(request.getDiagnosis()); record.setAdvice(request.getAdvice()); record.setFollowUpDate(request.getFollowUpDate());
        record = records.save(record);
        prescriptions.deleteAllByMedicalRecordId(record.getId());
        if (request.getPrescriptions() != null) for (var p : request.getPrescriptions()) prescriptions.save(PrescriptionItem.builder().medicalRecord(record).drugName(p.getDrugName().trim()).dosage(p.getDosage()).duration(p.getDuration()).instruction(p.getInstruction()).build());
        return MedicalRecordResponse.from(record, prescriptions.findAllByMedicalRecordId(record.getId()));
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
