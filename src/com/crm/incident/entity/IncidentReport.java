package com.crm.incident.entity;

import com.crm.incident.enums.IncidentStatus;
import com.crm.incident.enums.IncidentType;
import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;

/**
 * JPA Entity biểu diễn báo cáo sự cố lưu trữ trong Database (Bảng: incident_reports).
 * Thiết kế tuân thủ tính đóng gói (Encapsulation) và các ràng buộc kỹ thuật của Hibernate/JPA:
 * 1. Constructor mặc định (no-arg) có tầm vực protected để Hibernate sử dụng Proxy / Reflection.
 * 2. ID tự động tăng bởi DB sequence (@GeneratedValue), không exposed Setter công khai cho ID.
 * 3. Bảo vệ Hằng số Trạng thái (Domain Invariants): Cập nhật thông qua Business Methods thay vì Setters bừa bãi.
 * 4. Ràng buộc nullable = false cho các cột bắt buộc.
 */
@Entity
@Table(name = "incident_reports")
public class IncidentReport {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "driver_id", nullable = false, length = 50)
    private String driverId;

    @Column(name = "raw_message", nullable = false, columnDefinition = "TEXT")
    private String rawMessage;

    @Enumerated(EnumType.STRING)
    @Column(name = "incident_type", nullable = false, length = 30)
    private IncidentType incidentType;

    @Column(name = "severity", nullable = false, length = 20)
    private String severity;

    @Column(name = "location", nullable = false, length = 255)
    private String location;

    @Column(name = "estimated_cost", precision = 12, scale = 2)
    private BigDecimal estimatedCost;

    @Column(name = "ai_confidence_score")
    private Double aiConfidenceScore;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 30)
    private IncidentStatus status;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at")
    private Instant updatedAt;

    /**
     * Constructor mặc định (no-arg) bắt buộc bởi Hibernate/JPA specification.
     * Tầm vực protected để ngăn việc tự ý khởi tạo Entity rỗng không đúng quy định nghiệp vụ.
     */
    protected IncidentReport() {
    }

    /**
     * Static Factory Method kiểm soát việc tạo Entity mới với đầy đủ invariants hợp lệ.
     */
    public static IncidentReport createFromExtractedData(
            String driverId,
            String rawMessage,
            IncidentType incidentType,
            String severity,
            String location,
            BigDecimal estimatedCost,
            Double aiConfidenceScore
    ) {
        // Enforce invariants trước khi khởi tạo Entity
        Objects.requireNonNull(driverId, "driverId không thể null khi khởi tạo IncidentReport Entity");
        Objects.requireNonNull(rawMessage, "rawMessage không thể null khi khởi tạo IncidentReport Entity");
        Objects.requireNonNull(incidentType, "incidentType không thể null khi khởi tạo IncidentReport Entity");

        IncidentReport report = new IncidentReport();
        report.driverId = driverId;
        report.rawMessage = rawMessage;
        report.incidentType = incidentType;
        report.severity = (severity != null) ? severity : "LOW";
        report.location = (location != null) ? location : "UNKNOWN";
        report.estimatedCost = estimatedCost;
        report.aiConfidenceScore = aiConfidenceScore;
        report.status = IncidentStatus.PENDING_VERIFICATION;
        report.createdAt = Instant.now();
        report.updatedAt = Instant.now();
        return report;
    }

    // Business Logic Methods đóng gói chuyển đổi trạng thái (State Transition)
    public void approveReport(String validatorNote) {
        if (this.status != IncidentStatus.PENDING_VERIFICATION) {
            throw new IllegalStateException("Chỉ có thể phê duyệt báo cáo ở trạng thái PENDING_VERIFICATION");
        }
        this.status = IncidentStatus.APPROVED;
        this.updatedAt = Instant.now();
    }

    public void rejectReport(String reason) {
        if (this.status != IncidentStatus.PENDING_VERIFICATION) {
            throw new IllegalStateException("Chỉ có thể từ chối báo cáo ở trạng thái PENDING_VERIFICATION");
        }
        this.status = IncidentStatus.REJECTED;
        this.updatedAt = Instant.now();
    }

    // Getters
    public Long getId() { return id; }
    public String getDriverId() { return driverId; }
    public String getRawMessage() { return rawMessage; }
    public IncidentType getIncidentType() { return incidentType; }
    public String getSeverity() { return severity; }
    public String getLocation() { return location; }
    public BigDecimal getEstimatedCost() { return estimatedCost; }
    public Double getAiConfidenceScore() { return aiConfidenceScore; }
    public IncidentStatus getStatus() { return status; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }

    @Override
    public String toString() {
        return "IncidentReport{" +
                "id=" + id +
                ", driverId='" + driverId + '\'' +
                ", incidentType=" + incidentType +
                ", severity='" + severity + '\'' +
                ", location='" + location + '\'' +
                ", estimatedCost=" + estimatedCost +
                ", aiConfidenceScore=" + aiConfidenceScore +
                ", status=" + status +
                ", createdAt=" + createdAt +
                '}';
    }
}
