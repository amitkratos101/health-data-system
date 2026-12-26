package com.healthcare.controller;

import com.healthcare.dto.ApiResponse;
import com.healthcare.dto.MedicalReportDto;
import com.healthcare.entity.MedicalReport;
import com.healthcare.security.AuthContext;
import com.healthcare.service.MedicalReportService;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

/**
 * Admin/Staff medical report management. Patients access their own reports
 * through {@link PatientPortalController} and ownership-checked endpoints here.
 */
@RestController
@RequestMapping("/api/reports")
@PreAuthorize("hasAnyRole('ADMIN','STAFF')")
public class MedicalReportController {

    private final MedicalReportService reportService;
    private final AuthContext authContext;

    public MedicalReportController(MedicalReportService reportService, AuthContext authContext) {
        this.reportService = reportService;
        this.authContext = authContext;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<MedicalReportDto>>> getAll(
            @RequestParam(value = "patientId", required = false) Long patientId) {
        return ResponseEntity.ok(ApiResponse.ok("Medical reports retrieved", reportService.getAll(patientId)));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<MedicalReportDto>> getById(@PathVariable Long id) {
        MedicalReport report = reportService.getReportEntity(id);
        authContext.assertPatientAccess(report.getPatient().getId());
        return ResponseEntity.ok(ApiResponse.ok("Medical report retrieved", reportService.toDto(report)));
    }

    @GetMapping("/{id}/download")
    public ResponseEntity<byte[]> download(@PathVariable Long id) {
        MedicalReport report = reportService.getReportEntity(id);
        authContext.assertPatientAccess(report.getPatient().getId());
        return buildDownloadResponse(report, false);
    }

    @GetMapping("/{id}/view")
    public ResponseEntity<byte[]> view(@PathVariable Long id) {
        MedicalReport report = reportService.getReportEntity(id);
        authContext.assertPatientAccess(report.getPatient().getId());
        return buildDownloadResponse(report, true);
    }

    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse<MedicalReportDto>> upload(
            @RequestParam("file") MultipartFile file,
            @RequestParam("patientId") Long patientId,
            @RequestParam(value = "description", required = false) String description) {
        authContext.assertPatientAccess(patientId);
        MedicalReportDto dto = reportService.upload(file, patientId, description, authContext.currentUsername());
        return ResponseEntity.ok(ApiResponse.ok("Medical report uploaded successfully", dto));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> delete(@PathVariable Long id) {
        reportService.delete(id);
        return ResponseEntity.ok(ApiResponse.ok("Medical report deleted successfully", null));
    }

    static ResponseEntity<byte[]> buildDownloadResponse(MedicalReport report, boolean inline) {
        String disposition = (inline ? "inline" : "attachment") + "; filename=\""
                + report.getFileName().replace("\"", "") + "\"";
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, disposition)
                .contentType(MediaType.parseMediaType(report.getContentType()))
                .contentLength(report.getFileData().length)
                .body(report.getFileData());
    }
}
