package com.civicpulse.ai.entity;

import com.civicpulse.ai.enums.AiPredictionStatus;
import com.civicpulse.ai.enums.AiReviewStatus;
import com.civicpulse.common.entity.BaseEntity;
import com.civicpulse.complaint.entity.Complaint;
import com.civicpulse.complaint.enums.Category;
import com.civicpulse.complaint.enums.Priority;
import com.civicpulse.department.entity.Department;
import com.civicpulse.user.entity.User;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/** Advisory AI output. Kept separate from the complaint's authoritative fields so admins can review and correct it. */
@Entity
@Table(name = "ai_predictions")
public class AiPrediction extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "complaint_id", nullable = false)
    private Complaint complaint;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 20)
    private AiPredictionStatus status;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(name = "predicted_category", length = 30)
    private Category predictedCategory;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(name = "predicted_priority", length = 20)
    private Priority predictedPriority;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "recommended_department_id")
    private Department recommendedDepartment;

    @Column(precision = 5, scale = 4)
    private BigDecimal confidence;

    @Column(name = "model_version", length = 100)
    private String modelVersion;

    @Column(name = "failure_reason", length = 500)
    private String failureReason;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(name = "review_status", nullable = false, length = 20)
    private AiReviewStatus reviewStatus = AiReviewStatus.PENDING;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(name = "corrected_category", length = 30)
    private Category correctedCategory;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(name = "corrected_priority", length = 20)
    private Priority correctedPriority;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "corrected_department_id")
    private Department correctedDepartment;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "reviewed_by_id")
    private User reviewedBy;

    @Column(name = "reviewed_at")
    private Instant reviewedAt;

    @Column(name = "review_notes", length = 1000)
    private String reviewNotes;

    public Long getId() { return id; }
    public Complaint getComplaint() { return complaint; }
    public void setComplaint(Complaint complaint) { this.complaint = complaint; }
    public AiPredictionStatus getStatus() { return status; }
    public void setStatus(AiPredictionStatus status) { this.status = status; }
    public Category getPredictedCategory() { return predictedCategory; }
    public void setPredictedCategory(Category predictedCategory) { this.predictedCategory = predictedCategory; }
    public Priority getPredictedPriority() { return predictedPriority; }
    public void setPredictedPriority(Priority predictedPriority) { this.predictedPriority = predictedPriority; }
    public Department getRecommendedDepartment() { return recommendedDepartment; }
    public void setRecommendedDepartment(Department d) { this.recommendedDepartment = d; }
    public BigDecimal getConfidence() { return confidence; }
    public void setConfidence(BigDecimal confidence) { this.confidence = confidence; }
    public String getModelVersion() { return modelVersion; }
    public void setModelVersion(String modelVersion) { this.modelVersion = modelVersion; }
    public String getFailureReason() { return failureReason; }
    public void setFailureReason(String failureReason) { this.failureReason = failureReason; }
    public AiReviewStatus getReviewStatus() { return reviewStatus; }
    public void setReviewStatus(AiReviewStatus reviewStatus) { this.reviewStatus = reviewStatus; }
    public Category getCorrectedCategory() { return correctedCategory; }
    public void setCorrectedCategory(Category c) { this.correctedCategory = c; }
    public Priority getCorrectedPriority() { return correctedPriority; }
    public void setCorrectedPriority(Priority p) { this.correctedPriority = p; }
    public Department getCorrectedDepartment() { return correctedDepartment; }
    public void setCorrectedDepartment(Department d) { this.correctedDepartment = d; }
    public User getReviewedBy() { return reviewedBy; }
    public void setReviewedBy(User reviewedBy) { this.reviewedBy = reviewedBy; }
    public Instant getReviewedAt() { return reviewedAt; }
    public void setReviewedAt(Instant reviewedAt) { this.reviewedAt = reviewedAt; }
    public String getReviewNotes() { return reviewNotes; }
    public void setReviewNotes(String reviewNotes) { this.reviewNotes = reviewNotes; }
}
