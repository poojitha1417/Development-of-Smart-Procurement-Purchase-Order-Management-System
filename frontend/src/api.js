const API_BASE = import.meta.env.VITE_API_BASE_URL || 'http://localhost:8080/api';
const TOKEN_KEY = 'procura_auth_token';

async function request(path, options = {}) {
  const token = localStorage.getItem(TOKEN_KEY);
  const headers = {
    'Content-Type': 'application/json',
    ...(token ? { 'Authorization': `Bearer ${token}` } : {}),
    ...(options.headers || {})
  };

  const response = await fetch(`${API_BASE}${path}`, {
    ...options,
    headers
  });

  if (!response.ok) {
    if (response.status === 401 && !path.startsWith('/auth')) {
      localStorage.removeItem(TOKEN_KEY);
      window.dispatchEvent(new CustomEvent('auth:expired'));
    }

    let message = `Request failed (${response.status})`;
    try {
      const body = await response.json();
      message = body.message || body.detail || body.error || message;
    } catch { /* response may have no JSON body */ }
    throw new Error(message);
  }
  if (response.status === 204) return null;
  return response.json();
}

export const authApi = {
  login: (credentials) => request('/auth/login', { method: 'POST', body: JSON.stringify(credentials) }),
  register: (payload) => request('/auth/register', { method: 'POST', body: JSON.stringify(payload) }),
  getMe: () => request('/auth/me')
};

export const suppliersApi = {
  list: (search = '') => request(`/suppliers${search ? `?search=${encodeURIComponent(search)}` : ''}`),
  performance: () => request('/suppliers/performance'),
  create: (payload) => request('/suppliers', { method: 'POST', body: JSON.stringify(payload) }),
  update: (id, payload) => request(`/suppliers/${id}`, { method: 'PUT', body: JSON.stringify(payload) }),
  changeStatus: (id, status) => request(`/suppliers/${id}/status`, {
    method: 'PATCH', body: JSON.stringify({ status })
  })
};

export const requisitionsApi = {
  list: (params = {}) => {
    const query = new URLSearchParams();
    if (params.search) query.append('search', params.search);
    if (params.status && params.status !== 'ALL') query.append('status', params.status);
    if (params.priority && params.priority !== 'ALL') query.append('priority', params.priority);
    const qs = query.toString();
    return request(`/requisitions${qs ? `?${qs}` : ''}`);
  },
  get: (id) => request(`/requisitions/${id}`),
  getNextNumber: () => request('/requisitions/next-number'),
  getMetrics: () => request('/requisitions/metrics'),
  getExceptions: () => request('/requisitions/exceptions'),
  create: (payload) => request('/requisitions', { method: 'POST', body: JSON.stringify(payload) }),
  update: (id, payload) => request(`/requisitions/${id}`, { method: 'PUT', body: JSON.stringify(payload) }),
  delete: (id) => request(`/requisitions/${id}`, { method: 'DELETE' }),
  submit: (id, decision = {}) => request(`/requisitions/${id}/submit`, { method: 'POST', body: JSON.stringify(decision) }),
  approve: (id, decision = {}) => request(`/requisitions/${id}/approve`, { method: 'POST', body: JSON.stringify(decision) }),
  reject: (id, decision = {}) => request(`/requisitions/${id}/reject`, { method: 'POST', body: JSON.stringify(decision) }),
  escalate: (id, decision = {}) => request(`/requisitions/${id}/escalate`, { method: 'POST', body: JSON.stringify(decision) })
};

export const purchaseOrdersApi = {
  list: (params = {}) => {
    const query = new URLSearchParams();
    if (params.search) query.append('search', params.search);
    if (params.status && params.status !== 'ALL') query.append('status', params.status);
    const qs = query.toString();
    return request(`/purchase-orders${qs ? `?${qs}` : ''}`);
  },
  get: (id) => request(`/purchase-orders/${id}`),
  getNextNumber: () => request('/purchase-orders/next-number'),
  getMetrics: () => request('/purchase-orders/metrics'),
  getApprovedRequisitions: () => request('/purchase-orders/approved-requisitions'),
  createFromRequisition: (requisitionId, payload) =>
    request(`/purchase-orders/from-requisition/${requisitionId}`, {
      method: 'POST',
      body: JSON.stringify(payload)
    }),
  update: (id, payload) =>
    request(`/purchase-orders/${id}`, {
      method: 'PUT',
      body: JSON.stringify(payload)
    }),
  changeStatus: (id, status, actor = '', comments = '') =>
    request(`/purchase-orders/${id}/status`, {
      method: 'PATCH',
      body: JSON.stringify({ status, actor, comments })
    })
};

export async function downloadFile(path, defaultFilename = 'download') {
  const token = localStorage.getItem(TOKEN_KEY);
  const headers = {
    ...(token ? { 'Authorization': `Bearer ${token}` } : {})
  };
  const response = await fetch(`${API_BASE}${path}`, { headers });
  if (!response.ok) {
    let msg = `Download failed (${response.status})`;
    try {
      const err = await response.json();
      msg = err.message || msg;
    } catch {}
    throw new Error(msg);
  }
  const blob = await response.blob();
  const url = window.URL.createObjectURL(blob);
  const a = document.createElement('a');
  a.href = url;

  const disposition = response.headers.get('Content-Disposition');
  let filename = defaultFilename;
  if (disposition && disposition.includes('filename=')) {
    const match = disposition.match(/filename="?([^";]+)"?/);
    if (match && match[1]) filename = match[1];
  }
  a.download = filename;
  document.body.appendChild(a);
  a.click();
  a.remove();
  window.URL.revokeObjectURL(url);
}

function buildQueryString(params = {}) {
  const query = new URLSearchParams();
  for (const [key, value] of Object.entries(params)) {
    if (value !== null && value !== undefined && value !== '' && value !== 'ALL') {
      query.append(key, value);
    }
  }
  return query.toString();
}

export const reportsApi = {
  getDashboard: (params = {}) => {
    const qs = buildQueryString(params);
    return request(`/reports/dashboard${qs ? `?${qs}` : ''}`);
  },
  getSpendingTrends: (params = {}) => {
    const qs = buildQueryString(params);
    return request(`/reports/spending-trends${qs ? `?${qs}` : ''}`);
  },
  getSupplierPerformance: (params = {}) => {
    const qs = buildQueryString(params);
    return request(`/reports/supplier-performance${qs ? `?${qs}` : ''}`);
  },
  getDepartments: () => request('/reports/departments'),
  getPurchaseOrders: (params = {}) => {
    const qs = buildQueryString(params);
    return request(`/reports/purchase-orders${qs ? `?${qs}` : ''}`);
  },
  getRequisitions: (params = {}) => {
    const qs = buildQueryString(params);
    return request(`/reports/requisitions${qs ? `?${qs}` : ''}`);
  },
  downloadPoExcel: (params = {}) => {
    const qs = buildQueryString(params);
    return downloadFile(`/reports/export/excel/purchase-orders${qs ? `?${qs}` : ''}`, 'purchase-orders-report.xlsx');
  },
  downloadRequisitionExcel: (params = {}) => {
    const qs = buildQueryString(params);
    return downloadFile(`/reports/export/excel/requisitions${qs ? `?${qs}` : ''}`, 'requisitions-report.xlsx');
  },
  downloadPoPdf: (id) => {
    return downloadFile(`/reports/export/pdf/purchase-order/${id}`, `PurchaseOrder-${id}.pdf`);
  },
  downloadRequisitionPdf: (id) => {
    return downloadFile(`/reports/export/pdf/requisition/${id}`, `Requisition-${id}.pdf`);
  }
};

export const departmentsApi = {
  list: () => request('/departments'),
  create: (payload) => request('/departments', { method: 'POST', body: JSON.stringify(payload) }),
  update: (id, payload) => request(`/departments/${id}`, { method: 'PUT', body: JSON.stringify(payload) }),
  changeStatus: (id, active) => request(`/departments/${id}/status`, {
    method: 'PATCH', body: JSON.stringify({ active })
  })
};

export const categoriesApi = {
  list: () => request('/categories'),
  create: (payload) => request('/categories', { method: 'POST', body: JSON.stringify(payload) }),
  update: (id, payload) => request(`/categories/${id}`, { method: 'PUT', body: JSON.stringify(payload) }),
  changeStatus: (id, active) => request(`/categories/${id}/status`, {
    method: 'PATCH', body: JSON.stringify({ active })
  })
};

export const settingsApi = {
  get: () => request('/settings'),
  update: (payload) => request('/settings', { method: 'PUT', body: JSON.stringify(payload) })
};

export const usersApi = {
  list: () => request('/users'),
  create: (payload) => request('/users', { method: 'POST', body: JSON.stringify(payload) }),
  updateAccess: (id, payload) => request(`/users/${id}/access`, {
    method: 'PATCH', body: JSON.stringify(payload)
  }),
  changeStatus: (id, active) => request(`/users/${id}/status`, {
    method: 'PATCH', body: JSON.stringify({ active })
  })
};

export const auditLogsApi = {
  list: (params = {}) => {
    const qs = buildQueryString(params);
    return request(`/audit-logs${qs ? `?${qs}` : ''}`);
  },
  recent: () => request('/audit-logs/recent')
};

export const notificationsApi = {
  list: () => request('/notifications'),
  markRead: (id) => request(`/notifications/${id}/read`, { method: 'PATCH' }),
  markAllRead: () => request('/notifications/read-all', { method: 'POST' })
};


