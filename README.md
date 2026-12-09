# Development of Smart Procurement & Purchase Order Management System

Enterprise-grade procurement and purchase order fulfillment platform developed for the **Infosys Interns – Vidzai Digital** initiative.

---

## Architecture Overview

```
                      +---------------------------------------+
                      |       Client Browser (SPA)           |
                      |       React 18 + Vite + Lucide        |
                      +-------------------+-------------------+
                                          |
                      HTTPS / REST (JWT Bearer Authorization)
                                          |
                                          v
                      +-------------------+-------------------+
                      |      Nginx Edge Server (Port 80)      |
                      |      SPA Routing + Reverse Proxy      |
                      +-------------------+-------------------+
                                          |
                                          v
                      +-------------------+-------------------+
                      |  Spring Boot 3 API (Port 8080)        |
                      |  - Spring Security 6 + JJWT 0.12.6    |
                      |  - Spring Data JPA + Hibernate 6      |
                      |  - Apache POI 5.3 (Excel Reporting)   |
                      |  - OpenPDF 2.0 (Official Documents)   |
                      +-------------------+-------------------+
                                          |
                                          v
                      +-------------------+-------------------+
                      |          MySQL 8.0 Database           |
                      |  utf8mb4_unicode_ci / InnoDB          |
                      +---------------------------------------+
```

---

## Core Capabilities & Modules

1. **Authentication & RBAC (Spring Security 6 + JWT)**
   - Salted password hashing with `BCryptPasswordEncoder`.
   - Tamper-proof actor attribution derived strictly from security context.
   - Roles: `ROLE_EMPLOYEE`, `ROLE_APPROVER`, `ROLE_PROCUREMENT`, `ROLE_ADMIN`.
2. **Supplier Master Data Management**
   - Supplier onboarding, category tagging, search, edit, and status lifecycle (`ACTIVE` / `INACTIVE`).
3. **Purchase Requisition Workflow**
   - Multi-item requisition creation, server-side `BigDecimal` line totals and grand totals.
   - Lifecycle: `DRAFT` -> `SUBMITTED` -> `PENDING_APPROVAL` -> `APPROVED` / `REJECTED`.
   - Immutable audit history with timestamped action logs.
4. **Purchase Order Fulfillment**
   - Generate orders directly from approved requisitions with duplicate prevention (`uk_po_requisition`).
   - Order lifecycle: `DRAFT` -> `ISSUED` -> `ACKNOWLEDGED` -> `PARTIALLY_RECEIVED` -> `RECEIVED` -> `CANCELLED`.
   - Full audit trail recording state transitions, actors, timestamps, and comments.
5. **Procurement Analytics & Intelligence**
   - Aggregated spend analytics: committed net spend and fulfilled spend.
   - Cancelled orders are strictly excluded from committed spend totals.
   - Monthly spending trend bar chart, PO status distribution, department budget breakdown, top suppliers leaderboard.
   - Multi-criteria filtering (date range, department, status, supplier) with server-side validation.
6. **Enterprise Exports**
   - **Excel (.xlsx)**: Apache POI multi-sheet export (Executive Summary KPI Sheet + Detailed Register Sheet) with automated spreadsheet formula injection protection.
   - **PDF (.pdf)**: OpenPDF printable purchase orders and requisition summaries with corporate branding and audit verification.

---

## Role Permissions Matrix

| Feature / Operation | EMPLOYEE | APPROVER | PROCUREMENT | ADMIN |
|---|:---:|:---:|:---:|:---:|
| User Registration & Login | Yes | Yes | Yes | Yes |
| View Supplier Directory | Read-Only | Read-Only | Full Access | Full Access |
| Create / Edit / Toggle Suppliers | No | No | Yes | Yes |
| Create & Submit Requisitions | Yes | Yes | Yes | Yes |
| Approve / Reject Requisitions | No | Yes | No | Yes |
| Generate Purchase Orders | No | No | Yes | Yes |
| Manage Order Fulfillment Status | No | No | Yes | Yes |
| Analytics & Reports Dashboard | Yes | Yes | Yes | Yes |
| Export Reports (Excel & PDF) | Yes | Yes | Yes | Yes |

---

## Production Prerequisites

- **Java**: Eclipse Temurin or OpenJDK 21 LTS
- **Build Tool**: Maven 3.9+ (wrapper included: `mvnw.cmd` / `mvnw`)
- **Runtime**: Node.js 20+ & npm 10+
- **Database**: MySQL 8.0+
- **Containerization**: Docker 26+ and Docker Compose v2+

---

## Environment Variables Configuration

Copy `.env.example` to `.env` and configure appropriate values:

| Variable | Description | Default (Dev) | Production Recommended |
|---|---|---|---|
| `SPRING_PROFILES_ACTIVE` | Active Spring profile | `dev` | `prod` |
| `SPRING_DATASOURCE_URL` | JDBC connection string | `jdbc:mysql://localhost:3306/smart_procurement_db` | `jdbc:mysql://db:3306/smart_procurement_db?...` |
| `SPRING_DATASOURCE_USERNAME` | Database username | `root` | `procura_app` |
| `SPRING_DATASOURCE_PASSWORD` | Database password | `root` | *Strong password* |
| `JWT_SECRET` | 256-bit HMAC signing key (64 hex chars) | Dev key (fallback) | *Generated via `openssl rand -hex 32`* |
| `JWT_EXPIRATION_MS` | JWT validity in ms | `86400000` (24h) | `86400000` |
| `CORS_ALLOWED_ORIGINS` | Permitted browser origins | `http://localhost:5173` | `https://procura.company.com` |
| `ADMIN_AUTO_CREATE` | Auto-seed initial admin | `true` | `false` (or set via `ADMIN_INITIAL_PASSWORD`) |
| `ADMIN_INITIAL_EMAIL` | Initial admin email | `admin@procura.com` | `admin@company.com` |
| `ADMIN_INITIAL_PASSWORD` | Initial admin password | Random 12-char UUID | *Custom temporary secret* |

---

## Database Migration, Backup & Restore

### 1. Repeatable Production Migration
Execute the consolidated production migration schema to initialize all tables, foreign keys, and indexes:

```bash
# Windows PowerShell
Get-Content docs\production_schema.sql | & "C:\Program Files\MySQL\MySQL Server 8.0\bin\mysql.exe" -u root -p smart_procurement_db

# Linux / macOS
mysql -u root -p smart_procurement_db < docs/production_schema.sql
```

### 2. Database Backup
Take a point-in-time snapshot with consistent transactions:
```bash
mysqldump -u root -p --single-transaction --quick --routines --triggers smart_procurement_db > backup_procurement_$(date +%Y%m%d_%H%M%S).sql
```

### 3. Database Restore
```bash
mysql -u root -p smart_procurement_db < backup_procurement_YYYYMMDD_HHMMSS.sql
```

---

## Local Development Startup

### 1. Backend Service
```powershell
cd smart-procurement-starter\backend
.\mvnw.cmd spring-boot:run
```
API runs on `http://localhost:8080/api` with Swagger-ready endpoint contracts.

### 2. Frontend Development Server
```cmd
cd smart-procurement-starter\frontend
npm install
npm run dev
```
Frontend runs on `http://localhost:5173/`.

---

## Production Deployment with Docker Compose

Ensure Docker Desktop or the Docker Engine daemon is started, then execute:

```bash
# 1. Populate environment variables
cp .env.example .env
# Edit .env with your production credentials

# 2. Build images and start containers in detached mode
docker compose up -d --build

# 3. Check container health status
docker compose ps

# 4. View application logs
docker compose logs -f backend
```

Services exposed:
- Web Interface: `http://localhost` (Port 80)
- Backend API: `http://localhost:8080/api`
- MySQL Database: `localhost:3306`

To shut down:
```bash
docker compose down
```

---

## Health Check & Monitoring

The application includes an active database liveness and readiness probe:

- **Endpoint**: `GET /api/health`
- **Publicly Accessible**: Does not require authentication token.
- **Healthy Status (HTTP 200 OK)**:
  ```json
  {
    "application": "smart-procurement-api",
    "version": "1.0.0",
    "timestamp": "2026-10-29T11:24:25.123Z",
    "status": "UP",
    "database": "UP"
  }
  ```
- **Failure Status (HTTP 503 SERVICE UNAVAILABLE)**:
  ```json
  {
    "application": "smart-procurement-api",
    "version": "1.0.0",
    "timestamp": "2026-10-29T11:24:25.123Z",
    "status": "DOWN",
    "database": "DOWN",
    "databaseError": "Communications link failure"
  }
  ```

---

## Automated Verification & Test Results

### Backend Automated Test Suite:
Command:
```powershell
.\mvnw.cmd test
```
Result:
```text
[INFO] Tests run: 36, Failures: 0, Errors: 0, Skipped: 0
[INFO] BUILD SUCCESS (Total time: 15.810 s)
```
Covers:
- `AuthServiceTest` (7 tests: Registration, login, duplicate detection, bad password handling)
- `JwtServiceTest` (4 tests: Token generation, claims validation, expiration, signature verification)
- `EndToEndDeploymentTest` (5 tests: Healthcheck DB probe, security context actor attribution, financial calculation precision, spend exclusion of cancelled orders)
- `PurchaseOrderServiceTest` (6 tests: Creation from approved requisition, status transitions, duplicate checks)
- `ReportServiceTest` (9 tests: Metric aggregation, date filtering, Excel generation, formula injection escaping, PDF generation, 404 handling)
- `RequisitionServiceTest` (5 tests: Multi-item creation, approval, rejection, audit log trail)

### Frontend Production Bundle:
Command:
```cmd
npm run build
```
Result:
```text
✓ 1587 modules transformed.
dist/index.html                   0.56 kB
dist/assets/index-DVavnQK4.css   27.59 kB
dist/assets/index-DSm9EbDv.js   288.93 kB
✓ built in 7.71s
```
**Zero build warnings, zero bundling errors.**
