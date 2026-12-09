-- ========================================================
-- Smart Procurement System: Purchase Requisition Schema
-- ========================================================
USE smart_procurement_db;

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
