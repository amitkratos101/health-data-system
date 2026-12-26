package com.healthcare.ai;

import com.healthcare.exception.BadRequestException;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.encryption.InvalidPasswordException;
import org.apache.pdfbox.text.PDFTextStripper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Set;

/**
 * Validates uploaded PDF medical reports and extracts readable text using Apache PDFBox.
 *
 * <p>Privacy note: Never logs extracted PDF contents or patient-identifiable data.</p>
 */
@Component
public class ReportExtractor {

    private static final Logger log = LoggerFactory.getLogger(ReportExtractor.class);

    private static final byte[] PDF_MAGIC_BYTES = "%PDF-".getBytes(StandardCharsets.US_ASCII);
    private static final Set<String> ALLOWED_CONTENT_TYPES = Set.of(
            "application/pdf",
            "application/x-pdf",
            "application/octet-stream"
    );
    private static final int MAX_FILENAME_LENGTH = 150;

    private final long maxFileSizeBytes;
    private final int maxExtractedChars;

    public ReportExtractor(
            @Value("${ai.report.max-file-size-bytes:10485760}") long maxFileSizeBytes,
            @Value("${ai.report.max-extracted-chars:25000}") int maxExtractedChars) {
        this.maxFileSizeBytes = maxFileSizeBytes > 0 ? maxFileSizeBytes : 10L * 1024L * 1024L;
        this.maxExtractedChars = maxExtractedChars > 0 ? maxExtractedChars : 25_000;
    }

    public long getMaxFileSizeBytes() {
        return maxFileSizeBytes;
    }

    public int getMaxFileSizeMb() {
        return (int) Math.max(1, maxFileSizeBytes / (1024L * 1024L));
    }

    /**
     * Validates the uploaded MultipartFile and extracts text from the PDF in memory.
     * Uploaded bytes are never written to disk.
     */
    public ExtractedReport extract(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BadRequestException("Please upload a non-empty PDF medical report.");
        }

        if (file.getSize() > maxFileSizeBytes) {
            throw new BadRequestException(
                    "Uploaded file exceeds the maximum allowed size of " + getMaxFileSizeMb() + " MB.");
        }

        String sanitizedName = sanitizeFilename(file.getOriginalFilename());
        if (!sanitizedName.toLowerCase(Locale.ROOT).endsWith(".pdf")) {
            throw new BadRequestException("Invalid file format. Only PDF (.pdf) medical reports are supported.");
        }

        String contentType = file.getContentType();
        if (contentType != null && !contentType.isBlank()) {
            String normalizedType = contentType.split(";")[0].trim().toLowerCase(Locale.ROOT);
            if (!ALLOWED_CONTENT_TYPES.contains(normalizedType)) {
                throw new BadRequestException("Invalid file content type. Please upload a valid PDF document.");
            }
        }

        byte[] bytes;
        try {
            bytes = file.getBytes();
        } catch (IOException ex) {
            log.warn("Failed to read uploaded PDF bytes ({})", ex.getClass().getSimpleName());
            throw new BadRequestException("Unable to read the uploaded file. Please try uploading it again.");
        }

        if (!hasPdfHeader(bytes)) {
            throw new BadRequestException("The uploaded file does not appear to be a valid PDF document.");
        }

        try (PDDocument document = Loader.loadPDF(bytes)) {
            if (document.isEncrypted()) {
                throw new BadRequestException(
                        "This PDF is password-protected or encrypted. Please upload an unlocked PDF copy.");
            }

            int pageCount = document.getNumberOfPages();
            if (pageCount == 0) {
                throw new BadRequestException("The uploaded PDF contains no pages.");
            }

            PDFTextStripper stripper = new PDFTextStripper();
            stripper.setSortByPosition(true);
            String rawText = stripper.getText(document);
            String normalizedText = normalizeText(rawText);

            if (normalizedText.isBlank()) {
                throw new BadRequestException(
                        "No readable text was found in this PDF. It may be empty or a scanned image-only report.");
            }

            int originalLength = normalizedText.length();
            boolean truncated = false;
            String finalText = normalizedText;
            if (originalLength > maxExtractedChars) {
                finalText = normalizedText.substring(0, maxExtractedChars);
                truncated = true;
            }

            return new ExtractedReport(sanitizedName, finalText, pageCount, originalLength, truncated);
        } catch (InvalidPasswordException ex) {
            throw new BadRequestException(
                    "This PDF is password-protected. Please upload an unlocked PDF copy.");
        } catch (BadRequestException ex) {
            throw ex;
        } catch (IOException ex) {
            log.warn("PDF parsing failed ({})", ex.getClass().getSimpleName());
            throw new BadRequestException(
                    "Could not read this PDF file. It may be corrupted or formatted unexpectedly.");
        }
    }

    private boolean hasPdfHeader(byte[] bytes) {
        if (bytes == null || bytes.length < PDF_MAGIC_BYTES.length) {
            return false;
        }
        for (int i = 0; i < PDF_MAGIC_BYTES.length; i++) {
            if (bytes[i] != PDF_MAGIC_BYTES[i]) {
                return false;
            }
        }
        return true;
    }

    private String sanitizeFilename(String originalFilename) {
        if (originalFilename == null || originalFilename.isBlank()) {
            return "";
        }
        String name = originalFilename.replace('\\', '/');
        int lastSlash = name.lastIndexOf('/');
        if (lastSlash >= 0) {
            name = name.substring(lastSlash + 1);
        }
        // Strip control characters and keep display-safe characters
        name = name.replaceAll("[\\p{Cntrl}]", "").trim();
        if (name.length() > MAX_FILENAME_LENGTH) {
            String lower = name.toLowerCase(Locale.ROOT);
            String ext = lower.endsWith(".pdf") ? ".pdf" : "";
            name = name.substring(0, MAX_FILENAME_LENGTH - ext.length()) + ext;
        }
        return name;
    }

    private String normalizeText(String rawText) {
        if (rawText == null) {
            return "";
        }
        String cleaned = rawText
                .replace("\u0000", "")
                .replace("\r\n", "\n")
                .replace('\r', '\n');

        StringBuilder sb = new StringBuilder(cleaned.length());
        int blankLines = 0;
        for (String line : cleaned.split("\n")) {
            String trimmed = line.replaceAll("[\\t ]+", " ").trim();
            if (trimmed.isEmpty()) {
                blankLines++;
                if (blankLines <= 1 && sb.length() > 0) {
                    sb.append('\n');
                }
            } else {
                blankLines = 0;
                sb.append(trimmed).append('\n');
            }
        }
        return sb.toString().trim();
    }

    /**
     * Immutable container for validated PDF extraction output.
     */
    public record ExtractedReport(
            String fileName,
            String text,
            int pageCount,
            int originalCharCount,
            boolean truncated
    ) {
    }
}
