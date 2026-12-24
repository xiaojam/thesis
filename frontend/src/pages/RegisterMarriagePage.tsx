import { FormEvent, useState } from 'react';
import { Link } from 'react-router-dom';
import { AlertCircle, CheckCircle2, ChevronLeft, ChevronRight, Download, Eye, EyeOff, KeyRound, Sparkles } from 'lucide-react';
import {
  createMarriageApplication,
  loginPreserve,
  redownloadMarriageDocument,
  uploadMarriageAttachment,
} from '../api/client';
import DocumentUploadField from '../components/DocumentUploadField';
import SignaturePad from '../components/SignaturePad';
import { STATUS_LABEL, labelOf } from '../utils/enumLabels';
import type { ParsedKtpData } from '../utils/ktpOcr';
import type {
  ApplicationCreateResponse,
  ApplicationMarriageCreateRequest,
  Gender,
  GuardianStatus,
  GuardianType,
  LocationType,
  MaritalStatus,
  ProcessMode,
  Religion,
} from '../types/marriage';

const STEPS = [
  'Pengantin Wanita',
  'Orang Tua Wanita',
  'Wali Nikah',
  'Pengantin Pria & Ortu',
  'Rencana Akad Nikah',
  'Upload Berkas & OCR',
];

const ATTACHMENT_CATEGORIES = [
  { key: 'KTP_BRIDE', label: 'KTP Pengantin Wanita', ocrTarget: 'bride' as const },
  { key: 'KTP_GROOM', label: 'KTP Pengantin Pria', ocrTarget: 'groom' as const },
  { key: 'KK_BRIDE', label: 'Kartu Keluarga (KK) Wanita' },
  { key: 'KK_GROOM', label: 'Kartu Keluarga (KK) Pria' },
  { key: 'IJAZAH_BRIDE', label: 'Ijazah Terakhir Wanita' },
  { key: 'IJAZAH_GROOM', label: 'Ijazah Terakhir Pria' },
  { key: 'PAS_FOTO_BRIDE', label: 'Pas Foto Wanita' },
  { key: 'PAS_FOTO_GROOM', label: 'Pas Foto Pria' },
  { key: 'AKTA_LAHIR_BRIDE', label: 'Akta Kelahiran Wanita' },
  { key: 'AKTA_LAHIR_GROOM', label: 'Akta Kelahiran Pria' },
  { key: 'BUKTI_BAYAR', label: 'Bukti Bayar PNBP (Luar KUA)' },
];

function createEmptyPerson(gender: Gender) {
  return {
    first_name: '',
    last_name: '',
    alias: '',
    identity_id: '',
    birth_place: '',
    birth_date: '1998-05-15',
    gender,
    job: '',
    nationality: 'Indonesia',
    religion: 'ISLAM' as Religion,
    marital_status: 'SINGLE' as MaritalStatus,
    phone_number: '',
    province_code: '35',
    province_name: 'Jawa Timur',
    city_code: '35.25',
    city_name: 'Kabupaten Gresik',
    district_code: '35.25.15',
    district_name: 'Driyorejo',
    sub_district_code: '35.25.15.2013',
    sub_district_name: 'Cangkir',
    address: '',
    rw: '001',
    rt: '001',
    zip_code: '61177',
  };
}

function createEmptyParent() {
  return {
    first_name: '',
    last_name: '',
    alias: '',
    identity_id: '',
    birth_place: '',
    birth_date: '1970-01-10',
    job: '',
    nationality: 'Indonesia',
    religion: 'ISLAM' as Religion,
    deceased: false,
    province_code: '35',
    province_name: 'Jawa Timur',
    city_code: '35.25',
    city_name: 'Kabupaten Gresik',
    district_code: '35.25.15',
    district_name: 'Driyorejo',
    sub_district_code: '35.25.15.2013',
    sub_district_name: 'Cangkir',
    address: '',
    rw: '001',
    rt: '001',
    zip_code: '61177',
  };
}

const initialForm: ApplicationMarriageCreateRequest = {
  bride: createEmptyPerson('FEMALE'),
  bride_father: createEmptyParent(),
  bride_mother: createEmptyParent(),
  groom: {
    ...createEmptyPerson('MALE'),
    city_code: '35.07',
    city_name: 'Kabupaten Malang',
    district_code: '35.07.09',
    district_name: 'Turen',
    sub_district_code: '35.07.09.2014',
    sub_district_name: 'Sananrejo',
    zip_code: '65175',
  },
  groom_father: createEmptyParent(),
  groom_mother: createEmptyParent(),
  guardian: {
    ...createEmptyPerson('MALE'),
    status: 'NASAB' as GuardianStatus,
    father_name: '',
    relationship: 'FATHER' as GuardianType,
  },
  previous_bride_partner: null,
  previous_groom_partner: null,
  process_mode: 'WORKFLOW',
  marriage: {
    datetime: '2026-12-28T09:00:00',
    dowry: 'Seperangkat Alat Sholat dan Emas 10 Gram',
    location_type: 'BRIDE_HOME' as LocationType,
    province_code: '35',
    province_name: 'Jawa Timur',
    city_code: '35.25',
    city_name: 'Kabupaten Gresik',
    district_code: '35.25.15',
    district_name: 'Driyorejo',
    sub_district_code: '35.25.15.2013',
    sub_district_name: 'Cangkir',
    address: 'Jl. Raya Cangkir No. 10',
    rw: '002',
    rt: '001',
    zip_code: '61177',
  },
};

export default function RegisterMarriagePage() {
  const [step, setStep] = useState(0);
  const [preserveVerified, setPreserveVerified] = useState(false);
  const [tempUsername, setTempUsername] = useState('');
  const [tempPassword, setTempPassword] = useState('');
  const [showTempPassword, setShowTempPassword] = useState(false);
  const [authLoading, setAuthLoading] = useState(false);
  const [authError, setAuthError] = useState<string | null>(null);
  const [form, setForm] = useState<ApplicationMarriageCreateRequest>(initialForm);
  const [attachments, setAttachments] = useState<Record<string, File | null>>({});
  const [loading, setLoading] = useState(false);
  const [downloading, setDownloading] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [created, setCreated] = useState<ApplicationCreateResponse | null>(null);
  const [ocrNotice, setOcrNotice] = useState<string | null>(null);
  const [signatureData, setSignatureData] = useState('');
  const [consentChecked, setConsentChecked] = useState(false);

  async function handlePreserveLogin(e: FormEvent) {
    e.preventDefault();
    setAuthError(null);
    setAuthLoading(true);
    try {
      const res = await loginPreserve(tempUsername.trim(), tempPassword.trim());
      const brideParts = res.bride_name.split(/\s+/);
      const groomParts = res.groom_name.split(/\s+/);
      setForm((prev) => ({
        ...prev,
        preserve_id: res.preserve_id,
        process_mode: res.process_mode,
        bride: {
          ...prev.bride,
          first_name: brideParts[0] || '',
          last_name: brideParts.slice(1).join(' '),
          identity_id: res.bride_identity_id,
          sub_district_code: res.bride_sub_district_code,
        },
        groom: {
          ...prev.groom,
          first_name: groomParts[0] || '',
          last_name: groomParts.slice(1).join(' '),
          identity_id: res.groom_identity_id,
          sub_district_code: res.groom_sub_district_code,
        },
        marriage: {
          ...prev.marriage,
          location_type: res.location_type,
        },
      }));
      setPreserveVerified(true);
    } catch (err: any) {
      setAuthError(err.message || 'Gagal memverifikasi akun pendaftaran.');
    } finally {
      setAuthLoading(false);
    }
  }

  function updateSection<K extends keyof ApplicationMarriageCreateRequest>(
    section: K,
    field: string,
    value: any
  ) {
    setForm((prev) => ({
      ...prev,
      [section]: {
        ...(prev[section] as Record<string, any>),
        [field]: value,
      },
    }));
  }

  function fillSampleData() {
    const suffix = String(Math.floor(1000 + Math.random() * 9000));
    setForm({
      ...initialForm,
      bride: {
        ...initialForm.bride,
        first_name: 'Siti',
        last_name: 'Aisyah',
        identity_id: `352515410199${suffix}`,
        birth_place: 'Gresik',
        job: 'Karyawan Swasta',
        phone_number: '081234567890',
        address: 'Jl. Raya Cangkir No. 10',
      },
      bride_father: {
        ...initialForm.bride_father,
        first_name: 'Ahmad',
        last_name: 'Hidayat',
        identity_id: `352515010170${suffix}`,
        birth_place: 'Gresik',
        job: 'Wiraswasta',
        address: 'Jl. Raya Cangkir No. 10',
      },
      bride_mother: {
        ...initialForm.bride_mother,
        first_name: 'Fatimah',
        last_name: 'Zahra',
        identity_id: `352515410173${suffix}`,
        birth_place: 'Gresik',
        job: 'Ibu Rumah Tangga',
        address: 'Jl. Raya Cangkir No. 10',
      },
      guardian: {
        ...initialForm.guardian,
        first_name: 'Ahmad',
        last_name: 'Hidayat',
        identity_id: `352515010170${suffix}`,
        birth_place: 'Gresik',
        job: 'Wiraswasta',
        father_name: 'Karsono',
        address: 'Jl. Raya Cangkir No. 10',
      },
      groom: {
        ...initialForm.groom,
        first_name: 'Budi',
        last_name: 'Santoso',
        identity_id: `350709120398${suffix}`,
        birth_place: 'Malang',
        job: 'Engineer',
        phone_number: '081298765432',
        address: 'Jl. Merdeka No. 45',
      },
      groom_father: {
        ...initialForm.groom_father,
        first_name: 'Slamet',
        last_name: 'Raharjo',
        identity_id: `350709010169${suffix}`,
        birth_place: 'Malang',
        job: 'PNS',
        address: 'Jl. Merdeka No. 45',
      },
      groom_mother: {
        ...initialForm.groom_mother,
        first_name: 'Sri',
        last_name: 'Wahyuni',
        identity_id: `350709410172${suffix}`,
        birth_place: 'Malang',
        job: 'Guru',
        address: 'Jl. Merdeka No. 45',
      },
    });
  }

  function applyKtpOcr(target: 'bride' | 'groom', parsed: ParsedKtpData) {
    setForm((prev) => {
      const person = prev[target];
      return {
        ...prev,
        [target]: {
          ...person,
          ...(parsed.nik ? { identity_id: parsed.nik } : {}),
          ...(parsed.firstName ? { first_name: parsed.firstName } : {}),
          ...(parsed.lastName ? { last_name: parsed.lastName } : {}),
          ...(parsed.birthPlace ? { birth_place: parsed.birthPlace } : {}),
          ...(parsed.birthDate ? { birth_date: parsed.birthDate } : {}),
          ...(parsed.address ? { address: parsed.address } : {}),
          ...(parsed.rt ? { rt: parsed.rt } : {}),
          ...(parsed.rw ? { rw: parsed.rw } : {}),
          ...(parsed.job ? { job: parsed.job } : {}),
        },
      };
    });
    setOcrNotice(
      `Hasil OCR KTP diterapkan ke data ${target === 'bride' ? 'Pengantin Wanita' : 'Pengantin Pria'}. Silakan periksa kembali kelengkapannya.`
    );
  }

  async function handleSubmit() {
    setError(null);
    if (!consentChecked) {
      setError('Harap centang pernyataan kebenaran data dan berkas terlebih dahulu.');
      return;
    }
    if (!signatureData) {
      setError('Harap bubuhkan tanda tangan digital terlebih dahulu.');
      return;
    }
    setLoading(true);
    try {
      const payload: ApplicationMarriageCreateRequest = {
        ...form,
        digital_signature: {
          signer_name: `${form.bride.first_name} ${form.bride.last_name} & ${form.groom.first_name} ${form.groom.last_name}`,
          signer_identifier: `${form.bride.identity_id}/${form.groom.identity_id}`,
          signature_data: signatureData,
          consent_text:
            'Saya menyatakan bahwa seluruh data dan berkas persyaratan nikah yang dikirimkan adalah benar dan dapat dipertanggungjawabkan secara hukum.',
        },
      };
      const res = await createMarriageApplication(payload);
      const filesToUpload = Object.entries(attachments).filter(([, f]) => f != null) as [string, File][];
      for (const [category, file] of filesToUpload) {
        await uploadMarriageAttachment(res.application_id, category, file);
      }
      setCreated(res);
    } catch (err: any) {
      setError(err.message || 'Gagal mengirim pendaftaran nikah.');
    } finally {
      setLoading(false);
    }
  }

  async function handleDownloadCreated() {
    if (!created?.application_id) return;
    setDownloading(true);
    setError(null);
    try {
      const blob = await redownloadMarriageDocument(created.application_id);
      const url = URL.createObjectURL(blob);
      const a = document.createElement('a');
      a.href = url;
      a.download = `marriage_document_${created.application_id}.zip`;
      document.body.appendChild(a);
      a.click();
      a.remove();
      URL.revokeObjectURL(url);
    } catch (err: any) {
      setError(err.message || 'Gagal mengunduh dokumen.');
    } finally {
      setDownloading(false);
    }
  }

  if (!preserveVerified && !created) {
    return (
      <div style={{ maxWidth: 480, margin: '1rem auto' }}>
        <div className="card">
          <h2>Masuk Formulir Pendaftaran Nikah</h2>
          <p style={{ color: 'var(--text-muted)', fontSize: '0.9rem', marginBottom: '1rem' }}>
            Masukkan username & password sementara (berlaku 7 hari) yang dikirim ke Telegram setelah
            petugas desa menyetujui Pre-Entry Anda.
          </p>
          {authError && (
            <div className="alert alert-error">
              <AlertCircle size={18} />
              <span>{authError}</span>
            </div>
          )}
          <form onSubmit={handlePreserveLogin}>
            <div className="field" style={{ marginBottom: '0.85rem' }}>
              <label>Username Pendaftaran</label>
              <input
                value={tempUsername}
                onChange={(e) => setTempUsername(e.target.value)}
                placeholder="Contoh: catin-a1b2c3"
                required
              />
            </div>
            <div className="field" style={{ marginBottom: '1.15rem' }}>
              <label>Password Sementara</label>
              <div className="password-input-wrap">
                <input
                  type={showTempPassword ? 'text' : 'password'}
                  value={tempPassword}
                  onChange={(e) => setTempPassword(e.target.value)}
                  placeholder="Masukkan password dari Telegram"
                  required
                />
                <button
                  type="button"
                  className="password-toggle-btn"
                  onClick={() => setShowTempPassword((prev) => !prev)}
                  aria-label={showTempPassword ? 'Sembunyikan password' : 'Tampilkan password'}
                  title={showTempPassword ? 'Sembunyikan password' : 'Tampilkan password'}
                >
                  {showTempPassword ? <EyeOff size={18} /> : <Eye size={18} />}
                </button>
              </div>
            </div>
            <button type="submit" className="btn btn-primary" style={{ width: '100%' }} disabled={authLoading}>
              <KeyRound size={16} />
              {authLoading ? 'Memverifikasi...' : 'Buka Formulir Nikah'}
            </button>
          </form>
          <div style={{ marginTop: '1rem', fontSize: '0.84rem', color: 'var(--text-muted)', textAlign: 'center' }}>
            Belum punya akun atau sudah kadaluarsa (&gt; 7 hari)?{' '}
            <Link to="/" style={{ color: 'var(--primary)', fontWeight: 600, textDecoration: 'underline' }}>
              Ajukan Pre-Entry (Preserve) ulang
            </Link>
          </div>
        </div>
      </div>
    );
  }

  if (created) {
    return (
      <div style={{ maxWidth: 680, margin: '0 auto' }}>
        <div className="card">
          <div style={{ display: 'flex', alignItems: 'center', gap: '0.6rem', color: 'var(--success)', marginBottom: '0.75rem' }}>
            <CheckCircle2 size={26} />
            <h2 style={{ margin: 0 }}>Pendaftaran Nikah Berhasil Dikirim!</h2>
          </div>
          <p style={{ color: 'var(--text-muted)' }}>
            Workflow persetujuan pernikahan telah dimulai di Temporal.io. Simpan informasi berikut
            untuk melacak status pengajuan Anda:
          </p>
          <div
            style={{
              background: 'var(--surface-muted)',
              padding: '1rem',
              borderRadius: '10px',
              border: '1px solid var(--border)',
              marginBottom: '1.25rem',
            }}
          >
            <div>
              <strong>Kode Aplikasi:</strong> <code>{created.application_code || created.application_id}</code>
            </div>
            {created.preserve_code && (
              <div>
                <strong>Kode Preserve:</strong> <code>{created.preserve_code}</code>
              </div>
            )}
            {created.process_id && (
              <div>
                <strong>ID Proses Workflow:</strong> <code>{created.process_id}</code>
              </div>
            )}
            <div>
              <strong>Status:</strong>{' '}
              <span className="badge badge-processed">{labelOf(STATUS_LABEL, created.status)}</span>
            </div>
          </div>

          {created.status === 'WAITING_PARENT_APPROVAL' && created.parent_consents && created.parent_consents.length > 0 && (
            <div
              style={{
                background: '#fef3c7',
                border: '1px solid #f59e0b',
                borderRadius: '10px',
                padding: '1rem',
                marginBottom: '1.25rem',
                color: '#78350f',
              }}
            >
              <strong style={{ display: 'block', marginBottom: '0.5rem' }}>
                Perlu Persetujuan Orang Tua / Wali (Usia di Bawah 21 Tahun)
              </strong>
              <p style={{ margin: '0 0 0.65rem 0', fontSize: '0.88rem' }}>
                Karena terdapat calon pengantin berusia di bawah 21 tahun, pendaftaran menunggu
                verifikasi langsung dari orang tua/wali di Balai Desa/Kelurahan domisili berikut:
              </p>
              <div style={{ display: 'flex', flexDirection: 'column', gap: '0.5rem' }}>
                {created.parent_consents.map((pc) => (
                  <div
                    key={pc.id}
                    style={{
                      background: '#fffbeb',
                      border: '1px solid #fcd34d',
                      borderRadius: '8px',
                      padding: '0.65rem 0.85rem',
                      fontSize: '0.86rem',
                    }}
                  >
                    {pc.party === 'GUARDIAN' ? (
                      <>
                        Wali nikah (<strong>{pc.parent_name}</strong>) memiliki alamat KTP di luar desa
                        calon pengantin wanita. Mohon wali datang ke{' '}
                        <strong>
                          Balai Desa/Kelurahan {pc.village_name || pc.village_code}
                        </strong>{' '}
                        (Kode Wilayah: <code>{pc.village_code}</code>) untuk persetujuan &amp; pengunggahan
                        Surat Pengantar Wali.
                      </>
                    ) : (
                      <>
                        Tolong orang tua/wali (<strong>{pc.parent_name}</strong>) dari calon pengantin{' '}
                        <strong>{pc.child_name}</strong> (usia {pc.child_age} tahun) datang ke{' '}
                        <strong>
                          Balai Desa/Kelurahan {pc.village_name || pc.village_code}
                        </strong>{' '}
                        (Kode Wilayah: <code>{pc.village_code}</code>) untuk memberikan persetujuan.
                      </>
                    )}
                  </div>
                ))}
              </div>
            </div>
          )}
          <div style={{ display: 'flex', gap: '0.65rem', flexWrap: 'wrap' }}>
            {created.status === 'DONE' && (
              <button
                className="btn btn-primary"
                disabled={downloading}
                onClick={handleDownloadCreated}
              >
                <Download size={16} />
                {downloading ? 'Mengunduh...' : 'Unduh Dokumen Nikah (ZIP)'}
              </button>
            )}
            <button
              className="btn btn-outline"
              onClick={() => {
                setCreated(null);
                setAttachments({});
                setStep(0);
              }}
            >
              Buat Pengajuan Baru
            </button>
          </div>
        </div>
      </div>
    );
  }

  return (
    <div>
      <div
        style={{
          display: 'flex',
          justifyContent: 'space-between',
          alignItems: 'center',
          flexWrap: 'wrap',
          gap: '1rem',
          marginBottom: '1rem',
        }}
      >
        <div>
          <h2>Formulir Pendaftaran Nikah</h2>
          <p style={{ color: 'var(--text-muted)', margin: 0, fontSize: '0.9rem' }}>
            Lengkapi data calon pengantin, orang tua, wali nikah, dan jadwal akad nikah.
          </p>
        </div>
        <div style={{ display: 'flex', gap: '0.5rem', flexWrap: 'wrap', alignItems: 'center' }}>
          <select
            value={form.process_mode || 'WORKFLOW'}
            onChange={(e) =>
              setForm((prev) => ({ ...prev, process_mode: e.target.value as ProcessMode }))
            }
            style={{
              padding: '0.45rem 0.75rem',
              borderRadius: '8px',
              border: '1px solid var(--border)',
              fontSize: '0.85rem',
              fontWeight: 600,
            }}
          >
            <option value="WORKFLOW">Mode Alur Lengkap (Temporal.io)</option>
            <option value="SINGLE">Mode Layanan Tunggal / Lokal Offline</option>
          </select>
          <button type="button" className="btn btn-outline btn-sm" onClick={fillSampleData}>
            <Sparkles size={15} />
            Isi Data Contoh
          </button>
        </div>
      </div>

      <div className="stepper">
        {STEPS.map((label, idx) => (
          <button
            key={label}
            type="button"
            onClick={() => setStep(idx)}
            className={`step-pill ${idx === step ? 'active' : idx < step ? 'done' : ''}`}
          >
            <span>{idx + 1}.</span>
            <span>{label}</span>
          </button>
        ))}
      </div>

      {error && (
        <div className="alert alert-error">
          <AlertCircle size={18} />
          <span>{error}</span>
        </div>
      )}

      <div className="card">
        {step === 0 && (
          <div>
            <h3>Data Calon Pengantin Wanita</h3>
            <div className="form-grid">
              <div className="field">
                <label>Nama Depan</label>
                <input value={form.bride.first_name} onChange={(e) => updateSection('bride', 'first_name', e.target.value)} />
              </div>
              <div className="field">
                <label>Nama Belakang</label>
                <input value={form.bride.last_name} onChange={(e) => updateSection('bride', 'last_name', e.target.value)} />
              </div>
              <div className="field">
                <label>NIK (16 Digit)</label>
                <input maxLength={16} value={form.bride.identity_id} onChange={(e) => updateSection('bride', 'identity_id', e.target.value)} />
              </div>
              <div className="field">
                <label>Tempat Lahir</label>
                <input value={form.bride.birth_place} onChange={(e) => updateSection('bride', 'birth_place', e.target.value)} />
              </div>
              <div className="field">
                <label>Tanggal Lahir</label>
                <input type="date" value={form.bride.birth_date} onChange={(e) => updateSection('bride', 'birth_date', e.target.value)} />
              </div>
              <div className="field">
                <label>Agama</label>
                <select value={form.bride.religion} onChange={(e) => updateSection('bride', 'religion', e.target.value)}>
                  <option value="ISLAM">Islam</option>
                  <option value="CHRISTIAN">Protestan</option>
                  <option value="CATHOLIC">Katolik</option>
                  <option value="HINDU">Hindu</option>
                  <option value="BUDDHA">Buddha</option>
                  <option value="KONG_HU_CHU">Konghucu</option>
                </select>
              </div>
              <div className="field">
                <label>Status Perkawinan</label>
                <select value={form.bride.marital_status} onChange={(e) => updateSection('bride', 'marital_status', e.target.value)}>
                  <option value="SINGLE">Perawan / Belum Kawin</option>
                  <option value="DIVORCE">Janda (Cerai Hidup)</option>
                  <option value="WIDOWED">Janda (Cerai Mati)</option>
                </select>
              </div>
              <div className="field">
                <label>Pekerjaan</label>
                <input value={form.bride.job} onChange={(e) => updateSection('bride', 'job', e.target.value)} />
              </div>
              <div className="field">
                <label>No. Telepon</label>
                <input value={form.bride.phone_number} onChange={(e) => updateSection('bride', 'phone_number', e.target.value)} />
              </div>
              <div className="field">
                <label>Kode Desa/Kelurahan</label>
                <input value={form.bride.sub_district_code} onChange={(e) => updateSection('bride', 'sub_district_code', e.target.value)} />
              </div>
              <div className="field">
                <label>Nama Desa/Kelurahan</label>
                <input value={form.bride.sub_district_name} onChange={(e) => updateSection('bride', 'sub_district_name', e.target.value)} />
              </div>
              <div className="field">
                <label>Alamat Lengkap</label>
                <input value={form.bride.address} onChange={(e) => updateSection('bride', 'address', e.target.value)} />
              </div>
            </div>
          </div>
        )}

        {step === 1 && (
          <div>
            <div className="section-title" style={{ marginTop: 0 }}>Ayah Pengantin Wanita</div>
            <div className="form-grid">
              <div className="field">
                <label>Nama Depan</label>
                <input value={form.bride_father.first_name} onChange={(e) => updateSection('bride_father', 'first_name', e.target.value)} />
              </div>
              <div className="field">
                <label>Nama Belakang</label>
                <input value={form.bride_father.last_name} onChange={(e) => updateSection('bride_father', 'last_name', e.target.value)} />
              </div>
              <div className="field">
                <label>NIK (16 Digit)</label>
                <input maxLength={16} value={form.bride_father.identity_id} onChange={(e) => updateSection('bride_father', 'identity_id', e.target.value)} />
              </div>
              <div className="field">
                <label>Tempat Lahir</label>
                <input value={form.bride_father.birth_place} onChange={(e) => updateSection('bride_father', 'birth_place', e.target.value)} />
              </div>
              <div className="field">
                <label>Pekerjaan</label>
                <input value={form.bride_father.job} onChange={(e) => updateSection('bride_father', 'job', e.target.value)} />
              </div>
              <div className="field">
                <label>Alamat</label>
                <input value={form.bride_father.address} onChange={(e) => updateSection('bride_father', 'address', e.target.value)} />
              </div>
            </div>

            <div className="section-title">Ibu Pengantin Wanita</div>
            <div className="form-grid">
              <div className="field">
                <label>Nama Depan</label>
                <input value={form.bride_mother.first_name} onChange={(e) => updateSection('bride_mother', 'first_name', e.target.value)} />
              </div>
              <div className="field">
                <label>Nama Belakang</label>
                <input value={form.bride_mother.last_name} onChange={(e) => updateSection('bride_mother', 'last_name', e.target.value)} />
              </div>
              <div className="field">
                <label>NIK (16 Digit)</label>
                <input maxLength={16} value={form.bride_mother.identity_id} onChange={(e) => updateSection('bride_mother', 'identity_id', e.target.value)} />
              </div>
              <div className="field">
                <label>Tempat Lahir</label>
                <input value={form.bride_mother.birth_place} onChange={(e) => updateSection('bride_mother', 'birth_place', e.target.value)} />
              </div>
              <div className="field">
                <label>Pekerjaan</label>
                <input value={form.bride_mother.job} onChange={(e) => updateSection('bride_mother', 'job', e.target.value)} />
              </div>
              <div className="field">
                <label>Alamat</label>
                <input value={form.bride_mother.address} onChange={(e) => updateSection('bride_mother', 'address', e.target.value)} />
              </div>
            </div>
          </div>
        )}

        {step === 2 && (
          <div>
            <h3>Data Wali Nikah</h3>
            <div className="form-grid">
              <div className="field">
                <label>Nama Depan Wali</label>
                <input value={form.guardian.first_name} onChange={(e) => updateSection('guardian', 'first_name', e.target.value)} />
              </div>
              <div className="field">
                <label>Nama Belakang Wali</label>
                <input value={form.guardian.last_name} onChange={(e) => updateSection('guardian', 'last_name', e.target.value)} />
              </div>
              <div className="field">
                <label>Nama Ayah Wali</label>
                <input value={form.guardian.father_name} onChange={(e) => updateSection('guardian', 'father_name', e.target.value)} />
              </div>
              <div className="field">
                <label>NIK Wali (16 Digit)</label>
                <input maxLength={16} value={form.guardian.identity_id} onChange={(e) => updateSection('guardian', 'identity_id', e.target.value)} />
              </div>
              <div className="field">
                <label>Status Wali</label>
                <select value={form.guardian.status} onChange={(e) => updateSection('guardian', 'status', e.target.value)}>
                  <option value="NASAB">Nasab</option>
                  <option value="HAKIM">Hakim</option>
                </select>
              </div>
              <div className="field">
                <label>Hubungan</label>
                <select value={form.guardian.relationship} onChange={(e) => updateSection('guardian', 'relationship', e.target.value)}>
                  <option value="FATHER">Ayah Kandung</option>
                  <option value="GRANDFATHER">Kakek</option>
                  <option value="BROTHER">Saudara Laki-laki</option>
                  <option value="UNCLE">Paman</option>
                  <option value="JUDGE">Hakim</option>
                </select>
              </div>
              <div className="field">
                <label>Tempat Lahir</label>
                <input value={form.guardian.birth_place} onChange={(e) => updateSection('guardian', 'birth_place', e.target.value)} />
              </div>
              <div className="field">
                <label>Alamat</label>
                <input value={form.guardian.address} onChange={(e) => updateSection('guardian', 'address', e.target.value)} />
              </div>
            </div>
          </div>
        )}

        {step === 3 && (
          <div>
            <h3>Data Calon Pengantin Pria</h3>
            <div className="form-grid">
              <div className="field">
                <label>Nama Depan</label>
                <input value={form.groom.first_name} onChange={(e) => updateSection('groom', 'first_name', e.target.value)} />
              </div>
              <div className="field">
                <label>Nama Belakang</label>
                <input value={form.groom.last_name} onChange={(e) => updateSection('groom', 'last_name', e.target.value)} />
              </div>
              <div className="field">
                <label>NIK (16 Digit)</label>
                <input maxLength={16} value={form.groom.identity_id} onChange={(e) => updateSection('groom', 'identity_id', e.target.value)} />
              </div>
              <div className="field">
                <label>Tempat Lahir</label>
                <input value={form.groom.birth_place} onChange={(e) => updateSection('groom', 'birth_place', e.target.value)} />
              </div>
              <div className="field">
                <label>Tanggal Lahir</label>
                <input type="date" value={form.groom.birth_date} onChange={(e) => updateSection('groom', 'birth_date', e.target.value)} />
              </div>
              <div className="field">
                <label>Agama</label>
                <select value={form.groom.religion} onChange={(e) => updateSection('groom', 'religion', e.target.value)}>
                  <option value="ISLAM">Islam</option>
                  <option value="CHRISTIAN">Protestan</option>
                  <option value="CATHOLIC">Katolik</option>
                  <option value="HINDU">Hindu</option>
                  <option value="BUDDHA">Buddha</option>
                  <option value="KONG_HU_CHU">Konghucu</option>
                </select>
              </div>
              <div className="field">
                <label>Pekerjaan</label>
                <input value={form.groom.job} onChange={(e) => updateSection('groom', 'job', e.target.value)} />
              </div>
              <div className="field">
                <label>Kode Desa/Kelurahan</label>
                <input value={form.groom.sub_district_code} onChange={(e) => updateSection('groom', 'sub_district_code', e.target.value)} />
              </div>
              <div className="field">
                <label>Nama Desa/Kelurahan</label>
                <input value={form.groom.sub_district_name} onChange={(e) => updateSection('groom', 'sub_district_name', e.target.value)} />
              </div>
              <div className="field">
                <label>Alamat Lengkap</label>
                <input value={form.groom.address} onChange={(e) => updateSection('groom', 'address', e.target.value)} />
              </div>
            </div>

            <div className="section-title">Ayah & Ibu Pengantin Pria</div>
            <div className="form-grid">
              <div className="field">
                <label>Nama Depan Ayah</label>
                <input value={form.groom_father.first_name} onChange={(e) => updateSection('groom_father', 'first_name', e.target.value)} />
              </div>
              <div className="field">
                <label>Nama Belakang Ayah</label>
                <input value={form.groom_father.last_name} onChange={(e) => updateSection('groom_father', 'last_name', e.target.value)} />
              </div>
              <div className="field">
                <label>NIK Ayah (16 Digit)</label>
                <input maxLength={16} value={form.groom_father.identity_id} onChange={(e) => updateSection('groom_father', 'identity_id', e.target.value)} />
              </div>
              <div className="field">
                <label>Nama Depan Ibu</label>
                <input value={form.groom_mother.first_name} onChange={(e) => updateSection('groom_mother', 'first_name', e.target.value)} />
              </div>
              <div className="field">
                <label>Nama Belakang Ibu</label>
                <input value={form.groom_mother.last_name} onChange={(e) => updateSection('groom_mother', 'last_name', e.target.value)} />
              </div>
              <div className="field">
                <label>NIK Ibu (16 Digit)</label>
                <input maxLength={16} value={form.groom_mother.identity_id} onChange={(e) => updateSection('groom_mother', 'identity_id', e.target.value)} />
              </div>
            </div>
          </div>
        )}

        {step === 4 && (
          <div>
            <h3>Rencana Akad Nikah</h3>
            <div className="form-grid">
              <div className="field">
                <label>Tanggal & Waktu Akad</label>
                <input
                  type="datetime-local"
                  value={form.marriage.datetime.slice(0, 16)}
                  onChange={(e) => updateSection('marriage', 'datetime', `${e.target.value}:00`)}
                />
              </div>
              <div className="field">
                <label>Lokasi Akad</label>
                <select value={form.marriage.location_type} onChange={(e) => updateSection('marriage', 'location_type', e.target.value)}>
                  <option value="BRIDE_HOME">Rumah Pengantin Wanita (Luar KUA)</option>
                  <option value="BRIDE_KUA">KUA Pengantin Wanita (Di Dalam KUA)</option>
                  <option value="GROOM_HOME">Rumah Pengantin Pria (Luar KUA)</option>
                  <option value="GROOM_KUA">KUA Pengantin Pria (Di Dalam KUA)</option>
                  <option value="OTHER">Lokasi Lain / Gedung / Masjid (Luar KUA)</option>
                </select>
              </div>
              {form.marriage.location_type !== 'BRIDE_KUA' && form.marriage.location_type !== 'GROOM_KUA' && (
                <div className="field">
                  <label>Nomor NTPN (PNBP Luar KUA - Opsional saat daftar)</label>
                  <input
                    placeholder="Contoh: 1234567890ABCDEF (bisa disusulkan di Cek Status)"
                    value={(form.marriage as any).ntpn || ''}
                    onChange={(e) => updateSection('marriage', 'ntpn', e.target.value)}
                  />
                </div>
              )}
              <div className="field">
                <label>Mahar</label>
                <input value={form.marriage.dowry} onChange={(e) => updateSection('marriage', 'dowry', e.target.value)} />
              </div>
              <div className="field">
                <label>Alamat Lokasi Akad</label>
                <input value={form.marriage.address} onChange={(e) => updateSection('marriage', 'address', e.target.value)} />
              </div>
              <div className="field">
                <label>Kecamatan</label>
                <input value={form.marriage.district_name} onChange={(e) => updateSection('marriage', 'district_name', e.target.value)} />
              </div>
              <div className="field">
                <label>Kabupaten / Kota</label>
                <input value={form.marriage.city_name} onChange={(e) => updateSection('marriage', 'city_name', e.target.value)} />
              </div>
            </div>
          </div>
        )}

        {step === 5 && (
          <div>
            <h3>Upload Berkas Persyaratan & Scan KTP (OCR)</h3>
            <p style={{ color: 'var(--text-muted)', fontSize: '0.88rem', marginBottom: '1rem' }}>
              Unggah berkas pendukung (KTP, KK, Ijazah, Pas Foto, Akta Kelahiran). Preview langsung
              tampil di atas kolom upload, dan KTP dapat dipindai otomatis dengan OCR.
            </p>
            {ocrNotice && (
              <div className="alert alert-success">
                <CheckCircle2 size={18} />
                <span>{ocrNotice}</span>
              </div>
            )}
            <div className="grid-2">
              {ATTACHMENT_CATEGORIES.map((cat) => (
                <DocumentUploadField
                  key={cat.key}
                  label={cat.label}
                  category={cat.key}
                  file={attachments[cat.key] || null}
                  onChange={(f) => setAttachments((prev) => ({ ...prev, [cat.key]: f }))}
                  enableKtpOcr={Boolean(cat.ocrTarget)}
                  onOcrResult={
                    cat.ocrTarget ? (parsed) => applyKtpOcr(cat.ocrTarget!, parsed) : undefined
                  }
                />
              ))}
            </div>

            <div style={{ marginTop: '1.5rem', display: 'flex', flexDirection: 'column', gap: '0.9rem' }}>
              <SignaturePad value={signatureData} onChange={setSignatureData} />
              <label
                style={{
                  display: 'flex',
                  alignItems: 'flex-start',
                  gap: '0.55rem',
                  fontSize: '0.86rem',
                  cursor: 'pointer',
                  background: 'var(--surface-muted)',
                  padding: '0.75rem 0.9rem',
                  borderRadius: 8,
                  border: '1px solid var(--border)',
                }}
              >
                <input
                  type="checkbox"
                  checked={consentChecked}
                  onChange={(e) => setConsentChecked(e.target.checked)}
                  style={{ width: 'auto', marginTop: 3 }}
                />
                <span>
                  Saya menyatakan bahwa seluruh data calon pengantin, orang tua/wali, rencana akad,
                  serta berkas yang diunggah adalah benar dan siap ditandatangani secara digital.
                </span>
              </label>
            </div>
          </div>
        )}

        <div
          style={{
            display: 'flex',
            justifyContent: 'space-between',
            marginTop: '1.5rem',
            paddingTop: '1rem',
            borderTop: '1px solid var(--border)',
          }}
        >
          <button
            type="button"
            className="btn btn-outline"
            disabled={step === 0}
            onClick={() => setStep((s) => s - 1)}
          >
            <ChevronLeft size={16} />
            Sebelumnya
          </button>

          {step < STEPS.length - 1 ? (
            <button
              type="button"
              className="btn btn-primary"
              onClick={() => setStep((s) => s + 1)}
            >
              Berikutnya
              <ChevronRight size={16} />
            </button>
          ) : (
            <button
              type="button"
              className="btn btn-primary"
              disabled={loading}
              onClick={handleSubmit}
            >
              <CheckCircle2 size={16} />
              {loading ? 'Mengirim...' : 'Kirim Pendaftaran Nikah'}
            </button>
          )}
        </div>
      </div>
    </div>
  );
}
