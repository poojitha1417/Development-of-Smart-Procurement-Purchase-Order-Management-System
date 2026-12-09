# Supplier API contract

Base URL: `/api`

## `GET /suppliers?search={term}`
Returns suppliers, optionally matching name, supplier code, or email.

## `GET /suppliers/{id}`
Returns one supplier. Returns HTTP 404 when not found.

## `POST /suppliers`
Creates a supplier. Returns HTTP 201. Required: `supplierCode`, `name`, `email`, `category`.

## `PUT /suppliers/{id}`
Updates the supplier. Required fields are validated. Duplicate supplier codes or emails return HTTP 409.

## `PATCH /suppliers/{id}/status`
Request body:
```json
{ "status": "ACTIVE" }
```
Allowed values: `ACTIVE`, `INACTIVE`.

## Health Check
`GET /health` returns application and database liveness metadata.
- Public endpoint (no JWT required).
- Returns HTTP 200 OK when both application and database connectivity are healthy.
- Returns HTTP 503 Service Unavailable when the database connection fails.

Example Response (200 OK):
```json
{
  "application": "smart-procurement-api",
  "version": "1.0.0",
  "timestamp": "2026-10-29T11:24:25.123Z",
  "status": "UP",
  "database": "UP"
}
```

---

# Purchase Requisitions API contract

Base URL: `/api/requisitions`

## `GET /requisitions?search={term}&status={status}&priority={priority}`
Returns list of requisitions with optional text search and status/priority filters. Sorted by newest first.

## `GET /requisitions/{id}`
Returns a single requisition with line items (`items`) and its complete audit timeline (`approvalHistory`). Returns HTTP 404 if not found.

## `GET /requisitions/metrics`
Returns summary metrics: total requisitions count, drafts, pending reviews, approved count, rejected count, total pipeline spend, and approved spend.

## `GET /requisitions/next-number`
Returns the next auto-generated requisition number (e.g., `{"nextNumber": "PR-2026-0005"}`).

## `POST /requisitions`
Creates a new purchase requisition with line items.
- Automatically generates sequential requisition number (`PR-YYYY-XXXX`).
- Validates delivery date (must not be earlier than requisition date).
- Calculates line totals (`quantity * unitPrice`) and grand total server-side with `BigDecimal`.
- Saves in database inside a transaction.
- Allowed initial status: `DRAFT` (default) or `SUBMITTED`.
- Returns HTTP 201 Created.

Example Request:
```json
{
  "requesterName": "Sarah Jenkins",
  "department": "Information Technology",
  "requisitionDate": "2026-10-29",
  "requiredDeliveryDate": "2026-11-15",
  "priority": "HIGH",
  "status": "DRAFT",
  "businessJustification": "Upgrading developer workstations for Q4 engineering cohort.",
  "supplierId": 3,
  "supplierName": "Northstar Technology",
  "items": [
    {
      "itemName": "Dell UltraSharp 27\" 4K Monitor",
      "description": "USB-C hub display",
      "quantity": 5,
      "unitOfMeasure": "Units",
      "estimatedUnitPrice": 450.00
    }
  ]
}
```

## `PUT /requisitions/{id}`
Updates an existing requisition and its line items.
- Only allowed when status is `DRAFT` or `SUBMITTED`.
- Returns HTTP 400 if trying to modify an `APPROVED` or `REJECTED` requisition.
- Recalculates monetary totals and records an `UPDATED` entry in approval history.

## `DELETE /requisitions/{id}`
Deletes a requisition and cascades to its line items.
- Only permitted for requisitions in `DRAFT` status.
- Returns HTTP 204 No Content.

## `POST /requisitions/{id}/submit`
Submits a `DRAFT` requisition for approval (transitions status to `SUBMITTED`).
Request body (optional):
```json
{ "actor": "Sarah Jenkins", "comments": "Submitted for manager review" }
```

## `POST /requisitions/{id}/approve`
Approves a `SUBMITTED` or `PENDING_APPROVAL` requisition (transitions status to `APPROVED`).
Request body (optional):
```json
{ "actor": "Department Head", "comments": "Approved within Q4 departmental budget." }
```

## `POST /requisitions/{id}/reject`
Rejects a `SUBMITTED` or `PENDING_APPROVAL` requisition (transitions status to `REJECTED`).
Request body (optional):
```json
{ "actor": "Procurement Officer", "comments": "Rejected due to budget constraints." }
```

---

# Purchase Orders API contract

Base URL: `/api/purchase-orders`

## `GET /purchase-orders?search={term}&status={status}&supplierId={id}`
Returns a list of purchase orders with optional text search (order number, supplier name, delivery address), status filter, and supplier filter. Sorted by newest first.

## `GET /purchase-orders/{id}`
Returns a single purchase order by ID including supplier details, linked requisition reference, line items, and audit timeline. Returns HTTP 404 if not found.

## `GET /purchase-orders/next-number`
Returns the next auto-generated sequential purchase order number (e.g., `{"nextNumber": "PO-2026-0002"}`).

## `GET /purchase-orders/metrics`
Returns procurement KPI metrics:
```json
{
  "totalOrders": 12,
  "draftOrders": 2,
  "issuedOrders": 4,
  "acknowledgedOrders": 2,
  "partiallyReceivedOrders": 1,
  "receivedOrders": 3,
  "cancelledOrders": 0,
  "totalCommittedSpend": 48250.00
}
```

## `GET /purchase-orders/approved-requisitions`
Returns approved requisitions that are eligible for purchase order conversion, including supplier details, requester, line items, and approval metadata.

## `POST /purchase-orders/from-requisition/{requisitionId}`
Generates a purchase order directly from an approved requisition.
- Validates that the requisition exists and its status is `APPROVED`.
- Validates that the associated supplier exists and has `ACTIVE` status.
- Prevents duplicate purchase orders for the same requisition.
- Generates a sequential `purchase_order_number` (`PO-YYYY-XXXX`).
- Deep-copies requisition line items into `purchase_order_items` preserving original quantities and prices.
- Calculates `subtotal`, `taxAmount`, `shippingAmount`, and `grandTotal` on the backend.
- Records initial audit history entry (`CREATED`).
- Returns HTTP 201 Created.

Example Request Body:
```json
{
  "orderDate": "2026-10-29",
  "expectedDeliveryDate": "2026-11-15",
  "paymentTerms": "Net 30 Days",
  "deliveryAddress": "Building 4, Dock B, IT Logistics Center, Austin, TX",
  "notes": "Deliver during standard business hours (8am - 4pm).",
  "taxAmount": 180.00,
  "shippingAmount": 50.00,
  "initialStatus": "ISSUED",
  "actor": "Procurement Specialist"
}
```

## `PUT /purchase-orders/{id}`
Updates editable fields of an existing purchase order (`expectedDeliveryDate`, `paymentTerms`, `deliveryAddress`, `taxAmount`, `shippingAmount`, `notes`).
- Grand total is automatically recalculated server-side.
- Modification is blocked if order is in a terminal status (`RECEIVED` or `CANCELLED`).
- Records an `UPDATED` audit record.
- Returns HTTP 200 OK.

Example Request Body:
```json
{
  "expectedDeliveryDate": "2026-11-20",
  "paymentTerms": "Net 45 Days",
  "deliveryAddress": "Building 5, Dock A, Austin, TX",
  "notes": "Expedited shipping requested.",
  "taxAmount": 180.00,
  "shippingAmount": 75.00,
  "actor": "Procurement Lead"
}
```

## `PATCH /purchase-orders/{id}/status`
Transitions a purchase order across its lifecycle states adhering to strict business validation rules.
- **Valid Transitions**:
  - `DRAFT` → `ISSUED`
  - `ISSUED` → `ACKNOWLEDGED`
  - `ACKNOWLEDGED` → `PARTIALLY_RECEIVED` or `RECEIVED`
  - `PARTIALLY_RECEIVED` → `RECEIVED`
  - Non-final states (`DRAFT`, `ISSUED`, `ACKNOWLEDGED`, `PARTIALLY_RECEIVED`) → `CANCELLED`
- Terminal states (`RECEIVED`, `CANCELLED`) cannot transition to any other status.
- Automatically captures actor, transition timestamp, and user comments into `purchase_order_audits`.
- Returns HTTP 200 OK with the updated order.

Example Request Body:
```json
{
  "status": "ACKNOWLEDGED",
  "actor": "Vendor Portal / Northstar Logistics",
  "comments": "Order accepted and scheduled for dispatch on Nov 10."
}
```

---

# Authentication & Security API contract (Spring Security 6 + JWT)

Base URL: `/api/auth`

Authentication uses stateless JSON Web Tokens (JWT) signed with HMAC-SHA256 (`HS256`).
Clients must include the token in protected requests via the HTTP header:
`Authorization: Bearer <jwt-token>`

## Environment Variables
| Variable | Description | Default |
| :--- | :--- | :--- |
| `JWT_SECRET` | 256-bit secret key used for signing tokens | `404E635266556A586E3272357538782F413F4428472B4B6250645367566B5970` |
| `JWT_EXPIRATION_MS` | Token validity duration in milliseconds | `86400000` (24 hours) |
| `ADMIN_INITIAL_EMAIL` | Initial administrator email | `admin@procura.com` |
| `ADMIN_INITIAL_PASSWORD` | Initial administrator password | Randomized 12-char password logged on first run |

---

## Role Permissions Matrix

| Endpoint | Method | Permitted Roles | Notes |
| :--- | :--- | :--- | :--- |
| `/api/auth/**` | `POST`, `GET` | Public / Anonymous | Register, login, and verify session |
| `/api/health` | `GET` | Public | System health check |
| `/api/suppliers/**` | `GET` | Authenticated (`EMPLOYEE`, `APPROVER`, `PROCUREMENT`, `ADMIN`) | View supplier list and details |
| `/api/suppliers/**` | `POST`, `PUT`, `PATCH` | `PROCUREMENT`, `ADMIN` | Create, update, or toggle supplier status |
| `/api/requisitions/**` | `GET` | Authenticated | View requisitions and metrics |
| `/api/requisitions` | `POST` | `EMPLOYEE`, `PROCUREMENT`, `ADMIN` | Create employee purchase requisition |
| `/api/requisitions/{id}/submit` | `POST` | `EMPLOYEE`, `PROCUREMENT`, `ADMIN` | Submit draft requisition for review |
| `/api/requisitions/{id}` | `PUT` | `EMPLOYEE`, `PROCUREMENT`, `ADMIN` | Edit draft/submitted requisition |
| `/api/requisitions/{id}` | `DELETE` | `EMPLOYEE`, `ADMIN` | Delete draft requisition |
| `/api/requisitions/{id}/approve` | `POST` | `APPROVER`, `ADMIN` | Verify and approve requisition |
| `/api/requisitions/{id}/reject` | `POST` | `APPROVER`, `ADMIN` | Reject requisition with justification |
| `/api/purchase-orders/**` | `GET` | Authenticated | View purchase orders and metrics |
| `/api/purchase-orders/**` | `POST`, `PUT`, `PATCH` | `PROCUREMENT`, `ADMIN` | Generate orders, update terms, change status |

*Actor Impersonation Prevention: Audit events and lifecycle updates derive the actor's verified name and email directly from the validated Spring Security context, preventing clients from spoofing approval or issuance actors.*

---

## `POST /auth/register`
Registers a new user account. Passwords are encrypted using BCrypt before persistence.
- Returns HTTP 201 Created with JWT and user profile.
- Returns HTTP 409 Conflict if email is already registered.
- Returns HTTP 400 Bad Request if fields fail validation.

Example Request Body:
```json
{
  "email": "sarah.jenkins@procura.com",
  "password": "SecurePassword123!",
  "name": "Sarah Jenkins",
  "role": "ROLE_EMPLOYEE"
}
```

Example Response Body (201 Created):
```json
{
  "token": "eyJhbGciOiJIUzI1NiJ9.eyJpZCI6MSwibmFtZSI6IlNhcmFoIEplbmtpbnMiLCJyb2xlIjoiUk9MRV9FTVBMT1lFRSI...",
  "tokenType": "Bearer",
  "expiresIn": 86400000,
  "user": {
    "id": 1,
    "email": "sarah.jenkins@procura.com",
    "name": "Sarah Jenkins",
    "role": "ROLE_EMPLOYEE",
    "active": true,
    "createdAt": "2026-10-29T14:55:00"
  }
}
```

---

## `POST /auth/login`
Authenticates user credentials and issues a fresh JWT.
- Returns HTTP 200 OK with JWT and user details.
- Returns HTTP 401 Unauthorized for invalid email or password.
- Returns HTTP 403 Forbidden if user account is deactivated.

Example Request Body:
```json
{
  "email": "admin@procura.com",
  "password": "Password123!"
}
```

Example Response Body (200 OK):
```json
{
  "token": "eyJhbGciOiJIUzI1NiJ9.eyJzdWIiOiJhZG1pbkBwcm9jdXJhLmNvbSIsImlkIjoxLCJuYW1lIjoiU3lzdGVtIEFkbWlu...",
  "tokenType": "Bearer",
  "expiresIn": 86400000,
  "user": {
    "id": 1,
    "email": "admin@procura.com",
    "name": "System Admin",
    "role": "ROLE_ADMIN",
    "active": true,
    "createdAt": "2026-10-29T14:55:00"
  }
}
```

---

## `GET /auth/me`
Retrieves the profile of the currently authenticated user from the SecurityContext.
- Header required: `Authorization: Bearer <jwt-token>`
- Returns HTTP 200 OK with user profile (excluding password hash).
- Returns HTTP 401 Unauthorized if token is missing, expired, or malformed.

---

# Procurement Analytics, Reports & Exports API Contract

Base URL: `/api/reports`
Security: Enforces Spring Security 6 Bearer JWT. Authorized roles: `ROLE_EMPLOYEE`, `ROLE_APPROVER`, `ROLE_PROCUREMENT`, `ROLE_ADMIN`.

## Filter Query Parameters (Applicable across endpoints)
- `startDate` (ISO `YYYY-MM-DD`): Earliest order/requisition date to filter.
- `endDate` (ISO `YYYY-MM-DD`): Latest order/requisition date to filter.
- `supplierId` (Long): Filter by supplier ID.
- `department` (String): Filter by requisition department.
- `requisitionStatus` (Enum): `DRAFT`, `SUBMITTED`, `PENDING_APPROVAL`, `APPROVED`, `REJECTED`.
- `orderStatus` (Enum): `DRAFT`, `ISSUED`, `ACKNOWLEDGED`, `PARTIALLY_RECEIVED`, `RECEIVED`, `CANCELLED`.
- *Validation Rule:* If `startDate` is after `endDate`, returns HTTP 400 Bad Request.

---

## `GET /reports/dashboard`
Returns high-level procurement metrics and KPIs aggregated dynamically across MySQL tables:
- `totalSuppliers`, `activeSuppliers`
- `totalRequisitions`, `pendingRequisitions`, `approvedRequisitions`
- `totalPurchaseOrders`, `issuedOrders`, `receivedOrders`, `cancelledOrders`
- `totalCommittedSpend`: Sum of order grand totals where status != `CANCELLED` (ensures cancelled orders are not counted as spend).
- `totalFulfilledSpend`: Sum of order grand totals where status == `RECEIVED`.

Example Response (200 OK):
```json
{
  "totalSuppliers": 6,
  "activeSuppliers": 5,
  "totalRequisitions": 12,
  "pendingRequisitions": 3,
  "approvedRequisitions": 7,
  "totalPurchaseOrders": 8,
  "issuedOrders": 3,
  "receivedOrders": 4,
  "cancelledOrders": 1,
  "totalCommittedSpend": 42150.00,
  "totalFulfilledSpend": 28400.00
}
```

---

## `GET /reports/spending-trends`
Returns month-by-month spending trends (last 12 months) for uncancelled orders with aggregated order count and total spend.
Example Response (200 OK):
```json
[
  { "month": "2026-05", "monthLabel": "May 2026", "orderCount": 2, "totalSpend": 6400.00 },
  { "month": "2026-06", "monthLabel": "Jun 2026", "orderCount": 5, "totalSpend": 18250.00 }
]
```

---

## `GET /reports/supplier-performance`
Returns top suppliers ranked by aggregated purchase order volume and spend (excluding cancelled orders).
Example Response (200 OK):
```json
[
  { "supplierId": 1, "supplierName": "Apex Technologies", "supplierCode": "SUP-1001", "orderCount": 4, "totalSpend": 18500.00 }
]
```

---

## `GET /reports/departments`
Returns department-wise requisition spend breakdown and requisition count for pipeline visibility.
Example Response (200 OK):
```json
[
  { "department": "Information Technology", "requisitionCount": 6, "totalAmount": 24500.00 },
  { "department": "Operations", "requisitionCount": 3, "totalAmount": 9200.00 }
]
```

---

## `GET /reports/purchase-orders?page={0}&size={10}`
Paginated register of purchase orders matching the specified filter criteria.
Returns `ReportPageResponse<PurchaseOrderResponse>` with total elements, total pages, current page, and records.

---

## `GET /reports/requisitions?page={0}&size={10}`
Paginated register of purchase requisitions matching the specified filter criteria.
Returns `ReportPageResponse<RequisitionResponse>` with pagination metadata.

---

## `GET /reports/export/excel/purchase-orders`
Generates and streams a styled, multi-sheet `.xlsx` workbook containing:
1. **Executive Summary Sheet**: Applied filter metadata, generation timestamp, and top-level KPI metrics (Total Orders, Net Spend, Fulfilled Spend).
2. **Orders Register Sheet**: Detailed tabular records with currency formatting, PO numbers, suppliers, line item counts, and status pills.
- *Formula Injection Security:* Safely sanitizes text fields starting with `=`, `+`, `-`, `@`, `\t`, `\r` by prefixing a single quote.
- Content-Type: `application/vnd.openxmlformats-officedocument.spreadsheetml.sheet`
- Content-Disposition: `attachment; filename="Purchase_Orders_Report_YYYYMMDD_HHmmss.xlsx"`

---

## `GET /reports/export/excel/requisitions`
Generates and streams a styled `.xlsx` workbook for requisitions with summary KPI sheet and detailed register sheet.
- Content-Type: `application/vnd.openxmlformats-officedocument.spreadsheetml.sheet`
- Content-Disposition: `attachment; filename="Requisitions_Report_YYYYMMDD_HHmmss.xlsx"`

---

## `GET /reports/export/pdf/purchase-order/{id}`
Generates a printable, branded PDF Purchase Order document containing:
- Application & organization header with document generation timestamp
- Two-column header layout: PO number, issue date, delivery date, status vs Supplier details
- Source requisition cross-reference
- Itemized tabular breakdown: Item name, description, quantity, unit of measure, unit price, and line totals
- Financial breakdown: Subtotal, Taxes, Shipping, and Grand Total
- Payment terms, delivery address, notes, and audit authorization footer
- Content-Type: `application/pdf`
- Content-Disposition: `attachment; filename="Purchase_Order_{PO_NUMBER}.pdf"`

---

## `GET /reports/export/pdf/requisition/{id}`
Generates an official PDF summary for an individual requisition with requester details, department, priority, justification, and line items.
- Content-Type: `application/pdf`
- Content-Disposition: `attachment; filename="Requisition_{REQ_NUMBER}.pdf"`

---

# Master Data, Workflow & Governance APIs

## `GET /suppliers/performance`
Returns per-supplier fulfillment metrics (total POs, fulfilled POs, fulfillment rate, committed spend, compliance status, performance rating).

## `POST /requisitions/{id}/escalate` & `GET /requisitions/exceptions`
Escalates pending requisitions and lists escalated, SLA-overdue, critical-priority, or rejected workflow exceptions.

## `GET/POST/PUT/PATCH /departments` & `/categories`
Manages organizational departments (cost center, budget, approval depth) and procurement categories.

## `GET/PUT /settings`
Reads and updates multi-level approval thresholds, SLA escalation days, default tax/shipping, and routing flags (`ROLE_ADMIN` for updates).

## `GET/POST/PATCH /users`
Admin endpoints for user provisioning, RBAC role & department assignment, and account activation/deactivation.

## `GET /audit-logs` & `GET/PATCH/POST /notifications`
System-wide security/activity audit log filtering and in-app workflow notification feed.




