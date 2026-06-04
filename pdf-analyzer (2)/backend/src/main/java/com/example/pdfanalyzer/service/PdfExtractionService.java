package com.example.pdfanalyzer.service;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.io.ByteArrayInputStream;

@Service
public class PdfExtractionService {

    public static class ExtractionResult {
        private final String text;
        private final int pages;
        private final int originalLength;

        public ExtractionResult(String text, int pages, int originalLength) {
            this.text = text;
            this.pages = pages;
            this.originalLength = originalLength;
        }

        public String getText() {
            return text;
        }

        public int getPages() {
            return pages;
        }

        public int getOriginalLength() {
            return originalLength;
        }
    }

    /**
     * Extracts readable text content and page counts from standard PDF Byte Buffers using Apache PDFBox.
     */
    public ExtractionResult extractText(byte[] pdfBytes) {
        try (PDDocument document = PDDocument.load(new ByteArrayInputStream(pdfBytes))) {
            int pageCount = document.getNumberOfPages();

            PDFTextStripper stripper = new PDFTextStripper();
            String rawText = stripper.getText(document);

            if (rawText == null) {
                rawText = "";
            }

            // Perform ASCII cleaning matching the TypeScript logic
            String cleanText = rawText
                    .replace("\r\n", "\n")
                    .replaceAll("[^\\x07\\x0A\\x0D\\x20-\\x7E\\xA0-\\xFF]", "") // Remove unprintable characters
                    .trim();

            return new ExtractionResult(cleanText, pageCount, cleanText.length());

        } catch (Exception e) {
            throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY, "Unable to read PDF content.", e);
        }
    }
}
