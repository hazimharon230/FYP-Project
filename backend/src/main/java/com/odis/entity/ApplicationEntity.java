package com.odis.entity;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.persistence.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

@Entity
@Table(name = "applications")
public class ApplicationEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "applicant_id", nullable = false)
    @JsonIgnoreProperties({"password", "hibernateLazyInitializer", "handler"})
    private UserEntity applicant;

    @Column(name = "status", nullable = false, length = 50)
    private String status = "DRAFT";

    // ==========================================
    // Section A: Maklumat Pemohon
    // ==========================================
    @Column(name = "full_name")
    private String fullName;

    @Column(name = "staff_id")
    private String staffId;

    @Column(name = "department")
    private String department;

    @Column(name = "position_grade")
    private String positionGrade;

    @Column(name = "appointment_date")
    private LocalDate appointmentDate;

    @Column(name = "service_status")
    private String serviceStatus; // 'PERCUBAAN', 'TELAH_DISAHKAN'

    @Column(name = "residential_address", columnDefinition = "TEXT")
    private String residentialAddress;

    @Column(name = "mailing_address", columnDefinition = "TEXT")
    private String mailingAddress;

    @Column(name = "mobile_phone")
    private String mobilePhone;

    // ==========================================
    // Section B: Maklumat Pekerjaan Luar
    // ==========================================
    @Column(name = "job_type")
    private String jobType; // 'KOMERSIAL', 'PERTANIAN', 'PROFESSIONAL', 'SENDIRI_KELUARGA', 'LAIN_LAIN'

    @Column(name = "other_job_type_description")
    private String otherJobTypeDescription;

    @Column(name = "project_title")
    private String projectTitle;

    @Column(name = "external_work_location")
    private String externalWorkLocation;

    @Column(name = "appointed_position")
    private String appointedPosition;

    @Column(name = "equity_shares")
    private String equityShares;

    @Column(name = "start_date")
    private LocalDate startDate;

    @Column(name = "end_date")
    private LocalDate endDate;

    @Column(name = "duration")
    private String duration;

    @Column(name = "involves_absence")
    private Boolean involvesAbsence = false;

    @Column(name = "absence_days")
    private Integer absenceDays;

    @Column(name = "remuneration_amount")
    private Double remunerationAmount;

    @Column(name = "involves_university_entity")
    private Boolean involvesUniversityEntity = false;

    @Column(name = "academic_relevance_statement", columnDefinition = "TEXT")
    private String academicRelevanceStatement;

    // ==========================================
    // Section C: Perakuan Pemohon
    // ==========================================
    @Column(name = "declared_truth")
    private Boolean declaredTruth = false;

    @Column(name = "no_conflict_duty")
    private Boolean noConflictDuty = false;

    @Column(name = "valid_twelve_months")
    private Boolean validTwelveMonths = false;

    @Column(name = "university_right_to_revoke")
    private Boolean universityRightToRevoke = false;

    // ==========================================
    // Document Attachments
    // ==========================================
    @OneToMany(mappedBy = "application", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    private List<DocumentAttachmentEntity> attachments = new ArrayList<>();

    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    public ApplicationEntity() {
    }

    public ApplicationEntity(Long id, UserEntity applicant, String status, String fullName,
                             String staffId, String department, String positionGrade,
                             LocalDate appointmentDate, String serviceStatus, String residentialAddress,
                             String mailingAddress, String mobilePhone, String jobType,
                             String otherJobTypeDescription, String projectTitle,
                             String externalWorkLocation, String appointedPosition, String equityShares,
                             LocalDate startDate, LocalDate endDate, String duration,
                             Boolean involvesAbsence, Integer absenceDays, Double remunerationAmount,
                             Boolean involvesUniversityEntity, String academicRelevanceStatement,
                             Boolean declaredTruth, Boolean noConflictDuty, Boolean validTwelveMonths,
                             Boolean universityRightToRevoke, List<DocumentAttachmentEntity> attachments,
                             LocalDateTime createdAt, LocalDateTime updatedAt) {
        this.id = id;
        this.applicant = applicant;
        this.status = status;
        this.fullName = fullName;
        this.staffId = staffId;
        this.department = department;
        this.positionGrade = positionGrade;
        this.appointmentDate = appointmentDate;
        this.serviceStatus = serviceStatus;
        this.residentialAddress = residentialAddress;
        this.mailingAddress = mailingAddress;
        this.mobilePhone = mobilePhone;
        this.jobType = jobType;
        this.otherJobTypeDescription = otherJobTypeDescription;
        this.projectTitle = projectTitle;
        this.externalWorkLocation = externalWorkLocation;
        this.appointedPosition = appointedPosition;
        this.equityShares = equityShares;
        this.startDate = startDate;
        this.endDate = endDate;
        this.duration = duration;
        this.involvesAbsence = involvesAbsence;
        this.absenceDays = absenceDays;
        this.remunerationAmount = remunerationAmount;
        this.involvesUniversityEntity = involvesUniversityEntity;
        this.academicRelevanceStatement = academicRelevanceStatement;
        this.declaredTruth = declaredTruth;
        this.noConflictDuty = noConflictDuty;
        this.validTwelveMonths = validTwelveMonths;
        this.universityRightToRevoke = universityRightToRevoke;
        if (attachments != null) {
            this.attachments = attachments;
        }
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public void addAttachment(DocumentAttachmentEntity attachment) {
        if (attachment != null) {
            attachments.add(attachment);
            attachment.setApplication(this);
        }
    }

    public void removeAttachment(DocumentAttachmentEntity attachment) {
        if (attachment != null) {
            attachments.remove(attachment);
            attachment.setApplication(null);
        }
    }

    // Getters and Setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public UserEntity getApplicant() { return applicant; }
    public void setApplicant(UserEntity applicant) { this.applicant = applicant; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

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

    public List<DocumentAttachmentEntity> getAttachments() { return attachments; }
    public void setAttachments(List<DocumentAttachmentEntity> attachments) { this.attachments = attachments; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        ApplicationEntity that = (ApplicationEntity) o;
        return Objects.equals(id, that.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }
}
