package com.healthcare.ai;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.healthcare.controller.AuthController;
import com.healthcare.dto.ApiResponse;
import com.healthcare.entity.AIReportExplanation;
import com.healthcare.entity.Patient;
import com.healthcare.exception.ResourceNotFoundException;
import com.healthcare.repository.AIReportExplanationRepository;
import com.healthcare.repository.PatientRepository;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * REST Controller for the AI Health Report Explainer feature.
 * Restricted strictly to authenticated ADMIN and STAFF users via server-side HttpSession.
 * Structured explanations (never raw PDF bytes) are persisted via JPA (H2 or MySQL).
 */
@RestController
@RequestMapping("/api/ai")
public class AIController {

    private static final Logger log = LoggerFactory.getLogger(AIController.class);
    private static final Set<String> ALLOWED_ROLES = Set.of("ADMIN", "STAFF");

    private final ReportExtractor reportExtractor;
    private final AIService aiService;
    private final AIReportExplanationRepository explanationRepository;
    private final PatientRepository patientRepository;
    private final ObjectMapper objectMapper;

    public AIController(ReportExtractor reportExtractor,
                        AIService aiService,
                        AIReportExplanationRepository explanationRepository,
                        PatientRepository patientRepository,
                        ObjectMapper objectMapper) {
        this.reportExtractor = reportExtractor;
        this.aiService = aiService;
        this.explanationRepository = explanationRepository;
        this.patientRepository = patientRepository;
        this.objectMapper = objectMapper;
    }

    /**
     * Reports whether the Gemini API integration is configured on the server
     * without ever exposing the API key itself.
     */
    @GetMapping("/status")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getStatus(HttpServletRequest request) {
        requireAuthorizedUser(request);

        Map<String, Object> status = new LinkedHashMap<>();
        status.put("configured", aiService.isConfigured());
        status.put("model", aiService.getModel());
        status.put("maxFileSizeMb", reportExtractor.getMaxFileSizeMb());
        status.put("supportedFormat", "PDF");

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
            HttpServletRequest request) {

        String username = requireAuthorizedUser(request);

        Patient linkedPatient = null;
        if (patientId != null) {
            linkedPatient = patientRepository.findById(patientId)
                    .orElseThrow(() -> new ResourceNotFoundException("Patient with ID " + patientId + " not found"));
        }

        ReportExtractor.ExtractedReport extracted = reportExtractor.extract(file);
        ReportDTO report = aiService.explainReport(extracted, includeHinglish);

        report.setUploadedBy(username);
        if (linkedPatient != null) {
            report.setPatientId(linkedPatient.getId());
            report.setPatientName(linkedPatient.getPatientName());
        }

        AIReportExplanation saved = saveExplanation(report, linkedPatient, username);
        report.setId(saved.getId());

        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .header("Pragma", "no-cache")
                .body(ApiResponse.ok("Medical report analyzed and saved successfully", report));
    }

    /**
     * Lists saved AI report explanations (most recent first), optionally filtered by patientId.
     */
    @GetMapping("/reports")
    public ResponseEntity<ApiResponse<List<Map<String, Object>>>> getSavedReports(
            @RequestParam(value = "patientId", required = false) Long patientId,
            HttpServletRequest request) {

        requireAuthorizedUser(request);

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
    public ResponseEntity<ApiResponse<ReportDTO>> getSavedReportById(
            @PathVariable Long id,
            HttpServletRequest request) {

        requireAuthorizedUser(request);

        AIReportExplanation entity = explanationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("AI report explanation with ID " + id + " not found"));

        ReportDTO dto = toReportDto(entity);
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .header("Pragma", "no-cache")
                .body(ApiResponse.ok("Saved AI report explanation retrieved", dto));
    }

    /**
     * Deletes a saved AI report explanation record.
     */
    @DeleteMapping("/reports/{id}")
    @Transactional
    public ResponseEntity<ApiResponse<Void>> deleteSavedReport(
            @PathVariable Long id,
            HttpServletRequest request) {

        requireAuthorizedUser(request);

        if (!explanationRepository.existsById(id)) {
            throw new ResourceNotFoundException("AI report explanation with ID " + id + " not found");
        }
        explanationRepository.deleteById(id);

        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(ApiResponse.ok("AI report explanation deleted successfully", null));
    }

    private AIReportExplanation saveExplanation(ReportDTO report, Patient patient, String username) {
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

    private String requireAuthorizedUser(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session == null) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Authentication required. Please sign in to use the AI Report Assistant."
            );
        }

        Object userIdObj = session.getAttribute(AuthController.SESSION_USER_ID);
        Object roleObj = session.getAttribute(AuthController.SESSION_ROLE);
        Object usernameObj = session.getAttribute(AuthController.SESSION_USERNAME);
        if (userIdObj == null || roleObj == null) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Your session has expired. Please sign in again to continue."
            );
        }

        String role = roleObj.toString().trim().toUpperCase(Locale.ROOT);
        if (!ALLOWED_ROLES.contains(role)) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Access denied. Only ADMIN and STAFF users are authorized to analyze medical reports."
            );
        }

        return usernameObj != null ? usernameObj.toString() : "staff";
    }
}
