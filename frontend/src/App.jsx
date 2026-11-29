import React, { useEffect, useMemo, useState } from 'react';

const API = '/api';

const PAGE_META = {
  dashboard: { title: 'TN Police — CyberPatrol Command Dashboard', subtitle: 'CCTNS / NCRP cybercrime intelligence, risk triage, and officer verification' },
  ingest: { title: 'NCRP Complaint Ingestion', subtitle: 'Upload .xlsx or .csv exports to extract URLs, phones, UPI IDs, and domains' },
  indicators: { title: 'Extracted Cyber Indicators', subtitle: 'Inspect extracted indicators and launch automated website investigation' },
  profile: { title: 'Website Investigation & Officer Verification', subtitle: 'WHOIS/DNS telemetry, Playwright evidence, 16 payment red flags, and Section 79(3)(b) notices' },
  alerts: { title: 'Domain Change Monitoring', subtitle: 'Daily 2:00 AM automated rechecks for IP, DNS, SSL, blacklist, and content changes' }
};

/* Crisp Government/Police Portal SVG Icons */
const Icons = {
  Shield: ({ size = 18 }) => (
    <svg width={size} height={size} viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round">
      <path d="M12 22s8-4 8-10V5l-8-3-8 3v7c0 6 8 10 8 10z" />
    </svg>
  ),
  Dashboard: ({ size = 18 }) => (
    <svg width={size} height={size} viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round">
      <rect x="3" y="3" width="7" height="9" rx="1" />
      <rect x="14" y="3" width="7" height="5" rx="1" />
      <rect x="14" y="12" width="7" height="9" rx="1" />
      <rect x="3" y="16" width="7" height="5" rx="1" />
    </svg>
  ),
  UploadDoc: ({ size = 18 }) => (
    <svg width={size} height={size} viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round">
      <path d="M14 2H6a2 2 0 0 0-2 2v16a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V8z" />
      <polyline points="14 2 14 8 20 8" />
      <path d="M12 18v-6" />
      <path d="m9 15 3-3 3 3" />
    </svg>
  ),
  SearchDoc: ({ size = 18 }) => (
    <svg width={size} height={size} viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round">
      <circle cx="11" cy="11" r="8" />
      <path d="m21 21-4.3-4.3" />
    </svg>
  ),
  Globe: ({ size = 18 }) => (
    <svg width={size} height={size} viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round">
      <circle cx="12" cy="12" r="10" />
      <line x1="2" y1="12" x2="22" y2="12" />
      <path d="M12 2a15.3 15.3 0 0 1 4 10 15.3 15.3 0 0 1-4 10 15.3 15.3 0 0 1-4-10 15.3 15.3 0 0 1 4-10z" />
    </svg>
  ),
  Bell: ({ size = 18 }) => (
    <svg width={size} height={size} viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round">
      <path d="M18 8A6 6 0 0 0 6 8c0 7-3 9-3 9h18s-3-2-3-9" />
      <path d="M13.73 21a2 2 0 0 1-3.46 0" />
    </svg>
  ),
  FileText: ({ size = 16 }) => (
    <svg width={size} height={size} viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round">
      <path d="M14 2H6a2 2 0 0 0-2 2v16a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V8z" />
      <polyline points="14 2 14 8 20 8" />
      <line x1="16" y1="13" x2="8" y2="13" />
      <line x1="16" y1="17" x2="8" y2="17" />
    </svg>
  ),
  Download: ({ size = 15 }) => (
    <svg width={size} height={size} viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round">
      <path d="M21 15v4a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2v-4" />
      <polyline points="7 10 12 15 17 10" />
      <line x1="12" y1="15" x2="12" y2="3" />
    </svg>
  ),
  CheckShield: ({ size = 18 }) => (
    <svg width={size} height={size} viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round">
      <path d="M12 22s8-4 8-10V5l-8-3-8 3v7c0 6 8 10 8 10z" />
      <path d="m9 12 2 2 4-4" />
    </svg>
  ),
  Refresh: ({ size = 15 }) => (
    <svg width={size} height={size} viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round">
      <polyline points="23 4 23 10 17 10" />
      <polyline points="1 20 1 14 7 14" />
      <path d="M3.51 9a9 9 0 0 1 14.85-3.36L23 10M1 14l4.64 4.36A9 9 0 0 0 20.49 15" />
    </svg>
  )
};

export default function App() {
  const [tab, setTab] = useState('dashboard');
  const [stats, setStats] = useState(null);
  const [complaints, setComplaints] = useState([]);
  const [selectedComplaintId, setSelectedComplaintId] = useState(null);
  const [indicators, setIndicators] = useState([]);
  const [profiles, setProfiles] = useState([]);
  const [activeProfile, setActiveProfile] = useState(null);
  const [alerts, setAlerts] = useState([]);

  const [toast, setToast] = useState(null);
  const [busy, setBusy] = useState(false);
  const [analyzingId, setAnalyzingId] = useState(null);
  const [installPrompt, setInstallPrompt] = useState(null);

  const [profileSearch, setProfileSearch] = useState('');
  const [riskFilter, setRiskFilter] = useState('ALL');
  const [indicatorFilter, setIndicatorFilter] = useState('ALL');
  const [onlyUnacked, setOnlyUnacked] = useState(false);

  const [verifyForm, setVerifyForm] = useState({
    verificationStatus: 'ACCEPTED',
    officerClassification: '',
    officerRemarks: '',
    evidenceReference: '',
    verifiedBy: 'Inspector Cyber Cell'
  });

  useEffect(() => {
    refreshAll();
    const handler = (e) => {
      e.preventDefault();
      setInstallPrompt(e);
    };
    window.addEventListener('beforeinstallprompt', handler);
    return () => window.removeEventListener('beforeinstallprompt', handler);
  }, []);

  async function handleInstallApp() {
    if (!installPrompt) return;
    installPrompt.prompt();
    await installPrompt.userChoice;
    setInstallPrompt(null);
  }

  function showToast(message, isError = false) {
    setToast({ message, isError });
  }

  async function refreshAll() {
    await Promise.all([loadStats(), loadComplaints(), loadIndicators(), loadProfiles(), loadAlerts()]);
  }

  async function loadIndicators() {
    try {
      const r = await fetch(`${API}/indicators`);
      if (r.ok) setIndicators(await r.json());
    } catch { /* ignore */ }
  }

  async function loadStats() {
    try {
      const r = await fetch(`${API}/dashboard/stats`);
      if (r.ok) setStats(await r.json());
    } catch { /* backend offline */ }
  }

  async function loadComplaints() {
    try {
      const r = await fetch(`${API}/ingest/complaints`);
      if (r.ok) setComplaints(await r.json());
    } catch { /* ignore */ }
  }

  async function loadProfiles() {
    try {
      const r = await fetch(`${API}/website/profiles`);
      if (r.ok) setProfiles(await r.json());
    } catch { /* ignore */ }
  }

  async function loadAlerts() {
    try {
      const r = await fetch(`${API}/monitor/alerts`);
      if (r.ok) setAlerts(await r.json());
    } catch { /* ignore */ }
  }

  async function handleUpload(e) {
    const file = e.target.files?.[0];
    if (!file) return;
    const formData = new FormData();
    formData.append('file', file);
    setBusy(true);
    showToast(`Ingesting ${file.name} and running indicator extraction...`);
    try {
      const r = await fetch(`${API}/ingest/upload`, { method: 'POST', body: formData });
      const text = await r.text();
      let data = {};
      try {
        data = text ? JSON.parse(text) : {};
      } catch {
        data = {};
      }
      if (r.ok) {
        showToast(`Successfully ingested ${data.ingestedCount ?? 0} complaints from ${file.name}.`);
        await refreshAll();
      } else {
        showToast(data.message || data.error || `Upload failed (HTTP ${r.status}).`, true);
      }
    } catch {
      showToast('Unable to reach backend API during upload.', true);
    } finally {
      setBusy(false);
      e.target.value = '';
    }
  }

  async function viewIndicators(complaintId) {
    setSelectedComplaintId(complaintId);
    const r = await fetch(`${API}/indicators/${complaintId}`);
    if (r.ok) setIndicators(await r.json());
    setTab('indicators');
  }

  async function analyzeIndicator(indicatorId) {
    setAnalyzingId(indicatorId);
    showToast('Running WHOIS/DNS, Playwright capture, Blacklist, Payment & Gemini AI pipeline...');
    try {
      const r = await fetch(`${API}/website/analyze/${indicatorId}`, { method: 'POST' });
      const text = await r.text();
      let data = {};
      try {
        data = text ? JSON.parse(text) : {};
      } catch {
        data = {};
      }
      if (r.ok) {
        setActiveProfile(data);
        setVerifyForm((prev) => ({
          ...prev,
          officerClassification: data.profile?.aiClassification || ''
        }));
        showToast('Website intelligence analysis completed.');
        await Promise.all([loadProfiles(), loadStats()]);
        setTab('profile');
      } else {
        showToast(data.message || data.error || `Website analysis failed (HTTP ${r.status}).`, true);
      }
    } catch {
      showToast('Backend API error during analysis.', true);
    } finally {
      setAnalyzingId(null);
    }
  }

  async function openProfile(profileId) {
    const r = await fetch(`${API}/website/profile/${profileId}`);
    if (r.ok) {
      const data = await r.json();
      setActiveProfile(data);
      setVerifyForm((prev) => ({
        ...prev,
        verificationStatus: data.profile?.verificationStatus && data.profile.verificationStatus !== 'PENDING_REVIEW'
          ? data.profile.verificationStatus
          : 'ACCEPTED',
        officerClassification: data.profile?.officerClassification || data.profile?.aiClassification || '',
        officerRemarks: data.profile?.officerRemarks || '',
        evidenceReference: data.profile?.evidenceReference || '',
        verifiedBy: data.profile?.verifiedBy || prev.verifiedBy
      }));
      setTab('profile');
    }
  }

  async function submitVerification(e) {
    e.preventDefault();
    if (!activeProfile?.profile?.id) return;
    setBusy(true);
    try {
      const r = await fetch(`${API}/verify/${activeProfile.profile.id}`, {
        method: 'PUT',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify(verifyForm)
      });
      if (r.ok) {
        showToast('Officer verification decision recorded.');
        await Promise.all([openProfile(activeProfile.profile.id), loadProfiles(), loadStats()]);
      } else {
        showToast('Failed to save verification.', true);
      }
    } finally {
      setBusy(false);
    }
  }

  async function ackAlert(id) {
    await fetch(`${API}/monitor/alerts/${id}/ack`, { method: 'PUT' });
    await Promise.all([loadAlerts(), loadStats()]);
  }

  async function runMonitorNow() {
    setBusy(true);
    showToast('Running scheduled domain & content recheck...');
    try {
      await fetch(`${API}/monitor/run`, { method: 'POST' });
      await Promise.all([loadAlerts(), loadStats()]);
      showToast('Monitoring recheck completed.');
    } finally {
      setBusy(false);
    }
  }

  const filteredProfiles = useMemo(() => {
    return profiles.filter((p) => {
      const matchesSearch = !profileSearch
        || (p.targetUrl || '').toLowerCase().includes(profileSearch.toLowerCase())
        || (p.domain || '').toLowerCase().includes(profileSearch.toLowerCase());
      const matchesRisk = riskFilter === 'ALL' || p.riskLevel === riskFilter;
      return matchesSearch && matchesRisk;
    });
  }, [profiles, profileSearch, riskFilter]);

  const filteredIndicators = useMemo(() => {
    return indicators.filter((i) => indicatorFilter === 'ALL' || i.indicatorType === indicatorFilter);
  }, [indicators, indicatorFilter]);

  const filteredAlerts = useMemo(() => {
    return onlyUnacked ? alerts.filter((a) => !a.acknowledged) : alerts;
  }, [alerts, onlyUnacked]);

  const unackedCount = alerts.filter((a) => !a.acknowledged).length;

  return (
    <>
      <div className="gov-tricolor-bar" />
      <div className="app-shell">
        <aside className="sidebar">
          <div className="sidebar-brand">
            <img
              src="/tn-police-logo.jpg"
              alt="Tamil Nadu Police"
              style={{
                width: 48,
                height: 48,
                borderRadius: '50%',
                objectFit: 'cover',
                background: '#ffffff',
                border: '2px solid #c59b27',
                flexShrink: 0
              }}
            />
            <div>
              <div className="brand-title">CyberPatrol AI</div>
              <div className="brand-sub">TN Police Cyber Wing</div>
            </div>
          </div>

          <nav className="sidebar-nav">
            <button className={`nav-item ${tab === 'dashboard' ? 'active' : ''}`} onClick={() => setTab('dashboard')}>
              <span className="nav-item-left"><Icons.Dashboard /> Dashboard</span>
            </button>
            <button className={`nav-item ${tab === 'ingest' ? 'active' : ''}`} onClick={() => setTab('ingest')}>
              <span className="nav-item-left"><Icons.UploadDoc /> NCRP Ingestion</span>
            </button>
            <button className={`nav-item ${tab === 'indicators' ? 'active' : ''}`} onClick={() => setTab('indicators')}>
              <span className="nav-item-left"><Icons.SearchDoc /> Indicators</span>
            </button>
            <button className={`nav-item ${tab === 'profile' ? 'active' : ''}`} onClick={() => setTab('profile')}>
              <span className="nav-item-left"><Icons.Globe /> Website Profiles</span>
            </button>
            <button className={`nav-item ${tab === 'alerts' ? 'active' : ''}`} onClick={() => setTab('alerts')}>
              <span className="nav-item-left"><Icons.Bell /> Monitoring Alerts</span>
              {unackedCount > 0 && <span className="nav-count">{unackedCount}</span>}
            </button>
          </nav>

          <div className="sidebar-footer">
            <div><strong>CCTNS / NCRP Integrated</strong></div>
            <div>IT Act Sec. 79(3)(b) Notice Ready</div>
            <div>SHA-256 Digital Evidence Custody</div>
          </div>
        </aside>

        <div className="content-area">
          <header className="topbar">
            <div style={{ display: 'flex', alignItems: 'center', gap: 12 }}>
              <img
                src="/tn-police-logo.jpg"
                alt="Tamil Nadu Police Emblem"
                style={{ width: 38, height: 38, borderRadius: '50%', objectFit: 'cover', border: '1px solid #dce2ec' }}
              />
              <div>
                <h1 className="page-title">{PAGE_META[tab].title}</h1>
                <p className="page-subtitle">{PAGE_META[tab].subtitle}</p>
              </div>
            </div>
            <div className="topbar-actions">
              <span className="helpline-pill">24/7 Cyber Helpline: 1930</span>
              {installPrompt && (
                <button className="btn btn-sm" onClick={handleInstallApp}>
                  Install App
                </button>
              )}
              <a className="btn btn-outline btn-sm" href={`${API}/report/export/csv`}>
                <Icons.Download /> Export CSV
              </a>
              <a className="btn btn-outline btn-sm" href={`${API}/report/export/xlsx`}>
                <Icons.Download /> Export XLSX
              </a>
              <button className="btn btn-sm" onClick={refreshAll} disabled={busy}>
                <Icons.Refresh /> Refresh
              </button>
            </div>
          </header>

          <main className="main-container">
            {toast && (
              <div className={`toast-banner ${toast.isError ? 'error' : ''}`}>
                <span>{toast.message}</span>
                <button
                  onClick={() => setToast(null)}
                  style={{ background: 'none', border: 'none', cursor: 'pointer', fontWeight: 700, color: 'inherit' }}
                >
                  ✕
                </button>
              </div>
            )}

            {tab === 'dashboard' && (
              <>
                {/* Citizen-Portal Style Service Tiles */}
                <div className="service-grid">
                  <button className="service-tile" onClick={() => setTab('ingest')}>
                    <div className="service-icon-circle"><Icons.UploadDoc size={22} /></div>
                    <div>
                      <div className="service-tile-title">Register / Ingest NCRP</div>
                      <div className="service-tile-desc">Upload XLSX / CSV complaints</div>
                    </div>
                  </button>
                  <button className="service-tile" onClick={() => setTab('indicators')}>
                    <div className="service-icon-circle"><Icons.SearchDoc size={22} /></div>
                    <div>
                      <div className="service-tile-title">Indicator Triage</div>
                      <div className="service-tile-desc">URLs, UPI IDs &amp; phone extraction</div>
                    </div>
                  </button>
                  <button className="service-tile" onClick={() => setTab('profile')}>
                    <div className="service-icon-circle"><Icons.CheckShield size={22} /></div>
                    <div>
                      <div className="service-tile-title">Officer Verification</div>
                      <div className="service-tile-desc">Review evidence &amp; 79(3)(b) notices</div>
                    </div>
                  </button>
                  <button className="service-tile" onClick={() => setTab('alerts')}>
                    <div className="service-icon-circle"><Icons.Bell size={22} /></div>
                    <div>
                      <div className="service-tile-title">Domain Watchlist</div>
                      <div className="service-tile-desc">Daily IP, DNS &amp; SSL alerts</div>
                    </div>
                  </button>
                </div>

                <div className="kpi-grid">
                  <div className="kpi-card">
                    <div>
                      <div className="kpi-label">Complaints Ingested</div>
                      <div className="kpi-value">{stats?.totalComplaints ?? 0}</div>
                    </div>
                    <div className="kpi-icon"><Icons.FileText size={26} /></div>
                  </div>
                  <div className="kpi-card">
                    <div>
                      <div className="kpi-label">Indicators Extracted</div>
                      <div className="kpi-value">{stats?.totalIndicators ?? 0}</div>
                    </div>
                    <div className="kpi-icon"><Icons.SearchDoc size={26} /></div>
                  </div>
                  <div className="kpi-card success">
                    <div>
                      <div className="kpi-label">Websites Analyzed</div>
                      <div className="kpi-value">{stats?.totalWebsitesAnalyzed ?? 0}</div>
                    </div>
                    <div className="kpi-icon"><Icons.Globe size={26} /></div>
                  </div>
                  <div className="kpi-card warning">
                    <div>
                      <div className="kpi-label">Pending Officer Review</div>
                      <div className="kpi-value">{stats?.pendingVerification ?? 0}</div>
                    </div>
                    <div className="kpi-icon"><Icons.CheckShield size={26} /></div>
                  </div>
                  <div className="kpi-card danger">
                    <div>
                      <div className="kpi-label">Active Alerts</div>
                      <div className="kpi-value">{stats?.unacknowledgedAlerts ?? 0}</div>
                    </div>
                    <div className="kpi-icon"><Icons.Bell size={26} /></div>
                  </div>
                </div>

                {stats?.riskDistribution && (
                  <div className="card">
                    <div className="card-header">
                      <h3 className="card-title"><Icons.Shield /> Risk Severity Distribution</h3>
                    </div>
                    <div className="risk-bars">
                      {['CRITICAL', 'HIGH', 'MEDIUM', 'LOW'].map((lvl) => (
                        <div className="risk-bar-item" key={lvl}>
                          <span className={`badge badge-${lvl}`}>{lvl}</span>
                          <div className="kpi-value" style={{ fontSize: '1.45rem', marginTop: 8 }}>
                            {stats.riskDistribution[lvl] ?? 0}
                          </div>
                        </div>
                      ))}
                    </div>
                  </div>
                )}

                <div className="card">
                  <div className="card-header">
                    <h3 className="card-title"><Icons.Globe /> Analyzed Website Queue</h3>
                    <div className="filter-row">
                      <input
                        className="input filter-input"
                        placeholder="Search URL or domain..."
                        value={profileSearch}
                        onChange={(e) => setProfileSearch(e.target.value)}
                      />
                      <select
                        className="select filter-select"
                        value={riskFilter}
                        onChange={(e) => setRiskFilter(e.target.value)}
                      >
                        <option value="ALL">All Risk Levels</option>
                        <option value="CRITICAL">CRITICAL</option>
                        <option value="HIGH">HIGH</option>
                        <option value="MEDIUM">MEDIUM</option>
                        <option value="LOW">LOW</option>
                      </select>
                    </div>
                  </div>

                  <div className="table-wrap">
                    <table>
                      <thead>
                        <tr>
                          <th>ID</th>
                          <th>Target URL</th>
                          <th>Risk Score</th>
                          <th>Blacklist</th>
                          <th>AI Recommendation</th>
                          <th>Officer Status</th>
                          <th>Action</th>
                        </tr>
                      </thead>
                      <tbody>
                        {filteredProfiles.length === 0 ? (
                          <tr>
                            <td colSpan="7" style={{ textAlign: 'center', padding: 28, color: '#64748b' }}>
                              No analyzed websites match the current filter. Upload NCRP complaints to begin.
                            </td>
                          </tr>
                        ) : filteredProfiles.map((p) => (
                          <tr key={p.id}>
                            <td>#{p.id}</td>
                            <td className="mono" style={{ maxWidth: 280 }}>{p.targetUrl}</td>
                            <td>
                              <span className={`badge badge-${p.riskLevel || 'NEUTRAL'}`}>
                                {p.totalRiskScore ?? 0} · {p.riskLevel || 'N/A'}
                              </span>
                            </td>
                            <td><span className="badge badge-NEUTRAL">{p.blacklistStatus || 'NEW'}</span></td>
                            <td>{p.aiClassification || '—'}</td>
                            <td><span className="badge badge-INFO">{p.verificationStatus}</span></td>
                            <td>
                              <button className="btn btn-outline btn-sm" onClick={() => openProfile(p.id)}>
                                Inspect
                              </button>
                            </td>
                          </tr>
                        ))}
                      </tbody>
                    </table>
                  </div>
                </div>
              </>
            )}

            {tab === 'ingest' && (
              <>
                <div className="card">
                  <div className="card-header">
                    <h3 className="card-title"><Icons.UploadDoc /> Upload NCRP Complaint Export</h3>
                  </div>
                  <div className="dropzone">
                    <p style={{ margin: '0 0 8px', fontWeight: 700, color: '#002147' }}>
                      Select a `.xlsx` or `.csv` NCRP export file
                    </p>
                    <p style={{ margin: '0 0 16px', fontSize: '0.82rem', color: '#64748b' }}>
                      Automatically extracts URLs, domains, phone numbers, UPI IDs, emails, and social handles.
                    </p>
                    <input
                      type="file"
                      accept=".csv,.xlsx,.xls"
                      onChange={handleUpload}
                      disabled={busy}
                      style={{ maxWidth: 320 }}
                    />
                  </div>
                </div>

                <div className="card">
                  <div className="card-header">
                    <h3 className="card-title"><Icons.FileText /> Ingested Complaints ({complaints.length})</h3>
                  </div>
                  <div className="table-wrap">
                    <table>
                      <thead>
                        <tr>
                          <th>ID</th>
                          <th>Ack No</th>
                          <th>Category</th>
                          <th>District / PS</th>
                          <th>Suspect URL</th>
                          <th>Narrative Preview</th>
                          <th>Action</th>
                        </tr>
                      </thead>
                      <tbody>
                        {complaints.length === 0 ? (
                          <tr>
                            <td colSpan="7" style={{ textAlign: 'center', padding: 28, color: '#64748b' }}>
                              No complaints ingested yet.
                            </td>
                          </tr>
                        ) : complaints.map((c) => (
                          <tr key={c.id}>
                            <td>#{c.id}</td>
                            <td>{c.acknowledgementNo || '—'}</td>
                            <td>{c.category || '—'}</td>
                            <td>{[c.districtName, c.policeStation].filter(Boolean).join(' / ') || '—'}</td>
                            <td className="mono">{c.suspectUrl || '—'}</td>
                            <td style={{ maxWidth: 280 }}>{(c.crimeAdditionalInfo || '').slice(0, 90)}</td>
                            <td>
                              <button className="btn btn-sm" onClick={() => viewIndicators(c.id)}>
                                View Indicators
                              </button>
                            </td>
                          </tr>
                        ))}
                      </tbody>
                    </table>
                  </div>
                </div>
              </>
            )}

            {tab === 'indicators' && (
              <div className="card">
                <div className="card-header">
                  <h3 className="card-title">
                    <Icons.SearchDoc /> Extracted Cyber Indicators {selectedComplaintId ? `(Complaint #${selectedComplaintId})` : ''}
                  </h3>
                  <select
                    className="select filter-select"
                    value={indicatorFilter}
                    onChange={(e) => setIndicatorFilter(e.target.value)}
                  >
                    <option value="ALL">All Types</option>
                    <option value="URL">URL</option>
                    <option value="DOMAIN">DOMAIN</option>
                    <option value="PHONE">PHONE</option>
                    <option value="UPI_ID">UPI_ID</option>
                    <option value="EMAIL">EMAIL</option>
                    <option value="SOCIAL_HANDLE">SOCIAL_HANDLE</option>
                  </select>
                </div>
                <div className="table-wrap">
                  <table>
                    <thead>
                      <tr>
                        <th>ID</th>
                        <th>Type</th>
                        <th>Indicator Value</th>
                        <th>Normalized Domain</th>
                        <th>Source</th>
                        <th>Action</th>
                      </tr>
                    </thead>
                    <tbody>
                      {filteredIndicators.length === 0 ? (
                        <tr>
                          <td colSpan="6" style={{ textAlign: 'center', padding: 28, color: '#64748b' }}>
                            Select a complaint from NCRP Ingestion to inspect extracted indicators.
                          </td>
                        </tr>
                      ) : filteredIndicators.map((ind) => (
                        <tr key={ind.id}>
                          <td>#{ind.id}</td>
                          <td><span className="badge badge-INFO">{ind.indicatorType}</span></td>
                          <td className="mono">{ind.indicatorValue}</td>
                          <td className="mono">{ind.normalizedDomain || '—'}</td>
                          <td><span className="badge badge-NEUTRAL">{ind.extractionSource}</span></td>
                          <td>
                            {(ind.indicatorType === 'URL' || ind.indicatorType === 'DOMAIN') ? (
                              <button
                                className="btn btn-sm"
                                disabled={analyzingId !== null}
                                onClick={() => analyzeIndicator(ind.id)}
                              >
                                {analyzingId === ind.id ? 'Analyzing...' : 'Analyze Website'}
                              </button>
                            ) : (
                              <span style={{ fontSize: '0.78rem', color: '#64748b' }}>Reference Artifact</span>
                            )}
                          </td>
                        </tr>
                      ))}
                    </tbody>
                  </table>
                </div>
              </div>
            )}

            {tab === 'profile' && (
              !activeProfile ? (
                <div className="card" style={{ textAlign: 'center', padding: 40, color: '#64748b' }}>
                  Select a website profile from the Dashboard or analyze a URL indicator to inspect evidence.
                </div>
              ) : (
                <>
                  <div className="card">
                    <div className="card-header">
                      <div>
                        <h3 className="card-title" style={{ fontSize: '1.08rem' }}>
                          <Icons.Globe /> Case Profile #{activeProfile.profile.id} — {activeProfile.profile.domain || activeProfile.profile.targetUrl}
                        </h3>
                        <div className="mono" style={{ color: '#64748b', marginTop: 4 }}>
                          {activeProfile.profile.targetUrl}
                        </div>
                      </div>
                      <div className="filter-row">
                        <span className={`badge badge-${activeProfile.profile.riskLevel || 'NEUTRAL'}`}>
                          Risk {activeProfile.profile.totalRiskScore ?? 0} · {activeProfile.profile.riskLevel}
                        </span>
                        <a className="btn btn-sm" href={`${API}/report/generate/${activeProfile.profile.id}`}>
                          <Icons.Download /> PDF Report
                        </a>
                        <a className="btn btn-outline btn-sm" href={`${API}/notice/generate/${activeProfile.profile.id}`}>
                          <Icons.FileText /> Section 79(3)(b) DOCX
                        </a>
                        <a className="btn btn-outline btn-sm" href={`${API}/notice/generate/${activeProfile.profile.id}/pdf`}>
                          <Icons.FileText /> Section 79(3)(b) PDF
                        </a>
                      </div>
                    </div>
                  </div>

                  <div className="two-col">
                    <div>
                      <div className="card">
                        <div className="card-header">
                          <h4 className="card-title"><Icons.Shield /> Playwright Capture &amp; Chain of Custody</h4>
                          <span className="badge badge-NEUTRAL">{activeProfile.profile.captureStatus}</span>
                        </div>
                        <div className="screenshot-frame" style={{ marginBottom: 14 }}>
                          {activeProfile.profile.screenshotPath ? (
                            <img
                              src={`${API}/website/screenshot/${activeProfile.profile.id}`}
                              alt="Captured website evidence"
                              onError={(e) => {
                                e.currentTarget.style.display = 'none';
                                const fallback = e.currentTarget.nextElementSibling;
                                if (fallback) fallback.style.display = 'block';
                              }}
                            />
                          ) : null}
                          <div style={{
                            display: activeProfile.profile.screenshotPath ? 'none' : 'block',
                            padding: 40,
                            color: '#64748b',
                            fontSize: '0.85rem'
                          }}>
                            {activeProfile.profile.screenshotPath
                              ? 'Screenshot file unavailable after server restart — re-run analysis to store in database.'
                              : `No screenshot captured (${activeProfile.profile.captureError || 'Pending'})`}
                          </div>
                        </div>
                        <div className="kv-grid">
                          <div className="kv-label">Final Redirect URL</div>
                          <div className="kv-value mono">{activeProfile.profile.finalRedirectUrl || 'N/A'}</div>
                          <div className="kv-label">HTTP Status</div>
                          <div className="kv-value">{activeProfile.profile.httpStatusCode ?? 'N/A'}</div>
                          <div className="kv-label">Screenshot SHA-256</div>
                          <div className="kv-value mono">{activeProfile.profile.screenshotSha256 || 'N/A'}</div>
                          <div className="kv-label">Blacklist Status</div>
                          <div className="kv-value">
                            {activeProfile.profile.blacklistStatus}
                            {activeProfile.profile.blacklistSources ? ` (${activeProfile.profile.blacklistSources})` : ''}
                          </div>
                        </div>
                      </div>

                      {activeProfile.domainIntelligence && (
                        <div className="card">
                          <div className="card-header">
                            <h4 className="card-title"><Icons.Globe /> WHOIS &amp; DNS Intelligence</h4>
                          </div>
                          <div className="kv-grid">
                            <div className="kv-label">Registrar</div>
                            <div className="kv-value">{activeProfile.domainIntelligence.registrar || 'N/A'}</div>
                            <div className="kv-label">Domain Age</div>
                            <div className="kv-value">{activeProfile.domainIntelligence.domainAgeDays ?? 'N/A'} days</div>
                            <div className="kv-label">Abuse Email</div>
                            <div className="kv-value">{activeProfile.domainIntelligence.abuseEmail || 'N/A'}</div>
                            <div className="kv-label">Resolved IP / ASN</div>
                            <div className="kv-value">
                              {activeProfile.domainIntelligence.resolvedIp || 'N/A'} · {activeProfile.domainIntelligence.asn || 'N/A'}
                            </div>
                            <div className="kv-label">Hosting Provider</div>
                            <div className="kv-value">{activeProfile.domainIntelligence.hostingProvider || 'N/A'}</div>
                            <div className="kv-label">NS Records</div>
                            <div className="kv-value mono">{activeProfile.domainIntelligence.nsRecords || 'N/A'}</div>
                          </div>
                        </div>
                      )}

                      <div className="card">
                        <div className="card-header">
                          <h4 className="card-title"><Icons.Globe /> Infrastructure &amp; Look-Alike Correlation</h4>
                          <span className="badge badge-NEUTRAL">{(activeProfile.correlations || []).length} matches</span>
                        </div>
                        {(activeProfile.correlations || []).length === 0 ? (
                          <div style={{ color: '#64748b', fontSize: '0.84rem' }}>
                            No shared IP, nameserver, UPI, or look-alike domain matches found yet.
                          </div>
                        ) : (
                          <div style={{ display: 'flex', flexDirection: 'column', gap: 8 }}>
                            {activeProfile.correlations.map((c, idx) => (
                              <div key={idx} style={{ padding: '8px 10px', borderRadius: 6, background: '#f8fafc', border: '1px solid #e2e8f0' }}>
                                <div style={{ display: 'flex', alignItems: 'center', gap: 8, marginBottom: 2 }}>
                                  <span className="badge badge-HIGH">{c.type}</span>
                                  <span className="mono" style={{ fontSize: '0.82rem', fontWeight: 600 }}>{c.domain}</span>
                                </div>
                                <div style={{ fontSize: '0.8rem', color: '#475569' }}>{c.detail}</div>
                              </div>
                            ))}
                          </div>
                        )}
                      </div>
                    </div>

                    <div>
                      <div className="card">
                        <div className="card-header">
                          <h4 className="card-title"><Icons.SearchDoc /> AI Fraud Classification</h4>
                          <span className="badge badge-INFO">
                            {activeProfile.profile.aiClassification || 'N/A'} ({Math.round((activeProfile.profile.aiConfidence || 0) * 100)}%)
                          </span>
                        </div>
                        <p style={{ margin: 0, fontSize: '0.88rem', color: '#334155', lineHeight: 1.5 }}>
                          {activeProfile.profile.aiExplanation || 'No AI explanation recorded.'}
                        </p>
                        <div className="disclaimer-box">
                          {activeProfile.profile.aiDisclaimer}
                        </div>
                      </div>

                      {activeProfile.paymentAnalysis && (
                        <div className="card">
                          <div className="card-header">
                            <h4 className="card-title"><Icons.FileText /> Payment &amp; Red Flag Analysis</h4>
                            <span className="badge badge-HIGH">
                              {activeProfile.paymentAnalysis.paymentRiskScore}% Risk ({activeProfile.paymentAnalysis.redFlagCount}/16 Flags)
                            </span>
                          </div>
                          <div className="kv-grid">
                            <div className="kv-label">Detected Modes</div>
                            <div className="kv-value">
                              {[
                                activeProfile.paymentAnalysis.upiDetected && 'UPI',
                                activeProfile.paymentAnalysis.qrDetected && 'QR',
                                activeProfile.paymentAnalysis.gatewayDetected && 'Gateway',
                                activeProfile.paymentAnalysis.cryptoDetected && 'Crypto',
                                activeProfile.paymentAnalysis.giftCardDetected && 'Gift Card'
                              ].filter(Boolean).join(', ') || 'None'}
                            </div>
                            <div className="kv-label">Detected UPI IDs</div>
                            <div className="kv-value mono">{activeProfile.paymentAnalysis.detectedUpiIds || 'None'}</div>
                          </div>
                          {activeProfile.paymentAnalysis.redFlagsTriggered && (
                            <div className="flag-list">
                              {activeProfile.paymentAnalysis.redFlagsTriggered.split(',').map((f) => (
                                <span className="flag-pill" key={f.trim()}>{f.trim()}</span>
                              ))}
                            </div>
                          )}
                        </div>
                      )}

                      <div className="card">
                        <div className="card-header">
                          <h4 className="card-title"><Icons.CheckShield /> Officer Verification</h4>
                          <span className="badge badge-INFO">{activeProfile.profile.verificationStatus}</span>
                        </div>
                        <form onSubmit={submitVerification}>
                          <div className="form-group">
                            <label className="form-label">Verification Decision</label>
                            <select
                              className="select"
                              value={verifyForm.verificationStatus}
                              onChange={(e) => setVerifyForm({ ...verifyForm, verificationStatus: e.target.value })}
                            >
                              <option value="ACCEPTED">Accept AI Classification</option>
                              <option value="MODIFIED">Modify Classification</option>
                              <option value="REJECTED">Reject</option>
                              <option value="BENIGN_FALSE_POSITIVE">Mark Benign / False Positive</option>
                            </select>
                          </div>
                          <div className="form-group">
                            <label className="form-label">Confirmed Classification</label>
                            <input
                              className="input"
                              value={verifyForm.officerClassification}
                              onChange={(e) => setVerifyForm({ ...verifyForm, officerClassification: e.target.value })}
                            />
                          </div>
                          <div className="form-group">
                            <label className="form-label">Evidence Reference / CSR / FIR No.</label>
                            <input
                              className="input"
                              value={verifyForm.evidenceReference}
                              onChange={(e) => setVerifyForm({ ...verifyForm, evidenceReference: e.target.value })}
                            />
                          </div>
                          <div className="form-group">
                            <label className="form-label">Officer Remarks</label>
                            <textarea
                              className="textarea"
                              rows={3}
                              value={verifyForm.officerRemarks}
                              onChange={(e) => setVerifyForm({ ...verifyForm, officerRemarks: e.target.value })}
                            />
                          </div>
                          <div className="form-group">
                            <label className="form-label">Reviewing Officer Name</label>
                            <input
                              className="input"
                              value={verifyForm.verifiedBy}
                              onChange={(e) => setVerifyForm({ ...verifyForm, verifiedBy: e.target.value })}
                            />
                          </div>
                          <button className="btn" type="submit" disabled={busy}>
                            <Icons.CheckShield size={16} /> Save Verification Decision
                          </button>
                        </form>
                      </div>
                    </div>
                  </div>
                </>
              )
            )}

            {tab === 'alerts' && (
              <div className="card">
                <div className="card-header">
                  <h3 className="card-title"><Icons.Bell /> Domain Monitoring Alerts ({filteredAlerts.length})</h3>
                  <div className="filter-row">
                    <label style={{ display: 'flex', alignItems: 'center', gap: 6, fontSize: '0.84rem' }}>
                      <input
                        type="checkbox"
                        checked={onlyUnacked}
                        onChange={(e) => setOnlyUnacked(e.target.checked)}
                      />
                      Unacknowledged only
                    </label>
                    <button className="btn btn-outline btn-sm" onClick={runMonitorNow} disabled={busy}>
                      <Icons.Refresh /> Run Recheck Now
                    </button>
                  </div>
                </div>
                <div className="table-wrap">
                  <table>
                    <thead>
                      <tr>
                        <th>ID</th>
                        <th>Change Type</th>
                        <th>Previous Value</th>
                        <th>New Value</th>
                        <th>Severity</th>
                        <th>Action</th>
                      </tr>
                    </thead>
                    <tbody>
                      {filteredAlerts.length === 0 ? (
                        <tr>
                          <td colSpan="6" style={{ textAlign: 'center', padding: 28, color: '#64748b' }}>
                            No monitoring alerts recorded.
                          </td>
                        </tr>
                      ) : filteredAlerts.map((a) => (
                        <tr key={a.id}>
                          <td>#{a.id}</td>
                          <td><span className="badge badge-INFO">{a.changeType}</span></td>
                          <td className="mono">{a.previousValue || '—'}</td>
                          <td className="mono">{a.newValue || '—'}</td>
                          <td><span className={`badge badge-${a.severity || 'MEDIUM'}`}>{a.severity}</span></td>
                          <td>
                            {a.acknowledged ? (
                              <span className="badge badge-LOW">Acknowledged</span>
                            ) : (
                              <button className="btn btn-sm" onClick={() => ackAlert(a.id)}>Acknowledge</button>
                            )}
                          </td>
                        </tr>
                      ))}
                    </tbody>
                  </table>
                </div>
              </div>
            )}
          </main>

          <footer className="contact-footer">
            <div className="contact-footer-grid">
              <div>
                <h4>Tamil Nadu Cyber Crime Wing HQ</h4>
                <div>Police Training College (PTC) Campus, Sector 10</div>
                <div>Ashok Nagar, Chennai – 600083, Tamil Nadu</div>
              </div>
              <div>
                <h4>24/7 Cyber &amp; Emergency Helplines</h4>
                <div>Cyber Financial Fraud Helpline: <strong>1930</strong> (Toll-Free)</div>
                <div>Emergency Response: <strong>112</strong> / <strong>100</strong></div>
              </div>
              <div>
                <h4>Official Portals &amp; Social</h4>
                <div>
                  <a href="https://www.cybercrime.gov.in" target="_blank" rel="noreferrer">
                    www.cybercrime.gov.in
                  </a>
                  {' · '}
                  <a href="https://www.police.tn.gov.in/citizenportal" target="_blank" rel="noreferrer">
                    TN Police Citizen Portal
                  </a>
                </div>
                <div style={{ marginTop: 4 }}>
                  Official X:{' '}
                  <a href="https://x.com/tncybercrimeoff" target="_blank" rel="noreferrer">
                    @tncybercrimeoff
                  </a>
                </div>
              </div>
            </div>
          </footer>
        </div>
      </div>

      <nav className="mobile-bottom-nav" aria-label="Mobile Navigation">
        <button className={`mobile-nav-btn ${tab === 'dashboard' ? 'active' : ''}`} onClick={() => setTab('dashboard')}>
          <Icons.Dashboard size={18} />
          <span>Home</span>
        </button>
        <button className={`mobile-nav-btn ${tab === 'ingest' ? 'active' : ''}`} onClick={() => setTab('ingest')}>
          <Icons.UploadDoc size={18} />
          <span>Ingest</span>
        </button>
        <button className={`mobile-nav-btn ${tab === 'indicators' ? 'active' : ''}`} onClick={() => setTab('indicators')}>
          <Icons.SearchDoc size={18} />
          <span>Indicators</span>
        </button>
        <button className={`mobile-nav-btn ${tab === 'profile' ? 'active' : ''}`} onClick={() => setTab('profile')}>
          <Icons.Globe size={18} />
          <span>Profiles</span>
        </button>
        <button className={`mobile-nav-btn ${tab === 'alerts' ? 'active' : ''}`} onClick={() => setTab('alerts')}>
          <Icons.Bell size={18} />
          <span>Alerts</span>
          {unackedCount > 0 && <span className="mobile-nav-badge">{unackedCount}</span>}
        </button>
      </nav>
    </>
  );
}
