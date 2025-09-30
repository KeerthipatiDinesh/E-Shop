package com.authservice.util;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

import org.springframework.stereotype.Component;

@Component
public class SessionUtil {
	
	private static final DateTimeFormatter FORMATTER =
            DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    // Returns only the timestamp string, e.g. 20250925-145312
    public static String generateTimestampSessionId() {
        return LocalDateTime.now().format(FORMATTER);
    }
    
    public static String generateSessionId(String email, String type) {
        String safeEmail = email.replaceAll("[^a-zA-Z0-9]", "_");
        String timestamp = LocalDateTime.now().format(FORMATTER);
        return type.toUpperCase() + "-" + safeEmail + "-" + timestamp;
    }
}
