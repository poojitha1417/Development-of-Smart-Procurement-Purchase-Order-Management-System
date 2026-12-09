# Development of Smart Procurement & Purchase Order Management System (ProcureFlow)

[![License: MIT](https://img.shields.io/badge/License-MIT-teal.svg)](LICENSE)

Enterprise-grade procurement, multi-level approval workflow, purchase order fulfillment, and spend analytics platform developed for the **Infosys Interns – Vidzai Digital** initiative.

---

## Architecture Overview

```
                      +---------------------------------------+
                      |       Client Browser (SPA)            |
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

## Core Modules Implemented

1. **Module 1 — Procurement Master Data, Compliance & Hierarchies**
   - Centralized supplier onboarding, category tagging, search, edit, and lifecycle (`ACTIVE` / `INACTIVE`).
   - Supplier compliance tracking (`COMPLIANT`, `PENDING_REVIEW`, `NON_COMPLIANT`), tax IDs, performance ratings, and live PO fulfillment metrics (`/api/suppliers/performance`).
   - Department & budget management (`/api/departments`) with cost centers, managers, and approval depth (`1–3` levels), plus procurement category classification (`/api/categories`).
2. **Module 2 — Procurement Workflow Automation Engine**
   - Multi-item purchase requisition creation (`PR-YYYY-XXXX`), server-side `BigDecimal` calculations, and search/filter/pagination.
   - Configurable multi-level authorization (`DRAFT` → `SUBMITTED` → `PENDING_APPROVAL` → `APPROVED` / `REJECTED`) driven by monetary thresholds and department hierarchy.
   - Workflow monitoring, SLA-based exception detection (`/api/requisitions/exceptions`), and escalation (`/api/requisitions/{id}/escalate`).
3. **Module 3 — Purchase Order Management System**
   - Generate purchase orders (`PO-YYYY-XXXX`) directly from `APPROVED` requisitions with duplicate prevention (`uk_po_requisition`).
   - Fulfillment lifecycle (`DRAFT` → `ISSUED` → `ACKNOWLEDGED` → `PARTIALLY_RECEIVED` → `RECEIVED` → `CANCELLED`) with audit timeline (`purchase_order_audits`).
4. **Module 4 — Procurement Analytics, Overview & Reporting**
   - Executive Overview Command Center with live KPIs, exception queue, and activity stream.
   - Spend analytics dashboard (committed net spend excluding cancelled orders, monthly spend trends, department breakdown, top suppliers).
   - Multi-sheet Excel `.xlsx` exports (with formula injection protection) and branded PDF PO/requisition documents.
5. **Module 5 — Security, Governance, Integration & Deployment**
   - Spring Security 6 + stateless JWT (`BCryptPasswordEncoder`) and tamper-proof actor attribution via `SecurityContext`.
   - User & Access Governance (`/api/users`), RBAC matrix, system-wide immutable audit logging (`/api/audit-logs`), in-app workflow notifications (`/api/notifications`), and configurable workflow settings (`/api/settings`).
   - Production Dockerfiles, `docker-compose.yml`, and `/api/health` database liveness probe.

---

## Role Permissions Matrix

| Feature / Operation | EMPLOYEE | APPROVER | PROCUREMENT | ADMIN |
|---|:---:|:---:|:---:|:---:|
| Registration, Login & Profile | Yes | Yes | Yes | Yes |
| View Overview, Suppliers, POs & Reports | Yes | Yes | Yes | Yes |
| Create, Edit & Submit Requisitions | Yes | Yes | Yes | Yes |
| Escalate Pending Requisitions | Yes | Yes | Yes | Yes |
| Multi-Level Approve / Reject Requisitions | No | Yes | No | Yes |
| Manage Suppliers, Compliance, Depts & Categories | No | No | Yes | Yes |
| Generate & Fulfill Purchase Orders | No | No | Yes | Yes |
| View System Audit Logs | No | Yes | Yes | Yes |
| User Provisioning & Workflow Settings | No | No | No | Yes |
| Export Reports (Excel & PDF) | Yes | Yes | Yes | Yes |

---

## Prerequisites

- **Java**: OpenJDK / Eclipse Temurin 21 LTS
- **Build Tool**: Maven 3.9+ (Maven wrapper included: `backend/mvnw.cmd` / `backend/mvnw`)
- **Frontend Runtime**: Node.js 20+ & npm 10+
- **Database**: MySQL 8.0+
- **Containerization (optional)**: Docker & Docker Compose v2+

---

## Setup & Usage Instructions

### 1. Database Setup
Create the `smart_procurement_db` schema and import `docs/production_schema.sql`:

```powershell
# Windows PowerShell
Get-Content docs\production_schema.sql | & "C:\Program Files\MySQL\MySQL Server 8.0\bin\mysql.exe" -u root -p smart_procurement_db
```
```bash
# Linux / macOS
mysql -u root -p smart_procurement_db < docs/production_schema.sql
```
*(In `dev` profile, `spring.jpa.hibernate.ddl-auto=update` also auto-syncs schema updates on startup.)*

### 2. Run Backend (Spring Boot API on `http://localhost:8080/api`)
```powershell
cd backend
.\mvnw.cmd spring-boot:run
```

### 3. Run Frontend (React + Vite on `http://localhost:5173`)
```powershell
cd frontend
npm install
npm run dev
```
*(Or run `run_all.bat` on Windows to launch both servers.)*

### 4. Sign In & Usage Walkthrough
On startup in development mode, `AdminInitializer` provisions four demo accounts (password for all: `Password123!`):
- **Administrator**: `admin@procura.com`
- **Employee**: `sarah@procura.com`
- **Approver**: `david@procura.com`
- **Procurement Specialist**: `marcus@procura.com`

**Typical End-to-End Flow:**
1. Sign in at `http://localhost:5173` on the **ProcureFlow** login portal (signing out redirects to `/login?logout` with a logout confirmation banner).
2. As **Employee**, open **Requisitions** and submit a multi-item purchase request. Requests exceeding configured thresholds automatically route through 2 or 3 approval levels.
3. As **Approver** (or **Admin**), review and approve/reject pending requests across levels, or monitor SLA exceptions from **Overview**.
4. As **Procurement**, convert any `APPROVED` requisition into a **Purchase Order**, track supplier delivery fulfillment (`ISSUED` → `ACKNOWLEDGED` → `RECEIVED`), and monitor vendor compliance.
5. Open **Analytics & Reports** to filter spend metrics and export Excel (`.xlsx`) or PDF (`.pdf`) reports.
6. As **Admin**, manage **Departments & Categories**, **User & Access** (roles & audit logs), and **Settings** (approval thresholds & SLA days).

---

## Environment Configuration

Copy `.env.example` to `.env` for custom or production environments:

| Variable | Description | Default (Dev) | Production Recommended |
|---|---|---|---|
| `SPRING_PROFILES_ACTIVE` | Active Spring profile | `dev` | `prod` |
| `SPRING_DATASOURCE_URL` | JDBC connection string | `jdbc:mysql://localhost:3306/smart_procurement_db` | `jdbc:mysql://db:3306/smart_procurement_db?...` |
| `SPRING_DATASOURCE_USERNAME` | Database username | `root` | `procura_app` |
| `SPRING_DATASOURCE_PASSWORD` | Database password | `root` | *Strong password* |
| `JWT_SECRET` | 256-bit HMAC signing key | Dev key fallback | *Generated via `openssl rand -hex 32`* |
| `JWT_EXPIRATION_MS` | JWT validity in ms | `86400000` (24h) | `86400000` |
| `CORS_ALLOWED_ORIGINS` | Permitted browser origins | `http://localhost:5173` | `https://procura.company.com` |
| `ADMIN_AUTO_CREATE` | Auto-seed initial admin | `true` | `false` |

---

## Production Deployment with Docker Compose

```bash
cp .env.example .env
docker compose up -d --build
```
- **Web Interface:** `http://localhost` (Port `80`)
- **Backend API:** `http://localhost:8080/api`
- **Health Probe:** `GET /api/health` (returns `200 OK` when application and MySQL database are healthy)
- **Stop Stack:** `docker compose down`

---

## Documentation Index

- [System & Workflow Architecture](docs/ARCHITECTURE.md)
- [REST API Reference](docs/API.md)
- [Implementation Roadmap](docs/ROADMAP.md)
- [Production Database Schema](docs/production_schema.sql)

---

## Automated Verification & Test Results

### Backend Test & Package
```powershell
cd backend
.\mvnw.cmd package
```
- **43 tests run, 0 failures, 0 errors** (`AuthServiceTest`, `JwtServiceTest`, `EndToEndDeploymentTest`, `MasterDataServicesTest`, `PurchaseOrderServiceTest`, `ReportServiceTest`, `RequisitionServiceTest`).

### Frontend Production Build
```powershell
cd frontend
npm run build
```
- **1591 modules transformed**, built cleanly with zero bundling errors (`dist/index.html`, `dist/assets/*.css`, `dist/assets/*.js`).

---

## License

This project is licensed under the **MIT License** — see the [LICENSE](LICENSE) file for details.
