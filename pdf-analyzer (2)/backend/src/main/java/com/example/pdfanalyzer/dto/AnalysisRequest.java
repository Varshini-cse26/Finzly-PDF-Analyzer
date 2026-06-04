package com.example.pdfanalyzer.dto;

public class AnalysisRequest {
    private String pdfUrl;

    public AnalysisRequest() {}

    public AnalysisRequest(String pdfUrl) {
        this.pdfUrl = pdfUrl;
    }

    public String getPdfUrl() {
        return pdfUrl;
    }

    public void setPdfUrl(String pdfUrl) {
        this.pdfUrl = pdfUrl;
    }
}
