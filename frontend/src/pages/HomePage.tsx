import { Link } from 'react-router-dom';
import {
  ArrowRight,
  CalendarCheck,
  CheckCircle2,
  ClipboardList,
  FileCheck2,
  MapPin,
  Search,
  ShieldCheck,
  UploadCloud,
  Workflow,
} from 'lucide-react';

export default function HomePage() {
  return (
    <div style={{ display: 'flex', flexDirection: 'column', gap: '2rem' }}>
      <section className="hero" style={{ marginBottom: 0 }}>
        <div className="hero-badge">
          <Workflow size={15} />
          <span>Sistem Pendaftaran Nikah Terpadu • Temporal.io + Mode Lokal</span>
        </div>
        <h1>Layanan Pendaftaran Pernikahan Resmi</h1>
        <p style={{ maxWidth: 760, fontSize: '1.02rem' }}>
          Ajukan pendaftaran awal (Pre-Entry) secara online, verifikasi kehadiran di Balai Desa,
          unggah berkas persyaratan dengan preview &amp; OCR KTP, serta pantau progres persetujuan
          hingga jadwal pemeriksaan nikah (Rafak) dan hari-H akad.
        </p>
        <div className="hero-actions">
          <Link to="/preserve" className="btn btn-white">
            <ClipboardList size={17} />
            Ajukan Pre-Entry Nikah
            <ArrowRight size={16} />
          </Link>
          <Link to="/status" className="btn btn-outline-white">
            <Search size={17} />
            Cek Status &amp; Timeline
          </Link>
        </div>
      </section>

      <section className="card">
        <h2 style={{ marginBottom: '0.35rem' }}>Panduan Pendaftaran Nikah</h2>
        <p style={{ color: 'var(--text-muted)', marginTop: 0, marginBottom: '1.5rem' }}>
          Ikuti 5 langkah berikut untuk menyelesaikan pendaftaran pernikahan Anda secara resmi:
        </p>
        <div className="grid-3">
          <div style={{ padding: '1rem', borderRadius: '10px', background: 'var(--surface-muted)', border: '1px solid var(--border)' }}>
            <div style={{ color: 'var(--primary)', marginBottom: '0.5rem' }}><ClipboardList size={22} /></div>
            <h4>1. Pre-Entry (Preserve)</h4>
            <p style={{ fontSize: '0.88rem', color: 'var(--text-muted)', margin: 0 }}>
              Klik menu <strong>Pre-Entry Nikah</strong>, isi data awal pasangan dan Chat ID Telegram. Sistem menampilkan alamat &amp; koordinat Balai Desa tujuan.
            </p>
          </div>
          <div style={{ padding: '1rem', borderRadius: '10px', background: 'var(--surface-muted)', border: '1px solid var(--border)' }}>
            <div style={{ color: 'var(--primary)', marginBottom: '0.5rem' }}><MapPin size={22} /></div>
            <h4>2. Kunjungan Balai Desa</h4>
            <p style={{ fontSize: '0.88rem', color: 'var(--text-muted)', margin: 0 }}>
              Datang ke Balai Desa yang ditunjuk. Petugas desa menyetujui Pre-Entry dan mengirimkan link pendaftaran + akun sementara (berlaku 7 hari) ke Telegram Anda.
            </p>
          </div>
          <div style={{ padding: '1rem', borderRadius: '10px', background: 'var(--surface-muted)', border: '1px solid var(--border)' }}>
            <div style={{ color: 'var(--primary)', marginBottom: '0.5rem' }}><UploadCloud size={22} /></div>
            <h4>3. Isi Form &amp; Upload Berkas</h4>
            <p style={{ fontSize: '0.88rem', color: 'var(--text-muted)', margin: 0 }}>
              Masuk lewat link Telegram, lengkapi data calon pengantin, orang tua, wali, dan unggah berkas (KTP dengan OCR, KK, Ijazah, Pas Foto, Akta Lahir).
            </p>
          </div>
          <div style={{ padding: '1rem', borderRadius: '10px', background: 'var(--surface-muted)', border: '1px solid var(--border)' }}>
            <div style={{ color: 'var(--primary)', marginBottom: '0.5rem' }}><ShieldCheck size={22} /></div>
            <h4>4. Verifikasi Berjenjang</h4>
            <p style={{ fontSize: '0.88rem', color: 'var(--text-muted)', margin: 0 }}>
              Pada mode <strong>Workflow</strong>: pasangan Muslim diproses Desa 1 → KUA 1 → Desa 2 → KUA 2; pasangan Non-Muslim berhenti di Desa 2 (tanpa KUA). Mode <strong>Single</strong> langsung selesai untuk ambil berkas.
            </p>
          </div>
          <div style={{ padding: '1rem', borderRadius: '10px', background: 'var(--surface-muted)', border: '1px solid var(--border)' }}>
            <div style={{ color: 'var(--primary)', marginBottom: '0.5rem' }}><CalendarCheck size={22} /></div>
            <h4>5. Penjadwalan Rafak (Muslim) &amp; Hari-H</h4>
            <p style={{ fontSize: '0.88rem', color: 'var(--text-muted)', margin: 0 }}>
              Khusus pasangan Muslim pada mode Workflow, KUA menjadwalkan <strong>Rafak</strong> dan mengirim detailnya ke Telegram. Status &amp; pembatalan sebelum hari-H dapat dipantau di <strong>Cek Status</strong>.
            </p>
          </div>
        </div>
      </section>

      <div className="grid-2">
        <section className="card">
          <div style={{ display: 'flex', alignItems: 'center', gap: '0.5rem', color: 'var(--primary)', marginBottom: '0.5rem' }}>
            <FileCheck2 size={22} />
            <h3 style={{ margin: 0 }}>Berkas Persyaratan yang Perlu Disiapkan</h3>
          </div>
          <ul style={{ margin: '0.75rem 0 0', paddingLeft: '1.25rem', color: 'var(--text-muted)', fontSize: '0.92rem', lineHeight: 1.75 }}>
            <li><strong>KTP</strong> Calon Pengantin Wanita &amp; Pria (mendukung Scan OCR otomatis)</li>
            <li><strong>Kartu Keluarga (KK)</strong> Calon Pengantin Wanita &amp; Pria</li>
            <li><strong>Ijazah Terakhir</strong> Calon Pengantin Wanita &amp; Pria</li>
            <li><strong>Pas Foto</strong> Calon Pengantin Wanita &amp; Pria</li>
            <li><strong>Akta Kelahiran</strong> Calon Pengantin Wanita &amp; Pria</li>
          </ul>
        </section>

        <section className="card">
          <div style={{ display: 'flex', alignItems: 'center', gap: '0.5rem', color: 'var(--primary)', marginBottom: '0.5rem' }}>
            <CheckCircle2 size={22} />
            <h3 style={{ margin: 0 }}>Dua Mode Layanan Fleksibel</h3>
          </div>
          <div style={{ display: 'flex', flexDirection: 'column', gap: '0.75rem', marginTop: '0.75rem', fontSize: '0.92rem' }}>
            <div style={{ padding: '0.75rem', borderRadius: '8px', background: 'var(--primary-soft)' }}>
              <strong>1. Mode Workflow (Temporal.io)</strong>
              <div style={{ color: 'var(--text-muted)', fontSize: '0.86rem' }}>
                Alur verifikasi penuh antar Desa &amp; KUA, pemantauan timeline setiap pejabat, penjadwalan Rafak via Telegram, serta opsi pembatalan sebelum hari-H.
              </div>
            </div>
            <div style={{ padding: '0.75rem', borderRadius: '8px', background: 'var(--surface-muted)', border: '1px solid var(--border)' }}>
              <strong>2. Mode Single / Lokal Offline</strong>
              <div style={{ color: 'var(--text-muted)', fontSize: '0.86rem' }}>
                Khusus daerah minim internet atau layanan tunggal tanpa dependensi alur berjenjang — fokus langsung pencatatan data &amp; pengambilan bundel dokumen PDF (N1–N6).
              </div>
            </div>
          </div>
        </section>
      </div>
    </div>
  );
}
