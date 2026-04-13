English | [简体中文](README.zh-CN.md)

# CorpInsight AI

A web application that generates company snapshot documents (PDF / DOCX / PPTX) using AI. Enter a company name or ticker, and the app calls the DeepSeek API to gather structured data, then produces a downloadable one-page report with employee info, customer logos, and a revenue composition pie chart.

## Prerequisites

- **Java 21** (OpenJDK or Oracle JDK)
- **Node.js 18+** and npm
- **Maven** (included via `mvnw` wrapper)

## Environment Variables

| Variable | Required | Description |
|---|---|---|
| `DEEPSEEK_API_KEY` | Yes | API key from [DeepSeek Platform](https://platform.deepseek.com/) |
| `LOGO_DEV_TOKEN` | No | Token from [Logo.dev](https://logo.dev/) for high-quality logos. Falls back to Google Favicon if not set |
| `HTTP_PROXY_HOST` | No | Proxy host for external API calls (e.g., `127.0.0.1`) |
| `HTTP_PROXY_PORT` | No | Proxy port (e.g., `10809`) |

## Quick Start

### 1. Set environment variables

```bash
# Linux/macOS
export DEEPSEEK_API_KEY=your_api_key_here

# Windows PowerShell
$env:DEEPSEEK_API_KEY = "your_api_key_here"
```

### 2. Start the backend

```bash
cd backend
./mvnw spring-boot:run
```

The backend starts on `http://localhost:8080`.

### 3. Start the frontend

```bash
cd frontend
npm install
npm run dev
```

The frontend starts on `http://localhost:5173` with API requests proxied to the backend.

### 4. Generate a snapshot

Open `http://localhost:5173` in your browser, enter a company name (e.g., `NVIDIA`, `Apple`, `腾讯`), pick a format and language, then click **Generate Snapshot**.

## Screenshots

### Frontend UI

| Light Mode | Dark Mode |
|:---:|:---:|
| ![Light Mode](docs/screenshots/Frontend%20UI/light-mode.png) | ![Dark Mode](docs/screenshots/Frontend%20UI/dark-mode.png) |

### Generated Output

| PDF | DOCX | PPTX |
|:---:|:---:|:---:|
| ![PDF](docs/screenshots/result/pdf.png) | ![DOCX](docs/screenshots/result/docx.png) | ![PPTX](docs/screenshots/result/image.png) |

## Project Structure

```
CorpInsight AI/
├── backend/                  # Java 21 + Spring Boot 3.5
│   ├── pom.xml
│   └── src/main/java/com/corpinsight/
│       ├── adapter/controller/   # REST API (POST /api/generate)
│       ├── common/               # Constants, enums, AOP aspects, utils
│       ├── config/               # CORS, web configuration
│       ├── infra/                # Outbound HTTP clients (DeepSeek, Logo)
│       ├── model/                # CompanySnapshot data model
│       └── service/              # AI, Logo, Chart, Document services
├── frontend/                 # Vue 3 + Vite + Element Plus
│   └── src/
│       ├── api/                  # Axios API module
│       ├── components/           # SnapshotForm, ThemeToggle
│       ├── constants/            # localStorage keys
│       └── store/                # Vuex theme state
├── docs/
│   ├── design/                   # Implementation plan
│   ├── requirements/             # Coding challenge spec
│   └── conventions/              # Coding standards
└── samples/                  # Generated sample outputs
```

## Running Tests

### Backend

```bash
cd backend
./mvnw test
```

### Frontend

```bash
cd frontend
npm test
```

## Sample Outputs

Run the backend, then generate samples:

```bash
# NVIDIA (English, PDF)
curl -X POST http://localhost:8080/api/generate \
  -H "Content-Type: application/json" \
  -d '{"company":"NVIDIA","format":"pdf","language":"en"}' \
  --output NVIDIA.pdf

# Tencent (Chinese, DOCX)
curl -X POST http://localhost:8080/api/generate \
  -H "Content-Type: application/json" \
  -d '{"company":"0700.HK","format":"docx","language":"zh"}' \
  --output Tencent.docx
```

Pre-generated samples are available in `samples/` after running the generation scripts (gitignored, not included in the repository).

## Tech Stack

| Layer | Technology |
|---|---|
| Frontend | Vue 3, Vite, Element Plus, Vuex 4, Axios, SCSS |
| Backend | Java 21, Spring Boot 3.5, Maven |
| AI | DeepSeek API (deepseek-chat) |
| Documents | iText 7 (PDF), Apache POI (DOCX/PPTX) |
| Charts | JFreeChart (server-side pie chart rendering) |
| Logos | Logo.dev API with Google Favicon fallback |
