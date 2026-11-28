package com.odis.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.odis.dto.ApplicationRequest;
import com.odis.entity.ApplicationEntity;
import com.odis.entity.UserEntity;
import com.odis.enums.RoleEnum;
import com.odis.repository.ApplicationRepository;
import com.odis.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class ApplicationControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ApplicationRepository applicationRepository;

    @Autowired
    private ObjectMapper objectMapper;

    private UserEntity testUser;

    @BeforeEach
    void setUp() {
        String email = "test.applicant@odis.edu.my";
        testUser = userRepository.findByEmail(email).orElseGet(() -> {
            UserEntity user = UserEntity.builder()
                    .fullName("Prof. Madya Dr. Zulkifli")
                    .email(email)
                    .password("$2a$10$hashedPasswordPlaceholder")
                    .role(RoleEnum.APPLICANT)
                    .staffId("STAF8899")
                    .department("School of Computing")
                    .build();
            return userRepository.save(user);
        });
    }

    @Test
    @WithMockUser(username = "test.applicant@odis.edu.my", roles = {"APPLICANT"})
    void testSaveDraftAndGetMyLatest() throws Exception {
        ApplicationRequest req = new ApplicationRequest();
        req.setFullName("Prof. Madya Dr. Zulkifli");
        req.setStaffId("STAF8899");
        req.setDepartment("School of Computing");
        req.setPositionGrade("Profesor Madya DS54");
        req.setAppointmentDate(LocalDate.of(2012, 6, 1));
        req.setServiceStatus("TELAH_DISAHKAN");
        req.setResidentialAddress("UUM Sintok");
        req.setMailingAddress("UUM Sintok");
        req.setMobilePhone("0198765432");
        req.setJobType("PROFESSIONAL");
        req.setProjectTitle("Penasihat Keselamatan Siber");
        req.setExternalWorkLocation("CyberSecurity Malaysia");
        req.setAppointedPosition("Penasihat Teknikal");
        req.setStartDate(LocalDate.of(2026, 11, 1));
        req.setEndDate(LocalDate.of(2027, 10, 31));
        req.setDuration("12 Bulan");
        req.setInvolvesAbsence(false);
        req.setRemunerationAmount(5000.0);
        req.setInvolvesUniversityEntity(true);
        req.setAcademicRelevanceStatement("Meningkatkan kepakaran universiti dalam bidang audit sekuriti.");

        // 1. Save Draft
        mockMvc.perform(post("/api/applications/draft")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").isNotEmpty())
                .andExpect(jsonPath("$.status").value("DRAFT"))
                .andExpect(jsonPath("$.projectTitle").value("Penasihat Keselamatan Siber"));

        // 2. Get My Latest
        mockMvc.perform(get("/api/applications/my-latest"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("DRAFT"))
                .andExpect(jsonPath("$.positionGrade").value("Profesor Madya DS54"));
    }

    @Test
    @WithMockUser(username = "test.applicant@odis.edu.my", roles = {"APPLICANT"})
    void testSubmitApplication_Success() throws Exception {
        ApplicationRequest req = new ApplicationRequest();
        req.setFullName("Prof. Madya Dr. Zulkifli");
        req.setStaffId("STAF8899");
        req.setDepartment("School of Computing");
        req.setPositionGrade("Profesor Madya DS54");
        req.setJobType("KOMERSIAL");
        req.setProjectTitle("Perunding Perisian");
        req.setDeclaredTruth(true);
        req.setNoConflictDuty(true);
        req.setValidTwelveMonths(true);
        req.setUniversityRightToRevoke(true);

        mockMvc.perform(post("/api/applications/submit")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PENDING_SCHOOL_APPROVAL"));
    }

    @Test
    @WithMockUser(username = "test.applicant@odis.edu.my", roles = {"APPLICANT"})
    void testDocumentUploadAndInlineView() throws Exception {
        MockMultipartFile file = new MockMultipartFile(
                "file",
                "test-cert.pdf",
                "application/pdf",
                "%PDF-1.4 test certificate".getBytes()
        );

        // Upload
        String responseContent = mockMvc.perform(multipart("/api/documents/upload")
                        .file(file)
                        .param("category", "ACADEMIC_QUALIFICATION"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNotEmpty())
                .andExpect(jsonPath("$.fileName").value("test-cert.pdf"))
                .andExpect(jsonPath("$.documentCategory").value("ACADEMIC_QUALIFICATION"))
                .andReturn().getResponse().getContentAsString();

        Long docId = objectMapper.readTree(responseContent).get("id").asLong();

        // View inline
        mockMvc.perform(get("/api/documents/" + docId + "/view"))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Disposition", "inline; filename=\"test-cert.pdf\""))
                .andExpect(header().string("Content-Type", "application/pdf"));
    }

    @Test
    @WithMockUser(username = "test.applicant@odis.edu.my", roles = {"APPLICANT"})
    void testGetMyApplications() throws Exception {
        // First submit an application
        ApplicationRequest req = new ApplicationRequest();
        req.setFullName("Prof. Madya Dr. Zulkifli");
        req.setStaffId("STAF8899");
        req.setDepartment("School of Computing");
        req.setPositionGrade("Profesor Madya DS54");
        req.setJobType("PROFESSIONAL");
        req.setProjectTitle("Projek IoT Industri");
        req.setExternalWorkLocation("Telekom Malaysia");
        req.setAppointedPosition("Lead IoT Architect");
        req.setDeclaredTruth(true);
        req.setNoConflictDuty(true);
        req.setValidTwelveMonths(true);
        req.setUniversityRightToRevoke(true);

        mockMvc.perform(post("/api/applications/submit")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated());

        // Fetch my-applications
        mockMvc.perform(get("/api/applications/my-applications"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$[0].projectTitle").value("Projek IoT Industri"))
                .andExpect(jsonPath("$[0].status").value("PENDING_SCHOOL_APPROVAL"));
    }

    @Test
    @WithMockUser(username = "test.applicant@odis.edu.my", roles = {"APPLICANT"})
    void testDeleteDocument_Success() throws Exception {
        MockMultipartFile file = new MockMultipartFile(
                "file",
                "to-delete.pdf",
                "application/pdf",
                "%PDF-1.4 delete test".getBytes()
        );

        String response = mockMvc.perform(multipart("/api/documents/upload")
                        .file(file)
                        .param("category", "ACADEMIC_QUALIFICATION"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();

        Long docId = objectMapper.readTree(response).get("id").asLong();

        // Delete document (should return 200 OK)
        mockMvc.perform(delete("/api/documents/" + docId))
                .andExpect(status().isOk());

        // View should return 404 Not Found
        mockMvc.perform(get("/api/documents/" + docId + "/view"))
                .andExpect(status().isNotFound());
    }
}
