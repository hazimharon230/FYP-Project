package com.odis.service;

import com.odis.dto.ApplicationRequest;
import com.odis.entity.ApplicationEntity;
import com.odis.entity.DocumentAttachmentEntity;
import com.odis.entity.UserEntity;
import com.odis.exception.ResourceNotFoundException;
import com.odis.repository.ApplicationRepository;
import com.odis.repository.DocumentAttachmentRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
public class ApplicationService {

    private static final Logger log = LoggerFactory.getLogger(ApplicationService.class);

    private final ApplicationRepository applicationRepository;
    private final DocumentAttachmentRepository attachmentRepository;

    public ApplicationService(ApplicationRepository applicationRepository,
                              DocumentAttachmentRepository attachmentRepository) {
        this.applicationRepository = applicationRepository;
        this.attachmentRepository = attachmentRepository;
    }

    /**
     * Saves or updates an application with status 'DRAFT'.
     */
    @Transactional
    public ApplicationEntity saveDraft(ApplicationRequest request, UserEntity applicant) {
        ApplicationEntity application = resolveOrCreateApplication(request.getId(), applicant);
        application.setStatus("DRAFT");
        applyRequestFields(application, request);

        // Save application
        ApplicationEntity saved = applicationRepository.save(application);

        // Attach documents if provided
        linkAttachments(saved, request.getAttachmentIds());

        log.info("Application draft saved successfully with ID: {} for user: {}", saved.getId(), applicant.getEmail());
        return saved;
    }

    /**
     * Validates Section C declarations and transitions status to 'PENDING_SCHOOL_APPROVAL'.
     */
    @Transactional
    public ApplicationEntity submitApplication(ApplicationRequest request, UserEntity applicant) {
        // Validate Section C declarations
        validateSectionCDeclarations(request);

        ApplicationEntity application = resolveOrCreateApplication(request.getId(), applicant);
        applyRequestFields(application, request);
        application.setStatus("PENDING_SCHOOL_APPROVAL");

        ApplicationEntity saved = applicationRepository.save(application);

        // Attach documents if provided
        linkAttachments(saved, request.getAttachmentIds());

        log.info("Application submitted successfully with ID: {} for user: {}, status: PENDING_SCHOOL_APPROVAL",
                saved.getId(), applicant.getEmail());
        return saved;
    }

    /**
     * Retrieves the current user's active draft or latest application.
     */
    @Transactional(readOnly = true)
    public Optional<ApplicationEntity> getMyLatest(UserEntity applicant) {
        // First check for active DRAFT
        Optional<ApplicationEntity> draft = applicationRepository
                .findTopByApplicantAndStatusOrderByUpdatedAtDesc(applicant, "DRAFT");
        if (draft.isPresent()) {
            return draft;
        }

        // Otherwise return the most recently updated application
        return applicationRepository.findTopByApplicantOrderByUpdatedAtDesc(applicant);
    }

    /**
     * Retrieves all non-draft applications submitted by the applicant, ordered by createdAt DESC.
     */
    @Transactional(readOnly = true)
    public List<ApplicationEntity> getMyApplications(UserEntity applicant) {
        return applicationRepository.findNonDraftByApplicantOrderByCreatedAtDesc(applicant);
    }

    /**
     * Retrieves application by ID ensuring user ownership or admin privileges.
     */
    @Transactional(readOnly = true)
    public ApplicationEntity getById(Long id, UserEntity user) {
        ApplicationEntity application = applicationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Application not found with id: " + id));

        // Permit owner, admin, or reviewer roles
        String roleName = user.getRole() != null ? user.getRole().name() : "";
        boolean isReviewerOrAdmin = "ADMIN".equals(roleName)
                || "SCHOOL_DEAN".equals(roleName)
                || "INTEGRITY_UNIT".equals(roleName)
                || "VC_OFFICE".equals(roleName);
        if (!application.getApplicant().getId().equals(user.getId()) && !isReviewerOrAdmin) {
            throw new IllegalArgumentException("Access denied: You do not own this application.");
        }

        return application;
    }

    private ApplicationEntity resolveOrCreateApplication(Long id, UserEntity applicant) {
        if (id != null) {
            Optional<ApplicationEntity> existingOpt = applicationRepository.findByIdAndApplicant(id, applicant);
            if (existingOpt.isPresent()) {
                ApplicationEntity existing = existingOpt.get();
                // Only reuse if it is a draft. If already submitted/approved/rejected, create a new record.
                if ("DRAFT".equalsIgnoreCase(existing.getStatus())) {
                    return existing;
                }
            }
        }
        ApplicationEntity app = new ApplicationEntity();
        app.setApplicant(applicant);
        return app;
    }

    private void validateSectionCDeclarations(ApplicationRequest request) {
        boolean truth = Boolean.TRUE.equals(request.getDeclaredTruth());
        boolean noConflict = Boolean.TRUE.equals(request.getNoConflictDuty());
        boolean validPeriod = Boolean.TRUE.equals(request.getValidTwelveMonths());
        boolean rightToRevoke = Boolean.TRUE.equals(request.getUniversityRightToRevoke());

        if (!truth || !noConflict || !validPeriod || !rightToRevoke) {
            throw new IllegalArgumentException(
                    "Semua empat (4) perakuan di Bahagian C wajib disahkan sebelum penghantaran permohonan."
            );
        }
    }

    private void applyRequestFields(ApplicationEntity app, ApplicationRequest req) {
        // Section A
        if (req.getFullName() != null) app.setFullName(req.getFullName().trim());
        if (req.getStaffId() != null) app.setStaffId(req.getStaffId().trim());
        if (req.getDepartment() != null) app.setDepartment(req.getDepartment().trim());
        if (req.getPositionGrade() != null) app.setPositionGrade(req.getPositionGrade().trim());
        if (req.getAppointmentDate() != null) app.setAppointmentDate(req.getAppointmentDate());
        if (req.getServiceStatus() != null) app.setServiceStatus(req.getServiceStatus());
        if (req.getResidentialAddress() != null) app.setResidentialAddress(req.getResidentialAddress().trim());
        if (req.getMailingAddress() != null) app.setMailingAddress(req.getMailingAddress().trim());
        if (req.getMobilePhone() != null) app.setMobilePhone(req.getMobilePhone().trim());

        // Section B
        if (req.getJobType() != null) app.setJobType(req.getJobType());
        if (req.getOtherJobTypeDescription() != null) app.setOtherJobTypeDescription(req.getOtherJobTypeDescription().trim());
        if (req.getProjectTitle() != null) app.setProjectTitle(req.getProjectTitle().trim());
        if (req.getExternalWorkLocation() != null) app.setExternalWorkLocation(req.getExternalWorkLocation().trim());
        if (req.getAppointedPosition() != null) app.setAppointedPosition(req.getAppointedPosition().trim());
        if (req.getEquityShares() != null) app.setEquityShares(req.getEquityShares().trim());
        if (req.getStartDate() != null) app.setStartDate(req.getStartDate());
        if (req.getEndDate() != null) app.setEndDate(req.getEndDate());
        if (req.getDuration() != null) app.setDuration(req.getDuration().trim());
        if (req.getInvolvesAbsence() != null) app.setInvolvesAbsence(req.getInvolvesAbsence());
        if (req.getAbsenceDays() != null) app.setAbsenceDays(req.getAbsenceDays());
        if (req.getRemunerationAmount() != null) app.setRemunerationAmount(req.getRemunerationAmount());
        if (req.getInvolvesUniversityEntity() != null) app.setInvolvesUniversityEntity(req.getInvolvesUniversityEntity());
        if (req.getAcademicRelevanceStatement() != null) app.setAcademicRelevanceStatement(req.getAcademicRelevanceStatement().trim());

        // Section C
        if (req.getDeclaredTruth() != null) app.setDeclaredTruth(req.getDeclaredTruth());
        if (req.getNoConflictDuty() != null) app.setNoConflictDuty(req.getNoConflictDuty());
        if (req.getValidTwelveMonths() != null) app.setValidTwelveMonths(req.getValidTwelveMonths());
        if (req.getUniversityRightToRevoke() != null) app.setUniversityRightToRevoke(req.getUniversityRightToRevoke());
    }

    private void linkAttachments(ApplicationEntity application, List<Long> attachmentIds) {
        if (attachmentIds != null && !attachmentIds.isEmpty()) {
            List<DocumentAttachmentEntity> attachments = attachmentRepository.findByIdIn(attachmentIds);
            for (DocumentAttachmentEntity attachment : attachments) {
                if (attachment.getApplication() == null || !attachment.getApplication().getId().equals(application.getId())) {
                    application.addAttachment(attachment);
                    attachmentRepository.save(attachment);
                }
            }
        }
    }
}
