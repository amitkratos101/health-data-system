package com.healthcare.repository;

import com.healthcare.entity.AIReportExplanation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface AIReportExplanationRepository extends JpaRepository<AIReportExplanation, Long> {

    List<AIReportExplanation> findAllByOrderByAnalyzedAtDesc();

    List<AIReportExplanation> findByPatientIdOrderByAnalyzedAtDesc(Long patientId);
}
