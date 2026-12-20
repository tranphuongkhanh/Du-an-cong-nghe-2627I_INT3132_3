package org.example.backend.service.ai;

import org.example.backend.config.AppProperties;
import org.example.backend.dto.request.AiAdviceRequest;
import org.example.backend.dto.response.*;
import org.example.backend.dto.response.AiDecision.Status;
import org.example.backend.entity.*;
import org.example.backend.exception.*;
import org.example.backend.repository.*;
import org.junit.jupiter.api.*;
import org.springframework.web.server.ResponseStatusException;
import java.time.LocalDate;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;

class AiAdviceServiceTest {
    private final GroqClient groq = mock(GroqClient.class);
    private final AiConversationService history = mock(AiConversationService.class);
    private final SpecialtyRepository specialties = mock(SpecialtyRepository.class);
    private final PatientProfileRepository profiles = mock(PatientProfileRepository.class);
    private final AppProperties config = new AppProperties();
    private final AiAdviceService advice = new AiAdviceService(history, groq, new AiSafetyPolicy(), profiles, specialties, config);

    @Test
    void explanationUsesReportedSymptomsOnly() {
        var messages = List.of(new AiAdviceResponse.Message("user", "Đau tai và nghẹt mũi"));
        String reason = new AiSafetyPolicy().reason("đau tai|viêm xoang|nghẹt mũi", messages, "Tai Mũi Họng");
        assertTrue(reason.contains("đau tai, nghẹt mũi"));
        assertFalse(reason.contains("viêm xoang"));
    }

    private AiAdviceRequest input(String text, Long profile) {
        return new AiAdviceRequest(text, UUID.randomUUID(), null, profile, null);
    }

    @Test
    void detectsUrgentAtStartWithoutNetwork() {
        advice.advise(1, input("Tôi đột ngột khó nói!", null));
        verifyNoInteractions(groq);
        verify(history).append(eq(1L), isNull(), any(), argThat(a -> a.status() == Status.EMERGENCY), isNull());
    }

    @Test
    void modelWarningOverridesAnySpecialty() {
        when(groq.decide(any(), any(), any(), anyInt())).thenReturn(new AiDecision(Status.EMERGENCY, "x", 5L));
        advice.advise(1, input("khác", null));
        verify(history).append(eq(1L), isNull(), any(), argThat(a ->
                a.status() == Status.EMERGENCY && a.specialtyId() == null && a.text().contains("115")), isNull());
    }

    @Test
    void onlyApprovedFieldsGoToGroq() {
        config.getAi().setDemoProfileIds(List.of(2L));
        when(profiles.findByIdAndAccountId(2L, 1L)).thenReturn(Optional.of(PatientProfile.builder()
                .id(2L).fullName("Private Name").dob(LocalDate.of(2010, 5, 1)).phone("0900000000")
                .medicalHistory("Không").allergies("Bụi").build()));
        when(specialties.findByActiveTrueOrderByNameAsc()).thenReturn(List.of(Specialty.builder().id(3L).name("Nhi").build()));
        when(groq.decide(any(), any(), any(), anyInt())).thenReturn(new AiDecision(Status.RECOMMEND, "Gợi ý", 3L));
        advice.advise(1, input("Đau tai. SĐT 0900000000", 2L));
        verify(groq).decide(argThat(list -> !list.toString().contains("0900000000")), eq(Map.of(3L,"Nhi")),
                argThat(m -> m.keySet().equals(Set.of("age","medicalHistory","allergies"))), eq(3));
        verify(history).append(eq(1L), isNull(), any(), any(), eq("Nhi"));
    }

    @Test
    void rejectsUnapprovedProfileAndUnknownSpecialty() {
        assertThrows(BadRequestException.class, () -> advice.advise(1, input("mệt", 9L)));
        verifyNoInteractions(groq);
        when(groq.decide(any(), any(), any(), anyInt())).thenReturn(new AiDecision(Status.RECOMMEND, "x", 99L));
        assertThrows(ResponseStatusException.class, () -> advice.advise(1, input("mệt", null)));
        verify(history, never()).append(anyLong(), any(), any(), any(), any());
    }

    @Test
    void shortNegativeAnswerDoesNotLeadToReorderedDuplicateQuestion() {
        var chat = new AiConversationService.Conversation(2, 1, null, Status.ASK, 1, null, null, List.of(
                new AiAdviceResponse.Message("user", "Mô tả mẫu"),
                new AiAdviceResponse.Message("assistant", "Bạn có bất kỳ triệu chứng khác như đỏ mắt, đau tai, nghẹt mũi hoặc ho nào không?")));
        when(history.get(1, 2)).thenReturn(chat);
        when(groq.decide(any(), any(), any(), eq(2))).thenReturn(
                new AiDecision(Status.ASK, "Bạn có thấy bất kỳ triệu chứng nào khác như đau tai, đỏ mắt hay nghẹt mũi không?", 0L));
        when(groq.decide(any(), any(), any(), eq(0))).thenReturn(new AiDecision(Status.ASK, "Hỏi lại?", 0L));
        advice.advise(1, new AiAdviceRequest("không", UUID.randomUUID(), 2L, null, 1L));
        verify(groq).decide(argThat(messages -> messages.size() == 3 && messages.get(2).content().equals("không")),
                any(), any(), eq(0));
        verify(history).append(eq(1L), eq(chat), any(), argThat(a -> a.status() == Status.INSUFFICIENT), isNull());
    }

    @Test
    void lastAnswerCanTriggerEmergencyButNeverQuestionFour() {
        var chat = new AiConversationService.Conversation(2, 3, null, Status.ASK, 3, null, null, List.of());
        when(history.get(1, 2)).thenReturn(chat);
        when(groq.decide(any(), any(), eq(Map.of()), eq(0))).thenReturn(new AiDecision(Status.ASK, "?", null));
        advice.advise(1, new AiAdviceRequest("mệt", UUID.randomUUID(), 2L, null, 3L));
        verify(history).append(eq(1L), eq(chat), any(), argThat(a -> a.status() == Status.INSUFFICIENT), isNull());
        advice.advise(1, new AiAdviceRequest("dot ngot kho noi", UUID.randomUUID(), 2L, null, 3L));
        verify(history).append(eq(1L), eq(chat), any(), argThat(a -> a.status() == Status.EMERGENCY), isNull());
        assertThrows(ConflictException.class, () -> advice.advise(1, new AiAdviceRequest("x", UUID.randomUUID(), 2L, null, 2L)));
    }
}
