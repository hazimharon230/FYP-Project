package com.odis.dto;

public class WorkflowDecisionRequest {

    private Long applicationId;
    private String action; // 'APPROVE' or 'REJECT'
    private String remarks;
    private String reviewerRole;
    private String reviewerName;
    private String reviewerEmail;

    public WorkflowDecisionRequest() {
    }

    public WorkflowDecisionRequest(Long applicationId, String action, String remarks,
                                   String reviewerRole, String reviewerName, String reviewerEmail) {
        this.applicationId = applicationId;
        this.action = action;
        this.remarks = remarks;
        this.reviewerRole = reviewerRole;
        this.reviewerName = reviewerName;
        this.reviewerEmail = reviewerEmail;
    }

    public Long getApplicationId() { return applicationId; }
    public void setApplicationId(Long applicationId) { this.applicationId = applicationId; }

    public String getAction() { return action; }
    public void setAction(String action) { this.action = action; }

    public String getRemarks() { return remarks; }
    public void setRemarks(String remarks) { this.remarks = remarks; }

    public String getReviewerRole() { return reviewerRole; }
    public void setReviewerRole(String reviewerRole) { this.reviewerRole = reviewerRole; }

    public String getReviewerName() { return reviewerName; }
    public void setReviewerName(String reviewerName) { this.reviewerName = reviewerName; }

    public String getReviewerEmail() { return reviewerEmail; }
    public void setReviewerEmail(String reviewerEmail) { this.reviewerEmail = reviewerEmail; }
}
