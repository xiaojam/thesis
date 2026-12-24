import { useEffect, useRef, useState } from 'react';
import { Download, Printer, X } from 'lucide-react';
import { previewMarriageDocumentHtml } from '../api/client';

interface Props {
  applicationId: string;
  onClose: () => void;
  onDownloadZip?: () => void;
}

export default function DocumentPreviewModal({ applicationId, onClose, onDownloadZip }: Props) {
  const iframeRef = useRef<HTMLIFrameElement | null>(null);
  const [html, setHtml] = useState<string>('');
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    let cancelled = false;
    setLoading(true);
    setError(null);
    previewMarriageDocumentHtml(applicationId)
      .then((res) => {
        if (!cancelled) setHtml(res);
      })
      .catch((err: any) => {
        if (!cancelled) setError(err.message || 'Gagal memuat pratinjau dokumen.');
      })
      .finally(() => {
        if (!cancelled) setLoading(false);
      });
    return () => {
      cancelled = true;
    };
  }, [applicationId]);

  function handlePrint() {
    const win = iframeRef.current?.contentWindow;
    if (win) {
      win.focus();
      win.print();
    }
  }

  return (
    <div className="modal-backdrop" onClick={onClose}>
      <div className="modal" style={{ maxWidth: 960, width: '95vw' }} onClick={(e) => e.stopPropagation()}>
        <div
          style={{
            display: 'flex',
            justifyContent: 'space-between',
            alignItems: 'center',
            gap: '0.75rem',
            marginBottom: '1rem',
            flexWrap: 'wrap',
          }}
        >
          <div>
            <h3 style={{ margin: 0 }}>Pratinjau &amp; Cetak Dokumen Nikah</h3>
            <div style={{ fontSize: '0.8rem', color: 'var(--text-soft)' }}>
              Dokumen dirender langsung di browser (tidak disimpan sebagai file di server).
            </div>
          </div>
          <div style={{ display: 'flex', gap: '0.5rem', flexWrap: 'wrap' }}>
            <button
              type="button"
              className="btn btn-primary btn-sm"
              disabled={loading || Boolean(error)}
              onClick={handlePrint}
            >
              <Printer size={15} />
              Cetak / Print
            </button>
            {onDownloadZip && (
              <button type="button" className="btn btn-outline btn-sm" onClick={onDownloadZip}>
                <Download size={15} />
                Unduh ZIP
              </button>
            )}
            <button type="button" className="btn btn-outline btn-sm" onClick={onClose}>
              <X size={15} />
              Tutup
            </button>
          </div>
        </div>

        {loading ? (
          <div style={{ padding: '3rem', textAlign: 'center', color: 'var(--text-muted)' }}>
            Merender pratinjau dokumen...
          </div>
        ) : error ? (
          <div className="alert alert-error">{error}</div>
        ) : (
          <iframe
            ref={iframeRef}
            title="Pratinjau Dokumen Nikah"
            srcDoc={html}
            style={{
              width: '100%',
              height: '72vh',
              border: '1px solid var(--border)',
              borderRadius: 10,
              background: '#e2e8f0',
            }}
          />
        )}
      </div>
    </div>
  );
}
