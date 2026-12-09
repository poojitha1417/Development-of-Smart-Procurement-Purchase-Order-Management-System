import { useState, useEffect, useMemo } from 'react';
import {
  ClipboardList, Plus, Search, RefreshCw, Eye, Pencil, Trash2,
  CheckCircle2, AlertCircle, X, Send, Check, AlertTriangle,
  Clock, DollarSign, Building2, Calendar, FileText, ChevronRight,
  TrendingUp, ShieldAlert, ArrowUpDown, ChevronLeft, Download
} from 'lucide-react';
import { requisitionsApi, suppliersApi, reportsApi, departmentsApi } from './api.js';

const DEPARTMENTS = [
  'Information Technology',
  'Operations',
  'Human Resources',
  'Research & Development',
  'Finance & Accounting',
  'Marketing & Sales',
  'Facilities & Admin'
];

const UNITS_OF_MEASURE = [
  'Units', 'Boxes', 'Packs', 'Kg', 'Liters', 'Meters', 'Hours', 'Licenses', 'Sets'
];

const emptyItem = () => ({
  id: null,
  itemName: '',
  description: '',
  quantity: 1,
  unitOfMeasure: 'Units',
  estimatedUnitPrice: ''
});

export default function RequisitionsView({ onError, onNotice, user }) {
  const canApprove = !user || user.role === 'ROLE_APPROVER' || user.role === 'ROLE_ADMIN';
  const canCreate = !user || user.role === 'ROLE_EMPLOYEE' || user.role === 'ROLE_PROCUREMENT' || user.role === 'ROLE_ADMIN';
  const [requisitions, setRequisitions] = useState([]);
  const [metrics, setMetrics] = useState(null);
  const [suppliers, setSuppliers] = useState([]);
  const [departmentOptions, setDepartmentOptions] = useState(DEPARTMENTS);
  const [loading, setLoading] = useState(true);
  const [search, setSearch] = useState('');
  const [statusFilter, setStatusFilter] = useState('ALL');
  const [priorityFilter, setPriorityFilter] = useState('ALL');
  const [sortBy, setSortBy] = useState('DATE_DESC');

  // Modals state
  const [formModalOpen, setFormModalOpen] = useState(false);
  const [detailsModalOpen, setDetailsModalOpen] = useState(false);
  const [decisionModalOpen, setDecisionModalOpen] = useState(false);
  const [decisionType, setDecisionType] = useState('APPROVE'); // 'APPROVE' or 'REJECT'
  const [decisionReq, setDecisionReq] = useState(null);
  const [decisionComments, setDecisionComments] = useState('');
  const [decisionActor, setDecisionActor] = useState('Procurement Manager');

  // Form state
  const [editingReq, setEditingReq] = useState(null);
  const [nextNumberPreview, setNextNumberPreview] = useState('PR-2026-0001');
  const [formData, setFormData] = useState({
    requesterName: 'Sarah Jenkins',
    department: 'Information Technology',
    requisitionDate: new Date().toISOString().split('T')[0],
    requiredDeliveryDate: '',
    priority: 'MEDIUM',
    supplierId: '',
    businessJustification: '',
    items: [emptyItem()]
  });
  const [selectedReq, setSelectedReq] = useState(null);
  const [submitting, setSubmitting] = useState(false);

  // Pagination state
  const [currentPage, setCurrentPage] = useState(1);
  const itemsPerPage = 8;
  const [exportingPdfId, setExportingPdfId] = useState(null);

  async function handleDownloadReqPdf(reqId, reqNumber) {
    setExportingPdfId(reqId);
    try {
      if (onNotice) onNotice(`Generating PDF summary for ${reqNumber}...`);
      await reportsApi.downloadRequisitionPdf(reqId);
      if (onNotice) onNotice(`Requisition ${reqNumber} PDF generated and downloaded.`);
    } catch (err) {
      if (onError) onError(`Failed to download PDF for ${reqNumber}: ${err.message}`);
    } finally {
      setExportingPdfId(null);
    }
  }

  async function loadData() {
    setLoading(true);
    try {
      const [reqList, metricsData, supList, deptList] = await Promise.all([
        requisitionsApi.list({ search, status: statusFilter, priority: priorityFilter }),
        requisitionsApi.getMetrics().catch(() => null),
        suppliersApi.list('').catch(() => []),
        departmentsApi.list().catch(() => [])
      ]);
      setRequisitions(reqList || []);
      setMetrics(metricsData);
      setSuppliers((supList || []).filter(s => s.status === 'ACTIVE'));
      if (deptList && deptList.length > 0) {
        const activeNames = deptList.filter(d => d.active).map(d => d.name);
        if (activeNames.length > 0) setDepartmentOptions(activeNames);
      }
    } catch (err) {
      onError?.(err.message || 'Failed to load purchase requisitions');
    } finally {
      setLoading(false);
    }
  }

  useEffect(() => {
    loadData();
  }, [statusFilter, priorityFilter]);

  useEffect(() => {
    const timer = setTimeout(() => {
      loadData();
    }, 250);
    return () => clearTimeout(timer);
  }, [search]);

  // Sort requisitions
  const sortedRequisitions = useMemo(() => {
    const list = [...requisitions];
    switch (sortBy) {
      case 'DATE_ASC':
        return list.sort((a, b) => new Date(a.requisitionDate) - new Date(b.requisitionDate));
      case 'AMOUNT_DESC':
        return list.sort((a, b) => Number(b.totalAmount || 0) - Number(a.totalAmount || 0));
      case 'AMOUNT_ASC':
        return list.sort((a, b) => Number(a.totalAmount || 0) - Number(b.totalAmount || 0));
      case 'PRIORITY': {
        const pOrder = { CRITICAL: 4, HIGH: 3, MEDIUM: 2, LOW: 1 };
        return list.sort((a, b) => (pOrder[b.priority] || 0) - (pOrder[a.priority] || 0));
      }
      case 'DATE_DESC':
      default:
        return list.sort((a, b) => new Date(b.createdAt || b.requisitionDate) - new Date(a.createdAt || a.requisitionDate));
    }
  }, [requisitions, sortBy]);

  // Paginated list
  const paginatedRequisitions = useMemo(() => {
    const start = (currentPage - 1) * itemsPerPage;
    return sortedRequisitions.slice(start, start + itemsPerPage);
  }, [sortedRequisitions, currentPage]);

  const totalPages = Math.ceil(sortedRequisitions.length / itemsPerPage) || 1;

  async function openCreateModal() {
    try {
      const res = await requisitionsApi.getNextNumber();
      setNextNumberPreview(res.nextNumber || 'PR-2026-0001');
    } catch {
      setNextNumberPreview('PR-2026-XXXX');
    }
    const today = new Date();
    const futureDate = new Date();
    futureDate.setDate(today.getDate() + 14);

    setEditingReq(null);
    setFormData({
      requesterName: 'Sarah Jenkins',
      department: 'Information Technology',
      requisitionDate: today.toISOString().split('T')[0],
      requiredDeliveryDate: futureDate.toISOString().split('T')[0],
      priority: 'MEDIUM',
      supplierId: '',
      businessJustification: '',
      items: [emptyItem()]
    });
    setFormModalOpen(true);
  }

  function openEditModal(req) {
    if (req.status === 'APPROVED' || req.status === 'REJECTED') {
      onError?.(`Cannot edit a requisition with status ${req.status}`);
      return;
    }
    setEditingReq(req);
    setNextNumberPreview(req.requisitionNumber);
    setFormData({
      requesterName: req.requesterName,
      department: req.department,
      requisitionDate: req.requisitionDate,
      requiredDeliveryDate: req.requiredDeliveryDate,
      priority: req.priority,
      supplierId: req.supplierId || '',
      businessJustification: req.businessJustification,
      items: (req.items && req.items.length > 0)
        ? req.items.map(it => ({
            id: it.id,
            itemName: it.itemName,
            description: it.description || '',
            quantity: it.quantity,
            unitOfMeasure: it.unitOfMeasure,
            estimatedUnitPrice: it.estimatedUnitPrice
          }))
        : [emptyItem()]
    });
    setFormModalOpen(true);
  }

  async function openDetails(req) {
    try {
      const full = await requisitionsApi.get(req.id);
      setSelectedReq(full);
      setDetailsModalOpen(true);
    } catch (e) {
      onError?.(e.message);
    }
  }

  function handleItemChange(index, field, value) {
    const updated = [...formData.items];
    updated[index] = { ...updated[index], [field]: value };
    setFormData({ ...formData, items: updated });
  }

  function addItemRow() {
    setFormData({ ...formData, items: [...formData.items, emptyItem()] });
  }

  function removeItemRow(index) {
    if (formData.items.length <= 1) {
      onError?.('A requisition must contain at least one item.');
      return;
    }
    const updated = formData.items.filter((_, i) => i !== index);
    setFormData({ ...formData, items: updated });
  }

  // Calculate live total
  const computedGrandTotal = useMemo(() => {
    return formData.items.reduce((sum, it) => {
      const q = parseFloat(it.quantity) || 0;
      const p = parseFloat(it.estimatedUnitPrice) || 0;
      return sum + (q * p);
    }, 0);
  }, [formData.items]);

  async function handleSaveRequisition(asSubmitted = false) {
    // Form Validation
    if (!formData.requesterName.trim()) {
      onError?.('Requester name is required.');
      return;
    }
    if (!formData.department.trim()) {
      onError?.('Department is required.');
      return;
    }
    if (!formData.requiredDeliveryDate) {
      onError?.('Required delivery date is required.');
      return;
    }
    if (new Date(formData.requiredDeliveryDate) < new Date(formData.requisitionDate)) {
      onError?.('Required delivery date cannot be before requisition date.');
      return;
    }
    if (!formData.businessJustification.trim()) {
      onError?.('Business justification is required.');
      return;
    }
    for (let i = 0; i < formData.items.length; i++) {
      const it = formData.items[i];
      if (!it.itemName.trim()) {
        onError?.(`Item #${i + 1}: Name is required.`);
        return;
      }
      if (!it.quantity || it.quantity < 1) {
        onError?.(`Item #${i + 1}: Quantity must be at least 1.`);
        return;
      }
      if (it.estimatedUnitPrice === '' || parseFloat(it.estimatedUnitPrice) < 0) {
        onError?.(`Item #${i + 1}: Estimated unit price cannot be negative.`);
        return;
      }
    }

    setSubmitting(true);
    try {
      const sup = suppliers.find(s => String(s.id) === String(formData.supplierId));
      const payload = {
        requesterName: formData.requesterName.trim(),
        department: formData.department.trim(),
        requisitionDate: formData.requisitionDate,
        requiredDeliveryDate: formData.requiredDeliveryDate,
        priority: formData.priority,
        status: asSubmitted ? 'SUBMITTED' : (editingReq ? editingReq.status : 'DRAFT'),
        businessJustification: formData.businessJustification.trim(),
        supplierId: formData.supplierId ? Number(formData.supplierId) : null,
        supplierName: sup ? sup.name : null,
        items: formData.items.map(it => ({
          itemName: it.itemName.trim(),
          description: it.description?.trim() || '',
          quantity: parseInt(it.quantity, 10),
          unitOfMeasure: it.unitOfMeasure.trim(),
          estimatedUnitPrice: parseFloat(it.estimatedUnitPrice)
        }))
      };

      if (editingReq) {
        await requisitionsApi.update(editingReq.id, payload);
        onNotice?.(`Requisition ${editingReq.requisitionNumber} updated successfully.`);
      } else {
        const created = await requisitionsApi.create(payload);
        onNotice?.(`Requisition ${created.requisitionNumber} created successfully in ${asSubmitted ? 'SUBMITTED' : 'DRAFT'} status.`);
      }

      setFormModalOpen(false);
      await loadData();
    } catch (e) {
      onError?.(e.message);
    } finally {
      setSubmitting(false);
    }
  }

  async function handleDelete(req) {
    if (req.status !== 'DRAFT') {
      onError?.('Only DRAFT requisitions can be deleted.');
      return;
    }
    if (!window.confirm(`Are you sure you want to delete draft requisition ${req.requisitionNumber}?`)) {
      return;
    }
    try {
      await requisitionsApi.delete(req.id);
      onNotice?.(`Requisition ${req.requisitionNumber} deleted.`);
      if (selectedReq?.id === req.id) setDetailsModalOpen(false);
      await loadData();
    } catch (e) {
      onError?.(e.message);
    }
  }

  async function handleSubmitForApproval(req) {
    try {
      await requisitionsApi.submit(req.id, {
        actor: req.requesterName,
        comments: 'Submitted for manager approval'
      });
      onNotice?.(`Requisition ${req.requisitionNumber} submitted for approval.`);
      if (detailsModalOpen && selectedReq?.id === req.id) {
        const full = await requisitionsApi.get(req.id);
        setSelectedReq(full);
      }
      await loadData();
    } catch (e) {
      onError?.(e.message);
    }
  }

  function promptDecision(req, type) {
    setDecisionReq(req);
    setDecisionType(type);
    setDecisionComments(
      type === 'APPROVE'
        ? 'Approved based on quarterly department budget allocation.'
        : type === 'ESCALATE'
          ? 'Escalating request due to urgent delivery timeline or SLA threshold.'
          : 'Rejected due to budget constraints.'
    );
    setDecisionActor(user?.name || 'Procurement Approver');
    setDecisionModalOpen(true);
  }

  async function executeDecision() {
    if (!decisionReq) return;
    try {
      if (decisionType === 'APPROVE') {
        const updated = await requisitionsApi.approve(decisionReq.id, {
          actor: decisionActor.trim() || 'Procurement Manager',
          comments: decisionComments.trim()
        });
        onNotice?.(
          updated?.status === 'PENDING_APPROVAL'
            ? `Requisition ${decisionReq.requisitionNumber} approved at Level ${updated.currentApprovalLevel}/${updated.requiredApprovalLevels} and routed to next approver.`
            : `Requisition ${decisionReq.requisitionNumber} has been APPROVED!`
        );
      } else if (decisionType === 'ESCALATE') {
        await requisitionsApi.escalate(decisionReq.id, {
          actor: decisionActor.trim() || 'Workflow Monitor',
          comments: decisionComments.trim()
        });
        onNotice?.(`Requisition ${decisionReq.requisitionNumber} escalated for priority review.`);
      } else {
        await requisitionsApi.reject(decisionReq.id, {
          actor: decisionActor.trim() || 'Procurement Manager',
          comments: decisionComments.trim()
        });
        onNotice?.(`Requisition ${decisionReq.requisitionNumber} has been REJECTED.`);
      }
      setDecisionModalOpen(false);
      if (detailsModalOpen && selectedReq?.id === decisionReq.id) {
        const updated = await requisitionsApi.get(decisionReq.id);
        setSelectedReq(updated);
      }
      await loadData();
    } catch (e) {
      onError?.(e.message);
    }
  }

  return (
    <div className="requisitions-view">
      {/* Metrics Row */}
      <section className="metrics-grid">
        <article className="metric-card">
          <div className="metric-top">
            <span>Total Requisitions</span>
            <span className="metric-icon blue"><ClipboardList size={18} /></span>
          </div>
          <div className="metric-value">{metrics ? String(metrics.totalRequisitions).padStart(2, '0') : '--'}</div>
          <div className="metric-bottom">
            <span>Across all departments</span>
            <span className="metric-trend blue">All Time</span>
          </div>
        </article>

        <article className="metric-card">
          <div className="metric-top">
            <span>Pending Review</span>
            <span className="metric-icon amber"><Clock size={18} /></span>
          </div>
          <div className="metric-value">{metrics ? String(metrics.pendingCount).padStart(2, '0') : '--'}</div>
          <div className="metric-bottom">
            <span>Awaiting decision</span>
            <span className="metric-trend amber">Action required</span>
          </div>
        </article>

        <article className="metric-card">
          <div className="metric-top">
            <span>Approved Orders</span>
            <span className="metric-icon green"><CheckCircle2 size={18} /></span>
          </div>
          <div className="metric-value">{metrics ? String(metrics.approvedCount).padStart(2, '0') : '--'}</div>
          <div className="metric-bottom">
            <span>Ready for PO creation</span>
            <span className="metric-trend green">Approved</span>
          </div>
        </article>

        <article className="metric-card">
          <div className="metric-top">
            <span>Total Estimated Spend</span>
            <span className="metric-icon violet"><DollarSign size={18} /></span>
          </div>
          <div className="metric-value">
            {metrics && metrics.totalEstimatedSpend != null
              ? `$${Number(metrics.totalEstimatedSpend).toLocaleString('en-US', { minimumFractionDigits: 2, maximumFractionDigits: 2 })}`
              : '$0.00'}
          </div>
          <div className="metric-bottom">
            <span>Approved: ${metrics ? Number(metrics.approvedSpend || 0).toLocaleString('en-US', { minimumFractionDigits: 0 }) : 0}</span>
            <span className="metric-trend violet">Pipeline</span>
          </div>
        </article>
      </section>

      {/* Requisitions Table Card */}
      <section className="table-card">
        <div className="table-header">
          <div>
            <h2>
              Purchase Requisitions <span className="count-pill">{sortedRequisitions.length}</span>
            </h2>
            <p>Review, create, and route purchase requests through the approval lifecycle.</p>
          </div>
          <div className="table-actions">
            <button className="primary-button" onClick={openCreateModal}>
              <Plus size={16} /> New Requisition
            </button>
            <button className="secondary-button" onClick={loadData} title="Refresh records">
              <RefreshCw size={15} />
            </button>
          </div>
        </div>

        {/* Filters and Search Toolbar */}
        <div style={{ padding: '12px 22px', borderBottom: '1px solid #edf0f5', background: '#fafbfd' }}>
          <div className="filters-row">
            <label className="search-box" style={{ width: '260px' }}>
              <Search size={16} />
              <input
                id="search-requisitions"
                name="search"
                value={search}
                onChange={e => setSearch(e.target.value)}
                placeholder="Search PR#, requester, item..."
                aria-label="Search requisitions"
              />
              {search && (
                <button onClick={() => setSearch('')} aria-label="Clear search">
                  <X size={14} />
                </button>
              )}
            </label>

            <select
              id="filter-req-status"
              name="statusFilter"
              className="filter-select"
              value={statusFilter}
              onChange={e => { setStatusFilter(e.target.value); setCurrentPage(1); }}
              aria-label="Filter by status"
            >
              <option value="ALL">All Statuses</option>
              <option value="DRAFT">Draft</option>
              <option value="SUBMITTED">Submitted</option>
              <option value="PENDING_APPROVAL">Pending Approval</option>
              <option value="APPROVED">Approved</option>
              <option value="REJECTED">Rejected</option>
            </select>

            <select
              id="filter-req-priority"
              name="priorityFilter"
              className="filter-select"
              value={priorityFilter}
              onChange={e => { setPriorityFilter(e.target.value); setCurrentPage(1); }}
              aria-label="Filter by priority"
            >
              <option value="ALL">All Priorities</option>
              <option value="LOW">Low</option>
              <option value="MEDIUM">Medium</option>
              <option value="HIGH">High</option>
              <option value="CRITICAL">Critical</option>
            </select>

            <select
              id="filter-req-sort"
              name="sortBy"
              className="filter-select"
              value={sortBy}
              onChange={e => setSortBy(e.target.value)}
              aria-label="Sort requisitions"
            >
              <option value="DATE_DESC">Date (Newest first)</option>
              <option value="DATE_ASC">Date (Oldest first)</option>
              <option value="AMOUNT_DESC">Amount (High to Low)</option>
              <option value="AMOUNT_ASC">Amount (Low to High)</option>
              <option value="PRIORITY">Priority (Highest first)</option>
            </select>
          </div>
        </div>

        {/* Requisitions Table */}
        <div className="table-scroll">
          <table>
            <thead>
              <tr>
                <th>REQUISITION #</th>
                <th>REQUESTER & DEPT</th>
                <th>DATE</th>
                <th>DELIVERY BY</th>
                <th>TOTAL AMOUNT</th>
                <th>PRIORITY</th>
                <th>STATUS</th>
                <th className="actions-head">ACTIONS</th>
              </tr>
            </thead>
            <tbody>
              {loading ? (
                <tr>
                  <td colSpan="8">
                    <div className="loading-state">
                      <span className="spinner" /> Loading requisition records...
                    </div>
                  </td>
                </tr>
              ) : paginatedRequisitions.length === 0 ? (
                <tr>
                  <td colSpan="8">
                    <div className="empty-state">
                      <div className="empty-icon"><ClipboardList size={23} /></div>
                      <b>{search || statusFilter !== 'ALL' || priorityFilter !== 'ALL' ? 'No matching requisitions' : 'No purchase requisitions yet'}</b>
                      <p>
                        {search || statusFilter !== 'ALL' || priorityFilter !== 'ALL'
                          ? 'Try adjusting your search query or status/priority filters.'
                          : 'Submit your first purchase requisition to start the procurement process.'}
                      </p>
                      <button className="primary-button small" onClick={openCreateModal}>
                        <Plus size={15} /> Create Requisition
                      </button>
                    </div>
                  </td>
                </tr>
              ) : (
                paginatedRequisitions.map(r => (
                  <tr key={r.id}>
                    <td>
                      <button
                        onClick={() => openDetails(r)}
                        className="supplier-code"
                        style={{ border: 'none', cursor: 'pointer', textAlign: 'left' }}
                        title="View details"
                      >
                        {r.requisitionNumber}
                      </button>
                    </td>
                    <td>
                      <div className="supplier-cell" style={{ minWidth: '170px' }}>
                        <div>
                          <b>{r.requesterName}</b>
                          <small>{r.department}</small>
                        </div>
                      </div>
                    </td>
                    <td>{r.requisitionDate}</td>
                    <td>
                      <span style={{ color: '#475569', fontWeight: 500 }}>{r.requiredDeliveryDate}</span>
                    </td>
                    <td>
                      <b style={{ color: '#0f172a', fontVariantNumeric: 'tabular-nums' }}>
                        ${Number(r.totalAmount || 0).toLocaleString('en-US', { minimumFractionDigits: 2, maximumFractionDigits: 2 })}
                      </b>
                      <small style={{ display: 'block', color: '#94a3b8', fontSize: '9px' }}>
                        {r.items?.length || 0} item{r.items?.length === 1 ? '' : 's'}
                      </small>
                    </td>
                    <td>
                      <span className={`priority-pill priority-${r.priority.toLowerCase()}`}>
                        {r.priority}
                      </span>
                    </td>
                    <td>
                      <span className={`status-pill status-${r.status.toLowerCase()}`}>
                        <i />
                        {r.status.replace('_', ' ')}
                      </span>
                      {(r.requiredApprovalLevels || 1) > 1 && (
                        <small style={{ display: 'block', color: '#4f46e5', fontSize: '9px', fontWeight: 700, marginTop: '4px' }}>
                          Level {r.currentApprovalLevel || 0}/{r.requiredApprovalLevels}
                        </small>
                      )}
                      {r.escalated && (
                        <small style={{ display: 'block', color: '#dc2626', fontSize: '9px', fontWeight: 700, marginTop: '2px' }}>
                          ESCALATED
                        </small>
                      )}
                    </td>
                    <td>
                      <div className="row-actions">
                        <button onClick={() => openDetails(r)} title="View Requisition Details" aria-label="View Details">
                          <Eye size={15} />
                        </button>

                        <button
                          onClick={() => handleDownloadReqPdf(r.id, r.requisitionNumber)}
                          title="Download Requisition PDF"
                          aria-label={`Download PDF for ${r.requisitionNumber}`}
                          disabled={exportingPdfId === r.id}
                          style={{ color: '#0284c7' }}
                        >
                          <Download size={15} />
                        </button>

                        {(r.status === 'DRAFT' || r.status === 'SUBMITTED') && (
                          <button onClick={() => openEditModal(r)} title="Edit Requisition" aria-label="Edit">
                            <Pencil size={15} />
                          </button>
                        )}

                        {r.status === 'DRAFT' && (
                          <>
                            <button onClick={() => handleSubmitForApproval(r)} title="Submit for Approval" style={{ color: '#2563eb' }}>
                              <Send size={14} />
                            </button>
                            <button onClick={() => handleDelete(r)} title="Delete Draft" style={{ color: '#ef4444' }}>
                              <Trash2 size={14} />
                            </button>
                          </>
                        )}

                        {canApprove && (r.status === 'SUBMITTED' || r.status === 'PENDING_APPROVAL') && (
                          <>
                            <button onClick={() => promptDecision(r, 'APPROVE')} title="Approve Requisition" style={{ color: '#16a34a' }}>
                              <Check size={15} />
                            </button>
                            <button onClick={() => promptDecision(r, 'REJECT')} title="Reject Requisition" style={{ color: '#dc2626' }}>
                              <X size={15} />
                            </button>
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
            Showing <b>{sortedRequisitions.length > 0 ? (currentPage - 1) * itemsPerPage + 1 : 0}</b> to{' '}
            <b>{Math.min(currentPage * itemsPerPage, sortedRequisitions.length)}</b> of{' '}
            <b>{sortedRequisitions.length}</b> requisition{sortedRequisitions.length === 1 ? '' : 's'}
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

          <span><span className="live-dot" /> MySQL Persistence · Connected</span>
        </div>
      </section>

      {/* CREATE / EDIT REQUISITION MODAL */}
      {formModalOpen && (
        <div className="modal-backdrop" onMouseDown={e => { if (e.target === e.currentTarget) setFormModalOpen(false); }}>
          <section className="modal modal-large" role="dialog" aria-modal="true" aria-labelledby="req-modal-title">
            <div className="modal-head">
              <div>
                <div className="eyebrow"><span className="eyebrow-line" /> PURCHASE REQUISITION FORM</div>
                <h2 id="req-modal-title">{editingReq ? `Edit Requisition ${editingReq.requisitionNumber}` : 'Create Purchase Requisition'}</h2>
                <p>Fill in requester information, required delivery timeline, and list requested items with estimated costs.</p>
              </div>
              <button className="icon-button" onClick={() => setFormModalOpen(false)} aria-label="Close dialog">
                <X size={18} />
              </button>
            </div>

            <form onSubmit={e => { e.preventDefault(); handleSaveRequisition(false); }}>
              <div className="form-grid">
                <div className="form-field">
                  <label htmlFor="req-number">Requisition Number</label>
                  <input id="req-number" name="requisitionNumber" value={nextNumberPreview} disabled style={{ background: '#f8fafc', color: '#64748b' }} />
                </div>

                <div className="form-field">
                  <label htmlFor="req-priority">Priority <i>*</i></label>
                  <select
                    id="req-priority"
                    name="priority"
                    value={formData.priority}
                    onChange={e => setFormData({ ...formData, priority: e.target.value })}
                  >
                    <option value="LOW">Low</option>
                    <option value="MEDIUM">Medium</option>
                    <option value="HIGH">High</option>
                    <option value="CRITICAL">Critical</option>
                  </select>
                </div>

                <div className="form-field">
                  <label htmlFor="req-requester-name">Requester Name <i>*</i></label>
                  <input
                    id="req-requester-name"
                    name="requesterName"
                    required
                    maxLength="150"
                    value={formData.requesterName}
                    onChange={e => setFormData({ ...formData, requesterName: e.target.value })}
                    placeholder="e.g. Sarah Jenkins"
                  />
                </div>

                <div className="form-field">
                  <label htmlFor="req-department">Department <i>*</i></label>
                  <select
                    id="req-department"
                    name="department"
                    required
                    value={formData.department}
                    onChange={e => setFormData({ ...formData, department: e.target.value })}
                  >
                    {departmentOptions.map(d => (
                      <option key={d} value={d}>{d}</option>
                    ))}
                  </select>
                </div>

                <div className="form-field">
                  <label htmlFor="req-date">Requisition Date <i>*</i></label>
                  <input
                    id="req-date"
                    name="requisitionDate"
                    type="date"
                    required
                    value={formData.requisitionDate}
                    onChange={e => setFormData({ ...formData, requisitionDate: e.target.value })}
                  />
                </div>

                <div className="form-field">
                  <label htmlFor="req-delivery-date">Required Delivery Date <i>*</i></label>
                  <input
                    id="req-delivery-date"
                    name="requiredDeliveryDate"
                    type="date"
                    required
                    min={formData.requisitionDate}
                    value={formData.requiredDeliveryDate}
                    onChange={e => setFormData({ ...formData, requiredDeliveryDate: e.target.value })}
                  />
                </div>

                <div className="form-field wide">
                  <label htmlFor="req-supplier">Preferred Supplier (Optional)</label>
                  <select
                    id="req-supplier"
                    name="supplierId"
                    value={formData.supplierId}
                    onChange={e => setFormData({ ...formData, supplierId: e.target.value })}
                  >
                    <option value="">None / To be assigned by procurement</option>
                    {suppliers.map(s => (
                      <option key={s.id} value={s.id}>
                        {s.name} ({s.supplierCode} - {s.category})
                      </option>
                    ))}
                  </select>
                </div>

                <div className="form-field wide">
                  <label htmlFor="req-justification">Business Justification <i>*</i></label>
                  <textarea
                    id="req-justification"
                    name="businessJustification"
                    required
                    rows="2"
                    maxLength="1000"
                    value={formData.businessJustification}
                    onChange={e => setFormData({ ...formData, businessJustification: e.target.value })}
                    placeholder="Describe the operational or business need for these items..."
                  />
                </div>
              </div>

              {/* LINE ITEMS SECTION */}
              <div className="items-section">
                <div className="items-section-header">
                  <h3>Requested Line Items ({formData.items.length})</h3>
                  <button type="button" className="secondary-button" onClick={addItemRow} style={{ padding: '6px 11px', fontSize: '10px' }}>
                    <Plus size={14} /> Add Row
                  </button>
                </div>

                <div className="items-table-wrap">
                  <table className="items-table">
                    <thead>
                      <tr>
                        <th style={{ width: '30px' }}>#</th>
                        <th style={{ minWidth: '180px' }}>ITEM NAME <i>*</i></th>
                        <th style={{ minWidth: '160px' }}>SPEC / DESCRIPTION</th>
                        <th style={{ width: '105px' }}>UNIT</th>
                        <th style={{ width: '85px' }}>QTY <i>*</i></th>
                        <th style={{ width: '110px' }}>UNIT PRICE ($) <i>*</i></th>
                        <th style={{ width: '110px', textAlign: 'right' }}>LINE TOTAL</th>
                        <th style={{ width: '40px' }}></th>
                      </tr>
                    </thead>
                    <tbody>
                      {formData.items.map((item, idx) => {
                        const lineTotal = (parseFloat(item.quantity) || 0) * (parseFloat(item.estimatedUnitPrice) || 0);
                        return (
                          <tr key={idx}>
                            <td style={{ textAlign: 'center', color: '#94a3b8' }}>{idx + 1}</td>
                            <td>
                              <input
                                required
                                placeholder="e.g. Ergonomic Office Chair"
                                value={item.itemName}
                                onChange={e => handleItemChange(idx, 'itemName', e.target.value)}
                              />
                            </td>
                            <td>
                              <input
                                placeholder="Model, specs, or notes"
                                value={item.description}
                                onChange={e => handleItemChange(idx, 'description', e.target.value)}
                              />
                            </td>
                            <td>
                              <select
                                value={item.unitOfMeasure}
                                onChange={e => handleItemChange(idx, 'unitOfMeasure', e.target.value)}
                              >
                                {UNITS_OF_MEASURE.map(u => (
                                  <option key={u} value={u}>{u}</option>
                                ))}
                              </select>
                            </td>
                            <td>
                              <input
                                type="number"
                                min="1"
                                required
                                value={item.quantity}
                                onChange={e => handleItemChange(idx, 'quantity', e.target.value)}
                              />
                            </td>
                            <td>
                              <input
                                type="number"
                                min="0"
                                step="0.01"
                                required
                                placeholder="0.00"
                                value={item.estimatedUnitPrice}
                                onChange={e => handleItemChange(idx, 'estimatedUnitPrice', e.target.value)}
                              />
                            </td>
                            <td style={{ textAlign: 'right', fontWeight: 700, color: '#1e293b' }}>
                              ${lineTotal.toFixed(2)}
                            </td>
                            <td style={{ textAlign: 'center' }}>
                              {formData.items.length > 1 && (
                                <button
                                  type="button"
                                  className="btn-remove-row"
                                  onClick={() => removeItemRow(idx)}
                                  title="Remove item"
                                >
                                  <Trash2 size={13} />
                                </button>
                              )}
                            </td>
                          </tr>
                        );
                      })}
                    </tbody>
                  </table>
                </div>

                <div className="items-footer">
                  <span style={{ fontSize: '11px', color: '#64748b' }}>
                    * Line totals and grand total are verified and calculated server-side.
                  </span>
                  <div className="total-summary-card">
                    <small>Estimated Grand Total</small>
                    <b>${computedGrandTotal.toLocaleString('en-US', { minimumFractionDigits: 2, maximumFractionDigits: 2 })}</b>
                  </div>
                </div>
              </div>

              {/* MODAL FOOTER */}
              <div className="modal-footer" style={{ marginTop: '20px' }}>
                <button type="button" className="secondary-button" onClick={() => setFormModalOpen(false)}>
                  Cancel
                </button>
                <button type="submit" className="secondary-button" disabled={submitting}>
                  Save as Draft
                </button>
                <button
                  type="button"
                  className="primary-button"
                  disabled={submitting}
                  onClick={() => handleSaveRequisition(true)}
                >
                  <Send size={15} /> Submit for Approval
                </button>
              </div>
            </form>
          </section>
        </div>
      )}

      {/* REQUISITION DETAILS MODAL */}
      {detailsModalOpen && selectedReq && (
        <div className="modal-backdrop" onMouseDown={e => { if (e.target === e.currentTarget) setDetailsModalOpen(false); }}>
          <section className="modal modal-large" role="dialog" aria-modal="true" aria-labelledby="details-title">
            <div className="modal-head">
              <div>
                <div className="eyebrow"><span className="eyebrow-line" /> REQUISITION DETAILS</div>
                <div style={{ display: 'flex', alignItems: 'center', gap: '10px', marginTop: '6px' }}>
                  <h2 id="details-title" style={{ margin: 0 }}>{selectedReq.requisitionNumber}</h2>
                  <span className={`status-pill status-${selectedReq.status.toLowerCase()}`}>
                    <i /> {selectedReq.status.replace('_', ' ')}
                  </span>
                  <span className={`priority-pill priority-${selectedReq.priority.toLowerCase()}`}>
                    {selectedReq.priority}
                  </span>
                </div>
              </div>
              <div style={{ display: 'flex', alignItems: 'center', gap: '8px' }}>
                <button
                  type="button"
                  className="secondary-button"
                  onClick={() => handleDownloadReqPdf(selectedReq.id, selectedReq.requisitionNumber)}
                  disabled={exportingPdfId === selectedReq.id}
                  style={{ display: 'inline-flex', alignItems: 'center', gap: '6px', padding: '6px 12px', fontSize: '12px' }}
                  title="Download Official Requisition PDF"
                >
                  <Download size={14} /> {exportingPdfId === selectedReq.id ? 'Exporting...' : 'Export PDF'}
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
                  <h4>Requisition Overview</h4>
                  <div className="detail-pairs">
                    <div className="detail-item">
                      <span>Requester</span>
                      <b>{selectedReq.requesterName}</b>
                    </div>
                    <div className="detail-item">
                      <span>Department</span>
                      <b>{selectedReq.department}</b>
                    </div>
                    <div className="detail-item">
                      <span>Requisition Date</span>
                      <b>{selectedReq.requisitionDate}</b>
                    </div>
                    <div className="detail-item">
                      <span>Required Delivery</span>
                      <b>{selectedReq.requiredDeliveryDate}</b>
                    </div>
                    <div className="detail-item" style={{ gridColumn: '1 / -1' }}>
                      <span>Preferred Supplier</span>
                      <b>{selectedReq.supplierName || 'None assigned yet'}</b>
                    </div>
                  </div>

                  <div className="justification-box">
                    <span style={{ fontSize: '10px', color: '#64748b', fontWeight: 700, textTransform: 'uppercase' }}>
                      Business Justification
                    </span>
                    <p>{selectedReq.businessJustification}</p>
                  </div>
                </div>

                <div style={{ marginTop: '16px' }}>
                  <h4 style={{ font: '700 12px Manrope, sans-serif', color: '#334155', textTransform: 'uppercase', marginBottom: '10px' }}>
                    Line Items ({selectedReq.items?.length || 0})
                  </h4>
                  <div className="items-table-wrap">
                    <table className="items-table">
                      <thead>
                        <tr>
                          <th>ITEM</th>
                          <th>QTY & UNIT</th>
                          <th style={{ textAlign: 'right' }}>EST. UNIT PRICE</th>
                          <th style={{ textAlign: 'right' }}>LINE TOTAL</th>
                        </tr>
                      </thead>
                      <tbody>
                        {selectedReq.items?.map((it, idx) => (
                          <tr key={idx}>
                            <td>
                              <b>{it.itemName}</b>
                              {it.description && <small style={{ display: 'block', color: '#64748b' }}>{it.description}</small>}
                            </td>
                            <td>{it.quantity} {it.unitOfMeasure}</td>
                            <td style={{ textAlign: 'right' }}>${Number(it.estimatedUnitPrice).toFixed(2)}</td>
                            <td style={{ textAlign: 'right', fontWeight: 700 }}>${Number(it.lineTotal).toFixed(2)}</td>
                          </tr>
                        ))}
                      </tbody>
                    </table>
                  </div>

                  <div style={{ marginTop: '10px', display: 'flex', justifyContent: 'flex-end' }}>
                    <div className="total-summary-card">
                      <small>Grand Total Amount</small>
                      <b>${Number(selectedReq.totalAmount).toLocaleString('en-US', { minimumFractionDigits: 2, maximumFractionDigits: 2 })}</b>
                    </div>
                  </div>
                </div>
              </div>

              {/* RIGHT COLUMN: Approval & Audit History */}
              <div>
                <div className="detail-card" style={{ height: '100%', boxSizing: 'border-box' }}>
                  <h4>Approval & Audit History</h4>
                  {selectedReq.approvalHistory && selectedReq.approvalHistory.length > 0 ? (
                    <ul className="timeline-list">
                      {selectedReq.approvalHistory.map((h, idx) => {
                        let dotClass = 'dot-submitted';
                        if (h.action === 'APPROVED') dotClass = 'dot-approved';
                        if (h.action === 'REJECTED') dotClass = 'dot-rejected';
                        return (
                          <li key={idx} className="timeline-item">
                            <span className={`timeline-dot ${dotClass}`} />
                            <div className="timeline-info">
                              <b>{h.action}</b>
                              <small>By: {h.actor} · {h.actionDate ? new Date(h.actionDate).toLocaleString() : ''}</small>
                              {h.comments && <p>"{h.comments}"</p>}
                            </div>
                          </li>
                        );
                      })}
                    </ul>
                  ) : (
                    <p style={{ fontSize: '11px', color: '#94a3b8' }}>No approval history entries recorded yet.</p>
                  )}
                </div>
              </div>
            </div>

            {/* MODAL WORKFLOW ACTIONS */}
            <div className="workflow-actions">
              <button className="secondary-button" onClick={() => setDetailsModalOpen(false)}>
                Close
              </button>

              {selectedReq.status === 'DRAFT' && (
                <>
                  <button className="secondary-button" onClick={() => handleDelete(selectedReq)} style={{ color: '#ef4444' }}>
                    <Trash2 size={14} /> Delete
                  </button>
                  <button className="secondary-button" onClick={() => { setDetailsModalOpen(false); openEditModal(selectedReq); }}>
                    <Pencil size={14} /> Edit
                  </button>
                  <button className="btn-submit" onClick={() => handleSubmitForApproval(selectedReq)}>
                    <Send size={14} /> Submit for Approval
                  </button>
                </>
              )}

              {(selectedReq.status === 'SUBMITTED' || selectedReq.status === 'PENDING_APPROVAL') && (
                <>
                  <button className="secondary-button" onClick={() => { setDetailsModalOpen(false); openEditModal(selectedReq); }}>
                    <Pencil size={14} /> Edit
                  </button>
                  {!selectedReq.escalated && (
                    <button className="secondary-button" style={{ color: '#d97706', borderColor: '#fde68a' }} onClick={() => promptDecision(selectedReq, 'ESCALATE')}>
                      <AlertTriangle size={14} /> Escalate
                    </button>
                  )}
                  {canApprove && (
                    <>
                      <button className="btn-reject" onClick={() => promptDecision(selectedReq, 'REJECT')}>
                        <X size={15} /> Reject
                      </button>
                      <button className="btn-approve" onClick={() => promptDecision(selectedReq, 'APPROVE')}>
                        <Check size={15} /> Approve {selectedReq.requiredApprovalLevels > 1 ? `(L${(selectedReq.currentApprovalLevel || 0) + 1}/${selectedReq.requiredApprovalLevels})` : ''}
                      </button>
                    </>
                  )}
                </>
              )}
            </div>
          </section>
        </div>
      )}

      {/* APPROVE / REJECT DECISION MODAL */}
      {decisionModalOpen && decisionReq && (
        <div className="modal-backdrop" onMouseDown={e => { if (e.target === e.currentTarget) setDecisionModalOpen(false); }}>
          <section className="modal" style={{ maxWidth: '480px' }} role="dialog" aria-modal="true">
            <div className="modal-head">
              <div>
                <div className="eyebrow"><span className="eyebrow-line" /> WORKFLOW DECISION</div>
                <h2>{decisionType === 'APPROVE' ? 'Approve Requisition' : decisionType === 'ESCALATE' ? 'Escalate Workflow Exception' : 'Reject Requisition'}</h2>
                <p>Record your decision and feedback for <b>{decisionReq.requisitionNumber}</b>.</p>
              </div>
              <button className="icon-button" onClick={() => setDecisionModalOpen(false)} aria-label="Close dialog">
                <X size={18} />
              </button>
            </div>

            <div style={{ display: 'flex', flexDirection: 'column', gap: '14px' }}>
              <div className="form-field">
                <span>Approver / Reviewer Name <i>*</i></span>
                <input
                  required
                  value={decisionActor}
                  onChange={e => setDecisionActor(e.target.value)}
                  placeholder="e.g. John Miller (VP Ops)"
                />
              </div>

              <div className="form-field">
                <span>Decision Comments / Notes <i>*</i></span>
                <textarea
                  required
                  rows="3"
                  value={decisionComments}
                  onChange={e => setDecisionComments(e.target.value)}
                  placeholder={decisionType === 'APPROVE' ? 'Enter approval comments...' : 'Reason for rejection...'}
                />
              </div>
            </div>

            <div className="modal-footer" style={{ marginTop: '20px' }}>
              <button type="button" className="secondary-button" onClick={() => setDecisionModalOpen(false)}>
                Cancel
              </button>
              {decisionType === 'APPROVE' ? (
                <button type="button" className="btn-approve" onClick={executeDecision}>
                  <Check size={15} /> Confirm Approval
                </button>
              ) : decisionType === 'ESCALATE' ? (
                <button type="button" className="primary-button" style={{ background: '#d97706' }} onClick={executeDecision}>
                  <AlertTriangle size={15} /> Confirm Escalation
                </button>
              ) : (
                <button type="button" className="btn-reject" onClick={executeDecision}>
                  <X size={15} /> Confirm Rejection
                </button>
              )}
            </div>
          </section>
        </div>
      )}
    </div>
  );
}
