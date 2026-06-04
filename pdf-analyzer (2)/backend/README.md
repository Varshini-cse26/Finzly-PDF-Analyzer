# PDF Document Analysis Service (Spring Boot Backend)

This is a production-ready translation of your PDF Analysis Backend written in **Java 17** and **Spring Boot 3.x**. 

It replicates all logic, processing, and rules set in your TypeScript express backend with ultimate precision:
- **Direct Google Drive Downloads**: Maps standard viewing/sharing links automatically into raw download endpoints.
- **Direct arXiv Downloads**: Redirects arXiv URLs dynamically to programmatic APIs (`export.arxiv.org`).
- **Signature Headers Verification**: Reads physical magic byte headers (`%PDF`) of downloaded content streams.
- **Unreadable content filtering**: Custom regex filter mapping counts readable letter structures to reject blank documents, password-decrypted content, or images-only scanned files with custom errors.
- **Google Gemini 3.5 structured responses**: Uses standard JSON-Schema properties to command response structures directly from Gemini API.

---

## 🛠️ Prerequisites
- **Java 17 or higher** (JDK 17)
- **Maven 3.8+** (or use the configured maven wrapper if added)

---

## ⚙️ Configuration

### 1. Set your Gemini API Key
The application expects your Google Gemini API key as an environment variable or application property. 

**Using Environment Variables (Recommended):**
```bash
export GEMINI_API_KEY="your-actual-api-key-here"
```

**Using application.properties:**
Modify `/src/main/resources/application.properties` (or create if missing):
```properties
server.port=8080
GEMINI_API_KEY=your-actual-api-key-here
```

---

## 🚀 Running the Backend

### Build and Package the application:
```bash
mvn clean package
```

### Run the Spring Boot application:
```bash
java -jar target/pdfanalyzer-1.0.0.jar
```
The server will boot and listen on http://localhost:8080.

---

## 🔗 Endpoint Reference

### Analyze Document URL
* **URL:** `/api/analysis`
* **Method:** `POST`
* **Content-Type:** `application/json`
* **Payload:**
```json
{
  "pdfUrl": "https://arxiv.org/abs/1706.03762"
}
```

* **Success Response (200 OK):**
```json
{
  "documentType": "Research Paper",
  "title": "Attention Is All You Need",
  "authors": "Ashish Vaswani, Noam Shazeer, Niki Parmar, Jakob Uszkoreit, Llion Jones, Aidan N. Gomez, Łukasz Kaiser, Illia Polosukhin",
  "summary": "This groundbreaking paper introduces the Transformer architecture, which relies entirely on self-attention mechanisms to dispense with recurrence and convolutions...",
  "keyTakeaway": "The Transformer model achieves state-of-the-art translation quality while being significantly more parallelizable and faster to train.",
  "pages": 11,
  "charactersExtracted": 38450,
  "timestamp": "2026-06-04T11:45:00.123Z"
}
```

* **Rule 1: Invalid URL/Content Error (400 Bad Request):**
```json
{
  "error": "The provided URL does not contain a valid PDF document."
}
```

* **Rule 2: Corruption/Unreadable Content Error (422 Unprocessable Entity):**
```json
{
  "error": "Unable to read PDF content.",
  "message": "Unable to read PDF content."
}
```

---

## 🖥️ Connecting your React Client to Spring Boot
To shift your React frontend preview from the sandbox Node.js backend to your local Spring Boot instance, modify `src/App.tsx` (the API target base URL):

```typescript
// Replace relative target /api/analysis with explicit spring boot address:
const API_URL = "http://localhost:8080/api/analysis";
```
