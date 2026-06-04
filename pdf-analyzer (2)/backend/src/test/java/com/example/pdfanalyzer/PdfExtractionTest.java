package com.example.pdfanalyzer;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.junit.jupiter.api.Test;
import java.io.File;
import java.io.FileInputStream;

public class PdfExtractionTest {

    @Test
    public void testExtraction() throws Exception {
        File file = new File("../test.pdf");
        System.out.println("TESTING PDF FILE: " + file.getAbsolutePath());
        System.out.println("Exists: " + file.exists() + ", Size: " + file.length() + " bytes");

        try (PDDocument document = PDDocument.load(new FileInputStream(file))) {
            int pageCount = document.getNumberOfPages();
            System.out.println("Page count: " + pageCount);

            PDFTextStripper stripper = new PDFTextStripper();
            String rawText = stripper.getText(document);
            System.out.println("Raw text is null? " + (rawText == null));
            if (rawText != null) {
                System.out.println("Raw text length: " + rawText.length());
                String cleanText = rawText
                        .replace("\r\n", "\n")
                        .replaceAll("[^\\x07\\x0A\\x0D\\x20-\\x7E\\xA0-\\xFF]", "")
                        .trim();
                System.out.println("Clean text length: " + cleanText.length());

                String lettersOnly = cleanText.toLowerCase()
                        .replaceAll("[0-9\\s.,/#!$%\\^&*\\*;:{}=\\-_`~()\\[\\]\"'’\\-+?¿¡<>@|\\\\’“”«»]", "")
                        .replaceAll("(?i)page|document|pdf|slide|of", "");
                System.out.println("Letters only length: " + lettersOnly.length());

                System.out.println("--- SAMPLE TEXT (first 300 chars) ---");
                int endIdx = Math.min(300, cleanText.length());
                System.out.println(cleanText.substring(0, endIdx));
                System.out.println("-------------------------------------");
            }
        }
    }
}
