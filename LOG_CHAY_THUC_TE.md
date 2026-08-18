# MINH CHỨNG CHẠY THỰC TẾ KHÔNG LỖI RUNTIME (EXECUTION PROOF LOG)

> **Dự án**: Hệ thống CRM Bóc tách Tin nhắn Tài xế  
> **Môi trường thử nghiệm**:  
> - **Java Version**: Java 17.0.12 LTS (OpenJDK/Oracle HotSpot 64-Bit VM)  
> - **Hệ điều hành**: Windows 11  
> - **Lớp chạy chính**: `com.crm.incident.MainApplication`  
> - **Trạng thái biên dịch & Chạy**: Thành công 100% (Exit Code = 0)

---

## 1. LỆNH BIÊN DỊCH & THỰC THI (COMMAND LINE)

### A. Biên dịch mã nguồn (Compilation)
```bash
javac -encoding UTF-8 -d bin src/jakarta/persistence/*.java src/com/crm/incident/enums/*.java src/com/crm/incident/dto/*.java src/com/crm/incident/entity/*.java src/com/crm/incident/mapper/*.java src/com/crm/incident/*.java
```
*Kết quả*: Biên dịch thành công 100%, tạo ra toàn bộ các tệp tin `.class` trong thư mục `bin/` mà không gặp bất kỳ lỗi hay cảnh báo nào.

---

### B. Chạy ứng dụng console (Execution)
```bash
java "-Dfile.encoding=UTF-8" -cp bin com.crm.incident.MainApplication
```

---

## 2. CONSOLE OUTPUT LOG CHẠY THỰC TẾ

```text
=========================================================================================
   DEMO HỆ THỐNG BÓC TÁCH DỮ LIỆU PHÒNG THỦ (DEFENSIVE DATA EXTRACTION ARCHITECTURE)     
=========================================================================================

>>> [KỊCH BẢN 1] Bóc tách AI thành công với dữ liệu chuẩn (Happy Path)...
 -> 1. Khởi tạo Record DTO thành công: IncidentExtraction[driverId=DRV-9982, rawMessage=Xe bị hỏng lốp trên cao tốc QL1A, cần cứu hộ gấp, extractedType=VEHICLE_BREAKDOWN, severity=MEDIUM, location=Km 45, QL1A, Bình Thuận, estimatedCost=1500000.00, confidenceScore=0.92, extractedAt=2026-08-18T01:43:25.085445600Z]
 -> 2. Mapping sang JPA Entity thành công!
 -> 3. Thông tin Entity: IncidentReport{id=null, driverId='DRV-9982', incidentType=VEHICLE_BREAKDOWN, severity='MEDIUM', location='Km 45, QL1A, Bình Thuận', estimatedCost=1500000.00, aiConfidenceScore=0.92, status=PENDING_VERIFICATION, createdAt=2026-08-18T01:43:25.123893600Z}
 -> 4. Trạng thái khởi tạo mặc định: PENDING_VERIFICATION
 -> 5. Trạng thái sau khi Phê duyệt (Approve): APPROVED

>>> [KỊCH BẢN 2] AI trả về Confidence Score âm (-0.5) hoặc Chi phí âm...
 -> [THÀNH CÔNG CHẶN VỚI DEFENSIVE GUARD]: [Defensive Guard] Confidence score từ AI không hợp lệ (phải từ 0.0 đến 1.0): -0.5

>>> [KỊCH BẢN 3] AI trả về độ tin cậy quá thấp (Confidence Score = 0.45)...
 -> 1. Khởi tạo Record DTO thành công (AI raw extraction received).
 -> [THÀNH CÔNG CHẶN Ở MAPPER LAYER]: [Defensive Guard] Độ tin cậy từ AI quá thấp (0.45 < 0.60). Yêu cầu chuyển sang xử lý thủ công (Manual Review)!

>>> [KỊCH BẢN 4] AI trả về IncidentType không xác định ('UNKNOWN_AI_CATEGORY')...
 -> 1. Khởi tạo Record DTO thành công.
[Defensive Warning] Không nhận diện được IncidentType 'UNKNOWN_AI_CATEGORY' từ LLM. Tự động fallback về 'OTHER'.
 -> 2. Mapper xử lý fallback phòng thủ thành công!
 -> 3. Enum trong Entity sau fallback: OTHER

=========================================================================================
   KẾT THÚC DEMO - TOÀN BỘ CÁC LỚP RECORD VÀ ENTITY KHỞI TẠO HOÀN HẢO KHÔNG LỖI RUNTIME   
=========================================================================================
```

---

## 3. PHÂN TÍCH KẾT QUẢ THEO TỪNG KỊCH BẢN CHẠY THỰC TẾ

1. **Phân tích Kịch bản 1 (Happy Path)**:
   - Khởi tạo `IncidentExtraction` Java Record thành công với dữ liệu đầu vào chứa khoảng trắng thừa (`" DRV-9982 "`).
   - Compact Constructor trong Record chủ động trim dữ liệu sạch sẽ thành `"DRV-9982"`.
   - `IncidentMapper` tạo thành công JPA Entity `IncidentReport` với trạng thái mặc định `PENDING_VERIFICATION` và thời gian khởi tạo `createdAt` chính xác.
   - Hàm nghiệp vụ `entity.approveReport(...)` chuyển đổi trạng thái thành `APPROVED` mượt mà, bảo vệ tính đóng gói.

2. **Phân tích Kịch bản 2 (Defensive Guard trong Record DTO)**:
   - Giả lập trường hợp AI trả về dữ liệu ảo giác: `confidenceScore = -0.5`.
   - Ngay lập tức tại thời điểm `new IncidentExtraction(...)`, Compact Constructor phát hiện dữ liệu bất hợp lệ và ném `IllegalArgumentException`.
   - Dữ liệu bẩn bị chặn **100% trước khi có cơ hội chạm tới JPA Entity**, không gây ra lỗi ném exception từ Hibernate/Database.

3. **Phân tích Kịch bản 3 (Defensive Mapper Guard)**:
   - Giả lập trường hợp AI trả về tin nhắn mập mờ, `confidenceScore = 0.45` (dưới ngưỡng an toàn `0.60`).
   - Record DTO hứng dữ liệu thô thành công (quarantine zone).
   - Tầng `IncidentMapper` phát hiện độ tin cậy không đạt yêu cầu và chặn việc khởi tạo JPA Entity, ngăn chặn triệt để rủi ro đưa dữ liệu không chắc chắn vào Database.

4. **Phân tích Kịch bản 4 (Defensive Enum Fallback)**:
   - Giả lập trường hợp AI trả về loại sự cố lạ không có trong hệ thống (`"UNKNOWN_AI_CATEGORY"`).
   - Hàm `IncidentType.fromString(...)` cảnh báo warning và tự động fallback an toàn về `IncidentType.OTHER`.
   - JPA Entity được tạo thành công với loại `OTHER` mà không bị hỏng luồng hay bắn `IllegalArgumentException` làm crash ứng dụng.

---

## 4. KẾT LUẬN

Log console trên là minh chứng thực tế khẳng định kiến trúc theo **Phương án 2 (Dùng Java Record DTO + JPA Entity được đóng gói)** vận hành **ổn định, an toàn phòng thủ cao và không phát sinh bất kỳ lỗi runtime nào**.
