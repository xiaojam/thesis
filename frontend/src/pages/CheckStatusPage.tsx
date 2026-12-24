import { FormEvent, useState } from 'react';
import {
  AlertCircle,
  CalendarCheck,
  CheckCircle2,
  Clock,
  Download,
  Printer,
  Search,
  XCircle,
} from 'lucide-react';
import {
  cancelMarriageBeforeWedding,
  checkMarriageStatus,
  redownloadMarriageDocument,
  submitMarriagePaymentProof,
} from '../api/client';
import DocumentPreviewModal from '../components/DocumentPreviewModal';
import type { ApplicationMarriageStatusResponse } from '../types/marriage';

function statusBadgeClass(status: string) {
  switch (status) {
    case 'DONE':
      return 'badge badge-done';
    case 'CANCELLED':
      return 'badge badge-cancelled';
    case 'PROCESSED':
      return 'badge badge-processed';
    default:
      return 'badge badge-created';
  }
}

function roleLabel(role: string) {
  switch (role) {
    case 'REGISTRAR':
      return 'Petugas Desa (Registrar)';
    case 'HEADMAN':
      return 'Kepala Desa (Headman)';
    case 'OFFICER':
      return 'Petugas KUA (Officer)';
    case 'APPROVER':
      return 'Kepala KUA (Approver)';
    default:
      return role;
  }
}

function eventProgressLabel(st?: string) {
  switch (st) {
    case 'SCHEDULED':
      return 'Terjadwal';
    case 'ON_PROGRESS':
      return 'Sedang Berlangsung (Hari-H)';
    case 'DONE':
      return 'Selesai';
    case 'CANCELLED':
      return 'Dibatalkan';
    default:
      return 'Belum Dijadwalkan';
  }
}

function paymentStatusLabel(st?: string) {
  switch (st) {
    case 'NOT_REQUIRED':
      return 'Gratis (Di Dalam KUA)';
    case 'PENDING_UPLOAD':
      return 'Menunggu Upload Bukti Bayar & NTPN';
    case 'PENDING_VERIFICATION':
      return 'Menunggu Verifikasi Petugas';
    case 'APPROVED':
      return 'Pembayaran Disetujui';
    case 'REJECTED':
      return 'Ditolak (Silakan Upload Ulang)';
    default:
      return st || '-';
  }
}

export default function CheckStatusPage() {
  const [brideIdentityId, setBrideIdentityId] = useState('');
  const [groomIdentityId, setGroomIdentityId] = useState('');
  const [loading, setLoading] = useState(false);
  const [downloading, setDownloading] = useState(false);
  const [cancelling, setCancelling] = useState(false);
  const [showDocPreview, setShowDocPreview] = useState(false);
  const [ntpnInput, setNtpnInput] = useState('');
  const [paymentFile, setPaymentFile] = useState<File | null>(null);
  const [paymentSubmitting, setPaymentSubmitting] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [result, setResult] = useState<ApplicationMarriageStatusResponse | null>(null);

  async function handleSubmit(e: FormEvent) {
    e.preventDefault();
    setError(null);
    setNotice(null);
    setResult(null);

    if (brideIdentityId.trim().length !== 16 || groomIdentityId.trim().length !== 16) {
      setError('NIK calon pengantin wanita dan pria masing-masing harus 16 digit.');
      return;
    }

    setLoading(true);
    try {
      const res = await checkMarriageStatus(brideIdentityId.trim(), groomIdentityId.trim());
      setResult(res);
    } catch (err: any) {
      setError(err.message || 'Gagal memeriksa status pendaftaran.');
    } finally {
      setLoading(false);
    }
  }

  async function handleRedownload() {
    if (!result?.application_id) return;
    setDownloading(true);
    setError(null);
    try {
      const blob = await redownloadMarriageDocument(result.application_id);
      const url = URL.createObjectURL(blob);
      const a = document.createElement('a');
      a.href = url;
      a.download = `marriage_document_${result.application_id}.zip`;
      document.body.appendChild(a);
      a.click();
      a.remove();
      URL.revokeObjectURL(url);
    } catch (err: any) {
      setError(err.message || 'Gagal mengunduh ulang dokumen.');
    } finally {
      setDownloading(false);
    }
  }

  async function handleCancel() {
    if (!result?.application_id) return;
    if (!window.confirm('Yakin ingin membatalkan pengajuan nikah ini sebelum hari-H?')) {
      return;
    }
    setCancelling(true);
    setError(null);
    setNotice(null);
    try {
      const updated = await cancelMarriageBeforeWedding(result.application_id);
      setResult(updated);
      setNotice('Pengajuan pernikahan berhasil dibatalkan.');
    } catch (err: any) {
      setError(err.message || 'Gagal membatalkan pengajuan.');
    } finally {
      setCancelling(false);
    }
  }

  async function handlePaymentSubmit(e: FormEvent) {
    e.preventDefault();
    if (!result?.application_id) return;
    if (!ntpnInput.trim()) {
      setError('Nomor NTPN wajib diisi.');
      return;
    }
    setPaymentSubmitting(true);
    setError(null);
    setNotice(null);
    try {
      const updated = await submitMarriagePaymentProof(result.application_id, ntpnInput.trim(), paymentFile);
      setResult(updated);
      setNtpnInput('');
      setPaymentFile(null);
      setNotice('Bukti pembayaran & NTPN berhasil dikirim untuk diverifikasi petugas.');
    } catch (err: any) {
      setError(err.message || 'Gagal mengirim bukti pembayaran.');
    } finally {
      setPaymentSubmitting(false);
    }
  }

  return (
    <div style={{ maxWidth: 880, margin: '0 auto' }}>
      <div className="card">
        <h2>Cek Status &amp; Timeline Pendaftaran Nikah</h2>
        <p style={{ color: 'var(--text-muted)', fontSize: '0.92rem', marginBottom: '1.25rem' }}>
          Masukkan NIK (16 digit) calon pengantin wanita dan pria. Tidak memerlukan login — status
          dapat dipantau hingga hari-H akad nikah dan setelah selesai.
        </p>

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

        <form onSubmit={handleSubmit}>
          <div className="form-grid" style={{ marginBottom: '1.25rem' }}>
            <div className="field">
              <label>NIK Calon Pengantin Wanita (16 digit)</label>
              <input
                type="text"
                maxLength={16}
                placeholder="Contoh: 3525154101990001"
                value={brideIdentityId}
                onChange={(e) => setBrideIdentityId(e.target.value)}
                required
              />
            </div>

            <div className="field">
              <label>NIK Calon Pengantin Pria (16 digit)</label>
              <input
                type="text"
                maxLength={16}
                placeholder="Contoh: 3507091203980001"
                value={groomIdentityId}
                onChange={(e) => setGroomIdentityId(e.target.value)}
                required
              />
            </div>
          </div>

          <button type="submit" className="btn btn-primary" disabled={loading}>
            <Search size={17} />
            {loading ? 'Memeriksa...' : 'Cek Status & Timeline'}
          </button>
        </form>

        {result && (
          <div
            style={{
              marginTop: '1.5rem',
              padding: '1.35rem',
              borderRadius: '12px',
              background: 'var(--surface-muted)',
              border: '1px solid var(--border)',
            }}
          >
            <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', flexWrap: 'wrap', gap: '0.75rem', marginBottom: '1rem' }}>
              <div>
                <div style={{ fontSize: '0.78rem', color: 'var(--text-muted)' }}>
                  Mode: <strong>{result.process_mode || 'WORKFLOW'}</strong>
                </div>
                <h3 style={{ margin: 0 }}>
                  {result.bride_name} &amp; {result.groom_name}
                </h3>
              </div>
              <span className={statusBadgeClass(result.status)}>{result.status}</span>
            </div>

            {result.marriage_datetime && (
              <div style={{ fontSize: '0.88rem', color: 'var(--text-muted)', marginBottom: '1rem', display: 'flex', gap: '0.75rem', flexWrap: 'wrap', alignItems: 'center' }}>
                <span><strong>Jadwal Akad Nikah:</strong> {result.marriage_datetime}</span>
                {result.nikah_status && (
                  <span className={statusBadgeClass(result.nikah_status)}>
                    Status Nikah: {eventProgressLabel(result.nikah_status)}
                  </span>
                )}
              </div>
            )}

            {/* PNBP Luar KUA (Upload Bukti Bayar & NTPN) */}
            {result.outside_kua && (
              <div
                className="card"
                style={{
                  marginBottom: '1rem',
                  background: result.payment_status === 'APPROVED' ? '#f0fdf4' : '#fffbeb',
                  borderColor: result.payment_status === 'APPROVED' ? '#86efac' : '#fde68a',
                }}
              >
                <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', flexWrap: 'wrap', gap: '0.5rem', marginBottom: '0.5rem' }}>
                  <strong>Pembayaran PNBP Nikah di Luar KUA (Rp 600.000)</strong>
                  <span className={statusBadgeClass(result.payment_status === 'APPROVED' ? 'DONE' : result.payment_status === 'REJECTED' ? 'CANCELLED' : 'PROCESSED')}>
                    {paymentStatusLabel(result.payment_status)}
                  </span>
                </div>
                {result.ntpn && (
                  <div style={{ fontSize: '0.86rem', marginBottom: '0.35rem' }}>
                    <strong>Kode NTPN:</strong> <code>{result.ntpn}</code>
                  </div>
                )}
                {result.payment_notes && (
                  <div style={{ fontSize: '0.84rem', color: 'var(--text-muted)', marginBottom: '0.5rem' }}>
                    <strong>Catatan Petugas:</strong> {result.payment_notes}
                  </div>
                )}
                {(result.payment_status === 'PENDING_UPLOAD' || result.payment_status === 'REJECTED') && result.status !== 'CANCELLED' && result.application_id && (
                  <form onSubmit={handlePaymentSubmit} style={{ marginTop: '0.65rem' }}>
                    <div className="form-grid" style={{ marginBottom: '0.75rem' }}>
                      <div className="field">
                        <label>Nomor NTPN</label>
                        <input
                          type="text"
                          placeholder="Masukkan kode NTPN dari bukti setor"
                          value={ntpnInput}
                          onChange={(e) => setNtpnInput(e.target.value)}
                          required
                        />
                      </div>
                      <div className="field">
                        <label>Upload Bukti Bayar (PDF/JPG/PNG, maks 1 MB)</label>
                        <input
                          type="file"
                          accept=".pdf,image/jpeg,image/png"
                          onChange={(e) => setPaymentFile(e.target.files?.[0] || null)}
                          required
                        />
                      </div>
                    </div>
                    <button type="submit" className="btn btn-primary btn-sm" disabled={paymentSubmitting}>
                      {paymentSubmitting ? 'Mengirim...' : 'Kirim Bukti Bayar & NTPN'}
                    </button>
                  </form>
                )}
              </div>
            )}

            {/* Timeline section for WORKFLOW mode */}
            {result.process_mode !== 'SINGLE' && result.timeline && result.timeline.length > 0 && (
              <div style={{ marginBottom: '1.25rem' }}>
                <h4 style={{ marginBottom: '0.5rem' }}>Timeline Persetujuan Berkas</h4>
                <div className="timeline">
                  {result.timeline.map((step, idx) => (
                    <div key={idx} className="timeline-item">
                      <div className={`timeline-dot ${step.completed ? 'done' : 'active'}`} />
                      <div style={{ fontWeight: 600, fontSize: '0.9rem' }}>
                        {roleLabel(step.role)}{' '}
                        <span style={{ fontSize: '0.78rem', color: 'var(--text-muted)', fontWeight: 500 }}>
                          ({step.workplace_code})
                        </span>
                      </div>
                      <div style={{ fontSize: '0.8rem', color: 'var(--text-muted)' }}>
                        Petugas: {step.handler_username || '-'} •{' '}
                        {step.completed ? 'Sudah disetujui' : 'Sedang menunggu persetujuan'}
                        {step.assigned_at ? ` • ${new Date(step.assigned_at).toLocaleString('id-ID')}` : ''}
                      </div>
                    </div>
                  ))}
                </div>
              </div>
            )}

            {/* Rafak schedule for WORKFLOW Muslim mode only */}
            {result.process_mode !== 'SINGLE' && result.is_muslim !== false && (
              <div
                className="card"
                style={{
                  marginBottom: '1rem',
                  background: result.rafak_datetime ? 'var(--primary-soft)' : '#fff',
                  borderColor: result.rafak_datetime ? 'var(--primary)' : 'var(--border)',
                }}
              >
                <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', gap: '0.5rem', fontWeight: 700, marginBottom: '0.4rem', flexWrap: 'wrap' }}>
                  <div style={{ display: 'flex', alignItems: 'center', gap: '0.5rem' }}>
                    {result.rafak_datetime ? (
                      <CalendarCheck size={18} color="var(--primary)" />
                    ) : (
                      <Clock size={18} color="var(--text-muted)" />
                    )}
                    <span>Jadwal Pemeriksaan Nikah (Rafak KUA)</span>
                  </div>
                  {result.rafak_status && (
                    <span className={statusBadgeClass(result.rafak_status)}>
                      {eventProgressLabel(result.rafak_status)}
                    </span>
                  )}
                </div>
                {result.rafak_datetime ? (
                  <div style={{ fontSize: '0.88rem' }}>
                    <div><strong>Waktu:</strong> {new Date(result.rafak_datetime).toLocaleString('id-ID')}</div>
                    <div><strong>Lokasi:</strong> {result.rafak_location}</div>
                    {result.rafak_notes && <div><strong>Catatan:</strong> {result.rafak_notes}</div>}
                  </div>
                ) : (
                  <div style={{ fontSize: '0.86rem', color: 'var(--text-muted)' }}>
                    {result.status === 'DONE'
                      ? 'Menunggu petugas KUA menetapkan jadwal Rafak.'
                      : 'Jadwal Rafak akan ditetapkan pada tahap akhir setelah seluruh verifikasi selesai.'}
                  </div>
                )}
              </div>
            )}

            {result.process_mode !== 'SINGLE' && result.is_muslim === false && (
              <div className="card" style={{ marginBottom: '1rem', background: '#fff' }}>
                <div style={{ fontWeight: 700, marginBottom: '0.3rem' }}>Alur Non-Muslim</div>
                <div style={{ fontSize: '0.86rem', color: 'var(--text-muted)' }}>
                  Verifikasi hanya sampai tingkat Desa (tanpa KUA dan tanpa penjadwalan Rafak).
                  Setelah berstatus <strong>DONE</strong>, silakan unduh berkas untuk pencatatan sipil (Dukcapil).
                </div>
              </div>
            )}

            {/* Actions: Redownload (DONE / SINGLE) & Cancel before Hari-H */}
            <div style={{ display: 'flex', gap: '0.65rem', flexWrap: 'wrap', paddingTop: '0.5rem' }}>
              {(result.status === 'DONE' || result.process_mode === 'SINGLE') && result.application_id && (
                <>
                  <button
                    type="button"
                    className="btn btn-primary btn-sm"
                    onClick={() => setShowDocPreview(true)}
                  >
                    <Printer size={15} />
                    Preview &amp; Print Dokumen
                  </button>
                  <button
                    type="button"
                    className="btn btn-outline btn-sm"
                    disabled={downloading}
                    onClick={handleRedownload}
                  >
                    <Download size={15} />
                    {downloading ? 'Mengunduh...' : 'Unduh ZIP'}
                  </button>
                </>
              )}

              {result.can_cancel && result.application_id && (
                <button
                  type="button"
                  className="btn btn-danger btn-sm"
                  disabled={cancelling}
                  onClick={handleCancel}
                >
                  <XCircle size={15} />
                  {cancelling ? 'Membatalkan...' : 'Batalkan Pengajuan (Sebelum Hari-H)'}
                </button>
              )}
            </div>
          </div>
        )}
      </div>

      {showDocPreview && result?.application_id && (
        <DocumentPreviewModal
          applicationId={result.application_id}
          onClose={() => setShowDocPreview(false)}
          onDownloadZip={handleRedownload}
        />
      )}
    </div>
  );
}
