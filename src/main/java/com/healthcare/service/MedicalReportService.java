package com.healthcare.service;

import com.healthcare.dto.MedicalReportDto;
import com.healthcare.entity.MedicalReport;
import com.healthcare.entity.Patient;
import com.healthcare.exception.BadRequestException;
import com.healthcare.exception.ResourceNotFoundException;
import com.healthcare.repository.MedicalReportRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

/**
 * Validates and stores patient medical reports (PDF, PNG, JPEG, WEBP) in MySQL,
 * and serves them only to authorized users.
 */
@Service
public class MedicalReportService {

    private static final long DEFAULT_MAX_BYTES = 10L * 1024L * 1024L;
    private static final int MAX_FILENAME_LENGTH = 150;

    private final MedicalReportRepository reportRepository;
    private final PatientService patientService;
    private final long maxFileSizeBytes;

    public MedicalReportService(MedicalReportRepository reportRepository,
                                PatientService patientService,
                                @Value("${ai.report.max-file-size-bytes:10485760}") long maxFileSizeBytes) {
        this.reportRepository = reportRepository;
        this.patientService = patientService;
        this.maxFileSizeBytes = maxFileSizeBytes > 0 ? maxFileSizeBytes : DEFAULT_MAX_BYTES;
    }

    @Transactional
    public MedicalReportDto upload(MultipartFile file, Long patientId, String description, String uploadedBy) {
        if (file == null || file.isEmpty()) {
            throw new BadRequestException("Please upload a non-empty medical report file.");
        }
        if (file.getSize() > maxFileSizeBytes) {
            throw new BadRequestException("Uploaded file exceeds the maximum allowed size of "
                    + Math.max(1, maxFileSizeBytes / (1024L * 1024L)) + " MB.");
        }

        String fileName = sanitizeFilename(file.getOriginalFilename());
        String lowerName = fileName.toLowerCase(Locale.ROOT);
        String detectedType = detectFileType(file, lowerName);
        if (detectedType == null) {
            throw new BadRequestException("Unsupported file format. Only PDF, PNG, JPG/JPEG, and WEBP reports are supported.");
        }

        byte[] bytes;
        try {
            bytes = file.getBytes();
        } catch (IOException ex) {
            throw new BadRequestException("Unable to read the uploaded file. Please try again.");
        }

        Patient patient = patientService.getPatientEntity(patientId);
        MedicalReport report = new MedicalReport();
        report.setPatient(patient);
        report.setFileName(fileName);
        report.setReportType(detectedType.equals("application/pdf") ? "PDF" : "IMAGE");
        report.setContentType(detectedType);
        report.setFileSize(bytes.length);
        report.setFileData(bytes);
        report.setDescription(description != null && !description.isBlank() ? description.trim() : null);
        report.setUploadedBy(uploadedBy);

        return toDto(reportRepository.save(report));
    }

    public List<MedicalReportDto> getAll(Long patientId) {
        List<MedicalReport> reports = (patientId != null)
                ? reportRepository.findByPatientIdOrderByUploadedAtDesc(patientId)
                : reportRepository.findAllByOrderByUploadedAtDesc();
        return reports.stream().map(this::toDto).collect(Collectors.toList());
    }

    public MedicalReport getReportEntity(Long id) {
        return reportRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Medical report with ID " + id + " not found"));
    }

    public MedicalReportDto getById(Long id) {
        return toDto(getReportEntity(id));
    }

    @Transactional
    public void delete(Long id) {
        if (!reportRepository.existsById(id)) {
            throw new ResourceNotFoundException("Medical report with ID " + id + " not found");
        }
        reportRepository.deleteById(id);
    }

    public MedicalReportDto toDto(MedicalReport report) {
        MedicalReportDto dto = new MedicalReportDto();
        dto.setId(report.getId());
        dto.setPatientId(report.getPatient().getId());
        dto.setPatientName(report.getPatient().getPatientName());
        dto.setFileName(report.getFileName());
        dto.setContentType(report.getContentType());
        dto.setFileSize(report.getFileSize());
        dto.setReportType(report.getReportType());
        dto.setDescription(report.getDescription());
        dto.setUploadedBy(report.getUploadedBy());
        dto.setUploadedAt(report.getUploadedAt());
        return dto;
    }

    /**
     * Detects the real file type from magic bytes and checks the extension agrees.
     */
    private String detectFileType(MultipartFile file, String lowerName) {
        byte[] header;
        try {
            header = file.getBytes();
        } catch (IOException ex) {
            return null;
        }
        if (header.length < 12) {
            return null;
        }

        if (startsWith(header, "%PDF-".getBytes(java.nio.charset.StandardCharsets.US_ASCII))) {
            return lowerName.endsWith(".pdf") ? "application/pdf" : null;
        }
        if (startsWith(header, new byte[]{(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A})) {
            return (lowerName.endsWith(".png")) ? "image/png" : null;
        }
        if (startsWith(header, new byte[]{(byte) 0xFF, (byte) 0xD8, (byte) 0xFF})) {
            return (lowerName.endsWith(".jpg") || lowerName.endsWith(".jpeg")) ? "image/jpeg" : null;
        }
        if (startsWith(header, "RIFF".getBytes(java.nio.charset.StandardCharsets.US_ASCII))
                && startsWith(java.util.Arrays.copyOfRange(header, 8, 12),
                "WEBP".getBytes(java.nio.charset.StandardCharsets.US_ASCII))) {
            return lowerName.endsWith(".webp") ? "image/webp" : null;
        }
        return null;
    }

    private boolean startsWith(byte[] data, byte[] prefix) {
        if (data.length < prefix.length) {
            return false;
        }
        for (int i = 0; i < prefix.length; i++) {
            if (data[i] != prefix[i]) {
                return false;
            }
        }
        return true;
    }

    private String sanitizeFilename(String original) {
        if (original == null || original.isBlank()) {
            return "medical_report";
        }
        String name = original.replace('\\', '/');
        int idx = name.lastIndexOf('/');
        if (idx >= 0) {
            name = name.substring(idx + 1);
        }
        name = name.replaceAll("[\\p{Cntrl}]", "").trim();
        if (name.isEmpty()) {
            return "medical_report";
        }
        if (name.length() > MAX_FILENAME_LENGTH) {
            int dot = name.lastIndexOf('.');
            String ext = dot >= 0 ? name.substring(dot) : "";
            name = name.substring(0, Math.max(1, MAX_FILENAME_LENGTH - ext.length())) + ext;
        }
        return name;
    }
}
