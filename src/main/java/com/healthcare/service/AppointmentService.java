package com.healthcare.service;

import com.healthcare.dto.AppointmentDto;
import com.healthcare.dto.CalendarEventDto;
import com.healthcare.entity.Appointment;
import com.healthcare.entity.Patient;
import com.healthcare.exception.AppointmentConflictException;
import com.healthcare.exception.BadRequestException;
import com.healthcare.exception.ResourceNotFoundException;
import com.healthcare.repository.AppointmentRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class AppointmentService {

    private final AppointmentRepository appointmentRepository;
    private final PatientService patientService;

    public AppointmentService(AppointmentRepository appointmentRepository, PatientService patientService) {
        this.appointmentRepository = appointmentRepository;
        this.patientService = patientService;
    }

    public List<AppointmentDto> getAllAppointments() {
        return appointmentRepository.findAllByOrderByAppointmentDateAscAppointmentTimeAsc()
                .stream().map(this::mapToDto).collect(Collectors.toList());
    }

    public List<AppointmentDto> getTodayAppointments() {
        return appointmentRepository.findByAppointmentDateOrderByAppointmentTimeAsc(LocalDate.now())
                .stream().map(this::mapToDto).collect(Collectors.toList());
    }

    public List<AppointmentDto> getAppointmentsByPatientId(Long patientId) {
        return appointmentRepository.findByPatientIdOrderByAppointmentDateDesc(patientId)
                .stream().map(this::mapToDto).collect(Collectors.toList());
    }

    public AppointmentDto getAppointmentById(Long id) {
        Appointment appointment = appointmentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Appointment with ID " + id + " not found"));
        return mapToDto(appointment);
    }

    /**
     * Converts appointments into FullCalendar.js format.
     */
    public List<CalendarEventDto> getCalendarEvents() {
        return appointmentRepository.findAll().stream().map(appointment -> {
            LocalDate date = appointment.getAppointmentDate();
            LocalTime time = appointment.getAppointmentTime();
            LocalDateTime startDateTime = LocalDateTime.of(date, time);
            LocalDateTime endDateTime = startDateTime.plusMinutes(30);

            String status = appointment.getStatus() != null ? appointment.getStatus().toUpperCase() : "SCHEDULED";
            String bgColor;
            String borderColor;
            String textColor = "#ffffff";

            switch (status) {
                case "COMPLETED":
                    bgColor = "#198754"; // Bootstrap Success Green
                    borderColor = "#157347";
                    break;
                case "CANCELLED":
                    bgColor = "#dc3545"; // Bootstrap Danger Red
                    borderColor = "#b02a37";
                    break;
                case "SCHEDULED":
                default:
                    bgColor = "#0d6efd"; // Bootstrap Primary Blue
                    borderColor = "#0b5ed7";
                    break;
            }

            Map<String, Object> props = new HashMap<>();
            props.put("patientId", appointment.getPatient().getId());
            props.put("patientName", appointment.getPatient().getPatientName());
            props.put("patientPhone", appointment.getPatient().getPhone());
            props.put("status", status);
            props.put("time", time.toString());
            props.put("description", appointment.getDescription() != null ? appointment.getDescription() : "");

            String title = appointment.getPatient().getPatientName() + " (" + time + ") - " + status;

            return new CalendarEventDto(
                    String.valueOf(appointment.getId()),
                    title,
                    startDateTime.toString(),
                    endDateTime.toString(),
                    bgColor,
                    borderColor,
                    textColor,
                    props
            );
        }).collect(Collectors.toList());
    }

    @Transactional
    public AppointmentDto createAppointment(AppointmentDto dto) {
        // Validate conflict
        boolean hasConflict = appointmentRepository.existsConflictingAppointment(
                dto.getAppointmentDate(),
                dto.getAppointmentTime(),
                null
        );

        if (hasConflict) {
            throw new AppointmentConflictException(
                    "Scheduling conflict: A non-cancelled appointment already exists on " +
                    dto.getAppointmentDate() + " at " + dto.getAppointmentTime() +
                    ". Please choose another time slot."
            );
        }

        Patient patient = patientService.getPatientEntity(dto.getPatientId());

        String status = dto.getStatus() != null && !dto.getStatus().trim().isEmpty() ?
                dto.getStatus().toUpperCase().trim() : "SCHEDULED";

        Appointment appointment = new Appointment();
        appointment.setPatient(patient);
        appointment.setAppointmentDate(dto.getAppointmentDate());
        appointment.setAppointmentTime(dto.getAppointmentTime());
        appointment.setStatus(status);
        appointment.setDescription(dto.getDescription() != null ? dto.getDescription().trim() : null);

        Appointment saved = appointmentRepository.save(appointment);
        return mapToDto(saved);
    }

    @Transactional
    public AppointmentDto updateAppointment(Long id, AppointmentDto dto) {
        Appointment appointment = appointmentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Appointment with ID " + id + " not found"));

        // Validate conflict (excluding current appointment)
        boolean hasConflict = appointmentRepository.existsConflictingAppointment(
                dto.getAppointmentDate(),
                dto.getAppointmentTime(),
                id
        );

        if (hasConflict) {
            throw new AppointmentConflictException(
                    "Scheduling conflict: Another active appointment already exists on " +
                    dto.getAppointmentDate() + " at " + dto.getAppointmentTime() + "."
            );
        }

        Patient patient = patientService.getPatientEntity(dto.getPatientId());
        appointment.setPatient(patient);
        appointment.setAppointmentDate(dto.getAppointmentDate());
        appointment.setAppointmentTime(dto.getAppointmentTime());
        if (dto.getStatus() != null && !dto.getStatus().trim().isEmpty()) {
            appointment.setStatus(dto.getStatus().toUpperCase().trim());
        }
        appointment.setDescription(dto.getDescription() != null ? dto.getDescription().trim() : null);

        Appointment updated = appointmentRepository.save(appointment);
        return mapToDto(updated);
    }

    @Transactional
    public AppointmentDto updateStatus(Long id, String newStatus) {
        if (newStatus == null || newStatus.trim().isEmpty()) {
            throw new BadRequestException("Status cannot be empty");
        }
        String normalizedStatus = newStatus.trim().toUpperCase();
        if (!normalizedStatus.equals("SCHEDULED") && !normalizedStatus.equals("COMPLETED") && !normalizedStatus.equals("CANCELLED")) {
            throw new BadRequestException("Invalid status. Allowed values: SCHEDULED, COMPLETED, CANCELLED");
        }

        Appointment appointment = appointmentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Appointment with ID " + id + " not found"));

        appointment.setStatus(normalizedStatus);
        Appointment updated = appointmentRepository.save(appointment);
        return mapToDto(updated);
    }

    @Transactional
    public void deleteAppointment(Long id) {
        if (!appointmentRepository.existsById(id)) {
            throw new ResourceNotFoundException("Appointment with ID " + id + " not found");
        }
        appointmentRepository.deleteById(id);
    }

    public AppointmentDto mapToDto(Appointment appointment) {
        return new AppointmentDto(
                appointment.getId(),
                appointment.getPatient().getId(),
                appointment.getPatient().getPatientName(),
                appointment.getPatient().getPhone(),
                appointment.getAppointmentDate(),
                appointment.getAppointmentTime(),
                appointment.getStatus(),
                appointment.getDescription()
        );
    }
}
