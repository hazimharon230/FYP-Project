package com.odis.entity;

import jakarta.persistence.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;
import java.util.Objects;

@Entity
@Table(name = "approval_workflows")
public class ApprovalWorkflowEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "application_id", nullable = false)
    private Long applicationId;

    @Column(name = "reviewer_name")
    private String reviewerName;

    @Column(name = "reviewer_email")
    private String reviewerEmail;

    @Column(name = "reviewer_role", length = 50)
    private String reviewerRole; // 'SCHOOL_DEAN', 'INTEGRITY_UNIT', 'VC_OFFICE'

    @Column(name = "action", nullable = false, length = 30)
    private String action; // 'APPROVE', 'REJECT'

    @Column(name = "remarks", columnDefinition = "TEXT")
    private String remarks;

    @CreationTimestamp
    @Column(name = "decided_at", updatable = false)
    private LocalDateTime decidedAt;

    public ApprovalWorkflowEntity() {
    }

    public ApprovalWorkflowEntity(Long id, Long applicationId, String reviewerName, String reviewerEmail,
                                  String reviewerRole, String action, String remarks, LocalDateTime decidedAt) {
        this.id = id;
        this.applicationId = applicationId;
        this.reviewerName = reviewerName;
        this.reviewerEmail = reviewerEmail;
        this.reviewerRole = reviewerRole;
        this.action = action;
        this.remarks = remarks;
        this.decidedAt = decidedAt;
    }

    @PrePersist
    protected void onCreate() {
        if (this.decidedAt == null) {
            this.decidedAt = LocalDateTime.now();
        }
    }

    public static Builder builder() {
        return new Builder();
    }

    public static class Builder {
        private Long id;
        private Long applicationId;
        private String reviewerName;
        private String reviewerEmail;
        private String reviewerRole;
        private String action;
        private String remarks;
        private LocalDateTime decidedAt;

        public Builder id(Long id) { this.id = id; return this; }
        public Builder applicationId(Long applicationId) { this.applicationId = applicationId; return this; }
        public Builder reviewerName(String reviewerName) { this.reviewerName = reviewerName; return this; }
        public Builder reviewerEmail(String reviewerEmail) { this.reviewerEmail = reviewerEmail; return this; }
        public Builder reviewerRole(String reviewerRole) { this.reviewerRole = reviewerRole; return this; }
        public Builder action(String action) { this.action = action; return this; }
        public Builder remarks(String remarks) { this.remarks = remarks; return this; }
        public Builder decidedAt(LocalDateTime decidedAt) { this.decidedAt = decidedAt; return this; }

        public ApprovalWorkflowEntity build() {
            return new ApprovalWorkflowEntity(id, applicationId, reviewerName, reviewerEmail, reviewerRole, action, remarks, decidedAt);
        }
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getApplicationId() { return applicationId; }
    public void setApplicationId(Long applicationId) { this.applicationId = applicationId; }

    public String getReviewerName() { return reviewerName; }
    public void setReviewerName(String reviewerName) { this.reviewerName = reviewerName; }

    public String getReviewerEmail() { return reviewerEmail; }
    public void setReviewerEmail(String reviewerEmail) { this.reviewerEmail = reviewerEmail; }

    public String getReviewerRole() { return reviewerRole; }
    public void setReviewerRole(String reviewerRole) { this.reviewerRole = reviewerRole; }

    public String getAction() { return action; }
    public void setAction(String action) { this.action = action; }

    public String getRemarks() { return remarks; }
    public void setRemarks(String remarks) { this.remarks = remarks; }

    public LocalDateTime getDecidedAt() { return decidedAt; }
    public void setDecidedAt(LocalDateTime decidedAt) { this.decidedAt = decidedAt; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        ApprovalWorkflowEntity that = (ApprovalWorkflowEntity) o;
        return Objects.equals(id, that.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }
}
