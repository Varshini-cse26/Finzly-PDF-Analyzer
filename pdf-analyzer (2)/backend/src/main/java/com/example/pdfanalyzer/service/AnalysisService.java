package com.example.pdfanalyzer.service;

import com.example.pdfanalyzer.dto.AnalysisResponse;
import com.example.pdfanalyzer.service.PdfExtractionService.ExtractionResult;
import com.example.pdfanalyzer.service.GeminiService.CleanAnalysisResult;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class AnalysisService {

    private final PdfDownloadService pdfDownloadService;
    private final PdfExtractionService pdfExtractionService;
    private final GeminiService geminiService;

    public AnalysisService(PdfDownloadService pdfDownloadService,
                           PdfExtractionService pdfExtractionService,
                           GeminiService geminiService) {
        this.pdfDownloadService = pdfDownloadService;
        this.pdfExtractionService = pdfExtractionService;
        this.geminiService = geminiService;
    }

    /**
     * Conducts entire pipeline: downloading link, extracting document structure, filtering readable letters, and invoking AI predictions.
     */
    public AnalysisResponse analyzePdf(String pdfUrl) {
        if (pdfUrl == null || pdfUrl.trim().isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "The PDF URL cannot be empty.");
        }

        String trimmedUrl = pdfUrl.trim();

        // 1. Download file content stream
        byte[] pdfBytes = pdfDownloadService.downloadPdf(trimmedUrl);

        // 2. Extract indexable text elements via Apache PDFBox
        ExtractionResult extraction = pdfExtractionService.extractText(pdfBytes);

        // 3. String letters counter validation (filters scanned pages/images/unreadable structures)
        String rawText = extraction.getText();
        String lettersOnly = rawText.toLowerCase()
                // Eliminate numbers, spaces, symbols, and operators
                .replaceAll("[0-9\\s.,/#!$%\\^&*\\*;:{}=\\-_`~()\\[\\]\"'’\\-+?¿¡<>@|\\\\’“”«»]", "")
                // Eliminate common template word nodes
                .replaceAll("(?i)page|document|pdf|slide|of", "");

        if (lettersOnly.length() < 15) {
            throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY, "Unable to read PDF content.");
        }

        // 4. Request Structured metadata and highlights from Gemini
        CleanAnalysisResult aiResponse = geminiService.analyzeDocument(rawText);

        // 5. Wrap and construct Response DTO payload
        return new AnalysisResponse(
                aiResponse.documentType,
                aiResponse.title,
                aiResponse.authors,
                aiResponse.summary,
                aiResponse.keyTakeaway,
                extraction.getPages(),
                extraction.getOriginalLength()
        );
    }
}
