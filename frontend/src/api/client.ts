import type {
  ApplicationCreateResponse,
  ApplicationMarriageCreateRequest,
  ApplicationMarriageResponse,
  ApplicationMarriageStatusResponse,
  ApprovedStatus,
  DigitalSignatureResponse,
  LoginResponse,
  MarriageAttachmentResponse,
  PageResponse,
  ParentConsentResponse,
  PreserveApproveResponse,
  PreserveCreateRequest,
  PreserveCreateResponse,
  PreserveItemResponse,
  PreserveLoginResponse,
  ProcessMode,
} from '../types/marriage';

const APP_KEY_HEADER = 'spn-key-secret';
const APP_KEY_VALUE = '53257172-B163-4FBC-8E9E-48DD27E4575C';

const TOKEN_STORAGE_KEY = 'spn_access_token';
const USERNAME_STORAGE_KEY = 'spn_username';

export function getToken(): string | null {
  return localStorage.getItem(TOKEN_STORAGE_KEY);
}

export function getStoredUsername(): string | null {
  return localStorage.getItem(USERNAME_STORAGE_KEY);
}

export interface OfficerSession {
  username: string;
  roles: string[];
  workplaceCode?: string;
  workplaceName?: string;
}

export function getOfficerSession(): OfficerSession | null {
  const token = getToken();
  if (!token) return null;
  try {
    const payloadPart = token.split('.')[1];
    if (!payloadPart) return null;
    const base64 = payloadPart.replace(/-/g, '+').replace(/_/g, '/');
    const json = JSON.parse(atob(base64));
    return {
      username: json.sub || getStoredUsername() || 'petugas',
      roles: Array.isArray(json.roles) ? json.roles : [],
      workplaceCode: json.workplaceCode,
      workplaceName: json.workplaceName,
    };
  } catch {
    return {
      username: getStoredUsername() || 'petugas',
      roles: [],
    };
  }
}

export function setAuthSession(token: string, username: string) {
  localStorage.setItem(TOKEN_STORAGE_KEY, token);
  localStorage.setItem(USERNAME_STORAGE_KEY, username);
}

export function clearAuthSession() {
  localStorage.removeItem(TOKEN_STORAGE_KEY);
  localStorage.removeItem(USERNAME_STORAGE_KEY);
}

async function handleResponse<T>(res: Response): Promise<T> {
  if (!res.ok) {
    let message = `Request gagal (${res.status})`;
    try {
      const data = await res.json();
      message = data.message || data.error || JSON.stringify(data);
    } catch {
      const text = await res.text();
      if (text) message = text;
    }
    throw new Error(message);
  }
  if (res.status === 204) {
    return undefined as T;
  }
  return res.json();
}

export async function createMarriageApplication(
  payload: ApplicationMarriageCreateRequest
): Promise<ApplicationCreateResponse> {
  const endpoint =
    payload.process_mode === 'SINGLE'
      ? '/v1/application/marriage/single'
      : '/v1/application/marriage';
  const res = await fetch(endpoint, {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
      [APP_KEY_HEADER]: APP_KEY_VALUE,
    },
    body: JSON.stringify(payload),
  });
  return handleResponse<ApplicationCreateResponse>(res);
}

export async function redownloadMarriageDocument(applicationId: string): Promise<Blob> {
  const res = await fetch(`/v1/application/marriage/${applicationId}/document`, {
    headers: {
      [APP_KEY_HEADER]: APP_KEY_VALUE,
    },
  });
  if (!res.ok) {
    const text = await res.text();
    throw new Error(text || `Gagal mengunduh ulang dokumen (${res.status})`);
  }
  return res.blob();
}

export async function previewMarriageDocumentHtml(applicationId: string): Promise<string> {
  const res = await fetch(`/v1/application/marriage/${applicationId}/document/preview`, {
    headers: {
      [APP_KEY_HEADER]: APP_KEY_VALUE,
    },
  });
  if (!res.ok) {
    const text = await res.text();
    throw new Error(text || `Gagal memuat pratinjau dokumen (${res.status})`);
  }
  return res.text();
}

export async function uploadMarriageAttachment(
  applicationId: string,
  category: string,
  file: File
): Promise<MarriageAttachmentResponse> {
  const formData = new FormData();
  formData.append('category', category);
  formData.append('file', file);

  const res = await fetch(`/v1/application/marriage/${applicationId}/attachments`, {
    method: 'POST',
    headers: {
      [APP_KEY_HEADER]: APP_KEY_VALUE,
    },
    body: formData,
  });
  return handleResponse<MarriageAttachmentResponse>(res);
}

export async function listMarriageAttachments(
  applicationId: string
): Promise<MarriageAttachmentResponse[]> {
  const res = await fetch(`/v1/application/marriage/${applicationId}/attachments`, {
    headers: {
      [APP_KEY_HEADER]: APP_KEY_VALUE,
    },
  });
  return handleResponse<MarriageAttachmentResponse[]>(res);
}

export async function fetchMarriageAttachmentBlob(attachmentId: string): Promise<Blob> {
  const res = await fetch(`/v1/application/marriage/attachments/${attachmentId}`, {
    headers: {
      [APP_KEY_HEADER]: APP_KEY_VALUE,
    },
  });
  if (!res.ok) {
    const text = await res.text();
    throw new Error(text || `Gagal memuat berkas (${res.status})`);
  }
  return res.blob();
}

export async function checkMarriageStatus(
  brideIdentityId: string,
  groomIdentityId: string
): Promise<ApplicationMarriageStatusResponse> {
  const params = new URLSearchParams({
    brideIdentityId,
    groomIdentityId,
  });
  const res = await fetch(`/v1/application/marriage/status?${params.toString()}`, {
    method: 'GET',
    headers: {
      [APP_KEY_HEADER]: APP_KEY_VALUE,
    },
  });
  return handleResponse<ApplicationMarriageStatusResponse>(res);
}

export async function login(username: string, password: string): Promise<LoginResponse> {
  const res = await fetch('/v1/auth/login', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ username, password }),
  });
  const data = await handleResponse<LoginResponse>(res);
  setAuthSession(data.access_token, username);
  return data;
}

export async function logout(): Promise<void> {
  const token = getToken();
  if (token) {
    try {
      await fetch('/v1/auth/logout', {
        method: 'POST',
        headers: { Authorization: `Bearer ${token}` },
      });
    } catch {
      // ignore network errors on logout
    }
  }
  clearAuthSession();
}

function authHeaders(): HeadersInit {
  const token = getToken();
  return {
    'Content-Type': 'application/json',
    ...(token ? { Authorization: `Bearer ${token}` } : {}),
  };
}

export async function getMarriageApplications(
  page = 0,
  size = 10
): Promise<PageResponse<ApplicationMarriageResponse>> {
  const res = await fetch(`/v1/marriage/application?page=${page}&size=${size}`, {
    headers: authHeaders(),
  });
  return handleResponse<PageResponse<ApplicationMarriageResponse>>(res);
}

export async function createPreserve(
  payload: PreserveCreateRequest
): Promise<PreserveCreateResponse> {
  const res = await fetch('/v1/application/marriage/preserve', {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
      [APP_KEY_HEADER]: APP_KEY_VALUE,
    },
    body: JSON.stringify(payload),
  });
  return handleResponse<PreserveCreateResponse>(res);
}

export async function loginPreserve(
  username: string,
  password: string
): Promise<PreserveLoginResponse> {
  const res = await fetch('/v1/application/marriage/preserve/login', {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
      [APP_KEY_HEADER]: APP_KEY_VALUE,
    },
    body: JSON.stringify({ username, password }),
  });
  return handleResponse<PreserveLoginResponse>(res);
}

export async function listPreserves(
  page = 0,
  size = 10
): Promise<PageResponse<PreserveItemResponse>> {
  const res = await fetch(`/v1/marriage/preserve?page=${page}&size=${size}`, {
    headers: authHeaders(),
  });
  return handleResponse<PageResponse<PreserveItemResponse>>(res);
}

export async function approvePreserve(
  preserveId: string,
  approve: boolean,
  processMode: ProcessMode
): Promise<PreserveApproveResponse> {
  const res = await fetch(`/v1/marriage/preserve/${preserveId}/approve`, {
    method: 'PUT',
    headers: authHeaders(),
    body: JSON.stringify({ approve, process_mode: processMode }),
  });
  return handleResponse<PreserveApproveResponse>(res);
}

export async function cancelMarriageBeforeWedding(
  applicationId: string
): Promise<ApplicationMarriageStatusResponse> {
  const res = await fetch(`/v1/application/marriage/${applicationId}/cancel`, {
    method: 'POST',
    headers: {
      [APP_KEY_HEADER]: APP_KEY_VALUE,
    },
  });
  return handleResponse<ApplicationMarriageStatusResponse>(res);
}

export async function scheduleRafak(
  applicationId: string,
  rafakDatetime: string,
  rafakLocation: string,
  rafakNotes: string
): Promise<ApplicationMarriageStatusResponse> {
  const res = await fetch(`/v1/marriage/${applicationId}/rafak`, {
    method: 'PUT',
    headers: authHeaders(),
    body: JSON.stringify({
      rafak_datetime: rafakDatetime,
      rafak_location: rafakLocation,
      rafak_notes: rafakNotes,
    }),
  });
  return handleResponse<ApplicationMarriageStatusResponse>(res);
}

export async function getMarriageApplicationById(
  applicationId: string
): Promise<ApplicationMarriageResponse> {
  const res = await fetch(`/v1/marriage/${applicationId}/application`, {
    headers: authHeaders(),
  });
  return handleResponse<ApplicationMarriageResponse>(res);
}

export async function approveMarriageApplication(
  applicationId: string,
  approvedStatus: ApprovedStatus
): Promise<{ application_id: string; approved_status: ApprovedStatus }> {
  const res = await fetch('/v1/marriage/application/approve', {
    method: 'PUT',
    headers: authHeaders(),
    body: JSON.stringify({
      application_id: applicationId,
      approved_status: approvedStatus,
    }),
  });
  return handleResponse(res);
}

export async function downloadMarriageDocument(applicationId: string): Promise<Blob> {
  const token = getToken();
  const res = await fetch(`/v1/marriage/download/document/${applicationId}`, {
    headers: token ? { Authorization: `Bearer ${token}` } : {},
  });
  if (!res.ok) {
    const text = await res.text();
    throw new Error(text || `Gagal mengunduh dokumen (${res.status})`);
  }
  return res.blob();
}

export async function listMarriageSignatures(
  applicationId: string
): Promise<DigitalSignatureResponse[]> {
  const res = await fetch(`/v1/application/marriage/${applicationId}/signatures`, {
    headers: {
      [APP_KEY_HEADER]: APP_KEY_VALUE,
    },
  });
  return handleResponse<DigitalSignatureResponse[]>(res);
}

export async function listParentConsents(
  page = 0,
  size = 10
): Promise<PageResponse<ParentConsentResponse>> {
  const res = await fetch(`/v1/marriage/parent-consent?page=${page}&size=${size}`, {
    headers: authHeaders(),
  });
  return handleResponse<PageResponse<ParentConsentResponse>>(res);
}

export async function approveParentConsent(
  consentId: string,
  approve: boolean,
  notes?: string
): Promise<ParentConsentResponse> {
  const res = await fetch(`/v1/marriage/parent-consent/${consentId}/approve`, {
    method: 'PUT',
    headers: authHeaders(),
    body: JSON.stringify({ approve, notes }),
  });
  return handleResponse<ParentConsentResponse>(res);
}

export async function submitMarriagePaymentProof(
  applicationId: string,
  ntpn: string,
  file?: File | null
): Promise<ApplicationMarriageStatusResponse> {
  const formData = new FormData();
  formData.append('ntpn', ntpn);
  if (file) {
    formData.append('file', file);
  }
  const res = await fetch(`/v1/application/marriage/${applicationId}/payment`, {
    method: 'POST',
    headers: {
      [APP_KEY_HEADER]: APP_KEY_VALUE,
    },
    body: formData,
  });
  return handleResponse<ApplicationMarriageStatusResponse>(res);
}

export async function approveMarriagePayment(
  applicationId: string,
  approve: boolean,
  notes?: string
): Promise<ApplicationMarriageResponse> {
  const res = await fetch(`/v1/marriage/${applicationId}/payment/approve`, {
    method: 'PUT',
    headers: authHeaders(),
    body: JSON.stringify({ approve, notes }),
  });
  return handleResponse<ApplicationMarriageResponse>(res);
}

export async function cancelMarriageByFinalKua(
  applicationId: string,
  reason?: string
): Promise<ApplicationMarriageStatusResponse> {
  const query = reason ? `?reason=${encodeURIComponent(reason)}` : '';
  const res = await fetch(`/v1/marriage/${applicationId}/cancel${query}`, {
    method: 'PUT',
    headers: authHeaders(),
  });
  return handleResponse<ApplicationMarriageStatusResponse>(res);
}
