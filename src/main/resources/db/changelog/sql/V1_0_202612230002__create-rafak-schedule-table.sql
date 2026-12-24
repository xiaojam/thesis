CREATE TABLE IF NOT EXISTS rafak_schedule (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    application_id UUID NOT NULL UNIQUE REFERENCES application(id) ON DELETE CASCADE,
    rafak_datetime TIMESTAMPTZ NOT NULL,
    rafak_location TEXT NOT NULL,
    rafak_notes TEXT,
    scheduled_by TEXT,
    status TEXT NOT NULL DEFAULT 'SCHEDULED',

    version BIGINT DEFAULT 0,
    created_at TIMESTAMPTZ DEFAULT now(),
    created_by TEXT DEFAULT 'system',
    deleted BOOLEAN DEFAULT FALSE,
    deleted_at TIMESTAMPTZ,
    updated_at TIMESTAMPTZ DEFAULT now(),
    updated_by TEXT DEFAULT 'system'
);
