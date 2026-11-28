package com.odis.controller;

import com.odis.dto.WorkflowDecisionRequest;
import com.odis.entity.ApplicationEntity;
import com.odis.entity.ApprovalWorkflowEntity;
import com.odis.entity.UserEntity;
import com.odis.enums.RoleEnum;
import com.odis.repository.UserRepository;
import com.odis.security.CustomUserDetails;
import com.odis.service.AiSummarizationService;
import com.odis.service.WorkflowService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class WorkflowControllerTest {

    @Mock
    private WorkflowService workflowService;

    @Mock
    private UserRepository userRepository;

    @Mock
    private AiSummarizationService aiSummarizationService;

    @InjectMocks
    private WorkflowController workflowController;

    private UserEntity deanUser;
    private Authentication deanAuth;
    private ApplicationEntity sampleApp;

    @BeforeEach
    void setUp() {
        deanUser = UserEntity.builder()
                .id(10L)
                .fullName("Prof. Ts. Dr. Osman Ghazali")
                .email("dean@uum.edu.my")
                .password("encoded")
                .role(RoleEnum.SCHOOL_DEAN)
                .build();
        CustomUserDetails details = new CustomUserDetails(deanUser);
        deanAuth = new UsernamePasswordAuthenticationToken(details, null, details.getAuthorities());

        sampleApp = new ApplicationEntity();
        sampleApp.setId(3L);
        sampleApp.setStatus("PENDING_SCHOOL_APPROVAL");
        sampleApp.setProjectTitle("AI Governance Consultancy");
    }

    @Test
    void testGetPending_UsesAuthenticatedUserRoleWhenParamOmitted() {
        when(workflowService.getPendingApplications("SCHOOL_DEAN")).thenReturn(List.of(sampleApp));

        ResponseEntity<List<ApplicationEntity>> response = workflowController.getPending(null, deanAuth);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals(1, response.getBody().size());
        verify(workflowService).getPendingApplications("SCHOOL_DEAN");
    }

    @Test
    void testGetHistory_UsesQueryParamRoleWhenProvided() {
        when(workflowService.getHistoryApplications("INTEGRITY_UNIT")).thenReturn(List.of(sampleApp));

        ResponseEntity<List<ApplicationEntity>> response = workflowController.getHistory("INTEGRITY_UNIT", deanAuth);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals(1, response.getBody().size());
        verify(workflowService).getHistoryApplications("INTEGRITY_UNIT");
    }

    @Test
    void testGetLogs() {
        ApprovalWorkflowEntity logItem = ApprovalWorkflowEntity.builder()
                .id(1L)
                .applicationId(3L)
                .reviewerName("Prof. Ts. Dr. Osman Ghazali")
                .reviewerRole("SCHOOL_DEAN")
                .action("APPROVE")
                .remarks("Disokong")
                .decidedAt(LocalDateTime.now())
                .build();
        when(workflowService.getLogsForApplication(3L)).thenReturn(List.of(logItem));

        ResponseEntity<List<ApprovalWorkflowEntity>> response = workflowController.getLogs(3L);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals(1, response.getBody().size());
        assertEquals("Disokong", response.getBody().get(0).getRemarks());
    }

    @Test
    void testMakeDecision() {
        WorkflowDecisionRequest request = new WorkflowDecisionRequest(
                3L, "APPROVE", "Disokong", "SCHOOL_DEAN",
                "Prof. Ts. Dr. Osman Ghazali", "dean@uum.edu.my");
        sampleApp.setStatus("PENDING_INTEGRITY_UNIT");
        when(workflowService.processDecision(request, deanUser)).thenReturn(sampleApp);

        ResponseEntity<ApplicationEntity> response = workflowController.makeDecision(request, deanAuth);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals("PENDING_INTEGRITY_UNIT", response.getBody().getStatus());
        verify(workflowService).processDecision(request, deanUser);
        verify(aiSummarizationService).summarizeApplicationDocuments(3L);
    }

    @Test
    void testTriggerSummarization() {
        ResponseEntity<Map<String, Object>> response = workflowController.triggerSummarization(3L);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals(3L, response.getBody().get("applicationId"));
        verify(aiSummarizationService).summarizeApplicationDocuments(3L);
    }
}
