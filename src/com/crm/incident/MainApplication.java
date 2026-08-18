package com.crm.incident;

import com.crm.incident.dto.IncidentExtraction;
import com.crm.incident.entity.IncidentReport;
import com.crm.incident.mapper.IncidentMapper;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * Console Application chạy thử nghiệm chứng minh việc bóc tách dữ liệu phòng thủ
 * qua Java Record DTO và JPA Entity.
 */
public class MainApplication {

    public static void main(String[] args) {
        System.out.println("=========================================================================================");
        System.out.println("   DEMO HỆ THỐNG BÓC TÁCH DỮ LIỆU PHÒNG THỦ (DEFENSIVE DATA EXTRACTION ARCHITECTURE)     ");
        System.out.println("=========================================================================================\n");

        IncidentMapper mapper = new IncidentMapper();

        // --------------------------------------------------------------------------------------------------
        // KỊCH BẢN 1: HAPPY PATH - AI bóc tách dữ liệu hợp lệ
        // --------------------------------------------------------------------------------------------------
        System.out.println(">>> [KỊCH BẢN 1] Bóc tách AI thành công với dữ liệu chuẩn (Happy Path)...");
        try {
            IncidentExtraction validDto = new IncidentExtraction(
                    " DRV-9982 ", // Dữ liệu có khoảng trắng thừa -> sẽ được trim phòng thủ
                    "Xe bị hỏng lốp trên cao tốc QL1A, cần cứu hộ gấp",
                    "vehicle_breakdown",
                    "MEDIUM",
                    "Km 45, QL1A, Bình Thuận",
                    new BigDecimal("1500000.00"),
                    0.92,
                    Instant.now()
            );

            System.out.println(" -> 1. Khởi tạo Record DTO thành công: " + validDto);

            // Chuyển đổi sang JPA Entity thông qua Mapper
            IncidentReport entity = mapper.toEntity(validDto);
            System.out.println(" -> 2. Mapping sang JPA Entity thành công!");
            System.out.println(" -> 3. Thông tin Entity: " + entity);
            System.out.println(" -> 4. Trạng thái khởi tạo mặc định: " + entity.getStatus());

            // Phê duyệt báo cáo
            entity.approveReport("Đã xác thực thông tin qua điện thoại với tài xế");
            System.out.println(" -> 5. Trạng thái sau khi Phê duyệt (Approve): " + entity.getStatus() + "\n");

        } catch (Exception e) {
            System.err.println(" Lỗi Kịch bản 1: " + e.getMessage());
        }

        // --------------------------------------------------------------------------------------------------
        // KỊCH BẢN 2: DEFENSIVE GUARD TRONG RECORD DTO - AI trả về dữ liệu ảo giác (Hallucination)
        // --------------------------------------------------------------------------------------------------
        System.out.println(">>> [KỊCH BẢN 2] AI trả về Confidence Score âm (-0.5) hoặc Chi phí âm...");
        try {
            IncidentExtraction invalidDto = new IncidentExtraction(
                    "DRV-1102",
                    "Xe va chạm nhẹ",
                    "ACCIDENT",
                    "LOW",
                    "Hà Nội",
                    new BigDecimal("-500000.00"), // Chi phí âm!
                    -0.5, // Confidence Score âm!
                    Instant.now()
            );
            System.out.println(" -> Thất bại: Đã không chặn được dữ liệu bẩn!");
        } catch (IllegalArgumentException e) {
            System.out.println(" -> [THÀNH CÔNG CHẶN VỚI DEFENSIVE GUARD]: " + e.getMessage() + "\n");
        }

        // --------------------------------------------------------------------------------------------------
        // KỊCH BẢN 3: DEFENSIVE MAPPER GUARD - AI trả về độ tin cậy thấp (Confidence Score < 0.60)
        // --------------------------------------------------------------------------------------------------
        System.out.println(">>> [KỊCH BẢN 3] AI trả về độ tin cậy quá thấp (Confidence Score = 0.45)...");
        try {
            IncidentExtraction lowConfidenceDto = new IncidentExtraction(
                    "DRV-5541",
                    "Tin nhắn mập mờ: Alo alo...",
                    "OTHER",
                    "LOW",
                    "UNKNOWN",
                    BigDecimal.ZERO,
                    0.45, // Confidence score quá thấp
                    Instant.now()
            );
            System.out.println(" -> 1. Khởi tạo Record DTO thành công (AI raw extraction received).");

            IncidentReport entity = mapper.toEntity(lowConfidenceDto);
            System.out.println(" -> Thất bại: Đã lưu dữ liệu độ tin cậy thấp vào Database!");
        } catch (IllegalArgumentException e) {
            System.out.println(" -> [THÀNH CÔNG CHẶN Ở MAPPER LAYER]: " + e.getMessage() + "\n");
        }

        // --------------------------------------------------------------------------------------------------
        // KỊCH BẢN 4: DEFENSIVE ENUM FALLBACK - AI trả về Enum không tồn tại trong hệ thống
        // --------------------------------------------------------------------------------------------------
        System.out.println(">>> [KỊCH BẢN 4] AI trả về IncidentType không xác định ('UNKNOWN_AI_CATEGORY')...");
        try {
            IncidentExtraction unknownTypeDto = new IncidentExtraction(
                    "DRV-7731",
                    "Tài xế bị chậm chuyến do kẹt xe kéo dài",
                    "UNKNOWN_AI_CATEGORY", // Enum không có trong hệ thống
                    "HIGH",
                    "Ngã tư Hàng Xanh",
                    BigDecimal.ZERO,
                    0.88,
                    Instant.now()
            );

            System.out.println(" -> 1. Khởi tạo Record DTO thành công.");
            IncidentReport entity = mapper.toEntity(unknownTypeDto);
            System.out.println(" -> 2. Mapper xử lý fallback phòng thủ thành công!");
            System.out.println(" -> 3. Enum trong Entity sau fallback: " + entity.getIncidentType() + "\n");

        } catch (Exception e) {
            System.err.println(" Lỗi Kịch bản 4: " + e.getMessage());
        }

        System.out.println("=========================================================================================");
        System.out.println("   KẾT THÚC DEMO - TOÀN BỘ CÁC LỚP RECORD VÀ ENTITY KHỞI TẠO HOÀN HẢO KHÔNG LỖI RUNTIME   ");
        System.out.println("=========================================================================================");
    }
}
