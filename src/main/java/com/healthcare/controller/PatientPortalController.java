package com.healthcare.controller;

import com.healthcare.dto.ApiResponse;
import com.healthcare.dto.AppointmentDto;
import com.healthcare.dto.HealthRecordDto;
import com.healthcare.dto.MedicalReportDto;
import com.healthcare.dto.PatientDto;
import com.healthcare.entity.MedicalReport;
import com.healthcare.security.AuthContext;
import com.healthcare.service.AppointmentService;
import com.healthcare.service.HealthRecordService;
import com.healthcare.service.MedicalReportService;
import com.healthcare.service.PatientService;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Patient-only portal. Every query is forced to the authenticated user's linked
 * patient ID — URL or parameter tampering cannot expose another patient's data.
 */
@RestController
@RequestMapping("/api/patient")
@PreAuthorize("hasRole('PATIENT')")
public class PatientPortalController {

    private final AuthContext authContext;
    private final PatientService patientService;
    private final HealthRecordService healthRecordService;
    private final AppointmentService appointmentService;
    private final MedicalReportService reportService;

    public PatientPortalController(AuthContext authContext,
                                   PatientService patientService,
                                   HealthRecordService healthRecordService,
                                   AppointmentService appointmentService,
                                   MedicalReportService reportService) {
        this.authContext = authContext;
        this.patientService = patientService;
        this.healthRecordService = healthRecordService;
        this.appointmentService = appointmentService;
        this.reportService = reportService;
    }

    @GetMapping("/profile")
    public ResponseEntity<ApiResponse<PatientDto>> getProfile() {
        return ResponseEntity.ok(ApiResponse.ok("Profile retrieved",
                patientService.getPatientById(authContext.currentPatientId())));
    }

    @PutMapping("/profile")
    public ResponseEntity<ApiResponse<PatientDto>> updateProfile(@RequestBody PatientDto dto) {
        Long ownId = authContext.currentPatientId();
        PatientDto updated = patientService.updatePatient(ownId, dto);
        return ResponseEntity.ok(ApiResponse.ok("Profile updated successfully", updated));
    }

    @GetMapping("/records")
    public ResponseEntity<ApiResponse<List<HealthRecordDto>>> getMyRecords() {
        return ResponseEntity.ok(ApiResponse.ok("Medical history retrieved",
                healthRecordService.getRecordsByPatientId(authContext.currentPatientId())));
    }

    @GetMapping("/records/{id}")
    public ResponseEntity<ApiResponse<HealthRecordDto>> getMyRecord(@PathVariable Long id) {
        HealthRecordDto record = healthRecordService.getRecordById(id);
        if (!authContext.currentPatientId().equals(record.getPatientId())) {
            throw new AccessDeniedException("You are not authorized to access this medical record.");
        }
        return ResponseEntity.ok(ApiResponse.ok("Medical record retrieved", record));
    }

    @GetMapping("/appointments")
    public ResponseEntity<ApiResponse<List<AppointmentDto>>> getMyAppointments() {
        return ResponseEntity.ok(ApiResponse.ok("Appointments retrieved",
                appointmentService.getAppointmentsByPatientId(authContext.currentPatientId())));
    }

    @GetMapping("/reports")
    public ResponseEntity<ApiResponse<List<MedicalReportDto>>> getMyReports() {
        return ResponseEntity.ok(ApiResponse.ok("Medical reports retrieved",
                reportService.getAll(authContext.currentPatientId())));
    }

    @PostMapping(value = "/reports", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse<MedicalReportDto>> uploadMyReport(
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "description", required = false) String description) {
        MedicalReportDto dto = reportService.upload(
                file, authContext.currentPatientId(), description, authContext.currentUsername());
        return new ResponseEntity<>(ApiResponse.ok("Medical report uploaded successfully", dto), HttpStatus.CREATED);
    }

    @GetMapping("/reports/{id}/download")
    public ResponseEntity<byte[]> downloadMyReport(@PathVariable Long id) {
        MedicalReport report = reportService.getReportEntity(id);
        if (!authContext.currentPatientId().equals(report.getPatient().getId())) {
            throw new AccessDeniedException("You are not authorized to access this medical report.");
        }
        return MedicalReportController.buildDownloadResponse(report, false);
    }

    @GetMapping("/reports/{id}/view")
    public ResponseEntity<byte[]> viewMyReport(@PathVariable Long id) {
        MedicalReport report = reportService.getReportEntity(id);
        if (!authContext.currentPatientId().equals(report.getPatient().getId())) {
            throw new AccessDeniedException("You are not authorized to access this medical report.");
        }
        return MedicalReportController.buildDownloadResponse(report, true);
    }

    @GetMapping("/dashboard")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getMyDashboard() {
        Long patientId = authContext.currentPatientId();
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("profile", patientService.getPatientById(patientId));
        data.put("recordCount", healthRecordService.getRecordsByPatientId(patientId).size());
        data.put("appointmentCount", appointmentService.getAppointmentsByPatientId(patientId).size());
        data.put("reportCount", reportService.getAll(patientId).size());
        return ResponseEntity.ok(ApiResponse.ok("Patient dashboard retrieved", data));
    }
}
