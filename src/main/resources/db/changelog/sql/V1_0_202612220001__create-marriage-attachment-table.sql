CREATE TABLE IF NOT EXISTS marriage_attachment (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    application_id UUID NOT NULL REFERENCES application(id) ON DELETE CASCADE,
    category TEXT NOT NULL,
    file_name TEXT NOT NULL,
    content_type TEXT NOT NULL,
    file_size BIGINT NOT NULL,
    file_data BYTEA NOT NULL,

    version BIGINT DEFAULT 0,
    created_at TIMESTAMPTZ DEFAULT now(),
    created_by TEXT DEFAULT 'system',
    deleted BOOLEAN DEFAULT FALSE,
    deleted_at TIMESTAMPTZ,
    updated_at TIMESTAMPTZ DEFAULT now(),
    updated_by TEXT DEFAULT 'system'
);

CREATE INDEX IF NOT EXISTS idx_marriage_attachment_app_id
    ON marriage_attachment(application_id) WHERE deleted = FALSE;
