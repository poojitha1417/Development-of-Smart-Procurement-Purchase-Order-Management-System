import { useEffect, useState } from 'react';
import { Save, Settings, ShieldCheck, Sliders, RefreshCw } from 'lucide-react';
import { settingsApi } from './api.js';

export default function SettingsView({ onError, onNotice, user }) {
  const isAdmin = user?.role === 'ROLE_ADMIN';
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const [form, setForm] = useState({
    organizationName: 'Acme Corporation',
    currencyCode: 'USD',
    defaultTaxRate: '8.00',
    defaultShippingAmount: '25.00',
    level2ApprovalThreshold: '5000.00',
    level3ApprovalThreshold: '25000.00',
    escalationSlaDays: 5,
    autoRouteByThreshold: true,
    emailAlertsEnabled: true
  });

  async function loadSettings() {
    setLoading(true);
    try {
      const data = await settingsApi.get();
      if (data) {
        setForm({
          organizationName: data.organizationName || 'Acme Corporation',
          currencyCode: data.currencyCode || 'USD',
          defaultTaxRate: String(data.defaultTaxRate ?? '8.00'),
          defaultShippingAmount: String(data.defaultShippingAmount ?? '25.00'),
          level2ApprovalThreshold: String(data.level2ApprovalThreshold ?? '5000.00'),
          level3ApprovalThreshold: String(data.level3ApprovalThreshold ?? '25000.00'),
          escalationSlaDays: Number(data.escalationSlaDays ?? 5),
          autoRouteByThreshold: Boolean(data.autoRouteByThreshold),
          emailAlertsEnabled: Boolean(data.emailAlertsEnabled)
        });
      }
    } catch (err) {
      onError?.(err.message || 'Failed to load workflow settings');
    } finally {
      setLoading(false);
    }
  }

  useEffect(() => {
    loadSettings();
  }, []);

  async function handleSave(e) {
    e.preventDefault();
    if (!isAdmin) return;
    setSaving(true);
    try {
      await settingsApi.update({
        organizationName: form.organizationName,
        currencyCode: form.currencyCode,
        defaultTaxRate: Number(form.defaultTaxRate),
        defaultShippingAmount: Number(form.defaultShippingAmount),
        level2ApprovalThreshold: Number(form.level2ApprovalThreshold),
        level3ApprovalThreshold: Number(form.level3ApprovalThreshold),
        escalationSlaDays: Number(form.escalationSlaDays),
        autoRouteByThreshold: form.autoRouteByThreshold,
        emailAlertsEnabled: form.emailAlertsEnabled
      });
      onNotice?.('Workflow automation & enterprise settings saved.');
    } catch (err) {
      onError?.(err.message);
    } finally {
      setSaving(false);
    }
  }

  return (
    <div>
      <div className="page-heading">
        <div>
          <div className="eyebrow"><span className="eyebrow-line" /> WORKFLOW AUTOMATION &amp; GOVERNANCE</div>
          <h1>System &amp; Approval Settings</h1>
          <p className="subtitle">
            Configure multi-level authorization thresholds, SLA escalation rules, and financial defaults.
          </p>
        </div>
        <button className="secondary-button" onClick={loadSettings} disabled={loading}>
          <RefreshCw size={15} /> Reload
        </button>
      </div>

      <section className="insight-strip">
        <div className="insight-icon"><Sliders size={19} /></div>
        <div>
          <b>Automated Multi-Level Routing</b>
          <p>
            Requisitions below ${Number(form.level2ApprovalThreshold || 0).toLocaleString()} require 1-level approval;
            ${Number(form.level2ApprovalThreshold || 0).toLocaleString()}–${Number(form.level3ApprovalThreshold || 0).toLocaleString()} trigger 2-level approval;
            above ${Number(form.level3ApprovalThreshold || 0).toLocaleString()} enforce 3-level executive sign-off.
          </p>
        </div>
        <div className="insight-tag"><ShieldCheck size={14} /> {isAdmin ? 'ADMIN CONFIG' : 'READ ONLY'}</div>
      </section>

      <section className="table-card" style={{ padding: '24px' }}>
        {loading ? (
          <div className="loading-state"><span className="spinner" /> Loading settings...</div>
        ) : (
          <form onSubmit={handleSave}>
            <div className="form-grid">
              <label className="form-field">
                <span>Organization Name <i>*</i></span>
                <input
                  required
                  disabled={!isAdmin}
                  value={form.organizationName}
                  onChange={(e) => setForm({ ...form, organizationName: e.target.value })}
                />
              </label>

              <label className="form-field">
                <span>Currency Code <i>*</i></span>
                <select
                  disabled={!isAdmin}
                  value={form.currencyCode}
                  onChange={(e) => setForm({ ...form, currencyCode: e.target.value })}
                >
                  <option value="USD">USD ($)</option>
                  <option value="EUR">EUR (€)</option>
                  <option value="GBP">GBP (£)</option>
                  <option value="INR">INR (₹)</option>
                </select>
              </label>

              <label className="form-field">
                <span>Level 2 Approval Threshold ($) <i>*</i></span>
                <input
                  type="number"
                  min="0"
                  step="0.01"
                  required
                  disabled={!isAdmin}
                  value={form.level2ApprovalThreshold}
                  onChange={(e) => setForm({ ...form, level2ApprovalThreshold: e.target.value })}
                />
              </label>

              <label className="form-field">
                <span>Level 3 Executive Threshold ($) <i>*</i></span>
                <input
                  type="number"
                  min="0"
                  step="0.01"
                  required
                  disabled={!isAdmin}
                  value={form.level3ApprovalThreshold}
                  onChange={(e) => setForm({ ...form, level3ApprovalThreshold: e.target.value })}
                />
              </label>

              <label className="form-field">
                <span>Default PO Tax Rate (%)</span>
                <input
                  type="number"
                  min="0"
                  max="100"
                  step="0.01"
                  required
                  disabled={!isAdmin}
                  value={form.defaultTaxRate}
                  onChange={(e) => setForm({ ...form, defaultTaxRate: e.target.value })}
                />
              </label>

              <label className="form-field">
                <span>Default PO Shipping ($)</span>
                <input
                  type="number"
                  min="0"
                  step="0.01"
                  required
                  disabled={!isAdmin}
                  value={form.defaultShippingAmount}
                  onChange={(e) => setForm({ ...form, defaultShippingAmount: e.target.value })}
                />
              </label>

              <label className="form-field">
                <span>Workflow Exception SLA (Days)</span>
                <input
                  type="number"
                  min="1"
                  max="90"
                  required
                  disabled={!isAdmin}
                  value={form.escalationSlaDays}
                  onChange={(e) => setForm({ ...form, escalationSlaDays: Number(e.target.value) })}
                />
              </label>

              <div className="form-field" style={{ justifyContent: 'center', gap: '10px' }}>
                <label style={{ display: 'flex', alignItems: 'center', gap: '8px', cursor: isAdmin ? 'pointer' : 'default' }}>
                  <input
                    type="checkbox"
                    style={{ width: '16px', height: '16px' }}
                    disabled={!isAdmin}
                    checked={form.autoRouteByThreshold}
                    onChange={(e) => setForm({ ...form, autoRouteByThreshold: e.target.checked })}
                  />
                  <span>Enable automated threshold-based multi-level routing</span>
                </label>

                <label style={{ display: 'flex', alignItems: 'center', gap: '8px', cursor: isAdmin ? 'pointer' : 'default' }}>
                  <input
                    type="checkbox"
                    style={{ width: '16px', height: '16px' }}
                    disabled={!isAdmin}
                    checked={form.emailAlertsEnabled}
                    onChange={(e) => setForm({ ...form, emailAlertsEnabled: e.target.checked })}
                  />
                  <span>Enable workflow notification triggers on state transitions</span>
                </label>
              </div>
            </div>

            {isAdmin && (
              <div className="modal-footer" style={{ marginTop: '20px' }}>
                <button type="submit" className="primary-button" disabled={saving}>
                  <Save size={15} /> {saving ? 'Saving...' : 'Save configuration'}
                </button>
              </div>
            )}
          </form>
        )}
      </section>
    </div>
  );
}
