package org.example.backend.service.ai;

import org.example.backend.controller.AiConsultationController;
import org.example.backend.dto.request.*;
import org.example.backend.dto.response.*;
import org.example.backend.dto.response.AiDecision.Status;
import org.example.backend.exception.*;
import org.example.backend.service.AppointmentService;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.transaction.annotation.Transactional;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Transactional
@Sql("/ai-demo.sql")
@EnabledIfEnvironmentVariable(named="AI_TEST_DATABASE", matches="disposable")
class AiConsultationIntegrationTest {
    @Autowired AiConversationService history;
    @Autowired AiAvailabilityService availability;
    @Autowired AiConsultationController controller;
    @Autowired AiAdviceService advice;
    @Autowired AppointmentService appointments;
    @Autowired JdbcTemplate db;

    @Test
    @WithMockUser(roles="DOCTOR")
    void rejectsOtherRoles() {
        assertThrows(AccessDeniedException.class, () -> controller.list(null, 0));
    }

    @Test
    void ownershipOrderingAndDeletion() {
        long owner = 810001;
        var first = new AiAdviceRequest("Câu hỏi mẫu", UUID.randomUUID(), null, owner, null);
        long id = history.append(owner, null, first, new AiDecision(Status.ASK, "Bao lâu?", null), null);
        assertEquals(id, history.previous(owner, first.requestId()).orElseThrow());
        assertTrue(history.previous(810002, first.requestId()).isEmpty());
        assertTrue(history.list(810002, 0).isEmpty());
        assertThrows(ResourceNotFoundException.class, () -> history.get(810002, id));
        assertThrows(ResourceNotFoundException.class, () -> history.delete(810002, id));
        var chat = history.get(owner, id);
        assertEquals(1, chat.count());
        assertEquals(owner, chat.profileId());
        var second = new AiAdviceRequest("Hai ngày", UUID.randomUUID(), id, null, 1L);
        var result = new AiDecision(Status.RECOMMEND, "Gợi ý", owner);
        history.append(owner, chat, second, result, "Tai Mũi Họng");
        assertEquals(4, history.detail(owner, id).messages().size());
        assertEquals(810033, history.detail(owner, id).options().get(0).doctorId());
        assertThrows(ConflictException.class, () -> history.append(owner, chat, second, result, "x"));
        history.delete(owner, id);
        assertEquals(0, db.queryForObject("SELECT count(*) FROM ai_message WHERE conversation_id=?", Integer.class, id));
        assertThrows(ConflictException.class, () -> history.append(owner, chat, second, result, "x"));
    }

    @Test
    void noAppointmentsForHeldSlotsOrUnavailableServices() {
        var options = availability.earliest(810001);
        assertEquals(List.of(810033L,810003L,810004L), options.stream().map(AiAdviceResponse.Option::doctorId).toList());
        db.update("UPDATE time_slot SET status='HELD' WHERE id=810033");
        db.update("UPDATE doctor SET active=false WHERE id=810003");
        db.update("INSERT INTO work_schedule(doctor_id,work_date,is_day_off) SELECT doctor_id,work_date,true FROM work_schedule WHERE id=810004");
        assertEquals(810005, availability.earliest(810001).get(0).doctorId());
        db.update("UPDATE service SET active=false WHERE id=810001");
        assertTrue(availability.earliest(810001).isEmpty());
    }

    @Test
    void detectsEmergencyWithoutGroqAndReplaysOnce() {
        var input = new AiAdviceRequest("Đột ngột khó nói", UUID.randomUUID(), null, null, null);
        var result = advice.advise(810001, input);
        assertTrue(result.emergencyWarning());
        assertTrue(result.options().isEmpty());
        assertEquals(result.conversationId(), advice.advise(810001, input).conversationId());
        assertEquals(1, history.list(810001,0).size());
    }

    @Test
    void secondPatientCannotBookHeldTime() {
        var request = new CreateAppointmentRequest();
        request.setSlotId(810033L);
        request.setServiceId(810001L);
        request.setProfileId(810001L);
        assertNotNull(appointments.create(810001L,request));
        request.setProfileId(810002L);
        assertThrows(ConflictException.class, () -> appointments.create(810002L,request));
    }

    @Test
    @EnabledIfEnvironmentVariable(named="AI_TEST_LIVE", matches="true")
    void shortReplyAfterTwoQuestionsKeepsConversation() {
        var first = new AiAdviceRequest("Tình huống giả lập, đau nhẹ tai trái.", UUID.randomUUID(), null, null, null);
        long id = history.append(810001, null, first, new AiDecision(Status.ASK, "Đau bao lâu rồi?", null), null);
        var second = new AiAdviceRequest("Ba ngày, nghẹt mũi nhẹ.", UUID.randomUUID(), id, null, 1L);
        history.append(810001, history.get(810001, id), second,
                new AiDecision(Status.ASK, "Bạn có sốt hoặc chảy dịch tai không?", null), null);
        var third = new AiAdviceRequest("không", UUID.randomUUID(), id, null, 2L);
        var response = advice.advise(810001, third);
        assertEquals(3, response.version());
        assertEquals(6, response.messages().size());
        assertEquals("không", response.messages().get(4).content());
        assertNotEquals("Bạn có sốt hoặc chảy dịch tai không?", response.messages().get(5).content());
        assertEquals(6, advice.advise(810001, third).messages().size());
    }

    @Test
    @EnabledIfEnvironmentVariable(named="AI_TEST_LIVE", matches="true")
    void syntheticGroqBooking() {
        var input = new AiAdviceRequest("Tình huống giả lập: đau tai nhẹ và nghẹt mũi 3 ngày, không sốt, không khó thở. Muốn khám tai.",
                UUID.randomUUID(), null, 810001L, null);
        var response = advice.advise(810001, input);
        var clarifications = List.of(
                "Đau nhẹ bên tai phải, 3 ngày, mức 3/10, kèm nghẹt mũi, vẫn nghe rõ, không sốt hay chảy dịch.",
                "Không chấn thương, không khó thở, không triệu chứng khác, chưa dùng thuốc, sinh hoạt bình thường.",
                "Chỉ muốn chọn khoa để khám tai và mũi, không có thêm thông tin.");
        for (String reply : clarifications) {
            if (response.status() != Status.ASK) break;
            response = advice.advise(810001, new AiAdviceRequest(reply, UUID.randomUUID(),
                    response.conversationId(), null, response.version()));
        }
        assertEquals(Status.RECOMMEND, response.status());
        assertEquals(810001L, response.specialtyId());
        var option = response.options().get(0);
        var request = new CreateAppointmentRequest();
        request.setProfileId(response.profileId());
        request.setSlotId(option.slotId());
        request.setServiceId(810001L);
        assertNotNull(appointments.create(810001L, request));
    }
}
