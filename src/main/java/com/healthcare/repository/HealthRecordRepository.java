package com.healthcare.repository;

import com.healthcare.entity.HealthRecord;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface HealthRecordRepository extends JpaRepository<HealthRecord, Long> {

    List<HealthRecord> findByPatientIdOrderByVisitDateDescCreatedAtDesc(Long patientId);

    List<HealthRecord> findAllByOrderByVisitDateDescCreatedAtDesc();

    List<HealthRecord> findTop5ByOrderByCreatedAtDesc();
}
