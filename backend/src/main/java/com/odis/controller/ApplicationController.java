package com.odis.controller;

import com.odis.dto.ApplicationRequest;
import com.odis.entity.ApplicationEntity;
import com.odis.entity.UserEntity;
import com.odis.exception.ResourceNotFoundException;
import com.odis.repository.UserRepository;
import com.odis.service.ApplicationService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Optional;

@RestController
@RequestMapping("/api/applications")
public class ApplicationController {

    private static final Logger log = LoggerFactory.getLogger(ApplicationController.class);

    private final ApplicationService applicationService;
    private final UserRepository userRepository;

    public ApplicationController(ApplicationService applicationService,
                                 UserRepository userRepository) {
        this.applicationService = applicationService;
        this.userRepository = userRepository;
    }

    /**
     * Saves or updates application with status 'DRAFT'.
     */
    @PostMapping("/draft")
    public ResponseEntity<ApplicationEntity> saveDraft(
            @RequestBody ApplicationRequest request,
            Authentication authentication) {
        UserEntity currentUser = getCurrentUser(authentication);
        ApplicationEntity saved = applicationService.saveDraft(request, currentUser);
        return ResponseEntity.ok(saved);
    }

    /**
     * Validates that Section C declarations are all true and sets status to 'PENDING_SCHOOL_APPROVAL'.
     */
    @PostMapping("/submit")
    public ResponseEntity<ApplicationEntity> submitApplication(
            @RequestBody ApplicationRequest request,
            Authentication authentication) {
        UserEntity currentUser = getCurrentUser(authentication);
        ApplicationEntity submitted = applicationService.submitApplication(request, currentUser);
        return new ResponseEntity<>(submitted, HttpStatus.CREATED);
    }

    /**
     * Fetches current logged-in user's active draft or latest application.
     */
    @GetMapping("/my-latest")
    public ResponseEntity<ApplicationEntity> getMyLatest(Authentication authentication) {
        UserEntity currentUser = getCurrentUser(authentication);
        Optional<ApplicationEntity> latest = applicationService.getMyLatest(currentUser);
        return latest.map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.noContent().build());
    }

    /**
     * Fetches all applications for current logged-in user ordered by createdAt DESC.
     */
    @GetMapping("/my-applications")
    public ResponseEntity<List<ApplicationEntity>> getMyApplications(Authentication authentication) {
        UserEntity currentUser = getCurrentUser(authentication);
        List<ApplicationEntity> list = applicationService.getMyApplications(currentUser);
        return ResponseEntity.ok(list);
    }

    /**
     * Retrieves application by ID for viewing.
     */
    @GetMapping("/{id}")
    public ResponseEntity<ApplicationEntity> getById(
            @PathVariable("id") Long id,
            Authentication authentication) {
        UserEntity currentUser = getCurrentUser(authentication);
        ApplicationEntity application = applicationService.getById(id, currentUser);
        return ResponseEntity.ok(application);
    }

    private UserEntity getCurrentUser(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) {
            throw new IllegalArgumentException("User session is not authenticated.");
        }
        String email = authentication.getName();
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("Logged-in user not found with email: " + email));
    }
}
