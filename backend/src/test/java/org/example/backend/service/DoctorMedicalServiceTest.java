package org.example.backend.service;

import org.example.backend.config.AppProperties;
import org.example.backend.dto.request.SaveMedicalRecordRequest;
import org.example.backend.entity.Appointment;
import org.example.backend.entity.Doctor;
import org.example.backend.entity.MedicalRecord;
import org.example.backend.entity.PatientProfile;
import org.example.backend.entity.PrescriptionItem;
import org.example.backend.enums.AppointmentStatus;
import org.example.backend.repository.AppointmentRepository;
import org.example.backend.repository.DoctorRepository;
import org.example.backend.repository.MedicalRecordRepository;
import org.example.backend.repository.PrescriptionItemRepository;
import org.example.backend.repository.SystemConfigRepository;
import org.example.backend.repository.TimeSlotRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class DoctorMedicalServiceTest {
    private final AppProperties properties = new AppProperties();
    private final AppointmentRepository appointments = mock(AppointmentRepository.class);
    private final DoctorRepository doctors = mock(DoctorRepository.class);
    private final MedicalRecordRepository records = mock(MedicalRecordRepository.class);
    private final PrescriptionItemRepository prescriptions = mock(PrescriptionItemRepository.class);
    private final DoctorMedicalService service = new DoctorMedicalService(
            mock(TimeSlotAvailability.class), appointments, doctors, records, prescriptions, mock(TimeSlotRepository.class),
            mock(SystemConfigRepository.class), properties);

    @BeforeEach
    void configureAppointment() {
        properties.getClinic().setCode("TEST1");
        Doctor doctor = Doctor.builder().id(3L).build();
        Appointment appointment = Appointment.builder().id(1L).status(AppointmentStatus.IN_PROGRESS)
                .patientProfile(PatientProfile.builder().id(4L).build()).doctor(doctor).build();
        when(appointments.findAssignedToDoctorForUpdate(1L, 2L)).thenReturn(Optional.of(appointment));
        when(doctors.findByAccountIdWithDetails(2L)).thenReturn(Optional.of(doctor));
        when(records.save(any(MedicalRecord.class))).thenAnswer(invocation -> {
            MedicalRecord record = invocation.getArgument(0);
            record.setId(5L);
            when(records.findByAppointmentId(1L)).thenReturn(Optional.of(record));
            return record;
        });
    }

    @Test
    void issuesCodeByDefaultWhenAnExistingRecordAddsMedicationAndKeepsItOnSave() {
        assertNull(service.save(2L, 1L, new SaveMedicalRecordRequest()).getPrescriptionCode());

        SaveMedicalRecordRequest request = requestWithMedication();
        String code = service.save(2L, 1L, request).getPrescriptionCode();

        assertTrue(code.matches("TEST1[a-z0-9]{7}-C"));
        assertEquals(code, service.save(2L, 1L, request).getPrescriptionCode());
    }

    @Test
    void usesSelectedPrescriptionTypeForNewCode() {
        SaveMedicalRecordRequest request = requestWithMedication();
        request.setPrescriptionType("H");

        assertTrue(service.save(2L, 1L, request).getPrescriptionCode().matches("TEST1[a-z0-9]{7}-H"));
    }

    private SaveMedicalRecordRequest requestWithMedication() {
        var request = new SaveMedicalRecordRequest();
        var item = new SaveMedicalRecordRequest.Prescription();
        item.setDrugName("Thuốc minh họa");
        request.setPrescriptions(List.of(item));
        when(prescriptions.findAllByMedicalRecordId(5L))
                .thenReturn(List.of(PrescriptionItem.builder().drugName(item.getDrugName()).build()));
        return request;
    }
}
