package com.odis.service;

import com.odis.dto.ApplicationRequest;
import com.odis.entity.ApplicationEntity;
import com.odis.entity.UserEntity;
import com.odis.enums.RoleEnum;
import com.odis.repository.ApplicationRepository;
import com.odis.repository.DocumentAttachmentRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ApplicationServiceTest {

    @Mock
    private ApplicationRepository applicationRepository;

    @Mock
    private DocumentAttachmentRepository attachmentRepository;

    @InjectMocks
    private ApplicationService applicationService;

    private UserEntity applicant;

    @BeforeEach
    void setUp() {
        applicant = UserEntity.builder()
                .id(1L)
                .email("applicant@odis.edu.my")
                .fullName("Dr. Ahmad Bin Ali")
                .role(RoleEnum.APPLICANT)
                .staffId("STAF001")
                .department("Pusat Pengajian Pengkomputeran")
                .build();
    }

    @Test
    void testSaveDraft_SetsStatusDraft() {
        ApplicationRequest req = new ApplicationRequest();
        req.setFullName("Dr. Ahmad Bin Ali");
        req.setStaffId("STAF001");
        req.setPositionGrade("Pensyarah Kanan DS52");
        req.setAppointmentDate(LocalDate.of(2018, 3, 1));
        req.setServiceStatus("TELAH_DISAHKAN");
        req.setResidentialAddress("Sintok, Kedah");
        req.setMailingAddress("Sintok, Kedah");
        req.setMobilePhone("0123456789");
        req.setJobType("KOMERSIAL");
        req.setProjectTitle("Projek IoT");

        when(applicationRepository.save(any(ApplicationEntity.class))).thenAnswer(invocation -> {
            ApplicationEntity entity = invocation.getArgument(0);
            entity.setId(10L);
            return entity;
        });

        ApplicationEntity result = applicationService.saveDraft(req, applicant);

        assertNotNull(result);
        assertEquals("DRAFT", result.getStatus());
        assertEquals("Dr. Ahmad Bin Ali", result.getFullName());
        assertEquals("Projek IoT", result.getProjectTitle());
        verify(applicationRepository, times(1)).save(any(ApplicationEntity.class));
    }

    @Test
    void testSubmitApplication_ValidSectionC_Success() {
        ApplicationRequest req = new ApplicationRequest();
        req.setFullName("Dr. Ahmad Bin Ali");
        req.setStaffId("STAF001");
        req.setDeclaredTruth(true);
        req.setNoConflictDuty(true);
        req.setValidTwelveMonths(true);
        req.setUniversityRightToRevoke(true);

        when(applicationRepository.save(any(ApplicationEntity.class))).thenAnswer(invocation -> {
            ApplicationEntity entity = invocation.getArgument(0);
            entity.setId(11L);
            return entity;
        });

        ApplicationEntity result = applicationService.submitApplication(req, applicant);

        assertNotNull(result);
        assertEquals("PENDING_SCHOOL_APPROVAL", result.getStatus());
        verify(applicationRepository, times(1)).save(any(ApplicationEntity.class));
    }

    @Test
    void testSubmitApplication_IncompleteSectionC_ThrowsException() {
        ApplicationRequest req = new ApplicationRequest();
        req.setFullName("Dr. Ahmad Bin Ali");
        req.setDeclaredTruth(true);
        req.setNoConflictDuty(false); // Incomplete declaration
        req.setValidTwelveMonths(true);
        req.setUniversityRightToRevoke(true);

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> {
            applicationService.submitApplication(req, applicant);
        });

        assertTrue(ex.getMessage().contains("Bahagian C wajib disahkan"));
        verify(applicationRepository, never()).save(any(ApplicationEntity.class));
    }

    @Test
    void testGetMyLatest_ReturnsDraftIfPresent() {
        ApplicationEntity draft = new ApplicationEntity();
        draft.setId(12L);
        draft.setStatus("DRAFT");
        draft.setApplicant(applicant);

        when(applicationRepository.findTopByApplicantAndStatusOrderByUpdatedAtDesc(applicant, "DRAFT"))
                .thenReturn(Optional.of(draft));

        Optional<ApplicationEntity> latest = applicationService.getMyLatest(applicant);

        assertTrue(latest.isPresent());
        assertEquals(12L, latest.get().getId());
        assertEquals("DRAFT", latest.get().getStatus());
    }
}
