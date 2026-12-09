# System & Workflow Architecture (`ProcureFlow`)

This document describes the technical architecture, domain workflows, database model, and security design of the **ProcureFlow Enterprise Procurement & Purchase Order Management System**.

---

## 1. High-Level Layered Architecture

```
+-------------------------------------------------------------------+
|  Presentation Layer (React 18 + Vite SPA)                         |
|  - AuthView (ProcureFlow Login/Register)                          |
|  - OverviewView (Command Center & Exceptions)                     |
|  - RequisitionsView, Suppliers, PurchaseOrdersView, ReportsView   |
|  - DepartmentsView, UserAccessView, SettingsView                  |
+---------------------------------+---------------------------------+
                                  | HTTPS / REST + Bearer JWT
                                  v
+-------------------------------------------------------------------+
|  Security & API Layer (Spring Boot 3.3 + Spring Security 6)       |
|  - JwtAuthenticationFilter -> SecurityConfig RBAC Rules           |
|  - REST Controllers (/api/auth, /suppliers, /requisitions,        |
|    /purchase-orders, /reports, /departments, /categories,         |
|    /settings, /users, /audit-logs, /notifications, /health)       |
+---------------------------------+---------------------------------+
                                  | Spring Data JPA / Hibernate 6
                                  v
+-------------------------------------------------------------------+
|  Persistence & Reporting Layer                                    |
|  - MySQL 8.0 (13 InnoDB tables, UTF-8mb4, Foreign Keys & Indexes) |
|  - Apache POI 5.3 (.xlsx multi-sheet exports + injection guard)   |
|  - OpenPDF 2.0 (.pdf branded PO & requisition documents)          |
+-------------------------------------------------------------------+
```

---

## 2. Multi-Level Requisition & Escalation Workflow

Requisition approval levels (`1`, `2`, or `3`) are calculated automatically upon submission using:
1. **Amount Thresholds** from `procurement_settings` (`level2ApprovalThreshold`, `level3ApprovalThreshold`).
2. **Department Approval Hierarchy** from `departments` (`approvalLevels`).

```
  [DRAFT] --(Submit)--> [SUBMITTED]
                            |
           +----------------+----------------+
           |                                 |
    (L1 Approved &                    (Final Level Approved)
     current < required)                     |
           v                                 v
   [PENDING_APPROVAL] --(Final Approve)--> [APPROVED] --(Generate PO)--> [PO Created]
           |
     (Reject at any review stage)
           v
       [REJECTED]

  * Escalation: SUBMITTED / PENDING_APPROVAL can be marked `escalated = true`
    via POST /api/requisitions/{id}/escalate and monitored in Overview & Exceptions.
```

---

## 3. Purchase Order Fulfillment State Machine

Each `APPROVED` requisition can generate at most one Purchase Order (`uk_po_requisition` unique constraint):

```
  [DRAFT] --> [ISSUED] --> [ACKNOWLEDGED] --> [PARTIALLY_RECEIVED] --> [RECEIVED]
     |           |               |                     |
     +-----------+---------------+---------------------+--> [CANCELLED]
```

- Cancelled orders are excluded from `totalCommittedSpend` across KPI metrics and analytics charts.
- Every state change records a `PurchaseOrderAudit` entry, a system `AuditLog`, and a `WorkflowNotification`.

---

## 4. Database Schema Overview (`docs/production_schema.sql`)

| Table | Purpose |
|---|---|
| `users` | Enterprise accounts, BCrypt password hashes, RBAC role, department, active flag |
| `suppliers` | Vendor directory, status, compliance status, performance rating, tax ID |
| `departments` | Cost centers, annual budgets, manager contact, required approval depth |
| `procurement_categories` | Spend classifications and default authorization level |
| `procurement_settings` | Threshold amounts (`L2`, `L3`), SLA escalation days, tax/shipping defaults |
| `requisitions` | Purchase requests, totals, multi-level progress, escalation state |
| `requisition_items` | Line items with unit pricing and server-computed `BigDecimal` totals |
| `requisition_approvals` | Requisition-level approval & escalation timeline |
| `purchase_orders` | Orders linked to approved requisitions and active suppliers |
| `purchase_order_items` | Ordered quantities, pricing, and totals |
| `purchase_order_audits` | PO transition audit trail |
| `audit_logs` | System-wide immutable activity log across all modules |
| `workflow_notifications` | Role-targeted real-time workflow alerts |

---

## 5. Security & Role-Based Access Control (RBAC)

- **Stateless JWT**: Signed HMAC-SHA256 tokens validated per request by `JwtAuthenticationFilter`.
- **Tamper-Proof Actor Attribution**: Actor identity is derived from `SecurityContextHolder` via `SecurityUtils`, never trusted from client payloads.
- **Role Matrix**:
  - `ROLE_EMPLOYEE`: Create/edit/submit requisitions, escalate pending requests, view suppliers/POs/reports.
  - `ROLE_APPROVER`: Approve/reject requisitions across multi-level workflows, view audit trail & analytics.
  - `ROLE_PROCUREMENT`: Manage suppliers/compliance, departments, categories, purchase orders & fulfillment.
  - `ROLE_ADMIN`: Full system access including user provisioning, role assignment, and workflow threshold settings.
