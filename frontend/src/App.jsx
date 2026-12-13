import { useCallback, useEffect, useMemo, useState } from 'react';
import axios from 'axios';

const api = axios.create({
  baseURL: import.meta.env.VITE_API_BASE_URL || '/api',
  timeout: 30000,
});

const METHODS = ['GET', 'POST', 'PUT', 'PATCH', 'DELETE'];
const EMPTY_REQUEST = {
  id: null,
  name: '',
  method: 'GET',
  url: '',
  headers: '{\n  "Accept": "application/json"\n}',
  body: '',
  assertions: [],
};

function Icon({ name, size = 18 }) {
  const common = { width: size, height: size, viewBox: '0 0 24 24', fill: 'none', stroke: 'currentColor', strokeWidth: 1.7, strokeLinecap: 'round', strokeLinejoin: 'round', 'aria-hidden': true };
  const paths = {
    grid: <><rect x="3.5" y="3.5" width="7" height="7" rx="1.5"/><rect x="13.5" y="3.5" width="7" height="7" rx="1.5"/><rect x="3.5" y="13.5" width="7" height="7" rx="1.5"/><rect x="13.5" y="13.5" width="7" height="7" rx="1.5"/></>,
    send: <><path d="m21 3-7.2 18-3.7-7.1L3 10.2 21 3Z"/><path d="M10.1 13.9 15 9"/></>,
    folder: <><path d="M3.5 6.5A1.5 1.5 0 0 1 5 5h5l2 2h7A1.5 1.5 0 0 1 20.5 8.5v9A1.5 1.5 0 0 1 19 19H5a1.5 1.5 0 0 1-1.5-1.5v-11Z"/><path d="M3.5 9h17"/></>,
    plus: <><path d="M12 5v14M5 12h14"/></>,
    chevron: <path d="m9 18 6-6-6-6"/>,
    clock: <><circle cx="12" cy="12" r="8.5"/><path d="M12 7v5l3.5 2"/></>,
    settings: <><circle cx="12" cy="12" r="3"/><path d="m19.4 15 .1.1 1.1.9-1 1.8-1.3-.4a7.8 7.8 0 0 1-1.7 1l-.3 1.4h-2.1l-.4-1.3a7.8 7.8 0 0 1-1.9 0l-.7 1.2-1.9-.8.2-1.4a7.8 7.8 0 0 1-1.3-1.4l-1.4.1-.7-2 1.2-.7a7.8 7.8 0 0 1-.1-1.9l-1.2-.7.8-1.9 1.4.2a7.8 7.8 0 0 1 1.4-1.3l-.1-1.4 2-.7.7 1.2a7.8 7.8 0 0 1 1.9-.1l.7-1.2 1.9.8-.2 1.4a7.8 7.8 0 0 1 1.3 1.4l1.4-.1.7 2-1.2.7a7.8 7.8 0 0 1 .1 1.9l1.2.7-.8 1.9-1.4-.2"/></>,
    trash: <><path d="M4.5 7h15M10 11v6m4-6v6M6.5 7l.8 13h9.4l.8-13M9 7V4.5h6V7"/></>,
    copy: <><rect x="8" y="8" width="11" height="12" rx="2"/><path d="M16 8V5a2 2 0 0 0-2-2H6a2 2 0 0 0-2 2v10a2 2 0 0 0 2 2h2"/></>,
    save: <><path d="M5 3.5h12l3.5 3.5v13.5H4V4.5A1 1 0 0 1 5 3.5Z"/><path d="M8 3.5v5h8v-5M8 20v-7h8v7"/></>,
    play: <path d="m8 5 11 7-11 7V5Z"/>,
    check: <path d="m5 12 4.5 4.5L19 7"/>,
    alert: <><path d="M12 3 2.8 19h18.4L12 3Z"/><path d="M12 9v4m0 3h.01"/></>,
    close: <><path d="m6 6 12 12M18 6 6 18"/></>,
    code: <><path d="m8 8-4 4 4 4m8-8 4 4-4 4m-2-11-4 14"/></>,
    globe: <><circle cx="12" cy="12" r="9"/><path d="M3.5 12h17M12 3a14 14 0 0 1 0 18M12 3a14 14 0 0 0 0 18"/></>,
    lock: <><rect x="4.5" y="10" width="15" height="10" rx="2"/><path d="M8 10V7a4 4 0 0 1 8 0v3m-4 4v2"/></>,
    search: <><circle cx="10.8" cy="10.8" r="6.8"/><path d="m16 16 4 4"/></>,
    logout: <><path d="M10 4H5.5A1.5 1.5 0 0 0 4 5.5v13A1.5 1.5 0 0 0 5.5 20H10"/><path d="M14 8l4 4-4 4m4-4H9"/></>,
    layers: <><path d="m12 3 9 5-9 5-9-5 9-5Z"/><path d="m3 12 9 5 9-5M3 16l9 5 9-5"/></>,
    flask: <><path d="M9 3h6m-5 0v6l-5.5 9.1A2 2 0 0 0 6.2 21h11.6a2 2 0 0 0 1.7-2.9L14 9V3"/><path d="M8 15h8"/></>,
    up: <><path d="m6 14 6-6 6 6"/></>,
    down: <><path d="m6 10 6 6 6-6"/></>,
    calendar: <><rect x="3.5" y="5" width="17" height="16" rx="2"/><path d="M7.5 3v4m9-4v4M3.5 10h17m-12 4h.01m4 0h.01m4 0h.01"/></>,
  };
  return <svg {...common}>{paths[name] || paths.code}</svg>;
}

function getErrorMessage(error) {
  const data = error?.response?.data;
  if (data?.details && Object.keys(data.details).length) {
    return `${data.message}: ${Object.values(data.details).join('. ')}`;
  }
  return data?.message || error?.message || 'Something went wrong. Please try again.';
}

function methodClass(method) {
  return `method method-${(method || 'get').toLowerCase()}`;
}

function buildHeaderObject(text) {
  let headers;
  try {
    headers = JSON.parse(text || '{}');
  } catch {
    throw new Error('Headers must be valid JSON.');
  }
  if (!headers || Array.isArray(headers) || typeof headers !== 'object') {
    throw new Error('Headers must be a JSON object.');
  }
  if (Object.entries(headers).some(([key, value]) => !key.trim() || typeof value !== 'string')) {
    throw new Error('Every header must have a name and a string value.');
  }
  return headers;
}

function headersToText(value) {
  try {
    const parsed = JSON.parse(value || '{}');
    return JSON.stringify(parsed, null, 2);
  } catch {
    return value || '{}';
  }
}

function base64Utf8(value) {
  const bytes = new TextEncoder().encode(value);
  let binary = '';
  bytes.forEach((byte) => { binary += String.fromCharCode(byte); });
  return window.btoa(binary);
}

function formatResponseBody(body, pretty) {
  if (!pretty) return body || '';
  try {
    return JSON.stringify(JSON.parse(body), null, 2);
  } catch {
    return body || '';
  }
}

function App() {
  const [page, setPage] = useState('builder');
  const [requests, setRequests] = useState([]);
  const [collections, setCollections] = useState([]);
  const [history, setHistory] = useState([]);
  const [schedules, setSchedules] = useState([]);
  const [historyLoading, setHistoryLoading] = useState(false);
  const [schedulesLoading, setSchedulesLoading] = useState(false);
  const [collectionsLoading, setCollectionsLoading] = useState(false);
  const [collectionBusy, setCollectionBusy] = useState('');
  const [collectionResults, setCollectionResults] = useState(null);
  const [activeCollectionId, setActiveCollectionId] = useState(null);
  const [backendState, setBackendState] = useState('checking');
  const [requestLoading, setRequestLoading] = useState(true);
  const [listError, setListError] = useState('');
  const [builder, setBuilder] = useState(EMPTY_REQUEST);
  const [activeTab, setActiveTab] = useState('params');
  const [params, setParams] = useState([]);
  const [authType, setAuthType] = useState('none');
  const [bearerToken, setBearerToken] = useState('');
  const [basicUsername, setBasicUsername] = useState('');
  const [basicPassword, setBasicPassword] = useState('');
  const [execution, setExecution] = useState(null);
  const [responseTab, setResponseTab] = useState('body');
  const [prettyResponse, setPrettyResponse] = useState(true);
  const [busy, setBusy] = useState('');
  const [toast, setToast] = useState(null);
  const [token, setToken] = useState('');
  const [currentUser, setCurrentUser] = useState(null);

  useEffect(() => {
    if (token) api.defaults.headers.common.Authorization = `Bearer ${token}`;
    else delete api.defaults.headers.common.Authorization;
  }, [token]);

  const notify = useCallback((message, kind = 'success') => {
    setToast({ message, kind });
    window.clearTimeout(notify.timeout);
    notify.timeout = window.setTimeout(() => setToast(null), 3600);
  }, []);

  const refreshRequests = useCallback(async () => {
    if (!token) {
      setRequests([]);
      setBackendState('offline');
      setRequestLoading(false);
      return null;
    }
    setRequestLoading(true);
    setListError('');
    try {
      const response = await api.get('/requests');
      setRequests([...response.data].sort((left, right) => new Date(right.updatedAt) - new Date(left.updatedAt)));
      setBackendState('connected');
      return response.data;
    } catch (error) {
      if (error?.response?.status === 401) {
        setToken('');
        setCurrentUser(null);
        notify('Your session ended. Sign in to continue.', 'info');
      }
      setBackendState('offline');
      setListError(getErrorMessage(error));
      return null;
    } finally {
      setRequestLoading(false);
    }
  }, [token, notify]);

  const refreshCollections = useCallback(async () => {
    if (!token) { setCollections([]); return null; }
    setCollectionsLoading(true);
    try {
      const response = await api.get('/collections');
      setCollections(response.data);
      return response.data;
    } catch (error) {
      if (error?.response?.status === 401) { setToken(''); setCurrentUser(null); }
      notify(getErrorMessage(error), 'error');
      return null;
    } finally { setCollectionsLoading(false); }
  }, [token, notify]);

  const refreshHistory = useCallback(async () => {
    if (!token) { setHistory([]); return null; }
    setHistoryLoading(true);
    try {
      const response = await api.get('/executions', { params: { limit: 100 } });
      setHistory(response.data);
      return response.data;
    } catch (error) {
      if (error?.response?.status === 401) { setToken(''); setCurrentUser(null); }
      notify(getErrorMessage(error), 'error');
      return null;
    } finally { setHistoryLoading(false); }
  }, [token, notify]);

  const refreshSchedules = useCallback(async () => {
    if (!token) { setSchedules([]); return null; }
    setSchedulesLoading(true);
    try {
      const response = await api.get('/schedules');
      setSchedules(response.data);
      return response.data;
    } catch (error) {
      if (error?.response?.status === 401) { setToken(''); setCurrentUser(null); }
      notify(getErrorMessage(error), 'error');
      return null;
    } finally { setSchedulesLoading(false); }
  }, [token, notify]);

  useEffect(() => { if (token) refreshRequests(); }, [refreshRequests, token]);
  useEffect(() => { if (token) refreshCollections(); }, [refreshCollections, token]);
  useEffect(() => { if (token) refreshHistory(); }, [refreshHistory, token]);
  useEffect(() => { if (token) refreshSchedules(); }, [refreshSchedules, token]);
  useEffect(() => {
    if (token && page === 'history') refreshHistory();
    if (token && page === 'schedules') refreshSchedules();
  }, [page, token, refreshHistory, refreshSchedules]);

  const logout = () => {
    setToken('');
    setCurrentUser(null);
    setRequests([]);
    setCollections([]);
    setHistory([]);
    setSchedules([]);
    setCollectionResults(null);
    setExecution(null);
    setBuilder({ ...EMPTY_REQUEST });
    setPage('builder');
    notify('You have signed out.', 'info');
  };

  const updateBuilder = (field, value) => setBuilder((current) => ({ ...current, [field]: value }));

  const startNewRequest = () => {
    setBuilder({ ...EMPTY_REQUEST });
    setExecution(null);
    setAuthType('none');
    setBearerToken('');
    setBasicUsername('');
    setBasicPassword('');
    setActiveTab('params');
    setParams([]);
    setPage('builder');
  };

  const openRequest = async (request) => {
    setBuilder({ ...request, assertions: request.assertions || [], headers: headersToText(request.headers) });
    setExecution(null);
    setAuthType('none');
    setBearerToken('');
    setBasicUsername('');
    setBasicPassword('');
    setActiveTab('params');
    try {
      const search = new URL(request.url).searchParams;
      setParams(Array.from(search.entries()).map(([key, value]) => ({ key, value })));
    } catch {
      setParams([]);
    }
    setPage('builder');
  };

  const payloadFromBuilder = (headers = builder.headers) => ({
    name: builder.name.trim(),
    method: builder.method,
    url: builder.url.trim(),
    headers,
    body: builder.body,
    assertions: (builder.assertions || []).map(({ type, path, expectedValue }) => ({ type, path: path || null, expectedValue })),
  });

  const saveRequest = async () => {
    setBusy('save');
    try {
      const headerObject = buildHeaderObject(builder.headers);
      if (Object.keys(headerObject).some((key) => ['authorization', 'proxy-authorization', 'cookie'].includes(key.toLowerCase()))) {
        throw new Error('Use the Authorization tab for credentials. Saved header values are stored in PostgreSQL.');
      }
      const payload = payloadFromBuilder(JSON.stringify(headerObject));
      if (!payload.name || !payload.url) throw new Error('Add a request name and URL before saving.');
      const response = builder.id
        ? await api.put(`/requests/${builder.id}`, payload)
        : await api.post('/requests', payload);
      setBuilder((current) => ({ ...current, ...response.data, headers: headersToText(response.data.headers) }));
      await refreshRequests();
      notify(builder.id ? 'Request updated' : 'Request saved');
    } catch (error) {
      if (error?.response?.status === 401) { setToken(''); setCurrentUser(null); }
      notify(getErrorMessage(error), 'error');
    } finally {
      setBusy('');
    }
  };

  const sendRequest = async () => {
    setBusy('send');
    setExecution(null);
    try {
      const headerObject = buildHeaderObject(builder.headers);
      if (authType === 'bearer' && bearerToken.trim()) {
        headerObject.Authorization = `Bearer ${bearerToken.trim()}`;
      }
      if (authType === 'basic') {
        if (!basicUsername || !basicPassword) throw new Error('Enter both a username and password for Basic Auth.');
        headerObject.Authorization = `Basic ${base64Utf8(`${basicUsername}:${basicPassword}`)}`;
      }
      const payload = payloadFromBuilder(JSON.stringify(headerObject));
      if (!payload.name || !payload.url) throw new Error('Add a request name and URL before sending.');
      const response = await api.post('/requests/execute', payload);
      setExecution(response.data);
      setResponseTab('body');
    } catch (error) {
      if (error?.response?.status === 401) { setToken(''); setCurrentUser(null); }
      notify(getErrorMessage(error), 'error');
    } finally {
      setBusy('');
      refreshHistory();
    }
  };

  const deleteRequest = async (request) => {
    if (!window.confirm(`Delete “${request.name}”? This cannot be undone.`)) return;
    try {
      await api.delete(`/requests/${request.id}`);
      setRequests((current) => current.filter((item) => item.id !== request.id));
      if (builder.id === request.id) startNewRequest();
      notify('Request deleted');
    } catch (error) {
      if (error?.response?.status === 401) { setToken(''); setCurrentUser(null); }
      notify(getErrorMessage(error), 'error');
    }
  };

  const createCollection = async (payload) => {
    setCollectionBusy('create');
    try {
      const response = await api.post('/collections', payload);
      await refreshCollections();
      setActiveCollectionId(response.data.id);
      notify('Collection created');
    } catch (error) { notify(getErrorMessage(error), 'error'); }
    finally { setCollectionBusy(''); }
  };

  const deleteCollection = async (collection) => {
    if (!window.confirm(`Delete “${collection.name}”? Requests in your library will stay saved.`)) return;
    try {
      await api.delete(`/collections/${collection.id}`);
      setCollections((current) => current.filter((item) => item.id !== collection.id));
      if (activeCollectionId === collection.id) setActiveCollectionId(null);
      notify('Collection deleted');
    } catch (error) { notify(getErrorMessage(error), 'error'); }
  };

  const addRequestToCollection = async (collectionId, requestId) => {
    try {
      const response = await api.post(`/collections/${collectionId}/requests/${requestId}`);
      setCollections((current) => current.map((item) => item.id === collectionId ? response.data : item));
      notify('Request added to collection');
    } catch (error) { notify(getErrorMessage(error), 'error'); }
  };

  const removeRequestFromCollection = async (collectionId, requestId) => {
    try {
      const response = await api.delete(`/collections/${collectionId}/requests/${requestId}`);
      setCollections((current) => current.map((item) => item.id === collectionId ? response.data : item));
      notify('Request removed from collection', 'info');
    } catch (error) { notify(getErrorMessage(error), 'error'); }
  };

  const reorderCollection = async (collection, requestIndex, direction) => {
    const requestIds = collection.requests.map((request) => request.id);
    const targetIndex = requestIndex + direction;
    if (targetIndex < 0 || targetIndex >= requestIds.length) return;
    [requestIds[requestIndex], requestIds[targetIndex]] = [requestIds[targetIndex], requestIds[requestIndex]];
    try {
      const response = await api.put(`/collections/${collection.id}/requests/order`, { requestIds });
      setCollections((current) => current.map((item) => item.id === collection.id ? response.data : item));
    } catch (error) { notify(getErrorMessage(error), 'error'); }
  };

  const executeCollection = async (collection) => {
    setCollectionBusy(`run-${collection.id}`);
    setCollectionResults(null);
    try {
      const response = await api.post(`/collections/${collection.id}/execute`);
      setCollectionResults(response.data);
      refreshHistory();
    } catch (error) { notify(getErrorMessage(error), 'error'); }
    finally { setCollectionBusy(''); }
  };

  const createSchedule = async (payload) => {
    try {
      await api.post('/schedules', payload);
      await refreshSchedules();
      notify('Schedule created');
    } catch (error) { notify(getErrorMessage(error), 'error'); }
  };

  const updateSchedule = async (schedule, values) => {
    try {
      const response = await api.put(`/schedules/${schedule.id}`, values);
      setSchedules((current) => current.map((item) => item.id === schedule.id ? response.data : item));
      notify(values.enabled ? 'Schedule enabled' : 'Schedule paused', 'info');
    } catch (error) { notify(getErrorMessage(error), 'error'); }
  };

  const deleteSchedule = async (schedule) => {
    try {
      await api.delete(`/schedules/${schedule.id}`);
      setSchedules((current) => current.filter((item) => item.id !== schedule.id));
      notify('Schedule deleted');
    } catch (error) { notify(getErrorMessage(error), 'error'); }
  };

  const deleteExecution = async (execution) => {
    try {
      await api.delete(`/executions/${execution.id}`);
      setHistory((current) => current.filter((item) => item.id !== execution.id));
      notify('Execution removed from history', 'info');
    } catch (error) { notify(getErrorMessage(error), 'error'); }
  };

  const applyParams = () => {
    try {
      const url = new URL(builder.url);
      url.search = '';
      params.filter((param) => param.key.trim()).forEach((param) => url.searchParams.append(param.key.trim(), param.value));
      updateBuilder('url', url.toString());
      notify('Query parameters applied');
    } catch {
      notify('Enter a valid URL before applying query parameters.', 'error');
    }
  };

  const methodCounts = useMemo(() => METHODS.map((method) => ({
    method,
    count: requests.filter((request) => (request.method || '').toUpperCase() === method).length,
  })), [requests]);
  const uniqueHosts = useMemo(() => new Set(requests.map((request) => {
    try { return new URL(request.url).host; } catch { return request.url; }
  })).size, [requests]);

  if (!token) {
    return <AuthPage onAuthenticated={(auth) => { setToken(auth.accessToken); setCurrentUser(auth.user); notify('Signed in successfully.'); }} />;
  }

  return (
    <div className="app-shell">
      <aside className="sidebar">
        <div className="brand-lockup">
          <div className="brand-mark"><span /></div>
          <div><div className="brand-name">APIForge</div><div className="brand-caption">API WORKSPACE</div></div>
        </div>

        <div className="workspace-switcher">
          <div className="workspace-avatar">A</div>
          <div className="workspace-copy"><span>Local workspace</span><small>PostgreSQL backed</small></div>
          <span className="switcher-caret">⌄</span>
        </div>

        <div className="nav-section-label">WORKSPACE</div>
        <nav className="primary-nav" aria-label="Primary navigation">
          <button className={`nav-item ${page === 'dashboard' ? 'active' : ''}`} onClick={() => setPage('dashboard')}>
            <Icon name="grid" /><span>Overview</span>
          </button>
          <button className={`nav-item ${page === 'builder' ? 'active' : ''}`} onClick={() => setPage('builder')}>
            <Icon name="send" /><span>API Builder</span><span className="nav-shortcut">⌘ 1</span>
          </button>
          <button className={`nav-item ${page === 'saved' ? 'active' : ''}`} onClick={() => setPage('saved')}>
            <Icon name="folder" /><span>Saved requests</span><span className="nav-count">{requests.length}</span>
          </button>
          <button className={`nav-item ${page === 'collections' ? 'active' : ''}`} onClick={() => setPage('collections')}>
            <Icon name="layers" /><span>Collections</span><span className="nav-count">{collections.length}</span>
          </button>
          <button className={`nav-item ${page === 'history' ? 'active' : ''}`} onClick={() => setPage('history')}>
            <Icon name="clock" /><span>Execution history</span>
          </button>
          <button className={`nav-item ${page === 'schedules' ? 'active' : ''}`} onClick={() => setPage('schedules')}>
            <Icon name="calendar" /><span>Schedules</span><span className="nav-count">{schedules.filter((schedule) => schedule.enabled).length}</span>
          </button>
        </nav>

        <div className="saved-section-head">
          <span className="nav-section-label">YOUR REQUESTS</span>
          <button className="icon-button dark-icon" aria-label="Create request" onClick={startNewRequest}><Icon name="plus" size={16} /></button>
        </div>
        <div className="request-shortcuts">
          {requestLoading && <div className="sidebar-muted">Loading requests…</div>}
          {!requestLoading && requests.length === 0 && <div className="sidebar-muted">No saved requests yet.</div>}
          {requests.slice(0, 7).map((request) => (
            <button className={`request-shortcut ${builder.id === request.id ? 'selected' : ''}`} key={request.id} onClick={() => openRequest(request)}>
              <span className={methodClass(request.method)}>{request.method}</span>
              <span className="shortcut-name">{request.name}</span>
            </button>
          ))}
        </div>

        <div className="sidebar-bottom">
          <div className={`backend-pill ${backendState}`}><span className="status-dot" />
            {backendState === 'checking' ? 'Connecting to backend' : backendState === 'connected' ? 'Backend connected' : 'Backend unavailable'}
          </div>
          <button className="nav-item settings-item" onClick={() => notify('Settings will arrive with authentication and workspace management.', 'info')}>
            <Icon name="settings" /><span>Settings</span>
          </button>
          <div className="profile-row"><div className="profile-avatar">{(currentUser?.email || 'AP').slice(0, 2).toUpperCase()}</div><div><strong>{currentUser?.email || 'APIForge user'}</strong><small>Personal workspace</small></div><button className="icon-button logout-button" title="Sign out" aria-label="Sign out" onClick={logout}><Icon name="logout" size={15} /></button></div>
        </div>
      </aside>

      <main className="main-area">
        <header className="topbar">
          <div className="breadcrumbs"><span>Workspace</span><Icon name="chevron" size={14} /><strong>{page === 'dashboard' ? 'Overview' : page === 'saved' ? 'Saved requests' : page === 'collections' ? 'Collections' : page === 'history' ? 'Execution history' : page === 'schedules' ? 'Schedules' : 'API Builder'}</strong></div>
          <div className="topbar-actions">
            <button className="topbar-help" onClick={() => notify('APIForge connects to your local Spring Boot API on port 8080.', 'info')}>Help</button>
            <div className={`connection-state ${backendState}`}><span className="status-dot" />{backendState === 'connected' ? 'Connected' : backendState === 'checking' ? 'Checking' : 'Offline'}</div>
          <button className="profile-avatar top-avatar" aria-label="Sign out" title="Sign out" onClick={logout}>{(currentUser?.email || 'AP').slice(0, 2).toUpperCase()}</button>
          </div>
        </header>

        {page === 'dashboard' && (
          <OverviewPage requests={requests} loading={requestLoading} error={listError} methodCounts={methodCounts}
            uniqueHosts={uniqueHosts} onNew={startNewRequest} onOpen={openRequest} onViewAll={() => setPage('saved')} onRetry={refreshRequests} />
        )}
        {page === 'saved' && (
          <SavedPage requests={requests} loading={requestLoading} error={listError} onNew={startNewRequest}
            onOpen={openRequest} onDelete={deleteRequest} onRetry={refreshRequests} />
        )}
        {page === 'collections' && (
          <CollectionsPage collections={collections} requests={requests} loading={collectionsLoading}
            busy={collectionBusy} results={collectionResults} activeId={activeCollectionId}
            onCreate={createCollection} onDelete={deleteCollection} onAdd={addRequestToCollection}
            onRemove={removeRequestFromCollection} onReorder={reorderCollection} onExecute={executeCollection}
            onSelect={(id) => { setActiveCollectionId(id); setCollectionResults(null); }} />
        )}
        {page === 'history' && <ExecutionHistoryPage history={history} loading={historyLoading} onDelete={deleteExecution} onRefresh={refreshHistory} />}
        {page === 'schedules' && <SchedulesPage schedules={schedules} requests={requests} loading={schedulesLoading} onCreate={createSchedule} onUpdate={updateSchedule} onDelete={deleteSchedule} />}
        {page === 'builder' && (
          <BuilderPage
            builder={builder} updateBuilder={updateBuilder} activeTab={activeTab} setActiveTab={setActiveTab}
            params={params} setParams={setParams} applyParams={applyParams}
            authType={authType} setAuthType={setAuthType} bearerToken={bearerToken} setBearerToken={setBearerToken}
            basicUsername={basicUsername} setBasicUsername={setBasicUsername} basicPassword={basicPassword} setBasicPassword={setBasicPassword}
            execution={execution} responseTab={responseTab} setResponseTab={setResponseTab}
            assertions={builder.assertions || []} onAssertionsChange={(assertions) => updateBuilder('assertions', assertions)}
            prettyResponse={prettyResponse} setPrettyResponse={setPrettyResponse}
            busy={busy} onSave={saveRequest} onSend={sendRequest} onNew={startNewRequest} onDelete={deleteRequest}
          />
        )}
      </main>

      {toast && <div className={`toast toast-${toast.kind}`} role="status"><Icon name={toast.kind === 'error' ? 'alert' : toast.kind === 'success' ? 'check' : 'globe'} size={17} /><span>{toast.message}</span><button onClick={() => setToast(null)} aria-label="Dismiss notification"><Icon name="close" size={15} /></button></div>}
    </div>
  );
}

function AuthPage({ onAuthenticated }) {
  const [mode, setMode] = useState('login');
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [confirmPassword, setConfirmPassword] = useState('');
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState('');
  const registering = mode === 'register';

  const submit = async (event) => {
    event.preventDefault();
    setError('');
    if (registering && password !== confirmPassword) {
      setError('The passwords do not match.');
      return;
    }
    setBusy(true);
    try {
      const endpoint = registering ? '/auth/register' : '/auth/login';
      const response = await api.post(endpoint, { email, password });
      onAuthenticated(response.data);
    } catch (requestError) {
      setError(getErrorMessage(requestError));
    } finally {
      setBusy(false);
    }
  };

  return <main className="auth-page">
    <div className="auth-brand"><div className="brand-mark"><span /></div><span>APIForge</span></div>
    <section className="auth-card surface">
      <div className="auth-card-top"><div className="eyebrow">YOUR API WORKSPACE</div><h1>{registering ? 'Create your account' : 'Welcome back'}</h1><p>{registering ? 'Save and run API requests in your own workspace.' : 'Sign in to continue to your API workspace.'}</p></div>
      <div className="auth-mode-switch" role="tablist" aria-label="Account access">
        <button className={!registering ? 'active' : ''} onClick={() => { setMode('login'); setError(''); }}>Sign in</button>
        <button className={registering ? 'active' : ''} onClick={() => { setMode('register'); setError(''); }}>Create account</button>
      </div>
      <form className="auth-form" onSubmit={submit}>
        <label className="form-field"><span>Email address</span><input type="email" required maxLength={254} autoComplete="email" value={email} onChange={(event) => setEmail(event.target.value)} placeholder="you@example.com" /></label>
        <label className="form-field"><span>Password</span><input type="password" required minLength={registering ? 12 : 1} maxLength={72} autoComplete={registering ? 'new-password' : 'current-password'} value={password} onChange={(event) => setPassword(event.target.value)} placeholder={registering ? 'At least 12 characters' : 'Enter your password'} /></label>
        {registering && <label className="form-field"><span>Confirm password</span><input type="password" required minLength={12} maxLength={72} autoComplete="new-password" value={confirmPassword} onChange={(event) => setConfirmPassword(event.target.value)} placeholder="Re-enter your password" /></label>}
        {error && <div className="auth-error" role="alert"><Icon name="alert" size={16} />{error}</div>}
        <button className="button button-primary auth-submit" type="submit" disabled={busy}>{busy ? <><span className="spinner" />{registering ? 'Creating account' : 'Signing in'}</> : <>{registering ? 'Create account' : 'Sign in'}<Icon name="chevron" size={15} /></>}</button>
      </form>
      <div className="auth-security-note"><Icon name="lock" size={14} /><span>Passwords are hashed. Your sign-in token stays in memory in this tab.</span></div>
    </section>
    <div className="auth-footer">APIForge <span>•</span> PostgreSQL-backed API testing</div>
  </main>;
}

function OverviewPage({ requests, loading, error, methodCounts, uniqueHosts, onNew, onOpen, onViewAll, onRetry }) {
  return (
    <section className="page-content overview-page">
      <div className="page-title-row"><div><div className="eyebrow">WORKSPACE</div><h1>Good to see you.</h1><p className="page-subtitle">Your API testing workspace at a glance.</p></div><button className="button button-primary" onClick={onNew}><Icon name="plus" size={17} /> New request</button></div>
      {error && <InlineError message={error} onRetry={onRetry} />}
      <div className="stats-grid">
        <StatCard label="Saved requests" value={loading ? '—' : requests.length} caption="In your workspace" icon="folder" />
        <StatCard label="Unique endpoints" value={loading ? '—' : uniqueHosts} caption="Hosts represented" icon="globe" />
        <StatCard label="HTTP methods" value={loading ? '—' : methodCounts.filter((item) => item.count > 0).length} caption="Methods in use" icon="code" />
      </div>
      <div className="overview-grid">
        <div className="surface recent-surface">
          <div className="surface-heading"><div><h2>Recent requests</h2><p>Your latest saved API requests</p></div><button className="text-button" onClick={onViewAll}>View all <Icon name="chevron" size={14} /></button></div>
          {loading ? <div className="skeleton-list"><span /><span /><span /></div> : requests.length === 0 ? <EmptyState icon="folder" title="Nothing here yet" text="Save a request from the API builder and it will show up here." action={<button className="button button-secondary" onClick={onNew}><Icon name="plus" size={16} /> Create your first request</button>} /> : (
            <div className="recent-list">{requests.slice(0, 5).map((request) => <RequestRow key={request.id} request={request} onClick={() => onOpen(request)} />)}</div>
          )}
        </div>
        <div className="surface method-surface">
          <div className="surface-heading"><div><h2>Method mix</h2><p>Distribution of saved requests</p></div><div className="mini-icon"><Icon name="code" size={17} /></div></div>
          <div className="method-bars">{methodCounts.map(({ method, count }) => {
            const pct = requests.length ? Math.max(count ? 7 : 0, Math.round(count / requests.length * 100)) : 0;
            return <div className="method-bar-row" key={method}><span className={methodClass(method)}>{method}</span><div className="bar-track"><span className={`bar-fill fill-${method.toLowerCase()}`} style={{ width: `${pct}%` }} /></div><strong>{loading ? '—' : count}</strong></div>;
          })}</div>
          <div className="method-footnote"><span className="tiny-spark">↗</span> Counts update from your saved requests.</div>
        </div>
      </div>
      <div className="tip-banner"><div className="tip-icon"><Icon name="lock" size={19} /></div><div><strong>Built for safer API testing</strong><p>Outbound requests are restricted to public HTTP and HTTPS destinations.</p></div><span className="tip-tag">SSRF protection active</span></div>
    </section>
  );
}

function StatCard({ label, value, caption, icon }) {
  return <div className="surface stat-card"><div className="stat-top"><span>{label}</span><div className="mini-icon"><Icon name={icon} size={17} /></div></div><strong className="stat-value">{value}</strong><span className="stat-caption">{caption}</span></div>;
}

function SavedPage({ requests, loading, error, onNew, onOpen, onDelete, onRetry }) {
  const [search, setSearch] = useState('');
  const filtered = requests.filter((item) => `${item.name} ${item.url} ${item.method}`.toLowerCase().includes(search.toLowerCase()));
  return (
    <section className="page-content saved-page">
      <div className="page-title-row"><div><div className="eyebrow">LIBRARY</div><h1>Saved requests</h1><p className="page-subtitle">Organize and revisit your API requests.</p></div><button className="button button-primary" onClick={onNew}><Icon name="plus" size={17} /> New request</button></div>
      {error && <InlineError message={error} onRetry={onRetry} />}
      <div className="surface saved-table-surface">
        <div className="table-toolbar"><div className="table-count">{loading ? 'Loading…' : `${filtered.length} ${filtered.length === 1 ? 'request' : 'requests'}`}</div><label className="search-field"><Icon name="search" size={16} /><input value={search} onChange={(event) => setSearch(event.target.value)} placeholder="Filter requests" aria-label="Filter requests" /></label></div>
        {loading ? <div className="skeleton-list table-skeleton"><span /><span /><span /><span /></div> : filtered.length === 0 ? <EmptyState icon="folder" title={requests.length ? 'No matching requests' : 'No saved requests'} text={requests.length ? 'Try a different search.' : 'Requests you save from the builder will appear here.'} action={!requests.length && <button className="button button-secondary" onClick={onNew}><Icon name="plus" size={16} /> Create request</button>} /> : (
          <div className="saved-table-wrap"><table className="saved-table"><thead><tr><th>Name</th><th>Method</th><th>URL</th><th>Updated</th><th aria-label="Actions" /></tr></thead><tbody>{filtered.map((request) => <tr key={request.id} onClick={() => onOpen(request)}><td><div className="request-name-cell"><span className="request-file-icon"><Icon name="code" size={16} /></span><strong>{request.name}</strong></div></td><td><span className={methodClass(request.method)}>{request.method}</span></td><td className="url-cell">{request.url}</td><td className="date-cell">{formatDate(request.updatedAt)}</td><td><button className="icon-button delete-row" aria-label={`Delete ${request.name}`} onClick={(event) => { event.stopPropagation(); onDelete(request); }}><Icon name="trash" size={16} /></button></td></tr>)}</tbody></table></div>
        )}
      </div>
    </section>
  );
}

function ExecutionHistoryPage({ history, loading, onDelete, onRefresh }) {
  return <section className="page-content history-page">
    <div className="page-title-row"><div><div className="eyebrow">RUNS</div><h1>Execution history</h1><p className="page-subtitle">Recent manual, collection, and scheduled runs for your account.</p></div><button className="button button-secondary" onClick={onRefresh}><Icon name="clock" size={15} /> Refresh</button></div>
    <div className="surface history-surface">
      <div className="history-table-head"><span>REQUEST</span><span>RESULT</span><span>STATUS</span><span>TIME</span><span>TRIGGER</span><span /></div>
      {loading ? <div className="collection-empty">Loading execution history…</div> : history.length === 0 ? <div className="collection-empty"><div className="empty-state-icon"><Icon name="clock" size={22} /></div><strong>No runs recorded</strong><p>Send a request or run a collection. Results will appear here.</p></div> : <div className="history-list">{history.map((execution) => <ExecutionHistoryRow key={execution.id} execution={execution} onDelete={onDelete} />)}</div>}
    </div>
  </section>;
}

function ExecutionHistoryRow({ execution, onDelete }) {
  const [expanded, setExpanded] = useState(false);
  const [detail, setDetail] = useState(null);
  const [detailLoading, setDetailLoading] = useState(false);
  const [detailError, setDetailError] = useState('');
  let assertionResults = [];
  try { assertionResults = JSON.parse((detail || execution).assertionResults || '[]'); } catch { assertionResults = []; }
  const toggle = async () => {
    const willExpand = !expanded;
    setExpanded(willExpand);
    if (!willExpand || detail || detailLoading) return;
    setDetailLoading(true);
    setDetailError('');
    try { setDetail((await api.get(`/executions/${execution.id}`)).data); }
    catch (error) { setDetailError(getErrorMessage(error)); }
    finally { setDetailLoading(false); }
  };
  return <article className={`history-row ${expanded ? 'expanded' : ''}`}>
    <button className="history-row-summary" onClick={toggle}>
      <span className="history-request"><span className={methodClass(execution.method)}>{execution.method}</span><span><strong>{execution.requestName || 'Untitled request'}</strong><small>{execution.url}</small></span></span>
      <span className={`history-status ${execution.status.toLowerCase()}`}>{execution.status}</span>
      <span className="history-code">{execution.statusCode ?? '—'}</span>
      <span className="history-time">{execution.responseTimeMs ?? '—'}{execution.responseTimeMs == null ? '' : ' ms'}</span>
      <span className="history-trigger">{execution.triggerType.toLowerCase()}</span>
      <span className="history-date">{new Date(execution.executedAt).toLocaleString()}</span>
    </button>
    {expanded && <div className="history-details">
      <div className="history-details-top"><span>Run {execution.executionId}</span><button className="text-button compact danger-text" onClick={() => onDelete(execution)}>Remove</button></div>
      {detailLoading && <div className="history-detail-loading"><span className="spinner spinner-dark" /> Loading response details…</div>}
      {detailError && <div className="history-error"><Icon name="alert" size={15} />{detailError}</div>}
      {(detail || execution).error && <div className="history-error"><Icon name="alert" size={15} />{(detail || execution).error}</div>}
      {assertionResults.length > 0 && <div className="history-assertions">{assertionResults.map((assertion, index) => <span className={assertion.passed ? 'assertion-pass' : 'assertion-fail'} key={`${assertion.type}-${index}`}>{assertion.passed ? '✓' : '×'} {assertion.type.replaceAll('_', ' ').toLowerCase()}</span>)}</div>}
      {(detail || execution).responseHeaders && <><div className="history-detail-label">RESPONSE HEADERS</div><pre className="history-response-body">{JSON.stringify(JSON.parse((detail || execution).responseHeaders), null, 2)}</pre></>}
      {(detail || execution).responseBody != null && <><div className="history-detail-label">RESPONSE BODY</div><pre className="history-response-body">{(detail || execution).responseBody || '(empty response body)'}</pre></>}
    </div>}
  </article>;
}

function SchedulesPage({ schedules, requests, loading, onCreate, onUpdate, onDelete }) {
  const [requestId, setRequestId] = useState('');
  const [intervalMinutes, setIntervalMinutes] = useState(60);
  const create = async (event) => {
    event.preventDefault();
    if (!requestId) return;
    await onCreate({ requestId: Number(requestId), intervalMinutes: Number(intervalMinutes), enabled: true });
    setRequestId('');
  };
  return <section className="page-content schedules-page">
    <div className="page-title-row"><div><div className="eyebrow">AUTOMATION</div><h1>Scheduled tests</h1><p className="page-subtitle">Run a saved request repeatedly and review each result in history.</p></div></div>
    <form className="surface schedule-create" onSubmit={create}>
      <div className="surface-heading"><div><h2>Create a schedule</h2><p>Minimum interval is five minutes. Schedules run while the backend is online.</p></div></div>
      {requests.length === 0 ? <div className="schedule-no-requests">Save a request before scheduling it.</div> : <div className="schedule-create-fields"><label className="form-field"><span>Saved request</span><select required value={requestId} onChange={(event) => setRequestId(event.target.value)}><option value="">Choose a request…</option>{requests.map((request) => <option key={request.id} value={request.id}>{request.method} · {request.name}</option>)}</select></label><label className="form-field"><span>Interval (minutes)</span><input type="number" min="5" max="10080" required value={intervalMinutes} onChange={(event) => setIntervalMinutes(event.target.value)} /></label><button className="button button-primary" disabled={!requestId}><Icon name="plus" size={15} /> Schedule test</button></div>}
    </form>
    <div className="surface schedules-surface">
      <div className="surface-heading"><div><h2>Your schedules</h2><p>Each completed or failed run is saved in execution history.</p></div></div>
      {loading ? <div className="collection-empty">Loading schedules…</div> : schedules.length === 0 ? <div className="collection-empty compact-empty">No scheduled tests yet.</div> : <div className="schedule-list">{schedules.map((schedule) => <article className="schedule-row" key={schedule.id}>
        <span className={`schedule-state ${schedule.enabled ? 'enabled' : 'paused'}`}><span className="status-dot" />{schedule.enabled ? 'Active' : 'Paused'}</span>
        <span className="schedule-request"><strong>{schedule.requestName}</strong><small>{schedule.method} · {schedule.url}</small></span>
        <span className="schedule-interval">Every {schedule.intervalMinutes} min</span>
        <span className="schedule-next">{schedule.enabled ? `Next ${new Date(schedule.nextRunAt).toLocaleString()}` : 'No runs while paused'}</span>
        <span className="schedule-actions"><button className="button button-secondary" onClick={() => onUpdate(schedule, { intervalMinutes: schedule.intervalMinutes, enabled: !schedule.enabled })}>{schedule.enabled ? 'Pause' : 'Resume'}</button><button className="icon-button row-remove" aria-label={`Delete schedule for ${schedule.requestName}`} onClick={() => onDelete(schedule)}><Icon name="trash" size={15} /></button></span>
      </article>)}</div>}
    </div>
  </section>;
}

function CollectionsPage({ collections, requests, loading, busy, results, activeId,
  onCreate, onDelete, onAdd, onRemove, onReorder, onExecute, onSelect }) {
  const [name, setName] = useState('');
  const [description, setDescription] = useState('');
  const [requestId, setRequestId] = useState('');
  const active = collections.find((item) => item.id === activeId);
  const create = async (event) => {
    event.preventDefault();
    if (!name.trim()) return;
    await onCreate({ name: name.trim(), description: description.trim() || null });
    setName(''); setDescription('');
  };
  const add = async () => {
    if (!requestId || !active) return;
    await onAdd(active.id, Number(requestId));
    setRequestId('');
  };
  const executionByRequest = new Map((results?.results || []).map((item) => [item.requestId, item]));
  return <section className="page-content collections-page">
    <div className="page-title-row"><div><div className="eyebrow">TEST SUITES</div><h1>Collections</h1><p className="page-subtitle">Group saved requests and run them in order with their assertions.</p></div></div>
    <form className="surface collection-create" onSubmit={create}>
      <div><div className="surface-heading"><div><h2>New collection</h2><p>Collections are private to your account.</p></div></div>
        <div className="collection-create-fields"><label className="form-field"><span>Name</span><input required maxLength={120} value={name} onChange={(event) => setName(event.target.value)} placeholder="e.g. User API smoke tests" /></label><label className="form-field"><span>Description</span><input maxLength={1000} value={description} onChange={(event) => setDescription(event.target.value)} placeholder="What does this suite cover?" /></label><button className="button button-primary" disabled={busy === 'create'}>{busy === 'create' ? <span className="spinner" /> : <Icon name="plus" size={16} />} Create collection</button></div>
      </div>
    </form>
    {loading ? <div className="surface collection-empty">Loading your collections…</div> : collections.length === 0 ? <div className="surface collection-empty"><div className="empty-state-icon"><Icon name="layers" size={22} /></div><strong>No collections yet</strong><p>Create a collection, add saved requests, then run the suite to see assertion results.</p></div> : <div className="collection-layout">
      <div className="collection-list">{collections.map((collection) => <article className={`surface collection-card ${collection.id === activeId ? 'selected' : ''}`} key={collection.id}>
        <button className="collection-card-main" onClick={() => onSelect(collection.id)}><span className="collection-card-icon"><Icon name="layers" size={17} /></span><span className="collection-card-copy"><strong>{collection.name}</strong><small>{collection.description || 'No description'}</small></span><span className="collection-card-count">{collection.requests.length}</span></button>
        <div className="collection-card-foot"><span>Updated {formatDate(collection.updatedAt)}</span><button className="text-button compact danger-text" onClick={() => onDelete(collection)}>Delete</button></div>
      </article>)}</div>
      {active && <section className="surface collection-detail"><div className="collection-detail-head"><div><div className="eyebrow">COLLECTION</div><h2>{active.name}</h2><p>{active.description || 'Run saved requests in their listed order.'}</p></div><button className="button button-primary" disabled={!active.requests.length || busy === `run-${active.id}`} onClick={() => onExecute(active)}>{busy === `run-${active.id}` ? <><span className="spinner" /> Running</> : <><Icon name="play" size={15} /> Run collection</>}</button></div>
        {requests.length > active.requests.length && <div className="collection-add-row"><select aria-label="Saved request to add" value={requestId} onChange={(event) => setRequestId(event.target.value)}><option value="">Choose a saved request…</option>{requests.filter((request) => !active.requests.some((item) => item.id === request.id)).map((request) => <option key={request.id} value={request.id}>{request.method} · {request.name}</option>)}</select><button className="button button-secondary" disabled={!requestId} onClick={add}><Icon name="plus" size={15} /> Add request</button></div>}
        {active.requests.length === 0 ? <div className="collection-empty compact-empty">Add saved requests to build this suite.</div> : <div className="collection-request-list">{active.requests.map((request, index) => {
          const result = executionByRequest.get(request.id);
          return <div className="collection-request-row" key={request.id}><span className="collection-order">{index + 1}</span><span className={methodClass(request.method)}>{request.method}</span><span className="collection-request-copy"><strong>{request.name}</strong><small>{request.url}</small></span>{result && <span className={`collection-result-pill ${result.passed ? 'passed' : 'failed'}`}>{result.passed ? 'PASS' : 'FAIL'}</span>}<span className="collection-row-actions"><span className="collection-move-controls"><button className="icon-button" aria-label={`Move ${request.name} up`} disabled={index === 0} onClick={() => onReorder(active, index, -1)}><Icon name="up" size={14} /></button><button className="icon-button" aria-label={`Move ${request.name} down`} disabled={index === active.requests.length - 1} onClick={() => onReorder(active, index, 1)}><Icon name="down" size={14} /></button></span><button className="icon-button row-remove" aria-label={`Remove ${request.name} from collection`} onClick={() => onRemove(active.id, request.id)}><Icon name="close" size={15} /></button></span>{result?.error && <p className="collection-run-error">{result.error}</p>}{result?.execution?.assertions?.length > 0 && <div className="collection-assertion-summary">{result.execution.assertions.map((assertion, assertionIndex) => <span className={assertion.passed ? 'assertion-pass' : 'assertion-fail'} key={`${assertion.type}-${assertionIndex}`}>{assertion.passed ? '✓' : '×'} {assertion.type.replaceAll('_', ' ').toLowerCase()}</span>)}</div>}</div>;
        })}</div>}
      </section>}
    </div>}
  </section>;
}

function BuilderPage({ builder, updateBuilder, activeTab, setActiveTab, params, setParams, applyParams,
  authType, setAuthType, bearerToken, setBearerToken, basicUsername, setBasicUsername, basicPassword, setBasicPassword,
  execution, responseTab, setResponseTab, prettyResponse, setPrettyResponse, assertions, onAssertionsChange,
  busy, onSave, onSend, onNew, onDelete }) {
  const responseHeaders = execution?.headers ? JSON.stringify(execution.headers, null, 2) : '{}';
  const responseBody = execution ? formatResponseBody(execution.body, prettyResponse) : '';
  const isJson = useMemo(() => { try { JSON.parse(execution?.body || ''); return true; } catch { return false; } }, [execution?.body]);
  const statusKind = execution ? (execution.statusCode >= 200 && execution.statusCode < 300 ? 'ok' : execution.statusCode < 400 ? 'redirect' : 'failed') : '';

  return (
    <section className="builder-page">
      <div className="builder-page-head"><div className="builder-heading"><div className="eyebrow">REQUEST WORKSPACE</div><div className="builder-name-row"><input className="request-name-input" value={builder.name} onChange={(event) => updateBuilder('name', event.target.value)} placeholder="Name this request" aria-label="Request name" /><span className="draft-label">{builder.id ? 'SAVED' : 'DRAFT'}</span></div></div><div className="builder-head-actions"><button className="button button-secondary" onClick={onNew}><Icon name="plus" size={16} /> New</button>{builder.id && <button className="icon-button builder-delete" aria-label="Delete current request" onClick={() => onDelete(builder)}><Icon name="trash" size={17} /></button>}</div></div>

      <div className="builder-workspace">
        <div className="request-panel surface">
          <div className="url-composer">
            <label className="method-select-wrap"><span className="sr-only">HTTP method</span><select value={builder.method} onChange={(event) => updateBuilder('method', event.target.value)}>{METHODS.map((method) => <option key={method}>{method}</option>)}</select><span className={methodClass(builder.method)}>{builder.method}</span><span className="select-arrow">⌄</span></label>
            <input className="url-input" value={builder.url} onChange={(event) => updateBuilder('url', event.target.value)} placeholder="https://api.example.com/resource" aria-label="Request URL" onKeyDown={(event) => { if (event.key === 'Enter') onSend(); }} />
            <button className="button button-send" onClick={onSend} disabled={busy === 'send'}>{busy === 'send' ? <span className="spinner" /> : <Icon name="play" size={15} />}{busy === 'send' ? 'Sending' : 'Send'}</button>
          </div>

          <div className="request-tabs" role="tablist" aria-label="Request configuration">
            {[['params', 'Params'], ['headers', 'Headers'], ['authorization', 'Authorization'], ['body', 'Body'], ['tests', 'Tests']].map(([key, label]) => <button key={key} role="tab" aria-selected={activeTab === key} className={`request-tab ${activeTab === key ? 'active' : ''}`} onClick={() => { setActiveTab(key); if (key === 'params') { try { setParams(Array.from(new URL(builder.url).searchParams.entries()).map(([paramKey, value]) => ({ key: paramKey, value }))); } catch { setParams([]); } } }}>{label}{key === 'headers' && <span className="tab-count">{countHeaders(builder.headers)}</span>}{key === 'tests' && assertions.length > 0 && <span className="tab-count">{assertions.length}</span>}</button>)}
          </div>

          <div className="request-editor">
            {activeTab === 'params' && <ParamsEditor params={params} setParams={setParams} onApply={applyParams} />}
            {activeTab === 'headers' && <HeadersEditor value={builder.headers} onChange={(value) => updateBuilder('headers', value)} />}
            {activeTab === 'authorization' && <AuthorizationEditor authType={authType} setAuthType={setAuthType} bearerToken={bearerToken} setBearerToken={setBearerToken} basicUsername={basicUsername} setBasicUsername={setBasicUsername} basicPassword={basicPassword} setBasicPassword={setBasicPassword} />}
            {activeTab === 'body' && <BodyEditor value={builder.body} onChange={(value) => updateBuilder('body', value)} />}
            {activeTab === 'tests' && <AssertionsEditor assertions={assertions} onChange={onAssertionsChange} />}
          </div>

          <div className="request-footer"><div className="request-footer-note"><span className="footer-dot" />{builder.id ? `Saved request · #${builder.id}` : 'Unsaved request'}</div><button className="button button-save" onClick={onSave} disabled={busy === 'save'}>{busy === 'save' ? <span className="spinner spinner-dark" /> : <Icon name="save" size={16} />}{busy === 'save' ? 'Saving' : builder.id ? 'Save changes' : 'Save request'}</button></div>
        </div>

        <div className="response-panel surface">
          <div className="response-header"><div className="response-title-wrap"><div className="response-icon"><Icon name="code" size={17} /></div><div><h2>Response</h2><p>{execution ? 'Request completed' : 'Response data will appear here'}</p></div></div>{execution && <div className="response-metrics"><span className={`status-badge ${statusKind}`}><span className="status-dot" />{execution.statusCode}</span><span className="response-time"><Icon name="clock" size={14} />{execution.responseTimeMs} ms</span></div>}</div>
          <div className="response-tabs"><div className="response-tab-group" role="tablist"><button className={responseTab === 'body' ? 'active' : ''} onClick={() => setResponseTab('body')}>Body</button><button className={responseTab === 'headers' ? 'active' : ''} onClick={() => setResponseTab('headers')}>Headers{execution && <span className="tab-count">{Object.keys(execution.headers || {}).length}</span>}</button><button className={responseTab === 'tests' ? 'active' : ''} onClick={() => setResponseTab('tests')}>Tests{execution?.assertions?.length > 0 && <span className="tab-count">{execution.assertions.filter((item) => item.passed).length}/{execution.assertions.length}</span>}</button></div>{execution && responseTab === 'body' && <div className="response-tools">{execution.bodyTruncated && <span className="truncated-label" title="The configured response size limit was reached">Truncated</span>}{isJson && <button className="text-button compact" onClick={() => setPrettyResponse((value) => !value)}>{prettyResponse ? 'Pretty' : 'Raw'}</button>}<button className="icon-button copy-button" title="Copy response" aria-label="Copy response" onClick={() => navigator.clipboard?.writeText(execution.body || '').catch(() => {})}><Icon name="copy" size={15} /></button></div>}</div>
          <div className="response-content">
            {!execution && busy !== 'send' && <div className="response-empty"><div className="response-empty-art"><div className="response-empty-window"><span /><span /><span /><i>{'{ }'}</i></div><div className="response-empty-orbit orbit-one" /><div className="response-empty-orbit orbit-two" /></div><strong>Ready when you are</strong><p>Configure your request and press <kbd>Send</kbd> to inspect the response.</p></div>}
            {busy === 'send' && <div className="response-loading"><span className="loader-ring" /><strong>Waiting for response</strong><span>Connecting to the API endpoint…</span></div>}
            {execution && responseTab === 'body' && <div className="response-body"><div className="code-gutter">{responseBody.split('\n').map((_, index) => <span key={index}>{index + 1}</span>)}</div><pre>{responseBody || <span className="muted-code">(empty response body)</span>}</pre></div>}
            {execution && responseTab === 'headers' && <pre className="response-header-json">{responseHeaders}</pre>}
            {execution && responseTab === 'tests' && <div className="assertion-results"><div className={`assertion-overall ${execution.assertionsPassed ? 'passed' : 'failed'}`}><Icon name={execution.assertionsPassed ? 'check' : 'alert'} size={16} />{execution.assertions?.length ? `${execution.assertions.filter((item) => item.passed).length} of ${execution.assertions.length} assertions passed` : 'No assertions configured'}</div>{execution.assertions?.map((assertion, index) => <div className="assertion-result-row" key={`${assertion.assertionId || index}-${index}`}><span className={assertion.passed ? 'assertion-pass' : 'assertion-fail'}>{assertion.passed ? 'PASS' : 'FAIL'}</span><span><strong>{assertion.type.replaceAll('_', ' ')}</strong><small>{assertion.message}</small></span></div>)}</div>}
          </div>
          {execution?.bodyTruncated && <div className="response-notice"><Icon name="alert" size={15} /> Response body was limited by the backend size setting.</div>}
        </div>
      </div>
    </section>
  );
}

function AssertionsEditor({ assertions, onChange }) {
  const add = () => onChange([...assertions, { type: 'STATUS_CODE_EQUALS', path: '', expectedValue: '200' }]);
  const update = (index, field, value) => onChange(assertions.map((assertion, row) => row === index ? { ...assertion, [field]: value } : assertion));
  const remove = (index) => onChange(assertions.filter((_, row) => row !== index));
  return <div className="editor-section assertions-editor"><div className="editor-help-row"><span>Assertions run after each response and with collection runs.</span><button className="text-button compact" onClick={add}><Icon name="plus" size={14} /> Add assertion</button></div>{assertions.length === 0 ? <div className="assertions-empty"><Icon name="flask" size={20} /><strong>No assertions yet</strong><span>Check response status, latency, body text, or a JSONPath value.</span></div> : <div className="assertion-config-list">{assertions.map((assertion, index) => <div className="assertion-config-row" key={index}><select aria-label="Assertion type" value={assertion.type} onChange={(event) => update(index, 'type', event.target.value)}><option value="STATUS_CODE_EQUALS">Status code equals</option><option value="RESPONSE_TIME_LESS_THAN_MS">Response time under (ms)</option><option value="BODY_CONTAINS">Body contains</option><option value="JSON_PATH_EQUALS">JSONPath equals</option></select>{assertion.type === 'JSON_PATH_EQUALS' && <input aria-label="JSONPath expression" value={assertion.path || ''} onChange={(event) => update(index, 'path', event.target.value)} placeholder="$.data.id" />}{assertion.type === 'BODY_CONTAINS' && <input aria-label="Text expected in response body" value={assertion.expectedValue} onChange={(event) => update(index, 'expectedValue', event.target.value)} placeholder="Text that should appear" />}{assertion.type !== 'BODY_CONTAINS' && <input aria-label="Expected value" value={assertion.expectedValue} onChange={(event) => update(index, 'expectedValue', event.target.value)} placeholder={assertion.type === 'JSON_PATH_EQUALS' ? 'Expected JSON value' : assertion.type === 'RESPONSE_TIME_LESS_THAN_MS' ? '1000' : '200'} />}{assertion.type === 'BODY_CONTAINS' && <span className="assertion-input-hint">contains</span>}<button className="icon-button row-remove" aria-label="Remove assertion" onClick={() => remove(index)}><Icon name="close" size={15} /></button></div>)}</div>}</div>;
}

function ParamsEditor({ params, setParams, onApply }) {
  const addParam = () => setParams((current) => [...current, { key: '', value: '' }]);
  const changeParam = (index, field, value) => setParams((current) => current.map((param, row) => row === index ? { ...param, [field]: value } : param));
  return <div className="editor-section"><div className="editor-help-row"><span>Query parameters are applied to the request URL.</span><button className="text-button compact" onClick={onApply}>Apply to URL <Icon name="chevron" size={13} /></button></div><div className="key-value-head"><span>KEY</span><span>VALUE</span><span /></div>{params.map((param, index) => <div className="key-value-row" key={index}><input value={param.key} onChange={(event) => changeParam(index, 'key', event.target.value)} placeholder="parameter" aria-label="Parameter name" /><input value={param.value} onChange={(event) => changeParam(index, 'value', event.target.value)} placeholder="value" aria-label="Parameter value" /><button className="icon-button row-remove" onClick={() => setParams((current) => current.filter((_, row) => row !== index))} aria-label="Remove parameter"><Icon name="close" size={15} /></button></div>)}<button className="add-row-button" onClick={addParam}><Icon name="plus" size={15} /> Add parameter</button></div>;
}

function HeadersEditor({ value, onChange }) {
  return <div className="editor-section code-editor-section"><div className="editor-help-row"><span>Define request headers as a JSON object.</span><span className="editor-hint">Header values are saved with this request.</span></div><div className="code-input-wrap"><div className="code-gutter input-gutter">{value.split('\n').map((_, index) => <span key={index}>{index + 1}</span>)}</div><textarea className="code-input" spellCheck="false" value={value} onChange={(event) => onChange(event.target.value)} aria-label="Request headers JSON" /></div><div className="security-note"><Icon name="lock" size={14} /> Use Authorization for one-run credentials; those values are not saved.</div></div>;
}

function AuthorizationEditor({ authType, setAuthType, bearerToken, setBearerToken, basicUsername, setBasicUsername, basicPassword, setBasicPassword }) {
  return <div className="editor-section auth-editor"><div className="auth-intro"><div className="auth-icon"><Icon name="lock" size={18} /></div><div><strong>Authorization</strong><p>Credentials are sent for this run only and are not added to saved headers.</p></div></div><label className="field-label" htmlFor="auth-type">AUTH TYPE</label><select id="auth-type" className="auth-select" value={authType} onChange={(event) => setAuthType(event.target.value)}><option value="none">No Auth</option><option value="bearer">Bearer Token</option><option value="basic">Basic Auth</option></select>{authType === 'bearer' && <label className="form-field"><span>Token</span><input type="password" autoComplete="off" value={bearerToken} onChange={(event) => setBearerToken(event.target.value)} placeholder="Paste token for this run" /></label>}{authType === 'basic' && <><label className="form-field"><span>Username</span><input autoComplete="off" value={basicUsername} onChange={(event) => setBasicUsername(event.target.value)} placeholder="Username" /></label><label className="form-field"><span>Password</span><input type="password" autoComplete="new-password" value={basicPassword} onChange={(event) => setBasicPassword(event.target.value)} placeholder="Password" /></label></>}{authType === 'none' && <div className="auth-disabled-note">Choose an authorization type to add credentials to a single execution.</div>}</div>;
}

function BodyEditor({ value, onChange }) {
  return <div className="editor-section code-editor-section"><div className="editor-help-row"><span>Request payload</span><span className="editor-hint">Raw · UTF-8</span></div><div className="code-input-wrap body-code-wrap"><div className="code-gutter input-gutter">{value.split('\n').map((_, index) => <span key={index}>{index + 1}</span>)}</div><textarea className="code-input" spellCheck="false" value={value} onChange={(event) => onChange(event.target.value)} aria-label="Request body" placeholder={'{\n  "key": "value"\n}'} /></div></div>;
}

function RequestRow({ request, onClick }) {
  return <button className="recent-row" onClick={onClick}><span className="request-file-icon"><Icon name="code" size={16} /></span><span className="recent-request-name"><strong>{request.name}</strong><small>{request.url}</small></span><span className={methodClass(request.method)}>{request.method}</span><span className="recent-date">{formatDate(request.updatedAt)}</span><Icon name="chevron" size={15} /></button>;
}

function EmptyState({ icon, title, text, action }) {
  return <div className="empty-state"><div className="empty-state-icon"><Icon name={icon} size={22} /></div><strong>{title}</strong><p>{text}</p>{action}</div>;
}

function InlineError({ message, onRetry }) {
  return <div className="inline-error"><Icon name="alert" size={17} /><span>{message}</span><button className="text-button" onClick={onRetry}>Retry</button></div>;
}

function countHeaders(text) {
  try { const parsed = JSON.parse(text || '{}'); return Object.keys(parsed).length; } catch { return '!'; }
}

function formatDate(value) {
  if (!value) return '—';
  const date = new Date(value);
  if (Number.isNaN(date.getTime())) return '—';
  return new Intl.DateTimeFormat(undefined, { month: 'short', day: 'numeric' }).format(date);
}

export default App;
