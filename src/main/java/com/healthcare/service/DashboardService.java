package com.healthcare.service;

import com.healthcare.dto.AppointmentDto;
import com.healthcare.dto.DashboardStatsDto;
import com.healthcare.dto.PatientDto;
import com.healthcare.repository.AppointmentRepository;
import com.healthcare.repository.HealthRecordRepository;
import com.healthcare.repository.PatientRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class DashboardService {

    private final PatientRepository patientRepository;
    private final AppointmentRepository appointmentRepository;
    private final HealthRecordRepository healthRecordRepository;
    private final PatientService patientService;
    private final AppointmentService appointmentService;

    public DashboardService(PatientRepository patientRepository,
                            AppointmentRepository appointmentRepository,
                            HealthRecordRepository healthRecordRepository,
                            PatientService patientService,
                            AppointmentService appointmentService) {
        this.patientRepository = patientRepository;
        this.appointmentRepository = appointmentRepository;
        this.healthRecordRepository = healthRecordRepository;
        this.patientService = patientService;
        this.appointmentService = appointmentService;
    }

    public DashboardStatsDto getDashboardStats() {
        long totalPatients = patientRepository.count();
        long totalAppointments = appointmentRepository.count();
        long todayAppointments = appointmentRepository.countByAppointmentDate(LocalDate.now());
        long totalRecords = healthRecordRepository.count();

        long scheduledCount = appointmentRepository.countByStatusIgnoreCase("SCHEDULED");
        long completedCount = appointmentRepository.countByStatusIgnoreCase("COMPLETED");
        long cancelledCount = appointmentRepository.countByStatusIgnoreCase("CANCELLED");

        List<PatientDto> recentPatients = patientRepository.findTop5ByOrderByCreatedAtDesc()
                .stream().map(patientService::mapToDto).collect(Collectors.toList());

        List<AppointmentDto> todayAppointmentList = appointmentService.getTodayAppointments();

        return new DashboardStatsDto(
                totalPatients,
                totalAppointments,
                todayAppointments,
                totalRecords,
                scheduledCount,
                completedCount,
                cancelledCount,
                recentPatients,
                todayAppointmentList
        );
    }
}
