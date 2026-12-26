package com.healthcare.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDateTime;

/**
 * Persisted AI-generated explanation for an uploaded medical report PDF.
 *
 * <p>Works identically with both H2 and MySQL profiles via Spring Data JPA.
 * Raw PDF files and raw extracted report text are NOT stored—only the
 * structured educational explanation JSON and summary metadata.</p>
 */
@Entity
@Table(name = "ai_report_explanations")
public class AIReportExplanation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "patient_id", nullable = true)
    private Patient patient;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "report_id", nullable = true)
    private MedicalReport report;

    @Column(name = "uploaded_by", length = 50)
    private String uploadedBy;

    @NotBlank(message = "File name is required")
    @Column(name = "file_name", nullable = false, length = 255)
    private String fileName;

    @Column(name = "page_count", nullable = false)
    private int pageCount;

    @Column(name = "out_of_range_count", nullable = false)
    private int outOfRangeCount;

    @Column(name = "hinglish_included", nullable = false)
    private boolean hinglishIncluded;

    @Column(name = "truncated", nullable = false)
    private boolean truncated;

    @NotBlank(message = "Summary is required")
    @Lob
    @Column(name = "summary", nullable = false, columnDefinition = "TEXT")
    private String summary;

    @NotBlank(message = "Patient-friendly explanation is required")
    @Lob
    @Column(name = "patient_friendly_explanation", nullable = false, columnDefinition = "TEXT")
    private String patientFriendlyExplanation;

    @Lob
    @Column(name = "hinglish_explanation", columnDefinition = "TEXT")
    private String hinglishExplanation;

    @NotBlank(message = "Explanation JSON payload is required")
    @Lob
    @Column(name = "explanation_json", nullable = false, columnDefinition = "LONGTEXT")
    private String explanationJson;

    @NotNull(message = "Analyzed timestamp is required")
    @Column(name = "analyzed_at", nullable = false)
    private LocalDateTime analyzedAt;

    @PrePersist
    protected void onCreate() {
        if (this.analyzedAt == null) {
            this.analyzedAt = LocalDateTime.now();
        }
    }

    public AIReportExplanation() {
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Patient getPatient() {
        return patient;
    }

    public void setPatient(Patient patient) {
        this.patient = patient;
    }

    public MedicalReport getReport() {
        return report;
    }

    public void setReport(MedicalReport report) {
        this.report = report;
    }

    public String getUploadedBy() {
        return uploadedBy;
    }

    public void setUploadedBy(String uploadedBy) {
        this.uploadedBy = uploadedBy;
    }

    public String getFileName() {
        return fileName;
    }

    public void setFileName(String fileName) {
        this.fileName = fileName;
    }

    public int getPageCount() {
        return pageCount;
    }

    public void setPageCount(int pageCount) {
        this.pageCount = pageCount;
    }

    public int getOutOfRangeCount() {
        return outOfRangeCount;
    }

    public void setOutOfRangeCount(int outOfRangeCount) {
        this.outOfRangeCount = outOfRangeCount;
    }

    public boolean isHinglishIncluded() {
        return hinglishIncluded;
    }

    public void setHinglishIncluded(boolean hinglishIncluded) {
        this.hinglishIncluded = hinglishIncluded;
    }

    public boolean isTruncated() {
        return truncated;
    }

    public void setTruncated(boolean truncated) {
        this.truncated = truncated;
    }

    public String getSummary() {
        return summary;
    }

    public void setSummary(String summary) {
        this.summary = summary;
    }

    public String getPatientFriendlyExplanation() {
        return patientFriendlyExplanation;
    }

    public void setPatientFriendlyExplanation(String patientFriendlyExplanation) {
        this.patientFriendlyExplanation = patientFriendlyExplanation;
    }

    public String getHinglishExplanation() {
        return hinglishExplanation;
    }

    public void setHinglishExplanation(String hinglishExplanation) {
        this.hinglishExplanation = hinglishExplanation;
    }

    public String getExplanationJson() {
        return explanationJson;
    }

    public void setExplanationJson(String explanationJson) {
        this.explanationJson = explanationJson;
    }

    public LocalDateTime getAnalyzedAt() {
        return analyzedAt;
    }

    public void setAnalyzedAt(LocalDateTime analyzedAt) {
        this.analyzedAt = analyzedAt;
    }
}
