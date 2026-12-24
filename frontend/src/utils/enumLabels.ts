export const STATUS_LABEL: Record<string, string> = {
  PENDING_VISIT: 'Menunggu Kunjungan',
  APPROVED: 'Disetujui',
  COMPLETED: 'Selesai Digunakan',
  EXPIRED: 'Kadaluarsa',
  REJECTED: 'Ditolak',
  CREATED: 'Baru Dibuat',
  WAITING_PARENT_APPROVAL: 'Menunggu Persetujuan Orang Tua',
  PENDING_PARENT_VISIT: 'Menunggu Kunjungan Orang Tua',
  PROCESSED: 'Menunggu Persetujuan',
  DONE: 'Selesai',
  CANCELLED: 'Dibatalkan',
};

export const PROCESS_MODE_LABEL: Record<string, string> = {
  WORKFLOW: 'Alur Berjenjang (Workflow)',
  SINGLE: 'Layanan Lokal (Single)',
};

export const RELIGION_LABEL: Record<string, string> = {
  ISLAM: 'Islam',
  CATHOLIC: 'Katolik',
  CHRISTIAN: 'Kristen Protestan',
  BUDDHA: 'Buddha',
  HINDU: 'Hindu',
  KONG_HU_CHU: 'Konghucu',
  BELIEVE: 'Penghayat Kepercayaan',
};

export const MARITAL_LABEL: Record<string, string> = {
  SINGLE: 'Belum Menikah',
  MARRIED: 'Menikah',
  DIVORCE: 'Cerai Hidup',
  WIDOWED: 'Cerai Mati',
};

export const GENDER_LABEL: Record<string, string> = {
  MALE: 'Laki-laki',
  FEMALE: 'Perempuan',
};

export const LOCATION_LABEL: Record<string, string> = {
  BRIDE_HOME: 'Rumah Pengantin Wanita',
  GROOM_HOME: 'Rumah Pengantin Pria',
  BRIDE_KUA: 'KUA Pengantin Wanita',
  GROOM_KUA: 'KUA Pengantin Pria',
  OTHER: 'Lokasi Lainnya',
};

export const GUARDIAN_STATUS_LABEL: Record<string, string> = {
  NASAB: 'Wali Nasab',
  HAKIM: 'Wali Hakim',
};

export const GUARDIAN_REL_LABEL: Record<string, string> = {
  FATHER: 'Ayah Kandung',
  GRANDFATHER: 'Kakek',
  BROTHER: 'Saudara Laki-laki',
  UNCLE: 'Paman',
  JUDGE: 'Hakim / KUA',
};

export const ROLE_LABEL: Record<string, string> = {
  APPLICANT_COUPLE: 'Calon Pengantin',
  PARENT_GUARDIAN: 'Orang Tua / Wali',
  REGISTRAR: 'Petugas Desa',
  HEADMAN: 'Kepala Desa',
  OFFICER: 'Petugas KUA',
  APPROVER: 'Kepala KUA',
  USER: 'Pengguna',
  SUPER_USER: 'Super Admin',
};

export function labelOf(map: Record<string, string>, value?: string | null): string {
  if (!value) return '-';
  return map[value] || value;
}
