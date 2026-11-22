package org.example.backend.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.example.backend.config.AppProperties;
import org.springframework.stereotype.Component;
import java.math.BigDecimal;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.Map;

@Component
@RequiredArgsConstructor
public class SepayRefundClient {
    private final AppProperties properties;
    private final ObjectMapper mapper;

    public Map<String,Object> submit(String transactionId, BigDecimal amount, String idempotencyKey) throws Exception {
        var cfg = properties.getSepay();
        String url = cfg.getApiBaseUrl() + "/transactions/" + encodePath(transactionId) + "/refund";
        byte[] body = mapper.writeValueAsBytes(Map.of("refund_amount", amount.longValueExact()));
        HttpRequest request = HttpRequest.newBuilder(URI.create(url)).header("Authorization", "Bearer " + cfg.getApiToken())
                .header("X-Idempotency-Key", idempotencyKey).header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofByteArray(body)).build();
        return send(request);
    }

    public Map<String,Object> getRefund(String refundId) throws Exception {
        var cfg = properties.getSepay();
        String url = cfg.getApiBaseUrl() + "/bank-accounts/" + encodePath(cfg.getBankAccountId()) + "/refunds/" + encodePath(refundId);
        HttpRequest request = HttpRequest.newBuilder(URI.create(url)).header("Authorization", "Bearer " + cfg.getApiToken()).GET().build();
        return send(request);
    }

    private Map<String,Object> send(HttpRequest request) throws Exception {
        HttpResponse<String> response = HttpClient.newHttpClient().send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        Map<String,Object> parsed = mapper.readValue(response.body(), new TypeReference<>() {});
        if (response.statusCode() >= 500 || response.statusCode() == 429) throw new RetryableSepayException("SePay returned " + response.statusCode());
        if (response.statusCode() >= 400) throw new FinalSepayException(response.statusCode(), parsed);
        return parsed;
    }

    private static String encodePath(String value) { return java.net.URLEncoder.encode(value, StandardCharsets.UTF_8); }

    public static class RetryableSepayException extends RuntimeException {
        public RetryableSepayException(String message) { super(message); }
    }
    public static class FinalSepayException extends RuntimeException {
        private final int statusCode;
        private final Map<String,Object> response;
        public FinalSepayException(int statusCode, Map<String,Object> response) { super("SePay rejected refund: " + statusCode); this.statusCode = statusCode; this.response = response; }
        public int getStatusCode() { return statusCode; }
        public Map<String,Object> getResponse() { return response; }
    }
}
