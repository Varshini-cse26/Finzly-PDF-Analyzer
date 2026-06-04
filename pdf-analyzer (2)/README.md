# Full Stack PDF Analyzer Web Application (React + Spring Boot + Gemini AI)

This repository contains the complete, production-ready document analyzer restructured with a clean separation of concerns:
- **Frontend**: React.js SPA built with Vite and Tailwind CSS.
- **Backend**: Spring Boot 3.x application written in Java 17, processing PDF downloads, performing token-safe text extraction via Apache PDFBox, and calling Google Gemini.

---

## 🎨 Project Architecture

```
                       ┌────────────────────────┐
                       │      React (Vite)      │
                       │   Frontend Dashboard   │
                       └───────────┬────────────┘
                                   │ (POST /api/analysis)
                                   ▼ [Vite Dev Proxy: port 8080]
                       ┌────────────────────────┐
                       │   Spring Boot Server   │
                       │     (Port 8080)        │
                       └───────────┬────────────┘
                                   │
        ┌──────────────────────────┼──────────────────────────┐
        ▼                          ▼                          ▼
 ┌──────────────┐           ┌──────────────┐           ┌──────────────┐
 │ PdfDownload  │           │ PdfExtract   │           │ GeminiServ   │
 │ Service      │           │ Service      │           │ Service      │
 └──────────────┘           └──────────────┘           └──────────────┘
```

1. **`frontend/`**: Contains the React dashboard application.
2. **`backend/`**: Contains the Java Spring Boot service managing document retrieval, extraction, validation, and AI schema compilation.

---

## 🚀 Running the Application

### 1. Start the Spring Boot Backend

#### Prerequisites:
- **Java 17 or higher**
- **Maven** (installed locally)

#### Setup and Run:
1. Navigate to the backend directory:
   ```bash
   cd backend
   ```
2. Set your Gemini API Key in your environment:
   ```powershell
   # Windows PowerShell
   $env:GEMINI_API_KEY="your-actual-api-key-here"
   ```
   *Alternatively, add it to `backend/src/main/resources/application.properties`.*
3. Run the Spring Boot application:
   ```bash
   mvn spring-boot:run
   ```
   The backend server will run on `http://localhost:8080`.

---

### 2. Start the React Frontend

#### Prerequisites:
- **Node.js** (v18+)

#### Setup and Run:
1. Navigate to the frontend directory:
   ```bash
   cd frontend
   ```
2. Install frontend dependencies:
   ```bash
   npm install
   ```
3. Run the Vite development server:
   ```bash
   npm run dev
   ```
   Open `http://localhost:5173` to interact with the application. Vite is pre-configured with a reverse proxy mapping `/api` requests to the local Spring Boot service (`http://localhost:8080`).

---

## 📝 API Endpoints

### `POST /api/analysis` (also supports `POST /api/analyze`)
Sends a PDF URL for parsing and analysis.

* **Payload**:
  ```json
  {
    "pdfUrl": "https://arxiv.org/pdf/1706.03762"
  }
  ```
* **Success Response (200 OK)**:
  ```json
  {
    "documentType": "Research Paper",
    "title": "Attention Is All You Need",
    "authors": "Ashish Vaswani et al.",
    "summary": "...",
    "keyTakeaway": "...",
    "pages": 11,
    "charactersExtracted": 38450,
    "timestamp": "2026-06-04T12:00:00Z"
  }
  ```
