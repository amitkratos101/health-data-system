package com.healthcare.controller;

import com.healthcare.dto.ApiResponse;
import com.healthcare.dto.AppointmentDto;
import com.healthcare.dto.CalendarEventDto;
import com.healthcare.service.AppointmentService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/appointments")
@PreAuthorize("hasAnyRole('ADMIN','STAFF')")
public class AppointmentController {

    private final AppointmentService appointmentService;

    public AppointmentController(AppointmentService appointmentService) {
        this.appointmentService = appointmentService;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<AppointmentDto>>> getAllAppointments() {
        List<AppointmentDto> appointments = appointmentService.getAllAppointments();
        return ResponseEntity.ok(ApiResponse.ok("Appointments retrieved successfully", appointments));
    }

    @GetMapping("/today")
    public ResponseEntity<ApiResponse<List<AppointmentDto>>> getTodayAppointments() {
        List<AppointmentDto> appointments = appointmentService.getTodayAppointments();
        return ResponseEntity.ok(ApiResponse.ok("Today's appointments retrieved", appointments));
    }

    @GetMapping("/calendar")
    public ResponseEntity<List<CalendarEventDto>> getCalendarEvents() {
        // Direct event array for FullCalendar JSON feed consumption
        List<CalendarEventDto> events = appointmentService.getCalendarEvents();
        return ResponseEntity.ok(events);
    }

    @GetMapping("/patient/{patientId}")
    public ResponseEntity<ApiResponse<List<AppointmentDto>>> getAppointmentsByPatient(@PathVariable Long patientId) {
        List<AppointmentDto> appointments = appointmentService.getAppointmentsByPatientId(patientId);
        return ResponseEntity.ok(ApiResponse.ok("Patient appointments retrieved", appointments));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<AppointmentDto>> getAppointmentById(@PathVariable Long id) {
        AppointmentDto appointment = appointmentService.getAppointmentById(id);
        return ResponseEntity.ok(ApiResponse.ok("Appointment details retrieved", appointment));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<AppointmentDto>> createAppointment(@Valid @RequestBody AppointmentDto dto) {
        AppointmentDto created = appointmentService.createAppointment(dto);
        return new ResponseEntity<>(ApiResponse.ok("Appointment booked successfully", created), HttpStatus.CREATED);
    }

    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<AppointmentDto>> updateAppointment(
            @PathVariable Long id,
            @Valid @RequestBody AppointmentDto dto) {
        AppointmentDto updated = appointmentService.updateAppointment(id, dto);
        return ResponseEntity.ok(ApiResponse.ok("Appointment updated successfully", updated));
    }

    @PatchMapping("/{id}/status")
    public ResponseEntity<ApiResponse<AppointmentDto>> updateAppointmentStatus(
            @PathVariable Long id,
            @RequestBody Map<String, String> statusBody) {
        String newStatus = statusBody.get("status");
        AppointmentDto updated = appointmentService.updateStatus(id, newStatus);
        return ResponseEntity.ok(ApiResponse.ok("Appointment status updated", updated));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteAppointment(@PathVariable Long id) {
        appointmentService.deleteAppointment(id);
        return ResponseEntity.ok(ApiResponse.ok("Appointment deleted/cancelled successfully", null));
    }
}
