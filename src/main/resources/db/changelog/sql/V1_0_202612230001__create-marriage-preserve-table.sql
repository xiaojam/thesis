CREATE TABLE IF NOT EXISTS marriage_preserve (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    preserve_code TEXT UNIQUE,
    bride_name TEXT NOT NULL,
    bride_identity_id TEXT NOT NULL,
    groom_name TEXT NOT NULL,
    groom_identity_id TEXT NOT NULL,
    bride_sub_district_code TEXT NOT NULL,
    groom_sub_district_code TEXT NOT NULL,
    first_village_code TEXT NOT NULL,
    location_type TEXT NOT NULL,
    telegram_contact TEXT,
    status TEXT NOT NULL DEFAULT 'PENDING_VISIT',
    process_mode TEXT DEFAULT 'WORKFLOW',
    temp_username TEXT,
    temp_password_hash TEXT,
    credentials_expires_at TIMESTAMPTZ,
    approved_by TEXT,
    approved_at TIMESTAMPTZ,
    application_id UUID,

    version INTEGER DEFAULT 0,
    created_at TIMESTAMPTZ DEFAULT CURRENT_TIMESTAMP,
    created_by TEXT DEFAULT 'system',
    deleted BOOLEAN DEFAULT FALSE,
    deleted_at TIMESTAMPTZ,
    updated_at TIMESTAMPTZ DEFAULT CURRENT_TIMESTAMP,
    updated_by TEXT DEFAULT 'system'
);

CREATE INDEX IF NOT EXISTS idx_marriage_preserve_village_created
    ON marriage_preserve(first_village_code, created_at) WHERE deleted = FALSE;
CREATE INDEX IF NOT EXISTS idx_marriage_preserve_temp_username
    ON marriage_preserve(temp_username) WHERE deleted = FALSE;
CREATE UNIQUE INDEX IF NOT EXISTS idx_marriage_preserve_code
    ON marriage_preserve(preserve_code) WHERE preserve_code IS NOT NULL AND deleted = FALSE;
