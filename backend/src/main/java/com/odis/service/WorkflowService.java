package com.odis.service;

import com.odis.dto.WorkflowDecisionRequest;
import com.odis.entity.ApplicationEntity;
import com.odis.entity.ApprovalWorkflowEntity;
import com.odis.entity.UserEntity;
import com.odis.exception.ResourceNotFoundException;
import com.odis.repository.ApplicationRepository;
import com.odis.repository.ApprovalWorkflowRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class WorkflowService {

    private static final Logger log = LoggerFactory.getLogger(WorkflowService.class);

    private static final List<String> ALL_PENDING_STATUSES = List.of(
            "PENDING_SCHOOL_APPROVAL",
            "PENDING_INTEGRITY_UNIT",
            "PENDING_VC_OFFICE"
    );

    private static final List<String> DEAN_HISTORY_STATUSES = List.of(
            "PENDING_INTEGRITY_UNIT",
            "PENDING_VC_OFFICE",
            "APPROVED",
            "REJECTED"
    );

    private static final List<String> INTEGRITY_HISTORY_STATUSES = List.of(
            "PENDING_VC_OFFICE",
            "APPROVED",
            "REJECTED"
    );

    private static final List<String> VC_HISTORY_STATUSES = List.of(
            "APPROVED",
            "REJECTED"
    );

    private final ApplicationRepository applicationRepository;
    private final ApprovalWorkflowRepository workflowRepository;

    public WorkflowService(ApplicationRepository applicationRepository,
                           ApprovalWorkflowRepository workflowRepository) {
        this.applicationRepository = applicationRepository;
        this.workflowRepository = workflowRepository;
    }

    @Transactional(readOnly = true)
    public List<ApplicationEntity> getPendingApplications(String role) {
        if (role == null || role.isBlank()) {
            return List.of();
        }
        return switch (role.trim().toUpperCase()) {
            case "SCHOOL_DEAN" -> applicationRepository.findByStatusOrderByCreatedAtDesc("PENDING_SCHOOL_APPROVAL");
            case "INTEGRITY_UNIT" -> applicationRepository.findByStatusOrderByCreatedAtDesc("PENDING_INTEGRITY_UNIT");
            case "VC_OFFICE" -> applicationRepository.findByStatusOrderByCreatedAtDesc("PENDING_VC_OFFICE");
            case "ADMIN" -> applicationRepository.findByStatusInOrderByCreatedAtDesc(ALL_PENDING_STATUSES);
            default -> List.of();
        };
    }

    @Transactional(readOnly = true)
    public List<ApplicationEntity> getHistoryApplications(String role) {
        if (role == null || role.isBlank()) {
            return applicationRepository.findByStatusInOrderByUpdatedAtDesc(DEAN_HISTORY_STATUSES);
        }
        return switch (role.trim().toUpperCase()) {
            case "SCHOOL_DEAN" -> applicationRepository.findByStatusInOrderByUpdatedAtDesc(DEAN_HISTORY_STATUSES);
            case "INTEGRITY_UNIT" -> applicationRepository.findByStatusInOrderByUpdatedAtDesc(INTEGRITY_HISTORY_STATUSES);
            case "VC_OFFICE" -> applicationRepository.findByStatusInOrderByUpdatedAtDesc(VC_HISTORY_STATUSES);
            case "ADMIN" -> applicationRepository.findByStatusInOrderByUpdatedAtDesc(DEAN_HISTORY_STATUSES);
            default -> applicationRepository.findByStatusInOrderByUpdatedAtDesc(VC_HISTORY_STATUSES);
        };
    }

    @Transactional(readOnly = true)
    public List<ApprovalWorkflowEntity> getLogsForApplication(Long applicationId) {
        return workflowRepository.findByApplicationIdOrderByDecidedAtAsc(applicationId);
    }

    @Transactional
    public ApplicationEntity processDecision(WorkflowDecisionRequest request, UserEntity authenticatedUser) {
        if (request == null || request.getApplicationId() == null) {
            throw new IllegalArgumentException("Application ID is required.");
        }
        if (request.getAction() == null || request.getAction().isBlank()) {
            throw new IllegalArgumentException("Workflow action is required.");
        }

        ApplicationEntity application = applicationRepository.findById(request.getApplicationId())
                .orElseThrow(() -> new ResourceNotFoundException("Application not found with id: " + request.getApplicationId()));

        String action = request.getAction().trim().toUpperCase();
        String currentStatus = application.getStatus();
        String nextStatus = resolveNextStatus(currentStatus, action);

        application.setStatus(nextStatus);
        ApplicationEntity updatedApplication = applicationRepository.save(application);

        String reviewerName = firstNonBlank(request.getReviewerName(),
                authenticatedUser != null ? authenticatedUser.getFullName() : null);
        String reviewerEmail = firstNonBlank(request.getReviewerEmail(),
                authenticatedUser != null ? authenticatedUser.getEmail() : null);
        String reviewerRole = firstNonBlank(request.getReviewerRole(),
                authenticatedUser != null && authenticatedUser.getRole() != null ? authenticatedUser.getRole().name() : null);

        ApprovalWorkflowEntity logEntry = ApprovalWorkflowEntity.builder()
                .applicationId(updatedApplication.getId())
                .reviewerName(reviewerName)
                .reviewerEmail(reviewerEmail)
                .reviewerRole(reviewerRole != null ? reviewerRole.toUpperCase() : null)
                .action(action)
                .remarks(request.getRemarks() != null ? request.getRemarks().trim() : "")
                .decidedAt(LocalDateTime.now())
                .build();

        workflowRepository.save(logEntry);
        log.info("Workflow decision '{}' processed for application ID {} ({} -> {}) by {} ({})",
                action, updatedApplication.getId(), currentStatus, nextStatus, reviewerEmail, reviewerRole);

        return updatedApplication;
    }

    private String resolveNextStatus(String currentStatus, String action) {
        if ("REJECT".equals(action)) {
            return "REJECTED";
        }
        if ("APPROVE".equals(action)) {
            if ("PENDING_SCHOOL_APPROVAL".equals(currentStatus)) {
                return "PENDING_INTEGRITY_UNIT";
            }
            if ("PENDING_INTEGRITY_UNIT".equals(currentStatus)) {
                return "PENDING_VC_OFFICE";
            }
            if ("PENDING_VC_OFFICE".equals(currentStatus)) {
                return "APPROVED";
            }
            throw new IllegalArgumentException("Application with status " + currentStatus + " cannot be approved at this stage.");
        }
        throw new IllegalArgumentException("Invalid workflow action: " + action);
    }

    private String firstNonBlank(String primary, String fallback) {
        if (primary != null && !primary.isBlank()) {
            return primary.trim();
        }
        return fallback;
    }
}
