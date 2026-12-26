package com.healthcare.repository;

import com.healthcare.entity.Patient;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface PatientRepository extends JpaRepository<Patient, Long> {

    List<Patient> findByPatientNameContainingIgnoreCase(String patientName);

    @Query("SELECT p FROM Patient p WHERE " +
           "LOWER(p.patientName) LIKE LOWER(CONCAT('%', :keyword, '%')) OR " +
           "LOWER(p.phone) LIKE LOWER(CONCAT('%', :keyword, '%')) OR " +
           "CAST(p.id AS string) = :keyword " +
           "ORDER BY p.id DESC")
    List<Patient> searchPatients(@Param("keyword") String keyword);

    List<Patient> findTop5ByOrderByCreatedAtDesc();

    List<Patient> findAllByOrderByIdDesc();

    List<Patient> findByPhone(String phone);
}
