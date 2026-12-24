CREATE TABLE IF NOT EXISTS digital_signature (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    application_id UUID NOT NULL REFERENCES application(id) ON DELETE CASCADE,
    signer_name TEXT NOT NULL,
    signer_role TEXT NOT NULL,
    signer_identifier TEXT,
    signature_data TEXT NOT NULL,
    consent_text TEXT NOT NULL,
    document_hash TEXT,
    signed_at TIMESTAMPTZ NOT NULL DEFAULT now(),

    version BIGINT DEFAULT 0,
    created_at TIMESTAMPTZ DEFAULT now(),
    created_by TEXT DEFAULT 'system',
    deleted BOOLEAN DEFAULT FALSE,
    deleted_at TIMESTAMPTZ,
    updated_at TIMESTAMPTZ DEFAULT now(),
    updated_by TEXT DEFAULT 'system'
);

CREATE INDEX IF NOT EXISTS idx_digital_signature_app_id
    ON digital_signature(application_id) WHERE deleted = FALSE;
