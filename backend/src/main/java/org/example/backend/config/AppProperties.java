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

    private Jwt jwt = new Jwt();
    private Auth auth = new Auth();
    private Cors cors = new Cors();
    private String frontendUrl = "http://localhost:5173";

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
