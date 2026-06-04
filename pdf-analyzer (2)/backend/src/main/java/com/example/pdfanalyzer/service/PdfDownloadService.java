package com.example.pdfanalyzer.service;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.server.ResponseStatusException;

import java.net.URI;
import java.net.URL;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class PdfDownloadService {

    private final WebClient webClient;

    public PdfDownloadService() {
        reactor.netty.http.client.HttpClient httpClient = reactor.netty.http.client.HttpClient.create().followRedirect(true);
        this.webClient = WebClient.builder()
                .clientConnector(new org.springframework.http.client.reactive.ReactorClientHttpConnector(httpClient))
                .codecs(configurer -> configurer.defaultCodecs().maxInMemorySize(20 * 1024 * 1024)) // 20 MB Buffer capacity
                .build();
    }

    /**
     * Maps user URLs (including Google Drive and arXiv URLs) to programmatically predictable raw download streams.
     */
    private String normalizeUrl(String url) {
        String trimmed = url.trim();
        try {
            URI uri = new URI(trimmed);
            String host = uri.getHost();

            if (host != null && host.contains("drive.google.com")) {
                String fileId = "";
                // Attempt to match pattern /file/d/[id]
                Pattern pattern = Pattern.compile("/file/d/([a-zA-Z0-9_-]+)");
                Matcher matcher = pattern.matcher(uri.getPath());
                if (matcher.find()) {
                    fileId = matcher.group(1);
                } else {
                    // Fallback to query parameter "id"
                    String query = uri.getQuery();
                    if (query != null && query.contains("id=")) {
                        for (String param : query.split("&")) {
                            if (param.startsWith("id=")) {
                                fileId = param.substring(3);
                                break;
                            }
                        }
                    }
                }

                if (!fileId.isEmpty()) {
                    return "https://drive.google.com/uc?export=download&id=" + fileId;
                }
            }

            if (host != null && host.endsWith("arxiv.org")) {
                String newHost = "export.arxiv.org";
                String path = uri.getPath();

                if (path.startsWith("/abs/")) {
                    path = path.replace("/abs/", "/pdf/");
                }

                if (path.endsWith(".pdf")) {
                    path = path.substring(0, path.length() - 4);
                }

                return new URI(uri.getScheme(), uri.getUserInfo(), newHost, uri.getPort(), path, uri.getQuery(), uri.getFragment()).toString();
            }

        } catch (Exception e) {
            // Suppress and fallback to direct URL address
        }
        return trimmed;
    }

    /**
     * Downloads a PDF file from a given URL as a byte array, performing format and status validations.
     */
    public byte[] downloadPdf(String sourceUrl) {
        String downloadUrl = normalizeUrl(sourceUrl);

        try {
            // Verify quick syntax
            new URL(downloadUrl).toURI();
        } catch (Exception e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "The provided URL is not valid: " + sourceUrl);
        }

        try {
            // Retrieve bytes and trigger response validation headers
            return webClient.get()
                    .uri(downloadUrl)
                    .header(HttpHeaders.USER_AGENT, "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36")
                    .header(HttpHeaders.ACCEPT, "application/pdf, application/octet-stream, */*")
                    .exchangeToMono(response -> {
                        if (response.statusCode().isError()) {
                            if (response.statusCode() == HttpStatus.NOT_FOUND) {
                                throw new ResponseStatusException(HttpStatus.NOT_FOUND, "PDF not found (Status Code 404) at URL: " + downloadUrl);
                            } else if (response.statusCode() == HttpStatus.FORBIDDEN) {
                                throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Access forbidden (Status Code 403). The server hosting the PDF rejected the request.");
                            }
                            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Failed to download PDF from URL. Network status error: " + response.statusCode());
                        }

                        // Check MIME Content-Type header
                        String contentType = response.headers().asHttpHeaders().getFirst(HttpHeaders.CONTENT_TYPE);
                        if (contentType != null && contentType.toLowerCase().contains("html")) {
                            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "The provided URL does not contain a valid PDF document.");
                        }

                        return response.bodyToMono(byte[].class);
                    })
                    .map(bytes -> {
                        if (bytes == null || bytes.length == 0) {
                            throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY, "Unable to read PDF content.");
                        }

                        // Validate %PDF magic signature headers
                        if (bytes.length < 4) {
                            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "The provided URL does not contain a valid PDF document.");
                        }
                        String magicHeader = new String(bytes, 0, 4);
                        if (!"%PDF".equals(magicHeader)) {
                            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "The provided URL does not contain a valid PDF document.");
                        }

                        return bytes;
                    })
                    .block(); // Synchronous block for Spring MVC controller flow

        } catch (ResponseStatusException e) {
            throw e;
        } catch (Exception e) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Failed to download the PDF: " + e.getMessage(), e);
        }
    }
}
