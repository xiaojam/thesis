export type Religion =
  | 'ISLAM'
  | 'CATHOLIC'
  | 'CHRISTIAN'
  | 'BUDDHA'
  | 'HINDU'
  | 'KONG_HU_CHU'
  | 'BELIEVE';

export type Gender = 'MALE' | 'FEMALE';

export type MaritalStatus = 'SINGLE' | 'MARRIED' | 'DIVORCE' | 'WIDOWED';

export type GuardianStatus = 'NASAB' | 'HAKIM';

export type GuardianType = 'FATHER' | 'GRANDFATHER' | 'BROTHER' | 'UNCLE' | 'JUDGE';

export type LocationType =
  | 'BRIDE_HOME'
  | 'GROOM_HOME'
  | 'BRIDE_KUA'
  | 'GROOM_KUA'
  | 'OTHER';

export type ApprovedStatus = 'APPROVED' | 'CANCELLED';

export type ProcessMode = 'WORKFLOW' | 'SINGLE';

export interface AddressFields {
  province_code: string;
  province_name: string;
  city_code: string;
  city_name: string;
  district_code: string;
  district_name: string;
  sub_district_code: string;
  sub_district_name: string;
  address: string;
  rw: string;
  rt: string;
  zip_code: string;
}

export interface PersonCreateRequest extends AddressFields {
  first_name: string;
  last_name: string;
  alias?: string;
  identity_id: string;
  birth_place: string;
  birth_date: string;
  gender: Gender;
  job: string;
  nationality: string;
  religion: Religion;
  marital_status: MaritalStatus;
  phone_number: string;
}

export interface ParentCreateRequest extends AddressFields {
  first_name: string;
  last_name: string;
  alias?: string;
  identity_id: string;
  birth_place: string;
  birth_date: string;
  job: string;
  nationality: string;
  religion: Religion;
  deceased: boolean;
}

export interface GuardianCreateRequest extends AddressFields {
  first_name: string;
  last_name: string;
  alias?: string;
  identity_id: string;
  birth_place: string;
  birth_date: string;
  gender: Gender;
  job: string;
  nationality: string;
  religion: Religion;
  marital_status: MaritalStatus;
  status: GuardianStatus;
  father_name: string;
  relationship: GuardianType;
}

export interface PreviousPartnerCreateRequest extends AddressFields {
  first_name: string;
  last_name: string;
  alias?: string;
  identity_id: string;
  birth_place: string;
  birth_date: string;
  death_place?: string;
  death_date?: string;
  father_name?: string;
}

export interface MarriageCreateRequest extends AddressFields {
  datetime: string;
  dowry: string;
  location_type: LocationType;
  ntpn?: string;
}

export interface DigitalSignatureRequest {
  signer_name: string;
  signer_identifier?: string;
  signature_data: string;
  consent_text: string;
}

export interface DigitalSignatureResponse {
  id: string;
  application_id: string;
  signer_name: string;
  signer_role: string;
  signer_identifier?: string;
  signature_data: string;
  consent_text: string;
  signed_at: string;
}

export interface ParentConsentResponse {
  id: string;
  application_id: string;
  party: 'BRIDE' | 'GROOM' | string;
  child_name: string;
  child_identity_id: string;
  child_age: number;
  parent_name: string;
  village_code: string;
  village_name?: string;
  status: string;
  notes?: string;
  approved_by?: string;
  approved_at?: string;
}

export interface ApplicationMarriageCreateRequest {
  bride: PersonCreateRequest;
  bride_father: ParentCreateRequest;
  bride_mother: ParentCreateRequest;
  groom: PersonCreateRequest;
  groom_father: ParentCreateRequest;
  groom_mother: ParentCreateRequest;
  guardian: GuardianCreateRequest;
  previous_groom_partner?: PreviousPartnerCreateRequest | null;
  previous_bride_partner?: PreviousPartnerCreateRequest | null;
  marriage: MarriageCreateRequest;
  process_mode?: ProcessMode;
  preserve_id?: string;
  digital_signature?: DigitalSignatureRequest;
}

export interface ApplicationCreateResponse {
  application_id: string;
  application_code?: string;
  preserve_code?: string;
  process_id: string;
  status: string;
  application_number?: string;
  parent_consents?: ParentConsentResponse[];
}

export interface TimelineStepResponse {
  role: string;
  workplace_code: string;
  handler_username?: string;
  assigned_at?: string;
  completed: boolean;
}

export interface ApplicationMarriageStatusResponse {
  application_id?: string;
  status: string;
  process_mode?: ProcessMode;
  is_muslim?: boolean;
  groom_name: string;
  bride_name: string;
  marriage_datetime?: string;
  can_cancel?: boolean;
  rafak_datetime?: string;
  rafak_location?: string;
  rafak_notes?: string;
  outside_kua?: boolean;
  ntpn?: string;
  payment_status?: string;
  payment_notes?: string;
  rafak_status?: string;
  nikah_status?: string;
  timeline?: TimelineStepResponse[];
  parent_consents?: ParentConsentResponse[];
  digital_signatures?: DigitalSignatureResponse[];
}

export interface MarriageAttachmentResponse {
  id: string;
  application_id: string;
  category: string;
  file_name: string;
  content_type: string;
  file_size: number;
  created_at?: string;
}

export interface PageResponse<T> {
  content: T[];
  page: number;
  size: number;
  total_elements: number;
  total_pages: number;
}

export interface PreserveCreateRequest {
  bride_name: string;
  bride_identity_id: string;
  groom_name: string;
  groom_identity_id: string;
  bride_sub_district_code: string;
  groom_sub_district_code: string;
  location_type: LocationType;
  telegram_contact: string;
}

export interface PreserveCreateResponse {
  preserve_id: string;
  preserve_code?: string;
  status: string;
  first_village_code: string;
  village_name: string;
  village_address: string;
  latitude?: number;
  longitude?: number;
  message: string;
}

export interface PreserveItemResponse {
  preserve_id: string;
  preserve_code?: string;
  bride_name: string;
  bride_identity_id: string;
  groom_name: string;
  groom_identity_id: string;
  first_village_code: string;
  location_type: string;
  telegram_contact: string;
  status: string;
  process_mode?: ProcessMode;
  temp_username?: string;
  credentials_expires_at?: string;
  created_at?: string;
}

export interface PreserveApproveResponse {
  preserve_id: string;
  status: string;
  process_mode?: ProcessMode;
  temp_username?: string;
  temp_password?: string;
  credentials_expires_at?: string;
  registration_url?: string;
  telegram_sent: boolean;
}

export interface PreserveLoginResponse {
  preserve_id: string;
  preserve_code?: string;
  process_mode: ProcessMode;
  bride_name: string;
  bride_identity_id: string;
  groom_name: string;
  groom_identity_id: string;
  bride_sub_district_code: string;
  groom_sub_district_code: string;
  location_type: LocationType;
  expires_at: string;
}

export interface ApplicationMarriageResponse {
  application_id: string;
  application_code?: string;
  preserve_code?: string;
  status: string;
  process_id: string;
  bride: Record<string, any>;
  bride_father: Record<string, any>;
  bride_mother: Record<string, any>;
  guardian: Record<string, any>;
  previous_bride_partner?: Record<string, any> | null;
  groom: Record<string, any>;
  groom_father: Record<string, any>;
  groom_mother: Record<string, any>;
  previous_groom_partner?: Record<string, any> | null;
  marriage: Record<string, any>;
}

export interface LoginResponse {
  access_token: string;
  token_type: string;
  expires_in: number;
  refresh_token: string;
}
