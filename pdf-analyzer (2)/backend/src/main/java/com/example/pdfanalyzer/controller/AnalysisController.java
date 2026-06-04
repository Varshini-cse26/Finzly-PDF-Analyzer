package com.example.pdfanalyzer.controller;

import com.example.pdfanalyzer.dto.AnalysisRequest;
import com.example.pdfanalyzer.dto.AnalysisResponse;
import com.example.pdfanalyzer.service.AnalysisService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api")
@CrossOrigin(origins = "*", allowedHeaders = "*")
public class AnalysisController {

    private final AnalysisService analysisService;

    public AnalysisController(AnalysisService analysisService) {
        this.analysisService = analysisService;
    }

    @PostMapping({"/analysis", "/analyze"})
    public ResponseEntity<?> analyzeDoc(@RequestBody AnalysisRequest request) {
        try {
            if (request == null || request.getPdfUrl() == null) {
                Map<String, String> err = new HashMap<>();
                err.put("error", "The PDF URL cannot be empty.");
                return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(err);
            }

            AnalysisResponse response = analysisService.analyzePdf(request.getPdfUrl());
            return ResponseEntity.ok(response);

        } catch (ResponseStatusException ex) {
            Map<String, String> err = new HashMap<>();
            err.put("error", ex.getReason());
            err.put("message", ex.getReason());
            return ResponseEntity.status(ex.getStatusCode()).body(err);
        } catch (Exception ex) {
            Map<String, String> err = new HashMap<>();
            err.put("error", "An unexpected error occurred during document processing.");
            err.put("message", ex.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(err);
        }
    }
}
