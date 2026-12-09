-- ==============================================================================
-- Procura Smart Procurement Cloud - Production Schema Migration
-- Database: MySQL 8.0+
-- Encoding: UTF-8 (utf8mb4 / utf8mb4_unicode_ci)
-- ==============================================================================

CREATE DATABASE IF NOT EXISTS smart_procurement_db
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;

USE smart_procurement_db;

-- ------------------------------------------------------------------------------
-- 1. Users Table (Authentication & RBAC)
-- ------------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS users (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  email VARCHAR(150) NOT NULL UNIQUE,
  password_hash VARCHAR(255) NOT NULL,
  name VARCHAR(150) NOT NULL,
  role ENUM('ROLE_EMPLOYEE', 'ROLE_APPROVER', 'ROLE_PROCUREMENT', 'ROLE_ADMIN') NOT NULL,
  active BOOLEAN NOT NULL DEFAULT TRUE,
  department VARCHAR(100),
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  UNIQUE KEY uk_users_email (email),
  INDEX idx_users_role (role),
  INDEX idx_users_active (active)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ------------------------------------------------------------------------------
-- 2. Suppliers Table (Supplier Master Data)
-- ------------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS suppliers (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  supplier_code VARCHAR(30) NOT NULL UNIQUE,
  name VARCHAR(150) NOT NULL,
  email VARCHAR(150) NOT NULL,
  phone VARCHAR(30),
  category VARCHAR(100) NOT NULL,
  address VARCHAR(500),
  status ENUM('ACTIVE', 'INACTIVE') NOT NULL DEFAULT 'ACTIVE',
  compliance_status ENUM('COMPLIANT', 'PENDING_REVIEW', 'NON_COMPLIANT') NOT NULL DEFAULT 'COMPLIANT',
  performance_rating DECIMAL(3, 2) NOT NULL DEFAULT 4.50,
  tax_id VARCHAR(60),
  compliance_notes VARCHAR(500),
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  UNIQUE KEY uk_suppliers_code (supplier_code),
  UNIQUE KEY uk_suppliers_email (email),
  INDEX idx_suppliers_name (name),
  INDEX idx_suppliers_status (status),
  INDEX idx_suppliers_category (category)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ------------------------------------------------------------------------------
-- 3. Requisitions Table (Purchase Requests)
-- ------------------------------------------------------------------------------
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
  required_approval_levels INT NOT NULL DEFAULT 1,
  current_approval_level INT NOT NULL DEFAULT 0,
  escalated BOOLEAN NOT NULL DEFAULT FALSE,
  escalation_reason VARCHAR(500),
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  UNIQUE KEY uk_requisitions_number (requisition_number),
  INDEX idx_req_status (status),
  INDEX idx_req_priority (priority),
  INDEX idx_req_department (department),
  INDEX idx_req_date (requisition_date),
  CONSTRAINT fk_requisitions_supplier FOREIGN KEY (supplier_id) REFERENCES suppliers(id) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ------------------------------------------------------------------------------
-- 4. Requisition Items Table (Multi-Item Specification)
-- ------------------------------------------------------------------------------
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
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ------------------------------------------------------------------------------
-- 5. Requisition Approvals Table (Audit History)
-- ------------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS requisition_approvals (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  requisition_id BIGINT NOT NULL,
  action VARCHAR(50) NOT NULL,
  actor VARCHAR(150) NOT NULL,
  comments VARCHAR(500),
  action_date TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  INDEX idx_approvals_requisition (requisition_id),
  CONSTRAINT fk_approvals_requisition FOREIGN KEY (requisition_id) REFERENCES requisitions(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ------------------------------------------------------------------------------
-- 6. Purchase Orders Table (Order Fulfillment Lifecycle)
-- ------------------------------------------------------------------------------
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
  UNIQUE KEY uk_po_number (purchase_order_number),
  UNIQUE KEY uk_po_requisition (requisition_id),
  INDEX idx_po_status (status),
  INDEX idx_po_order_date (order_date),
  INDEX idx_po_supplier (supplier_id),
  CONSTRAINT fk_po_requisition FOREIGN KEY (requisition_id) REFERENCES requisitions(id) ON DELETE SET NULL,
  CONSTRAINT fk_po_supplier FOREIGN KEY (supplier_id) REFERENCES suppliers(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ------------------------------------------------------------------------------
-- 7. Purchase Order Items Table (Line Items)
-- ------------------------------------------------------------------------------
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
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ------------------------------------------------------------------------------
-- 8. Purchase Order Audits Table (Order Audit Trail)
-- ------------------------------------------------------------------------------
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
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ------------------------------------------------------------------------------
-- 9. Departments Table (Master Data & Approval Hierarchies)
-- ------------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS departments (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  code VARCHAR(20) NOT NULL UNIQUE,
  name VARCHAR(120) NOT NULL UNIQUE,
  cost_center VARCHAR(40) NOT NULL,
  manager_name VARCHAR(150) NOT NULL,
  manager_email VARCHAR(150),
  annual_budget DECIMAL(14, 2) NOT NULL DEFAULT 0.00,
  approval_levels INT NOT NULL DEFAULT 1,
  active BOOLEAN NOT NULL DEFAULT TRUE,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ------------------------------------------------------------------------------
-- 10. Procurement Categories Table
-- ------------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS procurement_categories (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  code VARCHAR(30) NOT NULL UNIQUE,
  name VARCHAR(100) NOT NULL UNIQUE,
  description VARCHAR(400),
  default_approval_level INT NOT NULL DEFAULT 1,
  active BOOLEAN NOT NULL DEFAULT TRUE,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ------------------------------------------------------------------------------
-- 11. Procurement Settings Table (Workflow & Threshold Governance)
-- ------------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS procurement_settings (
  id BIGINT PRIMARY KEY,
  organization_name VARCHAR(150) NOT NULL DEFAULT 'Acme Corporation',
  currency_code VARCHAR(10) NOT NULL DEFAULT 'USD',
  default_tax_rate DECIMAL(5, 2) NOT NULL DEFAULT 8.00,
  default_shipping_amount DECIMAL(10, 2) NOT NULL DEFAULT 25.00,
  level2_approval_threshold DECIMAL(12, 2) NOT NULL DEFAULT 5000.00,
  level3_approval_threshold DECIMAL(12, 2) NOT NULL DEFAULT 25000.00,
  escalation_sla_days INT NOT NULL DEFAULT 5,
  auto_route_by_threshold BOOLEAN NOT NULL DEFAULT TRUE,
  email_alerts_enabled BOOLEAN NOT NULL DEFAULT TRUE,
  updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ------------------------------------------------------------------------------
-- 12. Audit Logs Table (System Activity & Security Audit)
-- ------------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS audit_logs (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  module VARCHAR(50) NOT NULL,
  action VARCHAR(80) NOT NULL,
  entity_type VARCHAR(60),
  entity_id VARCHAR(60),
  actor_email VARCHAR(150),
  actor_name VARCHAR(150) NOT NULL,
  actor_role VARCHAR(40),
  details VARCHAR(1000),
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  INDEX idx_audit_module (module),
  INDEX idx_audit_created (created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ------------------------------------------------------------------------------
-- 13. Workflow Notifications Table
-- ------------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS workflow_notifications (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  title VARCHAR(150) NOT NULL,
  message VARCHAR(500) NOT NULL,
  category VARCHAR(40) NOT NULL,
  target_role VARCHAR(40) DEFAULT 'ALL',
  related_id VARCHAR(60),
  is_read BOOLEAN NOT NULL DEFAULT FALSE,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  INDEX idx_notif_read (is_read)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
