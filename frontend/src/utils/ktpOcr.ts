import Tesseract from 'tesseract.js';

export interface ParsedKtpData {
  nik?: string;
  firstName?: string;
  lastName?: string;
  birthPlace?: string;
  birthDate?: string;
  address?: string;
  rt?: string;
  rw?: string;
  job?: string;
  rawText: string;
}

export async function scanKtpImage(
  file: File,
  onProgress?: (progress: number) => void
): Promise<ParsedKtpData> {
  const result = await Tesseract.recognize(file, 'ind+eng', {
    logger: (m) => {
      if (m.status === 'recognizing text' && onProgress) {
        onProgress(Math.round((m.progress || 0) * 100));
      }
    },
  });

  const text = result.data.text || '';
  const lines = text
    .split('\n')
    .map((l) => l.trim())
    .filter(Boolean);

  const parsed: ParsedKtpData = { rawText: text };

  // Extract 16-digit NIK
  const nikMatch = text.match(/\b(\d{16})\b/);
  if (nikMatch) {
    parsed.nik = nikMatch[1];
  }

  for (const line of lines) {
    const upper = line.toUpperCase();

    if (upper.startsWith('NAMA')) {
      const val = line.replace(/^nama\s*[:\-]?\s*/i, '').trim();
      if (val) {
        const parts = val.split(/\s+/);
        parsed.firstName = parts[0] || '';
        parsed.lastName = parts.slice(1).join(' ');
      }
    }

    if (upper.includes('TEMPAT') || upper.includes('LAHIR')) {
      const val = line.replace(/^.*lahir\s*[:\-]?\s*/i, '').trim();
      const dateMatch = val.match(/(\d{2})[-\/](\d{2})[-\/](\d{4})/);
      if (dateMatch) {
        parsed.birthDate = `${dateMatch[3]}-${dateMatch[2]}-${dateMatch[1]}`;
        parsed.birthPlace = val.slice(0, dateMatch.index).replace(/[,:\-]+$/, '').trim();
      } else if (val) {
        parsed.birthPlace = val;
      }
    }

    if (upper.startsWith('ALAMAT')) {
      parsed.address = line.replace(/^alamat\s*[:\-]?\s*/i, '').trim();
    }

    if (upper.includes('RT/RW') || upper.includes('RT / RW')) {
      const rtrwMatch = line.match(/(\d{3})\s*[\/\-]\s*(\d{3})/);
      if (rtrwMatch) {
        parsed.rt = rtrwMatch[1];
        parsed.rw = rtrwMatch[2];
      }
    }

    if (upper.startsWith('PEKERJAAN')) {
      parsed.job = line.replace(/^pekerjaan\s*[:\-]?\s*/i, '').trim();
    }
  }

  return parsed;
}
