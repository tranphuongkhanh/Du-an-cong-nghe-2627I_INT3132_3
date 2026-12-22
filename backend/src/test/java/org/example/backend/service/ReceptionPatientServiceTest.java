package org.example.backend.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.example.backend.dto.request.UpdateReceptionPatientRequest;
import org.example.backend.entity.PatientProfile;
import org.example.backend.repository.AccountRepository;
import org.example.backend.repository.PatientProfileRepository;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ReceptionPatientServiceTest {
    @Test
    void receptionSearchDetailsAndUpdatesExcludeClinicalFieldsEvenWhenPresent() {
        var profiles = mock(PatientProfileRepository.class);
        var service = new ReceptionPatientService(profiles, mock(AccountRepository.class));
        var profile = PatientProfile.builder().id(42L).fullName("Demo").bloodType("A")
                .allergies("clinical allergy").medicalHistory("clinical history").build();
        when(profiles.searchProfiles("Demo")).thenReturn(List.of(profile));
        when(profiles.findById(42L)).thenReturn(Optional.of(profile));

        when(profiles.save(profile)).thenReturn(profile);
        var update = new UpdateReceptionPatientRequest();
        update.setFullName("Demo");
        update.setAddress("New address");
        var mapper = new ObjectMapper();
        for (var result : List.of(service.search(" Demo ").get(0), service.get(42L), service.update(42L, update))) {
            var json = mapper.valueToTree(result);
            assertEquals("Demo", json.get("fullName").asText());
            assertFalse(json.has("bloodType"));
            assertFalse(json.has("medicalHistory"));
            assertFalse(json.has("allergies"));
        }
        assertEquals("New address", profile.getAddress());
        assertEquals("clinical allergy", profile.getAllergies());
        assertEquals("A", profile.getBloodType());
        assertEquals("clinical history", profile.getMedicalHistory());
    }
}
