package org.example.backend.service.ai;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.example.backend.config.AppProperties;
import org.example.backend.dto.response.AiDecision.Status;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;
import java.io.IOException;
import java.net.http.*;
import org.mockito.ArgumentMatchers;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class GroqClientTest {
    private final ObjectMapper mapper = new ObjectMapper();
    private final GroqClient client = new GroqClient(new AppProperties(), mapper);

    @Test
    void parsesChatCompletionAndRejectsMalformedResponses() throws Exception {
        String data = mapper.writeValueAsString(Map.of("status", "RECOMMEND", "text", "Gợi ý khoa", "specialtyId", 2));
        String response = mapper.writeValueAsString(Map.of("choices", List.of(Map.of("message", Map.of("content", data)))));
        assertEquals(Status.RECOMMEND, client.parse(response).status());
        assertEquals(2L, client.parse(response).specialtyId());
        assertThrows(IOException.class, () -> client.parse("{}"));
    }

    @Test
    void noSecretMeansNoRequest() {
        assertThrows(ResponseStatusException.class, () -> client.decide(List.of(), Map.of(), Map.of(), 3));
    }

    @SuppressWarnings("unchecked")
    private HttpResponse<String> response(int status, String body) {
        HttpResponse<String> result = mock(HttpResponse.class);
        when(result.statusCode()).thenReturn(status);
        when(result.body()).thenReturn(body);
        when(result.headers()).thenReturn(HttpHeaders.of(Map.of(), (k, v) -> true));
        return result;
    }

    private GroqClient withHttp(HttpClient http) {
        AppProperties config = new AppProperties();
        config.getAi().setApiKey("test-only");
        return new GroqClient(config, mapper, http);
    }

    @Test
    void temporaryFailuresRetryOnceAndRecover() throws Exception {
        String data = mapper.writeValueAsString(Map.of("status", "ASK", "text", "Bao lâu?", "specialtyId", 0));
        String body = mapper.writeValueAsString(Map.of("choices", List.of(Map.of("message", Map.of("content", data)))));
        var ok = response(200, body);
        for (var failure : List.of(response(503, "maintenance"), response(422, "{}"),
                response(400, "{\"error\":{\"code\":\"tool_use_failed\"}}"),
                response(400, "{\"error\":{\"code\":\"json_validate_failed\"}}"), response(200, "{}"))) {
            HttpClient http = mock(HttpClient.class);
            when(http.send(any(), ArgumentMatchers.<HttpResponse.BodyHandler<String>>any()))
                    .thenReturn(failure).thenReturn(ok);
            assertEquals(Status.ASK, withHttp(http).decide(List.of(), Map.of(), Map.of(), 2).status());
            verify(http, times(2)).send(any(), any());
        }
    }

    @Test
    void classifiesFailuresAndNeverExposesProviderBody() throws Exception {
        for (int status : List.of(400, 401, 403, 404, 413, 429, 502)) {
            HttpClient http = mock(HttpClient.class);
            var failure = response(status, "{\"error\":{\"message\":\"PRIVATE_INPUT\"}}");
            when(http.send(any(), ArgumentMatchers.<HttpResponse.BodyHandler<String>>any())).thenReturn(failure);
            var error = assertThrows(ResponseStatusException.class,
                    () -> withHttp(http).decide(List.of(), Map.of(), Map.of(), 2));
            assertFalse(error.getReason().contains("PRIVATE_INPUT"));
            assertEquals(switch (status) {
                case 400 -> 502;
                case 413, 429 -> status;
                default -> 503;
            }, error.getStatusCode().value());
            verify(http, times(status == 502 ? 2 : 1)).send(any(), any());
        }
    }
}
