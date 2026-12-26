package com.healthcare.service;

import com.healthcare.dto.PatientDto;
import com.healthcare.entity.Patient;
import com.healthcare.exception.ResourceNotFoundException;
import com.healthcare.repository.PatientRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class PatientService {

    private final PatientRepository patientRepository;

    public PatientService(PatientRepository patientRepository) {
        this.patientRepository = patientRepository;
    }

    public List<PatientDto> getAllPatients(String search) {
        List<Patient> patients;
        if (search != null && !search.trim().isEmpty()) {
            patients = patientRepository.searchPatients(search.trim());
        } else {
            patients = patientRepository.findAllByOrderByIdDesc();
        }
        return patients.stream().map(this::mapToDto).collect(Collectors.toList());
    }

    public PatientDto getPatientById(Long id) {
        Patient patient = patientRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Patient with ID " + id + " not found"));
        return mapToDto(patient);
    }

    @Transactional
    public PatientDto createPatient(PatientDto dto) {
        Patient patient = new Patient();
        patient.setPatientName(dto.getPatientName().trim());
        patient.setAge(dto.getAge());
        patient.setGender(dto.getGender());
        patient.setPhone(dto.getPhone().trim());
        patient.setEmail(dto.getEmail() != null ? dto.getEmail().trim() : null);
        patient.setAddress(dto.getAddress() != null ? dto.getAddress().trim() : null);

        Patient saved = patientRepository.save(patient);
        return mapToDto(saved);
    }

    @Transactional
    public PatientDto updatePatient(Long id, PatientDto dto) {
        Patient patient = patientRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Patient with ID " + id + " not found"));

        patient.setPatientName(dto.getPatientName().trim());
        patient.setAge(dto.getAge());
        patient.setGender(dto.getGender());
        patient.setPhone(dto.getPhone().trim());
        patient.setEmail(dto.getEmail() != null ? dto.getEmail().trim() : null);
        patient.setAddress(dto.getAddress() != null ? dto.getAddress().trim() : null);

        Patient updated = patientRepository.save(patient);
        return mapToDto(updated);
    }

    @Transactional
    public void deletePatient(Long id) {
        if (!patientRepository.existsById(id)) {
            throw new ResourceNotFoundException("Patient with ID " + id + " not found");
        }
        patientRepository.deleteById(id);
    }

    public Patient getPatientEntity(Long id) {
        return patientRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Patient with ID " + id + " not found"));
    }

    public PatientDto mapToDto(Patient patient) {
        return new PatientDto(
                patient.getId(),
                patient.getPatientName(),
                patient.getAge(),
                patient.getGender(),
                patient.getPhone(),
                patient.getEmail(),
                patient.getAddress(),
                patient.getCreatedAt()
        );
    }
}
