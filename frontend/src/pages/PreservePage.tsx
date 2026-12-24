import { FormEvent, useState } from 'react';
import { Link } from 'react-router-dom';
import { AlertCircle, ArrowRight, CheckCircle2, MapPin, Send, ShieldAlert } from 'lucide-react';
import { createPreserve } from '../api/client';
import type { LocationType, PreserveCreateResponse } from '../types/marriage';

export default function PreservePage() {
  const [brideName, setBrideName] = useState('');
  const [brideIdentityId, setBrideIdentityId] = useState('');
  const [groomName, setGroomName] = useState('');
  const [groomIdentityId, setGroomIdentityId] = useState('');
  const [brideSubDistrictCode, setBrideSubDistrictCode] = useState('35.25.15.2013');
  const [groomSubDistrictCode, setGroomSubDistrictCode] = useState('35.07.09.2014');
  const [locationType, setLocationType] = useState<LocationType>('BRIDE_HOME');
  const [telegramContact, setTelegramContact] = useState('');
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [result, setResult] = useState<PreserveCreateResponse | null>(null);

  async function handleSubmit(e: FormEvent) {
    e.preventDefault();
    setError(null);
    setLoading(true);
    try {
      const res = await createPreserve({
        bride_name: brideName.trim(),
        bride_identity_id: brideIdentityId.trim(),
        groom_name: groomName.trim(),
        groom_identity_id: groomIdentityId.trim(),
        bride_sub_district_code: brideSubDistrictCode.trim(),
        groom_sub_district_code: groomSubDistrictCode.trim(),
        location_type: locationType,
        telegram_contact: telegramContact.trim(),
      });
      setResult(res);
    } catch (err: any) {
      setError(err.message || 'Gagal mengajukan pre-entry nikah.');
    } finally {
      setLoading(false);
    }
  }

  return (
    <div style={{ maxWidth: 760, margin: '0 auto' }}>
      <div className="card">
        <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'flex-start', flexWrap: 'wrap', gap: '0.75rem', marginBottom: '1rem' }}>
          <div>
            <h2>Pre-Entry Pendaftaran Nikah (Preserve)</h2>
            <p style={{ color: 'var(--text-muted)', fontSize: '0.9rem', margin: 0 }}>
              Ajukan pendaftaran awal sebelum mengisi formulir lengkap. Dibatasi maksimal 2 pengajuan per 5 menit per desa.
            </p>
          </div>
          <Link to="/catin/login" className="btn btn-outline btn-sm">
            Sudah punya akun 7 hari? Isi Form Nikah
            <ArrowRight size={14} />
          </Link>
        </div>

        {error && (
          <div className="alert alert-error">
            <AlertCircle size={18} />
            <span>{error}</span>
          </div>
        )}

        {result ? (
          <div style={{ padding: '1.25rem', borderRadius: '12px', background: 'var(--surface-muted)', border: '1px solid var(--border)' }}>
            <div style={{ display: 'flex', alignItems: 'center', gap: '0.5rem', color: 'var(--success)', marginBottom: '0.75rem' }}>
              <CheckCircle2 size={22} />
              <h3 style={{ margin: 0 }}>Pre-Entry Berhasil Tercatat</h3>
            </div>
            <p style={{ marginTop: 0 }}>{result.message}</p>

            {result.preserve_code && (
              <div
                style={{
                  padding: '0.85rem 1rem',
                  borderRadius: '10px',
                  background: '#ecfdf5',
                  border: '1px solid #86efac',
                  marginBottom: '1rem',
                }}
              >
                <div style={{ fontSize: '0.78rem', fontWeight: 700, color: 'var(--success)' }}>
                  KODE PRESERVE (Tunjukkan kode ini ke petugas Balai Desa)
                </div>
                <div
                  style={{
                    fontSize: '1.35rem',
                    fontWeight: 800,
                    fontFamily: 'ui-monospace, SFMono-Regular, Menlo, monospace',
                    letterSpacing: '0.06em',
                    color: '#065f46',
                  }}
                >
                  {result.preserve_code}
                </div>
              </div>
            )}

            <div className="card" style={{ marginBottom: '1rem' }}>
              <div style={{ display: 'flex', alignItems: 'center', gap: '0.5rem', fontWeight: 700, color: 'var(--primary)', marginBottom: '0.5rem' }}>
                <MapPin size={18} />
                <span>Lokasi Verifikasi Awal: {result.village_name}</span>
              </div>
              <div style={{ fontSize: '0.9rem', marginBottom: '0.4rem' }}>{result.village_address}</div>
              {result.latitude != null && result.longitude != null && (
                <div style={{ fontSize: '0.85rem', color: 'var(--text-muted)' }}>
                  Koordinat: <code>{result.latitude}, {result.longitude}</code>{' '}
                  —{' '}
                  <a
                    href={`https://www.google.com/maps?q=${result.latitude},${result.longitude}`}
                    target="_blank"
                    rel="noreferrer"
                    style={{ color: 'var(--primary)', fontWeight: 600, textDecoration: 'underline' }}
                  >
                    Buka di Google Maps
                  </a>
                </div>
              )}
            </div>

            <div style={{ fontSize: '0.85rem', color: 'var(--text-muted)', marginBottom: '1rem' }}>
              Setelah Anda datang ke Balai Desa dan disetujui petugas, link pendaftaran + username & password (berlaku 7 hari) akan dikirim ke Telegram Anda.
            </div>

            <button className="btn btn-outline btn-sm" onClick={() => setResult(null)}>
              Buat Pre-Entry Lain
            </button>
          </div>
        ) : (
          <form onSubmit={handleSubmit}>
            <div className="form-grid" style={{ marginBottom: '1rem' }}>
              <div className="field">
                <label>Nama Calon Pengantin Wanita</label>
                <input value={brideName} onChange={(e) => setBrideName(e.target.value)} placeholder="Contoh: Siti Aisyah" required />
              </div>
              <div className="field">
                <label>NIK Pengantin Wanita (16 digit)</label>
                <input maxLength={16} minLength={16} value={brideIdentityId} onChange={(e) => setBrideIdentityId(e.target.value)} placeholder="3525154101990001" required />
              </div>
              <div className="field">
                <label>Nama Calon Pengantin Pria</label>
                <input value={groomName} onChange={(e) => setGroomName(e.target.value)} placeholder="Contoh: Budi Santoso" required />
              </div>
              <div className="field">
                <label>NIK Pengantin Pria (16 digit)</label>
                <input maxLength={16} minLength={16} value={groomIdentityId} onChange={(e) => setGroomIdentityId(e.target.value)} placeholder="3507091203980001" required />
              </div>
              <div className="field">
                <label>Desa Pengantin Wanita</label>
                <select value={brideSubDistrictCode} onChange={(e) => setBrideSubDistrictCode(e.target.value)}>
                  <option value="35.25.15.2013">Desa Cangkir (35.25.15.2013)</option>
                  <option value="35.25.15.2010">Desa Tenaru (35.25.15.2010)</option>
                  <option value="35.07.09.2014">Desa Sananrejo (35.07.09.2014)</option>
                </select>
              </div>
              <div className="field">
                <label>Desa Pengantin Pria</label>
                <select value={groomSubDistrictCode} onChange={(e) => setGroomSubDistrictCode(e.target.value)}>
                  <option value="35.07.09.2014">Desa Sananrejo (35.07.09.2014)</option>
                  <option value="35.25.15.2013">Desa Cangkir (35.25.15.2013)</option>
                  <option value="35.25.15.2010">Desa Tenaru (35.25.15.2010)</option>
                </select>
              </div>
              <div className="field">
                <label>Lokasi Akad Nikah</label>
                <select value={locationType} onChange={(e) => setLocationType(e.target.value as LocationType)}>
                  <option value="BRIDE_HOME">Rumah Pengantin Wanita (Verifikasi awal di Desa Pria)</option>
                  <option value="BRIDE_KUA">KUA Pengantin Wanita (Verifikasi awal di Desa Pria)</option>
                  <option value="GROOM_HOME">Rumah Pengantin Pria (Verifikasi awal di Desa Wanita)</option>
                  <option value="GROOM_KUA">KUA Pengantin Pria (Verifikasi awal di Desa Wanita)</option>
                </select>
              </div>
              <div className="field">
                <label>Chat ID Telegram / No. Terdaftar Bot</label>
                <input
                  value={telegramContact}
                  onChange={(e) => setTelegramContact(e.target.value)}
                  placeholder="Contoh: 123456789 (cek lewat /start di bot)"
                  required
                />
              </div>
            </div>

            <div className="alert" style={{ background: 'var(--primary-soft)', color: 'var(--primary)', fontSize: '0.84rem' }}>
              <ShieldAlert size={17} />
              <span>
                Setelah mengirim pre-entry, datang ke Balai Desa yang ditunjuk. Petugas akan menyetujui dan mengirimkan link + akun (berlaku 7 hari) ke Telegram Anda.
              </span>
            </div>

            <button type="submit" className="btn btn-primary" disabled={loading}>
              <Send size={16} />
              {loading ? 'Mengirim Pre-Entry...' : 'Kirim Pre-Entry Nikah'}
            </button>
          </form>
        )}
      </div>
    </div>
  );
}
