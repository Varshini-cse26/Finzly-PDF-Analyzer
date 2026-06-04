package com.example.pdfanalyzer.dto;

import java.time.Instant;

public class AnalysisResponse {
    private String documentType;
    private String title;
    private String authors;
    private String summary;
    private String keyTakeaway;
    private int pages;
    private int charactersExtracted;
    private String timestamp;

    public AnalysisResponse() {
        this.timestamp = Instant.now().toString();
    }

    public AnalysisResponse(String documentType, String title, String authors, String summary,
                            String keyTakeaway, int pages, int charactersExtracted) {
        this.documentType = documentType;
        this.title = title;
        this.authors = authors;
        this.summary = summary;
        this.keyTakeaway = keyTakeaway;
        this.pages = pages;
        this.charactersExtracted = charactersExtracted;
        this.timestamp = Instant.now().toString();
    }

    // Getters and Setters
    public String getDocumentType() {
        return documentType;
    }

    public void setDocumentType(String documentType) {
        this.documentType = documentType;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getAuthors() {
        return authors;
    }

    public void setAuthors(String authors) {
        this.authors = authors;
    }

    public String getSummary() {
        return summary;
    }

    public void setSummary(String summary) {
        this.summary = summary;
    }

    public String getKeyTakeaway() {
        return keyTakeaway;
    }

    public void setKeyTakeaway(String keyTakeaway) {
        this.keyTakeaway = keyTakeaway;
    }

    public int getPages() {
        return pages;
    }

    public void setPages(int pages) {
        this.pages = pages;
    }

    public int getCharactersExtracted() {
        return charactersExtracted;
    }

    public void setCharactersExtracted(int charactersExtracted) {
        this.charactersExtracted = charactersExtracted;
    }

    public String getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(String timestamp) {
        this.timestamp = timestamp;
    }
}
