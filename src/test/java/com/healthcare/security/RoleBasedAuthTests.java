package com.healthcare.security;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.healthcare.controller.AuthController;
import com.healthcare.entity.AIReportExplanation;
import com.healthcare.entity.Patient;
import com.healthcare.repository.AIReportExplanationRepository;
import com.healthcare.repository.PatientRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("h2")
class RoleBasedAuthTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private PatientRepository patientRepository;

    @Autowired
    private AIReportExplanationRepository explanationRepository;

    private MockHttpSession login(String username, String password) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(java.util.Map.of(
                                "username", username, "password", password))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.role").value(
                        username.equals("admin") ? "ADMIN"
                                : username.equals("staff") ? "STAFF" : "PATIENT"))
                .andExpect(jsonPath("$.data.password").doesNotExist())
                .andReturn();
        return (MockHttpSession) result.getRequest().getSession(false);
    }

    private String registerPatient(String username, String phone) throws Exception {
        String body = objectMapper.writeValueAsString(java.util.Map.of(
                "username", username,
                "password", "patient123",
                "patientName", "New Patient " + username,
                "age", 30,
                "gender", "Female",
                "phone", phone,
                "email", username + "@example.com",
                "address", "Test Address"
        ));
        MvcResult result = mockMvc.perform(post("/api/auth/register/patient")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.role").value("PATIENT"))
                .andExpect(jsonPath("$.data.patientId").isNumber())
                .andExpect(jsonPath("$.data.password").doesNotExist())
                .andReturn();
        JsonNode data = objectMapper.readTree(result.getResponse().getContentAsString()).path("data");
        return data.path("patientId").asText();
    }

    @Test
    void adminAndStaffLoginHaveClinicalRolesAndNoPatientLink() throws Exception {
        MockHttpSession admin = login("admin", "admin123");
        mockMvc.perform(get("/api/auth/me").session(admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.role").value("ADMIN"))
                .andExpect(jsonPath("$.data.patientId").doesNotExist());

        MockHttpSession staff = login("staff", "staff123");
        mockMvc.perform(get("/api/auth/me").session(staff))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.role").value("STAFF"));
    }

    @Test
    void patientRegistrationLoginAndDuplicateProtection() throws Exception {
        String patientId = registerPatient("rbt_patient_a", "7799001122");
        MockHttpSession session = login("rbt_patient_a", "patient123");
        mockMvc.perform(get("/api/auth/me").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.patientId").value(Long.parseLong(patientId)));

        // Re-registering same phone must be rejected (no duplicate patient accounts)
        String duplicateBody = objectMapper.writeValueAsString(java.util.Map.of(
                "username", "rbt_patient_a_dup",
                "password", "patient123",
                "patientName", "Duplicate Person",
                "age", 31,
                "gender", "Male",
                "phone", "7799001122"
        ));
        mockMvc.perform(post("/api/auth/register/patient")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(duplicateBody))
                .andExpect(status().isBadRequest());

        // Patient must not be able to register ADMIN accounts
        mockMvc.perform(post("/api/auth/register")
                        .session(session)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(java.util.Map.of(
                                "username", "evil_admin", "password", "password123", "role", "ADMIN"))))
                .andExpect(status().isForbidden());
    }

    @Test
    void patientCannotAccessStaffRoutesOrOtherPatientsData() throws Exception {
        registerPatient("rbt_patient_b", "7799003344");
        MockHttpSession patientSession = login("rbt_patient_b", "patient123");

        for (String path : new String[]{
                "/api/patients", "/api/appointments", "/api/records",
                "/api/dashboard/stats", "/api/reports"}) {
            mockMvc.perform(get(path).session(patientSession))
                    .andExpect(status().isForbidden());
        }

        // Patient self endpoints work
        mockMvc.perform(get("/api/patient/profile").session(patientSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.patientName").value("New Patient rbt_patient_b"));
        mockMvc.perform(get("/api/patient/records").session(patientSession)).andExpect(status().isOk());
        mockMvc.perform(get("/api/patient/appointments").session(patientSession)).andExpect(status().isOk());
        mockMvc.perform(get("/api/patient/reports").session(patientSession)).andExpect(status().isOk());
        mockMvc.perform(get("/api/patient/dashboard").session(patientSession)).andExpect(status().isOk());

        // Attempt to read another patient's health record by ID
        Patient other = patientRepository.findAll().stream()
                .filter(p -> !p.getPatientName().equals("New Patient rbt_patient_b"))
                .findFirst().orElseThrow();
        Long otherRecordId = other.getId();
        // Seeded health record #1 belongs to Aarav Sharma, never to the newly registered patient
        Long seededRecordId = 1L;
        mockMvc.perform(get("/api/patient/records/" + seededRecordId).session(patientSession))
                .andExpect(status().isForbidden());

        // Attempt to list AI explanations for another patient is explicitly rejected
        mockMvc.perform(get("/api/ai/reports").param("patientId", otherRecordId.toString())
                        .session(patientSession))
                .andExpect(status().isForbidden());
    }

    @Test
    void medicalReportUploadDownloadAndOwnershipEnforcement() throws Exception {
        String ownerPatientId = registerPatient("rbt_report_owner", "7799005566");
        MockHttpSession ownerSession = login("rbt_report_owner", "patient123");
        MockHttpSession adminSession = login("admin", "admin123");

        byte[] pngBytes = new byte[]{
                (byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A,
                0x00, 0x00, 0x00, 0x0D, 0x49, 0x48, 0x44, 0x52
        };
        MockMultipartFile png = new MockMultipartFile("file", "scan.png", "image/png", pngBytes);

        // Admin uploads report for the patient
        MvcResult uploaded = mockMvc.perform(multipart("/api/reports/upload")
                        .file(png)
                        .param("patientId", ownerPatientId)
                        .param("description", "Blood test scan")
                        .session(adminSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.reportType").value("IMAGE"))
                .andExpect(jsonPath("$.data.fileName").value("scan.png"))
                .andReturn();
        long reportId = objectMapper.readTree(uploaded.getResponse().getContentAsString())
                .path("data").path("id").asLong();

        // Owner can download their own report
        mockMvc.perform(get("/api/patient/reports/" + reportId + "/download").session(ownerSession))
                .andExpect(status().isOk())
                .andExpect(content().bytes(pngBytes));

        // Patient uploads own report
        mockMvc.perform(multipart("/api/patient/reports")
                        .file(new MockMultipartFile("file", "own.pdf", "application/pdf",
                                "%PDF-1.4\n1 0 obj\n<<>>\nendobj\n%%EOF".getBytes(StandardCharsets.US_ASCII)))
                        .session(ownerSession))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.reportType").value("PDF"));

        // Invalid file type rejected
        mockMvc.perform(multipart("/api/patient/reports")
                        .file(new MockMultipartFile("file", "malware.exe", "application/octet-stream",
                                new byte[]{'M', 'Z', (byte) 0x90, 0x00, 'b', 'a', 'd', 'c', 'o', 'n', 't', 'e', 'n', 't'}))
                        .session(ownerSession))
                .andExpect(status().isBadRequest());

        // Another patient cannot view/download owner's report
        registerPatient("rbt_report_other", "7799007788");
        MockHttpSession otherSession = login("rbt_report_other", "patient123");
        mockMvc.perform(get("/api/patient/reports/" + reportId + "/download").session(otherSession))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/reports/" + reportId + "/download").session(otherSession))
                .andExpect(status().isForbidden());
    }

    @Test
    void aiExplanationsAreScopedToOwningPatient() throws Exception {
        String ownerPatientId = registerPatient("rbt_ai_owner", "7799009900");
        registerPatient("rbt_ai_other", "7799009911");
        MockHttpSession ownerSession = login("rbt_ai_owner", "patient123");
        MockHttpSession otherSession = login("rbt_ai_other", "patient123");

        mockMvc.perform(get("/api/ai/status").session(ownerSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.role").value("PATIENT"));

        Patient owner = patientRepository.findById(Long.parseLong(ownerPatientId)).orElseThrow();
        AIReportExplanation explanation = new AIReportExplanation();
        explanation.setPatient(owner);
        explanation.setUploadedBy("admin");
        explanation.setFileName("private.pdf");
        explanation.setPageCount(1);
        explanation.setSummary("Private summary");
        explanation.setPatientFriendlyExplanation("Private explanation");
        explanation.setExplanationJson("{\"summary\":\"Private summary\"}");
        AIReportExplanation saved = explanationRepository.save(explanation);

        mockMvc.perform(get("/api/ai/reports/" + saved.getId()).session(ownerSession))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/ai/reports/" + saved.getId()).session(otherSession))
                .andExpect(status().isForbidden());
        mockMvc.perform(delete("/api/ai/reports/" + saved.getId()).session(ownerSession))
                .andExpect(status().isForbidden());
    }

    @Test
    void logoutInvalidatesSessionAndUnauthenticatedAccessReturns401() throws Exception {
        MockHttpSession session = login("admin", "admin123");
        mockMvc.perform(post("/api/auth/logout").session(session))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/patients").session(session))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/ai/status"))
                .andExpect(status().isUnauthorized());
    }
}
