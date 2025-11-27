// Simple SPA for the VPN service REST API.
// Stores API key in localStorage under 'vpn_api_key'

const SELECTORS = {
  apiKey: document.getElementById('apiKey'),
  saveKey: document.getElementById('saveKey'),
  clearKey: document.getElementById('clearKey'),
  keyStatus: document.getElementById('keyStatus'),
  connectForm: document.getElementById('connectForm'),
  connectResult: document.getElementById('connectResult'),
  refreshList: document.getElementById('refreshList'),
  connectionsTableBody: document.querySelector('#connectionsTable tbody'),
  details: document.getElementById('details'),
  resetForm: document.getElementById('resetForm')
};

const STORAGE_KEY = 'vpn_api_key';

function getApiKey() {
  return localStorage.getItem(STORAGE_KEY) || '';
}
function setApiKey(val) {
  if (val) localStorage.setItem(STORAGE_KEY, val);
  else localStorage.removeItem(STORAGE_KEY);
  updateKeyUI();
}
function updateKeyUI() {
  const k = getApiKey();
  SELECTORS.apiKey.value = k ? '••••••••' : '';
  SELECTORS.keyStatus.textContent = k ? 'Saved in browser' : 'No key saved';
}

function apiFetch(path, opts = {}) {
  const headers = opts.headers || {};
  const key = getApiKey();
  if (key) headers['X-API-KEY'] = key;
  headers['Accept'] = 'application/json';
  if (opts.body && !(opts.body instanceof FormData)) {
    headers['Content-Type'] = 'application/json';
  }
  return fetch(path, { ...opts, headers }).then(async res => {
    const ct = res.headers.get('content-type') || '';
    let body = null;
    if (ct.includes('application/json')) {
      body = await res.json();
    } else {
      body = await res.text();
    }
    if (!res.ok) {
      const err = new Error('HTTP ' + res.status);
      err.status = res.status;
      err.body = body;
      throw err;
    }
    return body;
  });
}

function renderConnections(list) {
  const tbody = SELECTORS.connectionsTableBody;
  tbody.innerHTML = '';
  if (!list || list.length === 0) {
    const tr = document.createElement('tr');
    const td = document.createElement('td');
    td.colSpan = 6;
    td.textContent = 'No active connections';
    td.style.color = '#6b7280';
    tr.appendChild(td);
    tbody.appendChild(tr);
    return;
  }

  list.forEach(conn => {
    const tr = document.createElement('tr');
    tr.innerHTML = `
      <td class="id">${conn.id}</td>
      <td>${conn.name || ''}</td>
      <td>${conn.startedAt ? new Date(conn.startedAt).toLocaleString() : ''}</td>
      <td>${conn.pid || ''}</td>
      <td>${conn.status || ''}</td>
      <td class="actionsCell"></td>
    `;
    const actionsCell = tr.querySelector('.actionsCell');
    const viewBtn = document.createElement('button');
    viewBtn.textContent = 'View';
    viewBtn.className = 'actionBtn view';
    viewBtn.onclick = () => showDetails(conn.id);

    const statusBtn = document.createElement('button');
    statusBtn.textContent = 'Status';
    statusBtn.className = 'actionBtn status';
    statusBtn.onclick = () => loadStatus(conn.id);

    const disconnectBtn = document.createElement('button');
    disconnectBtn.textContent = 'Disconnect';
    disconnectBtn.className = 'actionBtn disconnect';
    disconnectBtn.onclick = () => doDisconnect(conn.id);

    actionsCell.appendChild(viewBtn);
    actionsCell.appendChild(statusBtn);
    actionsCell.appendChild(disconnectBtn);

    tbody.appendChild(tr);
  });
}

async function loadList() {
  SELECTORS.listResult = SELECTORS.listResult; // no-op to keep behavior similar to previous code
  try {
    const list = await apiFetch('/vpn/list');
    renderConnections(list);
    SELECTORS.connectResult.textContent = '';
  } catch (err) {
    SELECTORS.connectResult.textContent = 'Failed to fetch list: ' + (err.body ? JSON.stringify(err.body) : err.message);
  }
}

async function showDetails(id) {
  try {
    const res = await apiFetch('/vpn/status/' + encodeURIComponent(id));
    SELECTORS.details.textContent = JSON.stringify(res, null, 2);
  } catch (err) {
    SELECTORS.details.textContent = 'Failed to load details: ' + (err.body ? JSON.stringify(err.body) : err.message);
  }
}

async function loadStatus(id) {
  try {
    const res = await apiFetch('/vpn/status/' + encodeURIComponent(id));
    alert('Status for ' + id + ':\n' + JSON.stringify(res, null, 2));
  } catch (err) {
    alert('Failed to get status: ' + (err.body ? JSON.stringify(err.body) : err.message));
  }
}

async function doDisconnect(id) {
  if (!confirm('Disconnect ' + id + '?')) return;
  try {
    const res = await apiFetch('/vpn/disconnect/' + encodeURIComponent(id), { method: 'POST' });
    await loadList();
    alert('Disconnected: ' + JSON.stringify(res));
  } catch (err) {
    alert('Failed to disconnect: ' + (err.body ? JSON.stringify(err.body) : err.message));
  }
}

SELECTORS.connectForm.addEventListener('submit', async (ev) => {
  ev.preventDefault();
  const name = document.getElementById('name').value.trim();
  const username = document.getElementById('username').value.trim();
  const password = document.getElementById('password').value;
  const extraArgs = document.getElementById('extraArgs').value.trim();
  const config = document.getElementById('config').value;

  if (!name || !config) {
    SELECTORS.connectResult.textContent = 'Name and config are required';
    return;
  }

  const payload = { name, config };
  if (username) payload.username = username;
  if (password) payload.password = password;
  if (extraArgs) payload.extraArgs = extraArgs;

  SELECTORS.connectResult.textContent = 'Connecting...';

  try {
    const res = await apiFetch('/vpn/connect', { method: 'POST', body: JSON.stringify(payload) });
    SELECTORS.connectResult.textContent = 'Connected: ' + JSON.stringify(res);
    await loadList();
  } catch (err) {
    SELECTORS.connectResult.textContent = 'Connect failed: ' + (err.body ? JSON.stringify(err.body) : err.message);
  }
});

SELECTORS.saveKey.addEventListener('click', () => {
  const val = SELECTORS.apiKey.value.trim();
  if (!val) {
    alert('Enter API key to save');
    return;
  }
  setApiKey(val);
  // For UX, mask the input
  SELECTORS.apiKey.value = '••••••••';
});

SELECTORS.clearKey.addEventListener('click', () => {
  if (!confirm('Clear saved API key from browser?')) return;
  setApiKey('');
});

SELECTORS.refreshList.addEventListener('click', () => loadList());
SELECTORS.resetForm.addEventListener('click', () => {
  SELECTORS.connectForm.reset();
  SELECTORS.connectResult.textContent = '';
});

window.addEventListener('load', () => {
  updateKeyUI();
  loadList();
});