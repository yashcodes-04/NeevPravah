package com.neevpravah.auth.config;

import com.google.auth.oauth2.GoogleCredentials;
import com.google.firebase.FirebaseApp;
import com.google.firebase.FirebaseOptions;
import com.google.firebase.auth.FirebaseAuth;
import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.io.ByteArrayInputStream;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

@Configuration
public class FirebaseConfig {

    private static final Logger log = LoggerFactory.getLogger(FirebaseConfig.class);

    @Value("${app.firebase.service-account-path:}")
    private String serviceAccountPath;

    @Value("${app.firebase.project-id:}")
    private String projectId;

    @Value("${app.firebase.client-email:}")
    private String clientEmail;

    @Value("${app.firebase.private-key:}")
    private String privateKey;

    private boolean initialized = false;

    @PostConstruct
    public void init() {
        if (!FirebaseApp.getApps().isEmpty()) {
            initialized = true;
            return;
        }

        try {
            GoogleCredentials credentials = loadCredentials();
            if (credentials == null) {
                log.warn("Firebase credentials are not configured yet. Update backend/.env before verifying tokens.");
                return;
            }

            FirebaseOptions.Builder builder = FirebaseOptions.builder()
                    .setCredentials(credentials);
            if (hasText(projectId) && !projectId.startsWith("your-")) {
                builder.setProjectId(projectId);
            }

            FirebaseApp.initializeApp(builder.build());
            initialized = true;
            log.info("Firebase Admin SDK initialized successfully.");
        } catch (IOException e) {
            log.error("Failed to initialize Firebase Admin SDK: {}", e.getMessage());
        }
    }

    @Bean
    public FirebaseAuth firebaseAuth() {
        if (!initialized || FirebaseApp.getApps().isEmpty()) {
            return null;
        }
        return FirebaseAuth.getInstance();
    }

    public boolean isInitialized() {
        return initialized && !FirebaseApp.getApps().isEmpty();
    }

    private GoogleCredentials loadCredentials() throws IOException {
        if (hasText(serviceAccountPath)) {
            Path path = Path.of(serviceAccountPath);
            if (Files.exists(path) && Files.isRegularFile(path)) {
                try (InputStream is = new FileInputStream(path.toFile())) {
                    return GoogleCredentials.fromStream(is);
                }
            }
        }

        if (hasText(projectId) && hasText(clientEmail) && hasText(privateKey)
                && !projectId.startsWith("your-")
                && !privateKey.contains("YOUR_PRIVATE_KEY_HERE")) {
            String normalizedKey = privateKey.replace("\\n", "\n");
            String json = """
                    {
                      "type": "service_account",
                      "project_id": "%s",
                      "client_email": "%s",
                      "private_key": "%s",
                      "token_uri": "https://oauth2.googleapis.com/token"
                    }
                    """.formatted(
                    escapeJson(projectId),
                    escapeJson(clientEmail),
                    escapeJson(normalizedKey)
            );
            try (InputStream is = new ByteArrayInputStream(json.getBytes(StandardCharsets.UTF_8))) {
                return GoogleCredentials.fromStream(is);
            }
        }

        return null;
    }

    private static boolean hasText(String value) {
        return value != null && !value.isBlank();
    }

    private static String escapeJson(String value) {
        return value
                .replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "\\r");
    }
}
