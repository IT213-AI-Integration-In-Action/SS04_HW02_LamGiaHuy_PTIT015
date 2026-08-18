# BÁO CÁO PHÂN TÍCH SO SÁNH KIẾN TRÚC BÓC TÁCH DỮ LIỆU TỪ AI (LLM) TRONG HỆ THỐNG CRM

> **Tác giả**: Senior System Architect & Technical Lead  
> **Ngày thực hiện**: 18/08/2026  
> **Dự án**: Hệ thống CRM Bóc tách Tin nhắn Tài xế  
> **Chủ đề**: Lựa chọn giữa Bóc tách trực tiếp vào JPA Entity (Phương án 1) vs Dùng Java Record DTO trung gian (Phương án 2) dưới góc nhìn **Lập trình phòng thủ (Defensive Programming)**, **Tính đóng gói (Encapsulation)** và **Ràng buộc kỹ thuật JPA/Hibernate**.

---

## 1. TỔNG QUAN VỀ HAI PHƯƠNG ÁN KIẾN TRÚC

Trong các hệ thống tích hợp trí tuệ nhân tạo (AI/LLM) thông qua các công cụ như Spring AI (`BeanOutputConverter`) hay LangChain, đầu ra từ LLM là **không định tính (Non-deterministic)** và **không đáng tin cậy hoàn toàn (Untrusted Inbound Data)**. Đội ngũ phát triển CRM đứng trước 2 phương án thiết kế:

*   **Phương án 1 (Direct Entity Binding)**: Sử dụng trực tiếp JPA Entity `IncidentReport` làm target class cho `BeanOutputConverter`, cho phép LLM deserialize trực tiếp dữ liệu thô vào Entity và gọi `repository.save(incidentReport)`.
*   **Phương án 2 (Defensive DTO Layer - Khuyên dùng)**: Sử dụng một Java Record DTO `IncidentExtraction` để hứng dữ liệu bóc tách thô từ LLM. Sau đó đi qua tầng kiểm tra nghiệp vụ (Validation Boundary), làm sạch dữ liệu (Sanitization) và map sang JPA Entity `IncidentReport` trước khi lưu vào Database.

---

## 2. PHÂN TÍCH SO SÁNH CHI TIẾT

### 2.1. Góc nhìn Lập trình phòng thủ (Defensive Programming)

| Tiêu chí | Phương án 1: Direct JPA Entity | Phương án 2: Intermediate Record DTO |
| :--- | :--- | :--- |
| **Xử lý dữ liệu không tin cậy (Untrusted AI Output)** | **Cực kỳ rủi ro**. LLM có thể trả về lỗi ảo giác (Hallucination) như chi phí âm, confidence score > 1.0 hoặc âm, thiếu trường bắt buộc (`driverId` null). Dữ liệu bẩn này lập tức tiêm trực tiếp vào Entity. | **An toàn tuyệt đối**. DTO đóng vai trò là "vùng đệm cách ly" (Quarantine Zone). Mọi dữ liệu bẩn bị chặn và từ chối ngay tại Compact Constructor của Record hoặc tại tầng Mapper. |
| **Tính bất biến (Immutability)** | **Entity là Mutable**. Dữ liệu bóc tách thô có thể bị chỉnh sửa vô tình trong suốt chu kỳ sống của Transaction trước khi validate. | **Record là Immutable**. Các thuộc tính của Java Record là `final` và chỉ đọc (read-only), bảo đảm dữ liệu từ AI không bị thay đổi sai lệch trong quá trình validate. |
| **Tự động làm sạch dữ liệu (Sanitization & Normalization)** | Trộn lẫn logic làm sạch chuỗi (trimming, HTML escaping, casing) vào trong Entity hoặc bỏ qua, dễ dẫn đến lỗi XSS / Injection. | Tự động làm sạch dữ liệu chuỗi (trimm khoảng trắng, chuẩn hóa viết hoa/thường, escape ký tự đặc biệt) ngay trong Compact Constructor của Record. |
| **Kiểm soát ngưỡng tin cậy (Confidence Score Threshold)** | Rất khó xử lý ranh giới: Nếu AI trả về tin nhắn với độ tin cậy quá thấp (ví dụ: 0.35), Entity vẫn được khởi tạo và có nguy cơ bị auto-flush lưu xuống DB. | Mapper dễ dàng kiểm tra `confidenceScore < MIN_THRESHOLD (0.60)` để ngắt luồng, chuyển báo cáo sang trạng thái chờ xử lý thủ công (Manual Review) thay vì tạo Entity. |

---

### 2.2. Góc nhìn Tính đóng gói (Encapsulation) & Domain Invariants

*   **Bảo vệ Hằng số Trạng thái (Domain Invariants)**:
    *   *Phương án 1*: Để LLM bóc tách trực tiếp vào Entity, Entity buộc phải mở các Setter công khai (public setters) cho tất cả các field. Điều này phá vỡ tính đóng gói, cho phép mã nguồn bên ngoài tự ý sửa đổi trạng thái Entity (ví dụ: đổi trực tiếp `status` từ `PENDING` sang `RESOLVED` mà không đi qua các quy tắc nghiệp vụ).
    *   *Phương án 2*: JPA Entity đóng gói kín kẽ với constructor no-arg tầm vực `protected`, ẩn Setter và chỉ cung cấp các Business Methods kiểm soát trạng thái (như `approveReport()`, `rejectReport()`). Entity chỉ được tạo ra khi dữ liệu đã hoàn toàn hợp lệ thông qua Static Factory Method.
*   **Phân tách trách nhiệm (Decoupling AI Schema vs DB Schema)**:
    *   *Phương án 1*: Liên kết chặt chẽ (Tight Coupling) giữa cấu trúc Prompt của AI và Cấu trúc Bảng Database. Khi Prompt thay đổi hoặc LLM trả về các trường bổ sung (như `raw_text`, `ai_model_version`), ta buộc phải sửa đổi Schema của Database.
    *   *Phương án 2*: Phân tách hoàn toàn (Loose Coupling). DTO đại diện cho hợp đồng dữ liệu với AI (AI Contract Schema), trong khi Entity đại diện cho mô hình cơ sở dữ liệu (Domain DB Schema). Thay đổi từ phía LLM chỉ ảnh hưởng đến DTO và Mapper, hoàn toàn cách ly với Database.

---

### 2.3. Ràng buộc kỹ thuật của Hibernate / JPA

#### A. Constructor mặc định (No-argument Constructor)
*   ** Hibernate Specification**: JPA/Hibernate yêu cầu Entity bắt buộc phải có một Constructor mặc định (no-arg) với tầm vực `public` hoặc `protected` để Hibernate có thể tạo các đối tượng Proxy và dùng Reflection khi load dữ liệu từ DB.
*   **Xung đột với Java Record**: Java Record **KHÔNG THỂ** làm JPA Entity vì Record không hỗ trợ Constructor no-arg, tất cả các field của Record là `final` và class là `final` (không thể bị extend để làm Hibernate Lazy Proxy).
*   **Đánh giá**: Sử dụng Record làm DTO trung gian tận dụng được sức mạnh Immutability của Record, còn Entity giữ Constructor no-arg `protected` tuân thủ chuẩn JPA.

#### B. Khóa chính tự động sinh (`@Id @GeneratedValue`)
*   **Vấn đề với Phương án 1**: Khóa chính `id` của JPA Entity thường được tạo tự động bởi Database (Sequence hoặc Identity). Khi LLM bóc tách dữ liệu trực tiếp vào Entity, LLM có thể ảo giác và tạo ra một trường `"id": 102` trong JSON output. Điều này khiến Hibernate hiểu nhầm đây là thao tác `UPDATE` một bản ghi sẵn có thay vì `INSERT` bản ghi mới, dẫn đến ghi đè dữ liệu nguy hiểm!
*   **Giải pháp Phương án 2**: DTO `IncidentExtraction` hoàn toàn **không chứa trường `id`**. ID chỉ được cấp phát tự động bởi Database khi `IncidentReport` Entity được lưu.

#### C. Ràng buộc trường không được Null (`@Column(nullable = false)`)
*   **Vấn đề với Phương án 1**: Nếu LLM bỏ sót không bóc tách được một trường bắt buộc trong DB (ví dụ: `driverId` bị null), Jackson/BeanOutputConverter sẽ gán `null` vào Entity. Khi lệnh `repository.save()` được gọi, hệ thống sẽ bắn ra exception từ Database Driver (`ConstraintViolationException` / `PropertyValueException`), làm sập Transaction bất ngờ.
*   **Giải pháp Phương án 2**: Tầng Mapper kiểm tra `dto.driverId() == null` và chủ động xử lý hoặc bắn ra Business Exception rõ ràng trước khi đụng tới Hibernate.

#### D. Hiệu ứng lề từ Dirty Checking & Persistence Context (Auto-flush Side Effects)
*   **Vấn đề với Phương án 1**: Trong Spring Framework, nếu phương thức xử lý nằm trong vùng `@Transactional`, việc thao tác trực tiếp trên một JPA Entity managed context với dữ liệu chưa kiểm duyệt từ AI có thể kích hoạt tính năng **Dirty Checking** của Hibernate, tự động `FLUSH` và lưu dữ liệu bẩn xuống Database ngay khi kết thúc phương thức mà không cần gọi `save()`.
*   **Giải pháp Phương án 2**: Record DTO hoàn toàn độc lập với JPA Persistence Context, không bao giờ lo ngại rủi ro trôi dữ liệu (data leakage) do Dirty Checking.

---

## 3. BẢNG SO SÁNH TỔNG HỢP (SUMMARY COMPARISON MATRIX)

| Khía cạnh | Phương án 1: Bóc tách trực tiếp vào JPA Entity | Phương án 2: Dùng Java Record DTO trung gian |
| :--- | :--- | :--- |
| **Mô hình Lập trình** | Lập trình ngây thơ (Naïve / Direct Mapping) | **Lập trình phòng thủ (Defensive Programming)** |
| **An toàn trước AI Hallucination** | ❌ Cực kỳ kém (Dễ tiêm dữ liệu rác, số âm) | **✅ Tuyệt đối an toàn (Chặn tại Compact Constructor & Mapper)** |
| **Tính bất biến (Immutability)** | ❌ Không (Entity là Mutable) | **✅ Có (Java Record hoàn toàn Immutable)** |
| **Tính đóng gói (Encapsulation)** | ❌ Bị phá vỡ (Setter tự do) | **✅ Bảo mật cao (Static Factory Method & Business Methods)** |
| **Tương thích Hibernate Proxy** | ⚠️ Nguy cơ nếu không dùng Constructor no-arg đúng | **✅ Tuân thủ 100% (Protected no-arg constructor)** |
| **Rủi ro đè ID (`@GeneratedValue`)** | ❌ Cao (LLM có thể phán đoán nhầm ID) | **✅ 0% Rủi ro (DTO không chứa ID)** |
| **Trôi dữ liệu (Dirty Checking)** | ❌ Dễ bị Auto-flush dữ liệu bẩn | **✅ Tách biệt hoàn toàn khỏi Persistence Context** |
| **Bảo trì & Mở rộng (Maintainability)**| ❌ Khó (Sửa AI Prompt kéo theo sửa DB Schema) | **✅ Dễ dàng (Decoupled AI Contract & DB Domain)** |

---

## 4. MÔ HÌNH DÒNG CHẢY DỮ LIỆU PHÒNG THỦ (DEFENSIVE DATA FLOW)

```mermaid
sequenceDiagram
    autonumber
    actor Driver as Tài xế
    participant CRM as CRM Webhook
    participant LLM as LLM (BeanOutputConverter)
    participant DTO as Record DTO (IncidentExtraction)
    participant Mapper as Defensive Mapper & Validator
    participant Entity as JPA Entity (IncidentReport)
    participant DB as PostgreSQL Database

    Driver->>CRM: Gửi tin nhắn thô ("Xe bị hỏng lốp...")
    CRM->>LLM: Gọi LLM bóc tách thông tin
    LLM-->>DTO: Deserializes thành IncidentExtraction (Record)
    Note over DTO: Compact Constructor:<br/>1. Trim & sanitize strings<br/>2. Guard: Validates confidence score & costs
    
    alt Dữ liệu bẩn / AI Ảo giác (Score < 0, Cost < 0)
        DTO--xCRM: Throw IllegalArgumentException (Chặn ngay!)
    else Dữ liệu thô DTO hợp lệ
        CRM->>Mapper: toEntity(dto)
        Note over Mapper: Business Rules:<br/>1. Check driverId mandatory<br/>2. Check confidenceScore >= 0.60<br/>3. Fallback Enum phòng thủ
        alt Confidence Score < 0.60
            Mapper--xCRM: Reject & chuyển Manual Review
        else Kiểm tra nghiệp vụ ĐẠT
            Mapper->>Entity: IncidentReport.createFromExtractedData(...)
            Entity->>DB: repository.save(entity)
            DB-->>CRM: Lưu bản ghi thành công (ID auto-generated)
        end
    end
```

---

## 5. KẾT LUẬN & ĐỀ XUẤT KIẾN TRÚC

Từ các phân tích chuyên sâu trên, **Phương án 2 (Sử dụng Java Record DTO trung gian `IncidentExtraction` + Mapper kiểm tra nghiệp vụ -> JPA Entity `IncidentReport`) là giải pháp bắt buộc và tối ưu nhất** cho hệ thống CRM Production. 

Phương án này đảm bảo:
1. **Zero Runtime Error**: Bảo vệ ứng dụng khỏi các lỗi không mong muốn do dữ liệu bất định từ AI.
2. **Tuân thủ chuẩn SOLID**: Đáp ứng Single Responsibility Principle (SRP) khi phân định rõ trách nhiệm trao đổi dữ liệu (DTO) và lưu trữ dữ liệu (Entity).
3. **Bảo mật & Chuẩn hóa**: Ngăn chặn prompt injection, làm sạch dữ liệu bẩn và giữ sạch sẽ cơ sở dữ liệu doanh nghiệp.
