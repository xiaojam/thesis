import { useCallback, useEffect, useMemo, useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import {
  AlertCircle,
  CalendarClock,
  CheckCircle2,
  ClipboardList,
  Clock,
  Download,
  ExternalLink,
  Eye,
  FileSpreadsheet,
  HeartHandshake,
  LayoutDashboard,
  LogOut,
  RefreshCw,
  Search,
  ShieldCheck,
  UserCheck,
  X,
  XCircle,
} from 'lucide-react';
import {
  approveMarriageApplication,
  approveMarriagePayment,
  approveParentConsent,
  approvePreserve,
  cancelMarriageByFinalKua,
  downloadMarriageDocument,
  getMarriageApplicationById,
  getMarriageApplications,
  getOfficerSession,
  listParentConsents,
  listPreserves,
  redownloadMarriageDocument,
  scheduleRafak,
  uploadMarriageAttachment,
} from '../api/client';
import ApplicationDetailPanel from '../components/ApplicationDetailPanel';
import {
  LOCATION_LABEL,
  PROCESS_MODE_LABEL,
  ROLE_LABEL,
  STATUS_LABEL,
  labelOf,
} from '../utils/enumLabels';
import type {
  ApplicationMarriageResponse,
  ApprovedStatus,
  PageResponse,
  ParentConsentResponse,
  PreserveApproveResponse,
  PreserveItemResponse,
  ProcessMode,
} from '../types/marriage';

type NavSection = 'overview' | 'preserves' | 'parent-consents' | 'applications' | 'rafak';

const MENU_META: Record<NavSection, { title: string; subtitle: string }> = {
  overview: {
    title: 'Ringkasan Manajemen Nikah',
    subtitle: 'Pantau antrean Pre-Entry, persetujuan orang tua (<21 tahun), dan pengajuan nikah Anda.',
  },
  preserves: {
    title: 'Pre-Entry (Kunjungan Balai Desa)',
    subtitle: 'Cari Kode Preserve yang ditunjukkan pendaftar, buka detailnya, lalu setujui dan kirim kredensial 7 hari.',
  },
  'parent-consents': {
    title: 'Persetujuan Orang Tua (<21 Tahun)',
    subtitle: 'Verifikasi kehadiran orang tua/wali di Balai Desa untuk calon pengantin berusia di bawah 21 tahun.',
  },
  applications: {
    title: 'Aplikasi Nikah',
    subtitle: 'Pilih pengajuan untuk memeriksa detail biodata, verifikasi berkas KTP/KK, dan melakukan persetujuan.',
  },
  rafak: {
    title: 'Jadwal Rafak & Arsip Dokumen',
    subtitle: 'Atur jadwal pemeriksaan Rafak untuk pengajuan selesai dan unduh bundel dokumen ZIP.',
  },
};

export default function DashboardPage({ onLogout }: { onLogout: () => Promise<void> }) {
  const navigate = useNavigate();
  const session = getOfficerSession();

  const [activeNav, setActiveNav] = useState<NavSection>('overview');
  const [appsPage, setAppsPage] = useState<PageResponse<ApplicationMarriageResponse> | null>(null);
  const [preservesPage, setPreservesPage] = useState<PageResponse<PreserveItemResponse> | null>(null);
  const [consentsPage, setConsentsPage] = useState<PageResponse<ParentConsentResponse> | null>(null);
  const [page, setPage] = useState(0);
  const [preservePage, setPreservePage] = useState(0);
  const [consentPage, setConsentPage] = useState(0);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);

  const [searchQuery, setSearchQuery] = useState('');
  const [preserveSearch, setPreserveSearch] = useState('');
  const [appStatusFilter, setAppStatusFilter] = useState<'ALL' | 'PROCESSED' | 'DONE' | 'CANCELLED'>('ALL');
  const [preserveFilter, setPreserveFilter] = useState<'ALL' | 'PENDING_VISIT' | 'APPROVED' | 'REJECTED'>('ALL');

  const [selectedApp, setSelectedApp] = useState<ApplicationMarriageResponse | null>(null);
  const [selectedPreserve, setSelectedPreserve] = useState<PreserveItemResponse | null>(null);
  const [selectedConsent, setSelectedConsent] = useState<ParentConsentResponse | null>(null);
  const [consentNotes, setConsentNotes] = useState('');
  const [guardianLetterFile, setGuardianLetterFile] = useState<File | null>(null);
  const [busyId, setBusyId] = useState<string | null>(null);

  const [preserveMode, setPreserveMode] = useState<ProcessMode>('SINGLE');
  const [approvedInfo, setApprovedInfo] = useState<PreserveApproveResponse | null>(null);

  const [rafakTargetId, setRafakTargetId] = useState<string | null>(null);
  const [rafakDatetime, setRafakDatetime] = useState('2026-08-10T09:00');
  const [rafakLocation, setRafakLocation] = useState('KUA Kecamatan Driyorejo');
  const [rafakNotes, setRafakNotes] = useState('Membawa KTP asli, KK, dan berkas pendukung.');
  const [rafakLoading, setRafakLoading] = useState(false);

  const loadData = useCallback(async () => {
    setLoading(true);
    setError(null);
    try {
      const [appsRes, presRes, consRes] = await Promise.allSettled([
        getMarriageApplications(page, 10),
        listPreserves(preservePage, 10),
        listParentConsents(consentPage, 10),
      ]);
      if (appsRes.status === 'fulfilled') {
        setAppsPage(appsRes.value);
      } else {
        setError(appsRes.reason?.message || 'Gagal memuat daftar pengajuan.');
      }
      if (presRes.status === 'fulfilled') {
        setPreservesPage(presRes.value);
      }
      if (consRes.status === 'fulfilled') {
        setConsentsPage(consRes.value);
      }
    } finally {
      setLoading(false);
    }
  }, [page, preservePage, consentPage]);

  useEffect(() => {
    loadData();
  }, [loadData]);

  const apps = appsPage?.content ?? [];
  const preserves = preservesPage?.content ?? [];
  const consents = consentsPage?.content ?? [];
  const pendingConsents = useMemo(
    () => consents.filter((c) => c.status === 'PENDING_PARENT_VISIT'),
    [consents]
  );

  const processedApps = useMemo(() => apps.filter((a) => a.status === 'PROCESSED'), [apps]);
  const doneApps = useMemo(() => apps.filter((a) => a.status === 'DONE'), [apps]);
  const pendingPreserves = useMemo(
    () => preserves.filter((p) => p.status === 'PENDING_VISIT'),
    [preserves]
  );

  const filteredApps = useMemo(() => {
    const q = searchQuery.trim().toLowerCase();
    return apps.filter((item) => {
      if (appStatusFilter !== 'ALL' && item.status !== appStatusFilter) return false;
      if (!q) return true;
      const brideName = `${item.bride?.first_name || ''} ${item.bride?.last_name || ''}`.toLowerCase();
      const groomName = `${item.groom?.first_name || ''} ${item.groom?.last_name || ''}`.toLowerCase();
      const appCode = (item.application_code || '').toLowerCase();
      const prvCode = (item.preserve_code || '').toLowerCase();
      return (
        brideName.includes(q) ||
        groomName.includes(q) ||
        appCode.includes(q) ||
        prvCode.includes(q)
      );
    });
  }, [apps, searchQuery, appStatusFilter]);

  const filteredPreserves = useMemo(() => {
    const q = preserveSearch.trim().toLowerCase();
    return preserves.filter((p) => {
      if (preserveFilter !== 'ALL' && p.status !== preserveFilter) return false;
      if (!q) return true;
      return (
        (p.preserve_code || '').toLowerCase().includes(q) ||
        (p.bride_name || '').toLowerCase().includes(q) ||
        (p.groom_name || '').toLowerCase().includes(q) ||
        (p.bride_identity_id || '').toLowerCase().includes(q) ||
        (p.groom_identity_id || '').toLowerCase().includes(q)
      );
    });
  }, [preserves, preserveFilter, preserveSearch]);

  async function handleInspect(id: string) {
    setError(null);
    setBusyId(id);
    try {
      const detail = await getMarriageApplicationById(id);
      setSelectedApp(detail);
    } catch (err: any) {
      setError(err.message || 'Gagal memuat detail pengajuan.');
    } finally {
      setBusyId(null);
    }
  }

  async function handleApproveApp(id: string, status: ApprovedStatus) {
    setError(null);
    setNotice(null);
    setBusyId(id);
    try {
      await approveMarriageApplication(id, status);
      setNotice(
        status === 'APPROVED'
          ? 'Pengajuan nikah berhasil disetujui.'
          : 'Pengajuan nikah telah dibatalkan.'
      );
      if (selectedApp?.application_id === id) {
        try {
          const updated = await getMarriageApplicationById(id);
          setSelectedApp(updated);
        } catch {
          setSelectedApp(null);
        }
      }
      await loadData();
    } catch (err: any) {
      setError(err.message || 'Gagal memproses persetujuan.');
    } finally {
      setBusyId(null);
    }
  }

  async function handleApprovePreserve(preserveId: string, approve: boolean) {
    setError(null);
    setNotice(null);
    setApprovedInfo(null);
    setBusyId(preserveId);
    try {
      const res = await approvePreserve(preserveId, approve, preserveMode);
      setApprovedInfo(res);
      setNotice(
        approve
          ? `Pre-Entry disetujui (${labelOf(PROCESS_MODE_LABEL, preserveMode)}). Kredensial sementara berlaku 7 hari.`
          : 'Pre-Entry ditolak.'
      );
      setSelectedPreserve(null);
      await loadData();
    } catch (err: any) {
      setError(err.message || 'Gagal memproses Pre-Entry.');
    } finally {
      setBusyId(null);
    }
  }

  async function handleApproveConsent(consentId: string, approve: boolean) {
    setError(null);
    setNotice(null);
    if (approve && selectedConsent?.party === 'GUARDIAN' && !guardianLetterFile) {
      setError('Untuk persetujuan Wali Nikah beda desa, harap unggah Surat Pengantar Wali terlebih dahulu.');
      return;
    }
    setBusyId(consentId);
    try {
      if (approve && selectedConsent?.party === 'GUARDIAN' && guardianLetterFile) {
        await uploadMarriageAttachment(
          selectedConsent.application_id,
          'SURAT_PENGANTAR_WALI',
          guardianLetterFile
        );
      }
      await approveParentConsent(consentId, approve, consentNotes);
      setNotice(
        approve
          ? 'Persetujuan dicatat dan tanda tangan digital verifikasi tersimpan.'
          : 'Permohonan persetujuan ditolak.'
      );
      setSelectedConsent(null);
      setConsentNotes('');
      setGuardianLetterFile(null);
      await loadData();
    } catch (err: any) {
      setError(err.message || 'Gagal memproses persetujuan.');
    } finally {
      setBusyId(null);
    }
  }

  async function handleDownload(id: string) {
    setError(null);
    try {
      let blob: Blob;
      try {
        blob = await downloadMarriageDocument(id);
      } catch {
        blob = await redownloadMarriageDocument(id);
      }
      const url = URL.createObjectURL(blob);
      const a = document.createElement('a');
      a.href = url;
      a.download = `marriage_document_${id}.zip`;
      a.click();
      URL.revokeObjectURL(url);
    } catch (err: any) {
      setError(err.message || 'Gagal mengunduh dokumen.');
    }
  }

  async function handleApprovePayment(applicationId: string, approve: boolean) {
    const notes = approve ? undefined : window.prompt('Alasan penolakan pembayaran PNBP (opsional):') || undefined;
    setBusyId(applicationId);
    setError(null);
    setNotice(null);
    try {
      const updated = await approveMarriagePayment(applicationId, approve, notes);
      setSelectedApp(updated);
      setNotice(approve ? 'Pembayaran PNBP berhasil disetujui.' : 'Pembayaran PNBP ditolak.');
      await loadData();
    } catch (err: any) {
      setError(err.message || 'Gagal memverifikasi pembayaran.');
    } finally {
      setBusyId(null);
    }
  }

  async function handleCancelByKua(applicationId: string) {
    const reason = window.prompt('Masukkan alasan pembatalan pernikahan oleh Kepala KUA:');
    if (reason === null) return;
    setBusyId(applicationId);
    setError(null);
    setNotice(null);
    try {
      await cancelMarriageByFinalKua(applicationId, reason);
      setNotice('Pernikahan berhasil dibatalkan oleh Kepala KUA.');
      setSelectedApp(null);
      await loadData();
    } catch (err: any) {
      setError(err.message || 'Gagal membatalkan pernikahan.');
    } finally {
      setBusyId(null);
    }
  }

  async function handleScheduleRafak(e: React.FormEvent) {
    e.preventDefault();
    if (!rafakTargetId) return;
    setRafakLoading(true);
    setError(null);
    try {
      const iso = rafakDatetime.length === 16 ? `${rafakDatetime}:00+07:00` : rafakDatetime;
      await scheduleRafak(rafakTargetId, iso, rafakLocation, rafakNotes);
      setNotice('Jadwal Rafak berhasil disimpan dan notifikasi Telegram dikirim.');
      setRafakTargetId(null);
      await loadData();
    } catch (err: any) {
      setError(err.message || 'Gagal menjadwalkan Rafak.');
    } finally {
      setRafakLoading(false);
    }
  }

  async function handleSignOut() {
    await onLogout();
    navigate('/login');
  }

  function switchSection(section: NavSection) {
    setSelectedApp(null);
    setSelectedPreserve(null);
    setActiveNav(section);
  }

  function renderStatusBadge(status: string) {
    const cls =
      status === 'DONE' || status === 'APPROVED' || status === 'COMPLETED'
        ? 'badge-done'
        : status === 'CANCELLED' || status === 'REJECTED' || status === 'EXPIRED'
          ? 'badge-cancelled'
          : 'badge-processed';
    return <span className={`badge ${cls}`}>{labelOf(STATUS_LABEL, status)}</span>;
  }

  const rawRole = session?.roles?.[0]?.replace('ROLE_', '') || 'REGISTRAR';

  return (
    <div className="mgmt-shell">
      {/* LEFT SIDEBAR */}
      <aside className="mgmt-sidebar">
        <div className="mgmt-sidebar-header">
          <div className="brand-badge">
            <HeartHandshake size={20} />
          </div>
          <div>
            <div className="mgmt-sidebar-brand">SPN Management</div>
            <div className="mgmt-sidebar-sub">Portal Petugas &amp; KUA</div>
          </div>
        </div>

        <div className="mgmt-officer-card">
          <div className="mgmt-officer-name">
            <span>{session?.username || 'petugas'}</span>
            <span className="mgmt-role-pill">{labelOf(ROLE_LABEL, rawRole)}</span>
          </div>
          <div className="mgmt-officer-meta">
            Wilayah: <strong>{session?.workplaceCode || 'Semua'}</strong>
          </div>
        </div>

        <nav className="mgmt-nav">
          <div className="mgmt-nav-section">Navigasi</div>
          <button
            type="button"
            className={`mgmt-nav-item ${activeNav === 'overview' && !selectedApp ? 'active' : ''}`}
            onClick={() => switchSection('overview')}
          >
            <span className="mgmt-nav-left">
              <LayoutDashboard size={17} />
              Ringkasan
            </span>
          </button>

          <button
            type="button"
            className={`mgmt-nav-item ${activeNav === 'preserves' && !selectedApp ? 'active' : ''}`}
            onClick={() => switchSection('preserves')}
          >
            <span className="mgmt-nav-left">
              <ClipboardList size={17} />
              Pre-Entry (Preserve)
            </span>
            <span className="mgmt-nav-count">{pendingPreserves.length}</span>
          </button>

          <button
            type="button"
            className={`mgmt-nav-item ${activeNav === 'parent-consents' && !selectedApp ? 'active' : ''}`}
            onClick={() => switchSection('parent-consents')}
          >
            <span className="mgmt-nav-left">
              <UserCheck size={17} />
              Persetujuan Ortu (&lt;21)
            </span>
            <span className="mgmt-nav-count">{pendingConsents.length}</span>
          </button>

          <button
            type="button"
            className={`mgmt-nav-item ${activeNav === 'applications' && !selectedApp ? 'active' : ''}`}
            onClick={() => switchSection('applications')}
          >
            <span className="mgmt-nav-left">
              <FileSpreadsheet size={17} />
              Aplikasi Nikah
            </span>
            <span className="mgmt-nav-count">{processedApps.length}</span>
          </button>

          <button
            type="button"
            className={`mgmt-nav-item ${activeNav === 'rafak' && !selectedApp ? 'active' : ''}`}
            onClick={() => switchSection('rafak')}
          >
            <span className="mgmt-nav-left">
              <CalendarClock size={17} />
              Jadwal Rafak &amp; Arsip
            </span>
            <span className="mgmt-nav-count">{doneApps.length}</span>
          </button>
        </nav>

        <div className="mgmt-sidebar-footer">
          <Link to="/" className="mgmt-nav-item">
            <span className="mgmt-nav-left">
              <ExternalLink size={16} />
              Lihat Beranda Publik
            </span>
          </Link>
          <button type="button" className="mgmt-nav-item" onClick={handleSignOut}>
            <span className="mgmt-nav-left" style={{ color: '#fca5a5' }}>
              <LogOut size={16} />
              Keluar Portal
            </span>
          </button>
        </div>
      </aside>

      {/* RIGHT WORKSPACE */}
      <div className="mgmt-main">
        <header className="mgmt-topbar">
          <div>
            <h2 style={{ margin: 0, fontSize: '1.2rem' }}>
              {selectedApp ? 'Detail & Verifikasi Pengajuan Nikah' : MENU_META[activeNav].title}
            </h2>
            <div style={{ fontSize: '0.82rem', color: 'var(--text-soft)' }}>
              {selectedApp
                ? 'Periksa masing-masing data pasangan, wali, rencana akad, dan lampiran berkas sebelum melakukan approval.'
                : MENU_META[activeNav].subtitle}
            </div>
          </div>

          <button
            type="button"
            className="btn btn-outline btn-sm"
            onClick={loadData}
            disabled={loading}
          >
            <RefreshCw size={15} />
            {loading ? 'Memuat...' : 'Muat Ulang Data'}
          </button>
        </header>

        <div className="mgmt-content">
          {error && (
            <div className="alert alert-error">
              <AlertCircle size={18} />
              <span>{error}</span>
            </div>
          )}
          {notice && (
            <div className="alert alert-success">
              <CheckCircle2 size={18} />
              <span>{notice}</span>
            </div>
          )}

          {approvedInfo && approvedInfo.temp_username && (
            <div className="card" style={{ marginBottom: '1.25rem', borderColor: '#86efac', background: '#f0fdf4' }}>
              <h4 style={{ color: 'var(--success)', marginBottom: '0.45rem' }}>
                Kredensial Sementara Catin (Berlaku 7 Hari)
              </h4>
              <div style={{ fontSize: '0.88rem', display: 'grid', gap: '0.25rem' }}>
                <div>
                  <strong>Mode:</strong> {labelOf(PROCESS_MODE_LABEL, approvedInfo.process_mode)}
                </div>
                <div>
                  <strong>Username:</strong> <code>{approvedInfo.temp_username}</code>
                </div>
                <div>
                  <strong>Password:</strong> <code>{approvedInfo.temp_password}</code>
                </div>
                <div>
                  <strong>Status Telegram:</strong>{' '}
                  {approvedInfo.telegram_sent
                    ? 'Terkirim otomatis ke Telegram pendaftar'
                    : 'Bot Telegram nonaktif — salin kredensial ini secara manual'}
                </div>
              </div>
            </div>
          )}

          {selectedApp ? (
            <ApplicationDetailPanel
              application={selectedApp}
              busyId={busyId}
              isApprover={session?.roles.includes('APPROVER')}
              onBack={() => setSelectedApp(null)}
              onApprove={handleApproveApp}
              onDownload={handleDownload}
              onOpenRafak={(id) => setRafakTargetId(id)}
              onApprovePayment={handleApprovePayment}
              onCancelByKua={handleCancelByKua}
            />
          ) : (
            <>
              {/* OVERVIEW */}
              {activeNav === 'overview' && (
                <div>
                  <div className="kpi-grid">
                    <div className="kpi-card">
                      <div>
                        <div className="kpi-label">Total Aplikasi Nikah</div>
                        <div className="kpi-value">{appsPage?.total_elements ?? apps.length}</div>
                        <div className="kpi-sub">Terdaftar pada wilayah Anda</div>
                      </div>
                      <div className="kpi-icon" style={{ background: '#e0f2fe', color: '#0369a1' }}>
                        <FileSpreadsheet size={20} />
                      </div>
                    </div>

                    <div className="kpi-card">
                      <div>
                        <div className="kpi-label">Menunggu Persetujuan</div>
                        <div className="kpi-value">{processedApps.length}</div>
                        <div className="kpi-sub">Siap diperiksa &amp; disetujui</div>
                      </div>
                      <div className="kpi-icon" style={{ background: '#fef3c7', color: '#b45309' }}>
                        <Clock size={20} />
                      </div>
                    </div>

                    <div className="kpi-card">
                      <div>
                        <div className="kpi-label">Pre-Entry Menunggu</div>
                        <div className="kpi-value">{pendingPreserves.length}</div>
                        <div className="kpi-sub">Menunggu kedatangan di balai desa</div>
                      </div>
                      <div className="kpi-icon" style={{ background: '#e6f4f1', color: '#0f766e' }}>
                        <UserCheck size={20} />
                      </div>
                    </div>

                    <div className="kpi-card">
                      <div>
                        <div className="kpi-label">Aplikasi Selesai</div>
                        <div className="kpi-value">{doneApps.length}</div>
                        <div className="kpi-sub">Siap jadwal Rafak &amp; arsip</div>
                      </div>
                      <div className="kpi-icon" style={{ background: '#dcfce7', color: '#15803d' }}>
                        <ShieldCheck size={20} />
                      </div>
                    </div>
                  </div>

                  <div className="grid-2">
                    <div className="card">
                      <div
                        style={{
                          display: 'flex',
                          justifyContent: 'space-between',
                          alignItems: 'center',
                          marginBottom: '0.9rem',
                        }}
                      >
                        <h3 style={{ margin: 0 }}>Aplikasi Menunggu Persetujuan</h3>
                        <button
                          type="button"
                          className="btn btn-outline btn-sm"
                          onClick={() => switchSection('applications')}
                        >
                          Lihat Semua
                        </button>
                      </div>
                      {processedApps.length === 0 ? (
                        <p style={{ color: 'var(--text-muted)', fontSize: '0.88rem' }}>
                          Tidak ada aplikasi yang menunggu persetujuan saat ini.
                        </p>
                      ) : (
                        <div style={{ display: 'flex', flexDirection: 'column', gap: '0.6rem' }}>
                          {processedApps.slice(0, 5).map((item) => (
                            <div
                              key={item.application_id}
                              style={{
                                display: 'flex',
                                justifyContent: 'space-between',
                                alignItems: 'center',
                                gap: '0.75rem',
                                padding: '0.75rem',
                                borderRadius: 10,
                                border: '1px solid var(--border)',
                                background: 'var(--surface-muted)',
                              }}
                            >
                              <div>
                                <div style={{ fontWeight: 700, fontSize: '0.9rem' }}>
                                  {item.groom?.first_name} &amp; {item.bride?.first_name}
                                </div>
                                <div style={{ fontSize: '0.78rem', color: 'var(--text-soft)' }}>
                                  Kode: <code>{item.application_code || '-'}</code>
                                </div>
                              </div>
                              <button
                                type="button"
                                className="btn btn-primary btn-sm"
                                onClick={() => handleInspect(item.application_id)}
                                disabled={busyId === item.application_id}
                              >
                                <Eye size={14} />
                                Lihat Detail
                              </button>
                            </div>
                          ))}
                        </div>
                      )}
                    </div>

                    <div className="card">
                      <div
                        style={{
                          display: 'flex',
                          justifyContent: 'space-between',
                          alignItems: 'center',
                          marginBottom: '0.9rem',
                        }}
                      >
                        <h3 style={{ margin: 0 }}>Pre-Entry Menunggu Kunjungan</h3>
                        <button
                          type="button"
                          className="btn btn-outline btn-sm"
                          onClick={() => switchSection('preserves')}
                        >
                          Lihat Semua
                        </button>
                      </div>
                      {pendingPreserves.length === 0 ? (
                        <p style={{ color: 'var(--text-muted)', fontSize: '0.88rem' }}>
                          Tidak ada kunjungan Pre-Entry yang menunggu.
                        </p>
                      ) : (
                        <div style={{ display: 'flex', flexDirection: 'column', gap: '0.6rem' }}>
                          {pendingPreserves.slice(0, 5).map((p) => (
                            <div
                              key={p.preserve_id}
                              style={{
                                display: 'flex',
                                justifyContent: 'space-between',
                                alignItems: 'center',
                                gap: '0.75rem',
                                padding: '0.75rem',
                                borderRadius: 10,
                                border: '1px solid var(--border)',
                                background: 'var(--surface-muted)',
                              }}
                            >
                              <div>
                                <div style={{ fontWeight: 700, fontSize: '0.9rem' }}>
                                  {p.groom_name} &amp; {p.bride_name}
                                </div>
                                <div style={{ fontSize: '0.78rem', color: 'var(--text-soft)' }}>
                                  Kode Preserve: <code>{p.preserve_code || p.preserve_id}</code>
                                </div>
                              </div>
                              <button
                                type="button"
                                className="btn btn-outline btn-sm"
                                onClick={() => setSelectedPreserve(p)}
                              >
                                <Eye size={14} />
                                Lihat Detail
                              </button>
                            </div>
                          ))}
                        </div>
                      )}
                    </div>
                  </div>
                </div>
              )}

              {/* PRE-ENTRY LIST (SEPARATE, CLEAN COLUMNS, ACTIONS ONLY IN DETAIL) */}
              {activeNav === 'preserves' && (
                <div className="card">
                  <div
                    style={{
                      display: 'flex',
                      flexWrap: 'wrap',
                      justifyContent: 'space-between',
                      alignItems: 'center',
                      gap: '0.85rem',
                      marginBottom: '1rem',
                    }}
                  >
                    <div style={{ position: 'relative', minWidth: 260, flex: 1, maxWidth: 420 }}>
                      <Search
                        size={16}
                        style={{
                          position: 'absolute',
                          left: '0.75rem',
                          top: '50%',
                          transform: 'translateY(-50%)',
                          color: 'var(--text-soft)',
                        }}
                      />
                      <input
                        type="text"
                        placeholder="Cari Kode Preserve (contoh: PRV-...) atau nama catin..."
                        value={preserveSearch}
                        onChange={(e) => setPreserveSearch(e.target.value)}
                        style={{
                          width: '100%',
                          padding: '0.55rem 0.8rem 0.55rem 2.25rem',
                          border: '1px solid var(--border)',
                          borderRadius: 8,
                          fontSize: '0.88rem',
                        }}
                      />
                    </div>

                    <div style={{ display: 'flex', gap: '0.4rem', flexWrap: 'wrap' }}>
                      {(['ALL', 'PENDING_VISIT', 'APPROVED', 'REJECTED'] as const).map((st) => (
                        <button
                          key={st}
                          type="button"
                          className={`btn btn-sm ${preserveFilter === st ? 'btn-primary' : 'btn-outline'}`}
                          onClick={() => setPreserveFilter(st)}
                        >
                          {st === 'ALL' ? 'Semua' : labelOf(STATUS_LABEL, st)}
                        </button>
                      ))}
                    </div>
                  </div>

                  <div className="table-wrap">
                    <table>
                      <thead>
                        <tr>
                          <th>Kode Preserve</th>
                          <th>Catin Pria</th>
                          <th>Catin Wanita</th>
                          <th>Status</th>
                          <th>Aksi</th>
                        </tr>
                      </thead>
                      <tbody>
                        {filteredPreserves.length === 0 ? (
                          <tr>
                            <td colSpan={5} style={{ textAlign: 'center', color: 'var(--text-soft)', padding: '2rem' }}>
                              Tidak ada data Pre-Entry.
                            </td>
                          </tr>
                        ) : (
                          filteredPreserves.map((p) => (
                            <tr key={p.preserve_id}>
                              <td>
                                <code>{p.preserve_code || p.preserve_id.slice(0, 8)}</code>
                              </td>
                              <td>
                                <strong>{p.groom_name}</strong>
                              </td>
                              <td>
                                <strong>{p.bride_name}</strong>
                              </td>
                              <td>{renderStatusBadge(p.status)}</td>
                              <td>
                                <button
                                  type="button"
                                  className="btn btn-primary btn-sm"
                                  onClick={() => setSelectedPreserve(p)}
                                >
                                  <Eye size={14} />
                                  Lihat Detail
                                </button>
                              </td>
                            </tr>
                          ))
                        )}
                      </tbody>
                    </table>
                  </div>

                  {preservesPage && preservesPage.total_pages > 1 && (
                    <div
                      style={{
                        display: 'flex',
                        justifyContent: 'space-between',
                        alignItems: 'center',
                        marginTop: '1rem',
                        fontSize: '0.85rem',
                      }}
                    >
                      <span>
                        Halaman {preservesPage.page + 1} dari {preservesPage.total_pages} (
                        {preservesPage.total_elements} data)
                      </span>
                      <div style={{ display: 'flex', gap: '0.45rem' }}>
                        <button
                          type="button"
                          className="btn btn-outline btn-sm"
                          disabled={preservePage === 0}
                          onClick={() => setPreservePage((p) => Math.max(0, p - 1))}
                        >
                          Sebelumnya
                        </button>
                        <button
                          type="button"
                          className="btn btn-outline btn-sm"
                          disabled={preservePage + 1 >= preservesPage.total_pages}
                          onClick={() => setPreservePage((p) => p + 1)}
                        >
                          Berikutnya
                        </button>
                      </div>
                    </div>
                  )}
                </div>
              )}

              {/* PERSETUJUAN ORANG TUA (<21 TAHUN) */}
              {activeNav === 'parent-consents' && (
                <div className="card">
                  <div className="table-wrap">
                    <table>
                      <thead>
                        <tr>
                          <th>Calon Pengantin (&lt;21 Thn)</th>
                          <th>Usia</th>
                          <th>Orang Tua / Wali</th>
                          <th>Desa Verifikasi</th>
                          <th>Status</th>
                          <th>Aksi</th>
                        </tr>
                      </thead>
                      <tbody>
                        {consents.length === 0 ? (
                          <tr>
                            <td colSpan={6} style={{ textAlign: 'center', color: 'var(--text-soft)', padding: '2rem' }}>
                              Tidak ada antrean persetujuan orang tua di desa Anda.
                            </td>
                          </tr>
                        ) : (
                          consents.map((c) => (
                            <tr key={c.id}>
                              <td>
                                <strong>{c.child_name}</strong>
                              </td>
                              <td>{c.child_age} tahun</td>
                              <td>{c.parent_name}</td>
                              <td>{c.village_name || c.village_code}</td>
                              <td>{renderStatusBadge(c.status)}</td>
                              <td>
                                <button
                                  type="button"
                                  className="btn btn-primary btn-sm"
                                  onClick={() => {
                                    setSelectedConsent(c);
                                    setConsentNotes(c.notes || '');
                                  }}
                                >
                                  <Eye size={14} />
                                  Lihat Detail
                                </button>
                              </td>
                            </tr>
                          ))
                        )}
                      </tbody>
                    </table>
                  </div>
                  {consentsPage && consentsPage.total_pages > 1 && (
                    <div
                      style={{
                        display: 'flex',
                        justifyContent: 'space-between',
                        alignItems: 'center',
                        marginTop: '1rem',
                        fontSize: '0.85rem',
                      }}
                    >
                      <span>
                        Halaman {consentsPage.page + 1} dari {consentsPage.total_pages} (
                        {consentsPage.total_elements} data)
                      </span>
                      <div style={{ display: 'flex', gap: '0.45rem' }}>
                        <button
                          type="button"
                          className="btn btn-outline btn-sm"
                          disabled={consentPage === 0}
                          onClick={() => setConsentPage((p) => Math.max(0, p - 1))}
                        >
                          Sebelumnya
                        </button>
                        <button
                          type="button"
                          className="btn btn-outline btn-sm"
                          disabled={consentPage + 1 >= consentsPage.total_pages}
                          onClick={() => setConsentPage((p) => p + 1)}
                        >
                          Berikutnya
                        </button>
                      </div>
                    </div>
                  )}
                </div>
              )}

              {/* APLIKASI NIKAH LIST (CLEAN COLUMNS: KODE PRESERVE, KODE APLIKASI, PRIA, WANITA, STATUS) */}
              {activeNav === 'applications' && (
                <div className="card">
                  <div
                    style={{
                      display: 'flex',
                      flexWrap: 'wrap',
                      justifyContent: 'space-between',
                      alignItems: 'center',
                      gap: '0.85rem',
                      marginBottom: '1rem',
                    }}
                  >
                    <div style={{ position: 'relative', minWidth: 260, flex: 1, maxWidth: 420 }}>
                      <Search
                        size={16}
                        style={{
                          position: 'absolute',
                          left: '0.75rem',
                          top: '50%',
                          transform: 'translateY(-50%)',
                          color: 'var(--text-soft)',
                        }}
                      />
                      <input
                        type="text"
                        placeholder="Cari Kode Aplikasi, Kode Preserve, atau nama pengantin..."
                        value={searchQuery}
                        onChange={(e) => setSearchQuery(e.target.value)}
                        style={{
                          width: '100%',
                          padding: '0.55rem 0.8rem 0.55rem 2.25rem',
                          border: '1px solid var(--border)',
                          borderRadius: 8,
                          fontSize: '0.88rem',
                        }}
                      />
                    </div>

                    <div style={{ display: 'flex', gap: '0.4rem', flexWrap: 'wrap' }}>
                      {(['ALL', 'PROCESSED', 'DONE', 'CANCELLED'] as const).map((st) => (
                        <button
                          key={st}
                          type="button"
                          className={`btn btn-sm ${appStatusFilter === st ? 'btn-primary' : 'btn-outline'}`}
                          onClick={() => setAppStatusFilter(st)}
                        >
                          {st === 'ALL' ? 'Semua' : labelOf(STATUS_LABEL, st)}
                        </button>
                      ))}
                    </div>
                  </div>

                  <div className="table-wrap">
                    <table>
                      <thead>
                        <tr>
                          <th>Kode Preserve</th>
                          <th>Kode Aplikasi</th>
                          <th>Catin Pria</th>
                          <th>Catin Wanita</th>
                          <th>Status</th>
                          <th>Aksi</th>
                        </tr>
                      </thead>
                      <tbody>
                        {filteredApps.length === 0 ? (
                          <tr>
                            <td colSpan={6} style={{ textAlign: 'center', color: 'var(--text-soft)', padding: '2rem' }}>
                              Tidak ada data aplikasi nikah yang cocok.
                            </td>
                          </tr>
                        ) : (
                          filteredApps.map((item) => (
                            <tr key={item.application_id}>
                              <td>
                                <code>{item.preserve_code || '-'}</code>
                              </td>
                              <td>
                                <code>{item.application_code || item.application_id.slice(0, 8)}</code>
                              </td>
                              <td>
                                <strong>
                                  {item.groom?.first_name} {item.groom?.last_name}
                                </strong>
                              </td>
                              <td>
                                <strong>
                                  {item.bride?.first_name} {item.bride?.last_name}
                                </strong>
                              </td>
                              <td>{renderStatusBadge(item.status)}</td>
                              <td>
                                <button
                                  type="button"
                                  className="btn btn-primary btn-sm"
                                  disabled={busyId === item.application_id}
                                  onClick={() => handleInspect(item.application_id)}
                                >
                                  <Eye size={14} />
                                  Lihat Detail
                                </button>
                              </td>
                            </tr>
                          ))
                        )}
                      </tbody>
                    </table>
                  </div>

                  {appsPage && appsPage.total_pages > 1 && (
                    <div
                      style={{
                        display: 'flex',
                        justifyContent: 'space-between',
                        alignItems: 'center',
                        marginTop: '1rem',
                        fontSize: '0.85rem',
                      }}
                    >
                      <span>
                        Halaman {appsPage.page + 1} dari {appsPage.total_pages} ({appsPage.total_elements} data)
                      </span>
                      <div style={{ display: 'flex', gap: '0.45rem' }}>
                        <button
                          type="button"
                          className="btn btn-outline btn-sm"
                          disabled={page === 0}
                          onClick={() => setPage((p) => Math.max(0, p - 1))}
                        >
                          Sebelumnya
                        </button>
                        <button
                          type="button"
                          className="btn btn-outline btn-sm"
                          disabled={page + 1 >= appsPage.total_pages}
                          onClick={() => setPage((p) => p + 1)}
                        >
                          Berikutnya
                        </button>
                      </div>
                    </div>
                  )}
                </div>
              )}

              {/* RAFAK & ARSIP */}
              {activeNav === 'rafak' && (
                <div className="card">
                  <div className="table-wrap">
                    <table>
                      <thead>
                        <tr>
                          <th>Kode Aplikasi</th>
                          <th>Catin Pria</th>
                          <th>Catin Wanita</th>
                          <th>Status</th>
                          <th>Aksi</th>
                        </tr>
                      </thead>
                      <tbody>
                        {doneApps.length === 0 ? (
                          <tr>
                            <td colSpan={5} style={{ textAlign: 'center', color: 'var(--text-soft)', padding: '2rem' }}>
                              Belum ada pengajuan berstatus Selesai.
                            </td>
                          </tr>
                        ) : (
                          doneApps.map((item) => (
                            <tr key={item.application_id}>
                              <td>
                                <code>{item.application_code || item.application_id.slice(0, 8)}</code>
                              </td>
                              <td>
                                <strong>
                                  {item.groom?.first_name} {item.groom?.last_name}
                                </strong>
                              </td>
                              <td>
                                <strong>
                                  {item.bride?.first_name} {item.bride?.last_name}
                                </strong>
                              </td>
                              <td>{renderStatusBadge(item.status)}</td>
                              <td>
                                <div style={{ display: 'flex', gap: '0.4rem', flexWrap: 'wrap' }}>
                                  <button
                                    type="button"
                                    className="btn btn-outline btn-sm"
                                    onClick={() => handleInspect(item.application_id)}
                                  >
                                    <Eye size={14} />
                                    Lihat Detail
                                  </button>
                                  <button
                                    type="button"
                                    className="btn btn-primary btn-sm"
                                    onClick={() => setRafakTargetId(item.application_id)}
                                  >
                                    <CalendarClock size={14} />
                                    Jadwalkan Rafak
                                  </button>
                                  <button
                                    type="button"
                                    className="btn btn-outline btn-sm"
                                    onClick={() => handleDownload(item.application_id)}
                                  >
                                    <Download size={14} />
                                    Unduh ZIP
                                  </button>
                                </div>
                              </td>
                            </tr>
                          ))
                        )}
                      </tbody>
                    </table>
                  </div>
                </div>
              )}
            </>
          )}
        </div>
      </div>

      {/* MODAL DETAIL PRE-ENTRY (ACTION HANYA DI DALAM DETAIL) */}
      {selectedPreserve && (
        <div className="modal-backdrop" onClick={() => setSelectedPreserve(null)}>
          <div className="modal" style={{ maxWidth: 640 }} onClick={(e) => e.stopPropagation()}>
            <div
              style={{
                display: 'flex',
                justifyContent: 'space-between',
                alignItems: 'center',
                marginBottom: '1rem',
              }}
            >
              <div>
                <h3 style={{ margin: 0 }}>Detail Pre-Entry</h3>
                <div style={{ fontSize: '0.82rem', color: 'var(--text-soft)' }}>
                  Kode Preserve: <code>{selectedPreserve.preserve_code || selectedPreserve.preserve_id}</code>
                </div>
              </div>
              <button
                type="button"
                className="btn btn-outline btn-sm"
                onClick={() => setSelectedPreserve(null)}
              >
                <X size={15} />
                Tutup
              </button>
            </div>

            <div className="kv-grid-2" style={{ marginBottom: '0.75rem' }}>
              <div className="kv-item">
                <div className="kv-label">Nama Catin Pria</div>
                <div className="kv-value">{selectedPreserve.groom_name}</div>
              </div>
              <div className="kv-item">
                <div className="kv-label">NIK Catin Pria</div>
                <div className="kv-value" style={{ fontFamily: 'monospace' }}>
                  {selectedPreserve.groom_identity_id}
                </div>
              </div>
              <div className="kv-item">
                <div className="kv-label">Nama Catin Wanita</div>
                <div className="kv-value">{selectedPreserve.bride_name}</div>
              </div>
              <div className="kv-item">
                <div className="kv-label">NIK Catin Wanita</div>
                <div className="kv-value" style={{ fontFamily: 'monospace' }}>
                  {selectedPreserve.bride_identity_id}
                </div>
              </div>
            </div>

            <div className="kv-grid" style={{ marginBottom: '1rem' }}>
              <div className="kv-item">
                <div className="kv-label">Desa Verifikasi</div>
                <div className="kv-value">{selectedPreserve.first_village_code}</div>
              </div>
              <div className="kv-item">
                <div className="kv-label">Lokasi Akad</div>
                <div className="kv-value">
                  {labelOf(LOCATION_LABEL, selectedPreserve.location_type)}
                </div>
              </div>
              <div className="kv-item">
                <div className="kv-label">Kontak Telegram</div>
                <div className="kv-value">{selectedPreserve.telegram_contact}</div>
              </div>
              <div className="kv-item">
                <div className="kv-label">Status</div>
                <div className="kv-value">{renderStatusBadge(selectedPreserve.status)}</div>
              </div>
              {selectedPreserve.process_mode && (
                <div className="kv-item">
                  <div className="kv-label">Mode Layanan</div>
                  <div className="kv-value">
                    {labelOf(PROCESS_MODE_LABEL, selectedPreserve.process_mode)}
                  </div>
                </div>
              )}
              {selectedPreserve.temp_username && (
                <div className="kv-item">
                  <div className="kv-label">Username Sementara</div>
                  <div className="kv-value">
                    <code>{selectedPreserve.temp_username}</code>
                  </div>
                </div>
              )}
            </div>

            {selectedPreserve.status === 'PENDING_VISIT' && (
              <div
                style={{
                  borderTop: '1px solid var(--border)',
                  paddingTop: '1rem',
                  display: 'flex',
                  flexDirection: 'column',
                  gap: '0.85rem',
                }}
              >
                <div className="field">
                  <label>Pilih Mode Layanan Pendaftaran</label>
                  <select
                    value={preserveMode}
                    onChange={(e) => setPreserveMode(e.target.value as ProcessMode)}
                  >
                    <option value="SINGLE">Layanan Lokal (Single)</option>
                    <option value="WORKFLOW">Alur Berjenjang (Workflow + Rafak)</option>
                  </select>
                </div>

                <div style={{ display: 'flex', justifyContent: 'flex-end', gap: '0.5rem' }}>
                  <button
                    type="button"
                    className="btn btn-danger"
                    disabled={busyId === selectedPreserve.preserve_id}
                    onClick={() => handleApprovePreserve(selectedPreserve.preserve_id, false)}
                  >
                    <XCircle size={16} />
                    Tolak Kunjungan
                  </button>
                  <button
                    type="button"
                    className="btn btn-success"
                    disabled={busyId === selectedPreserve.preserve_id}
                    onClick={() => handleApprovePreserve(selectedPreserve.preserve_id, true)}
                  >
                    <CheckCircle2 size={16} />
                    Setujui &amp; Kirim Telegram
                  </button>
                </div>
              </div>
            )}
          </div>
        </div>
      )}

      {/* MODAL DETAIL PERSETUJUAN ORANG TUA (<21 TAHUN) */}
      {selectedConsent && (
        <div className="modal-backdrop" onClick={() => setSelectedConsent(null)}>
          <div className="modal" style={{ maxWidth: 620 }} onClick={(e) => e.stopPropagation()}>
            <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: '1rem' }}>
              <div>
                <h3 style={{ margin: 0 }}>Detail Persetujuan Orang Tua (&lt;21 Tahun)</h3>
                <div style={{ fontSize: '0.82rem', color: 'var(--text-soft)' }}>
                  ID Aplikasi: <code>{selectedConsent.application_id}</code>
                </div>
              </div>
              <button type="button" className="btn btn-outline btn-sm" onClick={() => setSelectedConsent(null)}>
                <X size={15} />
                Tutup
              </button>
            </div>

            <div className="kv-grid-2" style={{ marginBottom: '1rem' }}>
              <div className="kv-item">
                <div className="kv-label">Nama Calon Pengantin</div>
                <div className="kv-value">{selectedConsent.child_name}</div>
              </div>
              <div className="kv-item">
                <div className="kv-label">NIK Calon Pengantin</div>
                <div className="kv-value" style={{ fontFamily: 'monospace' }}>{selectedConsent.child_identity_id}</div>
              </div>
              <div className="kv-item">
                <div className="kv-label">Usia Saat Rencana Nikah</div>
                <div className="kv-value">{selectedConsent.child_age} tahun (&lt; 21 tahun)</div>
              </div>
              <div className="kv-item">
                <div className="kv-label">Nama Orang Tua / Wali</div>
                <div className="kv-value">{selectedConsent.parent_name}</div>
              </div>
              <div className="kv-item">
                <div className="kv-label">Desa / Kelurahan Verifikasi</div>
                <div className="kv-value">{selectedConsent.village_name || selectedConsent.village_code}</div>
              </div>
              <div className="kv-item">
                <div className="kv-label">Status</div>
                <div className="kv-value">{renderStatusBadge(selectedConsent.status)}</div>
              </div>
            </div>

            {selectedConsent.status === 'PENDING_PARENT_VISIT' && (
              <div style={{ borderTop: '1px solid var(--border)', paddingTop: '1rem' }}>
                {selectedConsent.party === 'GUARDIAN' && (
                  <div className="field" style={{ marginBottom: '0.85rem' }}>
                    <label>Upload Surat Pengantar Wali (PDF/JPG/PNG, Maks 1 MB)</label>
                    <input
                      type="file"
                      accept="image/*,application/pdf"
                      onChange={(e) => {
                        const f = e.target.files?.[0] || null;
                        if (f && f.size > 1024 * 1024) {
                          setError('Ukuran Surat Pengantar Wali maksimal 1 MB.');
                          e.target.value = '';
                          return;
                        }
                        setGuardianLetterFile(f);
                      }}
                    />
                  </div>
                )}
                <div className="field" style={{ marginBottom: '0.85rem' }}>
                  <label>Catatan Verifikasi Kehadiran</label>
                  <textarea
                    rows={2}
                    placeholder="Contoh: Wali/orang tua hadir langsung membawa KTP asli."
                    value={consentNotes}
                    onChange={(e) => setConsentNotes(e.target.value)}
                  />
                </div>
                <div style={{ display: 'flex', justifyContent: 'flex-end', gap: '0.5rem' }}>
                  <button
                    type="button"
                    className="btn btn-danger"
                    disabled={busyId === selectedConsent.id}
                    onClick={() => handleApproveConsent(selectedConsent.id, false)}
                  >
                    <XCircle size={16} />
                    Tolak
                  </button>
                  <button
                    type="button"
                    className="btn btn-success"
                    disabled={busyId === selectedConsent.id}
                    onClick={() => handleApproveConsent(selectedConsent.id, true)}
                  >
                    <CheckCircle2 size={16} />
                    Setujui Kehadiran Orang Tua
                  </button>
                </div>
              </div>
            )}
          </div>
        </div>
      )}

      {/* MODAL JADWAL RAFAK */}
      {rafakTargetId && (
        <div className="modal-backdrop" onClick={() => setRafakTargetId(null)}>
          <div className="modal" style={{ maxWidth: 520 }} onClick={(e) => e.stopPropagation()}>
            <h3 style={{ marginBottom: '0.5rem' }}>Jadwalkan Pemeriksaan Rafak</h3>
            <p style={{ fontSize: '0.85rem', color: 'var(--text-muted)', marginBottom: '1rem' }}>
              Detail jadwal Rafak akan disimpan ke tabel jadwal Rafak, tampil di halaman Cek Status,
              dan dikirim otomatis ke Telegram calon pengantin.
            </p>
            <form onSubmit={handleScheduleRafak}>
              <div className="field" style={{ marginBottom: '0.85rem' }}>
                <label>Tanggal &amp; Jam Rafak</label>
                <input
                  type="datetime-local"
                  value={rafakDatetime}
                  onChange={(e) => setRafakDatetime(e.target.value)}
                  required
                />
              </div>
              <div className="field" style={{ marginBottom: '0.85rem' }}>
                <label>Lokasi Rafak (KUA)</label>
                <input
                  value={rafakLocation}
                  onChange={(e) => setRafakLocation(e.target.value)}
                  required
                />
              </div>
              <div className="field" style={{ marginBottom: '1rem' }}>
                <label>Catatan untuk Catin</label>
                <textarea
                  rows={3}
                  value={rafakNotes}
                  onChange={(e) => setRafakNotes(e.target.value)}
                />
              </div>
              <div style={{ display: 'flex', justifyContent: 'flex-end', gap: '0.5rem' }}>
                <button
                  type="button"
                  className="btn btn-outline"
                  onClick={() => setRafakTargetId(null)}
                >
                  Batal
                </button>
                <button type="submit" className="btn btn-primary" disabled={rafakLoading}>
                  {rafakLoading ? 'Menyimpan...' : 'Simpan & Kirim Telegram'}
                </button>
              </div>
            </form>
          </div>
        </div>
      )}
    </div>
  );
}
