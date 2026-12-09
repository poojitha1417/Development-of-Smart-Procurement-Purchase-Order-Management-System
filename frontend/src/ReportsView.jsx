import { useState, useEffect, useMemo } from 'react';
import {
  BarChart3, TrendingUp, Download, FileSpreadsheet, FileText,
  Calendar, Building2, Filter, RefreshCw, AlertCircle, CheckCircle2,
  DollarSign, ShoppingCart, ClipboardList, Clock, Layers, Users,
  ChevronRight, ChevronLeft, ArrowUpRight, ShieldCheck, Search
} from 'lucide-react';
import { reportsApi, suppliersApi } from './api.js';

const STATUS_COLORS = {
  DRAFT: '#64748b',
  ISSUED: '#3b82f6',
  ACKNOWLEDGED: '#06b6d4',
  PARTIALLY_RECEIVED: '#eab308',
  RECEIVED: '#10b981',
  CANCELLED: '#ef4444',
  SUBMITTED: '#3b82f6',
  APPROVED: '#10b981',
  REJECTED: '#ef4444'
};

export default function ReportsView() {
  const [activeTab, setActiveTab] = useState('analytics'); // 'analytics' | 'orders' | 'requisitions'

  // Global Filter State
  const [startDate, setStartDate] = useState('');
  const [endDate, setEndDate] = useState('');
  const [department, setDepartment] = useState('ALL');
  const [supplierId, setSupplierId] = useState('ALL');
  const [orderStatus, setOrderStatus] = useState('ALL');
  const [reqStatus, setReqStatus] = useState('ALL');

  // Metadata Dropdowns
  const [departments, setDepartments] = useState([]);
  const [suppliers, setSuppliers] = useState([]);

  // Data States
  const [dashboard, setDashboard] = useState(null);
  const [ordersPage, setOrdersPage] = useState({ content: [], page: 0, totalPages: 0, totalElements: 0 });
  const [reqPage, setReqPage] = useState({ content: [], page: 0, totalPages: 0, totalElements: 0 });

  // UI States
  const [loading, setLoading] = useState(true);
  const [exporting, setExporting] = useState(false);
  const [error, setError] = useState('');
  const [notification, setNotification] = useState('');

  // Pagination
  const [currentOrderPage, setCurrentOrderPage] = useState(0);
  const [currentReqPage, setCurrentReqPage] = useState(0);
  const pageSize = 12;

  // Load initial dropdowns
  useEffect(() => {
    async function loadMeta() {
      try {
        const [deptList, suppList] = await Promise.all([
          reportsApi.getDepartments().catch(() => []),
          suppliersApi.list().catch(() => [])
        ]);
        setDepartments(deptList || []);
        setSuppliers(suppList || []);
      } catch (err) {
        console.error('Failed to load filter metadata', err);
      }
    }
    loadMeta();
  }, []);

  // Fetch report data based on current tab and filters
  const fetchData = async () => {
    setError('');
    setLoading(true);

    const filterParams = {
      startDate: startDate || undefined,
      endDate: endDate || undefined,
      department: department !== 'ALL' ? department : undefined,
      supplierId: supplierId !== 'ALL' ? supplierId : undefined
    };

    try {
      if (activeTab === 'analytics') {
        const data = await reportsApi.getDashboard(filterParams);
        setDashboard(data);
      } else if (activeTab === 'orders') {
        const pageData = await reportsApi.getPurchaseOrders({
          ...filterParams,
          status: orderStatus !== 'ALL' ? orderStatus : undefined,
          page: currentOrderPage,
          size: pageSize
        });
        setOrdersPage(pageData);
      } else if (activeTab === 'requisitions') {
        const pageData = await reportsApi.getRequisitions({
          ...filterParams,
          status: reqStatus !== 'ALL' ? reqStatus : undefined,
          page: currentReqPage,
          size: pageSize
        });
        setReqPage(pageData);
      }
    } catch (err) {
      setError(err.message || 'Failed to fetch report data.');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    fetchData();
  }, [activeTab, currentOrderPage, currentReqPage]);

  const handleApplyFilters = (e) => {
    e?.preventDefault();
    if (startDate && endDate && startDate > endDate) {
      setError('Start date cannot be after end date.');
      return;
    }
    setCurrentOrderPage(0);
    setCurrentReqPage(0);
    fetchData();
  };

  const handleResetFilters = () => {
    setStartDate('');
    setEndDate('');
    setDepartment('ALL');
    setSupplierId('ALL');
    setOrderStatus('ALL');
    setReqStatus('ALL');
    setError('');
    setCurrentOrderPage(0);
    setCurrentReqPage(0);
  };

  // Export Handlers
  const handleExportOrdersExcel = async () => {
    setExporting(true);
    setNotification('');
    setError('');
    try {
      await reportsApi.downloadPoExcel({
        startDate: startDate || undefined,
        endDate: endDate || undefined,
        supplierId: supplierId !== 'ALL' ? supplierId : undefined,
        status: orderStatus !== 'ALL' ? orderStatus : undefined
      });
      setNotification('Purchase Orders Excel report generated and downloaded.');
    } catch (err) {
      setError(err.message || 'Failed to download Excel report.');
    } finally {
      setExporting(false);
    }
  };

  const handleExportRequisitionsExcel = async () => {
    setExporting(true);
    setNotification('');
    setError('');
    try {
      await reportsApi.downloadRequisitionExcel({
        startDate: startDate || undefined,
        endDate: endDate || undefined,
        department: department !== 'ALL' ? department : undefined,
        status: reqStatus !== 'ALL' ? reqStatus : undefined
      });
      setNotification('Requisitions Excel report generated and downloaded.');
    } catch (err) {
      setError(err.message || 'Failed to download Excel report.');
    } finally {
      setExporting(false);
    }
  };

  const handleDownloadPoPdf = async (id, poNumber) => {
    try {
      await reportsApi.downloadPoPdf(id);
      setNotification(`Official PDF for ${poNumber} downloaded.`);
    } catch (err) {
      setError(err.message || `Failed to download PDF for ${poNumber}`);
    }
  };

  const handleDownloadReqPdf = async (id, reqNumber) => {
    try {
      await reportsApi.downloadRequisitionPdf(id);
      setNotification(`Official PDF for ${reqNumber} downloaded.`);
    } catch (err) {
      setError(err.message || `Failed to download PDF for ${reqNumber}`);
    }
  };

  const formatCurrency = (amount) => {
    return new Intl.NumberFormat('en-US', { style: 'currency', currency: 'USD' }).format(amount || 0);
  };

  return (
    <div className="reports-view" style={{ padding: '24px 32px', color: '#f8fafc' }}>
      {/* Top Header */}
      <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'flex-start', marginBottom: 24, flexWrap: 'wrap', gap: 16 }}>
        <div>
          <div style={{ display: 'flex', alignItems: 'center', gap: 10, marginBottom: 6 }}>
            <div style={{
              background: 'linear-gradient(135deg, #3b82f6 0%, #1d4ed8 100%)',
              padding: 8, borderRadius: 10, display: 'flex', alignItems: 'center', justifyContent: 'center'
            }}>
              <BarChart3 size={22} color="#ffffff" />
            </div>
            <h1 style={{ fontSize: 24, fontWeight: 700, margin: 0, letterSpacing: '-0.02em' }}>
              Procurement Analytics, Reports & Exports
            </h1>
          </div>
          <p style={{ color: '#94a3b8', margin: 0, fontSize: 14 }}>
            Aggregated business intelligence, spending dynamics, audit compliance, and financial spreadsheets.
          </p>
        </div>

        {/* Global Export & Action Buttons */}
        <div style={{ display: 'flex', gap: 10, alignItems: 'center', flexWrap: 'wrap' }}>
          {activeTab === 'orders' && (
            <button
              onClick={handleExportOrdersExcel}
              disabled={exporting}
              style={{
                display: 'flex', alignItems: 'center', gap: 8,
                background: '#047857', color: '#ffffff',
                border: '1px solid #10b981', padding: '9px 16px', borderRadius: 8,
                cursor: exporting ? 'not-allowed' : 'pointer', fontWeight: 600, fontSize: 13,
                boxShadow: '0 4px 12px rgba(16, 185, 129, 0.2)'
              }}
            >
              <FileSpreadsheet size={16} />
              {exporting ? 'Generating XLSX...' : 'Export Orders Excel (.xlsx)'}
            </button>
          )}

          {activeTab === 'requisitions' && (
            <button
              onClick={handleExportRequisitionsExcel}
              disabled={exporting}
              style={{
                display: 'flex', alignItems: 'center', gap: 8,
                background: '#047857', color: '#ffffff',
                border: '1px solid #10b981', padding: '9px 16px', borderRadius: 8,
                cursor: exporting ? 'not-allowed' : 'pointer', fontWeight: 600, fontSize: 13,
                boxShadow: '0 4px 12px rgba(16, 185, 129, 0.2)'
              }}
            >
              <FileSpreadsheet size={16} />
              {exporting ? 'Generating XLSX...' : 'Export Requisitions Excel (.xlsx)'}
            </button>
          )}

          <button
            onClick={() => fetchData()}
            style={{
              display: 'flex', alignItems: 'center', gap: 6,
              background: '#1e293b', color: '#cbd5e1',
              border: '1px solid #334155', padding: '9px 14px', borderRadius: 8,
              cursor: 'pointer', fontSize: 13
            }}
          >
            <RefreshCw size={14} className={loading ? 'spin-icon' : ''} />
            Refresh
          </button>
        </div>
      </div>

      {/* Notifications and Alerts */}
      {error && (
        <div style={{
          background: 'rgba(239, 68, 68, 0.12)', border: '1px solid rgba(239, 68, 68, 0.3)',
          color: '#fca5a5', padding: '12px 16px', borderRadius: 8, marginBottom: 20,
          display: 'flex', alignItems: 'center', gap: 10, fontSize: 14
        }}>
          <AlertCircle size={18} />
          <span>{error}</span>
        </div>
      )}

      {notification && (
        <div style={{
          background: 'rgba(16, 185, 129, 0.12)', border: '1px solid rgba(16, 185, 129, 0.3)',
          color: '#6ee7b7', padding: '12px 16px', borderRadius: 8, marginBottom: 20,
          display: 'flex', alignItems: 'center', gap: 10, fontSize: 14
        }}>
          <CheckCircle2 size={18} />
          <span>{notification}</span>
        </div>
      )}

      {/* Navigation Tabs */}
      <div style={{ display: 'flex', gap: 8, borderBottom: '1px solid #334155', marginBottom: 20 }}>
        <button
          onClick={() => setActiveTab('analytics')}
          style={{
            padding: '10px 18px', background: 'transparent', border: 'none',
            borderBottom: activeTab === 'analytics' ? '2px solid #3b82f6' : '2px solid transparent',
            color: activeTab === 'analytics' ? '#ffffff' : '#94a3b8',
            fontWeight: activeTab === 'analytics' ? 600 : 400,
            fontSize: 14, cursor: 'pointer', display: 'flex', alignItems: 'center', gap: 8
          }}
        >
          <TrendingUp size={16} />
          Executive Analytics & KPIs
        </button>
        <button
          onClick={() => setActiveTab('orders')}
          style={{
            padding: '10px 18px', background: 'transparent', border: 'none',
            borderBottom: activeTab === 'orders' ? '2px solid #3b82f6' : '2px solid transparent',
            color: activeTab === 'orders' ? '#ffffff' : '#94a3b8',
            fontWeight: activeTab === 'orders' ? 600 : 400,
            fontSize: 14, cursor: 'pointer', display: 'flex', alignItems: 'center', gap: 8
          }}
        >
          <ShoppingCart size={16} />
          Purchase Orders Register
        </button>
        <button
          onClick={() => setActiveTab('requisitions')}
          style={{
            padding: '10px 18px', background: 'transparent', border: 'none',
            borderBottom: activeTab === 'requisitions' ? '2px solid #3b82f6' : '2px solid transparent',
            color: activeTab === 'requisitions' ? '#ffffff' : '#94a3b8',
            fontWeight: activeTab === 'requisitions' ? 600 : 400,
            fontSize: 14, cursor: 'pointer', display: 'flex', alignItems: 'center', gap: 8
          }}
        >
          <ClipboardList size={16} />
          Requisitions Register
        </button>
      </div>

      {/* Global Filter Bar */}
      <form onSubmit={handleApplyFilters} style={{
        background: '#111827', border: '1px solid #1f2937', borderRadius: 12,
        padding: '16px 20px', marginBottom: 24, display: 'flex', flexWrap: 'wrap', gap: 14, alignItems: 'flex-end'
      }}>
        {/* Date Range */}
        <div style={{ display: 'flex', flexDirection: 'column', gap: 4 }}>
          <label htmlFor="report-start-date" style={{ fontSize: 12, color: '#94a3b8', fontWeight: 500 }}>Start Date</label>
          <input
            id="report-start-date"
            name="startDate"
            type="date"
            value={startDate}
            onChange={(e) => setStartDate(e.target.value)}
            style={{
              background: '#1e293b', border: '1px solid #334155', color: '#f8fafc',
              padding: '7px 10px', borderRadius: 6, fontSize: 13, outline: 'none'
            }}
          />
        </div>

        <div style={{ display: 'flex', flexDirection: 'column', gap: 4 }}>
          <label htmlFor="report-end-date" style={{ fontSize: 12, color: '#94a3b8', fontWeight: 500 }}>End Date</label>
          <input
            id="report-end-date"
            name="endDate"
            type="date"
            value={endDate}
            onChange={(e) => setEndDate(e.target.value)}
            style={{
              background: '#1e293b', border: '1px solid #334155', color: '#f8fafc',
              padding: '7px 10px', borderRadius: 6, fontSize: 13, outline: 'none'
            }}
          />
        </div>

        {/* Department Filter (Applicable to Analytics and Requisitions) */}
        <div style={{ display: 'flex', flexDirection: 'column', gap: 4 }}>
          <label htmlFor="report-department" style={{ fontSize: 12, color: '#94a3b8', fontWeight: 500 }}>Department</label>
          <select
            id="report-department"
            name="department"
            value={department}
            onChange={(e) => setDepartment(e.target.value)}
            style={{
              background: '#1e293b', border: '1px solid #334155', color: '#f8fafc',
              padding: '7px 10px', borderRadius: 6, fontSize: 13, minWidth: 140, outline: 'none'
            }}
          >
            <option value="ALL">All Departments</option>
            {departments.map((d) => (
              <option key={d} value={d}>{d}</option>
            ))}
          </select>
        </div>

        {/* Supplier Filter */}
        <div style={{ display: 'flex', flexDirection: 'column', gap: 4 }}>
          <label htmlFor="report-supplier" style={{ fontSize: 12, color: '#94a3b8', fontWeight: 500 }}>Supplier</label>
          <select
            id="report-supplier"
            name="supplierId"
            value={supplierId}
            onChange={(e) => setSupplierId(e.target.value)}
            style={{
              background: '#1e293b', border: '1px solid #334155', color: '#f8fafc',
              padding: '7px 10px', borderRadius: 6, fontSize: 13, minWidth: 160, outline: 'none'
            }}
          >
            <option value="ALL">All Suppliers</option>
            {suppliers.map((s) => (
              <option key={s.id} value={s.id}>{s.name} ({s.supplierCode})</option>
            ))}
          </select>
        </div>

        {/* Status Filter (Context Sensitive) */}
        {activeTab === 'orders' && (
          <div style={{ display: 'flex', flexDirection: 'column', gap: 4 }}>
            <label htmlFor="report-order-status" style={{ fontSize: 12, color: '#94a3b8', fontWeight: 500 }}>Order Status</label>
            <select
              id="report-order-status"
              name="orderStatus"
              value={orderStatus}
              onChange={(e) => setOrderStatus(e.target.value)}
              style={{
                background: '#1e293b', border: '1px solid #334155', color: '#f8fafc',
                padding: '7px 10px', borderRadius: 6, fontSize: 13, minWidth: 140, outline: 'none'
              }}
            >
              <option value="ALL">All Statuses</option>
              <option value="DRAFT">DRAFT</option>
              <option value="ISSUED">ISSUED</option>
              <option value="ACKNOWLEDGED">ACKNOWLEDGED</option>
              <option value="RECEIVED">RECEIVED</option>
              <option value="CANCELLED">CANCELLED</option>
            </select>
          </div>
        )}

        {activeTab === 'requisitions' && (
          <div style={{ display: 'flex', flexDirection: 'column', gap: 4 }}>
            <label htmlFor="report-req-status" style={{ fontSize: 12, color: '#94a3b8', fontWeight: 500 }}>Requisition Status</label>
            <select
              id="report-req-status"
              name="reqStatus"
              value={reqStatus}
              onChange={(e) => setReqStatus(e.target.value)}
              style={{
                background: '#1e293b', border: '1px solid #334155', color: '#f8fafc',
                padding: '7px 10px', borderRadius: 6, fontSize: 13, minWidth: 140, outline: 'none'
              }}
            >
              <option value="ALL">All Statuses</option>
              <option value="DRAFT">DRAFT</option>
              <option value="SUBMITTED">SUBMITTED (Pending)</option>
              <option value="APPROVED">APPROVED</option>
              <option value="REJECTED">REJECTED</option>
            </select>
          </div>
        )}

        {/* Actions */}
        <div style={{ display: 'flex', gap: 8 }}>
          <button
            type="submit"
            style={{
              background: '#2563eb', color: '#ffffff', border: 'none',
              padding: '8px 16px', borderRadius: 6, cursor: 'pointer', fontWeight: 600,
              fontSize: 13, display: 'flex', alignItems: 'center', gap: 6
            }}
          >
            <Filter size={14} />
            Filter
          </button>
          <button
            type="button"
            onClick={handleResetFilters}
            style={{
              background: 'transparent', color: '#94a3b8', border: '1px solid #374151',
              padding: '8px 12px', borderRadius: 6, cursor: 'pointer', fontSize: 13
            }}
          >
            Reset
          </button>
        </div>
      </form>

      {/* ==================== TAB 1: EXECUTIVE ANALYTICS ==================== */}
      {activeTab === 'analytics' && (
        <div>
          {/* Executive KPI Cards */}
          <div style={{
            display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(210px, 1fr))',
            gap: 16, marginBottom: 24
          }}>
            <div style={{
              background: '#111827', border: '1px solid #1f2937', borderRadius: 12,
              padding: '18px 20px', borderLeft: '4px solid #3b82f6'
            }}>
              <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 8 }}>
                <span style={{ fontSize: 12, color: '#94a3b8', fontWeight: 600, textTransform: 'uppercase' }}>Committed Spend</span>
                <DollarSign size={18} color="#3b82f6" />
              </div>
              <div style={{ fontSize: 24, fontWeight: 700, color: '#ffffff', marginBottom: 4 }}>
                {formatCurrency(dashboard?.totalCommittedSpend)}
              </div>
              <div style={{ fontSize: 11, color: '#64748b' }}>
                Excludes cancelled orders
              </div>
            </div>

            <div style={{
              background: '#111827', border: '1px solid #1f2937', borderRadius: 12,
              padding: '18px 20px', borderLeft: '4px solid #10b981'
            }}>
              <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 8 }}>
                <span style={{ fontSize: 12, color: '#94a3b8', fontWeight: 600, textTransform: 'uppercase' }}>Fulfilled Spend</span>
                <CheckCircle2 size={18} color="#10b981" />
              </div>
              <div style={{ fontSize: 24, fontWeight: 700, color: '#ffffff', marginBottom: 4 }}>
                {formatCurrency(dashboard?.totalReceivedSpend)}
              </div>
              <div style={{ fontSize: 11, color: '#64748b' }}>
                Completed received orders
              </div>
            </div>

            <div style={{
              background: '#111827', border: '1px solid #1f2937', borderRadius: 12,
              padding: '18px 20px', borderLeft: '4px solid #8b5cf6'
            }}>
              <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 8 }}>
                <span style={{ fontSize: 12, color: '#94a3b8', fontWeight: 600, textTransform: 'uppercase' }}>Purchase Orders</span>
                <ShoppingCart size={18} color="#8b5cf6" />
              </div>
              <div style={{ fontSize: 24, fontWeight: 700, color: '#ffffff', marginBottom: 4 }}>
                {dashboard?.totalOrders || 0}
              </div>
              <div style={{ fontSize: 11, color: '#94a3b8' }}>
                <span style={{ color: '#3b82f6', fontWeight: 600 }}>{dashboard?.issuedOrders || 0} Issued</span> • <span style={{ color: '#10b981', fontWeight: 600 }}>{dashboard?.receivedOrders || 0} Received</span>
              </div>
            </div>

            <div style={{
              background: '#111827', border: '1px solid #1f2937', borderRadius: 12,
              padding: '18px 20px', borderLeft: '4px solid #f59e0b'
            }}>
              <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 8 }}>
                <span style={{ fontSize: 12, color: '#94a3b8', fontWeight: 600, textTransform: 'uppercase' }}>Requisitions</span>
                <ClipboardList size={18} color="#f59e0b" />
              </div>
              <div style={{ fontSize: 24, fontWeight: 700, color: '#ffffff', marginBottom: 4 }}>
                {dashboard?.totalRequisitions || 0}
              </div>
              <div style={{ fontSize: 11, color: '#94a3b8' }}>
                <span style={{ color: '#10b981', fontWeight: 600 }}>{dashboard?.approvedRequisitions || 0} Approved</span> • <span style={{ color: '#f59e0b', fontWeight: 600 }}>{dashboard?.pendingRequisitions || 0} Pending</span>
              </div>
            </div>

            <div style={{
              background: '#111827', border: '1px solid #1f2937', borderRadius: 12,
              padding: '18px 20px', borderLeft: '4px solid #06b6d4'
            }}>
              <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 8 }}>
                <span style={{ fontSize: 12, color: '#94a3b8', fontWeight: 600, textTransform: 'uppercase' }}>Suppliers</span>
                <Building2 size={18} color="#06b6d4" />
              </div>
              <div style={{ fontSize: 24, fontWeight: 700, color: '#ffffff', marginBottom: 4 }}>
                {dashboard?.activeSuppliers || 0} / {dashboard?.totalSuppliers || 0}
              </div>
              <div style={{ fontSize: 11, color: '#10b981' }}>
                {dashboard?.totalSuppliers > 0 ? Math.round(((dashboard.activeSuppliers || 0) / dashboard.totalSuppliers) * 100) : 100}% Active Directory
              </div>
            </div>
          </div>

          {/* Charts Grid */}
          <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(460px, 1fr))', gap: 20, marginBottom: 24 }}>
            {/* Monthly Spending Trend Bar Chart */}
            <div style={{ background: '#111827', border: '1px solid #1f2937', borderRadius: 12, padding: 20 }}>
              <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 18 }}>
                <div>
                  <h3 style={{ fontSize: 16, fontWeight: 600, margin: 0, color: '#f8fafc' }}>Monthly Spend Trajectory</h3>
                  <p style={{ margin: 0, fontSize: 12, color: '#94a3b8' }}>Committed purchase order volume over time</p>
                </div>
                <span style={{ fontSize: 12, background: '#1e293b', padding: '4px 8px', borderRadius: 6, color: '#38bdf8' }}>
                  {dashboard?.monthlySpendingTrends?.length || 0} Periods
                </span>
              </div>

              {(!dashboard?.monthlySpendingTrends || dashboard.monthlySpendingTrends.length === 0) ? (
                <div style={{ textAlign: 'center', padding: '40px 0', color: '#64748b', fontSize: 13 }}>
                  No spending data recorded for the selected filter criteria.
                </div>
              ) : (
                <div style={{ height: 220, display: 'flex', alignItems: 'flex-end', gap: 14, paddingTop: 20, paddingBottom: 10 }}>
                  {(() => {
                    const maxSpend = Math.max(...dashboard.monthlySpendingTrends.map(t => Number(t.totalSpend) || 1), 100);
                    return dashboard.monthlySpendingTrends.map((t, idx) => {
                      const heightPercent = Math.min(Math.max((Number(t.totalSpend) / maxSpend) * 160, 12), 160);
                      return (
                        <div key={idx} style={{ flex: 1, display: 'flex', flexDirection: 'column', alignItems: 'center', gap: 6 }}>
                          <span style={{ fontSize: 10, color: '#94a3b8', fontWeight: 600 }}>
                            ${Number(t.totalSpend) > 1000 ? `${(Number(t.totalSpend)/1000).toFixed(1)}k` : Number(t.totalSpend).toFixed(0)}
                          </span>
                          <div
                            title={`${t.month}: ${formatCurrency(t.totalSpend)} (${t.orderCount} orders)`}
                            style={{
                              width: '100%', maxWidth: 36, height: heightPercent,
                              background: 'linear-gradient(180deg, #3b82f6 0%, #1e3a8a 100%)',
                              borderRadius: '4px 4px 0 0', cursor: 'pointer',
                              transition: 'all 0.2s ease', position: 'relative'
                            }}
                          />
                          <span style={{ fontSize: 11, color: '#cbd5e1', fontWeight: 500 }}>
                            {t.month}
                          </span>
                        </div>
                      );
                    });
                  })()}
                </div>
              )}
            </div>

            {/* PO Status Breakdown */}
            <div style={{ background: '#111827', border: '1px solid #1f2937', borderRadius: 12, padding: 20 }}>
              <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 18 }}>
                <div>
                  <h3 style={{ fontSize: 16, fontWeight: 600, margin: 0, color: '#f8fafc' }}>PO Status Distribution</h3>
                  <p style={{ margin: 0, fontSize: 12, color: '#94a3b8' }}>Order status lifecycle distribution and values</p>
                </div>
              </div>

              {(!dashboard?.orderStatusDistribution || dashboard.orderStatusDistribution.length === 0) ? (
                <div style={{ textAlign: 'center', padding: '40px 0', color: '#64748b', fontSize: 13 }}>
                  No order status records found.
                </div>
              ) : (
                <div style={{ display: 'flex', flexDirection: 'column', gap: 12 }}>
                  {dashboard.orderStatusDistribution.map((st, idx) => (
                    <div key={idx}>
                      <div style={{ display: 'flex', justifyContent: 'space-between', fontSize: 13, marginBottom: 4 }}>
                        <span style={{ display: 'flex', alignItems: 'center', gap: 6, fontWeight: 500 }}>
                          <span style={{ width: 8, height: 8, borderRadius: '50%', background: STATUS_COLORS[st.status] || '#64748b' }} />
                          {st.status} ({st.count} orders)
                        </span>
                        <span style={{ color: '#cbd5e1', fontWeight: 600 }}>
                          {formatCurrency(st.totalAmount)} ({st.percentage}%)
                        </span>
                      </div>
                      <div style={{ width: '100%', height: 6, background: '#1e293b', borderRadius: 4, overflow: 'hidden' }}>
                        <div style={{
                          width: `${Math.min(st.percentage, 100)}%`, height: '100%',
                          background: STATUS_COLORS[st.status] || '#64748b', borderRadius: 4
                        }} />
                      </div>
                    </div>
                  ))}
                </div>
              )}
            </div>
          </div>

          {/* Department Breakdown & Top Suppliers Grid */}
          <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(460px, 1fr))', gap: 20 }}>
            {/* Department Spending */}
            <div style={{ background: '#111827', border: '1px solid #1f2937', borderRadius: 12, padding: 20 }}>
              <h3 style={{ fontSize: 16, fontWeight: 600, margin: 0, marginBottom: 4, color: '#f8fafc' }}>Department Requisition Allocation</h3>
              <p style={{ margin: 0, fontSize: 12, color: '#94a3b8', marginBottom: 16 }}>Budget utilization across organizational units</p>

              {(!dashboard?.departmentSpending || dashboard.departmentSpending.length === 0) ? (
                <div style={{ textAlign: 'center', padding: '30px 0', color: '#64748b', fontSize: 13 }}>
                  No department spend history available.
                </div>
              ) : (
                <div style={{ display: 'flex', flexDirection: 'column', gap: 12 }}>
                  {dashboard.departmentSpending.map((dept, idx) => (
                    <div key={idx}>
                      <div style={{ display: 'flex', justifyContent: 'space-between', fontSize: 13, marginBottom: 4 }}>
                        <span style={{ color: '#e2e8f0', fontWeight: 500 }}>
                          {dept.department} ({dept.count} PRs)
                        </span>
                        <span style={{ color: '#38bdf8', fontWeight: 600 }}>
                          {formatCurrency(dept.totalAmount)} ({dept.percentage}%)
                        </span>
                      </div>
                      <div style={{ width: '100%', height: 6, background: '#1e293b', borderRadius: 4, overflow: 'hidden' }}>
                        <div style={{
                          width: `${Math.min(dept.percentage, 100)}%`, height: '100%',
                          background: 'linear-gradient(90deg, #3b82f6 0%, #06b6d4 100%)', borderRadius: 4
                        }} />
                      </div>
                    </div>
                  ))}
                </div>
              )}
            </div>

            {/* Top Suppliers Leaderboard */}
            <div style={{ background: '#111827', border: '1px solid #1f2937', borderRadius: 12, padding: 20 }}>
              <h3 style={{ fontSize: 16, fontWeight: 600, margin: 0, marginBottom: 4, color: '#f8fafc' }}>Top Suppliers by Order Volume</h3>
              <p style={{ margin: 0, fontSize: 12, color: '#94a3b8', marginBottom: 16 }}>Key suppliers ranked by historical procurement spend</p>

              {(!dashboard?.topSuppliers || dashboard.topSuppliers.length === 0) ? (
                <div style={{ textAlign: 'center', padding: '30px 0', color: '#64748b', fontSize: 13 }}>
                  No supplier procurement transactions found.
                </div>
              ) : (
                <div style={{ display: 'flex', flexDirection: 'column', gap: 10 }}>
                  {dashboard.topSuppliers.slice(0, 5).map((supp, idx) => (
                    <div key={idx} style={{
                      display: 'flex', justifyContent: 'space-between', alignItems: 'center',
                      padding: '10px 14px', background: '#1e293b', borderRadius: 8, border: '1px solid #334155'
                    }}>
                      <div style={{ display: 'flex', alignItems: 'center', gap: 10 }}>
                        <div style={{
                          width: 24, height: 24, borderRadius: '50%', background: '#3b82f6',
                          color: '#ffffff', fontSize: 11, fontWeight: 700,
                          display: 'flex', alignItems: 'center', justifyContent: 'center'
                        }}>
                          {idx + 1}
                        </div>
                        <div>
                          <div style={{ fontSize: 13, fontWeight: 600, color: '#f8fafc' }}>{supp.supplierName}</div>
                          <div style={{ fontSize: 11, color: '#94a3b8' }}>{supp.supplierCode} • {supp.orderCount} Orders</div>
                        </div>
                      </div>
                      <div style={{ textAlign: 'right' }}>
                        <div style={{ fontSize: 14, fontWeight: 700, color: '#10b981' }}>{formatCurrency(supp.totalSpend)}</div>
                        <span style={{
                          fontSize: 10, padding: '2px 6px', borderRadius: 4,
                          background: supp.active ? 'rgba(16, 185, 129, 0.15)' : 'rgba(239, 68, 68, 0.15)',
                          color: supp.active ? '#34d399' : '#f87171'
                        }}>
                          {supp.active ? 'ACTIVE' : 'INACTIVE'}
                        </span>
                      </div>
                    </div>
                  ))}
                </div>
              )}
            </div>
          </div>
        </div>
      )}

      {/* ==================== TAB 2: PURCHASE ORDERS REGISTER ==================== */}
      {activeTab === 'orders' && (
        <div style={{ background: '#111827', border: '1px solid #1f2937', borderRadius: 12, overflow: 'hidden' }}>
          <div style={{ padding: '16px 20px', borderBottom: '1px solid #1f2937', display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
            <div>
              <h3 style={{ fontSize: 16, fontWeight: 600, margin: 0, color: '#f8fafc' }}>Purchase Orders Audit Register</h3>
              <p style={{ margin: 0, fontSize: 12, color: '#94a3b8' }}>
                Showing {ordersPage.totalElements} filtered purchase order records
              </p>
            </div>
            <button
              onClick={handleExportOrdersExcel}
              disabled={exporting}
              style={{
                display: 'flex', alignItems: 'center', gap: 6,
                background: '#047857', color: '#ffffff', border: 'none',
                padding: '7px 12px', borderRadius: 6, cursor: 'pointer', fontSize: 12, fontWeight: 600
              }}
            >
              <FileSpreadsheet size={14} />
              Export Excel
            </button>
          </div>

          <div style={{ overflowX: 'auto' }}>
            <table style={{ width: '100%', borderCollapse: 'collapse', textAlign: 'left', fontSize: 13 }}>
              <thead>
                <tr style={{ background: '#1e293b', borderBottom: '1px solid #334155', color: '#cbd5e1' }}>
                  <th style={{ padding: '12px 16px' }}>PO Number</th>
                  <th style={{ padding: '12px 16px' }}>Supplier</th>
                  <th style={{ padding: '12px 16px' }}>Order Date</th>
                  <th style={{ padding: '12px 16px' }}>Delivery Date</th>
                  <th style={{ padding: '12px 16px' }}>Status</th>
                  <th style={{ padding: '12px 16px' }}>Items</th>
                  <th style={{ padding: '12px 16px', textAlign: 'right' }}>Grand Total</th>
                  <th style={{ padding: '12px 16px', textAlign: 'center' }}>PDF Export</th>
                </tr>
              </thead>
              <tbody>
                {ordersPage.content.length === 0 ? (
                  <tr>
                    <td colSpan={8} style={{ padding: 40, textAlign: 'center', color: '#64748b' }}>
                      No purchase orders match your filter criteria.
                    </td>
                  </tr>
                ) : (
                  ordersPage.content.map((po) => (
                    <tr key={po.id} style={{ borderBottom: '1px solid #1f2937', transition: 'background 0.15s' }}>
                      <td style={{ padding: '12px 16px', fontWeight: 600, color: '#38bdf8' }}>
                        {po.purchaseOrderNumber}
                      </td>
                      <td style={{ padding: '12px 16px', color: '#f1f5f9' }}>
                        {po.supplierName}
                      </td>
                      <td style={{ padding: '12px 16px', color: '#94a3b8' }}>
                        {po.orderDate}
                      </td>
                      <td style={{ padding: '12px 16px', color: '#94a3b8' }}>
                        {po.expectedDeliveryDate}
                      </td>
                      <td style={{ padding: '12px 16px' }}>
                        <span style={{
                          padding: '3px 8px', borderRadius: 4, fontSize: 11, fontWeight: 600,
                          background: `${STATUS_COLORS[po.status]}20`, color: STATUS_COLORS[po.status] || '#cbd5e1'
                        }}>
                          {po.status}
                        </span>
                      </td>
                      <td style={{ padding: '12px 16px', color: '#94a3b8' }}>
                        {po.items?.length || 0} line items
                      </td>
                      <td style={{ padding: '12px 16px', textAlign: 'right', fontWeight: 600, color: '#f8fafc' }}>
                        {formatCurrency(po.grandTotal)}
                      </td>
                      <td style={{ padding: '12px 16px', textAlign: 'center' }}>
                        <button
                          onClick={() => handleDownloadPoPdf(po.id, po.purchaseOrderNumber)}
                          title="Download Printable PDF"
                          style={{
                            background: '#1e293b', border: '1px solid #334155', color: '#38bdf8',
                            padding: '5px 10px', borderRadius: 6, cursor: 'pointer', fontSize: 12,
                            display: 'inline-flex', alignItems: 'center', gap: 5
                          }}
                        >
                          <FileText size={13} />
                          PDF
                        </button>
                      </td>
                    </tr>
                  ))
                )}
              </tbody>
            </table>
          </div>

          {/* Pagination */}
          {ordersPage.totalPages > 1 && (
            <div style={{
              display: 'flex', justifyContent: 'space-between', alignItems: 'center',
              padding: '14px 20px', borderTop: '1px solid #1f2937', color: '#94a3b8', fontSize: 13
            }}>
              <span>Page {ordersPage.page + 1} of {ordersPage.totalPages}</span>
              <div style={{ display: 'flex', gap: 6 }}>
                <button
                  disabled={ordersPage.page === 0}
                  onClick={() => setCurrentOrderPage(prev => Math.max(prev - 1, 0))}
                  style={{
                    background: '#1e293b', border: '1px solid #334155', color: '#cbd5e1',
                    padding: '5px 10px', borderRadius: 6, cursor: ordersPage.page === 0 ? 'not-allowed' : 'pointer'
                  }}
                >
                  <ChevronLeft size={14} />
                </button>
                <button
                  disabled={ordersPage.page >= ordersPage.totalPages - 1}
                  onClick={() => setCurrentOrderPage(prev => prev + 1)}
                  style={{
                    background: '#1e293b', border: '1px solid #334155', color: '#cbd5e1',
                    padding: '5px 10px', borderRadius: 6, cursor: ordersPage.page >= ordersPage.totalPages - 1 ? 'not-allowed' : 'pointer'
                  }}
                >
                  <ChevronRight size={14} />
                </button>
              </div>
            </div>
          )}
        </div>
      )}

      {/* ==================== TAB 3: REQUISITIONS REGISTER ==================== */}
      {activeTab === 'requisitions' && (
        <div style={{ background: '#111827', border: '1px solid #1f2937', borderRadius: 12, overflow: 'hidden' }}>
          <div style={{ padding: '16px 20px', borderBottom: '1px solid #1f2937', display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
            <div>
              <h3 style={{ fontSize: 16, fontWeight: 600, margin: 0, color: '#f8fafc' }}>Requisitions Audit Register</h3>
              <p style={{ margin: 0, fontSize: 12, color: '#94a3b8' }}>
                Showing {reqPage.totalElements} filtered requisition records
              </p>
            </div>
            <button
              onClick={handleExportRequisitionsExcel}
              disabled={exporting}
              style={{
                display: 'flex', alignItems: 'center', gap: 6,
                background: '#047857', color: '#ffffff', border: 'none',
                padding: '7px 12px', borderRadius: 6, cursor: 'pointer', fontSize: 12, fontWeight: 600
              }}
            >
              <FileSpreadsheet size={14} />
              Export Excel
            </button>
          </div>

          <div style={{ overflowX: 'auto' }}>
            <table style={{ width: '100%', borderCollapse: 'collapse', textAlign: 'left', fontSize: 13 }}>
              <thead>
                <tr style={{ background: '#1e293b', borderBottom: '1px solid #334155', color: '#cbd5e1' }}>
                  <th style={{ padding: '12px 16px' }}>PR Number</th>
                  <th style={{ padding: '12px 16px' }}>Requester</th>
                  <th style={{ padding: '12px 16px' }}>Department</th>
                  <th style={{ padding: '12px 16px' }}>Priority</th>
                  <th style={{ padding: '12px 16px' }}>Status</th>
                  <th style={{ padding: '12px 16px' }}>Date</th>
                  <th style={{ padding: '12px 16px', textAlign: 'right' }}>Est. Total</th>
                  <th style={{ padding: '12px 16px', textAlign: 'center' }}>PDF Summary</th>
                </tr>
              </thead>
              <tbody>
                {reqPage.content.length === 0 ? (
                  <tr>
                    <td colSpan={8} style={{ padding: 40, textAlign: 'center', color: '#64748b' }}>
                      No requisitions match your filter criteria.
                    </td>
                  </tr>
                ) : (
                  reqPage.content.map((req) => (
                    <tr key={req.id} style={{ borderBottom: '1px solid #1f2937', transition: 'background 0.15s' }}>
                      <td style={{ padding: '12px 16px', fontWeight: 600, color: '#38bdf8' }}>
                        {req.requisitionNumber}
                      </td>
                      <td style={{ padding: '12px 16px', color: '#f1f5f9' }}>
                        {req.requesterName}
                      </td>
                      <td style={{ padding: '12px 16px', color: '#cbd5e1' }}>
                        {req.department}
                      </td>
                      <td style={{ padding: '12px 16px' }}>
                        <span style={{
                          padding: '2px 6px', borderRadius: 4, fontSize: 11, fontWeight: 600,
                          background: req.priority === 'URGENT' ? 'rgba(239, 68, 68, 0.2)' : req.priority === 'HIGH' ? 'rgba(245, 158, 11, 0.2)' : 'rgba(100, 116, 139, 0.2)',
                          color: req.priority === 'URGENT' ? '#f87171' : req.priority === 'HIGH' ? '#fbbf24' : '#94a3b8'
                        }}>
                          {req.priority}
                        </span>
                      </td>
                      <td style={{ padding: '12px 16px' }}>
                        <span style={{
                          padding: '3px 8px', borderRadius: 4, fontSize: 11, fontWeight: 600,
                          background: `${STATUS_COLORS[req.status]}20`, color: STATUS_COLORS[req.status] || '#cbd5e1'
                        }}>
                          {req.status}
                        </span>
                      </td>
                      <td style={{ padding: '12px 16px', color: '#94a3b8' }}>
                        {req.requisitionDate}
                      </td>
                      <td style={{ padding: '12px 16px', textAlign: 'right', fontWeight: 600, color: '#f8fafc' }}>
                        {formatCurrency(req.totalAmount)}
                      </td>
                      <td style={{ padding: '12px 16px', textAlign: 'center' }}>
                        <button
                          onClick={() => handleDownloadReqPdf(req.id, req.requisitionNumber)}
                          title="Download Printable Requisition PDF"
                          style={{
                            background: '#1e293b', border: '1px solid #334155', color: '#38bdf8',
                            padding: '5px 10px', borderRadius: 6, cursor: 'pointer', fontSize: 12,
                            display: 'inline-flex', alignItems: 'center', gap: 5
                          }}
                        >
                          <FileText size={13} />
                          PDF
                        </button>
                      </td>
                    </tr>
                  ))
                )}
              </tbody>
            </table>
          </div>

          {/* Pagination */}
          {reqPage.totalPages > 1 && (
            <div style={{
              display: 'flex', justifyContent: 'space-between', alignItems: 'center',
              padding: '14px 20px', borderTop: '1px solid #1f2937', color: '#94a3b8', fontSize: 13
            }}>
              <span>Page {reqPage.page + 1} of {reqPage.totalPages}</span>
              <div style={{ display: 'flex', gap: 6 }}>
                <button
                  disabled={reqPage.page === 0}
                  onClick={() => setCurrentReqPage(prev => Math.max(prev - 1, 0))}
                  style={{
                    background: '#1e293b', border: '1px solid #334155', color: '#cbd5e1',
                    padding: '5px 10px', borderRadius: 6, cursor: reqPage.page === 0 ? 'not-allowed' : 'pointer'
                  }}
                >
                  <ChevronLeft size={14} />
                </button>
                <button
                  disabled={reqPage.page >= reqPage.totalPages - 1}
                  onClick={() => setCurrentReqPage(prev => prev + 1)}
                  style={{
                    background: '#1e293b', border: '1px solid #334155', color: '#cbd5e1',
                    padding: '5px 10px', borderRadius: 6, cursor: reqPage.page >= reqPage.totalPages - 1 ? 'not-allowed' : 'pointer'
                  }}
                >
                  <ChevronRight size={14} />
                </button>
              </div>
            </div>
          )}
        </div>
      )}
    </div>
  );
}
