package com.odis.controller;

import com.odis.dto.WorkflowDecisionRequest;
import com.odis.entity.ApplicationEntity;
import com.odis.entity.ApprovalWorkflowEntity;
import com.odis.entity.UserEntity;
import com.odis.repository.UserRepository;
import com.odis.security.CustomUserDetails;
import com.odis.service.WorkflowService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/workflow")
@CrossOrigin(origins = "http://localhost:4200", allowCredentials = "true")
public class WorkflowController {

    private final WorkflowService workflowService;
    private final UserRepository userRepository;

    public WorkflowController(WorkflowService workflowService, UserRepository userRepository) {
        this.workflowService = workflowService;
        this.userRepository = userRepository;
    }

    @GetMapping("/pending")
    public ResponseEntity<List<ApplicationEntity>> getPending(
            @RequestParam(value = "role", required = false) String role,
            Authentication authentication) {
        String effectiveRole = resolveRole(role, authentication);
        return ResponseEntity.ok(workflowService.getPendingApplications(effectiveRole));
    }

    @GetMapping("/history")
    public ResponseEntity<List<ApplicationEntity>> getHistory(
            @RequestParam(value = "role", required = false) String role,
            Authentication authentication) {
        String effectiveRole = resolveRole(role, authentication);
        return ResponseEntity.ok(workflowService.getHistoryApplications(effectiveRole));
    }

    @GetMapping("/logs/{applicationId}")
    public ResponseEntity<List<ApprovalWorkflowEntity>> getLogs(
            @PathVariable("applicationId") Long applicationId) {
        return ResponseEntity.ok(workflowService.getLogsForApplication(applicationId));
    }

    @PostMapping("/decision")
    public ResponseEntity<ApplicationEntity> makeDecision(
            @RequestBody WorkflowDecisionRequest request,
            Authentication authentication) {
        UserEntity authenticatedUser = resolveAuthenticatedUser(authentication);
        ApplicationEntity updated = workflowService.processDecision(request, authenticatedUser);
        return ResponseEntity.ok(updated);
    }

    private String resolveRole(String roleParam, Authentication authentication) {
        if (roleParam != null && !roleParam.isBlank()) {
            return roleParam.trim().toUpperCase();
        }
        UserEntity user = resolveAuthenticatedUser(authentication);
        if (user != null && user.getRole() != null) {
            return user.getRole().name();
        }
        return "";
    }

    private UserEntity resolveAuthenticatedUser(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) {
            return null;
        }
        Object principal = authentication.getPrincipal();
        if (principal instanceof CustomUserDetails customUserDetails) {
            return customUserDetails.getUser();
        }
        String email = authentication.getName();
        if (email != null && !email.isBlank()) {
            return userRepository.findByEmail(email).orElse(null);
        }
        return null;
    }
}
