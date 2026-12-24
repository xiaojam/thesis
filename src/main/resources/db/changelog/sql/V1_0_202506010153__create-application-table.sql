CREATE TABLE IF NOT EXISTS application (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    status TEXT NOT NULL DEFAULT 'CREATED',
    type TEXT NOT NULL DEFAULT 'MARRIAGE',
    process_id UUID NULL,
    process_mode TEXT NOT NULL DEFAULT 'WORKFLOW',
    application_number TEXT NULL,
    application_code TEXT NULL,
    preserve_code TEXT NULL,
    document_path TEXT NULL,
    telegram_contact TEXT NULL,

    version INTEGER DEFAULT 0,
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    created_by TEXT DEFAULT 'system',
    deleted BOOLEAN DEFAULT FALSE,
    deleted_at TIMESTAMP WITH TIME ZONE,
    updated_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    updated_by TEXT DEFAULT 'system'
);
