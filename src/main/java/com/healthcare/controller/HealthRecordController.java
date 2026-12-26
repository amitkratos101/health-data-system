package com.healthcare.controller;

import com.healthcare.dto.ApiResponse;
import com.healthcare.dto.HealthRecordDto;
import com.healthcare.service.HealthRecordService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/records")
@PreAuthorize("hasAnyRole('ADMIN','STAFF')")
public class HealthRecordController {

    private final HealthRecordService healthRecordService;

    public HealthRecordController(HealthRecordService healthRecordService) {
        this.healthRecordService = healthRecordService;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<HealthRecordDto>>> getAllRecords() {
        List<HealthRecordDto> records = healthRecordService.getAllRecords();
        return ResponseEntity.ok(ApiResponse.ok("Health records retrieved successfully", records));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<HealthRecordDto>> getRecordById(@PathVariable Long id) {
        HealthRecordDto record = healthRecordService.getRecordById(id);
        return ResponseEntity.ok(ApiResponse.ok("Health record retrieved", record));
    }

    @GetMapping("/patient/{patientId}")
    public ResponseEntity<ApiResponse<List<HealthRecordDto>>> getRecordsByPatientId(@PathVariable Long patientId) {
        List<HealthRecordDto> records = healthRecordService.getRecordsByPatientId(patientId);
        return ResponseEntity.ok(ApiResponse.ok("Patient visit history retrieved", records));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<HealthRecordDto>> createRecord(@Valid @RequestBody HealthRecordDto dto) {
        HealthRecordDto created = healthRecordService.createRecord(dto);
        return new ResponseEntity<>(ApiResponse.ok("Health record added successfully", created), HttpStatus.CREATED);
    }

    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<HealthRecordDto>> updateRecord(
            @PathVariable Long id,
            @Valid @RequestBody HealthRecordDto dto) {
        HealthRecordDto updated = healthRecordService.updateRecord(id, dto);
        return ResponseEntity.ok(ApiResponse.ok("Health record updated successfully", updated));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteRecord(@PathVariable Long id) {
        healthRecordService.deleteRecord(id);
        return ResponseEntity.ok(ApiResponse.ok("Health record deleted successfully", null));
    }
}
