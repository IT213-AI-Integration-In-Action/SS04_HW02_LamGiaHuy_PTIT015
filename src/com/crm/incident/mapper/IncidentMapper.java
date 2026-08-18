package com.crm.incident.mapper;

import com.crm.incident.dto.IncidentExtraction;
import com.crm.incident.entity.IncidentReport;
import com.crm.incident.enums.IncidentType;

/**
 * Mapper Service chịu trách nhiệm kiểm tra logic nghiệp vụ phòng thủ
 * và chuyển đổi dữ liệu từ DTO trung gian (IncidentExtraction) sang JPA Entity (IncidentReport).
 */
public class IncidentMapper {

    private static final double MIN_CONFIDENCE_THRESHOLD = 0.60;

    /**
     * Map từ DTO bóc tách AI sang JPA Entity.
     * Thừa hưởng Lập trình phòng thủ (Defensive Programming).
     */
    public IncidentReport toEntity(IncidentExtraction dto) {
        if (dto == null) {
            throw new IllegalArgumentException("[Defensive Guard] DTO bóc tách từ AI không được null!");
        }

        // Rule 1: Kiểm tra driverId bắt buộc
        if (dto.driverId() == null || dto.driverId().isBlank()) {
            throw new IllegalArgumentException("[Business Constraint] driverId không được để trống khi lưu vào Database!");
        }

        // Rule 2: Kiểm tra độ tin cậy từ AI (Confidence Score Threshold)
        if (dto.confidenceScore() != null && dto.confidenceScore() < MIN_CONFIDENCE_THRESHOLD) {
            throw new IllegalArgumentException(
                String.format("[Defensive Guard] Độ tin cậy từ AI quá thấp (%.2f < %.2f). Yêu cầu chuyển sang xử lý thủ công (Manual Review)!",
                        dto.confidenceScore(), MIN_CONFIDENCE_THRESHOLD)
            );
        }

        // Rule 3: Map chuỗi extractedType sang IncidentType Enum phòng thủ
        IncidentType type = IncidentType.fromString(dto.extractedType());

        // Khởi tạo Entity an toàn thông qua Static Factory Method
        return IncidentReport.createFromExtractedData(
                dto.driverId(),
                dto.rawMessage(),
                type,
                dto.severity(),
                dto.location(),
                dto.estimatedCost(),
                dto.confidenceScore()
        );
    }
}
