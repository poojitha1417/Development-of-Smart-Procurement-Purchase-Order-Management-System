import { useEffect, useState } from 'react';
import {
  Activity, KeyRound, Plus, Power, RefreshCw, Search, ShieldCheck, Users, X, Pencil
} from 'lucide-react';
import { usersApi, auditLogsApi, departmentsApi } from './api.js';

const RBAC_MATRIX = [
  { feature: 'Create & Submit Requisitions', emp: true, app: true, proc: true, admin: true },
  { feature: 'Approve / Reject Requisitions (Multi-Level)', emp: false, app: true, proc: false, admin: true },
  { feature: 'Escalate Workflow Exceptions', emp: true, app: true, proc: true, admin: true },
  { feature: 'Manage Suppliers & Compliance', emp: false, app: false, proc: true, admin: true },
  { feature: 'Generate & Fulfill Purchase Orders', emp: false, app: false, proc: true, admin: true },
  { feature: 'Departments & Categories Config', emp: false, app: false, proc: true, admin: true },
  { feature: 'Analytics, Spend Trends & PDF/Excel Exports', emp: true, app: true, proc: true, admin: true },
  { feature: 'User Provisioning & Workflow Settings', emp: false, app: false, proc: false, admin: true }
];

export default function UserAccessView({ onError, onNotice, user }) {
  const isAdmin = user?.role === 'ROLE_ADMIN';
  const canViewAudit = isAdmin || user?.role === 'ROLE_APPROVER' || user?.role === 'ROLE_PROCUREMENT';
  const [tab, setTab] = useState(isAdmin ? 'users' : canViewAudit ? 'audit' : 'rbac');

  const [users, setUsers] = useState([]);
  const [departments, setDepartments] = useState([]);
  const [logs, setLogs] = useState([]);
  const [moduleFilter, setModuleFilter] = useState('ALL');
  const [logSearch, setLogSearch] = useState('');
  const [loading, setLoading] = useState(false);

  const [createModal, setCreateModal] = useState(false);
  const [editModal, setEditModal] = useState(false);
  const [selectedUser, setSelectedUser] = useState(null);
  const [form, setForm] = useState({ name: '', email: '', password: '', role: 'ROLE_EMPLOYEE', department: '' });
  const [saving, setSaving] = useState(false);

  async function loadUsers() {
    if (!isAdmin) return;
    setLoading(true);
    try {
      const [userList, deptList] = await Promise.all([
        usersApi.list(),
        departmentsApi.list().catch(() => [])
      ]);
      setUsers(userList || []);
      setDepartments(deptList || []);
    } catch (err) {
      onError?.(err.message);
    } finally {
      setLoading(false);
    }
  }

  async function loadAuditLogs() {
    if (!canViewAudit) return;
    setLoading(true);
    try {
      const res = await auditLogsApi.list({ module: moduleFilter, search: logSearch });
      setLogs(res || []);
    } catch (err) {
      onError?.(err.message);
    } finally {
      setLoading(false);
    }
  }

  useEffect(() => {
    if (tab === 'users') loadUsers();
    if (tab === 'audit') loadAuditLogs();
  }, [tab, moduleFilter]);

  async function handleCreateUser(e) {
    e.preventDefault();
    setSaving(true);
    try {
      await usersApi.create(form);
      setCreateModal(false);
      setForm({ name: '', email: '', password: '', role: 'ROLE_EMPLOYEE', department: '' });
      onNotice?.('User provisioned successfully.');
      await loadUsers();
    } catch (err) {
      onError?.(err.message);
    } finally {
      setSaving(false);
    }
  }

  async function handleUpdateAccess(e) {
    e.preventDefault();
    if (!selectedUser) return;
    setSaving(true);
    try {
      await usersApi.updateAccess(selectedUser.id, { role: form.role, department: form.department });
      setEditModal(false);
      onNotice?.(`Updated role access for ${selectedUser.name}.`);
      await loadUsers();
    } catch (err) {
      onError?.(err.message);
    } finally {
      setSaving(false);
    }
  }

  async function toggleStatus(u) {
    try {
      await usersApi.changeStatus(u.id, !u.active);
      onNotice?.(`Account ${u.email} ${!u.active ? 'activated' : 'deactivated'}.`);
      await loadUsers();
    } catch (err) {
      onError?.(err.message);
    }
  }

  return (
    <div>
      <div className="page-heading">
        <div>
          <div className="eyebrow"><span className="eyebrow-line" /> MODULE 5 · SECURITY, RBAC &amp; AUDIT LOGGING</div>
          <h1>User &amp; Access Governance</h1>
          <p className="subtitle">
            Manage organizational roles, review authorization policies, and monitor system-wide audit activity.
          </p>
        </div>
        {isAdmin && tab === 'users' && (
          <button className="primary-button" onClick={() => { setForm({ name: '', email: '', password: '', role: 'ROLE_EMPLOYEE', department: '' }); setCreateModal(true); }}>
            <Plus size={17} /> Provision user
          </button>
        )}
      </div>

      <div className="subtabs-bar">
        {isAdmin && (
          <button className={`subtab-btn ${tab === 'users' ? 'active' : ''}`} onClick={() => setTab('users')}>
            <Users size={14} /> User Directory ({users.length})
          </button>
        )}
        {canViewAudit && (
          <button className={`subtab-btn ${tab === 'audit' ? 'active' : ''}`} onClick={() => setTab('audit')}>
            <Activity size={14} /> System Audit Logs
          </button>
        )}
        <button className={`subtab-btn ${tab === 'rbac' ? 'active' : ''}`} onClick={() => setTab('rbac')}>
          <KeyRound size={14} /> Role Permissions Matrix
        </button>
      </div>

      {tab === 'users' && isAdmin && (
        <section className="table-card">
          <div className="table-header">
            <div>
              <h2>Enterprise Accounts <span className="count-pill">{users.length}</span></h2>
              <p>Assign RBAC roles and departments or suspend compromised accounts</p>
            </div>
            <button className="secondary-button" style={{ width: '35px', height: '35px', padding: 0 }} onClick={loadUsers}>
              <RefreshCw size={15} />
            </button>
          </div>
          <div className="table-scroll">
            <table>
              <thead>
                <tr>
                  <th>USER</th>
                  <th>ROLE</th>
                  <th>DEPARTMENT</th>
                  <th>STATUS</th>
                  <th className="actions-head">ACTIONS</th>
                </tr>
              </thead>
              <tbody>
                {loading ? (
                  <tr><td colSpan="5"><div className="loading-state"><span className="spinner" /> Loading users...</div></td></tr>
                ) : users.map((u) => (
                  <tr key={u.id}>
                    <td>
                      <div className="contact-cell">
                        <b>{u.name}</b>
                        <small>{u.email}</small>
                      </div>
                    </td>
                    <td>
                      <span className={`user-badge-role role-${(u.role || 'ROLE_EMPLOYEE').replace('ROLE_', '').toLowerCase()}`}>
                        {(u.role || '').replace('ROLE_', '')}
                      </span>
                    </td>
                    <td>{u.department || <span style={{ color: '#94a3b8' }}>Unassigned</span>}</td>
                    <td>
                      <span className={`status-pill ${u.active ? 'status-active' : 'status-inactive'}`}>
                        <i />{u.active ? 'Active' : 'Disabled'}
                      </span>
                    </td>
                    <td>
                      <div className="row-actions">
                        <button
                          onClick={() => {
                            setSelectedUser(u);
                            setForm({ ...form, role: u.role, department: u.department || '' });
                            setEditModal(true);
                          }}
                          title="Edit role & department"
                        >
                          <Pencil size={15} />
                        </button>
                        <button
                          onClick={() => toggleStatus(u)}
                          title={u.active ? 'Disable account' : 'Activate account'}
                          disabled={u.email === user?.email}
                        >
                          <Power size={15} />
                        </button>
                      </div>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </section>
      )}

      {tab === 'audit' && canViewAudit && (
        <section className="table-card">
          <div className="table-header">
            <div>
              <h2>System Audit Trail <span className="count-pill">{logs.length}</span></h2>
              <p>Immutable security and workflow event log derived from verified JWT context</p>
            </div>
            <div className="table-actions">
              <select className="filter-select" value={moduleFilter} onChange={(e) => setModuleFilter(e.target.value)}>
                <option value="ALL">All Modules</option>
                <option value="AUTH">Authentication</option>
                <option value="REQUISITION">Requisitions</option>
                <option value="PURCHASE_ORDER">Purchase Orders</option>
                <option value="SUPPLIER">Suppliers</option>
                <option value="DEPARTMENT">Departments</option>
                <option value="USER_ACCESS">User Access</option>
                <option value="SETTINGS">Settings</option>
              </select>
              <label className="search-box">
                <Search size={15} />
                <input
                  value={logSearch}
                  onChange={(e) => setLogSearch(e.target.value)}
                  onKeyDown={(e) => { if (e.key === 'Enter') loadAuditLogs(); }}
                  placeholder="Filter actor, ID, details..."
                />
              </label>
              <button className="secondary-button" style={{ width: '35px', height: '35px', padding: 0 }} onClick={loadAuditLogs}>
                <RefreshCw size={15} />
              </button>
            </div>
          </div>
          <div className="table-scroll">
            <table>
              <thead>
                <tr>
                  <th>TIMESTAMP</th>
                  <th>MODULE</th>
                  <th>ACTION</th>
                  <th>ENTITY</th>
                  <th>ACTOR</th>
                  <th>DETAILS</th>
                </tr>
              </thead>
              <tbody>
                {loading ? (
                  <tr><td colSpan="6"><div className="loading-state"><span className="spinner" /> Loading audit trail...</div></td></tr>
                ) : logs.length === 0 ? (
                  <tr><td colSpan="6"><div className="empty-state"><b>No matching audit events</b><p>Perform actions across modules to populate the audit log.</p></div></td></tr>
                ) : logs.map((l) => (
                  <tr key={l.id}>
                    <td>{l.createdAt ? new Date(l.createdAt).toLocaleString() : '—'}</td>
                    <td><span className="category-chip">{l.module}</span></td>
                    <td><b>{l.action}</b></td>
                    <td><span className="supplier-code">{l.entityId || l.entityType}</span></td>
                    <td>
                      <div className="contact-cell">
                        <b>{l.actorName}</b>
                        <small>{l.actorEmail}</small>
                      </div>
                    </td>
                    <td style={{ maxWidth: '340px', whiteSpace: 'normal' }}>{l.details}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </section>
      )}

      {tab === 'rbac' && (
        <section className="table-card">
          <div className="table-header">
            <div>
              <h2>Role-Based Access Control (RBAC) Matrix</h2>
              <p>Enforced on Spring Security 6 filter chain and UI action controls</p>
            </div>
            <span className="insight-tag"><ShieldCheck size={14} /> JWT STATELESS SECURITY</span>
          </div>
          <div className="table-scroll">
            <table>
              <thead>
                <tr>
                  <th>CAPABILITY / ENDPOINT</th>
                  <th>EMPLOYEE</th>
                  <th>APPROVER</th>
                  <th>PROCUREMENT</th>
                  <th>ADMIN</th>
                </tr>
              </thead>
              <tbody>
                {RBAC_MATRIX.map((row) => (
                  <tr key={row.feature}>
                    <td><b>{row.feature}</b></td>
                    <td>{row.emp ? <span className="status-pill status-active"><i />Allowed</span> : <span className="status-pill status-inactive"><i />Restricted</span>}</td>
                    <td>{row.app ? <span className="status-pill status-active"><i />Allowed</span> : <span className="status-pill status-inactive"><i />Restricted</span>}</td>
                    <td>{row.proc ? <span className="status-pill status-active"><i />Allowed</span> : <span className="status-pill status-inactive"><i />Restricted</span>}</td>
                    <td>{row.admin ? <span className="status-pill status-active"><i />Allowed</span> : <span className="status-pill status-inactive"><i />Restricted</span>}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </section>
      )}

      {createModal && (
        <div className="modal-backdrop" onMouseDown={(e) => { if (e.target === e.currentTarget) setCreateModal(false); }}>
          <section className="modal" role="dialog" aria-modal="true">
            <div className="modal-head">
              <div>
                <div className="eyebrow"><span className="eyebrow-line" /> USER PROVISIONING</div>
                <h2>Provision new user</h2>
                <p>Create an enterprise account with assigned role and department.</p>
              </div>
              <button className="icon-button" onClick={() => setCreateModal(false)}><X size={18} /></button>
            </div>
            <form onSubmit={handleCreateUser}>
              <div className="form-grid">
                <label className="form-field"><span>Full name <i>*</i></span>
                  <input required value={form.name} onChange={(e) => setForm({ ...form, name: e.target.value })} placeholder="Jane Doe" />
                </label>
                <label className="form-field"><span>Work email <i>*</i></span>
                  <input type="email" required value={form.email} onChange={(e) => setForm({ ...form, email: e.target.value })} placeholder="jane@company.com" />
                </label>
                <label className="form-field"><span>Initial password <i>*</i></span>
                  <input type="password" minLength="6" required value={form.password} onChange={(e) => setForm({ ...form, password: e.target.value })} placeholder="Minimum 6 characters" />
                </label>
                <label className="form-field"><span>Role <i>*</i></span>
                  <select value={form.role} onChange={(e) => setForm({ ...form, role: e.target.value })}>
                    <option value="ROLE_EMPLOYEE">EMPLOYEE</option>
                    <option value="ROLE_APPROVER">APPROVER</option>
                    <option value="ROLE_PROCUREMENT">PROCUREMENT</option>
                    <option value="ROLE_ADMIN">ADMIN</option>
                  </select>
                </label>
                <label className="form-field wide"><span>Department</span>
                  <select value={form.department} onChange={(e) => setForm({ ...form, department: e.target.value })}>
                    <option value="">-- Unassigned --</option>
                    {departments.map((d) => <option key={d.id} value={d.name}>{d.name}</option>)}
                  </select>
                </label>
              </div>
              <div className="modal-footer">
                <button type="button" className="secondary-button" onClick={() => setCreateModal(false)}>Cancel</button>
                <button type="submit" className="primary-button" disabled={saving}>{saving ? 'Creating...' : 'Create user'}</button>
              </div>
            </form>
          </section>
        </div>
      )}

      {editModal && selectedUser && (
        <div className="modal-backdrop" onMouseDown={(e) => { if (e.target === e.currentTarget) setEditModal(false); }}>
          <section className="modal" role="dialog" aria-modal="true">
            <div className="modal-head">
              <div>
                <div className="eyebrow"><span className="eyebrow-line" /> ROLE &amp; DEPARTMENT</div>
                <h2>Edit access · {selectedUser.name}</h2>
                <p>{selectedUser.email}</p>
              </div>
              <button className="icon-button" onClick={() => setEditModal(false)}><X size={18} /></button>
            </div>
            <form onSubmit={handleUpdateAccess}>
              <div className="form-grid">
                <label className="form-field"><span>Assigned Role <i>*</i></span>
                  <select value={form.role} onChange={(e) => setForm({ ...form, role: e.target.value })}>
                    <option value="ROLE_EMPLOYEE">EMPLOYEE</option>
                    <option value="ROLE_APPROVER">APPROVER</option>
                    <option value="ROLE_PROCUREMENT">PROCUREMENT</option>
                    <option value="ROLE_ADMIN">ADMIN</option>
                  </select>
                </label>
                <label className="form-field"><span>Department</span>
                  <select value={form.department} onChange={(e) => setForm({ ...form, department: e.target.value })}>
                    <option value="">-- Unassigned --</option>
                    {departments.map((d) => <option key={d.id} value={d.name}>{d.name}</option>)}
                  </select>
                </label>
              </div>
              <div className="modal-footer">
                <button type="button" className="secondary-button" onClick={() => setEditModal(false)}>Cancel</button>
                <button type="submit" className="primary-button" disabled={saving}>{saving ? 'Saving...' : 'Update access'}</button>
              </div>
            </form>
          </section>
        </div>
      )}
    </div>
  );
}
