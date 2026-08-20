CREATE TABLE leads (
    id BIGSERIAL PRIMARY KEY,
    full_name VARCHAR(160) NOT NULL,
    phone VARCHAR(40) NOT NULL,
    email VARCHAR(160),
    message TEXT,
    source VARCHAR(60) NOT NULL DEFAULT 'WEB',
    status VARCHAR(40) NOT NULL DEFAULT 'NEW',
    project_id BIGINT,
    lot_id BIGINT,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    CONSTRAINT fk_leads_project FOREIGN KEY (project_id) REFERENCES projects (id),
    CONSTRAINT fk_leads_lot FOREIGN KEY (lot_id) REFERENCES lots (id),
    CONSTRAINT chk_leads_status CHECK (status IN ('NEW', 'CONTACTED', 'INTERESTED', 'DISCARDED'))
);

CREATE INDEX idx_leads_status_created_at ON leads (status, created_at DESC);
CREATE INDEX idx_leads_project_id ON leads (project_id);
CREATE INDEX idx_leads_lot_id ON leads (lot_id);

CREATE TABLE project_documents (
    id BIGSERIAL PRIMARY KEY,
    project_id BIGINT NOT NULL,
    type VARCHAR(40) NOT NULL,
    storage_key VARCHAR(500),
    public_url TEXT,
    original_filename VARCHAR(255),
    content_type VARCHAR(120),
    size_bytes BIGINT,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    CONSTRAINT fk_project_documents_project FOREIGN KEY (project_id) REFERENCES projects (id),
    CONSTRAINT chk_project_documents_type CHECK (type IN ('PLAN'))
);

CREATE INDEX idx_project_documents_project_type ON project_documents (project_id, type, active);
