# CyberPatrol AI

AI-assisted cybercrime website intelligence, risk scoring, human-in-the-loop verification, and takedown notice generation platform built for law enforcement workflows.

---

## Architecture Overview

- **Backend (`backend/`)**: Java 17, Spring Boot 3.2, Spring Data JPA (MySQL 8), Playwright for Java (headless Chromium), `dnsjava` + raw WHOIS socket, Jsoup, Apache POI (XLSX/DOCX), OpenCSV, iText 8 (PDF), and Gemini API (`WebClient`).
- **Frontend (`frontend/`)**: React 18 + Vite dashboard for NCRP ingestion, indicator triage, website evidence review, officer verification, and monitoring alerts.
- **Deployment (`docker-compose.yml`)**: Multi-container setup with MySQL 8, Spring Boot + Playwright Chromium runtime, and Nginx-served React frontend.

---

## Quick Start (Docker)

1. Set optional API keys in your shell or `.env` file:
   ```bash
   export GEMINI_API_KEY=your_gemini_api_key
   export PHISHTANK_API_KEY=your_phishtank_api_key
   ```
2. Build and start all services:
   ```bash
   docker compose up --build
   ```
3. Access the application:
   - **Frontend Dashboard**: `http://localhost:3000`
   - **Backend API**: `http://localhost:8080/api`

---

## Local Development

### Backend (`backend/`)
Requires **Java 17**, **Maven 3.9+**, and **MySQL 8** (or configure `DB_URL` / `DB_USER` / `DB_PASS`).

```bash
cd backend
mvn test
mvn spring-boot:run
```

### Frontend (`frontend/`)
Requires **Node.js 20+**.

```bash
cd frontend
npm install
npm run dev
```

---

## Core Modules

1. **Ingestion (`IngestionService`)**: Parses NCRP `.xlsx` / `.csv` exports into `Complaint` records and triggers indicator extraction.
2. **Indicator Extraction (`IndicatorExtractionService`, `IndicatorAgent`)**: Extracts URLs, domains, phones, UPI IDs, emails, and social handles via regex, Jsoup, and Gemini LLM.
3. **WHOIS & DNS Intelligence (`WhoisDnsService`, `DomainIntelAgent`)**: Resolves A/MX/NS records, WHOIS registrar/creation/expiry/abuse email, IP/ASN, and SSL certificate details.
4. **Playwright Screenshot & DOM Capture (`PlaywrightService`)**: Captures full-page screenshots with SHA-256 integrity hashes, final redirect URLs, visible text, form/login/payment detection, and failure states (`TIMEOUT`, `CAPTCHA`, `GEO_BLOCKED`).
5. **Blacklist Check (`BlacklistService`)**: Checks internal `blacklist_records`, cached daily OpenPhish feed, and PhishTank API.
6. **Payment Analysis (`PaymentAnalysisService`)**: Detects UPI, QR, payment gateways, crypto, gift cards, and evaluates 16 payment red flags.
7. **Risk Scoring Engine (`RiskScoringService`, `RiskScoringAgent`)**: Weighted scoring across domain, content, payment, and cross-complaint correlation (`LOW`, `MEDIUM`, `HIGH`, `CRITICAL`).
8. **AI Fraud Classification (`FraudClassificationService`, `ClassificationAgent`)**: Gemini-powered classification with confidence and explanation (marked as AI recommendation only).
9. **Human Verification (`VerificationController`)**: Officer workflow to Accept, Modify, Reject, or mark Benign/False Positive with audit trail.
10. **Reports & Notices (`ReportService`)**: Generates PDF investigation reports (iText 8), CSV/XLSX exports, and Section 79(3)(b) DOCX notices (Apache POI).
    - Place a custom Word template at `backend/src/main/resources/templates/notice_79_3b.docx` using placeholders: `{{DATE}}`, `{{CASE_ID}}`, `{{TARGET_URL}}`, `{{DOMAIN}}`, `{{RESOLVED_IP}}`, `{{REGISTRAR}}`, `{{ABUSE_EMAIL}}`, `{{CLASSIFICATION}}`, `{{EVIDENCE_HASH}}`, `{{OFFICER_NAME}}`.
11. **Periodic Monitoring (`DomainMonitorScheduler`, `MonitoringService`)**: Daily `@Scheduled` 2:00 AM rechecks for IP, DNS, SSL, blacklist, content hash, and availability changes.

---

## Key API Endpoints

| Method | Endpoint | Description |
|---|---|---|
| `POST` | `/api/ingest/upload` | Upload NCRP `.xlsx` / `.csv` |
| `GET` | `/api/ingest/complaints` | List ingested complaints |
| `GET` | `/api/indicators/{complaintId}` | Get extracted indicators |
| `POST` | `/api/website/analyze/{id}` | Run full analysis on indicator |
| `GET` | `/api/website/profile/{id}` | Get website profile & evidence |
| `GET` | `/api/website/screenshot/{id}` | Fetch captured PNG screenshot |
| `PUT` | `/api/verify/{id}` | Submit officer verification |
| `GET` | `/api/report/generate/{id}` | Download PDF investigation report |
| `GET` | `/api/notice/generate/{id}` | Download Section 79(3)(b) DOCX notice |
| `GET` | `/api/report/export/csv` | Export intelligence CSV |
| `GET` | `/api/report/export/xlsx` | Export intelligence XLSX |
| `GET` | `/api/monitor/alerts` | List monitoring alerts |
| `PUT` | `/api/monitor/alerts/{id}/ack` | Acknowledge alert |
| `GET` | `/api/dashboard/stats` | Dashboard summary metrics |
