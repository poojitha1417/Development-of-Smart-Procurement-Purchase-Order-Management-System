# Eight-week implementation roadmap

## Weeks 1–2: Environment and design
- Java/Spring Boot environment and database connectivity
- ER/data model, workflow architecture, API specification
- Current starter: supplier schema/API foundation and React UI shell

## Weeks 3–4: Supplier and workflow
- [x] Purchase requisition CRUD and multi-item line management
- [x] Auto-generated requisition numbering (`PR-YYYY-XXXX`)
- [x] Status lifecycle (`DRAFT` → `SUBMITTED` → `PENDING_APPROVAL` → `APPROVED` / `REJECTED`)
- [x] Server-side calculation of line totals and grand total
- [x] Approval history and audit trail tracking with timestamps
- [x] Requisition listing, search, multi-filter (status, priority), sorting, and pagination
- [x] Configurable approval levels and multi-step escalation
- [x] In-app workflow notification triggers on status transitions
- [x] Master data management for departments, budgets, categories, and supplier compliance/performance
- [x] System-wide audit logs, user & access administration, and configurable workflow thresholds

## Weeks 5–6: Purchase orders and reporting
- [x] Create purchase orders directly from approved requisitions (`POST /api/purchase-orders/from-requisition/{id}`)
- [x] Sequential order numbering (`PO-YYYY-XXXX`)
- [x] Order lifecycle and fulfillment state machine (`DRAFT`, `ISSUED`, `ACKNOWLEDGED`, `PARTIALLY_RECEIVED`, `RECEIVED`, `CANCELLED`)
- [x] Backend recalculation of line totals, subtotal, tax, shipping, and grand total using `BigDecimal`
- [x] Duplicate order prevention for requisitions (`uk_po_requisition` constraint and service-level checks)
- [x] Full audit trail recording state transitions, actors, timestamps, and comments (`purchase_order_audits`)
- [x] Procurement KPI metric dashboard (total orders, issued, received, committed spend)
- [x] Search, status filtering, sorting, and pagination
- [x] Permitted-field edit modal and status transition confirmation modals
- [x] PDF/Excel export (Apache POI 5.3.0 for multi-sheet `.xlsx` and OpenPDF 2.0.3 for branded printable `.pdf`)

## Weeks 7–8: Security, integration, and deployment
- [x] Spring Security 6 + stateless JWT authentication (`io.jsonwebtoken` JJWT 0.12.6)
- [x] Salted password hashing with `BCryptPasswordEncoder`
- [x] Role-Based Access Control (`ROLE_EMPLOYEE`, `ROLE_APPROVER`, `ROLE_PROCUREMENT`, `ROLE_ADMIN`)
- [x] Dedicated authentication endpoints (`POST /api/auth/register`, `POST /api/auth/login`, `GET /api/auth/me`)
- [x] Tamper-proof actor attribution derived directly from validated SecurityContext (preventing actor spoofing)
- [x] React AuthProvider state management, JWT request interceptor, and 401 session expiration handling
- [x] Split-screen responsive Login & Registration portal with 1-click test role presets
- [x] Secure database migration (`docs/auth_schema.sql`) and non-hardcoded AdminInitializer

## Procurement Analytics, Reporting & Exports (Completed)
- [x] Multi-criteria filtering (date ranges with validation, suppliers, departments, requisition status, PO status)
- [x] Real-time MySQL aggregation queries (spend trends, status distributions, department spend, top suppliers)
- [x] Business rule: Cancelled orders explicitly excluded from committed spend totals
- [x] Modern, responsive Analytics & Intelligence dashboard with SVG trend charts, progress bars, and KPI cards
- [x] Paginated Purchase Orders and Requisitions registers in reporting view
- [x] Secure Excel `.xlsx` generation using Apache POI with formula injection protection (neutralizing `=`, `+`, `-`, `@`, `\t`, `\r`)
- [x] OpenPDF printable purchase order generation with header layout, itemized table, financial breakdown, and notes
- [x] One-click PDF download buttons in purchase order and requisition details modals and table action rows

## Production Deployment & Operational Readiness (Completed)
- [x] Environment configuration separation (`application.properties`, `application-dev.properties`, `application-prod.properties`)
- [x] Externalized database credentials, JWT secrets, and CORS origins via environment variables
- [x] Production safety: `spring.jpa.hibernate.ddl-auto=validate`, error stacktraces suppressed
- [x] Secure administrator provisioning (`admin.auto-create` flag; no plain-text credentials logged in prod)
- [x] Enhanced `/api/health` endpoint with active database connectivity probe
- [x] Repeatable production migration schema (`docs/production_schema.sql`) and backup/restore procedures
- [x] Multi-stage backend Dockerfile (Alpine OpenJDK 21, non-root user `appuser`, healthcheck)
- [x] Multi-stage frontend Dockerfile (Node 20 build -> Nginx Alpine SPA server with API reverse proxy)
- [x] Multi-container orchestration stack (`docker-compose.yml`) for MySQL 8, backend, and frontend
- [x] Production environment template (`.env.example`) and updated `.gitignore` / `.dockerignore`

## Acceptance checks
- [x] MySQL schema imports successfully (`suppliers`, `requisitions`, `requisition_items`, `requisition_approvals`, `purchase_orders`, `purchase_order_items`, `purchase_order_audits`, `users`)
- [x] `GET /api/health` responds publicly without authentication and probes database liveness
- [x] Supplier directory loads, filters, creates, and updates (protected by role)
- [x] Purchase requisition multi-item submission validates quantities and prices
- [x] Approval workflow actions (Submit, Approve, Reject) enforce status and role permissions
- [x] Requisition details view shows complete line items and approval timeline
- [x] Purchase order generation strictly restricted to `APPROVED` requisitions with active suppliers
- [x] Duplicate PO generation from the same requisition is prevented
- [x] Valid and invalid status transitions strictly enforced on backend
- [x] Purchase order items preserved in transactional boundary with line totals and grand totals
- [x] User registration prevents duplicate emails and validates password complexity
- [x] Login validates credentials against BCrypt hashes and returns signed JWT
- [x] Unauthorized or invalid token access returns 401/403 with descriptive JSON error payload
- [x] Backend tests passing with zero failures: 36 tests run, 0 failures, 0 errors
- [x] Frontend builds cleanly for production (`vite build`) without bundling or syntax errors
- [x] Production JAR created and repackaged cleanly via Spring Boot Maven plugin




