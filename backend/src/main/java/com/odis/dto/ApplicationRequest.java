package com.odis.dto;

import java.time.LocalDate;
import java.util.List;

public class ApplicationRequest {

    private Long id;

    // Section A
    private String fullName;
    private String staffId;
    private String department;
    private String positionGrade;
    private LocalDate appointmentDate;
    private String serviceStatus;
    private String residentialAddress;
    private String mailingAddress;
    private String mobilePhone;

    // Section B
    private String jobType;
    private String otherJobTypeDescription;
    private String projectTitle;
    private String externalWorkLocation;
    private String appointedPosition;
    private String equityShares;
    private LocalDate startDate;
    private LocalDate endDate;
    private String duration;
    private Boolean involvesAbsence;
    private Integer absenceDays;
    private Double remunerationAmount;
    private Boolean involvesUniversityEntity;
    private String academicRelevanceStatement;

    // Section C
    private Boolean declaredTruth;
    private Boolean noConflictDuty;
    private Boolean validTwelveMonths;
    private Boolean universityRightToRevoke;

    // Attachments
    private List<Long> attachmentIds;

    public ApplicationRequest() {
    }

    // Getters and Setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }

    public String getStaffId() { return staffId; }
    public void setStaffId(String staffId) { this.staffId = staffId; }

    public String getDepartment() { return department; }
    public void setDepartment(String department) { this.department = department; }

    public String getPositionGrade() { return positionGrade; }
    public void setPositionGrade(String positionGrade) { this.positionGrade = positionGrade; }

    public LocalDate getAppointmentDate() { return appointmentDate; }
    public void setAppointmentDate(LocalDate appointmentDate) { this.appointmentDate = appointmentDate; }

    public String getServiceStatus() { return serviceStatus; }
    public void setServiceStatus(String serviceStatus) { this.serviceStatus = serviceStatus; }

    public String getResidentialAddress() { return residentialAddress; }
    public void setResidentialAddress(String residentialAddress) { this.residentialAddress = residentialAddress; }

    public String getMailingAddress() { return mailingAddress; }
    public void setMailingAddress(String mailingAddress) { this.mailingAddress = mailingAddress; }

    public String getMobilePhone() { return mobilePhone; }
    public void setMobilePhone(String mobilePhone) { this.mobilePhone = mobilePhone; }

    public String getJobType() { return jobType; }
    public void setJobType(String jobType) { this.jobType = jobType; }

    public String getOtherJobTypeDescription() { return otherJobTypeDescription; }
    public void setOtherJobTypeDescription(String otherJobTypeDescription) { this.otherJobTypeDescription = otherJobTypeDescription; }

    public String getProjectTitle() { return projectTitle; }
    public void setProjectTitle(String projectTitle) { this.projectTitle = projectTitle; }

    public String getExternalWorkLocation() { return externalWorkLocation; }
    public void setExternalWorkLocation(String externalWorkLocation) { this.externalWorkLocation = externalWorkLocation; }

    public String getAppointedPosition() { return appointedPosition; }
    public void setAppointedPosition(String appointedPosition) { this.appointedPosition = appointedPosition; }

    public String getEquityShares() { return equityShares; }
    public void setEquityShares(String equityShares) { this.equityShares = equityShares; }

    public LocalDate getStartDate() { return startDate; }
    public void setStartDate(LocalDate startDate) { this.startDate = startDate; }

    public LocalDate getEndDate() { return endDate; }
    public void setEndDate(LocalDate endDate) { this.endDate = endDate; }

    public String getDuration() { return duration; }
    public void setDuration(String duration) { this.duration = duration; }

    public Boolean getInvolvesAbsence() { return involvesAbsence; }
    public void setInvolvesAbsence(Boolean involvesAbsence) { this.involvesAbsence = involvesAbsence; }

    public Integer getAbsenceDays() { return absenceDays; }
    public void setAbsenceDays(Integer absenceDays) { this.absenceDays = absenceDays; }

    public Double getRemunerationAmount() { return remunerationAmount; }
    public void setRemunerationAmount(Double remunerationAmount) { this.remunerationAmount = remunerationAmount; }

    public Boolean getInvolvesUniversityEntity() { return involvesUniversityEntity; }
    public void setInvolvesUniversityEntity(Boolean involvesUniversityEntity) { this.involvesUniversityEntity = involvesUniversityEntity; }

    public String getAcademicRelevanceStatement() { return academicRelevanceStatement; }
    public void setAcademicRelevanceStatement(String academicRelevanceStatement) { this.academicRelevanceStatement = academicRelevanceStatement; }

    public Boolean getDeclaredTruth() { return declaredTruth; }
    public void setDeclaredTruth(Boolean declaredTruth) { this.declaredTruth = declaredTruth; }

    public Boolean getNoConflictDuty() { return noConflictDuty; }
    public void setNoConflictDuty(Boolean noConflictDuty) { this.noConflictDuty = noConflictDuty; }

    public Boolean getValidTwelveMonths() { return validTwelveMonths; }
    public void setValidTwelveMonths(Boolean validTwelveMonths) { this.validTwelveMonths = validTwelveMonths; }

    public Boolean getUniversityRightToRevoke() { return universityRightToRevoke; }
    public void setUniversityRightToRevoke(Boolean universityRightToRevoke) { this.universityRightToRevoke = universityRightToRevoke; }

    public List<Long> getAttachmentIds() { return attachmentIds; }
    public void setAttachmentIds(List<Long> attachmentIds) { this.attachmentIds = attachmentIds; }
}
