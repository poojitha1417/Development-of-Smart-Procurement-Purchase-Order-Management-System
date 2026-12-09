import { useEffect, useState } from 'react';
import {
  Building2, Layers, Plus, Pencil, Power, RefreshCw, ShieldCheck, X
} from 'lucide-react';
import { departmentsApi, categoriesApi } from './api.js';

const emptyDept = {
  code: '',
  name: '',
  costCenter: '',
  managerName: '',
  managerEmail: '',
  annualBudget: '100000',
  approvalLevels: 1,
  active: true
};

const emptyCat = {
  code: '',
  name: '',
  description: '',
  defaultApprovalLevel: 1,
  active: true
};

function formatMoney(val) {
  return '$' + Number(val || 0).toLocaleString('en-US', {
    minimumFractionDigits: 2,
    maximumFractionDigits: 2
  });
}

export default function DepartmentsView({ onError, onNotice, user }) {
  const canEdit = !user || user.role === 'ROLE_PROCUREMENT' || user.role === 'ROLE_ADMIN';
  const [tab, setTab] = useState('departments'); // 'departments' | 'categories'
  const [departments, setDepartments] = useState([]);
  const [categories, setCategories] = useState([]);
  const [loading, setLoading] = useState(true);

  const [deptModal, setDeptModal] = useState(false);
  const [editingDept, setEditingDept] = useState(null);
  const [deptForm, setDeptForm] = useState(emptyDept);

  const [catModal, setCatModal] = useState(false);
  const [editingCat, setEditingCat] = useState(null);
  const [catForm, setCatForm] = useState(emptyCat);
  const [saving, setSaving] = useState(false);

  async function loadAll() {
    setLoading(true);
    try {
      const [depts, cats] = await Promise.all([
        departmentsApi.list(),
        categoriesApi.list()
      ]);
      setDepartments(depts || []);
      setCategories(cats || []);
    } catch (err) {
      onError?.(err.message || 'Failed to load master data');
    } finally {
      setLoading(false);
    }
  }

  useEffect(() => {
    loadAll();
  }, []);

  function openCreateDept() {
    setEditingDept(null);
    setDeptForm(emptyDept);
    setDeptModal(true);
  }

  function openEditDept(d) {
    setEditingDept(d);
    setDeptForm({
      code: d.code || '',
      name: d.name || '',
      costCenter: d.costCenter || '',
      managerName: d.managerName || '',
      managerEmail: d.managerEmail || '',
      annualBudget: String(d.annualBudget ?? 0),
      approvalLevels: d.approvalLevels || 1,
      active: d.active
    });
    setDeptModal(true);
  }

  async function saveDept(e) {
    e.preventDefault();
    setSaving(true);
    try {
      const payload = {
        ...deptForm,
        annualBudget: Number(deptForm.annualBudget || 0),
        approvalLevels: Number(deptForm.approvalLevels || 1)
      };
      if (editingDept) {
        await departmentsApi.update(editingDept.id, payload);
        onNotice?.(`Department ${payload.name} updated.`);
      } else {
        await departmentsApi.create(payload);
        onNotice?.(`Department ${payload.name} created.`);
      }
      setDeptModal(false);
      await loadAll();
    } catch (err) {
      onError?.(err.message);
    } finally {
      setSaving(false);
    }
  }

  async function toggleDeptStatus(d) {
    try {
      await departmentsApi.changeStatus(d.id, !d.active);
      onNotice?.(`${d.name} marked ${!d.active ? 'active' : 'inactive'}.`);
      await loadAll();
    } catch (err) {
      onError?.(err.message);
    }
  }

  function openCreateCat() {
    setEditingCat(null);
    setCatForm(emptyCat);
    setCatModal(true);
  }

  function openEditCat(c) {
    setEditingCat(c);
    setCatForm({
      code: c.code || '',
      name: c.name || '',
      description: c.description || '',
      defaultApprovalLevel: c.defaultApprovalLevel || 1,
      active: c.active
    });
    setCatModal(true);
  }

  async function saveCat(e) {
    e.preventDefault();
    setSaving(true);
    try {
      const payload = {
        ...catForm,
        defaultApprovalLevel: Number(catForm.defaultApprovalLevel || 1)
      };
      if (editingCat) {
        await categoriesApi.update(editingCat.id, payload);
        onNotice?.(`Category ${payload.name} updated.`);
      } else {
        await categoriesApi.create(payload);
        onNotice?.(`Category ${payload.name} created.`);
      }
      setCatModal(false);
      await loadAll();
    } catch (err) {
      onError?.(err.message);
    } finally {
      setSaving(false);
    }
  }

  async function toggleCatStatus(c) {
    try {
      await categoriesApi.changeStatus(c.id, !c.active);
      onNotice?.(`${c.name} marked ${!c.active ? 'active' : 'inactive'}.`);
      await loadAll();
    } catch (err) {
      onError?.(err.message);
    }
  }

  const totalBudget = departments.filter(d => d.active).reduce((sum, d) => sum + Number(d.annualBudget || 0), 0);

  return (
    <div>
      <div className="page-heading">
        <div>
          <div className="eyebrow"><span className="eyebrow-line" /> MODULE 1 · MASTER DATA &amp; HIERARCHIES</div>
          <h1>Departments &amp; Categories</h1>
          <p className="subtitle">
            Maintain organizational cost centers, departmental budgets, approval hierarchies, and procurement categories.
          </p>
        </div>
        {canEdit && (
          <button
            className="primary-button"
            onClick={tab === 'departments' ? openCreateDept : openCreateCat}
          >
            <Plus size={17} /> {tab === 'departments' ? 'Add department' : 'Add category'}
          </button>
        )}
      </div>

      <section className="metrics-grid">
        <article className="metric-card">
          <div className="metric-top"><span>Departments</span><span className="metric-icon blue"><Building2 size={18} /></span></div>
          <div className="metric-value">{String(departments.length).padStart(2, '0')}</div>
          <div className="metric-bottom"><span>{departments.filter(d => d.active).length} active cost centers</span><span className="metric-trend blue">Master Data</span></div>
        </article>
        <article className="metric-card">
          <div className="metric-top"><span>Allocated Budgets</span><span className="metric-icon green"><ShieldCheck size={18} /></span></div>
          <div className="metric-value">{formatMoney(totalBudget)}</div>
          <div className="metric-bottom"><span>Across active departments</span><span className="metric-trend green">Annual Cap</span></div>
        </article>
        <article className="metric-card">
          <div className="metric-top"><span>Procurement Categories</span><span className="metric-icon violet"><Layers size={18} /></span></div>
          <div className="metric-value">{String(categories.length).padStart(2, '0')}</div>
          <div className="metric-bottom"><span>{categories.filter(c => c.active).length} active classifications</span><span className="metric-trend violet">Catalog</span></div>
        </article>
        <article className="metric-card">
          <div className="metric-top"><span>Multi-Level Depts</span><span className="metric-icon amber"><ShieldCheck size={18} /></span></div>
          <div className="metric-value">{String(departments.filter(d => (d.approvalLevels || 1) >= 2).length).padStart(2, '0')}</div>
          <div className="metric-bottom"><span>Require 2+ sign-off levels</span><span className="metric-trend amber">Hierarchy</span></div>
        </article>
      </section>

      <div className="subtabs-bar">
        <button className={`subtab-btn ${tab === 'departments' ? 'active' : ''}`} onClick={() => setTab('departments')}>
          <Building2 size={14} /> Departments &amp; Approval Hierarchy
        </button>
        <button className={`subtab-btn ${tab === 'categories' ? 'active' : ''}`} onClick={() => setTab('categories')}>
          <Layers size={14} /> Procurement Categories
        </button>
      </div>

      {tab === 'departments' ? (
        <section className="table-card">
          <div className="table-header">
            <div>
              <h2>Departments <span className="count-pill">{departments.length}</span></h2>
              <p>Cost center allocations and mandatory approval depth per department</p>
            </div>
            <button className="secondary-button" style={{ width: '35px', height: '35px', padding: 0 }} onClick={loadAll} title="Refresh">
              <RefreshCw size={15} />
            </button>
          </div>
          <div className="table-scroll">
            <table>
              <thead>
                <tr>
                  <th>CODE</th>
                  <th>DEPARTMENT</th>
                  <th>COST CENTER</th>
                  <th>APPROVER / MANAGER</th>
                  <th>ANNUAL BUDGET</th>
                  <th>APPROVAL DEPTH</th>
                  <th>STATUS</th>
                  <th className="actions-head">ACTIONS</th>
                </tr>
              </thead>
              <tbody>
                {loading ? (
                  <tr><td colSpan="8"><div className="loading-state"><span className="spinner" /> Loading departments...</div></td></tr>
                ) : departments.map((d) => (
                  <tr key={d.id}>
                    <td><span className="supplier-code">{d.code}</span></td>
                    <td><b>{d.name}</b></td>
                    <td><span className="category-chip">{d.costCenter}</span></td>
                    <td>
                      <div className="contact-cell">
                        <b>{d.managerName}</b>
                        <small>{d.managerEmail || 'No email'}</small>
                      </div>
                    </td>
                    <td><b>{formatMoney(d.annualBudget)}</b></td>
                    <td>
                      <span className="badge-req-ref">
                        {d.approvalLevels || 1} Level{(d.approvalLevels || 1) > 1 ? 's' : ''}
                      </span>
                    </td>
                    <td>
                      <span className={`status-pill ${d.active ? 'status-active' : 'status-inactive'}`}>
                        <i />{d.active ? 'Active' : 'Inactive'}
                      </span>
                    </td>
                    <td>
                      <div className="row-actions">
                        {canEdit ? (
                          <>
                            <button onClick={() => openEditDept(d)} title="Edit department"><Pencil size={15} /></button>
                            <button onClick={() => toggleDeptStatus(d)} title={d.active ? 'Deactivate' : 'Activate'}><Power size={15} /></button>
                          </>
                        ) : <span style={{ fontSize: '10px', color: '#94a3b8' }}>Read only</span>}
                      </div>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </section>
      ) : (
        <section className="table-card">
          <div className="table-header">
            <div>
              <h2>Procurement Categories <span className="count-pill">{categories.length}</span></h2>
              <p>Standardized spend categories and default authorization tiers</p>
            </div>
            <button className="secondary-button" style={{ width: '35px', height: '35px', padding: 0 }} onClick={loadAll} title="Refresh">
              <RefreshCw size={15} />
            </button>
          </div>
          <div className="table-scroll">
            <table>
              <thead>
                <tr>
                  <th>CODE</th>
                  <th>CATEGORY NAME</th>
                  <th>DESCRIPTION</th>
                  <th>DEFAULT LEVEL</th>
                  <th>STATUS</th>
                  <th className="actions-head">ACTIONS</th>
                </tr>
              </thead>
              <tbody>
                {loading ? (
                  <tr><td colSpan="6"><div className="loading-state"><span className="spinner" /> Loading categories...</div></td></tr>
                ) : categories.map((c) => (
                  <tr key={c.id}>
                    <td><span className="supplier-code">{c.code}</span></td>
                    <td><b>{c.name}</b></td>
                    <td style={{ maxWidth: '320px', whiteSpace: 'normal' }}>{c.description || '—'}</td>
                    <td><span className="badge-req-ref">Level {c.defaultApprovalLevel}</span></td>
                    <td>
                      <span className={`status-pill ${c.active ? 'status-active' : 'status-inactive'}`}>
                        <i />{c.active ? 'Active' : 'Inactive'}
                      </span>
                    </td>
                    <td>
                      <div className="row-actions">
                        {canEdit ? (
                          <>
                            <button onClick={() => openEditCat(c)} title="Edit category"><Pencil size={15} /></button>
                            <button onClick={() => toggleCatStatus(c)} title={c.active ? 'Deactivate' : 'Activate'}><Power size={15} /></button>
                          </>
                        ) : <span style={{ fontSize: '10px', color: '#94a3b8' }}>Read only</span>}
                      </div>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </section>
      )}

      {deptModal && (
        <div className="modal-backdrop" onMouseDown={(e) => { if (e.target === e.currentTarget) setDeptModal(false); }}>
          <section className="modal" role="dialog" aria-modal="true">
            <div className="modal-head">
              <div>
                <div className="eyebrow"><span className="eyebrow-line" /> DEPARTMENT MASTER DATA</div>
                <h2>{editingDept ? 'Edit department' : 'Add department'}</h2>
                <p>Configure department budget cap and multi-level approval hierarchy.</p>
              </div>
              <button className="icon-button" onClick={() => setDeptModal(false)}><X size={18} /></button>
            </div>
            <form onSubmit={saveDept}>
              <div className="form-grid">
                <label className="form-field"><span>Department code <i>*</i></span>
                  <input required maxLength="20" value={deptForm.code} onChange={(e) => setDeptForm({ ...deptForm, code: e.target.value })} placeholder="e.g. IT" />
                </label>
                <label className="form-field"><span>Department name <i>*</i></span>
                  <input required maxLength="120" value={deptForm.name} onChange={(e) => setDeptForm({ ...deptForm, name: e.target.value })} placeholder="Information Technology" />
                </label>
                <label className="form-field"><span>Cost center <i>*</i></span>
                  <input required maxLength="40" value={deptForm.costCenter} onChange={(e) => setDeptForm({ ...deptForm, costCenter: e.target.value })} placeholder="CC-1001" />
                </label>
                <label className="form-field"><span>Annual budget ($) <i>*</i></span>
                  <input type="number" min="0" step="0.01" required value={deptForm.annualBudget} onChange={(e) => setDeptForm({ ...deptForm, annualBudget: e.target.value })} />
                </label>
                <label className="form-field"><span>Department manager <i>*</i></span>
                  <input required maxLength="150" value={deptForm.managerName} onChange={(e) => setDeptForm({ ...deptForm, managerName: e.target.value })} placeholder="David Kim" />
                </label>
                <label className="form-field"><span>Manager email</span>
                  <input type="email" maxLength="150" value={deptForm.managerEmail} onChange={(e) => setDeptForm({ ...deptForm, managerEmail: e.target.value })} placeholder="manager@company.com" />
                </label>
                <label className="form-field wide"><span>Minimum approval hierarchy levels <i>*</i></span>
                  <select value={deptForm.approvalLevels} onChange={(e) => setDeptForm({ ...deptForm, approvalLevels: Number(e.target.value) })}>
                    <option value={1}>Level 1 (Single Department Approver)</option>
                    <option value={2}>Level 2 (Department Head + Finance Review)</option>
                    <option value={3}>Level 3 (Department + Finance + Executive Sign-off)</option>
                  </select>
                </label>
              </div>
              <div className="modal-footer">
                <button type="button" className="secondary-button" onClick={() => setDeptModal(false)}>Cancel</button>
                <button type="submit" className="primary-button" disabled={saving}>{saving ? 'Saving...' : 'Save department'}</button>
              </div>
            </form>
          </section>
        </div>
      )}

      {catModal && (
        <div className="modal-backdrop" onMouseDown={(e) => { if (e.target === e.currentTarget) setCatModal(false); }}>
          <section className="modal" role="dialog" aria-modal="true">
            <div className="modal-head">
              <div>
                <div className="eyebrow"><span className="eyebrow-line" /> CATEGORY MASTER DATA</div>
                <h2>{editingCat ? 'Edit category' : 'Add category'}</h2>
                <p>Define procurement category code and default authorization level.</p>
              </div>
              <button className="icon-button" onClick={() => setCatModal(false)}><X size={18} /></button>
            </div>
            <form onSubmit={saveCat}>
              <div className="form-grid">
                <label className="form-field"><span>Category code <i>*</i></span>
                  <input required maxLength="30" value={catForm.code} onChange={(e) => setCatForm({ ...catForm, code: e.target.value })} placeholder="CAT-IT" />
                </label>
                <label className="form-field"><span>Category name <i>*</i></span>
                  <input required maxLength="100" value={catForm.name} onChange={(e) => setCatForm({ ...catForm, name: e.target.value })} placeholder="IT Equipment" />
                </label>
                <label className="form-field wide"><span>Default approval level</span>
                  <select value={catForm.defaultApprovalLevel} onChange={(e) => setCatForm({ ...catForm, defaultApprovalLevel: Number(e.target.value) })}>
                    <option value={1}>Level 1 (Standard)</option>
                    <option value={2}>Level 2 (Elevated)</option>
                    <option value={3}>Level 3 (Executive)</option>
                  </select>
                </label>
                <label className="form-field wide"><span>Description</span>
                  <textarea rows="2" maxLength="400" value={catForm.description} onChange={(e) => setCatForm({ ...catForm, description: e.target.value })} placeholder="Category scope and guidelines" />
                </label>
              </div>
              <div className="modal-footer">
                <button type="button" className="secondary-button" onClick={() => setCatModal(false)}>Cancel</button>
                <button type="submit" className="primary-button" disabled={saving}>{saving ? 'Saving...' : 'Save category'}</button>
              </div>
            </form>
          </section>
        </div>
      )}
    </div>
  );
}
