import { useEffect, useState } from 'react';
import {
  Activity, AlertTriangle, ArrowRight, Building2, CheckCircle2,
  ClipboardList, DollarSign, RefreshCw, ShieldCheck, ShoppingCart,
  Truck, Clock
} from 'lucide-react';
import {
  requisitionsApi, purchaseOrdersApi, suppliersApi,
  departmentsApi, auditLogsApi
} from './api.js';

function formatMoney(val) {
  return '$' + Number(val || 0).toLocaleString('en-US', {
    minimumFractionDigits: 2,
    maximumFractionDigits: 2
  });
}

export default function OverviewView({ onNavigate, onError, user }) {
  const [loading, setLoading] = useState(true);
  const [reqMetrics, setReqMetrics] = useState(null);
  const [poMetrics, setPoMetrics] = useState(null);
  const [suppliers, setSuppliers] = useState([]);
  const [exceptions, setExceptions] = useState([]);
  const [departments, setDepartments] = useState([]);
  const [recentLogs, setRecentLogs] = useState([]);

  async function loadOverview() {
    setLoading(true);
    try {
      const [rm, pm, sup, exc, depts, logs] = await Promise.all([
        requisitionsApi.getMetrics().catch(() => null),
        purchaseOrdersApi.getMetrics().catch(() => null),
        suppliersApi.list('').catch(() => []),
        requisitionsApi.getExceptions().catch(() => []),
        departmentsApi.list().catch(() => []),
        auditLogsApi.recent().catch(() => [])
      ]);
      setReqMetrics(rm);
      setPoMetrics(pm);
      setSuppliers(sup || []);
      setExceptions(exc || []);
      setDepartments(depts || []);
      setRecentLogs(logs || []);
    } catch (err) {
      onError?.(err.message || 'Failed to load procurement overview');
    } finally {
      setLoading(false);
    }
  }

  useEffect(() => {
    loadOverview();
  }, []);

  const activeSuppliers = suppliers.filter(s => s.status === 'ACTIVE').length;
  const compliantSuppliers = suppliers.filter(s => s.complianceStatus !== 'NON_COMPLIANT').length;

  return (
    <div>
      <div className="page-heading">
        <div>
          <div className="eyebrow"><span className="eyebrow-line" /> EXECUTIVE PROCUREMENT COMMAND CENTER</div>
          <h1>Enterprise Overview</h1>
          <p className="subtitle">
            Real-time visibility across requisitions, multi-level approvals, purchase orders, and supplier compliance.
          </p>
        </div>
        <button className="secondary-button" onClick={loadOverview} disabled={loading}>
          <RefreshCw size={15} className={loading ? 'spin-icon' : ''} /> Refresh
        </button>
      </div>

      {/* KPI STRIP */}
      <section className="metrics-grid">
        <article className="metric-card">
          <div className="metric-top">
            <span>Committed PO Spend</span>
            <span className="metric-icon blue"><DollarSign size={18} /></span>
          </div>
          <div className="metric-value">{formatMoney(poMetrics?.totalCommittedSpend)}</div>
          <div className="metric-bottom">
            <span>{poMetrics?.totalOrders ?? 0} total orders</span>
            <span className="metric-trend blue">Fulfilled: {formatMoney(poMetrics?.receivedSpend)}</span>
          </div>
        </article>

        <article className="metric-card">
          <div className="metric-top">
            <span>Pending Approvals</span>
            <span className="metric-icon amber"><Clock size={18} /></span>
          </div>
          <div className="metric-value">{String(reqMetrics?.pendingReviews ?? 0).padStart(2, '0')}</div>
          <div className="metric-bottom">
            <span>{reqMetrics?.approvedCount ?? 0} approved requisitions</span>
            <span className="metric-trend amber">Workflow Queue</span>
          </div>
        </article>

        <article className="metric-card">
          <div className="metric-top">
            <span>Active Suppliers</span>
            <span className="metric-icon green"><Truck size={18} /></span>
          </div>
          <div className="metric-value">{String(activeSuppliers).padStart(2, '0')}</div>
          <div className="metric-bottom">
            <span>{compliantSuppliers} of {suppliers.length} compliant</span>
            <span className="metric-trend green">Verified</span>
          </div>
        </article>

        <article className="metric-card">
          <div className="metric-top">
            <span>Workflow Exceptions</span>
            <span className="metric-icon violet"><AlertTriangle size={18} /></span>
          </div>
          <div className="metric-value">{String(exceptions.length).padStart(2, '0')}</div>
          <div className="metric-bottom">
            <span>Escalated, overdue, or critical</span>
            <span className="metric-trend violet">Monitor</span>
          </div>
        </article>
      </section>

      {/* QUICK NAVIGATION */}
      <section className="overview-actions-grid">
        <button className="overview-action-card" onClick={() => onNavigate('requisitions')}>
          <div className="overview-action-icon blue"><ClipboardList size={18} /></div>
          <div>
            <b>Purchase Requisitions</b>
            <small>{reqMetrics?.totalRequisitions ?? 0} requests · {formatMoney(reqMetrics?.totalPipelineSpend)} pipeline</small>
          </div>
          <ArrowRight size={15} />
        </button>

        <button className="overview-action-card" onClick={() => onNavigate('orders')}>
          <div className="overview-action-icon green"><ShoppingCart size={18} /></div>
          <div>
            <b>Purchase Orders</b>
            <small>{poMetrics?.issuedOrders ?? 0} issued · {poMetrics?.receivedOrders ?? 0} received</small>
          </div>
          <ArrowRight size={15} />
        </button>

        <button className="overview-action-card" onClick={() => onNavigate('departments')}>
          <div className="overview-action-icon amber"><Building2 size={18} /></div>
          <div>
            <b>Departments &amp; Hierarchies</b>
            <small>{departments.filter(d => d.active).length} active cost centers</small>
          </div>
          <ArrowRight size={15} />
        </button>

        <button className="overview-action-card" onClick={() => onNavigate('reports')}>
          <div className="overview-action-icon violet"><Activity size={18} /></div>
          <div>
            <b>Analytics &amp; Exports</b>
            <small>Spend trends, Excel &amp; PDF reports</small>
          </div>
          <ArrowRight size={15} />
        </button>
      </section>

      {/* EXCEPTIONS + RECENT ACTIVITY */}
      <section className="overview-split-grid">
        <div className="table-card">
          <div className="table-header">
            <div>
              <h2>Workflow Monitoring &amp; Exceptions <span className="count-pill">{exceptions.length}</span></h2>
              <p>Escalated, critical-priority, SLA-overdue, or rejected requests requiring attention</p>
            </div>
            <button className="secondary-button" style={{ width: 'auto', padding: '0 12px', fontSize: '10px' }} onClick={() => onNavigate('requisitions')}>
              View Queue
            </button>
          </div>

          <div className="table-scroll">
            <table>
              <thead>
                <tr>
                  <th>REQUISITION</th>
                  <th>DEPARTMENT</th>
                  <th>LEVEL</th>
                  <th>STATUS</th>
                  <th>REASON / PRIORITY</th>
                </tr>
              </thead>
              <tbody>
                {exceptions.length === 0 ? (
                  <tr>
                    <td colSpan="5">
                      <div className="empty-state" style={{ height: '140px' }}>
                        <CheckCircle2 size={22} style={{ color: '#16a34a', marginBottom: '6px' }} />
                        <b>No active workflow exceptions</b>
                        <p>All procurement requests are operating within SLA thresholds.</p>
                      </div>
                    </td>
                  </tr>
                ) : (
                  exceptions.slice(0, 6).map((req) => (
                    <tr key={req.id}>
                      <td>
                        <b>{req.requisitionNumber}</b>
                        <div style={{ fontSize: '9px', color: '#8c96a5' }}>{formatMoney(req.totalAmount)}</div>
                      </td>
                      <td>{req.department}</td>
                      <td>
                        <span className="supplier-code">
                          L{req.currentApprovalLevel || 0}/{req.requiredApprovalLevels || 1}
                        </span>
                      </td>
                      <td>
                        <span className={`status-pill status-${(req.status || '').toLowerCase()}`}>
                          <i />{req.status?.replace('_', ' ')}
                        </span>
                      </td>
                      <td>
                        {req.escalated ? (
                          <span className="priority-pill priority-critical">ESCALATED</span>
                        ) : (
                          <span className={`priority-pill priority-${(req.priority || 'medium').toLowerCase()}`}>
                            {req.priority}
                          </span>
                        )}
                      </td>
                    </tr>
                  ))
                )}
              </tbody>
            </table>
          </div>
        </div>

        <div className="table-card">
          <div className="table-header">
            <div>
              <h2>Live Security &amp; Audit Feed <span className="count-pill">{recentLogs.length}</span></h2>
              <p>Tamper-proof activity log across modules ({user?.role?.replace('ROLE_', '')} view)</p>
            </div>
            {(user?.role === 'ROLE_ADMIN' || user?.role === 'ROLE_APPROVER' || user?.role === 'ROLE_PROCUREMENT') && (
              <button className="secondary-button" style={{ width: 'auto', padding: '0 12px', fontSize: '10px' }} onClick={() => onNavigate('access')}>
                Full Audit Log
              </button>
            )}
          </div>
          <div style={{ padding: '14px 20px', maxHeight: '320px', overflowY: 'auto' }}>
            {recentLogs.length === 0 ? (
              <div className="empty-state" style={{ height: '140px' }}>
                <ShieldCheck size={22} style={{ color: '#64748b', marginBottom: '6px' }} />
                <b>No recent audit events recorded</b>
                <p>Activity events appear automatically as actions occur.</p>
              </div>
            ) : (
              <ul className="timeline-list">
                {recentLogs.slice(0, 8).map((log) => (
                  <li className="timeline-item" key={log.id}>
                    <span className="timeline-dot dot-submitted" />
                    <div className="timeline-info">
                      <b>[{log.module}] {log.action} · {log.entityId || log.entityType}</b>
                      <small>{log.actorName} ({log.actorRole?.replace('ROLE_', '')}) · {log.createdAt ? new Date(log.createdAt).toLocaleString() : ''}</small>
                      {log.details && <p>{log.details}</p>}
                    </div>
                  </li>
                ))}
              </ul>
            )}
          </div>
        </div>
      </section>
    </div>
  );
}
