package com.example.pdfanalyzer.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Objects;
import java.util.stream.Stream;

@Service
public class GeminiService {

    private final WebClient webClient;
    private final ObjectMapper objectMapper;

    @Value("${GEMINI_API_KEY:}")
    private String envApiKey;

    public static class CleanAnalysisResult {
        public String documentType;
        public String title;
        public String authors;
        public String summary;
        public String keyTakeaway;

        public CleanAnalysisResult(String documentType, String title, String authors, String summary, String keyTakeaway) {
            this.documentType = documentType;
            this.title = title;
            this.authors = authors;
            this.summary = summary;
            this.keyTakeaway = keyTakeaway;
        }
    }

    public GeminiService() {
        this.webClient = WebClient.builder().build();
        this.objectMapper = new ObjectMapper();
    }

    /**
     * Retrieve Gemini API target key, throwing high-fidelity errors if missing.
     */
    private String getApiKey() {
        // Fallback check standard System env variable if Spring @Value injection was empty or placeholder
        String apiKey = (envApiKey == null || envApiKey.isEmpty())
                ? firstNonEmpty(System.getenv("GEMINI_API_KEY"), loadApiKeyFromDotEnv())
                : envApiKey;
        if (apiKey == null || apiKey.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR,
                    "GEMINI_API_KEY environment variable is not defined. Please configure your Gemini API Key.");
        }
        return apiKey;
    }

    private static String firstNonEmpty(String... values) {
        for (String value : values) {
            if (value != null && !value.isEmpty()) {
                return value;
            }
        }
        return "";
    }

    private String loadApiKeyFromDotEnv() {
        Path dotenv = Paths.get(".env");
        if (!Files.exists(dotenv)) {
            return "";
        }

        try (Stream<String> lines = Files.lines(dotenv, StandardCharsets.UTF_8)) {
            return lines.map(String::trim)
                    .filter(line -> !line.isEmpty() && !line.startsWith("#") && line.contains("="))
                    .map(line -> {
                        int index = line.indexOf('=');
                        String key = line.substring(0, index).trim();
                        String value = line.substring(index + 1).trim();
                        if ((value.startsWith("\"") && value.endsWith("\"")) ||
                                (value.startsWith("'") && value.endsWith("'"))) {
                            value = value.substring(1, value.length() - 1);
                        }
                        return "GEMINI_API_KEY".equals(key) ? value : null;
                    })
                    .filter(Objects::nonNull)
                    .findFirst()
                    .orElse("");
        } catch (IOException e) {
            return "";
        }
    }

    /**
     * Intelligently truncates excessive material to respect modern token rules.
     */
    private String truncateText(String text, int maxChars) {
        if (text.length() <= maxChars) {
            return text;
        }
        int startCount = (int) (maxChars * 0.8);
        int endCount = (int) (maxChars * 0.2);

        String startChunk = text.substring(0, startCount);
        String endChunk = text.substring(text.length() - endCount);

        return startChunk + "\n\n... [TRUNCATED FOR TOKEN LIMIT] ...\n\n" + endChunk;
    }

    /**
     * Queries Gemini with system parameters, structure guides, and response mappings.
     */
    public CleanAnalysisResult analyzeDocument(String documentText) {
        String apiKey = getApiKey();
        String preparedText = truncateText(documentText, 50000);

        try {
            // Build the JSON payload structurally using Jackson mapper to prevent syntax schema errors
            ObjectNode root = objectMapper.createObjectNode();

            // Setup content list
            ArrayNode contents = root.putArray("contents");
            ObjectNode contentObj = contents.addObject();
            contentObj.put("role", "user");
            ArrayNode parts = contentObj.putArray("parts");
            ObjectNode partText = parts.addObject();
            partText.put("text", "Analyze the following extracted PDF document text. Produce an accurate, " +
                    "descriptive summary and key takeaway based on this material. Combine all elements carefully " +
                    "and return in the requested structured JSON format.\n\nDocument Text:\n" + preparedText);

            // Setup generation config with Response schemas
            ObjectNode generationConfig = root.putObject("generationConfig");
            generationConfig.put("responseMimeType", "application/json");

            // Define Response Schema Matching JSON-Schema Standard rules
            ObjectNode responseSchema = generationConfig.putObject("responseSchema");
            responseSchema.put("type", "OBJECT");
            ObjectNode properties = responseSchema.putObject("properties");

            properties.putObject("documentType").put("type", "STRING")
                    .put("description", "Type of document, e.g., 'Research Paper', 'Article', 'User Manual', 'Financial Report', 'Legal Case', etc.");
            properties.putObject("title").put("type", "STRING")
                    .put("description", "The official academic or corporate title of the document. If none, write a concise header matching the contents.");
            properties.putObject("authors").put("type", "STRING")
                    .put("description", "The author list, creator, or publishing institution. Write 'Unknown' if none can be identified.");
            properties.putObject("summary").put("type", "STRING")
                    .put("description", "An authentic, elegant, and thorough summary of the main points, thesis, methodology, results, or objectives.");
            properties.putObject("keyTakeaway").put("type", "STRING")
                    .put("description", "The core conclusion, actionable learning, or primary innovation of this document.");

            ArrayNode required = responseSchema.putArray("required");
            required.add("documentType").add("title").add("authors").add("summary").add("keyTakeaway");

            // Define System instructions (must be at the root level, not inside generationConfig)
            ObjectNode systemInstruction = root.putObject("systemInstruction");
            ArrayNode siParts = systemInstruction.putArray("parts");
            siParts.addObject().put("text", "You are a professional research scientist and senior documents analyst. " +
                    "Your task is to analyze documents objective and extract metadata and high-fidelity concise summaries. " +
                    "Do not hallucinate content; rely strictly on the provided text.");

            String endpointUrl = "https://generativelanguage.googleapis.com/v1beta/models/gemini-3.5-flash:generateContent";

            WebClient.RequestBodySpec requestSpec = webClient.post()
                    .uri(endpointUrl)
                    .contentType(MediaType.APPLICATION_JSON)
                    .header("x-goog-api-key", apiKey);

            // Make HTTP client query matching Node's exchange constraints
            String rawResponse = requestSpec
                    .bodyValue(objectMapper.valueToTree(root))
                    .retrieve()
                    .onStatus(status -> status.isError(), clientResponse -> {
                        return clientResponse.bodyToMono(String.class)
                                .map(errorBody -> new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Gemini API failure: " + errorBody));
                    })
                    .bodyToMono(String.class)
                    .block();

            if (rawResponse == null) {
                throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Received an empty response from Gemini API.");
            }

            JsonNode responseJson = objectMapper.readTree(rawResponse);
            // Dig out response candidate text: responseJson.candidates[0].content.parts[0].text
            JsonNode candidate = responseJson.path("candidates").get(0);
            if (candidate == null) {
                throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "No response candidates returned from Gemini API.");
            }
            String analysisJsonText = candidate.path("content").path("parts").get(0).path("text").asText();

            JsonNode parsedAnalysis = objectMapper.readTree(analysisJsonText.trim());

            return new CleanAnalysisResult(
                    parsedAnalysis.path("documentType").asText("Unknown"),
                    parsedAnalysis.path("title").asText("Untitled Document"),
                    parsedAnalysis.path("authors").asText("Unknown"),
                    parsedAnalysis.path("summary").asText("No summary provided."),
                    parsedAnalysis.path("keyTakeaway").asText("No key takeaway provided.")
            );

        } catch (ResponseStatusException e) {
            throw e;
        } catch (Exception e) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Gemini service processing failed: " + e.getMessage(), e);
        }
    }
}
