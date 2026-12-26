package com.healthcare.ai;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Structured Data Transfer Object representing the AI-generated,
 * patient-friendly explanation of an uploaded medical report.
 *
 * <p>All outputs are informational only and never constitute a medical diagnosis
 * or prescription.</p>
 */
public class ReportDTO {

    public static final String DEFAULT_DISCLAIMER =
            "Informational Notice: This AI-generated explanation is intended solely to help you " +
            "understand the language and values printed in your report. It is NOT a medical diagnosis, " +
            "does NOT prescribe or change any medication, and does NOT replace professional medical advice " +
            "from a qualified healthcare provider. Values outside a reference range do not automatically " +
            "indicate a disease—please consult your doctor to interpret these results in the context of " +
            "your full medical history.";

    private Long id;
    private Long patientId;
    private String patientName;
    private String uploadedBy;
    private String fileName;
    private boolean hinglishIncluded;
    private String summary;
    private String patientFriendlyExplanation;
    private String hinglishExplanation;
    private List<ParameterExplanation> parameters = new ArrayList<>();
    private List<String> referenceRangeAlerts = new ArrayList<>();
    private List<MedicalTermExplanation> medicalTerms = new ArrayList<>();
    private List<String> doctorDiscussionPoints = new ArrayList<>();
    private String disclaimer = DEFAULT_DISCLAIMER;
    private String modelUsed;
    private LocalDateTime analyzedAt;
    private int pageCount;
    private int extractedCharCount;
    private int outOfRangeCount;
    private boolean truncated;

    public ReportDTO() {
        this.analyzedAt = LocalDateTime.now();
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getPatientId() {
        return patientId;
    }

    public void setPatientId(Long patientId) {
        this.patientId = patientId;
    }

    public String getPatientName() {
        return patientName;
    }

    public void setPatientName(String patientName) {
        this.patientName = patientName;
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

    public boolean isHinglishIncluded() {
        return hinglishIncluded;
    }

    public void setHinglishIncluded(boolean hinglishIncluded) {
        this.hinglishIncluded = hinglishIncluded;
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

    public List<ParameterExplanation> getParameters() {
        return parameters;
    }

    public void setParameters(List<ParameterExplanation> parameters) {
        this.parameters = parameters != null ? parameters : new ArrayList<>();
    }

    public List<String> getReferenceRangeAlerts() {
        return referenceRangeAlerts;
    }

    public void setReferenceRangeAlerts(List<String> referenceRangeAlerts) {
        this.referenceRangeAlerts = referenceRangeAlerts != null ? referenceRangeAlerts : new ArrayList<>();
    }

    public List<MedicalTermExplanation> getMedicalTerms() {
        return medicalTerms;
    }

    public void setMedicalTerms(List<MedicalTermExplanation> medicalTerms) {
        this.medicalTerms = medicalTerms != null ? medicalTerms : new ArrayList<>();
    }

    public List<String> getDoctorDiscussionPoints() {
        return doctorDiscussionPoints;
    }

    public void setDoctorDiscussionPoints(List<String> doctorDiscussionPoints) {
        this.doctorDiscussionPoints = doctorDiscussionPoints != null ? doctorDiscussionPoints : new ArrayList<>();
    }

    public String getDisclaimer() {
        return disclaimer;
    }

    public void setDisclaimer(String disclaimer) {
        this.disclaimer = (disclaimer != null && !disclaimer.isBlank()) ? disclaimer : DEFAULT_DISCLAIMER;
    }

    public String getModelUsed() {
        return modelUsed;
    }

    public void setModelUsed(String modelUsed) {
        this.modelUsed = modelUsed;
    }

    public LocalDateTime getAnalyzedAt() {
        return analyzedAt;
    }

    public void setAnalyzedAt(LocalDateTime analyzedAt) {
        this.analyzedAt = analyzedAt;
    }

    public int getPageCount() {
        return pageCount;
    }

    public void setPageCount(int pageCount) {
        this.pageCount = pageCount;
    }

    public int getExtractedCharCount() {
        return extractedCharCount;
    }

    public void setExtractedCharCount(int extractedCharCount) {
        this.extractedCharCount = extractedCharCount;
    }

    public int getOutOfRangeCount() {
        return outOfRangeCount;
    }

    public void setOutOfRangeCount(int outOfRangeCount) {
        this.outOfRangeCount = outOfRangeCount;
    }

    public boolean isTruncated() {
        return truncated;
    }

    public void setTruncated(boolean truncated) {
        this.truncated = truncated;
    }

    /**
     * Explanation of a single lab or clinical parameter extracted from the report.
     */
    public static class ParameterExplanation {
        private String name;
        private String value;
        private String unit;
        private String referenceRange;
        private String status; // WITHIN_RANGE, LOW, HIGH, ABNORMAL, NOT_SPECIFIED
        private String simpleExplanation;
        private boolean outOfRange;

        public ParameterExplanation() {
        }

        public ParameterExplanation(String name, String value, String unit, String referenceRange,
                                    String status, String simpleExplanation, boolean outOfRange) {
            this.name = name;
            this.value = value;
            this.unit = unit;
            this.referenceRange = referenceRange;
            this.status = status;
            this.simpleExplanation = simpleExplanation;
            this.outOfRange = outOfRange;
        }

        public String getName() {
            return name;
        }

        public void setName(String name) {
            this.name = name;
        }

        public String getValue() {
            return value;
        }

        public void setValue(String value) {
            this.value = value;
        }

        public String getUnit() {
            return unit;
        }

        public void setUnit(String unit) {
            this.unit = unit;
        }

        public String getReferenceRange() {
            return referenceRange;
        }

        public void setReferenceRange(String referenceRange) {
            this.referenceRange = referenceRange;
        }

        public String getStatus() {
            return status;
        }

        public void setStatus(String status) {
            this.status = status;
        }

        public String getSimpleExplanation() {
            return simpleExplanation;
        }

        public void setSimpleExplanation(String simpleExplanation) {
            this.simpleExplanation = simpleExplanation;
        }

        public boolean isOutOfRange() {
            return outOfRange;
        }

        public void setOutOfRange(boolean outOfRange) {
            this.outOfRange = outOfRange;
        }
    }

    /**
     * Plain-English definition for a medical term appearing in the report.
     */
    public static class MedicalTermExplanation {
        private String term;
        private String simpleMeaning;

        public MedicalTermExplanation() {
        }

        public MedicalTermExplanation(String term, String simpleMeaning) {
            this.term = term;
            this.simpleMeaning = simpleMeaning;
        }

        public String getTerm() {
            return term;
        }

        public void setTerm(String term) {
            this.term = term;
        }

        public String getSimpleMeaning() {
            return simpleMeaning;
        }

        public void setSimpleMeaning(String simpleMeaning) {
            this.simpleMeaning = simpleMeaning;
        }
    }
}
