-- ========================================================
-- Smart Procurement System: Purchase Order Schema (Weeks 5-6)
-- ========================================================
USE smart_procurement_db;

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
