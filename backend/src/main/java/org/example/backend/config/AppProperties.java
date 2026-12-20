package org.example.backend.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
@ConfigurationProperties(prefix = "app")
@Getter
@Setter
public class AppProperties {
    private Ai ai = new Ai();

    @Getter @Setter
    public static class Ai {
        private String apiKey = "";
        private String model = "openai/gpt-oss-20b";
        private int timeoutSeconds = 25;
        private List<Long> demoProfileIds = List.of();
    }


    private Jwt jwt = new Jwt();
    private Auth auth = new Auth();
    private Cors cors = new Cors();
    private String frontendUrl = "http://localhost:5173";
    private Minio minio = new Minio();
    private Sepay sepay = new Sepay();
    private Clinic clinic = new Clinic();

    @Getter @Setter
    public static class Clinic {
        private String code;
        private String name;
        private String address;
        private String phone;
    }

    @Getter @Setter
    public static class Sepay {
        private String checkoutUrl = "https://pay-sandbox.sepay.vn/v1/checkout/init";
        private String merchantId = "";
        private String secretKey = "";
        private String ipnSecretKey = "";
        private String successUrl = "http://localhost:5173/payment/return";
        private String errorUrl = "http://localhost:5173/payment/return";
        private String cancelUrl = "http://localhost:5173/payment/return";
        private String ipnUrl = "";
        private String apiBaseUrl = "https://userapi-sandbox.sepay.vn/v2";
        private String apiToken = "";
        private String bankAccountId = "";
    }

    @Getter @Setter
    public static class Minio {
        private String endpoint = "http://localhost:9000";
        private String accessKey = "minioadmin";
        private String secretKey = "minioadmin";
        private String bucket = "medical-records";
        private String region = "us-east-1";
    }

    @Getter
    @Setter
    public static class Jwt {
        private String secret = "dGhpc2lzYWJlYXV0aWZ1bHNlY3JldGtleWZvcmp3dHRva2VuZ2VuZXJhdGlvbnZkdDIwMjY=";
        private long expirationMs = 3600000L; // 60 minutes
        private long refreshExpirationMs = 604800000L; // 7 days
    }

    @Getter
    @Setter
    public static class Auth {
        private long verificationExpirationMs = 86400000L; // 24 hours
        private long resetPasswordExpirationMs = 3600000L; // 1 hour
    }

    @Getter
    @Setter
    public static class Cors {
        private List<String> allowedOrigins = List.of("http://localhost:5173", "http://localhost:3000");
    }
}
