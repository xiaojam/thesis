import { useEffect, useState } from 'react';
import {
  AlertCircle,
  ArrowLeft,
  CalendarClock,
  CheckCircle2,
  Clock,
  Download,
  ExternalLink,
  Eye,
  FileCheck2,
  FileText,
  Heart,
  Image as ImageIcon,
  MapPin,
  PenTool,
  Printer,
  ShieldCheck,
  User,
  UserCheck,
  Users,
  X,
  XCircle,
} from 'lucide-react';
import {
  checkMarriageStatus,
  fetchMarriageAttachmentBlob,
  listMarriageAttachments,
  listMarriageSignatures,
} from '../api/client';
import DocumentPreviewModal from './DocumentPreviewModal';
import type {
  ApplicationMarriageResponse,
  ApplicationMarriageStatusResponse,
  ApprovedStatus,
  DigitalSignatureResponse,
  MarriageAttachmentResponse,
} from '../types/marriage';

interface Props {
  application: ApplicationMarriageResponse;
  busyId: string | null;
  isApprover?: boolean;
  onBack: () => void;
  onApprove: (applicationId: string, status: ApprovedStatus) => void;
  onDownload: (applicationId: string) => void;
  onOpenRafak: (applicationId: string) => void;
  onApprovePayment?: (applicationId: string, approve: boolean) => void;
  onCancelByKua?: (applicationId: string) => void;
}

type DetailTab = 'bride' | 'groom' | 'guardian' | 'marriage' | 'attachments' | 'signatures' | 'timeline';

import {
  GENDER_LABEL,
  GUARDIAN_REL_LABEL,
  GUARDIAN_STATUS_LABEL,
  LOCATION_LABEL,
  MARITAL_LABEL,
  PROCESS_MODE_LABEL,
  RELIGION_LABEL,
  ROLE_LABEL,
  STATUS_LABEL,
  labelOf,
} from '../utils/enumLabels';

function fullName(obj?: Record<string, any> | null): string {
  if (!obj) return '-';
  return [obj.first_name, obj.last_name].filter(Boolean).join(' ') || '-';
}

function formatDate(val?: string | null): string {
  if (!val) return '-';
  const d = new Date(val);
  if (Number.isNaN(d.getTime())) return val;
  return d.toLocaleDateString('id-ID', { day: '2-digit', month: 'long', year: 'numeric' });
}

function formatBytes(bytes: number): string {
  if (!bytes) return '0 B';
  if (bytes < 1024) return `${bytes} B`;
  if (bytes < 1024 * 1024) return `${(bytes / 1024).toFixed(1)} KB`;
  return `${(bytes / (1024 * 1024)).toFixed(2)} MB`;
}

function FieldBox({
  label,
  value,
  mono = false,
  full = false,
}: {
  label: string;
  value?: string | number | null;
  mono?: boolean;
  full?: boolean;
}) {
  return (
    <div className={`kv-item ${full ? 'kv-full' : ''}`}>
      <div className="kv-label">{label}</div>
      <div
        className="kv-value"
        style={
          mono
            ? { fontFamily: 'ui-monospace, SFMono-Regular, Menlo, monospace', letterSpacing: '0.02em' }
            : undefined
        }
      >
        {value !== undefined && value !== null && value !== '' ? value : '-'}
      </div>
    </div>
  );
}

function AddressBlock({ data }: { data?: Record<string, any> | null }) {
  if (!data) return null;
  return (
    <div style={{ marginTop: '0.95rem' }}>
      <div
        style={{
          fontSize: '0.78rem',
          fontWeight: 700,
          color: 'var(--text-soft)',
          marginBottom: '0.5rem',
          display: 'flex',
          alignItems: 'center',
          gap: '0.35rem',
        }}
      >
        <MapPin size={14} />
        Alamat Domisili
      </div>
      <div className="kv-grid">
        <FieldBox label="Alamat Jalan / Dusun" value={data.address} full />
        <FieldBox label="RT" value={data.rt} />
        <FieldBox label="RW" value={data.rw} />
        <FieldBox label="Kode Pos" value={data.zip_code} mono />
        <FieldBox label="Desa / Kelurahan" value={data.sub_district_name || data.sub_district_code} />
        <FieldBox label="Kecamatan" value={data.district_name || data.district_code} />
        <FieldBox label="Kabupaten / Kota" value={data.city_name || data.city_code} />
        <FieldBox label="Provinsi" value={data.province_name || data.province_code} />
      </div>
    </div>
  );
}

function PersonSection({
  title,
  person,
  accentColor = 'var(--primary)',
}: {
  title: string;
  person?: Record<string, any> | null;
  accentColor?: string;
}) {
  if (!person) return null;

  return (
    <div
      style={{
        border: '1px solid var(--border)',
        borderRadius: 12,
        padding: '1.15rem',
        background: '#ffffff',
        marginBottom: '1.15rem',
      }}
    >
      <div
        style={{
          display: 'flex',
          alignItems: 'center',
          gap: '0.5rem',
          fontSize: '0.96rem',
          fontWeight: 700,
          color: accentColor,
          paddingBottom: '0.65rem',
          marginBottom: '0.95rem',
          borderBottom: '1px solid var(--border)',
        }}
      >
        <User size={17} />
        <span>{title}</span>
      </div>

      {/* Baris Utama: Nama & NIK */}
      <div className="kv-grid-2" style={{ marginBottom: '0.75rem' }}>
        <FieldBox label="Nama Lengkap" value={fullName(person)} />
        <FieldBox label="NIK (Nomor Induk Kependudukan)" value={person.identity_id} mono />
      </div>

      {/* Grid Max 3 Kolom untuk field pendek */}
      <div className="kv-grid">
        {person.alias && <FieldBox label="Alias / Nama Lain" value={person.alias} />}
        <FieldBox label="Tempat Lahir" value={person.birth_place} />
        <FieldBox label="Tanggal Lahir" value={formatDate(person.birth_date)} />
        {person.gender && (
          <FieldBox label="Jenis Kelamin" value={GENDER_LABEL[person.gender] || person.gender} />
        )}
        <FieldBox label="Agama" value={RELIGION_LABEL[person.religion] || person.religion} />
        <FieldBox label="Kewarganegaraan" value={person.nationality} />
        <FieldBox label="Pekerjaan" value={person.job} />
        {person.marital_status && (
          <FieldBox
            label="Status Perkawinan"
            value={MARITAL_LABEL[person.marital_status] || person.marital_status}
          />
        )}
        {person.phone_number && <FieldBox label="Nomor Telepon" value={person.phone_number} mono />}
        {typeof person.deceased === 'boolean' && (
          <FieldBox
            label="Status Hidup"
            value={person.deceased ? 'Sudah Meninggal (Almarhum/ah)' : 'Masih Hidup'}
          />
        )}
        {person.status && <FieldBox label="Status Wali" value={labelOf(GUARDIAN_STATUS_LABEL, person.status)} />}
        {person.relationship && <FieldBox label="Hubungan Wali" value={labelOf(GUARDIAN_REL_LABEL, person.relationship)} />}
        {person.father_name && <FieldBox label="Bin / Nama Ayah" value={person.father_name} />}
        {person.death_place && <FieldBox label="Tempat Meninggal" value={person.death_place} />}
        {person.death_date && <FieldBox label="Tanggal Meninggal" value={formatDate(person.death_date)} />}
      </div>

      <AddressBlock data={person} />
    </div>
  );
}

function InlineAttachmentPreview({
  attachment,
  blobUrl,
  label,
  onOpenModal,
}: {
  attachment?: MarriageAttachmentResponse;
  blobUrl?: string;
  label: string;
  onOpenModal: (att: MarriageAttachmentResponse) => void;
}) {
  if (!attachment) {
    return (
      <div
        style={{
          padding: '0.75rem',
          borderRadius: 10,
          border: '1px dashed var(--border)',
          background: '#fff',
          fontSize: '0.8rem',
          color: 'var(--text-soft)',
        }}
      >
        <strong>{label}</strong>: Belum diunggah
      </div>
    );
  }

  const isImage = attachment.content_type.startsWith('image/');

  return (
    <div
      style={{
        border: '1px solid var(--border)',
        borderRadius: 10,
        background: '#fff',
        padding: '0.7rem',
      }}
    >
      <div
        style={{
          display: 'flex',
          justifyContent: 'space-between',
          alignItems: 'center',
          marginBottom: isImage && blobUrl ? '0.5rem' : 0,
          gap: '0.5rem',
        }}
      >
        <div style={{ minWidth: 0 }}>
          <div style={{ fontSize: '0.82rem', fontWeight: 700 }}>{label}</div>
          <div
            style={{
              fontSize: '0.73rem',
              color: 'var(--text-soft)',
              overflow: 'hidden',
              textOverflow: 'ellipsis',
              whiteSpace: 'nowrap',
            }}
          >
            {attachment.file_name} ({formatBytes(attachment.file_size)})
          </div>
        </div>
        <button
          type="button"
          className="btn btn-outline btn-sm"
          onClick={() => onOpenModal(attachment)}
        >
          <Eye size={14} />
          Perbesar
        </button>
      </div>

      {isImage && blobUrl && (
        <img
          src={blobUrl}
          alt={label}
          onClick={() => onOpenModal(attachment)}
          style={{
            width: '100%',
            maxHeight: 190,
            objectFit: 'contain',
            borderRadius: 8,
            border: '1px solid var(--border)',
            cursor: 'pointer',
            background: '#f8fafc',
          }}
        />
      )}
    </div>
  );
}

function VerifySidePanel({
  title,
  side,
  attachments,
  blobUrls,
  onOpenModal,
}: {
  title: string;
  side: 'BRIDE' | 'GROOM';
  attachments: MarriageAttachmentResponse[];
  blobUrls: Record<string, string>;
  onOpenModal: (att: MarriageAttachmentResponse) => void;
}) {
  const ktp = attachments.find((a) => a.category === `KTP_${side}`);
  const foto = attachments.find((a) => a.category === `PAS_FOTO_${side}`);
  const kk = attachments.find((a) => a.category === `KK_${side}`);
  const ijazah = attachments.find((a) => a.category === `IJAZAH_${side}`);
  const akta = attachments.find((a) => a.category === `AKTA_LAHIR_${side}`);

  const docButtons = [
    { label: 'Preview Kartu Keluarga (KK)', att: kk },
    { label: 'Preview Ijazah Terakhir', att: ijazah },
    { label: 'Preview Akta Kelahiran', att: akta },
  ];

  return (
    <div className="verify-doc-panel">
      <div style={{ display: 'flex', alignItems: 'center', gap: '0.45rem', fontWeight: 700, fontSize: '0.9rem', color: 'var(--primary)' }}>
        <ImageIcon size={16} />
        <span>{title}</span>
      </div>

      <InlineAttachmentPreview
        label={side === 'BRIDE' ? 'KTP Pengantin Wanita' : 'KTP Pengantin Pria'}
        attachment={ktp}
        blobUrl={ktp ? blobUrls[ktp.id] : undefined}
        onOpenModal={onOpenModal}
      />

      <InlineAttachmentPreview
        label={side === 'BRIDE' ? 'Pas Foto Wanita' : 'Pas Foto Pria'}
        attachment={foto}
        blobUrl={foto ? blobUrls[foto.id] : undefined}
        onOpenModal={onOpenModal}
      />

      <div style={{ borderTop: '1px solid var(--border)', paddingTop: '0.65rem', display: 'flex', flexDirection: 'column', gap: '0.45rem' }}>
        <div style={{ fontSize: '0.76rem', fontWeight: 700, color: 'var(--text-soft)', textTransform: 'uppercase' }}>
          Dokumen PDF / Pendukung
        </div>
        {docButtons.map((item) =>
          item.att ? (
            <button
              key={item.label}
              type="button"
              className="btn btn-outline btn-sm"
              style={{ justifyContent: 'space-between', width: '100%' }}
              onClick={() => onOpenModal(item.att!)}
            >
              <span style={{ display: 'inline-flex', alignItems: 'center', gap: '0.4rem' }}>
                <FileText size={14} color="var(--primary)" />
                {item.label}
              </span>
              <Eye size={14} />
            </button>
          ) : (
            <div
              key={item.label}
              style={{
                fontSize: '0.78rem',
                color: 'var(--text-soft)',
                padding: '0.4rem 0.65rem',
                borderRadius: 8,
                border: '1px dashed var(--border)',
              }}
            >
              {item.label}: Belum diunggah
            </div>
          )
        )}
      </div>
    </div>
  );
}

export default function ApplicationDetailPanel({
  application,
  busyId,
  isApprover,
  onBack,
  onApprove,
  onDownload,
  onOpenRafak,
  onApprovePayment,
  onCancelByKua,
}: Props) {
  const [tab, setTab] = useState<DetailTab>('bride');
  const [attachments, setAttachments] = useState<MarriageAttachmentResponse[]>([]);
  const [blobUrls, setBlobUrls] = useState<Record<string, string>>({});
  const [attLoading, setAttLoading] = useState(false);
  const [attError, setAttError] = useState<string | null>(null);
  const [modalAtt, setModalAtt] = useState<MarriageAttachmentResponse | null>(null);
  const [statusInfo, setStatusInfo] = useState<ApplicationMarriageStatusResponse | null>(null);
  const [signatures, setSignatures] = useState<DigitalSignatureResponse[]>([]);
  const [showDocPreview, setShowDocPreview] = useState(false);

  useEffect(() => {
    let cancelled = false;
    const createdUrls: string[] = [];

    setAttLoading(true);
    setAttError(null);
    setBlobUrls({});

    listMarriageAttachments(application.application_id)
      .then(async (list) => {
        if (cancelled) return;
        setAttachments(list);

        const entries = await Promise.all(
          list.map(async (att) => {
            try {
              const blob = await fetchMarriageAttachmentBlob(att.id);
              const url = URL.createObjectURL(blob);
              createdUrls.push(url);
              return [att.id, url] as const;
            } catch {
              return null;
            }
          })
        );
        if (cancelled) return;
        const map: Record<string, string> = {};
        for (const e of entries) {
          if (e) map[e[0]] = e[1];
        }
        setBlobUrls(map);
      })
      .catch((err: any) => {
        if (!cancelled) setAttError(err.message || 'Gagal memuat daftar berkas.');
      })
      .finally(() => {
        if (!cancelled) setAttLoading(false);
      });

    if (application.bride?.identity_id && application.groom?.identity_id) {
      checkMarriageStatus(application.bride.identity_id, application.groom.identity_id)
        .then((res) => {
          if (!cancelled) setStatusInfo(res);
        })
        .catch(() => {
          // optional enrichment
        });
    }

    listMarriageSignatures(application.application_id)
      .then((sigs) => {
        if (!cancelled) setSignatures(sigs);
      })
      .catch(() => {
        // optional enrichment
      });

    return () => {
      cancelled = true;
      for (const u of createdUrls) URL.revokeObjectURL(u);
    };
  }, [application.application_id, application.bride?.identity_id, application.groom?.identity_id]);

  const badgeClass =
    application.status === 'DONE'
      ? 'badge-done'
      : application.status === 'CANCELLED'
        ? 'badge-cancelled'
        : 'badge-processed';

  const isProcessed = application.status === 'PROCESSED';
  const isBusy = busyId === application.application_id;

  return (
    <div>
      {/* Header Ringkas & Aksi */}
      <div
        className="card"
        style={{
          marginBottom: '1.25rem',
          display: 'flex',
          flexWrap: 'wrap',
          justifyContent: 'space-between',
          alignItems: 'center',
          gap: '1rem',
        }}
      >
        <div>
          <button
            type="button"
            className="btn btn-outline btn-sm"
            onClick={onBack}
            style={{ marginBottom: '0.75rem' }}
          >
            <ArrowLeft size={15} />
            Kembali ke Daftar
          </button>
          <div style={{ display: 'flex', alignItems: 'center', gap: '0.65rem', flexWrap: 'wrap' }}>
            <h2 style={{ margin: 0 }}>
              {fullName(application.bride)} &amp; {fullName(application.groom)}
            </h2>
            <span className={`badge ${badgeClass}`}>{labelOf(STATUS_LABEL, application.status)}</span>
            {statusInfo?.process_mode && (
              <span className="badge badge-info">{labelOf(PROCESS_MODE_LABEL, statusInfo.process_mode)}</span>
            )}
          </div>
          <div style={{ fontSize: '0.82rem', color: 'var(--text-soft)', marginTop: '0.4rem' }}>
            Kode Aplikasi: <code>{application.application_code || application.application_id}</code> • Kode Preserve:{' '}
            <code>{application.preserve_code || '-'}</code>
          </div>
        </div>

        <div style={{ display: 'flex', gap: '0.55rem', flexWrap: 'wrap' }}>
          {isProcessed && (
            <>
              <button
                type="button"
                className="btn btn-success"
                disabled={isBusy}
                onClick={() => onApprove(application.application_id, 'APPROVED')}
              >
                <CheckCircle2 size={16} />
                {isBusy ? 'Memproses...' : 'Setujui Pengajuan'}
              </button>
              <button
                type="button"
                className="btn btn-danger"
                disabled={isBusy}
                onClick={() => onApprove(application.application_id, 'CANCELLED')}
              >
                <XCircle size={16} />
                Tolak / Batalkan
              </button>
            </>
          )}
          {application.status === 'DONE' && (
            <button
              type="button"
              className="btn btn-primary"
              onClick={() => onOpenRafak(application.application_id)}
            >
              <CalendarClock size={16} />
              Jadwalkan Rafak
            </button>
          )}
          {isApprover && application.status === 'DONE' && onCancelByKua && (
            <button
              type="button"
              className="btn btn-danger"
              disabled={isBusy}
              onClick={() => onCancelByKua(application.application_id)}
            >
              <XCircle size={16} />
              Batalkan Pernikahan (Kepala KUA)
            </button>
          )}
          <button
            type="button"
            className="btn btn-outline"
            onClick={() => setShowDocPreview(true)}
          >
            <Printer size={16} />
            Preview &amp; Print
          </button>
          <button
            type="button"
            className="btn btn-outline"
            onClick={() => onDownload(application.application_id)}
          >
            <Download size={16} />
            Unduh ZIP
          </button>
        </div>
      </div>

      {/* Tab Navigasi Detail */}
      <div className="card">
        <div className="detail-tabs">
          <button
            type="button"
            className={`detail-tab ${tab === 'bride' ? 'active' : ''}`}
            onClick={() => setTab('bride')}
          >
            <Users size={16} />
            Pihak Wanita &amp; Berkas
          </button>
          <button
            type="button"
            className={`detail-tab ${tab === 'groom' ? 'active' : ''}`}
            onClick={() => setTab('groom')}
          >
            <Users size={16} />
            Pihak Pria &amp; Berkas
          </button>
          <button
            type="button"
            className={`detail-tab ${tab === 'guardian' ? 'active' : ''}`}
            onClick={() => setTab('guardian')}
          >
            <UserCheck size={16} />
            Wali Nikah
          </button>
          <button
            type="button"
            className={`detail-tab ${tab === 'marriage' ? 'active' : ''}`}
            onClick={() => setTab('marriage')}
          >
            <Heart size={16} />
            Rencana Akad &amp; Mahar
          </button>
          <button
            type="button"
            className={`detail-tab ${tab === 'attachments' ? 'active' : ''}`}
            onClick={() => setTab('attachments')}
          >
            <FileCheck2 size={16} />
            Semua Lampiran ({attachments.length})
          </button>
          <button
            type="button"
            className={`detail-tab ${tab === 'signatures' ? 'active' : ''}`}
            onClick={() => setTab('signatures')}
          >
            <PenTool size={16} />
            Tanda Tangan Digital ({signatures.length})
          </button>
          <button
            type="button"
            className={`detail-tab ${tab === 'timeline' ? 'active' : ''}`}
            onClick={() => setTab('timeline')}
          >
            <ShieldCheck size={16} />
            Timeline &amp; Rafak
          </button>
        </div>

        {tab === 'bride' && (
          <div>
            <div className="verify-split" style={{ marginBottom: '1.15rem' }}>
              <div>
                <PersonSection title="Calon Pengantin Wanita" person={application.bride} />
              </div>
              <VerifySidePanel
                title="Verifikasi Berkas Wanita"
                side="BRIDE"
                attachments={attachments}
                blobUrls={blobUrls}
                onOpenModal={setModalAtt}
              />
            </div>

            <PersonSection title="Ayah Pengantin Wanita" person={application.bride_father} accentColor="#334155" />
            <PersonSection title="Ibu Pengantin Wanita" person={application.bride_mother} accentColor="#334155" />
            {application.previous_bride_partner && (
              <PersonSection
                title="Pasangan Sebelumnya (Wanita)"
                person={application.previous_bride_partner}
                accentColor="#b45309"
              />
            )}
          </div>
        )}

        {tab === 'groom' && (
          <div>
            <div className="verify-split" style={{ marginBottom: '1.15rem' }}>
              <div>
                <PersonSection title="Calon Pengantin Pria" person={application.groom} />
              </div>
              <VerifySidePanel
                title="Verifikasi Berkas Pria"
                side="GROOM"
                attachments={attachments}
                blobUrls={blobUrls}
                onOpenModal={setModalAtt}
              />
            </div>

            <PersonSection title="Ayah Pengantin Pria" person={application.groom_father} accentColor="#334155" />
            <PersonSection title="Ibu Pengantin Pria" person={application.groom_mother} accentColor="#334155" />
            {application.previous_groom_partner && (
              <PersonSection
                title="Pasangan Sebelumnya (Pria)"
                person={application.previous_groom_partner}
                accentColor="#b45309"
              />
            )}
          </div>
        )}

        {tab === 'guardian' && (
          <div>
            <PersonSection title="Data Wali Nikah" person={application.guardian} />
          </div>
        )}

        {tab === 'marriage' && (
          <div
            style={{
              border: '1px solid var(--border)',
              borderRadius: 12,
              padding: '1.15rem',
              background: '#ffffff',
            }}
          >
            <div
              style={{
                display: 'flex',
                alignItems: 'center',
                gap: '0.5rem',
                fontSize: '0.96rem',
                fontWeight: 700,
                color: 'var(--primary)',
                paddingBottom: '0.65rem',
                marginBottom: '0.95rem',
                borderBottom: '1px solid var(--border)',
              }}
            >
              <Heart size={17} />
              <span>Detail Pelaksanaan Akad Nikah</span>
            </div>

            <div className="kv-grid-2" style={{ marginBottom: '0.75rem' }}>
              <FieldBox
                label="Tanggal Akad"
                value={
                  application.marriage?.datetime
                    ? new Date(application.marriage.datetime).toLocaleDateString('id-ID', {
                        weekday: 'long',
                        day: '2-digit',
                        month: 'long',
                        year: 'numeric',
                      })
                    : '-'
                }
              />
              <FieldBox
                label="Jam Pelaksanaan"
                value={
                  application.marriage?.datetime
                    ? new Date(application.marriage.datetime).toLocaleTimeString('id-ID', {
                        hour: '2-digit',
                        minute: '2-digit',
                      })
                    : '-'
                }
              />
            </div>

            <div className="kv-grid-2">
              <FieldBox
                label="Jenis Lokasi Akad"
                value={
                  LOCATION_LABEL[application.marriage?.location_type] ||
                  application.marriage?.location_type
                }
              />
              <FieldBox label="Mahar / Mas Kawin" value={application.marriage?.dowry} />
            </div>

            <AddressBlock data={application.marriage} />

            {application.marriage?.outside_kua && (
              <div
                className="card"
                style={{
                  marginTop: '1rem',
                  background: application.marriage?.payment_status === 'APPROVED' ? '#f0fdf4' : '#fffbeb',
                  borderColor: application.marriage?.payment_status === 'APPROVED' ? '#86efac' : '#fde68a',
                }}
              >
                <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', flexWrap: 'wrap', gap: '0.5rem', marginBottom: '0.5rem' }}>
                  <strong>Pembayaran PNBP Nikah di Luar KUA</strong>
                  <span className="badge badge-processed">
                    {application.marriage?.payment_status || 'PENDING_UPLOAD'}
                  </span>
                </div>
                <div className="kv-grid-2">
                  <FieldBox label="Nomor NTPN" value={application.marriage?.ntpn || '-'} />
                  <FieldBox label="Diverifikasi Oleh" value={application.marriage?.payment_verified_by || '-'} />
                </div>
                {application.marriage?.payment_status === 'PENDING_VERIFICATION' && onApprovePayment && (
                  <div style={{ display: 'flex', gap: '0.5rem', marginTop: '0.75rem', flexWrap: 'wrap' }}>
                    <button
                      type="button"
                      className="btn btn-success btn-sm"
                      disabled={isBusy}
                      onClick={() => onApprovePayment(application.application_id, true)}
                    >
                      <CheckCircle2 size={15} />
                      Setujui Pembayaran PNBP
                    </button>
                    <button
                      type="button"
                      className="btn btn-danger btn-sm"
                      disabled={isBusy}
                      onClick={() => onApprovePayment(application.application_id, false)}
                    >
                      <XCircle size={15} />
                      Tolak Pembayaran
                    </button>
                  </div>
                )}
              </div>
            )}
          </div>
        )}

        {tab === 'attachments' && (
          <div>
            {attError && (
              <div className="alert alert-error">
                <AlertCircle size={18} />
                <span>{attError}</span>
              </div>
            )}

            {attLoading ? (
              <p style={{ color: 'var(--text-muted)' }}>Memuat daftar berkas...</p>
            ) : attachments.length === 0 ? (
              <div className="alert alert-info">
                <FileText size={18} />
                <span>Belum ada berkas pendukung yang diunggah untuk pendaftaran ini.</span>
              </div>
            ) : (
              <div className="kv-grid">
                {attachments.map((att) => (
                  <div
                    key={att.id}
                    style={{
                      border: '1px solid var(--border)',
                      borderRadius: 10,
                      padding: '0.85rem',
                      background: '#fff',
                      display: 'flex',
                      flexDirection: 'column',
                      justifyContent: 'space-between',
                      gap: '0.65rem',
                    }}
                  >
                    <div>
                      <div style={{ fontWeight: 700, fontSize: '0.88rem' }}>{att.category}</div>
                      <div style={{ fontSize: '0.76rem', color: 'var(--text-soft)' }}>
                        {att.file_name} • {formatBytes(att.file_size)}
                      </div>
                    </div>
                    <div style={{ display: 'flex', gap: '0.4rem' }}>
                      <button
                        type="button"
                        className="btn btn-primary btn-sm"
                        onClick={() => setModalAtt(att)}
                      >
                        <Eye size={14} />
                        Preview
                      </button>
                      {blobUrls[att.id] && (
                        <a
                          href={blobUrls[att.id]}
                          download={att.file_name}
                          className="btn btn-outline btn-sm"
                        >
                          <Download size={14} />
                          Unduh
                        </a>
                      )}
                    </div>
                  </div>
                ))}
              </div>
            )}
          </div>
        )}

        {tab === 'signatures' && (
          <div>
            <div className="section-title" style={{ marginTop: 0 }}>
              Histori Tanda Tangan Digital (Terpisah dari Histori Perubahan Data)
            </div>
            {signatures.length === 0 ? (
              <div className="alert alert-info">
                <PenTool size={18} />
                <span>Belum ada catatan tanda tangan digital untuk pengajuan ini.</span>
              </div>
            ) : (
              <div style={{ display: 'flex', flexDirection: 'column', gap: '0.85rem' }}>
                {signatures.map((sig) => (
                  <div
                    key={sig.id}
                    style={{
                      border: '1px solid var(--border)',
                      borderRadius: 10,
                      padding: '1rem',
                      background: '#fff',
                      display: 'flex',
                      flexWrap: 'wrap',
                      justifyContent: 'space-between',
                      alignItems: 'center',
                      gap: '1rem',
                    }}
                  >
                    <div style={{ flex: 1, minWidth: 240 }}>
                      <div style={{ display: 'flex', alignItems: 'center', gap: '0.5rem', marginBottom: '0.35rem' }}>
                        <strong>{sig.signer_name}</strong>
                        <span className="badge badge-info">{labelOf(ROLE_LABEL, sig.signer_role)}</span>
                      </div>
                      <div style={{ fontSize: '0.82rem', color: 'var(--text-muted)', marginBottom: '0.35rem' }}>
                        {sig.consent_text}
                      </div>
                      <div style={{ fontSize: '0.76rem', color: 'var(--text-soft)' }}>
                        Identitas: <code>{sig.signer_identifier || '-'}</code> • Waktu:{' '}
                        {new Date(sig.signed_at).toLocaleString('id-ID')}
                      </div>
                    </div>
                    {sig.signature_data.startsWith('data:image/') ? (
                      <img
                        src={sig.signature_data}
                        alt={`Tanda tangan ${sig.signer_name}`}
                        style={{
                          height: 76,
                          border: '1px solid var(--border)',
                          borderRadius: 8,
                          background: '#fff',
                          padding: '0.25rem',
                        }}
                      />
                    ) : (
                      <span className="badge badge-done">Terverifikasi Digital</span>
                    )}
                  </div>
                ))}
              </div>
            )}
          </div>
        )}

        {tab === 'timeline' && (
          <div>
            {statusInfo?.rafak_datetime && (
              <div className="alert alert-success" style={{ marginBottom: '1.25rem' }}>
                <CalendarClock size={18} />
                <div>
                  <strong>Jadwal Pemeriksaan Rafak:</strong>{' '}
                  {new Date(statusInfo.rafak_datetime).toLocaleString('id-ID')} di{' '}
                  <strong>{statusInfo.rafak_location}</strong>
                  {statusInfo.rafak_notes ? ` — Catatan: ${statusInfo.rafak_notes}` : ''}
                </div>
              </div>
            )}

            <div className="section-title" style={{ marginTop: 0 }}>
              Riwayat Persetujuan &amp; Alur Handler
            </div>
            {!statusInfo?.timeline || statusInfo.timeline.length === 0 ? (
              <p style={{ color: 'var(--text-muted)' }}>
                Data timeline belum tersedia atau mode layanan SINGLE.
              </p>
            ) : (
              <div style={{ display: 'flex', flexDirection: 'column', gap: '0.65rem' }}>
                {statusInfo.timeline.map((step, idx) => (
                  <div
                    key={`${step.role}-${step.workplace_code}-${idx}`}
                    style={{
                      display: 'flex',
                      alignItems: 'center',
                      justifyContent: 'space-between',
                      gap: '1rem',
                      padding: '0.85rem 1rem',
                      borderRadius: 10,
                      border: '1px solid var(--border)',
                      background: step.completed ? '#f0fdf4' : 'var(--surface-muted)',
                    }}
                  >
                    <div style={{ display: 'flex', alignItems: 'center', gap: '0.75rem' }}>
                      {step.completed ? (
                        <CheckCircle2 size={20} color="var(--success)" />
                      ) : (
                        <Clock size={20} color="var(--accent)" />
                      )}
                      <div>
                        <div style={{ fontWeight: 700, fontSize: '0.9rem' }}>
                          {labelOf(ROLE_LABEL, step.role)} — Wilayah {step.workplace_code}
                        </div>
                        <div style={{ fontSize: '0.78rem', color: 'var(--text-muted)' }}>
                          <UserCheck size={13} style={{ verticalAlign: 'middle', marginRight: 4 }} />
                          Handler: <strong>{step.handler_username || 'Belum ditugaskan'}</strong>
                        </div>
                      </div>
                    </div>
                    <div style={{ textAlign: 'right', fontSize: '0.78rem', color: 'var(--text-soft)' }}>
                      <div>{step.completed ? 'Selesai' : 'Menunggu'}</div>
                      <div>
                        {step.assigned_at
                          ? new Date(step.assigned_at).toLocaleString('id-ID')
                          : '-'}
                      </div>
                    </div>
                  </div>
                ))}
              </div>
            )}
          </div>
        )}
      </div>

      {/* MODAL PREVIEW & PRINT DOKUMEN HASIL */}
      {showDocPreview && (
        <DocumentPreviewModal
          applicationId={application.application_id}
          onClose={() => setShowDocPreview(false)}
          onDownloadZip={() => onDownload(application.application_id)}
        />
      )}

      {/* MODAL PREVIEW DOKUMEN (KTP / KK PDF / IJAZAH / PAS FOTO) */}
      {modalAtt && (
        <div className="modal-backdrop" onClick={() => setModalAtt(null)}>
          <div className="modal" style={{ maxWidth: 880 }} onClick={(e) => e.stopPropagation()}>
            <div
              style={{
                display: 'flex',
                justifyContent: 'space-between',
                alignItems: 'center',
                gap: '0.75rem',
                marginBottom: '1rem',
              }}
            >
              <div>
                <h3 style={{ margin: 0 }}>{modalAtt.category}</h3>
                <div style={{ fontSize: '0.8rem', color: 'var(--text-soft)' }}>
                  {modalAtt.file_name} • {formatBytes(modalAtt.file_size)}
                </div>
              </div>
              <div style={{ display: 'flex', gap: '0.45rem' }}>
                {blobUrls[modalAtt.id] && (
                  <>
                    <a
                      href={blobUrls[modalAtt.id]}
                      target="_blank"
                      rel="noreferrer"
                      className="btn btn-outline btn-sm"
                    >
                      <ExternalLink size={14} />
                      Tab Baru
                    </a>
                    <a
                      href={blobUrls[modalAtt.id]}
                      download={modalAtt.file_name}
                      className="btn btn-primary btn-sm"
                    >
                      <Download size={14} />
                      Unduh
                    </a>
                  </>
                )}
                <button
                  type="button"
                  className="btn btn-outline btn-sm"
                  onClick={() => setModalAtt(null)}
                >
                  <X size={15} />
                  Tutup
                </button>
              </div>
            </div>

            {!blobUrls[modalAtt.id] ? (
              <p style={{ color: 'var(--text-muted)' }}>Memuat pratinjau berkas...</p>
            ) : modalAtt.content_type.startsWith('image/') ? (
              <img
                src={blobUrls[modalAtt.id]}
                alt={modalAtt.file_name}
                style={{
                  maxWidth: '100%',
                  maxHeight: '70vh',
                  display: 'block',
                  margin: '0 auto',
                  borderRadius: 10,
                  border: '1px solid var(--border)',
                }}
              />
            ) : modalAtt.content_type === 'application/pdf' ? (
              <iframe
                src={blobUrls[modalAtt.id]}
                title={modalAtt.file_name}
                style={{
                  width: '100%',
                  height: '70vh',
                  border: '1px solid var(--border)',
                  borderRadius: 10,
                  background: '#fff',
                }}
              />
            ) : (
              <div style={{ textAlign: 'center', padding: '2rem' }}>
                <p style={{ color: 'var(--text-muted)' }}>
                  Tipe file <code>{modalAtt.content_type}</code> tidak dapat dipratinjau langsung di browser.
                </p>
                <a
                  href={blobUrls[modalAtt.id]}
                  download={modalAtt.file_name}
                  className="btn btn-primary btn-sm"
                >
                  Unduh File
                </a>
              </div>
            )}
          </div>
        </div>
      )}
    </div>
  );
}
