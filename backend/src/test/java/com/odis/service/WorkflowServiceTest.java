package com.odis.service;

import com.odis.dto.WorkflowDecisionRequest;
import com.odis.entity.ApplicationEntity;
import com.odis.entity.ApprovalWorkflowEntity;
import com.odis.entity.UserEntity;
import com.odis.enums.RoleEnum;
import com.odis.exception.ResourceNotFoundException;
import com.odis.repository.ApplicationRepository;
import com.odis.repository.ApprovalWorkflowRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class WorkflowServiceTest {

    @Mock
    private ApplicationRepository applicationRepository;

    @Mock
    private ApprovalWorkflowRepository workflowRepository;

    @InjectMocks
    private WorkflowService workflowService;

    private ApplicationEntity application;
    private UserEntity deanUser;

    @BeforeEach
    void setUp() {
        application = new ApplicationEntity();
        application.setId(3L);
        application.setStatus("PENDING_SCHOOL_APPROVAL");
        application.setProjectTitle("AI Governance Consultancy");

        deanUser = UserEntity.builder()
                .id(10L)
                .fullName("Prof. Ts. Dr. Osman Ghazali")
                .email("dean@uum.edu.my")
                .role(RoleEnum.SCHOOL_DEAN)
                .build();
    }

    @Test
    void testGetPendingApplications_RoutesByReviewerRole() {
        when(applicationRepository.findByStatusOrderByCreatedAtDesc("PENDING_SCHOOL_APPROVAL"))
                .thenReturn(List.of(application));

        List<ApplicationEntity> deanQueue = workflowService.getPendingApplications("SCHOOL_DEAN");
        assertEquals(1, deanQueue.size());
        verify(applicationRepository).findByStatusOrderByCreatedAtDesc("PENDING_SCHOOL_APPROVAL");

        workflowService.getPendingApplications("INTEGRITY_UNIT");
        verify(applicationRepository).findByStatusOrderByCreatedAtDesc("PENDING_INTEGRITY_UNIT");

        workflowService.getPendingApplications("VC_OFFICE");
        verify(applicationRepository).findByStatusOrderByCreatedAtDesc("PENDING_VC_OFFICE");

        workflowService.getPendingApplications("ADMIN");
        verify(applicationRepository).findByStatusInOrderByCreatedAtDesc(
                List.of("PENDING_SCHOOL_APPROVAL", "PENDING_INTEGRITY_UNIT", "PENDING_VC_OFFICE")
        );
    }

    @Test
    void testProcessDecision_HierarchicalApproveTransitions() {
        when(applicationRepository.findById(3L)).thenReturn(Optional.of(application));
        when(applicationRepository.save(any(ApplicationEntity.class))).thenAnswer(inv -> inv.getArgument(0));
        when(workflowRepository.save(any(ApprovalWorkflowEntity.class))).thenAnswer(inv -> inv.getArgument(0));

        // 1. SCHOOL_DEAN APPROVE -> PENDING_INTEGRITY_UNIT
        WorkflowDecisionRequest deanReq = new WorkflowDecisionRequest(
                3L, "APPROVE", "Disokong di peringkat Pusat Pengajian.",
                "SCHOOL_DEAN", "Prof. Ts. Dr. Osman Ghazali", "dean@uum.edu.my"
        );
        ApplicationEntity afterDean = workflowService.processDecision(deanReq, deanUser);
        assertEquals("PENDING_INTEGRITY_UNIT", afterDean.getStatus());

        // 2. INTEGRITY_UNIT APPROVE -> PENDING_VC_OFFICE
        WorkflowDecisionRequest integrityReq = new WorkflowDecisionRequest(
                3L, "APPROVE", "Patuh tatakelakuan UUM.",
                "INTEGRITY_UNIT", "Roslee Bin Mardan", "integrity@uum.edu.my"
        );
        ApplicationEntity afterIntegrity = workflowService.processDecision(integrityReq, null);
        assertEquals("PENDING_VC_OFFICE", afterIntegrity.getStatus());

        // 3. VC_OFFICE APPROVE -> APPROVED
        WorkflowDecisionRequest vcReq = new WorkflowDecisionRequest(
                3L, "APPROVE", "Diluluskan oleh Pejabat Naib Canselor.",
                "VC_OFFICE", "Prof. Dr. Ahmad Martadha Mohamed", "vc@uum.edu.my"
        );
        ApplicationEntity afterVc = workflowService.processDecision(vcReq, null);
        assertEquals("APPROVED", afterVc.getStatus());

        ArgumentCaptor<ApprovalWorkflowEntity> logCaptor = ArgumentCaptor.forClass(ApprovalWorkflowEntity.class);
        verify(workflowRepository, times(3)).save(logCaptor.capture());
        List<ApprovalWorkflowEntity> logs = logCaptor.getAllValues();
        assertEquals("SCHOOL_DEAN", logs.get(0).getReviewerRole());
        assertEquals("INTEGRITY_UNIT", logs.get(1).getReviewerRole());
        assertEquals("VC_OFFICE", logs.get(2).getReviewerRole());
        assertNotNull(logs.get(2).getDecidedAt());
    }

    @Test
    void testProcessDecision_RejectAtAnyStage() {
        application.setStatus("PENDING_INTEGRITY_UNIT");
        when(applicationRepository.findById(3L)).thenReturn(Optional.of(application));
        when(applicationRepository.save(any(ApplicationEntity.class))).thenAnswer(inv -> inv.getArgument(0));
        when(workflowRepository.save(any(ApprovalWorkflowEntity.class))).thenAnswer(inv -> inv.getArgument(0));

        WorkflowDecisionRequest rejectReq = new WorkflowDecisionRequest(
                3L, "REJECT", "Terdapat konflik kepentingan dengan tugasan hakiki.",
                "INTEGRITY_UNIT", "Roslee Bin Mardan", "integrity@uum.edu.my"
        );

        ApplicationEntity updated = workflowService.processDecision(rejectReq, null);
        assertEquals("REJECTED", updated.getStatus());
    }

    @Test
    void testProcessDecision_NotFoundThrowsException() {
        when(applicationRepository.findById(999L)).thenReturn(Optional.empty());
        WorkflowDecisionRequest req = new WorkflowDecisionRequest(999L, "APPROVE", "OK", "SCHOOL_DEAN", "Dean", "dean@uum.edu.my");

        assertThrows(ResourceNotFoundException.class, () -> workflowService.processDecision(req, deanUser));
    }
}
