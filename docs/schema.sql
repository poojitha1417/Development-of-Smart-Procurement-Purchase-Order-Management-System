CREATE DATABASE IF NOT EXISTS smart_procurement_db
  CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE smart_procurement_db;

CREATE TABLE IF NOT EXISTS suppliers (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  supplier_code VARCHAR(30) NOT NULL UNIQUE,
  name VARCHAR(150) NOT NULL,
  email VARCHAR(150) NOT NULL,
  phone VARCHAR(30),
  category VARCHAR(100) NOT NULL,
  address VARCHAR(500),
  status ENUM('ACTIVE','INACTIVE') NOT NULL DEFAULT 'ACTIVE',
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  UNIQUE KEY uk_suppliers_email (email),
  INDEX idx_suppliers_name (name),
  INDEX idx_suppliers_status (status),
  INDEX idx_suppliers_category (category)
);

INSERT IGNORE INTO suppliers
(supplier_code, name, email, phone, category, address, status)
VALUES
('SUP-1001', 'Apex Office Solutions', 'contact@apex.example', '9876543210', 'Office Supplies', 'Hyderabad, Telangana', 'ACTIVE'),
('SUP-1002', 'Greenline Industrial', 'sales@greenline.example', '9876501234', 'Industrial Equipment', 'Warangal, Telangana', 'ACTIVE'),
('SUP-1003', 'Northstar Technology', 'hello@northstar.example', '9123456780', 'IT Equipment', 'Bengaluru, Karnataka', 'INACTIVE');

CREATE TABLE IF NOT EXISTS requisitions (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  requisition_number VARCHAR(30) NOT NULL UNIQUE,
  requester_name VARCHAR(150) NOT NULL,
  department VARCHAR(100) NOT NULL,
  requisition_date DATE NOT NULL,
  required_delivery_date DATE NOT NULL,
  priority ENUM('LOW', 'MEDIUM', 'HIGH', 'CRITICAL') NOT NULL DEFAULT 'MEDIUM',
  status ENUM('DRAFT', 'SUBMITTED', 'PENDING_APPROVAL', 'APPROVED', 'REJECTED') NOT NULL DEFAULT 'DRAFT',
  business_justification TEXT NOT NULL,
  supplier_id BIGINT NULL,
  supplier_name VARCHAR(150) NULL,
  total_amount DECIMAL(12, 2) NOT NULL DEFAULT 0.00,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  INDEX idx_req_number (requisition_number),
  INDEX idx_req_status (status),
  INDEX idx_req_priority (priority),
  INDEX idx_req_department (department),
  INDEX idx_req_date (requisition_date),
  CONSTRAINT fk_requisitions_supplier FOREIGN KEY (supplier_id) REFERENCES suppliers(id) ON DELETE SET NULL
);

CREATE TABLE IF NOT EXISTS requisition_items (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  requisition_id BIGINT NOT NULL,
  item_name VARCHAR(200) NOT NULL,
  description VARCHAR(500),
  quantity INT NOT NULL,
  unit_of_measure VARCHAR(50) NOT NULL,
  estimated_unit_price DECIMAL(12, 2) NOT NULL,
  line_total DECIMAL(12, 2) NOT NULL,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  INDEX idx_items_requisition (requisition_id),
  CONSTRAINT fk_items_requisition FOREIGN KEY (requisition_id) REFERENCES requisitions(id) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS requisition_approvals (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  requisition_id BIGINT NOT NULL,
  action VARCHAR(50) NOT NULL,
  actor VARCHAR(150) NOT NULL,
  comments VARCHAR(500),
  action_date TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  INDEX idx_approvals_requisition (requisition_id),
  CONSTRAINT fk_approvals_requisition FOREIGN KEY (requisition_id) REFERENCES requisitions(id) ON DELETE CASCADE
);

-- Seed initial sample requisitions
INSERT IGNORE INTO requisitions 
(id, requisition_number, requester_name, department, requisition_date, required_delivery_date, priority, status, business_justification, supplier_id, supplier_name, total_amount)
VALUES
(1, 'PR-2026-0001', 'Sarah Jenkins', 'Information Technology', '2026-10-20', '2026-11-15', 'HIGH', 'APPROVED', 'Upgrading development workstations for the incoming engineering cohort.', 3, 'Northstar Technology', 3450.00),
(2, 'PR-2026-0002', 'Marcus Vance', 'Operations', '2026-10-24', '2026-11-10', 'MEDIUM', 'PENDING_APPROVAL', 'Replacement packaging supplies and high-durability barcode scanners for Warehouse B.', 2, 'Greenline Industrial', 1850.50),
(3, 'PR-2026-0003', 'Elena Rostova', 'Human Resources', '2026-10-28', '2026-11-05', 'LOW', 'DRAFT', 'Ergonomic desk accessories and monitor risers for onboarding batch.', 1, 'Apex Office Solutions', 620.00),
(4, 'PR-2026-0004', 'David Kim', 'Research & Development', '2026-10-25', '2026-10-31', 'CRITICAL', 'SUBMITTED', 'Urgent replacement of thermal sensor units for laboratory testing chamber.', 2, 'Greenline Industrial', 4890.00);

-- Seed line items for sample requisitions
INSERT IGNORE INTO requisition_items
(id, requisition_id, item_name, description, quantity, unit_of_measure, estimated_unit_price, line_total)
VALUES
(1, 1, 'Dell UltraSharp 27" 4K Monitor', 'USB-C hub monitors with height adjustment', 5, 'Units', 450.00, 2250.00),
(2, 1, 'Logitech MX Master 3S Mouse', 'Wireless ergonomic productivity mouse', 10, 'Units', 95.00, 950.00),
(3, 1, 'Cat6 Ethernet Cables (50ft)', 'Snagless shielded patch cables', 10, 'Packs', 25.00, 250.00),

(4, 2, 'Industrial Handheld Barcode Scanner', 'IP65 ruggedized 2D barcode scanner', 2, 'Units', 650.00, 1300.00),
(5, 2, 'Heavy-Duty Packaging Tape', 'Reinforced fiberglass carton sealing tape (36 rolls)', 5, 'Boxes', 110.10, 550.50),

(6, 3, 'Adjustable Ergonomic Monitor Stand', 'Heavy duty dual riser with drawer', 8, 'Units', 55.00, 440.00),
(7, 3, 'Memory Foam Keyboard Wrist Rest', 'Non-slip gel infused support', 12, 'Units', 15.00, 180.00),

(8, 4, 'High-Precision Thermal Sensors', 'Type-K thermocouple temperature probes (-50 to 500C)', 6, 'Units', 815.00, 4890.00);

-- Seed approval histories for sample requisitions
INSERT IGNORE INTO requisition_approvals
(requisition_id, action, actor, comments, action_date)
VALUES
(1, 'CREATED', 'Sarah Jenkins', 'Requisition created as draft', '2026-10-20 09:30:00'),
(1, 'SUBMITTED', 'Sarah Jenkins', 'Submitted for department review', '2026-10-20 10:15:00'),
(1, 'APPROVED', 'VP of Engineering', 'Approved for Q4 engineering workspace budget.', '2026-10-21 14:00:00'),

(2, 'CREATED', 'Marcus Vance', 'Drafted requisition', '2026-10-24 11:00:00'),
(2, 'SUBMITTED', 'Marcus Vance', 'Submitted for operations manager review', '2026-10-24 11:30:00'),

(3, 'CREATED', 'Elena Rostova', 'Draft saved for HR onboarding accessories', '2026-10-28 15:45:00'),

(4, 'CREATED', 'David Kim', 'Created critical lab sensor requisition', '2026-10-25 08:20:00'),
(4, 'SUBMITTED', 'David Kim', 'Immediate procurement needed for testing chamber #3', '2026-10-25 08:35:00');

-- ========================================================
-- Purchase Orders Schema (Weeks 5-6)
-- ========================================================
CREATE TABLE IF NOT EXISTS purchase_orders (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  purchase_order_number VARCHAR(30) NOT NULL UNIQUE,
  requisition_id BIGINT NULL,
  supplier_id BIGINT NOT NULL,
  supplier_name VARCHAR(150) NOT NULL,
  order_date DATE NOT NULL,
  expected_delivery_date DATE NOT NULL,
  status ENUM('DRAFT', 'ISSUED', 'ACKNOWLEDGED', 'PARTIALLY_RECEIVED', 'RECEIVED', 'CANCELLED') NOT NULL DEFAULT 'DRAFT',
  subtotal DECIMAL(12, 2) NOT NULL DEFAULT 0.00,
  tax_amount DECIMAL(12, 2) NOT NULL DEFAULT 0.00,
  shipping_amount DECIMAL(12, 2) NOT NULL DEFAULT 0.00,
  grand_total DECIMAL(12, 2) NOT NULL DEFAULT 0.00,
  payment_terms VARCHAR(100) NOT NULL DEFAULT 'Net 30',
  delivery_address VARCHAR(500) NOT NULL,
  notes TEXT,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  INDEX idx_po_number (purchase_order_number),
  INDEX idx_po_status (status),
  INDEX idx_po_order_date (order_date),
  INDEX idx_po_requisition (requisition_id),
  INDEX idx_po_supplier (supplier_id),
  UNIQUE KEY uk_po_requisition (requisition_id),
  CONSTRAINT fk_po_requisition FOREIGN KEY (requisition_id) REFERENCES requisitions(id) ON DELETE SET NULL,
  CONSTRAINT fk_po_supplier FOREIGN KEY (supplier_id) REFERENCES suppliers(id)
);

CREATE TABLE IF NOT EXISTS purchase_order_items (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  purchase_order_id BIGINT NOT NULL,
  requisition_item_id BIGINT NULL,
  item_name VARCHAR(200) NOT NULL,
  description VARCHAR(500),
  quantity INT NOT NULL,
  unit_of_measure VARCHAR(50) NOT NULL,
  unit_price DECIMAL(12, 2) NOT NULL,
  line_total DECIMAL(12, 2) NOT NULL,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  INDEX idx_po_items_order (purchase_order_id),
  CONSTRAINT fk_po_items_order FOREIGN KEY (purchase_order_id) REFERENCES purchase_orders(id) ON DELETE CASCADE,
  CONSTRAINT fk_po_items_req_item FOREIGN KEY (requisition_item_id) REFERENCES requisition_items(id) ON DELETE SET NULL
);

CREATE TABLE IF NOT EXISTS purchase_order_audits (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  purchase_order_id BIGINT NOT NULL,
  action VARCHAR(50) NOT NULL,
  from_status VARCHAR(30),
  to_status VARCHAR(30),
  actor VARCHAR(150) NOT NULL,
  comments VARCHAR(500),
  action_date TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  INDEX idx_po_audits_order (purchase_order_id),
  CONSTRAINT fk_po_audits_order FOREIGN KEY (purchase_order_id) REFERENCES purchase_orders(id) ON DELETE CASCADE
);

-- Seed initial sample Purchase Order from approved PR-2026-0001
INSERT IGNORE INTO purchase_orders
(id, purchase_order_number, requisition_id, supplier_id, supplier_name, order_date, expected_delivery_date, status, subtotal, tax_amount, shipping_amount, grand_total, payment_terms, delivery_address, notes)
VALUES
(1, 'PO-2026-0001', 1, 3, 'Northstar Technology', '2026-10-22', '2026-11-15', 'ISSUED', 3450.00, 172.50, 50.00, 3672.50, 'Net 30', 'Building 4, Tech Park, Madhapur, Hyderabad, Telangana 500081', 'Deliver to IT Receiving Dock B. Fragile computer monitors.');

-- Seed items for PO-2026-0001
INSERT IGNORE INTO purchase_order_items
(id, purchase_order_id, requisition_item_id, item_name, description, quantity, unit_of_measure, unit_price, line_total)
VALUES
(1, 1, 1, 'Dell UltraSharp 27" 4K Monitor', 'USB-C hub monitors with height adjustment', 5, 'Units', 450.00, 2250.00),
(2, 1, 2, 'Logitech MX Master 3S Mouse', 'Wireless ergonomic productivity mouse', 10, 'Units', 95.00, 950.00),
(3, 1, 3, 'Cat6 Ethernet Cables (50ft)', 'Snagless shielded patch cables', 10, 'Packs', 25.00, 250.00);

-- Seed audit trail for PO-2026-0001
INSERT IGNORE INTO purchase_order_audits
(purchase_order_id, action, from_status, to_status, actor, comments, action_date)
VALUES
(1, 'CREATED', NULL, 'DRAFT', 'Procurement Officer', 'Generated from approved Requisition PR-2026-0001', '2026-10-22 10:00:00'),
(1, 'STATUS_CHANGE', 'DRAFT', 'ISSUED', 'Procurement Manager', 'Official Purchase Order issued to Northstar Technology', '2026-10-22 11:30:00');

-- ========================================================
-- Authentication Schema (Weeks 7-8)
-- ========================================================
CREATE TABLE IF NOT EXISTS users (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  email VARCHAR(150) NOT NULL UNIQUE,
  password_hash VARCHAR(255) NOT NULL,
  name VARCHAR(150) NOT NULL,
  role ENUM('ROLE_EMPLOYEE', 'ROLE_APPROVER', 'ROLE_PROCUREMENT', 'ROLE_ADMIN') NOT NULL,
  active BOOLEAN NOT NULL DEFAULT TRUE,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  UNIQUE KEY uk_users_email (email),
  INDEX idx_users_role (role),
  INDEX idx_users_active (active)
);



