package com.healthcare.ai;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.healthcare.dto.ApiResponse;
import com.healthcare.entity.AIReportExplanation;
import com.healthcare.entity.MedicalReport;
import com.healthcare.entity.Patient;
import com.healthcare.exception.BadRequestException;
import com.healthcare.exception.ResourceNotFoundException;
import com.healthcare.repository.AIReportExplanationRepository;
import com.healthcare.repository.MedicalReportRepository;
import com.healthcare.repository.PatientRepository;
import com.healthcare.security.AuthContext;
import com.healthcare.security.UserRole;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * REST Controller for the AI Health Report Explainer feature.
 * ADMIN/STAFF may analyze reports for authorized patients; PATIENT accounts may
 * analyze only their own reports and view only their own saved explanations.
 * Only structured explanations (never raw PDF bytes) are persisted via JPA.
 */
@RestController
@RequestMapping("/api/ai")
public class AIController {

    private static final Logger log = LoggerFactory.getLogger(AIController.class);

    private final ReportExtractor reportExtractor;
    private final AIService aiService;
    private final AIReportExplanationRepository explanationRepository;
    private final PatientRepository patientRepository;
    private final MedicalReportRepository medicalReportRepository;
    private final AuthContext authContext;
    private final ObjectMapper objectMapper;

    public AIController(ReportExtractor reportExtractor,
                        AIService aiService,
                        AIReportExplanationRepository explanationRepository,
                        PatientRepository patientRepository,
                        MedicalReportRepository medicalReportRepository,
                        AuthContext authContext,
                        ObjectMapper objectMapper) {
        this.reportExtractor = reportExtractor;
        this.aiService = aiService;
        this.explanationRepository = explanationRepository;
        this.patientRepository = patientRepository;
        this.medicalReportRepository = medicalReportRepository;
        this.authContext = authContext;
        this.objectMapper = objectMapper;
    }

    /**
     * Reports whether the Gemini API integration is configured on the server
     * without ever exposing the API key itself.
     */
    @GetMapping("/status")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getStatus() {
        requireAuthorizedUser();

        Map<String, Object> status = new LinkedHashMap<>();
        status.put("configured", aiService.isConfigured());
        status.put("model", aiService.getModel());
        status.put("maxFileSizeMb", reportExtractor.getMaxFileSizeMb());
        status.put("supportedFormat", "PDF");
        status.put("role", authContext.currentUser().getRole());

        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(ApiResponse.ok("AI assistant status retrieved", status));
    }

    /**
     * Accepts an uploaded PDF medical report, extracts its text in memory,
     * sends it to Google Gemini for structured patient-friendly explanation,
     * persists the structured explanation in the database (H2/MySQL), and
     * returns JSON with no-store caching headers.
     */
    @PostMapping(value = "/explain-report", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Transactional
    public ResponseEntity<ApiResponse<ReportDTO>> explainReport(
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "includeHinglish", defaultValue = "false") boolean includeHinglish,
            @RequestParam(value = "patientId", required = false) Long patientId,
            @RequestParam(value = "reportId", required = false) Long reportId) {

        String username = requireAuthorizedUser();
        boolean isPatient = authContext.isPatient();

        if (isPatient) {
            Long ownPatientId = authContext.currentPatientId();
            if (patientId != null && !ownPatientId.equals(patientId)) {
                throw new AccessDeniedException("Patients may only analyze their own medical reports.");
            }
            patientId = ownPatientId;
        }

        final Long resolvedPatientId = patientId;
        Patient linkedPatient = null;
        if (resolvedPatientId != null) {
            linkedPatient = patientRepository.findById(resolvedPatientId)
                    .orElseThrow(() -> new ResourceNotFoundException("Patient with ID " + resolvedPatientId + " not found"));
        }

        MedicalReport linkedReport = null;
        if (reportId != null) {
            linkedReport = medicalReportRepository.findById(reportId)
                    .orElseThrow(() -> new ResourceNotFoundException("Medical report with ID " + reportId + " not found"));
            if (isPatient && !authContext.currentPatientId().equals(linkedReport.getPatient().getId())) {
                throw new AccessDeniedException("Patients may only analyze their own medical reports.");
            }
            if (linkedPatient != null && !linkedPatient.getId().equals(linkedReport.getPatient().getId())) {
                throw new BadRequestException("Report and patient ID do not match.");
            }
            if (linkedPatient == null) {
                linkedPatient = linkedReport.getPatient();
            }
        }
        final Patient targetPatient = linkedPatient;

        ReportExtractor.ExtractedReport extracted = reportExtractor.extract(file);
        ReportDTO report = aiService.explainReport(extracted, includeHinglish);

        report.setUploadedBy(username);
        if (targetPatient != null) {
            report.setPatientId(targetPatient.getId());
            report.setPatientName(targetPatient.getPatientName());
        }

        AIReportExplanation saved = saveExplanation(report, targetPatient, linkedReport, username);
        report.setId(saved.getId());

        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .header("Pragma", "no-cache")
                .body(ApiResponse.ok("Medical report analyzed and saved successfully", report));
    }

    /**
     * Lists saved AI report explanations (most recent first), optionally filtered by patientId.
     * Patients are restricted to their own explanations.
     */
    @GetMapping("/reports")
    public ResponseEntity<ApiResponse<List<Map<String, Object>>>> getSavedReports(
            @RequestParam(value = "patientId", required = false) Long patientId) {

        requireAuthorizedUser();
        if (authContext.isPatient()) {
            Long ownId = authContext.currentPatientId();
            if (patientId != null && !ownId.equals(patientId)) {
                throw new AccessDeniedException("Patients may only view their own AI explanations.");
            }
            patientId = ownId;
        }

        List<AIReportExplanation> rows = (patientId != null)
                ? explanationRepository.findByPatientIdOrderByAnalyzedAtDesc(patientId)
                : explanationRepository.findAllByOrderByAnalyzedAtDesc();

        List<Map<String, Object>> summaries = rows.stream()
                .map(this::toSummaryMap)
                .collect(Collectors.toList());

        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .header("Pragma", "no-cache")
                .body(ApiResponse.ok("Saved AI report explanations retrieved", summaries));
    }

    /**
     * Retrieves the full structured explanation for a previously saved report.
     */
    @GetMapping("/reports/{id}")
    public ResponseEntity<ApiResponse<ReportDTO>> getSavedReportById(@PathVariable Long id) {
        requireAuthorizedUser();

        AIReportExplanation entity = explanationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("AI report explanation with ID " + id + " not found"));
        assertExplanationAccess(entity);

        ReportDTO dto = toReportDto(entity);
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .header("Pragma", "no-cache")
                .body(ApiResponse.ok("Saved AI report explanation retrieved", dto));
    }

    /**
     * Deletes a saved AI report explanation record (Admin/Staff only).
     */
    @DeleteMapping("/reports/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','STAFF')")
    @Transactional
    public ResponseEntity<ApiResponse<Void>> deleteSavedReport(@PathVariable Long id) {
        requireAuthorizedUser();

        if (!explanationRepository.existsById(id)) {
            throw new ResourceNotFoundException("AI report explanation with ID " + id + " not found");
        }
        explanationRepository.deleteById(id);

        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(ApiResponse.ok("AI report explanation deleted successfully", null));
    }

    private void assertExplanationAccess(AIReportExplanation entity) {
        if (authContext.isPatient()) {
            Long ownId = authContext.currentPatientId();
            if (entity.getPatient() == null || !ownId.equals(entity.getPatient().getId())) {
                throw new AccessDeniedException("You are not authorized to view another patient's AI explanation.");
            }
        }
    }

    private String requireAuthorizedUser() {
        var user = authContext.currentUser();
        UserRole role = UserRole.parse(user.getRole());
        if (role != UserRole.ADMIN && role != UserRole.STAFF && role != UserRole.PATIENT) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "Access denied. Only ADMIN, STAFF, and PATIENT users may use the AI Report Assistant.");
        }
        return user.getUsername();
    }

    private AIReportExplanation saveExplanation(ReportDTO report, Patient patient,
                                                MedicalReport medicalReport, String username) {
        String explanationJson;
        try {
            explanationJson = objectMapper.writeValueAsString(report);
        } catch (JsonProcessingException ex) {
            log.error("Failed to serialize AI report explanation ({})", ex.getClass().getSimpleName());
            throw new ResponseStatusException(
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "Unable to save the analyzed report explanation."
            );
        }

        AIReportExplanation entity = new AIReportExplanation();
        entity.setPatient(patient);
        entity.setReport(medicalReport);
        entity.setUploadedBy(username);
        entity.setFileName(report.getFileName() != null ? report.getFileName() : "report.pdf");
        entity.setPageCount(report.getPageCount());
        entity.setOutOfRangeCount(report.getOutOfRangeCount());
        entity.setHinglishIncluded(report.isHinglishIncluded());
        entity.setTruncated(report.isTruncated());
        entity.setSummary(report.getSummary() != null ? report.getSummary() : "");
        entity.setPatientFriendlyExplanation(
                report.getPatientFriendlyExplanation() != null ? report.getPatientFriendlyExplanation() : "");
        entity.setHinglishExplanation(report.getHinglishExplanation());
        entity.setExplanationJson(explanationJson);
        entity.setAnalyzedAt(report.getAnalyzedAt() != null ? report.getAnalyzedAt() : LocalDateTime.now());

        return explanationRepository.save(entity);
    }

    private Map<String, Object> toSummaryMap(AIReportExplanation entity) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("id", entity.getId());
        map.put("fileName", entity.getFileName());
        map.put("patientId", entity.getPatient() != null ? entity.getPatient().getId() : null);
        map.put("patientName", entity.getPatient() != null ? entity.getPatient().getPatientName() : null);
        map.put("reportId", entity.getReport() != null ? entity.getReport().getId() : null);
        map.put("uploadedBy", entity.getUploadedBy());
        map.put("summary", entity.getSummary());
        map.put("pageCount", entity.getPageCount());
        map.put("outOfRangeCount", entity.getOutOfRangeCount());
        map.put("hinglishIncluded", entity.isHinglishIncluded());
        map.put("truncated", entity.isTruncated());
        map.put("analyzedAt", entity.getAnalyzedAt());
        return map;
    }

    private ReportDTO toReportDto(AIReportExplanation entity) {
        ReportDTO dto;
        try {
            dto = objectMapper.readValue(entity.getExplanationJson(), ReportDTO.class);
        } catch (JsonProcessingException ex) {
            log.warn("Failed to deserialize saved AI report explanation ID {}", entity.getId());
            dto = new ReportDTO();
            dto.setSummary(entity.getSummary());
            dto.setPatientFriendlyExplanation(entity.getPatientFriendlyExplanation());
            dto.setHinglishExplanation(entity.getHinglishExplanation());
        }
        dto.setId(entity.getId());
        dto.setFileName(entity.getFileName());
        dto.setUploadedBy(entity.getUploadedBy());
        dto.setPageCount(entity.getPageCount());
        dto.setOutOfRangeCount(entity.getOutOfRangeCount());
        dto.setHinglishIncluded(entity.isHinglishIncluded());
        dto.setTruncated(entity.isTruncated());
        dto.setAnalyzedAt(entity.getAnalyzedAt());
        dto.setDisclaimer(ReportDTO.DEFAULT_DISCLAIMER);
        if (entity.getPatient() != null) {
            dto.setPatientId(entity.getPatient().getId());
            dto.setPatientName(entity.getPatient().getPatientName());
        } else {
            dto.setPatientId(null);
            dto.setPatientName(null);
        }
        return dto;
    }
}
