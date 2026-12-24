CREATE TABLE IF NOT EXISTS parent_consent (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    application_id UUID NOT NULL REFERENCES application(id) ON DELETE CASCADE,
    party TEXT NOT NULL,
    child_name TEXT NOT NULL,
    child_identity_id TEXT NOT NULL,
    child_age INTEGER NOT NULL,
    parent_name TEXT NOT NULL,
    village_code TEXT NOT NULL,
    village_name TEXT,
    status TEXT NOT NULL DEFAULT 'PENDING_PARENT_VISIT',
    notes TEXT,
    approved_by TEXT,
    approved_at TIMESTAMPTZ,

    version BIGINT DEFAULT 0,
    created_at TIMESTAMPTZ DEFAULT now(),
    created_by TEXT DEFAULT 'system',
    deleted BOOLEAN DEFAULT FALSE,
    deleted_at TIMESTAMPTZ,
    updated_at TIMESTAMPTZ DEFAULT now(),
    updated_by TEXT DEFAULT 'system'
);

CREATE INDEX IF NOT EXISTS idx_parent_consent_village_status
    ON parent_consent(village_code, status) WHERE deleted = FALSE;

CREATE INDEX IF NOT EXISTS idx_parent_consent_app_id
    ON parent_consent(application_id) WHERE deleted = FALSE;
