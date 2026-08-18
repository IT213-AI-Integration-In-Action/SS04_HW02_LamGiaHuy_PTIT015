package com.crm.incident.enums;

/**
 * Enum định nghĩa các loại sự cố hệ thống bóc tách được từ tin nhắn của tài xế.
 */
public enum IncidentType {
    ACCIDENT,
    VEHICLE_BREAKDOWN,
    TRAFFIC_DELAY,
    CUSTOMER_COMPLAINT,
    OTHER;

    /**
     * Fallback phòng thủ an toàn (Defensive Fallback) khi AI trả về chuỗi Enum không đúng định dạng.
     */
    public static IncidentType fromString(String value) {
        if (value == null || value.isBlank()) {
            return OTHER;
        }
        try {
            return IncidentType.valueOf(value.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            System.err.println("[Defensive Warning] Không nhận diện được IncidentType '" + value + "' từ LLM. Tự động fallback về 'OTHER'.");
            return OTHER;
        }
    }
}
