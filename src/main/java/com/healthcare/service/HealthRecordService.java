package com.healthcare.service;

import com.healthcare.dto.HealthRecordDto;
import com.healthcare.entity.HealthRecord;
import com.healthcare.entity.Patient;
import com.healthcare.exception.ResourceNotFoundException;
import com.healthcare.repository.HealthRecordRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class HealthRecordService {

    private final HealthRecordRepository healthRecordRepository;
    private final PatientService patientService;

    public HealthRecordService(HealthRecordRepository healthRecordRepository, PatientService patientService) {
        this.healthRecordRepository = healthRecordRepository;
        this.patientService = patientService;
    }

    public List<HealthRecordDto> getAllRecords() {
        return healthRecordRepository.findAllByOrderByVisitDateDescCreatedAtDesc()
                .stream().map(this::mapToDto).collect(Collectors.toList());
    }

    public HealthRecordDto getRecordById(Long id) {
        HealthRecord record = healthRecordRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Health record with ID " + id + " not found"));
        return mapToDto(record);
    }

    public List<HealthRecordDto> getRecordsByPatientId(Long patientId) {
        patientService.getPatientEntity(patientId); // ensures patient exists
        return healthRecordRepository.findByPatientIdOrderByVisitDateDescCreatedAtDesc(patientId)
                .stream().map(this::mapToDto).collect(Collectors.toList());
    }

    @Transactional
    public HealthRecordDto createRecord(HealthRecordDto dto) {
        Patient patient = patientService.getPatientEntity(dto.getPatientId());

        HealthRecord record = new HealthRecord();
        record.setPatient(patient);
        record.setVisitDate(dto.getVisitDate());
        record.setMedicalNotes(dto.getMedicalNotes().trim());

        HealthRecord saved = healthRecordRepository.save(record);
        return mapToDto(saved);
    }

    @Transactional
    public HealthRecordDto updateRecord(Long id, HealthRecordDto dto) {
        HealthRecord record = healthRecordRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Health record with ID " + id + " not found"));

        if (dto.getPatientId() != null && !dto.getPatientId().equals(record.getPatient().getId())) {
            Patient patient = patientService.getPatientEntity(dto.getPatientId());
            record.setPatient(patient);
        }

        record.setVisitDate(dto.getVisitDate());
        record.setMedicalNotes(dto.getMedicalNotes().trim());

        HealthRecord updated = healthRecordRepository.save(record);
        return mapToDto(updated);
    }

    @Transactional
    public void deleteRecord(Long id) {
        if (!healthRecordRepository.existsById(id)) {
            throw new ResourceNotFoundException("Health record with ID " + id + " not found");
        }
        healthRecordRepository.deleteById(id);
    }

    public HealthRecordDto mapToDto(HealthRecord record) {
        return new HealthRecordDto(
                record.getId(),
                record.getPatient().getId(),
                record.getPatient().getPatientName(),
                record.getPatient().getPhone(),
                record.getVisitDate(),
                record.getMedicalNotes(),
                record.getCreatedAt()
        );
    }
}
