import { useState, useEffect, useMemo } from 'react';
import {
  ShoppingCart, Plus, Search, RefreshCw, Eye, Pencil,
  CheckCircle2, AlertCircle, X, Send, Check, AlertTriangle,
  Clock, DollarSign, Building2, Calendar, FileText, ChevronRight,
  TrendingUp, ShieldAlert, ArrowUpDown, ChevronLeft, Truck,
  Package, PackageCheck, CheckCheck, Ban, ArrowRight, ClipboardCheck,
  Download
} from 'lucide-react';
import { purchaseOrdersApi, suppliersApi, reportsApi } from './api.js';

const PAYMENT_TERMS_OPTIONS = [
  'Net 30', 'Net 60', 'Net 15', 'Due on Receipt', '2% 10 Net 30', 'Immediate'
];

export default function PurchaseOrdersView({ onError, onNotice, user }) {
  const canManageOrders = !user || user.role === 'ROLE_PROCUREMENT' || user.role === 'ROLE_ADMIN';
  const [orders, setOrders] = useState([]);
  const [metrics, setMetrics] = useState(null);
  const [suppliers, setSuppliers] = useState([]);
  const [approvedRequisitions, setApprovedRequisitions] = useState([]);
  const [loading, setLoading] = useState(true);
  const [search, setSearch] = useState('');
  const [statusFilter, setStatusFilter] = useState('ALL');
  const [sortBy, setSortBy] = useState('DATE_DESC');

  // Modals state
  const [createModalOpen, setCreateModalOpen] = useState(false);
  const [detailsModalOpen, setDetailsModalOpen] = useState(false);
  const [editModalOpen, setEditModalOpen] = useState(false);
  const [statusModalOpen, setStatusModalOpen] = useState(false);

  // Selected records
  const [selectedOrder, setSelectedOrder] = useState(null);
  const [selectedReqForOrder, setSelectedReqForOrder] = useState(null);
  const [targetStatus, setTargetStatus] = useState('');
  const [statusActor, setStatusActor] = useState('Procurement Authority');
  const [statusComments, setStatusComments] = useState('');

  // Create form state
  const [createForm, setCreateForm] = useState({
    supplierId: '',
    orderDate: new Date().toISOString().split('T')[0],
    expectedDeliveryDate: '',
    paymentTerms: 'Net 30',
    deliveryAddress: 'Building 4, Tech Park, Madhapur, Hyderabad, Telangana 500081',
    taxAmount: '0.00',
    shippingAmount: '0.00',
    notes: '',
    actor: 'Procurement Officer'
  });

  // Edit form state
  const [editForm, setEditForm] = useState({
    expectedDeliveryDate: '',
    paymentTerms: 'Net 30',
    deliveryAddress: '',
    taxAmount: '0.00',
    shippingAmount: '0.00',
    notes: '',
    actor: 'Procurement Specialist'
  });

  const [submitting, setSubmitting] = useState(false);
  const [nextNumberPreview, setNextNumberPreview] = useState('PO-2026-0001');

  // Pagination state
  const [currentPage, setCurrentPage] = useState(1);
  const itemsPerPage = 8;
  const [exportingPdfId, setExportingPdfId] = useState(null);

  async function handleDownloadPoPdf(poId, poNumber) {
    setExportingPdfId(poId);
    try {
      if (onNotice) onNotice(`Generating official PDF for ${poNumber}...`);
      await reportsApi.downloadPoPdf(poId);
      if (onNotice) onNotice(`Purchase Order ${poNumber} PDF generated and downloaded.`);
    } catch (err) {
      if (onError) onError(`Failed to download PDF for ${poNumber}: ${err.message}`);
    } finally {
      setExportingPdfId(null);
    }
  }

  async function loadData() {
    setLoading(true);
    try {
      const [orderList, metricsData, supList, approvedReqs] = await Promise.all([
        purchaseOrdersApi.list({ search, status: statusFilter }),
        purchaseOrdersApi.getMetrics().catch(() => null),
        suppliersApi.list('').catch(() => []),
        purchaseOrdersApi.getApprovedRequisitions().catch(() => [])
      ]);
      setOrders(orderList || []);
      setMetrics(metricsData);
      setSuppliers((supList || []).filter(s => s.status === 'ACTIVE'));
      setApprovedRequisitions(approvedReqs || []);
    } catch (err) {
      onError?.(err.message || 'Failed to load purchase orders');
    } finally {
      setLoading(false);
    }
  }

  useEffect(() => {
    loadData();
  }, [statusFilter]);

  useEffect(() => {
    const timer = setTimeout(() => {
      loadData();
    }, 250);
    return () => clearTimeout(timer);
  }, [search]);

  // Sort orders
  const sortedOrders = useMemo(() => {
    const list = Array.isArray(orders) ? [...orders] : [];
    switch (sortBy) {
      case 'DATE_ASC':
        return list.sort((a, b) => new Date(a.orderDate) - new Date(b.orderDate));
      case 'AMOUNT_DESC':
        return list.sort((a, b) => Number(b.grandTotal || 0) - Number(a.grandTotal || 0));
      case 'AMOUNT_ASC':
        return list.sort((a, b) => Number(a.grandTotal || 0) - Number(b.grandTotal || 0));
      case 'STATUS':
        return list.sort((a, b) => (a.status || '').localeCompare(b.status || ''));
      case 'DATE_DESC':
      default:
        return list.sort((a, b) => new Date(b.createdAt || b.orderDate) - new Date(a.createdAt || a.orderDate));
    }
  }, [orders, sortBy]);

  // Paginated list
  const paginatedOrders = useMemo(() => {
    const start = (currentPage - 1) * itemsPerPage;
    return sortedOrders.slice(start, start + itemsPerPage);
  }, [sortedOrders, currentPage]);

  const totalPages = Math.ceil(sortedOrders.length / itemsPerPage) || 1;

  async function openCreateFlow() {
    try {
      const numRes = await purchaseOrdersApi.getNextNumber();
      setNextNumberPreview(numRes.nextNumber || 'PO-2026-0001');
      const approved = await purchaseOrdersApi.getApprovedRequisitions();
      setApprovedRequisitions(approved || []);
      if (approved && approved.length > 0) {
        selectRequisition(approved[0]);
      } else {
        setSelectedReqForOrder(null);
      }
    } catch {
      setNextNumberPreview('PO-2026-XXXX');
    }
    setCreateModalOpen(true);
  }

  function selectRequisition(req) {
    setSelectedReqForOrder(req);
    const today = new Date().toISOString().split('T')[0];
    const subtotal = req.items?.reduce((sum, it) => sum + (Number(it.lineTotal) || 0), 0) || 0;
    const estimatedTax = (subtotal * 0.05).toFixed(2); // 5% default estimated tax

    setCreateForm({
      supplierId: req.supplierId || '',
      orderDate: today,
      expectedDeliveryDate: req.requiredDeliveryDate || today,
      paymentTerms: 'Net 30',
      deliveryAddress: 'Building 4, Tech Park, Madhapur, Hyderabad, Telangana 500081',
      taxAmount: estimatedTax,
      shippingAmount: '50.00',
      notes: `Generated from approved Requisition ${req.requisitionNumber} (${req.department}). Justification: ${req.businessJustification}`,
      actor: 'Procurement Officer'
    });
  }

  const computedCreateTotals = useMemo(() => {
    if (!selectedReqForOrder) return { subtotal: 0, tax: 0, shipping: 0, grandTotal: 0 };
    const subtotal = selectedReqForOrder.items?.reduce((sum, it) => sum + (Number(it.lineTotal) || 0), 0) || 0;
    const tax = parseFloat(createForm.taxAmount) || 0;
    const shipping = parseFloat(createForm.shippingAmount) || 0;
    return {
      subtotal,
      tax,
      shipping,
      grandTotal: subtotal + tax + shipping
    };
  }, [selectedReqForOrder, createForm.taxAmount, createForm.shippingAmount]);

  async function handleCreateOrder(directIssue = true) {
    if (!selectedReqForOrder) {
      onError?.('Please select an approved requisition to generate a purchase order.');
      return;
    }
    if (!createForm.supplierId) {
      onError?.('Please select an active supplier for this purchase order.');
      return;
    }
    if (!createForm.expectedDeliveryDate) {
      onError?.('Expected delivery date is required.');
      return;
    }
    if (new Date(createForm.expectedDeliveryDate) < new Date(createForm.orderDate)) {
      onError?.('Expected delivery date cannot be before the order date.');
      return;
    }
    if (!createForm.deliveryAddress.trim()) {
      onError?.('Delivery address is required.');
      return;
    }

    setSubmitting(true);
    try {
      const payload = {
        supplierId: Number(createForm.supplierId),
        orderDate: createForm.orderDate,
        expectedDeliveryDate: createForm.expectedDeliveryDate,
        paymentTerms: createForm.paymentTerms,
        deliveryAddress: createForm.deliveryAddress.trim(),
        taxAmount: parseFloat(createForm.taxAmount) || 0,
        shippingAmount: parseFloat(createForm.shippingAmount) || 0,
        notes: createForm.notes.trim(),
        status: directIssue ? 'ISSUED' : 'DRAFT',
        actor: createForm.actor.trim() || 'Procurement Officer'
      };

      const created = await purchaseOrdersApi.createFromRequisition(selectedReqForOrder.id, payload);
      onNotice?.(`Purchase Order ${created.purchaseOrderNumber} successfully generated in ${created.status} status!`);
      setCreateModalOpen(false);
      await loadData();
    } catch (e) {
      onError?.(e.message);
    } finally {
      setSubmitting(false);
    }
  }

  async function openDetails(order) {
    try {
      const full = await purchaseOrdersApi.get(order.id);
      setSelectedOrder(full);
      setDetailsModalOpen(true);
    } catch (e) {
      onError?.(e.message);
    }
  }

  function openEdit(order) {
    if (order.status === 'RECEIVED' || order.status === 'CANCELLED') {
      onError?.(`Cannot modify an order with status ${order.status}`);
      return;
    }
    setSelectedOrder(order);
    setEditForm({
      expectedDeliveryDate: order.expectedDeliveryDate,
      paymentTerms: order.paymentTerms || 'Net 30',
      deliveryAddress: order.deliveryAddress,
      taxAmount: String(order.taxAmount || '0.00'),
      shippingAmount: String(order.shippingAmount || '0.00'),
      notes: order.notes || '',
      actor: 'Procurement Specialist'
    });
    setEditModalOpen(true);
  }

  async function handleUpdateOrder(e) {
    e.preventDefault();
    if (!selectedOrder) return;
    setSubmitting(true);
    try {
      const payload = {
        expectedDeliveryDate: editForm.expectedDeliveryDate,
        paymentTerms: editForm.paymentTerms,
        deliveryAddress: editForm.deliveryAddress.trim(),
        taxAmount: parseFloat(editForm.taxAmount) || 0,
        shippingAmount: parseFloat(editForm.shippingAmount) || 0,
        notes: editForm.notes.trim(),
        actor: editForm.actor.trim() || 'Procurement Specialist'
      };

      const updated = await purchaseOrdersApi.update(selectedOrder.id, payload);
      onNotice?.(`Purchase Order ${updated.purchaseOrderNumber} updated successfully.`);
      setEditModalOpen(false);
      if (detailsModalOpen) setSelectedOrder(updated);
      await loadData();
    } catch (err) {
      onError?.(err.message);
    } finally {
      setSubmitting(false);
    }
  }

  function promptStatusChange(order, nextStatus) {
    setSelectedOrder(order);
    setTargetStatus(nextStatus);
    setStatusActor('Procurement Specialist');
    let defaultComment = `Status updated to ${nextStatus}`;
    if (nextStatus === 'ISSUED') defaultComment = 'Official purchase order transmitted to vendor.';
    if (nextStatus === 'ACKNOWLEDGED') defaultComment = 'Vendor acknowledged receipt and confirmed order fulfillment.';
    if (nextStatus === 'PARTIALLY_RECEIVED') defaultComment = 'Partial shipment received and inspected at warehouse dock.';
    if (nextStatus === 'RECEIVED') defaultComment = 'All items fully received, inspected, and verified against PO specs.';
    if (nextStatus === 'CANCELLED') defaultComment = 'Order cancelled due to procurement adjustment.';
    setStatusComments(defaultComment);
    setStatusModalOpen(true);
  }

  async function executeStatusChange() {
    if (!selectedOrder || !targetStatus) return;
    setSubmitting(true);
    try {
      const updated = await purchaseOrdersApi.changeStatus(
        selectedOrder.id,
        targetStatus,
        statusActor.trim() || 'Procurement Authority',
        statusComments.trim()
      );
      onNotice?.(`Order ${updated.purchaseOrderNumber} status changed to ${targetStatus}!`);
      setStatusModalOpen(false);
      if (detailsModalOpen) setSelectedOrder(updated);
      await loadData();
    } catch (err) {
      onError?.(err.message);
    } finally {
      setSubmitting(false);
    }
  }

  return (
    <div className="purchase-orders-view">
      {/* Metrics Row */}
      <section className="metrics-grid">
        <article className="metric-card">
          <div className="metric-top">
            <span>Total Purchase Orders</span>
            <span className="metric-icon blue"><ShoppingCart size={18} /></span>
          </div>
          <div className="metric-value">{metrics ? String(metrics.totalOrders).padStart(2, '0') : '--'}</div>
          <div className="metric-bottom">
            <span>Orders logged</span>
            <span className="metric-trend blue">All Orders</span>
          </div>
        </article>

        <article className="metric-card">
          <div className="metric-top">
            <span>Issued / Active</span>
            <span className="metric-icon amber"><Send size={18} /></span>
          </div>
          <div className="metric-value">{metrics ? String((metrics.issuedCount || 0) + (metrics.acknowledgedCount || 0)).padStart(2, '0') : '--'}</div>
          <div className="metric-bottom">
            <span>Active with vendors</span>
            <span className="metric-trend amber">In Progress</span>
          </div>
        </article>

        <article className="metric-card">
          <div className="metric-top">
            <span>Fulfilled / Received</span>
            <span className="metric-icon green"><PackageCheck size={18} /></span>
          </div>
          <div className="metric-value">{metrics ? String(metrics.receivedCount).padStart(2, '0') : '--'}</div>
          <div className="metric-bottom">
            <span>Completed receipts</span>
            <span className="metric-trend green">Fulfilled</span>
          </div>
        </article>

        <article className="metric-card">
          <div className="metric-top">
            <span>Total Committed Spend</span>
            <span className="metric-icon violet"><DollarSign size={18} /></span>
          </div>
          <div className="metric-value">
            {metrics && metrics.totalCommittedSpend != null
              ? `$${Number(metrics.totalCommittedSpend).toLocaleString('en-US', { minimumFractionDigits: 2, maximumFractionDigits: 2 })}`
              : '$0.00'}
          </div>
          <div className="metric-bottom">
            <span>Received: ${metrics ? Number(metrics.receivedSpend || 0).toLocaleString('en-US', { minimumFractionDigits: 0 }) : 0}</span>
            <span className="metric-trend violet">Committed</span>
          </div>
        </article>
      </section>

      {/* Orders Table Card */}
      <section className="table-card">
        <div className="table-header">
          <div>
            <h2>
              Purchase Orders <span className="count-pill">{sortedOrders.length}</span>
            </h2>
            <p>Generate, issue, and manage official binding purchase orders from approved requisitions.</p>
          </div>
          <div className="table-actions">
            {canManageOrders && (
              <button className="primary-button" onClick={openCreateFlow}>
                <Plus size={16} /> Generate PO from Requisition
              </button>
            )}
            <button className="secondary-button" onClick={loadData} title="Refresh records">
              <RefreshCw size={15} />
            </button>
          </div>
        </div>

        {/* Filters and Search Toolbar */}
        <div style={{ padding: '12px 22px', borderBottom: '1px solid #edf0f5', background: '#fafbfd' }}>
          <div className="filters-row">
            <label className="search-box" style={{ width: '270px' }}>
              <Search size={16} />
              <input
                id="search-orders"
                name="search"
                value={search}
                onChange={e => setSearch(e.target.value)}
                placeholder="Search PO#, supplier, address..."
                aria-label="Search purchase orders"
              />
              {search && (
                <button onClick={() => setSearch('')} aria-label="Clear search">
                  <X size={14} />
                </button>
              )}
            </label>

            <select
              id="filter-po-status"
              name="statusFilter"
              className="filter-select"
              value={statusFilter}
              onChange={e => { setStatusFilter(e.target.value); setCurrentPage(1); }}
              aria-label="Filter by status"
            >
              <option value="ALL">All Order Statuses</option>
              <option value="DRAFT">Draft</option>
              <option value="ISSUED">Issued</option>
              <option value="ACKNOWLEDGED">Acknowledged</option>
              <option value="PARTIALLY_RECEIVED">Partially Received</option>
              <option value="RECEIVED">Received</option>
              <option value="CANCELLED">Cancelled</option>
            </select>

            <select
              id="filter-po-sort"
              name="sortBy"
              className="filter-select"
              value={sortBy}
              onChange={e => setSortBy(e.target.value)}
              aria-label="Sort orders"
            >
              <option value="DATE_DESC">Order Date (Newest first)</option>
              <option value="DATE_ASC">Order Date (Oldest first)</option>
              <option value="AMOUNT_DESC">Grand Total (High to Low)</option>
              <option value="AMOUNT_ASC">Grand Total (Low to High)</option>
              <option value="STATUS">Order Status</option>
            </select>
          </div>
        </div>

        {/* Orders Table */}
        <div className="table-scroll">
          <table>
            <thead>
              <tr>
                <th>PO NUMBER</th>
                <th>REQUISITION REF</th>
                <th>SUPPLIER</th>
                <th>ORDER DATE</th>
                <th>DELIVERY DATE</th>
                <th>PAYMENT TERMS</th>
                <th>GRAND TOTAL</th>
                <th>STATUS</th>
                <th className="actions-head">ACTIONS</th>
              </tr>
            </thead>
            <tbody>
              {loading ? (
                <tr>
                  <td colSpan="9">
                    <div className="loading-state">
                      <span className="spinner" /> Loading purchase order records...
                    </div>
                  </td>
                </tr>
              ) : paginatedOrders.length === 0 ? (
                <tr>
                  <td colSpan="9">
                    <div className="empty-state">
                      <div className="empty-icon"><ShoppingCart size={23} /></div>
                      <b>{search || statusFilter !== 'ALL' ? 'No matching purchase orders' : 'No purchase orders yet'}</b>
                      <p>
                        {search || statusFilter !== 'ALL'
                          ? 'Try adjusting your search query or status filter.'
                          : 'Select an approved purchase requisition to issue your first purchase order.'}
                      </p>
                      <button className="primary-button small" onClick={openCreateFlow}>
                        <Plus size={15} /> Generate PO from Requisition
                      </button>
                    </div>
                  </td>
                </tr>
              ) : (
                paginatedOrders.map(po => (
                  <tr key={po.id}>
                    <td>
                      <button
                        onClick={() => openDetails(po)}
                        className="supplier-code"
                        style={{ border: 'none', cursor: 'pointer', textAlign: 'left' }}
                        title="View PO Details"
                      >
                        {po.purchaseOrderNumber}
                      </button>
                    </td>
                    <td>
                      {po.requisitionId ? (
                        <span className="badge-req-ref">
                          <ClipboardCheck size={12} /> PR #{po.requisitionId}
                        </span>
                      ) : (
                        <span style={{ color: '#94a3b8', fontSize: '10px' }}>Direct PO</span>
                      )}
                    </td>
                    <td>
                      <div className="supplier-cell" style={{ minWidth: '160px' }}>
                        <div>
                          <b>{po.supplierName}</b>
                          <small>{po.deliveryAddress || 'Address not specified'}</small>
                        </div>
                      </div>
                    </td>
                    <td>{po.orderDate}</td>
                    <td>
                      <span style={{ color: '#475569', fontWeight: 500 }}>{po.expectedDeliveryDate}</span>
                    </td>
                    <td>
                      <span className="category-chip">{po.paymentTerms}</span>
                    </td>
                    <td>
                      <b style={{ color: '#0f172a', fontVariantNumeric: 'tabular-nums' }}>
                        ${Number(po.grandTotal || 0).toLocaleString('en-US', { minimumFractionDigits: 2, maximumFractionDigits: 2 })}
                      </b>
                      <small style={{ display: 'block', color: '#94a3b8', fontSize: '9px' }}>
                        {po.items?.length || 0} item{po.items?.length === 1 ? '' : 's'}
                      </small>
                    </td>
                    <td>
                      <span className={`status-pill status-${po.status.toLowerCase()}`}>
                        <i />
                        {po.status.replace('_', ' ')}
                      </span>
                    </td>
                    <td>
                      <div className="row-actions">
                        <button onClick={() => openDetails(po)} title="View Order Details" aria-label="View Details">
                          <Eye size={15} />
                        </button>

                        <button
                          onClick={() => handleDownloadPoPdf(po.id, po.purchaseOrderNumber)}
                          title="Download Official PDF"
                          aria-label={`Download PDF for ${po.purchaseOrderNumber}`}
                          disabled={exportingPdfId === po.id}
                          style={{ color: '#0284c7' }}
                        >
                          <Download size={15} />
                        </button>

                        {canManageOrders && (
                          <>
                            {(po.status === 'DRAFT' || po.status === 'ISSUED') && (
                              <button onClick={() => openEdit(po)} title="Edit Order Terms" aria-label="Edit">
                                <Pencil size={15} />
                              </button>
                            )}

                            {po.status === 'DRAFT' && (
                              <button onClick={() => promptStatusChange(po, 'ISSUED')} title="Issue Purchase Order" style={{ color: '#2563eb' }}>
                                <Send size={14} />
                              </button>
                            )}

                            {po.status === 'ISSUED' && (
                              <button onClick={() => promptStatusChange(po, 'ACKNOWLEDGED')} title="Vendor Acknowledged" style={{ color: '#4f46e5' }}>
                                <Check size={15} />
                              </button>
                            )}

                            {(po.status === 'ACKNOWLEDGED' || po.status === 'PARTIALLY_RECEIVED') && (
                              <button onClick={() => promptStatusChange(po, 'RECEIVED')} title="Mark as Received" style={{ color: '#16a34a' }}>
                                <CheckCheck size={15} />
                              </button>
                            )}

                            {po.status !== 'RECEIVED' && po.status !== 'CANCELLED' && (
                              <button onClick={() => promptStatusChange(po, 'CANCELLED')} title="Cancel Order" style={{ color: '#ef4444' }}>
                                <Ban size={14} />
                              </button>
                            )}
                          </>
                        )}
                      </div>
                    </td>
                  </tr>
                ))
              )}
            </tbody>
          </table>
        </div>

        {/* Table Footer with Pagination */}
        <div className="table-footer">
          <span>
            Showing <b>{sortedOrders.length > 0 ? (currentPage - 1) * itemsPerPage + 1 : 0}</b> to{' '}
            <b>{Math.min(currentPage * itemsPerPage, sortedOrders.length)}</b> of{' '}
            <b>{sortedOrders.length}</b> purchase order{sortedOrders.length === 1 ? '' : 's'}
          </span>

          {totalPages > 1 && (
            <div className="pagination-controls">
              <button
                className="page-btn"
                disabled={currentPage === 1}
                onClick={() => setCurrentPage(p => Math.max(p - 1, 1))}
              >
                <ChevronLeft size={14} />
              </button>
              {Array.from({ length: totalPages }, (_, i) => i + 1).map(p => (
                <button
                  key={p}
                  className={`page-btn ${currentPage === p ? 'active' : ''}`}
                  onClick={() => setCurrentPage(p)}
                >
                  {p}
                </button>
              ))}
              <button
                className="page-btn"
                disabled={currentPage === totalPages}
                onClick={() => setCurrentPage(p => Math.min(p + 1, totalPages))}
              >
                <ChevronRight size={14} />
              </button>
            </div>
          )}

          <span><span className="live-dot" /> MySQL Orders Connected</span>
        </div>
      </section>

      {/* CREATE PURCHASE ORDER FROM APPROVED REQUISITION MODAL */}
      {createModalOpen && (
        <div className="modal-backdrop" onMouseDown={e => { if (e.target === e.currentTarget) setCreateModalOpen(false); }}>
          <section className="modal modal-large" role="dialog" aria-modal="true" aria-labelledby="po-create-title">
            <div className="modal-head">
              <div>
                <div className="eyebrow"><span className="eyebrow-line" /> PO GENERATION WORKFLOW</div>
                <h2 id="po-create-title">Generate Purchase Order from Approved Requisition</h2>
                <p>Convert verified and budget-cleared purchase requests into legally binding vendor purchase orders.</p>
              </div>
              <button className="icon-button" onClick={() => setCreateModalOpen(false)} aria-label="Close dialog">
                <X size={18} />
              </button>
            </div>

            {/* STEP 1: APPROVED REQUISITIONS PICKER */}
            <div style={{ marginBottom: '16px' }}>
              <span style={{ fontSize: '11px', fontWeight: 700, color: '#334155', display: 'block', marginBottom: '8px' }}>
                1. Select an Approved Requisition ({approvedRequisitions.length} available)
              </span>

              {approvedRequisitions.length === 0 ? (
                <div style={{ padding: '16px', background: '#f8fafc', border: '1px dashed #cbd5e1', borderRadius: '8px', textAlign: 'center', fontSize: '11px', color: '#64748b' }}>
                  <AlertCircle size={18} style={{ color: '#eab308', display: 'inline', verticalAlign: '-4px', marginRight: '6px' }} />
                  No unassigned approved requisitions available. Please approve a requisition first under the <b>Requisitions</b> tab.
                </div>
              ) : (
                <div className="approved-reqs-picker">
                  {approvedRequisitions.map(req => {
                    const isSelected = selectedReqForOrder?.id === req.id;
                    return (
                      <div
                        key={req.id}
                        className={`approved-req-card ${isSelected ? 'selected' : ''}`}
                        onClick={() => selectRequisition(req)}
                      >
                        <div className="approved-req-info">
                          <b>{req.requisitionNumber} — {req.requesterName} ({req.department})</b>
                          <small>Delivery by {req.requiredDeliveryDate} · {req.items?.length || 0} line items · Preferred: {req.supplierName || 'Not specified'}</small>
                        </div>
                        <div className="approved-req-meta">
                          <b>${Number(req.totalAmount).toLocaleString('en-US', { minimumFractionDigits: 2, maximumFractionDigits: 2 })}</b>
                          <small>{isSelected ? '✓ SELECTED' : 'Click to select'}</small>
                        </div>
                      </div>
                    );
                  })}
                </div>
              )}
            </div>

            {/* STEP 2: ORDER CONFIGURATION */}
            {selectedReqForOrder && (
              <form onSubmit={e => { e.preventDefault(); handleCreateOrder(true); }}>
                <span style={{ fontSize: '11px', fontWeight: 700, color: '#334155', display: 'block', marginBottom: '10px' }}>
                  2. Review & Finalize Order Specifications
                </span>

                <div className="form-grid">
                  <div className="form-field">
                    <span>PO Number</span>
                    <input value={nextNumberPreview} disabled style={{ background: '#f8fafc', color: '#64748b' }} />
                  </div>

                  <div className="form-field">
                    <span>Requisition Reference</span>
                    <input value={`${selectedReqForOrder.requisitionNumber} (${selectedReqForOrder.department})`} disabled style={{ background: '#f8fafc', color: '#64748b' }} />
                  </div>

                  <div className="form-field">
                    <span>Selected Supplier <i>*</i></span>
                    <select
                      required
                      value={createForm.supplierId}
                      onChange={e => setCreateForm({ ...createForm, supplierId: e.target.value })}
                    >
                      <option value="">-- Choose active supplier --</option>
                      {suppliers.map(s => (
                        <option key={s.id} value={s.id}>
                          {s.name} ({s.supplierCode} - {s.category})
                        </option>
                      ))}
                    </select>
                  </div>

                  <div className="form-field">
                    <span>Payment Terms <i>*</i></span>
                    <select
                      value={createForm.paymentTerms}
                      onChange={e => setCreateForm({ ...createForm, paymentTerms: e.target.value })}
                    >
                      {PAYMENT_TERMS_OPTIONS.map(term => (
                        <option key={term} value={term}>{term}</option>
                      ))}
                    </select>
                  </div>

                  <div className="form-field">
                    <span>Order Date</span>
                    <input
                      type="date"
                      required
                      value={createForm.orderDate}
                      onChange={e => setCreateForm({ ...createForm, orderDate: e.target.value })}
                    />
                  </div>

                  <div className="form-field">
                    <span>Expected Delivery Date <i>*</i></span>
                    <input
                      type="date"
                      required
                      min={createForm.orderDate}
                      value={createForm.expectedDeliveryDate}
                      onChange={e => setCreateForm({ ...createForm, expectedDeliveryDate: e.target.value })}
                    />
                  </div>

                  <div className="form-field wide">
                    <span>Delivery Address <i>*</i></span>
                    <input
                      required
                      maxLength="500"
                      value={createForm.deliveryAddress}
                      onChange={e => setCreateForm({ ...createForm, deliveryAddress: e.target.value })}
                    />
                  </div>

                  <div className="form-field">
                    <span>Tax Amount ($)</span>
                    <input
                      type="number"
                      step="0.01"
                      min="0"
                      value={createForm.taxAmount}
                      onChange={e => setCreateForm({ ...createForm, taxAmount: e.target.value })}
                    />
                  </div>

                  <div className="form-field">
                    <span>Shipping / Freight ($)</span>
                    <input
                      type="number"
                      step="0.01"
                      min="0"
                      value={createForm.shippingAmount}
                      onChange={e => setCreateForm({ ...createForm, shippingAmount: e.target.value })}
                    />
                  </div>

                  <div className="form-field wide">
                    <span>Special Notes & Instructions for Vendor</span>
                    <textarea
                      rows="2"
                      value={createForm.notes}
                      onChange={e => setCreateForm({ ...createForm, notes: e.target.value })}
                      placeholder="Packaging instructions, receiving dock notes, delivery hours..."
                    />
                  </div>
                </div>

                {/* LINE ITEMS PREVIEW */}
                <div className="items-section">
                  <div className="items-section-header">
                    <h3>Imported Line Items ({selectedReqForOrder.items?.length || 0})</h3>
                    <span style={{ fontSize: '10px', color: '#16a34a', fontWeight: 700 }}>
                      ✓ Locked from approved requisition
                    </span>
                  </div>

                  <div className="items-table-wrap">
                    <table className="items-table">
                      <thead>
                        <tr>
                          <th>ITEM NAME</th>
                          <th>SPECIFICATION</th>
                          <th>QTY & UNIT</th>
                          <th style={{ textAlign: 'right' }}>UNIT PRICE</th>
                          <th style={{ textAlign: 'right' }}>LINE TOTAL</th>
                        </tr>
                      </thead>
                      <tbody>
                        {selectedReqForOrder.items?.map((it, idx) => (
                          <tr key={idx}>
                            <td><b>{it.itemName}</b></td>
                            <td><small style={{ color: '#64748b' }}>{it.description || '--'}</small></td>
                            <td>{it.quantity} {it.unitOfMeasure}</td>
                            <td style={{ textAlign: 'right' }}>${Number(it.estimatedUnitPrice).toFixed(2)}</td>
                            <td style={{ textAlign: 'right', fontWeight: 700 }}>${Number(it.lineTotal).toFixed(2)}</td>
                          </tr>
                        ))}
                      </tbody>
                    </table>
                  </div>

                  {/* FINANCIAL BREAKDOWN */}
                  <div style={{ display: 'flex', justifyContent: 'flex-end', marginTop: '14px' }}>
                    <div className="cost-breakdown-card">
                      <div className="cost-row">
                        <span>Items Subtotal:</span>
                        <b>${computedCreateTotals.subtotal.toFixed(2)}</b>
                      </div>
                      <div className="cost-row">
                        <span>Estimated Tax:</span>
                        <b>+ ${computedCreateTotals.tax.toFixed(2)}</b>
                      </div>
                      <div className="cost-row">
                        <span>Shipping & Handling:</span>
                        <b>+ ${computedCreateTotals.shipping.toFixed(2)}</b>
                      </div>
                      <div className="cost-row grand-total">
                        <span>Grand Total:</span>
                        <b>${computedCreateTotals.grandTotal.toFixed(2)}</b>
                      </div>
                    </div>
                  </div>
                </div>

                {/* MODAL FOOTER */}
                <div className="modal-footer" style={{ marginTop: '20px' }}>
                  <button type="button" className="secondary-button" onClick={() => setCreateModalOpen(false)}>
                    Cancel
                  </button>
                  <button
                    type="button"
                    className="secondary-button"
                    disabled={submitting}
                    onClick={() => handleCreateOrder(false)}
                  >
                    Save as Draft PO
                  </button>
                  <button
                    type="submit"
                    className="primary-button"
                    disabled={submitting}
                  >
                    <Send size={15} /> Issue Purchase Order
                  </button>
                </div>
              </form>
            )}
          </section>
        </div>
      )}

      {/* PURCHASE ORDER DETAILS MODAL */}
      {detailsModalOpen && selectedOrder && (
        <div className="modal-backdrop" onMouseDown={e => { if (e.target === e.currentTarget) setDetailsModalOpen(false); }}>
          <section className="modal modal-large" role="dialog" aria-modal="true" aria-labelledby="po-details-title">
            <div className="modal-head">
              <div>
                <div className="eyebrow"><span className="eyebrow-line" /> PURCHASE ORDER DETAILS</div>
                <div style={{ display: 'flex', alignItems: 'center', gap: '10px', marginTop: '6px' }}>
                  <h2 id="po-details-title" style={{ margin: 0 }}>{selectedOrder.purchaseOrderNumber}</h2>
                  <span className={`status-pill status-${selectedOrder.status.toLowerCase()}`}>
                    <i /> {selectedOrder.status.replace('_', ' ')}
                  </span>
                  {selectedOrder.requisitionId && (
                    <span className="badge-req-ref">
                      <ClipboardCheck size={12} /> PR #{selectedOrder.requisitionId}
                    </span>
                  )}
                </div>
              </div>
              <div style={{ display: 'flex', alignItems: 'center', gap: '8px' }}>
                <button
                  type="button"
                  className="secondary-button"
                  onClick={() => handleDownloadPoPdf(selectedOrder.id, selectedOrder.purchaseOrderNumber)}
                  disabled={exportingPdfId === selectedOrder.id}
                  style={{ display: 'inline-flex', alignItems: 'center', gap: '6px', padding: '6px 12px', fontSize: '12px' }}
                  title="Download Official Purchase Order PDF"
                >
                  <Download size={14} /> {exportingPdfId === selectedOrder.id ? 'Exporting...' : 'Export PDF'}
                </button>
                <button className="icon-button" onClick={() => setDetailsModalOpen(false)} aria-label="Close dialog">
                  <X size={18} />
                </button>
              </div>
            </div>

            <div className="details-grid">
              {/* LEFT COLUMN: Metadata & Line Items */}
              <div>
                <div className="detail-card">
                  <h4>Order Summary</h4>
                  <div className="detail-pairs">
                    <div className="detail-item">
                      <span>Vendor / Supplier</span>
                      <b>{selectedOrder.supplierName}</b>
                    </div>
                    <div className="detail-item">
                      <span>Payment Terms</span>
                      <b>{selectedOrder.paymentTerms}</b>
                    </div>
                    <div className="detail-item">
                      <span>Order Date</span>
                      <b>{selectedOrder.orderDate}</b>
                    </div>
                    <div className="detail-item">
                      <span>Expected Delivery</span>
                      <b>{selectedOrder.expectedDeliveryDate}</b>
                    </div>
                    <div className="detail-item" style={{ gridColumn: '1 / -1' }}>
                      <span>Delivery Address</span>
                      <b>{selectedOrder.deliveryAddress}</b>
                    </div>
                  </div>

                  {selectedOrder.notes && (
                    <div className="justification-box">
                      <span style={{ fontSize: '10px', color: '#64748b', fontWeight: 700, textTransform: 'uppercase' }}>
                        Instructions & Notes
                      </span>
                      <p>{selectedOrder.notes}</p>
                    </div>
                  )}
                </div>

                <div style={{ marginTop: '16px' }}>
                  <h4 style={{ font: '700 12px Manrope, sans-serif', color: '#334155', textTransform: 'uppercase', marginBottom: '10px' }}>
                    Purchased Items ({selectedOrder.items?.length || 0})
                  </h4>
                  <div className="items-table-wrap">
                    <table className="items-table">
                      <thead>
                        <tr>
                          <th>ITEM</th>
                          <th>QTY & UNIT</th>
                          <th style={{ textAlign: 'right' }}>UNIT PRICE</th>
                          <th style={{ textAlign: 'right' }}>LINE TOTAL</th>
                        </tr>
                      </thead>
                      <tbody>
                        {selectedOrder.items?.map((it, idx) => (
                          <tr key={idx}>
                            <td>
                              <b>{it.itemName}</b>
                              {it.description && <small style={{ display: 'block', color: '#64748b' }}>{it.description}</small>}
                            </td>
                            <td>{it.quantity} {it.unitOfMeasure}</td>
                            <td style={{ textAlign: 'right' }}>${Number(it.unitPrice).toFixed(2)}</td>
                            <td style={{ textAlign: 'right', fontWeight: 700 }}>${Number(it.lineTotal).toFixed(2)}</td>
                          </tr>
                        ))}
                      </tbody>
                    </table>
                  </div>

                  {/* FINANCIAL BREAKDOWN */}
                  <div style={{ display: 'flex', justifyContent: 'flex-end', marginTop: '12px' }}>
                    <div className="cost-breakdown-card">
                      <div className="cost-row">
                        <span>Items Subtotal:</span>
                        <b>${Number(selectedOrder.subtotal).toFixed(2)}</b>
                      </div>
                      <div className="cost-row">
                        <span>Tax:</span>
                        <b>+ ${Number(selectedOrder.taxAmount).toFixed(2)}</b>
                      </div>
                      <div className="cost-row">
                        <span>Shipping:</span>
                        <b>+ ${Number(selectedOrder.shippingAmount).toFixed(2)}</b>
                      </div>
                      <div className="cost-row grand-total">
                        <span>Grand Total:</span>
                        <b>${Number(selectedOrder.grandTotal).toFixed(2)}</b>
                      </div>
                    </div>
                  </div>
                </div>
              </div>

              {/* RIGHT COLUMN: Audit / Status History */}
              <div>
                <div className="detail-card" style={{ height: '100%', boxSizing: 'border-box' }}>
                  <h4>Order Lifecycle Audit</h4>
                  {selectedOrder.auditHistory && selectedOrder.auditHistory.length > 0 ? (
                    <ul className="timeline-list">
                      {selectedOrder.auditHistory.map((h, idx) => {
                        let dotClass = 'dot-submitted';
                        if (h.toStatus === 'RECEIVED') dotClass = 'dot-approved';
                        if (h.toStatus === 'CANCELLED') dotClass = 'dot-rejected';
                        return (
                          <li key={idx} className="timeline-item">
                            <span className={`timeline-dot ${dotClass}`} />
                            <div className="timeline-info">
                              <b>{h.action} {h.toStatus ? `→ ${h.toStatus}` : ''}</b>
                              <small>By: {h.actor} · {h.actionDate ? new Date(h.actionDate).toLocaleString() : ''}</small>
                              {h.comments && <p>"{h.comments}"</p>}
                            </div>
                          </li>
                        );
                      })}
                    </ul>
                  ) : (
                    <p style={{ fontSize: '11px', color: '#94a3b8' }}>No order history recorded yet.</p>
                  )}
                </div>
              </div>
            </div>

            {/* MODAL WORKFLOW ACTIONS */}
            <div className="workflow-actions">
              <button className="secondary-button" onClick={() => setDetailsModalOpen(false)}>
                Close
              </button>

              <button
                type="button"
                className="secondary-button"
                onClick={() => handleDownloadPoPdf(selectedOrder.id, selectedOrder.purchaseOrderNumber)}
                disabled={exportingPdfId === selectedOrder.id}
                style={{ display: 'inline-flex', alignItems: 'center', gap: '6px' }}
              >
                <Download size={14} /> Download PDF
              </button>

              {(selectedOrder.status === 'DRAFT' || selectedOrder.status === 'ISSUED') && (
                <button className="secondary-button" onClick={() => openEdit(selectedOrder)}>
                  <Pencil size={14} /> Edit Order Terms
                </button>
              )}

              {selectedOrder.status === 'DRAFT' && (
                <button className="btn-submit" onClick={() => promptStatusChange(selectedOrder, 'ISSUED')}>
                  <Send size={14} /> Issue Purchase Order
                </button>
              )}

              {selectedOrder.status === 'ISSUED' && (
                <button className="primary-button" onClick={() => promptStatusChange(selectedOrder, 'ACKNOWLEDGED')}>
                  <Check size={14} /> Vendor Acknowledged
                </button>
              )}

              {selectedOrder.status === 'ACKNOWLEDGED' && (
                <>
                  <button className="secondary-button" onClick={() => promptStatusChange(selectedOrder, 'PARTIALLY_RECEIVED')}>
                    <Package size={14} /> Mark Partially Received
                  </button>
                  <button className="btn-approve" onClick={() => promptStatusChange(selectedOrder, 'RECEIVED')}>
                    <CheckCheck size={14} /> Mark Fully Received
                  </button>
                </>
              )}

              {selectedOrder.status === 'PARTIALLY_RECEIVED' && (
                <button className="btn-approve" onClick={() => promptStatusChange(selectedOrder, 'RECEIVED')}>
                  <CheckCheck size={14} /> Complete Full Receipt
                </button>
              )}

              {selectedOrder.status !== 'RECEIVED' && selectedOrder.status !== 'CANCELLED' && (
                <button className="btn-reject" onClick={() => promptStatusChange(selectedOrder, 'CANCELLED')}>
                  <Ban size={14} /> Cancel Order
                </button>
              )}
            </div>
          </section>
        </div>
      )}

      {/* EDIT ORDER TERMS MODAL */}
      {editModalOpen && selectedOrder && (
        <div className="modal-backdrop" onMouseDown={e => { if (e.target === e.currentTarget) setEditModalOpen(false); }}>
          <section className="modal" role="dialog" aria-modal="true" aria-labelledby="edit-order-title">
            <div className="modal-head">
              <div>
                <div className="eyebrow"><span className="eyebrow-line" /> EDIT PURCHASE ORDER</div>
                <h2 id="edit-order-title">Update Terms for {selectedOrder.purchaseOrderNumber}</h2>
                <p>Modify delivery schedule, payment terms, or shipping charges.</p>
              </div>
              <button className="icon-button" onClick={() => setEditModalOpen(false)} aria-label="Close dialog">
                <X size={18} />
              </button>
            </div>

            <form onSubmit={handleUpdateOrder}>
              <div className="form-grid">
                <div className="form-field">
                  <span>Expected Delivery Date <i>*</i></span>
                  <input
                    type="date"
                    required
                    min={selectedOrder.orderDate}
                    value={editForm.expectedDeliveryDate}
                    onChange={e => setEditForm({ ...editForm, expectedDeliveryDate: e.target.value })}
                  />
                </div>

                <div className="form-field">
                  <span>Payment Terms <i>*</i></span>
                  <select
                    value={editForm.paymentTerms}
                    onChange={e => setEditForm({ ...editForm, paymentTerms: e.target.value })}
                  >
                    {PAYMENT_TERMS_OPTIONS.map(term => (
                      <option key={term} value={term}>{term}</option>
                    ))}
                  </select>
                </div>

                <div className="form-field">
                  <span>Tax Amount ($)</span>
                  <input
                    type="number"
                    step="0.01"
                    min="0"
                    value={editForm.taxAmount}
                    onChange={e => setEditForm({ ...editForm, taxAmount: e.target.value })}
                  />
                </div>

                <div className="form-field">
                  <span>Shipping Cost ($)</span>
                  <input
                    type="number"
                    step="0.01"
                    min="0"
                    value={editForm.shippingAmount}
                    onChange={e => setEditForm({ ...editForm, shippingAmount: e.target.value })}
                  />
                </div>

                <div className="form-field wide">
                  <span>Delivery Address <i>*</i></span>
                  <input
                    required
                    value={editForm.deliveryAddress}
                    onChange={e => setEditForm({ ...editForm, deliveryAddress: e.target.value })}
                  />
                </div>

                <div className="form-field wide">
                  <span>Special Notes</span>
                  <textarea
                    rows="2"
                    value={editForm.notes}
                    onChange={e => setEditForm({ ...editForm, notes: e.target.value })}
                  />
                </div>
              </div>

              <div className="modal-footer" style={{ marginTop: '20px' }}>
                <button type="button" className="secondary-button" onClick={() => setEditModalOpen(false)}>
                  Cancel
                </button>
                <button type="submit" className="primary-button" disabled={submitting}>
                  Save Changes
                </button>
              </div>
            </form>
          </section>
        </div>
      )}

      {/* STATUS TRANSITION CONFIRMATION MODAL */}
      {statusModalOpen && selectedOrder && (
        <div className="modal-backdrop" onMouseDown={e => { if (e.target === e.currentTarget) setStatusModalOpen(false); }}>
          <section className="modal" style={{ maxWidth: '480px' }} role="dialog" aria-modal="true">
            <div className="modal-head">
              <div>
                <div className="eyebrow"><span className="eyebrow-line" /> ORDER WORKFLOW TRANSITION</div>
                <h2>Transition to {targetStatus.replace('_', ' ')}</h2>
                <p>Record status update for <b>{selectedOrder.purchaseOrderNumber}</b> ({selectedOrder.supplierName}).</p>
              </div>
              <button className="icon-button" onClick={() => setStatusModalOpen(false)} aria-label="Close dialog">
                <X size={18} />
              </button>
            </div>

            <div style={{ display: 'flex', flexDirection: 'column', gap: '14px' }}>
              <div className="form-field">
                <span>Authorized Actor Name <i>*</i></span>
                <input
                  required
                  value={statusActor}
                  onChange={e => setStatusActor(e.target.value)}
                  placeholder="e.g. Procurement Officer"
                />
              </div>

              <div className="form-field">
                <span>Transition Notes / Reason <i>*</i></span>
                <textarea
                  required
                  rows="3"
                  value={statusComments}
                  onChange={e => setStatusComments(e.target.value)}
                  placeholder="Enter audit comment for this transition..."
                />
              </div>
            </div>

            <div className="modal-footer" style={{ marginTop: '20px' }}>
              <button type="button" className="secondary-button" onClick={() => setStatusModalOpen(false)}>
                Cancel
              </button>
              <button
                type="button"
                className={targetStatus === 'CANCELLED' ? 'btn-reject' : 'btn-approve'}
                disabled={submitting}
                onClick={executeStatusChange}
              >
                Confirm {targetStatus.replace('_', ' ')}
              </button>
            </div>
          </section>
        </div>
      )}
    </div>
  );
}
