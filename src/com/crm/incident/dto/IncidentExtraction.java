package com.crm.incident.dto;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * Java Record DTO đại diện cho dữ liệu bóc tách thô từ AI (LLM via BeanOutputConverter).
 * Áp dụng Lập trình phòng thủ (Defensive Programming) với Compact Constructor.
 */
public record IncidentExtraction(
    String driverId,
    String rawMessage,
    String extractedType,
    String severity,
    String location,
    BigDecimal estimatedCost,
    Double confidenceScore,
    Instant extractedAt
) {
    /**
     * Compact Constructor thực hiện validation & normalization dữ liệu bẩn ngay tại ranh giới khởi tạo.
     */
    public IncidentExtraction {
        // Normalization & Sanitization dữ liệu chuỗi từ AI
        driverId = (driverId != null) ? driverId.trim() : null;
        rawMessage = (rawMessage != null) ? rawMessage.trim() : "";
        extractedType = (extractedType != null && !extractedType.isBlank()) ? extractedType.trim().toUpperCase() : "OTHER";
        severity = (severity != null && !severity.isBlank()) ? severity.trim().toUpperCase() : "LOW";
        location = (location != null && !location.isBlank()) ? location.trim() : "UNKNOWN";
        extractedAt = (extractedAt != null) ? extractedAt : Instant.now();

        // Defensive Guards - Kiểm tra dữ liệu bất hợp lệ do AI ảo giác (Hallucination)
        if (confidenceScore != null && (confidenceScore < 0.0 || confidenceScore > 1.0)) {
            throw new IllegalArgumentException(
                "[Defensive Guard] Confidence score từ AI không hợp lệ (phải từ 0.0 đến 1.0): " + confidenceScore
            );
        }

        if (estimatedCost != null && estimatedCost.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException(
                "[Defensive Guard] Chi phí ước tính không thể là số âm: " + estimatedCost
            );
        }
    }
}
