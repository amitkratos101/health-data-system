package com.healthcare.ai;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.healthcare.controller.AuthController;
import com.healthcare.entity.AIReportExplanation;
import com.healthcare.entity.Patient;
import com.healthcare.exception.BadRequestException;
import com.healthcare.repository.AIReportExplanationRepository;
import com.healthcare.repository.PatientRepository;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.web.server.ResponseStatusException;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpTimeoutException;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("h2")
class AIReportExplainerTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private AIReportExplanationRepository explanationRepository;

    @Autowired
    private PatientRepository patientRepository;

    @Autowired
    private ObjectMapper objectMapper;

    // -------------------------------------------------------------
    // Helper: Create synthetic in-memory PDF bytes with Apache PDFBox
    // -------------------------------------------------------------
    private byte[] createPdfBytes(String... lines) throws IOException {
        try (PDDocument doc = new PDDocument();
             ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
            PDPage page = new PDPage();
            doc.addPage(page);

            if (lines.length > 0) {
                try (PDPageContentStream cs = new PDPageContentStream(doc, page)) {
                    cs.beginText();
                    cs.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA), 11);
                    cs.setLeading(14.5f);
                    cs.newLineAtOffset(50, 720);
                    for (String line : lines) {
                        cs.showText(line);
                        cs.newLine();
                    }
                    cs.endText();
                }
            }

            doc.save(baos);
            return baos.toByteArray();
        }
    }

    // -------------------------------------------------------------
    // ReportExtractor Unit Tests
    // -------------------------------------------------------------
    @Test
    void extractorReadsValidPdfTextAndMetadata() throws IOException {
        byte[] pdf = createPdfBytes(
                "Sample Lab Report",
                "Hemoglobin: 11.2 g/dL (Ref: 13.0 - 17.0 g/dL)",
                "Fasting Glucose: 94 mg/dL (Ref: 70 - 100 mg/dL)"
        );
        MockMultipartFile file = new MockMultipartFile(
                "file", "C:\\fake\\path\\lab_report.pdf", "application/pdf", pdf);

        ReportExtractor extractor = new ReportExtractor(10 * 1024 * 1024, 25_000);
        ReportExtractor.ExtractedReport result = extractor.extract(file);

        assertEquals("lab_report.pdf", result.fileName());
        assertEquals(1, result.pageCount());
        assertFalse(result.truncated());
        assertTrue(result.text().contains("Hemoglobin: 11.2 g/dL"));
        assertTrue(result.text().contains("Fasting Glucose: 94 mg/dL"));
    }

    @Test
    void extractorTruncatesVeryLongReportText() throws IOException {
        byte[] pdf = createPdfBytes(
                "This is a sample medical report line designed to exceed the short truncation limit."
        );
        MockMultipartFile file = new MockMultipartFile("file", "long.pdf", "application/pdf", pdf);

        ReportExtractor extractor = new ReportExtractor(10 * 1024 * 1024, 25);
        ReportExtractor.ExtractedReport result = extractor.extract(file);

        assertTrue(result.truncated());
        assertEquals(25, result.text().length());
        assertTrue(result.originalCharCount() > 25);
    }

    @Test
    void extractorRejectsEmptyNonPdfFakeAndBlankFiles() throws IOException {
        ReportExtractor extractor = new ReportExtractor(1024 * 1024, 25_000);

        MockMultipartFile empty = new MockMultipartFile("file", "empty.pdf", "application/pdf", new byte[0]);
        assertThrows(BadRequestException.class, () -> extractor.extract(empty));

        MockMultipartFile txt = new MockMultipartFile(
                "file", "notes.txt", "text/plain", "not a pdf".getBytes(StandardCharsets.UTF_8));
        assertThrows(BadRequestException.class, () -> extractor.extract(txt));

        MockMultipartFile fakePdf = new MockMultipartFile(
                "file", "fake.pdf", "application/pdf", "not really pdf".getBytes(StandardCharsets.UTF_8));
        assertThrows(BadRequestException.class, () -> extractor.extract(fakePdf));

        byte[] blankPdfBytes = createPdfBytes();
        MockMultipartFile blankPdf = new MockMultipartFile(
                "file", "blank.pdf", "application/pdf", blankPdfBytes);
        assertThrows(BadRequestException.class, () -> extractor.extract(blankPdf));
    }

    @Test
    void extractorRejectsOversizedFile() throws IOException {
        byte[] pdf = createPdfBytes("Small content");
        MockMultipartFile file = new MockMultipartFile("file", "big.pdf", "application/pdf", pdf);

        ReportExtractor extractor = new ReportExtractor(10, 25_000);
        assertThrows(BadRequestException.class, () -> extractor.extract(file));
    }

    // -------------------------------------------------------------
    // AIService Unit Tests (Mocked HttpClient, no external calls)
    // -------------------------------------------------------------
    @Test
    void aiServiceFailsFastWhenApiKeyMissing() {
        HttpClient mockClient = mock(HttpClient.class);
        AIService service = new AIService(
                objectMapper, mockClient, "", "gemini-3.5-flash",
                "https://generativelanguage.googleapis.com/v1beta", 30);

        assertFalse(service.isConfigured());
        ReportExtractor.ExtractedReport extracted =
                new ReportExtractor.ExtractedReport("r.pdf", "Glucose 95 mg/dL", 1, 16, false);

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class, () -> service.explainReport(extracted, false));
        assertEquals(503, ex.getStatusCode().value());
        verifyNoInteractions(mockClient);
    }

    @Test
    @SuppressWarnings("unchecked")
    void aiServiceParsesStructuredJsonSendsKeyInHeaderAndNormalizesMissingRanges() throws Exception {
        HttpClient mockClient = mock(HttpClient.class);
        HttpResponse<String> mockResponse = mock(HttpResponse.class);

        String innerJson = """
                {
                  "summary": "This report shows hemoglobin below the listed range and glucose without a listed range.",
                  "patientFriendlyExplanation": "Hemoglobin carries oxygen in your blood.",
                  "hinglishExplanation": "Aapke report mein hemoglobin di gayi range se thoda kam hai. Apne doctor se salah lein.",
                  "parameters": [
                    {
                      "name": "Hemoglobin",
                      "value": "11.2",
                      "unit": "g/dL",
                      "referenceRange": "13.0 - 17.0 g/dL",
                      "status": "LOW",
                      "simpleExplanation": "Slightly below the reference range listed in this report.",
                      "outOfRange": true
                    },
                    {
                      "name": "Random Marker",
                      "value": "5.1",
                      "unit": "",
                      "referenceRange": "Not provided",
                      "status": "HIGH",
                      "simpleExplanation": "No reference range was listed in the report.",
                      "outOfRange": true
                    }
                  ],
                  "referenceRangeAlerts": [
                    "Hemoglobin (11.2 g/dL) is outside the report's reference range (13.0 - 17.0 g/dL). Not a diagnosis."
                  ],
                  "medicalTerms": [
                    {
                      "term": "Hemoglobin",
                      "simpleMeaning": "A protein in red blood cells that carries oxygen."
                    }
                  ],
                  "doctorDiscussionPoints": [
                    "Should I repeat this test or evaluate possible reasons for the lower hemoglobin?"
                  ]
                }
                """;

        String geminiEnvelope = objectMapper.writeValueAsString(
                objectMapper.createObjectNode()
                        .set("candidates", objectMapper.createArrayNode()
                                .add(objectMapper.createObjectNode()
                                        .set("content", objectMapper.createObjectNode()
                                                .set("parts", objectMapper.createArrayNode()
                                                        .add(objectMapper.createObjectNode()
                                                                .put("text", innerJson)))))));

        when(mockResponse.statusCode()).thenReturn(200);
        when(mockResponse.body()).thenReturn(geminiEnvelope);
        when(mockClient.send(any(HttpRequest.class), any(HttpResponse.BodyHandler.class)))
                .thenReturn(mockResponse);

        String testKey = "test-secret-key-123";
        AIService service = new AIService(
                objectMapper, mockClient, testKey, "gemini-2.0-flash",
                "https://generativelanguage.googleapis.com/v1beta", 30);

        ReportExtractor.ExtractedReport extracted =
                new ReportExtractor.ExtractedReport("cbc.pdf", "Hemoglobin: 11.2 g/dL", 1, 21, false);
        ReportDTO dto = service.explainReport(extracted, true);

        // Verify API key is sent in header, NEVER in URL query parameters
        ArgumentCaptor<HttpRequest> reqCaptor = ArgumentCaptor.forClass(HttpRequest.class);
        verify(mockClient).send(reqCaptor.capture(), any(HttpResponse.BodyHandler.class));
        HttpRequest sentRequest = reqCaptor.getValue();
        assertFalse(sentRequest.uri().toString().contains(testKey));
        assertEquals(testKey, sentRequest.headers().firstValue("x-goog-api-key").orElse(""));

        assertEquals("cbc.pdf", dto.getFileName());
        assertTrue(dto.isHinglishIncluded());
        assertEquals(2, dto.getParameters().size());
        // First parameter is genuinely out of range
        assertTrue(dto.getParameters().get(0).isOutOfRange());
        assertEquals("LOW", dto.getParameters().get(0).getStatus());
        // Second parameter had no reference range, so server MUST neutralize status/outOfRange
        assertFalse(dto.getParameters().get(1).isOutOfRange());
        assertEquals("NOT_SPECIFIED", dto.getParameters().get(1).getStatus());
        assertEquals(1, dto.getOutOfRangeCount());
        assertEquals(ReportDTO.DEFAULT_DISCLAIMER, dto.getDisclaimer());
        assertEquals(1, dto.getMedicalTerms().size());
        assertEquals(1, dto.getDoctorDiscussionPoints().size());
    }

    @Test
    @SuppressWarnings("unchecked")
    void aiServiceHandlesUpstreamErrorsAndTimeoutGracefully() throws Exception {
        HttpClient mockClient = mock(HttpClient.class);
        HttpResponse<String> mockResponse = mock(HttpResponse.class);
        when(mockClient.send(any(HttpRequest.class), any(HttpResponse.BodyHandler.class)))
                .thenReturn(mockResponse);

        AIService service = new AIService(
                objectMapper, mockClient, "dummy-key", "gemini-2.0-flash",
                "https://generativelanguage.googleapis.com/v1beta", 15);
        ReportExtractor.ExtractedReport extracted =
                new ReportExtractor.ExtractedReport("r.pdf", "Glucose 95 mg/dL", 1, 16, false);

        when(mockResponse.statusCode()).thenReturn(429);
        assertEquals(429, assertThrows(ResponseStatusException.class,
                () -> service.explainReport(extracted, false)).getStatusCode().value());

        when(mockResponse.statusCode()).thenReturn(401);
        assertEquals(502, assertThrows(ResponseStatusException.class,
                () -> service.explainReport(extracted, false)).getStatusCode().value());

        when(mockClient.send(any(HttpRequest.class), any(HttpResponse.BodyHandler.class)))
                .thenThrow(new HttpTimeoutException("timed out"));
        assertEquals(504, assertThrows(ResponseStatusException.class,
                () -> service.explainReport(extracted, false)).getStatusCode().value());
    }

    // -------------------------------------------------------------
    // AIController + Session Authorization Integration Tests
    // -------------------------------------------------------------
    @Test
    void aiEndpointsRequireAuthenticatedAdminOrStaffSession() throws Exception {
        // 1. Unauthenticated status & upload must return 401
        mockMvc.perform(get("/api/ai/status"))
                .andExpect(status().isUnauthorized());

        byte[] pdf = createPdfBytes("Sample Test 100 mg/dL");
        MockMultipartFile file = new MockMultipartFile("file", "sample.pdf", "application/pdf", pdf);
        mockMvc.perform(multipart("/api/ai/explain-report").file(file))
                .andExpect(status().isUnauthorized());

        // 2. Unsupported role in Spring Security context must return 403
        MockHttpSession badRoleSession = new MockHttpSession();
        org.springframework.security.core.context.SecurityContext badContext =
                org.springframework.security.core.context.SecurityContextHolder.createEmptyContext();
        badContext.setAuthentication(new org.springframework.security.authentication.UsernamePasswordAuthenticationToken(
                "guest", null, java.util.List.of(new org.springframework.security.core.authority.SimpleGrantedAuthority("ROLE_GUEST"))));
        badRoleSession.setAttribute(
                org.springframework.security.web.context.HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY,
                badContext);
        mockMvc.perform(get("/api/ai/status").session(badRoleSession))
                .andExpect(status().isForbidden());

        // 3. Real login via /api/auth/login creates authorized session
        MvcResult loginResult = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"admin\",\"password\":\"admin123\"}"))
                .andExpect(status().isOk())
                .andReturn();

        MockHttpSession authSession = (MockHttpSession) loginResult.getRequest().getSession(false);
        assertNotNull(authSession);

        mockMvc.perform(get("/api/ai/status").session(authSession))
                .andExpect(status().isOk())
                .andExpect(header().string("Cache-Control", org.hamcrest.Matchers.containsString("no-store")))
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.supportedFormat").value("PDF"))
                .andExpect(jsonPath("$.data.apiKey").doesNotExist());

        // 4. Logout invalidates session
        mockMvc.perform(post("/api/auth/logout").session(authSession))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/ai/status").session(authSession))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void savedAiReportHistoryEndpointsPersistFilterRetrieveAndDelete() throws Exception {
        // Unauthenticated history requests must return 401
        mockMvc.perform(get("/api/ai/reports"))
                .andExpect(status().isUnauthorized());

        MvcResult loginResult = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"admin\",\"password\":\"admin123\"}"))
                .andExpect(status().isOk())
                .andReturn();
        MockHttpSession authSession = (MockHttpSession) loginResult.getRequest().getSession(false);
        assertNotNull(authSession);

        Patient patient = patientRepository.findAll().get(0);

        ReportDTO sampleDto = new ReportDTO();
        sampleDto.setFileName("cbc_history.pdf");
        sampleDto.setSummary("Hemoglobin is slightly below the listed reference range.");
        sampleDto.setPatientFriendlyExplanation("Plain English summary.");
        sampleDto.setHinglishIncluded(false);
        sampleDto.setPageCount(1);
        sampleDto.setOutOfRangeCount(1);
        sampleDto.getParameters().add(new ReportDTO.ParameterExplanation(
                "Hemoglobin", "11.2", "g/dL", "13.0-17.0 g/dL", "LOW",
                "Below the report's listed range.", true));

        AIReportExplanation row = new AIReportExplanation();
        row.setPatient(patient);
        row.setUploadedBy("admin");
        row.setFileName("cbc_history.pdf");
        row.setPageCount(1);
        row.setOutOfRangeCount(1);
        row.setHinglishIncluded(false);
        row.setSummary(sampleDto.getSummary());
        row.setPatientFriendlyExplanation(sampleDto.getPatientFriendlyExplanation());
        row.setExplanationJson(objectMapper.writeValueAsString(sampleDto));
        AIReportExplanation saved = explanationRepository.save(row);

        mockMvc.perform(get("/api/ai/reports").param("patientId", patient.getId().toString()).session(authSession))
                .andExpect(status().isOk())
                .andExpect(header().string("Cache-Control", org.hamcrest.Matchers.containsString("no-store")))
                .andExpect(jsonPath("$.data[0].id").value(saved.getId()))
                .andExpect(jsonPath("$.data[0].fileName").value("cbc_history.pdf"))
                .andExpect(jsonPath("$.data[0].patientId").value(patient.getId()));

        mockMvc.perform(get("/api/ai/reports/" + saved.getId()).session(authSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.id").value(saved.getId()))
                .andExpect(jsonPath("$.data.parameters[0].name").value("Hemoglobin"))
                .andExpect(jsonPath("$.data.disclaimer").value(ReportDTO.DEFAULT_DISCLAIMER));

        mockMvc.perform(delete("/api/ai/reports/" + saved.getId()).session(authSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));

        assertFalse(explanationRepository.existsById(saved.getId()));
    }

    @Test
    void existingDashboardAndPatientsEndpointsStillWork() throws Exception {
        MvcResult loginResult = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"admin\",\"password\":\"admin123\"}"))
                .andExpect(status().isOk())
                .andReturn();
        MockHttpSession authSession = (MockHttpSession) loginResult.getRequest().getSession(false);

        mockMvc.perform(get("/api/dashboard/stats").session(authSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));

        mockMvc.perform(get("/api/patients").session(authSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));
    }
}
