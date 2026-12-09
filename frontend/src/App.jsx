import { useEffect, useMemo, useState } from 'react';
import {
  Activity, Bell, Boxes, Building2, CheckCircle2,
  ChevronDown, CircleDollarSign, ClipboardList, FileBarChart2, LayoutDashboard,
  Menu, Plus, Search, Settings, ShieldCheck, ShoppingCart,
  Truck, X, Pencil, Power, RefreshCw, AlertCircle, LogOut
} from 'lucide-react';
import { suppliersApi, notificationsApi, categoriesApi } from './api.js';
import { useAuth } from './AuthContext.jsx';
import AuthView from './AuthView.jsx';
import OverviewView from './OverviewView.jsx';
import RequisitionsView from './RequisitionsView.jsx';
import PurchaseOrdersView from './PurchaseOrdersView.jsx';
import ReportsView from './ReportsView.jsx';
import DepartmentsView from './DepartmentsView.jsx';
import UserAccessView from './UserAccessView.jsx';
import SettingsView from './SettingsView.jsx';

const navItems = [
  { id: 'overview', label: 'Overview', icon: LayoutDashboard },
  { id: 'requisitions', label: 'Requisitions', icon: ClipboardList },
  { id: 'suppliers', label: 'Suppliers', icon: Truck },
  { id: 'orders', label: 'Purchase Orders', icon: ShoppingCart },
  { id: 'reports', label: 'Analytics & Reports', icon: FileBarChart2 },
  { id: 'departments', label: 'Departments', icon: Building2 },
  { id: 'access', label: 'User & Access', icon: ShieldCheck },
  { id: 'settings', label: 'Settings', icon: Settings }
];

const DEFAULT_CATEGORIES = [
  'Office Supplies', 'Industrial Equipment', 'IT Equipment',
  'Raw Materials', 'Logistics', 'Professional Services', 'Other'
];

const emptyForm = {
  supplierCode: '', name: '', email: '', phone: '', category: 'Office Supplies',
  address: '', status: 'ACTIVE', complianceStatus: 'COMPLIANT',
  performanceRating: '4.50', taxId: '', complianceNotes: ''
};

function initials(name = '') {
  return name.split(/\s+/).filter(Boolean).slice(0, 2).map(part => part[0]).join('').toUpperCase();
}

const VIEW_TITLES = {
  overview: 'Enterprise Overview',
  requisitions: 'Purchase Requisitions',
  suppliers: 'Suppliers & Compliance',
  orders: 'Purchase Orders',
  reports: 'Analytics & Reports',
  departments: 'Departments & Categories',
  access: 'User & Access Governance',
  settings: 'System & Workflow Settings'
};

function App() {
  const { user, loading: authLoading, logout, isAuthenticated, hasAnyRole } = useAuth();
  const [currentView, setCurrentView] = useState('overview');
  const [suppliers, setSuppliers] = useState([]);
  const [supplierPerf, setSupplierPerf] = useState({});
  const [categories, setCategories] = useState(DEFAULT_CATEGORIES);
  const [search, setSearch] = useState('');
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [notice, setNotice] = useState('');
  const [modal, setModal] = useState(false);
  const [editing, setEditing] = useState(null);
  const [form, setForm] = useState(emptyForm);
  const [saving, setSaving] = useState(false);
  const [mobileNav, setMobileNav] = useState(false);

  // Notifications state
  const [notifications, setNotifications] = useState([]);
  const [notifOpen, setNotifOpen] = useState(false);

  async function loadNotifications() {
    if (!isAuthenticated) return;
    try {
      const list = await notificationsApi.list();
      setNotifications(list || []);
    } catch {
      /* ignore silent notification polling failure */
    }
  }

  async function loadSuppliers(query = search) {
    if (!isAuthenticated) return;
    setLoading(true);
    setError('');
    try {
      const [supList, perfList, catList] = await Promise.all([
        suppliersApi.list(query),
        suppliersApi.performance().catch(() => []),
        categoriesApi.list().catch(() => [])
      ]);
      setSuppliers(supList || []);
      const perfMap = {};
      (perfList || []).forEach(p => { perfMap[p.supplierId] = p; });
      setSupplierPerf(perfMap);
      if (catList && catList.length > 0) {
        setCategories(catList.filter(c => c.active).map(c => c.name));
      }
    } catch (e) {
      setError(`${e.message}. Confirm that MySQL is running and the Spring Boot API is available on port 8080.`);
    } finally {
      setLoading(false);
    }
  }

  useEffect(() => {
    if (isAuthenticated) {
      loadNotifications();
    }
  }, [isAuthenticated, currentView]);

  useEffect(() => {
    if (currentView === 'suppliers') {
      loadSuppliers('');
    }
  }, [currentView]);

  useEffect(() => {
    if (currentView === 'suppliers') {
      const id = setTimeout(() => loadSuppliers(search), 250);
      return () => clearTimeout(id);
    }
  }, [search, currentView]);

  const activeCount = useMemo(() => suppliers.filter(s => s.status === 'ACTIVE').length, [suppliers]);
  const compliantCount = useMemo(() => suppliers.filter(s => s.complianceStatus !== 'NON_COMPLIANT').length, [suppliers]);
  const unreadCount = useMemo(() => notifications.filter(n => !n.read).length, [notifications]);

  function openCreate() {
    setEditing(null);
    setForm(emptyForm);
    setModal(true);
  }

  function openEdit(supplier) {
    setEditing(supplier);
    setForm({
      supplierCode: supplier.supplierCode || '',
      name: supplier.name || '',
      email: supplier.email || '',
      phone: supplier.phone || '',
      category: supplier.category || 'Office Supplies',
      address: supplier.address || '',
      status: supplier.status || 'ACTIVE',
      complianceStatus: supplier.complianceStatus || 'COMPLIANT',
      performanceRating: String(supplier.performanceRating ?? '4.50'),
      taxId: supplier.taxId || '',
      complianceNotes: supplier.complianceNotes || ''
    });
    setModal(true);
  }

  async function saveSupplier(event) {
    event.preventDefault();
    setSaving(true);
    setNotice('');
    try {
      const payload = {
        ...form,
        supplierCode: form.supplierCode.trim(),
        name: form.name.trim(),
        email: form.email.trim().toLowerCase(),
        performanceRating: form.performanceRating ? Number(form.performanceRating) : 4.5,
        taxId: form.taxId?.trim() || null,
        complianceNotes: form.complianceNotes?.trim() || null
      };
      if (editing) await suppliersApi.update(editing.id, payload);
      else await suppliersApi.create(payload);
      setModal(false);
      setNotice(editing ? 'Supplier details & compliance updated.' : 'Supplier added successfully.');
      await loadSuppliers(search);
    } catch (e) {
      setError(e.message);
    } finally {
      setSaving(false);
    }
  }

  async function toggleStatus(supplier) {
    const next = supplier.status === 'ACTIVE' ? 'INACTIVE' : 'ACTIVE';
    try {
      await suppliersApi.changeStatus(supplier.id, next);
      setNotice(`${supplier.name} marked ${next.toLowerCase()}.`);
      await loadSuppliers(search);
    } catch (e) { setError(e.message); }
  }

  async function handleMarkRead(id) {
    try {
      await notificationsApi.markRead(id);
      await loadNotifications();
    } catch { /* ignore */ }
  }

  async function handleMarkAllRead() {
    try {
      await notificationsApi.markAllRead();
      await loadNotifications();
    } catch { /* ignore */ }
  }

  function handleNavClick(item) {
    setCurrentView(item.id);
    if (mobileNav) setMobileNav(false);
  }

  if (authLoading) {
    return (
      <div style={{ height: '100vh', display: 'flex', alignItems: 'center', justifyContent: 'center', background: '#0f172a', color: '#fff' }}>
        <div style={{ display: 'flex', alignItems: 'center', gap: '12px' }}>
          <span className="spinner" style={{ borderTopColor: '#6366f1', width: '24px', height: '24px' }}/>
          <span style={{ font: '600 14px Inter, sans-serif' }}>Initializing secure procurement session...</span>
        </div>
      </div>
    );
  }

  if (!isAuthenticated) {
    return <AuthView />;
  }

  return (
    <div className="app-shell">
      {mobileNav && <button className="mobile-scrim" aria-label="Close navigation" onClick={() => setMobileNav(false)} />}
      <aside className={`sidebar ${mobileNav ? 'sidebar-open' : ''}`}>
        <div className="brand">
          <div className="brand-mark"><Boxes size={21} /></div>
          <div><div className="brand-name">ProcureFlow</div><div className="brand-sub">ENTERPRISE PROCUREMENT</div></div>
          <button className="icon-button mobile-close" onClick={() => setMobileNav(false)} aria-label="Close menu"><X size={18}/></button>
        </div>
        <div className="workspace-label">WORKSPACE</div>
        <div className="workspace-select"><div className="workspace-icon">AC</div><div className="workspace-text"><b>Acme Corporation</b><small>Enterprise plan</small></div><ChevronDown size={15}/></div>
        <div className="nav-label">PROCUREMENT</div>
        <nav className="nav-list">
          {navItems.map((item) => {
            const Icon = item.icon;
            const isActive = currentView === item.id;
            return (
              <button
                key={item.id}
                className={`nav-item ${isActive ? 'active' : ''}`}
                onClick={() => handleNavClick(item)}
              >
                <Icon size={18}/><span>{item.label}</span>
              </button>
            );
          })}
        </nav>
        <div className="sidebar-bottom">
          <div className="help-card">
            <div className="help-icon"><ShieldCheck size={17}/></div>
            <b>Security Active</b>
            <p>Authenticated as <b>{user?.name}</b></p>
            <span>ROLE: {(user?.role || '').replace('ROLE_', '')}</span>
          </div>
          <div className="profile" style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', padding: '10px 12px' }}>
            <div style={{ display: 'flex', alignItems: 'center', gap: '10px' }}>
              <div className="avatar">{initials(user?.name || 'User')}</div>
              <div className="profile-info">
                <b>{user?.name}</b>
                <small>{user?.email}</small>
              </div>
            </div>
            <button
              className="icon-button"
              onClick={() => { if (window.confirm('Are you sure you want to sign out?')) logout(); }}
              title="Sign Out"
              aria-label="Sign out"
              style={{ color: '#ef4444' }}
            >
              <LogOut size={16} />
            </button>
          </div>
        </div>
      </aside>

      <main className="main-content">
        <header className="topbar">
          <div className="topbar-left">
            <button className="icon-button menu-toggle" onClick={() => setMobileNav(true)} aria-label="Open menu"><Menu size={20}/></button>
            <span className="breadcrumb-muted">Procurement</span>
            <span className="breadcrumb-slash">/</span>
            <b>{VIEW_TITLES[currentView] || 'Workspace'}</b>
          </div>
          <div className="topbar-right">
            <span className={`user-badge-role role-${(user?.role || 'ROLE_EMPLOYEE').replace('ROLE_', '').toLowerCase()}`}>
              {(user?.role || 'ROLE_EMPLOYEE').replace('ROLE_', '')}
            </span>
            <span className="environment"><span/> JWT PROTECTED</span>
            <div style={{ position: 'relative' }}>
              <button
                className="icon-button notification"
                aria-label="Notifications"
                onClick={() => { setNotifOpen(o => !o); loadNotifications(); }}
              >
                <Bell size={18}/>
                {unreadCount > 0 && <i />}
              </button>
              {notifOpen && (
                <div className="notif-popover">
                  <div className="notif-head">
                    <b>Workflow Notifications ({unreadCount})</b>
                    {unreadCount > 0 && (
                      <button type="button" onClick={handleMarkAllRead}>Mark all read</button>
                    )}
                  </div>
                  <div className="notif-list">
                    {notifications.length === 0 ? (
                      <div className="notif-empty">No workflow notifications yet.</div>
                    ) : notifications.slice(0, 8).map(n => (
                      <div
                        key={n.id}
                        className={`notif-item ${n.read ? 'read' : 'unread'}`}
                        onClick={() => !n.read && handleMarkRead(n.id)}
                      >
                        <b>{n.title}</b>
                        <p>{n.message}</p>
                        <small>{n.createdAt ? new Date(n.createdAt).toLocaleString() : ''}</small>
                      </div>
                    ))}
                  </div>
                </div>
              )}
            </div>
            <button
              onClick={() => { if (window.confirm('Sign out of your session?')) logout(); }}
              title={`Logged in as ${user?.name} (${user?.email}) - Click to sign out`}
              style={{ display: 'flex', alignItems: 'center', gap: '8px', background: '#f8fafc', border: '1px solid #e2e8f0', borderRadius: '8px', padding: '4px 8px', cursor: 'pointer' }}
            >
              <div className="top-avatar" style={{ width: '24px', height: '24px', fontSize: '10px' }}>{initials(user?.name || 'User')}</div>
              <LogOut size={14} style={{ color: '#64748b' }} />
            </button>
          </div>
        </header>

        <div className="page-wrap">
          {notice && (
            <div className="notice" style={{ marginBottom: '16px', borderRadius: '8px' }}>
              <CheckCircle2 size={16}/>{notice}
              <button onClick={() => setNotice('')} aria-label="Dismiss"><X size={14}/></button>
            </div>
          )}
          {error && (
            <div className="error-banner" style={{ marginBottom: '16px', borderRadius: '8px' }}>
              <AlertCircle size={17}/><span>{error}</span>
              <button onClick={() => setError('')} aria-label="Dismiss error"><X size={15}/></button>
            </div>
          )}

          {currentView === 'overview' ? (
            <OverviewView onNavigate={setCurrentView} onError={setError} user={user} />
          ) : currentView === 'requisitions' ? (
            <div>
              <div className="page-heading">
                <div>
                  <div className="eyebrow"><span className="eyebrow-line"/> REQUISITION &amp; LIFECYCLE MANAGEMENT</div>
                  <h1>Purchase Requisitions</h1>
                  <p className="subtitle">Submit employee requisitions, manage multi-item specifications, and track multi-level approval routing.</p>
                </div>
              </div>
              <RequisitionsView onError={setError} onNotice={setNotice} user={user} />
            </div>
          ) : currentView === 'orders' ? (
            <div>
              <div className="page-heading">
                <div>
                  <div className="eyebrow"><span className="eyebrow-line"/> ORDER FULFILLMENT &amp; LIFECYCLE MANAGEMENT</div>
                  <h1>Purchase Orders</h1>
                  <p className="subtitle">Generate orders from approved requisitions, manage delivery schedules, and track procurement lifecycle.</p>
                </div>
              </div>
              <PurchaseOrdersView onError={setError} onNotice={setNotice} user={user} />
            </div>
          ) : currentView === 'reports' ? (
            <ReportsView onError={setError} onNotice={setNotice} user={user} />
          ) : currentView === 'departments' ? (
            <DepartmentsView onError={setError} onNotice={setNotice} user={user} />
          ) : currentView === 'access' ? (
            <UserAccessView onError={setError} onNotice={setNotice} user={user} />
          ) : currentView === 'settings' ? (
            <SettingsView onError={setError} onNotice={setNotice} user={user} />
          ) : (
            <div>
              <div className="page-heading">
                <div>
                  <div className="eyebrow"><span className="eyebrow-line"/> MASTER DATA &amp; COMPLIANCE</div>
                  <h1>Supplier directory</h1>
                  <p className="subtitle">Manage supplier relationships, monitor delivery performance, and track vendor compliance.</p>
                </div>
                {hasAnyRole('ROLE_PROCUREMENT', 'ROLE_ADMIN') && (
                  <button className="primary-button" onClick={openCreate}><Plus size={17}/> Add supplier</button>
                )}
              </div>

              <section className="metrics-grid">
                <Metric label="Total suppliers" value={String(suppliers.length).padStart(2, '0')} note="Matching current view" icon={Truck} tone="blue" trend="Directory"/>
                <Metric label="Active suppliers" value={String(activeCount).padStart(2, '0')} note="Available for procurement" icon={CheckCircle2} tone="green" trend="Active"/>
                <Metric label="Compliant vendors" value={String(compliantCount).padStart(2, '0')} note="Passing compliance checks" icon={ShieldCheck} tone="violet" trend="Compliance"/>
                <Metric label="Supplier categories" value={new Set(suppliers.map(s => s.category)).size.toString().padStart(2, '0')} note="Across visible suppliers" icon={Boxes} tone="amber" trend="Coverage"/>
              </section>

              <section className="insight-strip"><div className="insight-icon"><CircleDollarSign size={19}/></div><div><b>Supplier performance &amp; compliance monitoring</b><p>Real-time fulfillment rates and compliance status help procurement teams select reliable, verified vendors.</p></div><div className="insight-tag"><ShieldCheck size={14}/> VENDOR GOVERNANCE</div></section>

              <section className="table-card">
                <div className="table-header"><div><h2>All suppliers <span className="count-pill">{suppliers.length}</span></h2><p>Supplier records, performance scores, and compliance verification</p></div><div className="table-actions"><label className="search-box"><Search size={16}/><input id="search-suppliers" name="search" value={search} onChange={e => setSearch(e.target.value)} placeholder="Search suppliers..." aria-label="Search suppliers"/>{search && <button onClick={() => setSearch('')} aria-label="Clear search"><X size={14}/></button>}</label><button className="secondary-button" onClick={() => loadSuppliers(search)} title="Refresh"><RefreshCw size={15}/></button></div></div>

                <div className="table-scroll"><table><thead><tr><th>SUPPLIER</th><th>SUPPLIER ID</th><th>CATEGORY</th><th>CONTACT</th><th>PERFORMANCE</th><th>COMPLIANCE</th><th>STATUS</th><th className="actions-head">ACTIONS</th></tr></thead><tbody>
                  {loading ? <tr><td colSpan="8"><div className="loading-state"><span className="spinner"/> Loading supplier records...</div></td></tr>
                  : suppliers.length === 0 ? <tr><td colSpan="8"><div className="empty-state"><div className="empty-icon"><Truck size={23}/></div><b>{search ? 'No suppliers found' : 'Your supplier directory is empty'}</b><p>{search ? 'Try another name, email, or supplier ID.' : 'Add your first supplier to start building the directory.'}</p>{!search && hasAnyRole('ROLE_PROCUREMENT', 'ROLE_ADMIN') && <button className="primary-button small" onClick={openCreate}><Plus size={15}/> Add supplier</button>}</div></td></tr>
                  : suppliers.map(s => {
                    const perf = supplierPerf[s.id];
                    const comp = s.complianceStatus || 'COMPLIANT';
                    return (
                      <tr key={s.id}>
                        <td><div className="supplier-cell"><div className={`supplier-avatar avatar-${(s.id % 5)}`}>{initials(s.name)}</div><div><b>{s.name}</b><small>{s.address || 'Address not provided'}</small></div></div></td>
                        <td><span className="supplier-code">{s.supplierCode}</span></td>
                        <td><span className="category-chip">{s.category}</span></td>
                        <td><div className="contact-cell"><b>{s.email}</b><small>{s.phone || 'No phone provided'}</small></div></td>
                        <td>
                          <div className="contact-cell">
                            <b>★ {Number(s.performanceRating ?? 4.5).toFixed(1)} / 5.0</b>
                            <small>{perf ? `${perf.fulfilledOrders}/${perf.totalOrders} POs (${perf.fulfillmentRate}%)` : 'No orders yet'}</small>
                          </div>
                        </td>
                        <td>
                          <span className={`status-pill ${comp === 'COMPLIANT' ? 'status-approved' : comp === 'PENDING_REVIEW' ? 'status-pending_approval' : 'status-rejected'}`}>
                            <i/>{comp.replace('_', ' ')}
                          </span>
                        </td>
                        <td><span className={`status-pill ${s.status === 'ACTIVE' ? 'status-active' : 'status-inactive'}`}><i/>{s.status === 'ACTIVE' ? 'Active' : 'Inactive'}</span></td>
                        <td><div className="row-actions">{hasAnyRole('ROLE_PROCUREMENT', 'ROLE_ADMIN') ? (<><button onClick={() => openEdit(s)} title="Edit supplier" aria-label={`Edit ${s.name}`}><Pencil size={15}/></button><button onClick={() => toggleStatus(s)} title={s.status === 'ACTIVE' ? 'Deactivate supplier' : 'Activate supplier'} aria-label={`Toggle ${s.name} status`}><Power size={15}/></button></>) : (<span style={{ fontSize: '10px', color: '#94a3b8' }}>Read only</span>)}</div></td>
                      </tr>
                    );
                  })}
                </tbody></table></div>
                <div className="table-footer"><span>Showing <b>{suppliers.length}</b> supplier{suppliers.length === 1 ? '' : 's'}</span><span><span className="live-dot"/> Connected to procurement API</span></div>
              </section>
            </div>
          )}

          <footer className="page-footer">
            <span>© 2026 ProcureFlow · Enterprise Procurement Management System</span>
            <span><span className="footer-status"/> API-connected workspace <span className="footer-divider">·</span> Build 1.0.0</span>
          </footer>
        </div>
      </main>

      {modal && <div className="modal-backdrop" onMouseDown={e => { if (e.target === e.currentTarget) setModal(false); }}><section className="modal" role="dialog" aria-modal="true" aria-labelledby="modal-title"><div className="modal-head"><div><div className="eyebrow"><span className="eyebrow-line"/> SUPPLIER MASTER DATA &amp; COMPLIANCE</div><h2 id="modal-title">{editing ? 'Edit supplier' : 'Add new supplier'}</h2><p>Enter supplier details, compliance status, and performance rating.</p></div><button className="icon-button" onClick={() => setModal(false)} aria-label="Close dialog"><X size={18}/></button></div><form onSubmit={saveSupplier}><div className="form-grid">
        <Field label="Supplier ID" required><input id="supplier-code" name="supplierCode" required maxLength="30" value={form.supplierCode} onChange={e => setForm({...form, supplierCode:e.target.value})} placeholder="e.g. SUP-1004"/></Field>
        <Field label="Supplier name" required><input id="supplier-name" name="name" required maxLength="150" value={form.name} onChange={e => setForm({...form, name:e.target.value})} placeholder="Company or supplier name"/></Field>
        <Field label="Email address" required><input id="supplier-email" name="email" type="email" required maxLength="150" value={form.email} onChange={e => setForm({...form, email:e.target.value})} placeholder="supplier@company.com"/></Field>
        <Field label="Phone number"><input id="supplier-phone" name="phone" maxLength="30" value={form.phone} onChange={e => setForm({...form, phone:e.target.value})} placeholder="Contact number"/></Field>
        <Field label="Category" required><select id="supplier-category" name="category" required value={form.category} onChange={e => setForm({...form, category:e.target.value})}>{categories.map(c => <option key={c}>{c}</option>)}</select></Field>
        <Field label="Status"><select id="supplier-status" name="status" value={form.status} onChange={e => setForm({...form, status:e.target.value})}><option value="ACTIVE">Active</option><option value="INACTIVE">Inactive</option></select></Field>
        <Field label="Compliance status"><select id="supplier-compliance" value={form.complianceStatus} onChange={e => setForm({...form, complianceStatus:e.target.value})}><option value="COMPLIANT">Compliant</option><option value="PENDING_REVIEW">Pending Review</option><option value="NON_COMPLIANT">Non-Compliant</option></select></Field>
        <Field label="Performance rating (1.0 - 5.0)"><input type="number" min="1" max="5" step="0.1" value={form.performanceRating} onChange={e => setForm({...form, performanceRating:e.target.value})}/></Field>
        <Field label="Tax / Registration ID"><input maxLength="60" value={form.taxId} onChange={e => setForm({...form, taxId:e.target.value})} placeholder="e.g. EIN-94-2817261"/></Field>
        <Field label="Compliance notes"><input maxLength="500" value={form.complianceNotes} onChange={e => setForm({...form, complianceNotes:e.target.value})} placeholder="ISO 9001 verified, W-9 on file"/></Field>
        <Field label="Address" wide><textarea id="supplier-address" name="address" rows="2" maxLength="500" value={form.address} onChange={e => setForm({...form, address:e.target.value})} placeholder="City, state, country"/></Field>
      </div><div className="modal-footer"><button type="button" className="secondary-button" onClick={() => setModal(false)}>Cancel</button><button className="primary-button" disabled={saving}>{saving ? 'Saving...' : <>{editing ? <Pencil size={15}/> : <Plus size={16}/>} {editing ? 'Save changes' : 'Create supplier'}</>}</button></div></form></section></div>}
    </div>
  );
}

function Metric({ label, value, note, icon: Icon, tone, trend }) {
  return <article className="metric-card"><div className="metric-top"><span>{label}</span><span className={`metric-icon ${tone}`}><Icon size={18}/></span></div><div className="metric-value">{value}</div><div className="metric-bottom"><span>{note}</span><span className={`metric-trend ${tone}`}>{trend}</span></div></article>;
}
function Field({ label, required, wide, children }) {
  return <label className={`form-field ${wide ? 'wide' : ''}`}><span>{label}{required && <i> *</i>}</span>{children}</label>;
}
export default App;
