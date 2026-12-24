import { useEffect, useState } from 'react';
import { Eye, FileText, ScanLine, Trash2, Upload, X } from 'lucide-react';
import { scanKtpImage, type ParsedKtpData } from '../utils/ktpOcr';

interface DocumentUploadFieldProps {
  label: string;
  category: string;
  accept?: string;
  file: File | null;
  onChange: (file: File | null) => void;
  enableKtpOcr?: boolean;
  onOcrResult?: (parsed: ParsedKtpData) => void;
}

export default function DocumentUploadField({
  label,
  category,
  accept = 'image/*,application/pdf',
  file,
  onChange,
  enableKtpOcr = false,
  onOcrResult,
}: DocumentUploadFieldProps) {
  const [previewUrl, setPreviewUrl] = useState<string | null>(null);
  const [showModal, setShowModal] = useState(false);
  const [ocrLoading, setOcrLoading] = useState(false);
  const [ocrProgress, setOcrProgress] = useState(0);
  const [ocrText, setOcrText] = useState<string | null>(null);
  const [sizeError, setSizeError] = useState<string | null>(null);

  const upperCat = (category || '').toUpperCase();
  const maxBytes = upperCat.startsWith('PAS_FOTO')
    ? 200 * 1024
    : upperCat.startsWith('KTP')
      ? 300 * 1024
      : 1024 * 1024;
  const maxLabel = upperCat.startsWith('PAS_FOTO')
    ? 'Maks 200 KB'
    : upperCat.startsWith('KTP')
      ? 'Maks 300 KB'
      : 'Maks 1 MB';

  useEffect(() => {
    if (!file) {
      setPreviewUrl(null);
      setOcrText(null);
      return;
    }
    const url = URL.createObjectURL(file);
    setPreviewUrl(url);
    return () => URL.revokeObjectURL(url);
  }, [file]);

  const isImage = file?.type.startsWith('image/');

  async function handleRunOcr() {
    if (!file || !isImage) return;
    setOcrLoading(true);
    setOcrProgress(0);
    try {
      const parsed = await scanKtpImage(file, setOcrProgress);
      setOcrText(parsed.rawText);
      onOcrResult?.(parsed);
    } catch (err) {
      setOcrText('Gagal membaca teks KTP. Silakan periksa gambar atau isi manual.');
    } finally {
      setOcrLoading(false);
    }
  }

  return (
    <div
      style={{
        border: '1px solid var(--border)',
        borderRadius: '10px',
        padding: '0.85rem',
        background: 'var(--surface-muted)',
        display: 'flex',
        flexDirection: 'column',
        gap: '0.6rem',
      }}
    >
      <div style={{ fontWeight: 600, fontSize: '0.86rem' }}>{label}</div>

      {/* Preview directly above the upload field */}
      {file && previewUrl && (
        <div
          style={{
            border: '1px solid var(--border)',
            borderRadius: '8px',
            background: '#fff',
            padding: '0.5rem',
            display: 'flex',
            flexDirection: 'column',
            gap: '0.5rem',
          }}
        >
          {isImage ? (
            <img
              src={previewUrl}
              alt={label}
              style={{
                width: '100%',
                maxHeight: '160px',
                objectFit: 'contain',
                borderRadius: '6px',
                cursor: 'pointer',
              }}
              onClick={() => setShowModal(true)}
            />
          ) : (
            <div style={{ display: 'flex', alignItems: 'center', gap: '0.5rem', fontSize: '0.82rem', padding: '0.5rem' }}>
              <FileText size={20} color="var(--primary)" />
              <span style={{ overflow: 'hidden', textOverflow: 'ellipsis', whiteSpace: 'nowrap' }}>
                {file.name} ({Math.round(file.size / 1024)} KB)
              </span>
            </div>
          )}

          <div style={{ display: 'flex', gap: '0.4rem', flexWrap: 'wrap' }}>
            <button
              type="button"
              className="btn btn-outline btn-sm"
              onClick={() => setShowModal(true)}
            >
              <Eye size={14} />
              Preview
            </button>
            {enableKtpOcr && isImage && (
              <button
                type="button"
                className="btn btn-primary btn-sm"
                disabled={ocrLoading}
                onClick={handleRunOcr}
              >
                <ScanLine size={14} />
                {ocrLoading ? `Membaca (${ocrProgress}%)...` : 'Scan KTP (OCR)'}
              </button>
            )}
            <button
              type="button"
              className="btn btn-outline btn-sm"
              onClick={() => onChange(null)}
              title="Hapus berkas"
            >
              <Trash2 size={14} />
            </button>
          </div>

          {ocrText && (
            <details style={{ fontSize: '0.76rem', color: 'var(--text-muted)' }}>
              <summary style={{ cursor: 'pointer', fontWeight: 600 }}>Hasil Teks OCR</summary>
              <pre style={{ whiteSpace: 'pre-wrap', margin: '0.35rem 0 0', fontFamily: 'inherit' }}>
                {ocrText}
              </pre>
            </details>
          )}
        </div>
      )}

      <label
        className="btn btn-outline btn-sm"
        style={{ justifyContent: 'center', background: '#fff', cursor: 'pointer' }}
      >
        <Upload size={14} />
        <span>{file ? 'Ganti Berkas' : `Pilih Berkas (${maxLabel})`}</span>
        <input
          type="file"
          accept={accept}
          style={{ display: 'none' }}
          onChange={(e) => {
            const f = e.target.files?.[0] || null;
            setSizeError(null);
            if (f && f.size > maxBytes) {
              setSizeError(`Ukuran file terlalu besar (${(f.size / 1024).toFixed(0)} KB). Batas ${label}: ${maxLabel}.`);
              e.target.value = '';
              return;
            }
            onChange(f);
          }}
        />
      </label>

      {sizeError && (
        <div style={{ color: 'var(--danger)', fontSize: '0.78rem', fontWeight: 600 }}>
          {sizeError}
        </div>
      )}

      {showModal && previewUrl && (
        <div className="modal-backdrop" onClick={() => setShowModal(false)}>
          <div className="modal" onClick={(e) => e.stopPropagation()} style={{ maxWidth: 820 }}>
            <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: '0.75rem' }}>
              <h4 style={{ margin: 0 }}>Preview: {label}</h4>
              <button type="button" className="btn btn-outline btn-sm" onClick={() => setShowModal(false)}>
                <X size={16} />
              </button>
            </div>
            {isImage ? (
              <img
                src={previewUrl}
                alt={label}
                style={{ width: '100%', maxHeight: '72vh', objectFit: 'contain', borderRadius: '8px' }}
              />
            ) : (
              <iframe
                src={previewUrl}
                title={label}
                style={{ width: '100%', height: '72vh', border: 'none', borderRadius: '8px' }}
              />
            )}
          </div>
        </div>
      )}
    </div>
  );
}
